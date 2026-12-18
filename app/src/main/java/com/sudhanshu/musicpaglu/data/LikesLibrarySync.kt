package com.sudhanshu.musicpaglu.data

import android.content.Context
import com.sudhanshu.musicpaglu.ui.components.ToastGlyph
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.innertube.Innertube
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinLibrary
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinMatchScan
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinStore
import com.sudhanshu.musicpaglu.data.model.SearchFilter
import com.sudhanshu.musicpaglu.data.model.SearchResult
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.SongMenu
import com.sudhanshu.musicpaglu.data.plex.PlexLibrary
import com.sudhanshu.musicpaglu.data.plex.PlexMatchScan
import com.sudhanshu.musicpaglu.data.plex.PlexStore
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.sources.TrackMatcher
import com.sudhanshu.musicpaglu.data.spotify.SpotifyLibrary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Settings > Miscellaneous > "Sync likes to library", as the app runs it:
 * the real sources and library for [LikesToLibrary], in a scope of its own,
 * so a sync goes on when Settings closes. Its [state] is what the row shows.
 *
 * What a sync leaves ([results]: counts, and the songs it could not add) is
 * kept on the device, in the app's files: not in a backup and not synced.
 * The results page picks those songs by hand ([pick]) and tries them again
 * ([rescan]), the list only.
 *
 * Safe to run again: a song the library has is skipped, and only adds are
 * sent. A second start while one runs does nothing.
 */
object LikesLibrarySync {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var file: File? = null
    private var app: Context? = null

    private val _state = MutableStateFlow(LikesToLibrary.State())
    val state: StateFlow<LikesToLibrary.State> = _state.asStateFlow()

    /** Whether the run in [state] is a Re-scan of the list, not a whole sync. */
    private val _rescanning = MutableStateFlow(false)
    val rescanning: StateFlow<Boolean> = _rescanning.asStateFlow()

    private val _results = MutableStateFlow<LikesSyncResults?>(null)

    /** The last sync's results; null before the first one. */
    val results: StateFlow<LikesSyncResults?> = _results.asStateFlow()

    /** Reads the kept results, once. */
    fun init(context: Context) {
        if (file != null) return
        app = context.applicationContext
        val f = File(File(context.filesDir, DIR), FILE)
        file = f
        scope.launch {
            val read = LikesSyncResults.decode(runCatching { f.takeIf { it.exists() }?.readText() }.getOrNull())
            if (_results.value == null) _results.value = read
        }
    }

    private const val DIR = "likes_sync"
    private const val FILE = "results.json"

    private fun save(results: LikesSyncResults) {
        _results.value = results
        val f = file ?: return
        runCatching {
            f.parentFile?.mkdirs()
            val tmp = File(f.parentFile, "$FILE.tmp")
            tmp.writeText(LikesSyncResults.encode(results))
            tmp.renameTo(f)
        }
    }

    /** Starts a whole sync. Does nothing while one runs. */
    fun start(context: Context) {
        if (job?.isActive == true) return
        init(context)
        val app = context.applicationContext
        _rescanning.value = false
        _state.value = LikesToLibrary.State(running = true, step = LikesToLibrary.Step.READING)
        job = scope.launch {
            SongLibrary.log("sync likes: start")
            val missed = ArrayList<LikesMissed>()
            var end = _state.value
            try {
                end = LikesToLibrary.run(
                    sources(), library, signedIn = Innertube.cookie != null,
                    onOutcome = { source, item, videoId, outcome ->
                        LikesSyncResults.missedOf(source, item, videoId, outcome)?.let { missed += it }
                    },
                ) {
                    _state.value = it
                    end = it
                }
            } finally {
                // A cancel ends here too: its line says CANCELLED, and what it found is kept.
                logEnd("sync likes", end)
                if (end.end != LikesToLibrary.End.NOT_SIGNED_IN && end.end != null) {
                    save(LikesSyncResults(System.currentTimeMillis(), end.end, end.counts, missed.toList()))
                }
            }
            toastEnd(app, end, R.string.sync_likes_toast_done)
        }
    }

