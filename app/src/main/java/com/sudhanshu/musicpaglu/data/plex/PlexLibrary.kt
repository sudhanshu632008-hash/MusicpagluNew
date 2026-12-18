package com.sudhanshu.musicpaglu.data.plex

import android.content.Context
import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * The chosen Plex music library as Dial's song rows.
 *
 * The Library's pages (Songs, Artists, Albums, the Library tab's deal) are
 * built from one whole list of songs, as the device's library is. So the
 * tracks are read from the server a page of [PAGE_SIZE] at a time, kept in
 * memory and on disk ([FILE], compact), and the disk copy is what opens the
 * page at once on the next launch. A copy older than [STALE_MS] is read again
 * in the background; [version] moves when a new one lands, and the open page
 * is listed again.
 */
object PlexLibrary {
    private const val PAGE_SIZE = 1000
    private const val STALE_MS = 30 * 60 * 1000L
    private const val DIR = "plex"
    private const val FILE = "library.json"

    @Serializable
    private data class Stored(
        val serverId: String,
        val sectionKey: String,
        val savedAt: Long,
        val tracks: List<PlexTrack>,
    )

    private data class Held(val serverId: String, val sectionKey: String, val loadedAt: Long, val songs: List<Song>)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var dir: File? = null

    @Volatile private var held: Held? = null
    private var refreshing: Job? = null
    @Volatile private var playlistsAsked = false

    /** ratingKey to the file's part key, for [com.sudhanshu.musicpaglu.playback.PlexDataSource]. */
    private val partKeys = ConcurrentHashMap<String, String>()

    /** ratingKey to the album's own artist, for the match scan's album batches. */
    private val albumArtists = ConcurrentHashMap<String, String>()

    private val _version = MutableStateFlow(0)

    /** Moves each time a fresh listing replaces the one held. */
    val version: StateFlow<Int> = _version.asStateFlow()

    private val _playlists = MutableStateFlow<List<PlexPlaylist>>(emptyList())

    /** The server's music playlists, read with the library. */
    val playlists: StateFlow<List<PlexPlaylist>> = _playlists.asStateFlow()

    fun init(context: Context) {
        dir = File(context.filesDir, DIR)
    }

    /** The songs in hand, without asking anything: empty until the library is first read. */
    fun songsInHand(): List<Song> {
        val choice = PlexStore.choice.value ?: return emptyList()
        return held?.takeIf { it.serverId == choice.serverId && it.sectionKey == choice.sectionKey }?.songs.orEmpty()
    }

    /**
     * Every song in the library: the copy in hand, or on disk, or read from
     * the server when there is neither. A stale copy is answered at once and
     * read again behind it.
     */
    suspend fun songs(): List<Song> = withContext(Dispatchers.IO) {
        // Off the main thread: the disk copy of a big library is megabytes of JSON.
        val choice = PlexStore.choice.value ?: return@withContext emptyList()
        val current = mutex.withLock {
            held?.takeIf { it.serverId == choice.serverId && it.sectionKey == choice.sectionKey }
                ?: readDisk(choice)?.also { held = it }
                ?: fetch(choice).also { held = it }
        }
        if (System.currentTimeMillis() - current.loadedAt > STALE_MS) refreshInBackground()
        if (!playlistsAsked) {
            playlistsAsked = true
            scope.launch { runCatching { loadPlaylists() } }
        }
        current.songs
    }

    /** Reads the library from the server again now, behind whatever is shown. */
    fun refreshInBackground() {
        if (refreshing?.isActive == true) return
        refreshing = scope.launch {
            val choice = PlexStore.choice.value ?: return@launch
            runCatching {
                val fresh = fetch(choice)
                mutex.withLock { held = fresh }
                _version.value += 1
                loadPlaylists()
            }
        }
    }

