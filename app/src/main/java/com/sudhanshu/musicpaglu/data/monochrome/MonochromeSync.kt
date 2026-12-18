package com.sudhanshu.musicpaglu.data.monochrome

import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.sudhanshu.musicpaglu.data.DebugLog as Log
import com.sudhanshu.musicpaglu.data.LikeState
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.innertube.Innertube
import com.sudhanshu.musicpaglu.data.model.LikeStatus
import com.sudhanshu.musicpaglu.data.model.SearchFilter
import com.sudhanshu.musicpaglu.data.model.SearchResult
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.sources.TrackMatcher
import com.sudhanshu.musicpaglu.data.spotify.SpotifyLibrary
import com.sudhanshu.musicpaglu.data.spotify.SpotifyLikeSync
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Keeps likes the same on YouTube Music, Monochrome and Spotify.
 *
 *  - A like or unlike in Dial goes to the Monochrome library ([onDialLike]),
 *    next to the Spotify like sync that already ran there.
 *  - A new like on Monochrome is liked on YouTube Music, and on Spotify when
 *    "Like songs on Spotify too" is on ([poll], at app start, on resume and
 *    every [POLL_MS] in the foreground).
 *  - A new like on Spotify is liked on YouTube Music and on Monochrome.
 *  - [startCopy] copies the YouTube Music library to Monochrome once.
 *
 * Every write follows the same steps: read the account fresh, merge into that
 * copy, check that nothing was lost ([MonochromeData.lostKeys]), save a
 * backup before the first write, then send it. One [lock] covers all of it,
 * so two writes never merge into the same old copy.
 *
 * A like the sync itself made is not sent back: what is written to
 * Monochrome is marked seen at once, likes made on YouTube Music go through
 * [YtMusicRepository.rate] rather than the app's own like path, and what is
 * sent to Spotify is remembered for a while ([echoes]).
 */
internal object MonochromeSync {

    private const val TAG = "MonochromeSync"
    private const val POLL_MS = 15 * 60 * 1000L
    private const val SEARCH_GAP_MS = 250L
    /** More new likes than this in one poll is not taken as the listener's doing. */
    private const val MAX_NEW_PER_POLL = 25
    /** Unlikes on Monochrome are carried over only a few at a time. */
    private const val MAX_REMOVED_PER_POLL = 5
    private const val ECHO_MS = 6 * 60 * 60 * 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val searchGate = Semaphore(3)
    private var pollLoop: Job? = null
    private var copyJob: Job? = null

    /** "title|artist" of songs this sync sent somewhere, and when. */
    private val echoes = ConcurrentHashMap<String, Long>()

    enum class Stage { LOADING, MATCHING, SAVING, DONE, FAILED }

    data class CopyState(
        val stage: Stage,
        val done: Int = 0,
        val total: Int = 0,
        val unmatched: List<String> = emptyList(),
        val songsAdded: Int = 0,
        val playlistsAdded: Int = 0,
        val error: String? = null,
    )

    private val _copy = MutableStateFlow<CopyState?>(null)
    val copy: StateFlow<CopyState?> = _copy.asStateFlow()

    private val _polling = MutableStateFlow(false)
    val polling: StateFlow<Boolean> = _polling.asStateFlow()

    fun init(context: Context) {
        MonochromeStore.init(context)
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                pollLoop?.cancel()
                pollLoop = scope.launch {
                    // A moment for the session and settings to settle after a cold start.
                    delay(5_000)
                    while (isActive) {
                        pollOnce()
                        delay(POLL_MS)
                    }
                }
            }