    /**
     * Tries the results' songs again, and only those: matches each one again
     * (Spotify by search, Plex and Jellyfin as their scan does) and adds the
     * ones found. Same pace, back-off and Cancel as a whole sync.
     */
    fun rescan(context: Context) {
        if (job?.isActive == true) return
        init(context)
        val before = _results.value?.takeIf { it.missed.isNotEmpty() } ?: return
        val app = context.applicationContext
        _rescanning.value = true
        _state.value = LikesToLibrary.State(running = true, step = LikesToLibrary.Step.READING)
        job = scope.launch {
            SongLibrary.log("sync likes: re-scan of ${before.missed.size} songs")
            val tried = HashMap<String, Pair<LikesToLibrary.Outcome, String?>>()
            var end = _state.value
            try {
                end = LikesToLibrary.run(
                    rescanSources(before.missed), rescanLibrary, signedIn = Innertube.cookie != null,
                    onOutcome = { source, item, videoId, outcome ->
                        tried["${source.name}|${item.key}"] = outcome to videoId
                    },
                ) {
                    _state.value = it
                    end = it
                }
            } finally {
                logEnd("sync likes re-scan", end)
                val now = _results.value ?: before
                save(LikesSyncResults.afterRescan(now, tried, end.end, System.currentTimeMillis()))
            }
            toastEnd(app, end, R.string.sync_likes_rescan_done)
        }
    }

    /** Stops the sync or Re-scan after the request in flight. What it added stays. */
    fun cancel() {
        job?.cancel()
    }

    /**
     * The listener picked [track] for [entry] on the results page: links the
     * song the way the scans do (so it plays as [track], with its likes and
     * comments), adds [track] to the library, and takes the song off the list.
     * Runs on when the page closes; a toast says how it went.
     */
    fun pick(context: Context, entry: LikesMissed, track: Song) {
        init(context)
        val app = context.applicationContext
        scope.launch {
            val full = runCatching { LocalLinks.withIds(track) }.getOrDefault(track)
            when (entry.source) {
                LikeSource.SPOTIFY -> LocalLinks.linkSpotify(entry.key, full)
                LikeSource.PLEX, LikeSource.JELLYFIN -> {
                    LocalLinks.link(serverSong(entry), full)
                    (if (entry.source == LikeSource.PLEX) PlexMatchScan else JellyfinMatchScan).settled(entry.key)
                }
                LikeSource.YOUTUBE -> Unit
            }
            val outcome = withContext(NonCancellable) { LikesToLibrary.addOne(full.videoId, library) }
            SongLibrary.log("sync likes: picked ${full.videoId} for ${entry.source} ${entry.key}: $outcome")
            _results.value?.let { save(LikesSyncResults.afterPick(it, entry, full.videoId, outcome)) }
            val text = app.getString(
                when (outcome) {
                    LikesToLibrary.Outcome.ADDED -> R.string.sync_likes_pick_added
                    LikesToLibrary.Outcome.ALREADY, LikesToLibrary.Outcome.DUPLICATE -> R.string.sync_likes_pick_already
                    LikesToLibrary.Outcome.NOT_FOUND -> R.string.sync_likes_pick_cannot_add
                    LikesToLibrary.Outcome.FAILED -> R.string.sync_likes_pick_failed
                },
            )
            val glyph = when (outcome) {
                LikesToLibrary.Outcome.ADDED, LikesToLibrary.Outcome.ALREADY, LikesToLibrary.Outcome.DUPLICATE -> ToastGlyph.DONE
                LikesToLibrary.Outcome.NOT_FOUND -> ToastGlyph.WARNING
                // The error mark, from `error` below.
                LikesToLibrary.Outcome.FAILED -> ToastGlyph.NONE
            }
            com.sudhanshu.musicpaglu.ui.components.DialToasts.show(text, error = outcome == LikesToLibrary.Outcome.FAILED, glyph = glyph)
        }
    }