    /**
     * The songs the listener likes in Plex: rated four stars or more
     * ([PlexJson.LIKED_RATING]). Read from the server each time, for
     * "Sync likes to library". The server is asked for rated tracks only;
     * the rating is checked here too, for a server that ignores the filter.
     */
    suspend fun likedSongs(): List<Song> = withContext(Dispatchers.IO) {
        val choice = PlexStore.choice.value ?: return@withContext emptyList()
        readAllPages("/library/sections/${choice.sectionKey}/all?type=10&userRating%3E%3E=7")
            .filter(PlexJson::liked)
            .map { PlexJson.songOf(it, choice.serverId) }
    }

    fun partKey(ratingKey: String): String? = partKeys[ratingKey]

    /** The album artist of the Plex song [song], where the library says. */
    fun albumArtistOf(song: Song): String? =
        song.localUri?.let(PlexConfig::parseUri)?.let { albumArtists[it.second] }

    fun rememberPartKey(ratingKey: String, partKey: String) {
        partKeys[ratingKey] = partKey
    }

    suspend fun loadPlaylists(): List<PlexPlaylist> = withContext(Dispatchers.IO) {
        val list = PlexJson.parsePlaylists(PlexApi.get("/playlists?playlistType=audio")).items
        _playlists.value = list
        list
    }

    /** The songs of playlist [ratingKey], in its order. */
    suspend fun playlistSongs(ratingKey: String): List<Song> = withContext(Dispatchers.IO) {
        val serverId = PlexStore.serverId ?: return@withContext emptyList()
        val tracks = readAllPages("/playlists/$ratingKey/items")
        tracks.onEach { t -> t.partKey?.let { partKeys[t.ratingKey] = it } }
            .map { PlexJson.songOf(it, serverId, PlexConfig.playlistPageId(ratingKey)) }
    }

    /** Drops the library from memory and disk: signed out, or another server chosen. */
    fun clear() {
        refreshing?.cancel()
        held = null
        partKeys.clear()
        albumArtists.clear()
        _playlists.value = emptyList()
        playlistsAsked = false
        runCatching { dir?.let { File(it, FILE).delete() } }
        _version.value += 1
    }

    private suspend fun fetch(choice: PlexStore.Choice): Held = withContext(Dispatchers.IO) {
        val tracks = readAllPages("/library/sections/${choice.sectionKey}/all?type=10&sort=addedAt:desc")
        writeDisk(Stored(choice.serverId, choice.sectionKey, System.currentTimeMillis(), tracks))
        held(choice, System.currentTimeMillis(), tracks)
    }

    private fun readAllPages(path: String): List<PlexTrack> {
        val out = ArrayList<PlexTrack>()
        var start = 0
        while (true) {
            val page = PlexJson.parseTracks(
                PlexApi.get(
                    path,
                    mapOf(
                        "X-Plex-Container-Start" to start.toString(),
                        "X-Plex-Container-Size" to PAGE_SIZE.toString(),
                    ),
                ),
            )
            out += page.items
            start += PAGE_SIZE
            if (page.items.isEmpty() || start >= page.totalSize) break
        }
        return out.distinctBy { it.ratingKey }
    }

    private fun held(choice: PlexStore.Choice, at: Long, tracks: List<PlexTrack>): Held {
        tracks.forEach { t ->
            t.partKey?.let { partKeys[t.ratingKey] = it }
            t.albumArtist?.let { albumArtists[t.ratingKey] = it }
        }
        return Held(choice.serverId, choice.sectionKey, at, tracks.map { PlexJson.songOf(it, choice.serverId) })
    }

    private fun readDisk(choice: PlexStore.Choice): Held? = runCatching {
        val file = dir?.let { File(it, FILE) }?.takeIf { it.exists() } ?: return null
        val stored = PlexJson.json.decodeFromString(Stored.serializer(), file.readText())
        if (stored.serverId != choice.serverId || stored.sectionKey != choice.sectionKey) return null
        held(choice, stored.savedAt, stored.tracks)
    }.getOrNull()

    private fun writeDisk(stored: Stored) {
        runCatching {
            val folder = dir ?: return
            folder.mkdirs()
            val tmp = File(folder, "$FILE.tmp")
            tmp.writeText(PlexJson.json.encodeToString(Stored.serializer(), stored))
            tmp.renameTo(File(folder, FILE))
        }
    }
}
