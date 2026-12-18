package com.sudhanshu.musicpaglu.data.plex

import android.content.Context
import com.sudhanshu.musicpaglu.data.LocalLinks
import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

/**
 * The scan that matches every song in a music server's library (Plex,
 * Jellyfin) to its song on YouTube Music, started from that server's
 * section of Accounts. One instance per server: [PlexMatchScan] and
 * [com.sudhanshu.musicpaglu.data.jellyfin.JellyfinMatchScan].
 *
 * The match itself is the device files' ([LocalLinks.lookUp], held to
 * [com.sudhanshu.musicpaglu.data.sources.TrackMatcher]'s standard), and a match is
 * kept in the same store, keyed by the song's `plex://` or `jellyfin://`
 * address, so the two never collide. So a matched server song gets what a matched file gets: lyrics, likes, Open artist and
 * Open album, radio and the rest, through its YouTube Music song.
 *
 * A song with no match, or whose nearest song has a part in doubt, goes on
 * the [unmatched] list, kept on disk, for the listener to pick by hand.
 * Resumable: a later scan skips songs already matched and songs already on
 * the list. Albums are matched whole (one album search, one read of its
 * tracks), three requests at a time under one shared limit with a back-off,
 * signed out: see [MatchEngine].
 */
open class LibraryMatchScan(
    /** The folder under the app's files the no-match list is kept in. */
    private val dirName: String,
    /** Every song of the library, as its Library page lists them. */
    private val librarySongs: suspend () -> List<Song>,
    /** The album's own artist of a song, where the library says. */
    private val albumArtistOf: (Song) -> String?,
) {
    data class State(
        val running: Boolean = false,
        /** Songs looked up in this scan, and how many it has to look up. */
        val checked: Int = 0,
        val total: Int = 0,
        /** Songs this scan matched, and songs it found no match for. */
        val matched: Int = 0,
        val noMatch: Int = 0,
        /** A scan has ended in this run of the app. */
        val finished: Boolean = false,
        /** The scan stopped because YouTube Music did not answer. */
        val failed: Boolean = false,
        /** The scan could not read the server's library. */
        val noLibrary: Boolean = false,
        /** This scan is a rescan of the no-match list only. */
        val rescan: Boolean = false,
    )

    /** One song with no match, as the list shows it and a link needs it. */
    @Serializable
    data class Entry(
        val k: String,
        val id: String,
        val t: String,
        val a: String,
        val al: String? = null,
        val d: String? = null,
        val th: String? = null,
    ) {
        fun song(): Song = Song(
            videoId = id,
            title = t,
            artist = a,
            thumbnailUrl = th,
            durationText = d,
            albumName = al,
            localUri = k,
        )

        companion object {
            fun of(key: String, song: Song) = Entry(
                k = key,
                id = song.videoId,
                t = song.title,
                a = song.artist,
                al = song.albumName,
                d = song.durationText,
                th = song.thumbnailUrl,
            )
        }
    }

    private companion object {
        const val FILE = "unmatched.json"
        const val SAVE_EVERY = 25
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var file: File? = null
    private val serializer = ListSerializer(Entry.serializer())

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _unmatched = MutableStateFlow<List<Entry>>(emptyList())

    /** The songs with no match, in the order they were found. */
    val unmatched: StateFlow<List<Entry>> = _unmatched.asStateFlow()

    fun init(context: Context) {
        val f = File(File(context.filesDir, dirName), FILE)
        file = f
        _unmatched.value = runCatching {
            if (f.exists()) PlexJson.json.decodeFromString(serializer, f.readText()) else emptyList()
        }.getOrDefault(emptyList())
            // Matched by hand since: no longer without one.
            .filter { LocalLinks.links.value[it.k] == null }
    }

    /** The songs a scan of [songs] looks up: no match yet, and not already on the list. */
    fun toCheck(songs: List<Song>, linked: Set<String>, listed: Set<String>): List<Song> =
        songs.filter { song ->
            val key = LocalLinks.keyOf(song)
            key != null && key !in linked && key !in listed
        }

    /**
     * The songs a rescan of the no-match list looks up: those of [songs] on
     * the list ([listed]) that are still without a match.
     */
    fun toRescan(songs: List<Song>, linked: Set<String>, listed: Set<String>): List<Song> =
        songs.filter { song ->
            val key = LocalLinks.keyOf(song)
            key != null && key in listed && key !in linked
        }

    /** Starts a scan of the songs not yet tried. Does nothing while one runs. */
    fun start() = launchScan(rescan = false)

    /**
     * Looks up only the songs on the no-match list again, the same way (albums
     * first, the shared pace and back-off). A song matched now leaves the
     * list; one still without a match stays; one not reached (the scan was
     * stopped) stays too, for the next rescan.
     */
    fun rescanUnmatched() = launchScan(rescan = true)

    private fun launchScan(rescan: Boolean) {
        if (job?.isActive == true) return
        _state.value = State(running = true, rescan = rescan)
        job = scope.launch {
            var failed = false
            var noLibrary = false
            try {
                val songs = runCatching { librarySongs() }.getOrNull()
                if (songs.isNullOrEmpty()) {
                    noLibrary = true
                    return@launch
                }
                val listed = _unmatched.value.mapTo(HashSet()) { it.k }
                val files = if (rescan) {
                    toRescan(songs, LocalLinks.links.value.keys, listed)
                } else {
                    toCheck(songs, LocalLinks.links.value.keys, listed)
                }
                _state.value = State(running = true, total = files.size, rescan = rescan)
                val batches = PlexAlbumMatch.group(files) { albumArtistOf(it) }
                val lock = Mutex()
                var checked = 0
                var matched = 0
                var noMatch = 0
                var unsaved = 0
                val finished = MatchEngine().run(batches) { song, outcome ->
                    val key = LocalLinks.keyOf(song) ?: return@run
                    lock.withLock {
                        checked++
                        val onList = _unmatched.value.any { it.k == key }
                        when (outcome) {
                            MatchEngine.Outcome.MATCHED -> {
                                matched++
                                // Rescanned and found: off the list.
                                if (onList) {
                                    _unmatched.value = _unmatched.value.filterNot { it.k == key }
                                    unsaved++
                                }
                            }
                            MatchEngine.Outcome.NO_MATCH -> {
                                noMatch++
                                if (!onList) {
                                    _unmatched.value = _unmatched.value + Entry.of(key, song)
                                    unsaved++
                                }
                            }
                            // Not listed: asked again by the next scan.
                            MatchEngine.Outcome.FAILED -> Unit
                        }
                        if (unsaved >= SAVE_EVERY) {
                            save()
                            unsaved = 0
                        }
                        _state.value = State(
                            running = true,
                            checked = checked,
                            total = files.size,
                            matched = matched,
                            noMatch = noMatch,
                            rescan = rescan,
                        )
                    }
                }
                ensureActive()
                failed = !finished
            } finally {
                save()
                _state.value = _state.value.copy(
                    running = false,
                    finished = true,
                    failed = failed,
                    noLibrary = noLibrary,
                )
            }
        }
    }

    /** Stops the scan. What it matched and listed so far stays. */
    fun stop() {
        job?.cancel()
    }

    /** Off the list: matched by hand. */
    fun settled(key: String) {
        if (_unmatched.value.none { it.k == key }) return
        _unmatched.value = _unmatched.value.filterNot { it.k == key }
        save()
    }

    /** Forgets the list (signed out, or another server chosen). */
    fun forgetList() {
        _unmatched.value = emptyList()
        _state.value = State()
        runCatching { file?.delete() }
    }

    private fun save() {
        val f = file ?: return
        runCatching {
            f.parentFile?.mkdirs()
            val tmp = File(f.parentFile, "$FILE.tmp")
            tmp.writeText(PlexJson.json.encodeToString(serializer, _unmatched.value))
            tmp.renameTo(f)
        }
    }
}

/** The match scan of the Plex library. */
object PlexMatchScan : LibraryMatchScan("plex", { PlexLibrary.songs() }, { PlexLibrary.albumArtistOf(it) })
