package com.sudhanshu.musicpaglu.data.jellyfin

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
 * The Jellyfin music libraries as Dial's song rows, built as
 * [com.sudhanshu.musicpaglu.data.plex.PlexLibrary] is: one whole list of songs,
 * read a page of [JellyfinConfig.PAGE_SIZE] at a time from each library
 * chosen, kept in memory and on disk ([FILE], compact). The disk copy opens
 * the page at once on the next launch; a copy older than [STALE_MS] is read
 * again in the background, and [version] moves when a new one lands.
 */
object JellyfinLibrary {
    private const val STALE_MS = 30 * 60 * 1000L
    private const val DIR = "jellyfin"
    private const val FILE = "library.json"

    @Serializable
    private data class Stored(
        val serverId: String,
        val userId: String,
        val libraries: List<String>,
        val savedAt: Long,
        val tracks: List<JellyfinTrack>,
    )

    private data class Key(val serverId: String, val userId: String, val libraries: List<String>)

    private data class Held(val key: Key, val loadedAt: Long, val songs: List<Song>)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var dir: File? = null

    @Volatile private var held: Held? = null
    private var refreshing: Job? = null
    @Volatile private var playlistsAsked = false

    /** Item id to the album's own artist, for the match scan's album batches. */
    private val albumArtists = ConcurrentHashMap<String, String>()

    private val _version = MutableStateFlow(0)

    /** Moves each time a fresh listing replaces the one held. */
    val version: StateFlow<Int> = _version.asStateFlow()

    private val _playlists = MutableStateFlow<List<JellyfinPlaylist>>(emptyList())

    /** The user's music playlists, read with the library. Read-only in Dial. */
    val playlists: StateFlow<List<JellyfinPlaylist>> = _playlists.asStateFlow()

    fun init(context: Context) {
        dir = File(context.filesDir, DIR)
    }

    private fun currentKey(): Key? {
        val a = JellyfinStore.account?.takeIf { it.token.isNotBlank() } ?: return null
        return Key(a.serverId, a.userId, a.libraries.sorted())
    }

    /** The songs in hand, without asking anything: empty until the library is first read. */
    fun songsInHand(): List<Song> {
        val key = currentKey() ?: return emptyList()
        return held?.takeIf { it.key == key }?.songs.orEmpty()
    }

    /**
     * Every song in the chosen libraries: the copy in hand, or on disk, or
     * read from the server when there is neither. A stale copy is answered
     * at once and read again behind it.
     */
    suspend fun songs(): List<Song> = withContext(Dispatchers.IO) {
        val key = currentKey() ?: return@withContext emptyList()
        var fetched = false
        val current = mutex.withLock {
            held?.takeIf { it.key == key }
                ?: readDisk(key)?.also { held = it }
                ?: fetch(key).also {
                    held = it
                    fetched = true
                }
        }
        // A first read from the server: what counts it (Settings) shows it.
        if (fetched) _version.value += 1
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
            val key = currentKey() ?: return@launch
            runCatching {
                val fresh = fetch(key)
                mutex.withLock { held = fresh }
                _version.value += 1
                loadPlaylists()
            }.onFailure { JellyfinLog.w("Library refresh failed: ${it.javaClass.simpleName}") }
        }
    }

    /** The album artist of the Jellyfin song [song], where the library says. */
    fun albumArtistOf(song: Song): String? =
        song.localUri?.let(JellyfinConfig::parseUri)?.let { albumArtists[it.second] }

    suspend fun loadPlaylists(): List<JellyfinPlaylist> = withContext(Dispatchers.IO) {
        val list = JellyfinApi.readAll(idOf = JellyfinPlaylist::id) { start, limit -> JellyfinApi.playlistsPage(start, limit) }
        _playlists.value = list
        list
    }

    /**
     * The user's favourite songs in the chosen libraries, read from the server
     * each time, for "Sync likes to library".
     */
    suspend fun likedSongs(): List<Song> = withContext(Dispatchers.IO) {
        val key = currentKey() ?: return@withContext emptyList()
        val parents: List<String?> = key.libraries.ifEmpty {
            JellyfinApi.musicViews().map { it.id }.ifEmpty { listOf<String?>(null) }
        }
        parents.flatMap { parent ->
            JellyfinApi.readAll(idOf = JellyfinTrack::id) { start, limit -> JellyfinApi.favoriteTracksPage(parent, start, limit) }
        }.distinctBy { it.id }.map { JellyfinJson.songOf(it, key.serverId) }
    }

    /** The songs of playlist [id], in its order. */
    suspend fun playlistSongs(id: String): List<Song> = withContext(Dispatchers.IO) {
        val serverId = JellyfinStore.serverId ?: return@withContext emptyList()
        // A playlist may hold a song twice; each is kept, in its place.
        val tracks = ArrayList<JellyfinTrack>()
        var start = 0
        while (true) {
            val page = JellyfinApi.playlistTracksPage(id, start, JellyfinConfig.PAGE_SIZE)
            tracks += page.items
            start += JellyfinConfig.PAGE_SIZE
            if (page.rows == 0 || page.rows < JellyfinConfig.PAGE_SIZE || start >= page.total || start > 50_000) break
        }
        tracks.map { JellyfinJson.songOf(it, serverId, JellyfinConfig.playlistPageId(id)) }
    }

    /** Drops the library from memory and disk: signed out, or other libraries chosen. */
    fun clear() {
        refreshing?.cancel()
        held = null
        albumArtists.clear()
        _playlists.value = emptyList()
        playlistsAsked = false
        runCatching { dir?.let { File(it, FILE).delete() } }
        _version.value += 1
    }

    private suspend fun fetch(key: Key): Held = withContext(Dispatchers.IO) {
        val parents: List<String?> = key.libraries.ifEmpty {
            // All of the user's music libraries; none named (an old server): the whole of it.
            JellyfinApi.musicViews().map { it.id }.ifEmpty { listOf<String?>(null) }
        }
        val tracks = parents.flatMap { parent ->
            JellyfinApi.readAll(idOf = JellyfinTrack::id) { start, limit -> JellyfinApi.tracksPage(parent, start, limit) }
        }.distinctBy { it.id }
        JellyfinLog.i("Library read: ${tracks.size} songs in ${parents.size} libraries")
        val now = System.currentTimeMillis()
        writeDisk(Stored(key.serverId, key.userId, key.libraries, now, tracks))
        held(key, now, tracks)
    }

    private fun held(key: Key, at: Long, tracks: List<JellyfinTrack>): Held {
        tracks.forEach { t -> t.albumArtist?.let { albumArtists[t.id] = it } }
        return Held(key, at, tracks.map { JellyfinJson.songOf(it, key.serverId) })
    }

    private fun readDisk(key: Key): Held? = runCatching {
        val file = dir?.let { File(it, FILE) }?.takeIf { it.exists() } ?: return null
        val stored = JellyfinJson.json.decodeFromString(Stored.serializer(), file.readText())
        if (Key(stored.serverId, stored.userId, stored.libraries.sorted()) != key) return null
        held(key, stored.savedAt, stored.tracks)
    }.getOrNull()

    private fun writeDisk(stored: Stored) {
        runCatching {
            val folder = dir ?: return
            folder.mkdirs()
            val tmp = File(folder, "$FILE.tmp")
            tmp.writeText(JellyfinJson.json.encodeToString(Stored.serializer(), stored))
            tmp.renameTo(File(folder, FILE))
        }
    }
}
