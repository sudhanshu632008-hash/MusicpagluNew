package com.sudhanshu.musicpaglu.data

import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.SongMenu
import com.sudhanshu.musicpaglu.data.settings.AppSettings

/**
 * One YouTube Music song in the account's library: the "Add to library" /
 * "Remove from library" row of a song menu, and "Add Likes to Library".
 *
 * YouTube has no call that answers "is this song in the library" by video id.
 * The answer, and the two feedback tokens that change it, come on the song's
 * own row in the watch queue ([SongMenu], read by
 * [YtMusicRepository.songMenu]). The menu asks as it opens; this file says
 * what the row shows and which token a tap sends.
 *
 * The rules are pure so the tests can hold them. Only [change] and [afterRating] go to
 * the network.
 */
object SongLibrary {

    /** The menu's account lookup for one song: still out ([done] false), or its answer ([menu] null when it failed). */
    data class MenuLoad(val videoId: String, val menu: SongMenu?, val done: Boolean)

    /** What the library row of a song menu shows. */
    sealed interface Row {
        /** The lookup is still out: the row waits, greyed. */
        data object Loading : Row

        /** No library toggle for this song (a video, an episode, a failed lookup): no row. */
        data object Hidden : Row

        /** "Remove from library" when [inLibrary], else "Add to library". */
        data class Ready(val inLibrary: Boolean) : Row
    }

    /**
     * Whether a song menu offers the row at all: only a YouTube Music song,
     * with an account. Not a file on the device, and not a track from another
     * source (Spotify, Plex, Jellyfin, an addon), whose key is not a video id.
     */
    fun offeredFor(song: Song, signedIn: Boolean): Boolean =
        signedIn && song.localUri == null && song.hasYouTubeId()

    /** The row for [videoId], from the latest [load]. A load for another song counts as not yet started. */
    fun rowFor(load: MenuLoad?, videoId: String): Row {
        if (load == null || load.videoId != videoId || !load.done) return Row.Loading
        val menu = load.menu ?: return Row.Hidden
        return if (tokenToToggle(menu) == null) Row.Hidden else Row.Ready(menu.inLibrary)
    }

    /** The token a tap sends: the removal for a song in the library, else the add. Null when YouTube gave none. */
    fun tokenToToggle(menu: SongMenu): String? =
        if (menu.inLibrary) menu.removeFromLibraryToken else menu.addToLibraryToken

    /**
     * The menu as it is after a tap that YouTube took. The two tokens stay:
     * each one says one direction, so the other one is the way back.
     */
    fun toggled(menu: SongMenu): SongMenu = menu.copy(inLibrary = !menu.inLibrary)

    /**
     * The token "Add Likes to Library" sends after a like, or null for no
     * request: the setting is off, the song is in the library already, or
     * YouTube gave no add token.
     */
    fun addTokenAfterLike(settingOn: Boolean, menu: SongMenu?): String? =
        menu?.takeIf { settingOn && !it.inLibrary }?.addToLibraryToken

    /**
     * The token "Add Likes to Library" sends after a like is removed, or null
     * for no request: the setting is off, the song is not in the library, or
     * YouTube gave no removal token. With the setting off, removing a like
     * never touches the library.
     */
    fun removeTokenAfterUnlike(settingOn: Boolean, menu: SongMenu?): String? =
        menu?.takeIf { settingOn && it.inLibrary }?.removeFromLibraryToken

    /** How long an unlike waits before it reads a "not saved" song again. */
    const val UNLIKE_SETTLE_MILLIS = 1_500L

    /**
     * Whether an unlike reads the song a second time: the first read says
     * the song is not saved, but that can be YouTube's own save after the
     * like not showing yet. A like never waits: "not saved" is what it acts on.
     */
    fun lookAgain(liked: Boolean, menu: SongMenu): Boolean =
        !liked && !menu.inLibrary && menu.removeFromLibraryToken != null