    /** [entry] as the Plex or Jellyfin song it is, for [LocalLinks]: keyed by its address. */
    fun serverSong(entry: LikesMissed): Song = Song(
        videoId = entry.songId ?: entry.key,
        title = entry.title,
        artist = entry.artist,
        thumbnailUrl = entry.thumb,
        durationText = entry.durationText,
        albumName = entry.album,
        localUri = entry.key,
    )

    private fun logEnd(what: String, end: LikesToLibrary.State) {
        SongLibrary.log(
            "$what: ${end.end}; " +
                end.counts.entries.joinToString { (source, c) ->
                    "$source added=${c.added} already=${c.already} notFound=${c.notFound} failed=${c.failed} readFailed=${c.readFailed}"
                },
        )
    }

    private fun toastEnd(app: Context, end: LikesToLibrary.State, doneText: Int) {
        val message = when (end.end) {
            LikesToLibrary.End.DONE -> app.getString(doneText, end.totals.added)
            LikesToLibrary.End.TOO_MANY_ERRORS -> app.getString(R.string.sync_likes_toast_errors)
            LikesToLibrary.End.NOT_SIGNED_IN -> app.getString(R.string.sync_likes_sign_in)
            else -> null
        }
        message?.let {
            val done = end.end == LikesToLibrary.End.DONE
            com.sudhanshu.musicpaglu.ui.components.DialToasts.show(it, error = !done, glyph = if (done) ToastGlyph.DONE else ToastGlyph.NONE)
        }
    }

    private val library = object : LikesToLibrary.Library {
        override suspend fun savedIds(): Set<String> =
            YtMusicRepository.wholeLibrarySongs().getOrNull().orEmpty().mapTo(HashSet()) { it.videoId }

        override suspend fun lookup(videoId: String): Result<SongMenu> = YtMusicRepository.songMenu(videoId)

        override suspend fun add(videoId: String, menu: SongMenu): Result<SongMenu> =
            SongLibrary.change(videoId, menu, profile = null)
    }

    /** A Re-scan looks up each of its few songs: the whole library is not read. */
    private val rescanLibrary = object : LikesToLibrary.Library by library {
        override suspend fun savedIds(): Set<String> = emptySet()
    }

    private val spotifyConnected = { AppSettings.spotifySpdcToken.value.isNotBlank() && SpotifyLibrary.auth != null }
    private val plexConnected = { PlexStore.choice.value != null }
    private val jellyfinConnected = { JellyfinStore.serverId != null }

    private fun sources(): List<LikesToLibrary.Source> = listOf(
        LikesToLibrary.Source(
            id = LikeSource.YOUTUBE,
            connected = { true },
            read = {
                YtMusicRepository.allLikedSongs().getOrThrow()
                    .filter { it.hasYouTubeId() }
                    .map {
                        LikesToLibrary.Liked(
                            key = it.videoId, videoId = it.videoId, title = it.title, artist = it.artist,
                            album = it.albumName, durationText = it.durationText, thumb = it.thumbnailUrl,
                        )
                    }
            },
        ),
        LikesToLibrary.Source(
            id = LikeSource.SPOTIFY,
            connected = spotifyConnected,
            read = {
                SpotifyLibrary.tracks(SpotifyLibrary.LIKED_ID).map {
                    LikesToLibrary.Liked(
                        key = it.id,
                        videoId = null,
                        title = it.title,
                        artist = it.artist,
                        album = it.album,
                        durationSec = it.durationMs.takeIf { ms -> ms > 0 }?.div(1000),
                        durationText = it.durationMs.takeIf { ms -> ms > 0 }?.let { ms -> "%d:%02d".format(ms / 60000, ms / 1000 % 60) },
                        thumb = it.imageUrl,
                    )
                }
            },
            match = ::matchOnYouTube,
        ),
        LikesToLibrary.Source(
            id = LikeSource.PLEX,
            connected = plexConnected,
            read = { PlexLibrary.likedSongs().map(::matched) },
        ),
        LikesToLibrary.Source(
            id = LikeSource.JELLYFIN,
            connected = jellyfinConnected,
            read = { JellyfinLibrary.likedSongs().map(::matched) },
        ),
    )