            override fun onStop(owner: LifecycleOwner) {
                pollLoop?.cancel()
                pollLoop = null
            }
        })
    }

    private val signedIn: Boolean get() = MonochromeStore.isReady && MonochromeStore.token != null
    private val youtubeSignedIn: Boolean get() = Innertube.cookie != null

    // ---- Sign-in -------------------------------------------------------------

    suspend fun signInEmail(email: String, password: String): Result<Unit> = runCatching {
        val answer = MonochromeApi.signInEmail(email.trim(), password)
        MonochromeStore.signIn(answer.token, answer.email ?: email.trim())
    }.onFailure { if (it is CancellationException) throw it }

    /** Finishes a social sign-in with the `secret` its callback link carried. */
    suspend fun signInWithToken(token: String): Result<Unit> = runCatching {
        val email = MonochromeApi.me(token) ?: error("Monochrome did not accept the sign-in")
        MonochromeStore.signIn(token, email)
    }.onFailure { if (it is CancellationException) throw it }

    fun signOut() {
        val token = MonochromeStore.token
        MonochromeStore.signOut()
        if (token != null) scope.launch { MonochromeApi.signOut(token) }
    }

    fun setLikeSync(on: Boolean) {
        MonochromeStore.setLikeSync(on)
        if (on) pollNow()
    }

    fun pollNow() {
        scope.launch { pollOnce() }
    }

    // ---- Dial → Monochrome -------------------------------------------------------

    /**
     * A like ([liked] true) or unlike of [videoId] that YouTube Music has
     * already taken. Sent to Monochrome in the background when the like sync
     * is on; nothing here can undo the YouTube Music rating.
     */
    fun onDialLike(videoId: String, song: Song?, title: String?, artist: String?, liked: Boolean) {
        val name = song?.title ?: title
        val by = song?.artist ?: artist
        if (!name.isNullOrBlank() && !by.isNullOrBlank()) remember(name, by)
        if (!MonochromeStore.likeSync.value || !signedIn) return
        if (name.isNullOrBlank()) return
        val target = song?.let(TrackMatcher::targetOf) ?: TrackMatcher.Target(name, by.orEmpty())
        scope.launch {
            runCatching { mirrorToMonochrome(videoId, target, liked) }
                .onFailure {
                    if (it is CancellationException) throw it
                    Log.w(TAG, "like of $videoId not sent to Monochrome: ${it.message}")
                    MonochromeStore.recordError(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    /**
     * Likes or unlikes [target] in the Monochrome library. Answers the
     * Monochrome track id, or null when no track matched.
     */
    private suspend fun mirrorToMonochrome(videoId: String?, target: TrackMatcher.Target, liked: Boolean): String? {
        val token = MonochromeStore.token ?: return null
        val known = videoId?.let { MonochromeStore.links.monoFor(it) }
        if (liked) {
            val row = findOnMonochrome(target, known) ?: run {
                Log.d(TAG, "no Monochrome match for '${target.title}' by '${target.artist}'")
                return null
            }
            if (videoId != null) MonochromeStore.links.link(videoId, row.id)
            lock.withLock {
                val snapshot = fresh(token)
                if (row.id !in snapshot.trackIds) {
                    val after = MonochromeData.addTracks(snapshot.library, listOf(MonochromeData.minifiedTrack(row, now())))
                    write(token, snapshot, "library", after)
                }
                MonochromeStore.markSeen(row.id)
            }
            MonochromeStore.recordSuccess()
            return row.id
        }
        val monoId = known ?: findOnMonochrome(target, null)?.id ?: return null
        lock.withLock {
            val snapshot = fresh(token)
            if (monoId in snapshot.trackIds) {
                val after = MonochromeData.removeTrack(snapshot.library, monoId)
                write(token, snapshot, "library", after, allowed = setOf("tracks.$monoId"))
            }
            MonochromeStore.markUnseen(monoId)
        }
        MonochromeStore.recordSuccess()
        return monoId
    }

    // ---- Monochrome / Spotify → Dial --------------------------------------------

    private suspend fun pollOnce() {
        if (!MonochromeStore.isReady) return
        if (_polling.value) return
        _polling.value = true
        try {
            if (signedIn && MonochromeStore.likeSync.value) {
                runCatching { pollMonochrome() }.onFailure {
                    if (it is CancellationException) throw it
                    Log.w(TAG, "Monochrome poll failed: ${it.message}")
                    MonochromeStore.recordError(describe(it))
                }
            }
            if (MonochromeStore.spotifyLikesIn.value && AppSettings.spotifySpdcToken.value.isNotBlank() && youtubeSignedIn) {
                runCatching { pollSpotify() }.onFailure {
                    if (it is CancellationException) throw it
                    Log.w(TAG, "Spotify like poll failed: ${it.message}")
                }
            }
        } finally {
            _polling.value = false
        }
    }

    private suspend fun pollMonochrome() {
        val token = MonochromeStore.token ?: return
        lock.withLock {
            val snapshot = fresh(token)
            val ids = snapshot.trackIds
            if (!MonochromeStore.baselineDone) {
                // The first look after sign-in, or after the switch is turned on: record only.
                MonochromeStore.seenTrackIds = ids
                MonochromeStore.recordSuccess()
                Log.d(TAG, "baseline of ${ids.size} Monochrome likes recorded")
                return
            }
            val diff = MonochromeData.diff(MonochromeStore.seenTrackIds, ids)
            if (diff.added.size > MAX_NEW_PER_POLL) {
                Log.w(TAG, "${diff.added.size} new Monochrome likes at once; recorded, not copied")
                MonochromeStore.seenTrackIds = ids
                MonochromeStore.recordSuccess()
                return
            }
            for (id in diff.added) {
                val item = MonochromeData.trackOf(snapshot.library, id) ?: continue
                val stored = MonochromeData.storedTrack(id, item) ?: continue
                runCatching { likeOnYouTube(stored) }.onFailure {
                    if (it is CancellationException) throw it
                    Log.w(TAG, "'${stored.title}' not liked on YouTube Music: ${it.message}")
                }
            }
            if (diff.removed.size <= MAX_REMOVED_PER_POLL) {
                for (id in diff.removed) {
                    val videoId = MonochromeStore.links.videoFor(id) ?: continue
                    runCatching { unlikeOnYouTube(videoId) }.onFailure {
                        if (it is CancellationException) throw it
                        Log.w(TAG, "$videoId not unliked on YouTube Music: ${it.message}")
                    }
                }
            } else {
                Log.w(TAG, "${diff.removed.size} Monochrome unlikes at once; not carried over")
            }
            MonochromeStore.seenTrackIds = ids
            MonochromeStore.recordSuccess()
        }
    }

    private suspend fun likeOnYouTube(stored: MonochromeData.StoredTrack) {
        if (!youtubeSignedIn) return
        val videoId = MonochromeStore.links.videoFor(stored.id)
            ?: findOnYouTube(TrackMatcher.Target(stored.title, stored.artist, stored.durationSec, stored.album))?.videoId
            ?: run {
                Log.d(TAG, "no YouTube Music match for Monochrome like '${stored.title}'")
                return
            }
        MonochromeStore.links.link(videoId, stored.id)
        if (LikeState.overrides.value[videoId] != LikeStatus.LIKE) {
            YtMusicRepository.rate(videoId, LikeStatus.LIKE).getOrThrow()
            LikeState.set(videoId, LikeStatus.LIKE)
        }
        if (!seenRecently(stored.title, stored.artist)) {
            remember(stored.title, stored.artist)
            SpotifyLikeSync.mirror(stored.title, stored.artist, liked = true)
        }
        Log.d(TAG, "Monochrome like '${stored.title}' liked on YouTube Music as $videoId")
    }

    private suspend fun unlikeOnYouTube(videoId: String) {
        if (!youtubeSignedIn) return
        if (LikeState.overrides.value[videoId] == LikeStatus.INDIFFERENT) return
        YtMusicRepository.rate(videoId, LikeStatus.INDIFFERENT).getOrThrow()
        LikeState.set(videoId, LikeStatus.INDIFFERENT)
        Log.d(TAG, "Monochrome unlike carried over to $videoId")
    }

    private suspend fun pollSpotify() {
        val recent = SpotifyLibrary.recentLiked()
        if (recent.isEmpty()) return
        val ids = recent.map { it.id }
        if (!MonochromeStore.spotifyBaselineDone) {
            MonochromeStore.spotifySeenIds = ids.toSet()
            Log.d(TAG, "baseline of ${ids.size} Spotify likes recorded")
            return
        }
        val seen = MonochromeStore.spotifySeenIds
        val added = recent.filter { it.id !in seen }
        // The seen set keeps what scrolled off the newest page too, up to a limit.
        MonochromeStore.spotifySeenIds = (ids + seen.filter { it !in ids }).take(2_000).toSet()
        if (added.isEmpty()) return
        if (added.size > MAX_NEW_PER_POLL) {
            Log.w(TAG, "${added.size} new Spotify likes at once; recorded, not copied")
            return
        }
        for (track in added) {
            if (seenRecently(track.title, track.artist)) continue
            runCatching {
                val target = TrackMatcher.Target(
                    title = track.title,
                    artist = track.artist,
                    durationSec = track.durationMs.takeIf { it > 0 }?.div(1000),
                    album = track.album,
                )
                val videoId = MonochromeStore.links.videoForSpotify(track.id) ?: findOnYouTube(target)?.videoId
                if (videoId == null) {
                    Log.d(TAG, "no YouTube Music match for Spotify like '${track.title}'")
                } else {
                    MonochromeStore.links.link(videoId, null, track.id)
                    if (LikeState.overrides.value[videoId] != LikeStatus.LIKE) {
                        YtMusicRepository.rate(videoId, LikeStatus.LIKE).getOrThrow()
                        LikeState.set(videoId, LikeStatus.LIKE)
                    }
                }
                remember(track.title, track.artist)
                if (signedIn && MonochromeStore.likeSync.value) {
                    mirrorToMonochrome(videoId, target, liked = true)
                        ?.let { MonochromeStore.links.link(videoId, it, track.id) }
                }
                Log.d(TAG, "Spotify like '${track.title}' carried over")
            }.onFailure {
                if (it is CancellationException) throw it
                Log.w(TAG, "Spotify like '${track.title}' not carried over: ${it.message}")
            }
        }
    }

    // ---- The one-time copy ---------------------------------------------------------

    val copying: Boolean get() = copyJob?.isActive == true

    /**
     * Copies every YouTube Music liked song into the Monochrome library, and
     * each library playlist into a Monochrome playlist of its own. A second
     * run adds only what is missing: a playlist copied before gets the songs
     * it does not have yet, never a second copy.
     */
    fun startCopy() {
        if (copying || !signedIn) return
        copyJob = scope.launch {
            _copy.value = CopyState(Stage.LOADING)
            runCatching { copyLibrary() }.onFailure {
                if (it is CancellationException) {
                    _copy.value = null
                    throw it
                }
                Log.w(TAG, "library copy failed: ${it.message}")
                MonochromeStore.recordError(describe(it))
                _copy.value = (_copy.value ?: CopyState(Stage.FAILED)).copy(stage = Stage.FAILED, error = describe(it))
            }
        }
    }

    fun dismissCopy() {
        if (!copying) _copy.value = null
    }

    private suspend fun copyLibrary() {
        val token = MonochromeStore.token ?: error("Sign in to Monochrome first")
        if (!youtubeSignedIn) error("Sign in to YouTube Music first")
        // Read the account first: a server that is down stops the copy before
        // minutes of matching.
        fresh(token)

        val liked = likedSongs()
        val playlists = YtMusicRepository.userPlaylists().getOrThrow()
        val playlistSongs = playlists.map { playlist ->
            delay(SEARCH_GAP_MS)
            playlist to runCatching { YtMusicRepository.allSongs(playlist.browseId).getOrThrow() }.getOrDefault(emptyList())
        }
        val everySong = (liked + playlistSongs.flatMap { it.second }).distinctBy { it.videoId }

        val done = AtomicInteger(0)
        _copy.value = CopyState(Stage.MATCHING, total = everySong.size)
        val rows = coroutineScope {
            everySong.map { song ->
                async {
                    val row = runCatching {
                        findOnMonochrome(TrackMatcher.targetOf(song), MonochromeStore.links.monoFor(song.videoId))
                    }.onFailure { if (it is CancellationException) throw it }.getOrNull()
                    if (row != null) MonochromeStore.links.link(song.videoId, row.id)
                    val count = done.incrementAndGet()
                    _copy.value = _copy.value?.copy(done = count)
                    song to row
                }
            }.awaitAll()
        }.toMap()
        val unmatched = rows.filterValues { it == null }.keys.map { "${it.title} — ${it.artist}" }
        _copy.value = _copy.value?.copy(stage = Stage.SAVING, unmatched = unmatched)

        var songsAdded = 0
        var playlistsAdded = 0
        lock.withLock {
            val stamp = now()
            // Liked songs into the library.
            val snapshot = fresh(token)
            MonochromeStore.backupBeforeCopy(snapshot.raw)
            val likedTracks = liked.mapNotNull { rows[it] }.distinctBy { it.id }
                .mapIndexed { index, row -> MonochromeData.minifiedTrack(row, stamp - index) }
            val library = MonochromeData.addTracks(snapshot.library, likedTracks)
            songsAdded = MonochromeData.trackIdsOf(library).size - snapshot.trackIds.size
            if (songsAdded > 0) write(token, snapshot, "library", library)
            var seen = MonochromeData.trackIdsOf(library)

            // Playlists, read fresh again after the library write.
            val second = fresh(token)
            seen = seen + second.trackIds
            var userPlaylists = second.userPlaylists
            val copied = MonochromeStore.copiedPlaylists.toMutableMap()
            for ((playlist, songs) in playlistSongs) {
                val tracks = songs.mapNotNull { rows[it] }.distinctBy { it.id }
                    .map { MonochromeData.minifiedTrack(it, stamp) }
                if (tracks.isEmpty()) continue
                val earlier = copied[playlist.playlistId]
                    ?.takeIf { MonochromeData.playlistOf(userPlaylists, it) != null }
                userPlaylists = if (earlier != null) {
                    MonochromeData.addTracksToPlaylist(userPlaylists, earlier, tracks, stamp)
                } else {
                    val id = UUID.randomUUID().toString()
                    copied[playlist.playlistId] = id
                    playlistsAdded++
                    MonochromeData.addPlaylist(userPlaylists, MonochromeData.userPlaylist(id, playlist.title, tracks, stamp))
                }
            }
            if (userPlaylists != second.userPlaylists) {
                write(token, second, "userPlaylists", userPlaylists)
                MonochromeStore.copiedPlaylists = copied
            }

            // From here the like sync runs, and starts from what is there now.
            MonochromeStore.setLibraryCopied()
            if (!MonochromeStore.likeSync.value) MonochromeStore.setLikeSync(true)
            MonochromeStore.seenTrackIds = seen
            MonochromeStore.recordSuccess()
        }
        _copy.value = _copy.value?.copy(
            stage = Stage.DONE,
            songsAdded = songsAdded,
            playlistsAdded = playlistsAdded,
        )
    }

    /** Every Liked Music song, every page of it. */
    private suspend fun likedSongs(): List<Song> {
        val first = YtMusicRepository.browseSongs(YtMusicRepository.LIKED_MUSIC).getOrThrow()
        val out = LinkedHashMap<String, Song>()
        first.songs.forEach { out[it.videoId] = it }
        val tokens = HashSet<String>()
        var next = first.continuation
        while (next != null && tokens.add(next)) {
            val page = YtMusicRepository.moreSongs(next, YtMusicRepository.LIKED_MUSIC).getOrNull() ?: break
            page.songs.forEach { out[it.videoId] = it }
            next = page.continuation
        }
        return out.values.toList()
    }

    // ---- Shared steps -----------------------------------------------------------------

    /**
     * The account as it is now. Throws, and so stops the write it was read
     * for, when the server does not answer, when the answer does not read, or
     * when it has no liked tracks while the last good answer had some.
     */
    private suspend fun fresh(token: String): MonochromeData.Snapshot {
        val raw = try {
            MonochromeApi.getSync(token)
        } catch (e: MonochromeApi.ApiException) {
            if (e.status == 401) throw MonochromeApi.ApiException(401, "Your Monochrome sign-in has ended. Sign in again.")
            throw e
        }
        val snapshot = MonochromeData.parseSnapshot(raw)
        if (!MonochromeData.looksSafe(snapshot, MonochromeStore.lastGoodTrackCount)) {
            throw MonochromeData.UnreadableAnswer(
                "Monochrome sent an empty library. Nothing was changed. Try again later.",
            )
        }
        MonochromeStore.lastGoodTrackCount = snapshot.trackIds.size
        return snapshot
    }

    /** Sends [after] as [field], once it is checked against the fresh copy it was merged into. */
    private suspend fun write(
        token: String,
        snapshot: MonochromeData.Snapshot,
        field: String,
        after: JsonObject,
        allowed: Set<String> = emptySet(),
    ) {
        val before = if (field == "library") snapshot.library else snapshot.userPlaylists
        val lost = MonochromeData.lostKeys(before, after, allowed)
        if (lost.isNotEmpty()) {
            error("Stopped a Monochrome write that would remove ${lost.size} items (${lost.take(3).joinToString()})")
        }
        withContext(Dispatchers.IO) { MonochromeStore.backupBeforeFirstWrite(snapshot.raw) }
        val answer = MonochromeApi.patchSync(token, MonochromeData.patchBody(field, after))
        if (field == "library") {
            runCatching { MonochromeData.parseSnapshot(answer) }.getOrNull()
                ?.takeIf { answer.contains("\"library\"") }
                ?.let { MonochromeStore.lastGoodTrackCount = it.trackIds.size }
                ?: run { MonochromeStore.lastGoodTrackCount = MonochromeData.trackIdsOf(after).size }
        }
        Log.d(TAG, "Monochrome $field saved")
    }

    /**
     * The Monochrome track that is [target], or null. [known], a track id
     * matched earlier, wins when the search lists it.
     */
    private suspend fun findOnMonochrome(target: TrackMatcher.Target, known: String?): MonochromeData.SearchRow? {
        if (target.title.isBlank()) return null
        for (query in TrackMatcher.queries(target).take(2)) {
            val rows = searchGate.withPermit {
                delay(SEARCH_GAP_MS)
                try {
                    MonochromeApi.searchTracks(query, limit = 10)
                } catch (e: MonochromeApi.ApiException) {
                    if (e.status != 429) throw e
                    // Asked too fast: wait, then once more.
                    delay(5_000)
                    MonochromeApi.searchTracks(query, limit = 10)
                }
            }
            if (rows.isEmpty()) continue
            known?.let { id -> rows.firstOrNull { it.id == id }?.let { return it } }
            val songs = rows.map { it.toSong() }
            val best = TrackMatcher.best(songs, target) ?: continue
            return rows.firstOrNull { it.id == best.videoId }
        }
        return null
    }

    /** The YouTube Music song that is [target], or null. Only a real match counts: a like is not guessed. */
    private suspend fun findOnYouTube(target: TrackMatcher.Target): Song? {
        for (query in TrackMatcher.queries(target).take(2)) {
            val candidates = searchGate.withPermit {
                delay(SEARCH_GAP_MS)
                YtMusicRepository.search(query, SearchFilter.SONGS).getOrNull()
            }?.filterIsInstance<SearchResult.Track>()?.map { it.song }.orEmpty()
            TrackMatcher.best(candidates, target)?.let { return it }
        }
        return null
    }

    private fun MonochromeData.SearchRow.toSong() = Song(
        videoId = id,
        title = title,
        artist = artist.ifBlank { "Unknown Artist" },
        thumbnailUrl = artwork,
        durationText = durationSec?.let { String.format(Locale.ROOT, "%d:%02d", it / 60, it % 60) },
        albumName = albumTitle,
        isExplicit = explicit,
    )

    /** "title|lead artist", with brackets, dash suffixes and punctuation taken off. */
    internal fun echoKey(title: String, artist: String): String {
        val core = title.replace(BRACKETED, " ").replace(DASH_SUFFIX, "")
        val lead = artist.split(ARTIST_SPLIT).firstOrNull().orEmpty()
        return "${simple(core)}|${simple(lead)}"
    }

    private fun simple(text: String) =
        text.lowercase(Locale.ROOT).replace(NOT_WORD, " ").trim().replace(SPACES, " ")

    private val BRACKETED = Regex("""\s*[(\[][^)\]]*[)\]]""")
    private val DASH_SUFFIX = Regex("""\s+[-–—]\s+.*$""")
    private val ARTIST_SPLIT = Regex("""\s*(,|&|\bfeat\.?|\bft\.?|\bx\b|\band\b)\s*""", RegexOption.IGNORE_CASE)
    private val NOT_WORD = Regex("""[^\p{L}\p{N}]+""")
    private val SPACES = Regex("""\s+""")

    private fun remember(title: String, artist: String) {
        val cutoff = now() - ECHO_MS
        echoes.entries.removeIf { it.value < cutoff }
        echoes[echoKey(title, artist)] = now()
    }

    private fun seenRecently(title: String, artist: String): Boolean =
        (echoes[echoKey(title, artist)] ?: 0L) > now() - ECHO_MS

    private fun now() = System.currentTimeMillis()

    private fun describe(e: Throwable): String = when (e) {
        is java.net.UnknownHostException -> "No connection to Monochrome."
        is java.net.SocketTimeoutException -> "Monochrome did not answer in time."
        else -> e.message ?: e.javaClass.simpleName
    }
}