    /** What a rating did to the library. */
    sealed interface AfterRating {
        /** Nothing to do: the setting is off, or the song is already as it should be. */
        data object NoChange : AfterRating

        /** YouTube confirmed the change; [menu] is the song as YouTube now states it. */
        data class Changed(val menu: SongMenu) : AfterRating

        /** The change was asked for and not confirmed: the rating stays, and the error toast shows. */
        data object Failed : AfterRating
    }

    /**
     * Whether a fresh look at the song ([after]) confirms the change a tap
     * asked for ([wanted]). Null [after] (the look failed) confirms nothing
     * either way, so the change the reply accepted is kept.
     */
    fun confirmed(wanted: Boolean, after: SongMenu?): Boolean = after == null || after.inLibrary == wanted

    /**
     * Sends [menu]'s token for the other state, then reads the song again to
     * confirm it. Returns the song's state as YouTube now states it, or a
     * failure. YouTube answers 200 for a token it did not act on, so neither
     * an OK nor `isProcessed` alone is taken as the change having happened.
     */
    suspend fun change(videoId: String, menu: SongMenu, profile: String?): Result<SongMenu> {
        val wanted = !menu.inLibrary
        val token = tokenToToggle(menu) ?: return Result.failure(IllegalStateException("no token"))
        val direction = if (wanted) "add" else "remove"
        val sent = YtMusicRepository.setLibraryStatus(token)
        sent.exceptionOrNull()?.let {
            log("$direction $videoId as ${profile ?: "default profile"}: failed: ${it.message}")
            return Result.failure(it)
        }
        val after = YtMusicRepository.songMenu(videoId).getOrNull()
        log("$direction $videoId as ${profile ?: "default profile"}: processed; read back inLibrary=${after?.inLibrary}")
        return if (confirmed(wanted, after)) {
            Result.success(after ?: toggled(menu))
        } else {
            Result.failure(IllegalStateException("YouTube still says inLibrary=${after?.inLibrary}"))
        }
    }

    /**
     * After YouTube took a rating of [videoId], with "Add Likes to Library"
     * on: a like ([liked]) saves the song to the library, and a removed like
     * takes it out. Called only for a like given or taken away; the rating
     * itself has already happened and stays whatever this returns.
     */
    suspend fun afterRating(
        videoId: String,
        liked: Boolean,
        profile: String? = null,
        settleMillis: Long = UNLIKE_SETTLE_MILLIS,
    ): AfterRating {
        val what = if (liked) "like" else "unlike"
        if (!AppSettings.addLikesToLibrary.value) {
            log("$what $videoId: Add Likes to Library is off; library left alone")
            return AfterRating.NoChange
        }
        var menu = YtMusicRepository.songMenu(videoId).getOrNull()
        // YouTube saves a liked song by itself, a moment after the like. An
        // unlike soon after a like can read the song before that save shows,
        // and would then leave the song in the library: look once more.
        if (menu != null && lookAgain(liked, menu)) {
            log("$what $videoId: read inLibrary=false; reading again in ${settleMillis}ms")
            kotlinx.coroutines.delay(settleMillis)
            menu = YtMusicRepository.songMenu(videoId).getOrNull() ?: menu
        }
        if (menu == null) {
            log("$what $videoId: lookup failed")
            return AfterRating.Failed
        }
        val token = if (liked) addTokenAfterLike(true, menu) else removeTokenAfterUnlike(true, menu)
        if (token == null) {
            log("$what $videoId: no library change (inLibrary=${menu.inLibrary})")
            return AfterRating.NoChange
        }
        return change(videoId, menu, profile).fold(
            onSuccess = { AfterRating.Changed(it) },
            onFailure = { AfterRating.Failed },
        )
    }

    /** One line in logcat (tag DialLibrary) for each library change: song, direction, profile, answer. No tokens. */
    fun log(message: String) {
        runCatching { android.util.Log.i("DialLibrary", message) }
    }
}