    /**
     * The Re-scan's sources: the list's songs of each source, in the sync's
     * order. A YouTube song (its add failed) is tried again as it is; the
     * others are matched again.
     */
    private fun rescanSources(missed: List<LikesMissed>): List<LikesToLibrary.Source> =
        LikesSyncResults.rescanItems(missed).map { (source, items) ->
            when (source) {
                LikeSource.YOUTUBE -> LikesToLibrary.Source(source, { true }, { items })
                LikeSource.SPOTIFY -> LikesToLibrary.Source(source, spotifyConnected, { items }, ::matchOnYouTube)
                LikeSource.PLEX, LikeSource.JELLYFIN -> LikesToLibrary.Source(
                    source,
                    if (source == LikeSource.PLEX) plexConnected else jellyfinConnected,
                    { items },
                    ::matchServerSong,
                )
            }
        }

    /**
     * A Plex or Jellyfin song with the YouTube Music song its match scan (or
     * a pick by hand) tied it to; no video id when it has no match. A song
     * on the scan's no-match list has no link, so it is never added.
     */
    private fun matched(song: Song): LikesToLibrary.Liked = LikesToLibrary.Liked(
        key = LocalLinks.keyOf(song) ?: song.videoId,
        videoId = LocalLinks.linkFor(song)?.videoId,
        title = song.title,
        artist = song.artist,
        album = song.albumName,
        durationText = song.durationText,
        thumb = song.thumbnailUrl,
        songId = song.videoId,
    )

    /**
     * A Plex or Jellyfin song looked up again, as its scan does
     * ([LocalLinks.lookUp]): a sure match is linked and returned. A song with
     * a part in doubt is not: it is for the listener to pick.
     */
    private suspend fun matchServerSong(liked: LikesToLibrary.Liked): Result<String?> {
        val song = serverSong(
            LikesMissed(LikeSource.PLEX, liked.key, liked.title, liked.artist, liked.album, liked.durationSec, liked.durationText, liked.thumb, liked.songId),
        )
        return when (val found = LocalLinks.lookUp(song)) {
            is LocalLinks.Lookup.Matched -> Result.success(found.link.videoId)
            is LocalLinks.Lookup.Unsure, LocalLinks.Lookup.None -> Result.success(null)
            LocalLinks.Lookup.Failed -> Result.failure(IllegalStateException("search failed"))
        }
    }

    /**
     * A Spotify song on YouTube Music: a song picked by hand first
     * ([LocalLinks.spotifyLink]); else the same search and [TrackMatcher] as
     * the Spotify pages' own match ([com.sudhanshu.musicpaglu.data.spotify.SpotifyImporter.matchTrack]),
     * without its "first hit" fallback: a song is added to the library only
     * when the matcher calls it the same song.
     */
    private suspend fun matchOnYouTube(liked: LikesToLibrary.Liked): Result<String?> {
        LocalLinks.spotifyLink(liked.key)?.let { return Result.success(it.videoId) }
        val query = listOf(liked.title, liked.artist).filter { it.isNotBlank() }.joinToString(" ")
        if (query.isBlank()) return Result.success(null)
        return YtMusicRepository.search(query, SearchFilter.SONGS).map { results ->
            val candidates = results.filterIsInstance<SearchResult.Track>().map { it.song }
            TrackMatcher.best(
                candidates,
                TrackMatcher.Target(
                    title = liked.title,
                    artist = liked.artist,
                    durationSec = liked.durationSec,
                    album = liked.album,
                ),
            )?.videoId
        }
    }
}
