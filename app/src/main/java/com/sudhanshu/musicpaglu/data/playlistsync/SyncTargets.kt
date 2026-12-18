package com.sudhanshu.musicpaglu.data.playlistsync

import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.canvas.SpotifyToken
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinApi
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinLibrary
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinStore
import com.sudhanshu.musicpaglu.data.model.PlaylistPrivacy
import com.sudhanshu.musicpaglu.data.model.SearchFilter
import com.sudhanshu.musicpaglu.data.model.SearchResult
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.plex.PlexApi
import com.sudhanshu.musicpaglu.data.plex.PlexConfig
import com.sudhanshu.musicpaglu.data.plex.PlexLibrary
import com.sudhanshu.musicpaglu.data.plex.PlexStore
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.sources.TrackMatcher
import com.sudhanshu.musicpaglu.data.spotify.SpotifyLibrary
import com.sudhanshu.musicpaglu.data.spotify.SpotifyLikeSync
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlayedList
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlayedSync
import com.sudhanshu.musicpaglu.data.spotify.SpotifyQueryHashes
import com.sudhanshu.musicpaglu.data.spotify.SpotifyTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * A service playlists can be written to. Every call asks the service and
 * throws when it does not do what was asked.
 */
interface SyncTarget {
    val service: SyncService

    /** Signed in, with somewhere to write. */
    val connected: Boolean

    /** The server written to, for Plex and Jellyfin; blank elsewhere. */
    val server: String get() = ""

    /** The id of the playlist called [name], capitals aside, or null. */
    suspend fun playlistNamed(name: String): String?

    /** This service's id for [song], or null where it is not surely there. */
    suspend fun find(song: SyncSong): String?

    /** The songs this service's search answers [query] with, for a match to be picked from. */
    suspend fun search(query: String): List<Song> = emptyList()

    /** This service's id for a song [search] answered with. */
    fun idOf(song: Song): String? = song.videoId

    /** A new playlist called [name] holding [trackIds]; its id. */
    suspend fun create(name: String, trackIds: List<String>): String

    suspend fun entries(playlistId: String): List<RemoteEntry>

    suspend fun add(playlistId: String, trackIds: List<String>)

    suspend fun remove(playlistId: String, entries: List<RemoteEntry>)

    /** Puts the playlist, which stands as [current], into the order of [wanted]: the same rows. */
    suspend fun reorder(playlistId: String, current: List<RemoteEntry>, wanted: List<RemoteEntry>)

    /** Deletes the playlist from the service. */
    suspend fun delete(playlistId: String)
}

private const val BATCH = 50
private const val SEARCH_LIMIT = 20

/** A Spotify track as a list row; its id is the "spotify:track:" address a playlist holds. */
fun SpotifyTrack.asSyncRow() = Song(
    videoId = SPOTIFY_TRACK_PREFIX + id,
    title = title,
    artist = artist,
    thumbnailUrl = imageUrl,
    albumName = album,
    durationText = durationMs.takeIf { it > 0 }?.let { "%d:%02d".format(it / 60000, it / 1000 % 60) },
)

const val SPOTIFY_TRACK_PREFIX = "spotify:track:"

private fun SyncSong.target() = TrackMatcher.Target(title = title, artist = artist, durationSec = durationSec, album = album)

class YouTubeTarget(private val signedIn: () -> Boolean) : SyncTarget {
    override val service = SyncService.YOUTUBE_MUSIC
    override val connected: Boolean get() = signedIn()

    override suspend fun playlistNamed(name: String): String? =
        YtMusicRepository.userPlaylists().getOrThrow()
            .firstOrNull { it.playlistId != "LM" && it.title.trim().equals(name.trim(), ignoreCase = true) }
            ?.playlistId

    override suspend fun find(song: SyncSong): String? {
        val query = listOf(song.title, song.artist).filter { it.isNotBlank() }.joinToString(" ")
        val results = YtMusicRepository.search(query, SearchFilter.SONGS).getOrThrow()
        return TrackMatcher.best(results.filterIsInstance<SearchResult.Track>().map { it.song }, song.target())?.videoId
    }

    override suspend fun search(query: String): List<Song> =
        YtMusicRepository.search(query, SearchFilter.SONGS).getOrThrow().mapNotNull {
            when (it) {
                is SearchResult.Track -> it.song
                is SearchResult.TopTrack -> it.song
                is SearchResult.Browse -> null
            }
        }.distinctBy { it.videoId }

    override suspend fun create(name: String, trackIds: List<String>): String {
        val id = YtMusicRepository.createPlaylist(name, PlaylistPrivacy.PRIVATE, trackIds.take(BATCH)).getOrThrow()
        add(id, trackIds.drop(BATCH))
        return id
    }

    override suspend fun entries(playlistId: String): List<RemoteEntry> =
        YtMusicRepository.playlistEntries("VL$playlistId").getOrThrow()
            .mapNotNull { song -> song.setVideoId?.let { RemoteEntry(it, song.videoId) } }

    override suspend fun add(playlistId: String, trackIds: List<String>) {
        trackIds.chunked(BATCH).forEach { YtMusicRepository.addToPlaylist(playlistId, it).getOrThrow() }
    }

    override suspend fun remove(playlistId: String, entries: List<RemoteEntry>) {
        entries.chunked(BATCH).forEach { batch ->
            YtMusicRepository.removeFromPlaylist(playlistId, batch.map { it.entryId to it.trackId }).getOrThrow()
        }
    }

    override suspend fun reorder(playlistId: String, current: List<RemoteEntry>, wanted: List<RemoteEntry>) {
        YtMusicRepository.reorderPlaylist(playlistId, current.map { it.entryId }, wanted.map { it.entryId }).getOrThrow()
    }

    override suspend fun delete(playlistId: String) {
        YtMusicRepository.deletePlaylist(playlistId).getOrThrow()
    }
}

/** Spotify, by the web player's own requests: the sign-in here is the web player's. */
class SpotifyTarget : SyncTarget {
    override val service = SyncService.SPOTIFY
    override val connected: Boolean get() = AppSettings.spotifySpdcToken.value.isNotBlank()

    private suspend fun token(): String =
        SpotifyToken.accessToken() ?: throw IOException("The Spotify sign-in could not be renewed")

    override suspend fun playlistNamed(name: String): String? =
        SpotifyLibrary.playlists()
            .firstOrNull { it.id != SpotifyLibrary.LIKED_ID && it.name.trim().equals(name.trim(), ignoreCase = true) }
            ?.id

    override suspend fun find(song: SyncSong): String? = withContext(Dispatchers.IO) {
        val found = SpotifyLikeSync.search(song.title, song.artist, token())
        if (found.uri == null && !found.answered) throw IOException("Spotify would not search")
        found.uri
    }

    override suspend fun search(query: String): List<Song> =
        SpotifyLibrary.search(query, limit = SEARCH_LIMIT).tracks
            .filter { it.id.isNotBlank() }
            .map { it.asSyncRow() }
            .distinctBy { it.videoId }

    override suspend fun create(name: String, trackIds: List<String>): String = withContext(Dispatchers.IO) {
        val id = SpotifyPlayedSync.createPlaylist(name, SpotifyLikeSync.headers(token()))
            ?: throw IOException("Spotify would not make the playlist")
        add(id, trackIds)
        id
    }

    override suspend fun entries(playlistId: String): List<RemoteEntry> =
        SpotifyLibrary.playlistEntries(playlistId).map { (uid, uri) -> RemoteEntry(uid, uri) }

    override suspend fun add(playlistId: String, trackIds: List<String>) {
        trackIds.chunked(BATCH).forEach { batch ->
            change(SpotifyPlayedList.ADD_OPERATION, SpotifyPlayedList::webAdded) {
                SpotifyPlayedList.webAddBody(playlistId, batch, it)
            }
        }
    }

    override suspend fun remove(playlistId: String, entries: List<RemoteEntry>) {
        entries.chunked(BATCH).forEach { batch ->
            change(SpotifyPlayedList.REMOVE_OPERATION, SpotifyPlayedList::webRemoved) {
                SpotifyPlayedList.webRemoveBody(playlistId, batch.map { entry -> entry.entryId }, it)
            }
        }
    }

    override suspend fun reorder(playlistId: String, current: List<RemoteEntry>, wanted: List<RemoteEntry>) {
        movesBetween(current, wanted).forEach { move ->
            change(SpotifyQueryHashes.MOVE_IN_PLAYLIST, SpotifyPlayedList::webMoved) {
                SpotifyPlayedList.webMoveBody(playlistId, move.entry.entryId, move.after?.entryId, it)
            }
        }
    }

    override suspend fun delete(playlistId: String): Unit = withContext(Dispatchers.IO) {
        if (!SpotifyPlayedSync.deletePlaylist(playlistId, SpotifyLikeSync.headers(token()))) {
            throw IOException("Spotify would not delete the playlist")
        }
    }

    /** The signed-in account's name, to tell its own playlists from the ones it follows. */
    suspend fun accountName(): String? = withContext(Dispatchers.IO) {
        SpotifyPlayedSync.accountName(SpotifyLikeSync.headers(token()))
    }

    private suspend fun change(
        operation: String,
        read: (String) -> SpotifyPlayedList.Answer,
        body: (hash: String) -> String,
    ): Unit = withContext(Dispatchers.IO) {
        val headers = SpotifyLikeSync.headers(token())
        if ("Client-Token" !in headers) throw IOException("No Spotify client token")
        // A rebuilt web player retires the old hash: look it up again once.
        for (retry in listOf(false, true)) {
            val (code, answer) = SpotifyPlayedSync.pathfinder(body(SpotifyQueryHashes.hash(operation, forceRefresh = retry)), headers)
            if (answer == null) throw IOException("Spotify answered $code")
            val result = read(answer) as? SpotifyPlayedList.Answer.Refused ?: return@withContext
            if (!result.staleHash || retry) throw IOException("Spotify refused: ${result.reason}")
        }
    }
}

class PlexTarget : SyncTarget {
    override val service = SyncService.PLEX
    override val connected: Boolean get() = PlexStore.signedIn.value && PlexStore.choice.value != null
    override val server: String get() = PlexStore.serverId.orEmpty()

    private var finder: LibraryFinder? = null

    override suspend fun playlistNamed(name: String): String? =
        PlexLibrary.loadPlaylists().firstOrNull { it.title.trim().equals(name.trim(), ignoreCase = true) }?.ratingKey

    override suspend fun find(song: SyncSong): String? {
        val library = finder ?: LibraryFinder(PlexLibrary.songs()).also { finder = it }
        return library.find(song)?.let { PlexConfig.ratingKeyOf(it.videoId) }
    }

    override suspend fun search(query: String): List<Song> {
        val library = finder ?: LibraryFinder(PlexLibrary.songs()).also { finder = it }
        return library.search(query, SEARCH_LIMIT)
    }

    override fun idOf(song: Song): String? = PlexConfig.ratingKeyOf(song.videoId)

    override suspend fun create(name: String, trackIds: List<String>): String = withContext(Dispatchers.IO) {
        if (trackIds.isEmpty()) throw IOException("A Plex playlist cannot start empty")
        val made = PlexApi.send("POST", plexCreatePath(server, name, trackIds.take(BATCH)))
        val id = plexCreatedKey(made) ?: throw IOException("Plex did not say which playlist it made")
        add(id, trackIds.drop(BATCH))
        // For its card to be there when the Playlists page is next looked at.
        runCatching { PlexLibrary.loadPlaylists() }
        id
    }

    override suspend fun entries(playlistId: String): List<RemoteEntry> = withContext(Dispatchers.IO) {
        parsePlexEntries(PlexApi.get("/playlists/$playlistId/items"))
    }

    override suspend fun add(playlistId: String, trackIds: List<String>): Unit = withContext(Dispatchers.IO) {
        trackIds.chunked(BATCH).forEach { PlexApi.send("PUT", plexAddPath(server, playlistId, it)) }
    }

    override suspend fun remove(playlistId: String, entries: List<RemoteEntry>): Unit = withContext(Dispatchers.IO) {
        entries.forEach { PlexApi.send("DELETE", "/playlists/$playlistId/items/${it.entryId}") }
    }

    override suspend fun reorder(playlistId: String, current: List<RemoteEntry>, wanted: List<RemoteEntry>): Unit =
        withContext(Dispatchers.IO) {
            movesBetween(current, wanted).forEach { move ->
                val after = move.after?.let { "?after=${it.entryId}" }.orEmpty()
                PlexApi.send("PUT", "/playlists/$playlistId/items/${move.entry.entryId}/move$after")
            }
        }

    override suspend fun delete(playlistId: String): Unit = withContext(Dispatchers.IO) {
        PlexApi.send("DELETE", "/playlists/$playlistId")
        // For its card to go.
        runCatching { PlexLibrary.loadPlaylists() }
    }
}

class JellyfinTarget : SyncTarget {
    override val service = SyncService.JELLYFIN
    override val connected: Boolean get() = JellyfinStore.signedIn.value
    override val server: String get() = JellyfinStore.serverId.orEmpty()

    private var finder: LibraryFinder? = null

    override suspend fun playlistNamed(name: String): String? =
        JellyfinLibrary.loadPlaylists().firstOrNull { it.name.trim().equals(name.trim(), ignoreCase = true) }?.id

    override suspend fun find(song: SyncSong): String? {
        val library = finder ?: LibraryFinder(JellyfinLibrary.songs()).also { finder = it }
        return library.find(song)?.let { JellyfinConfig.itemIdOf(it.videoId) }
    }

    override suspend fun search(query: String): List<Song> {
        val library = finder ?: LibraryFinder(JellyfinLibrary.songs()).also { finder = it }
        return library.search(query, SEARCH_LIMIT)
    }

    override fun idOf(song: Song): String? = JellyfinConfig.itemIdOf(song.videoId)

    override suspend fun create(name: String, trackIds: List<String>): String = withContext(Dispatchers.IO) {
        val made = JellyfinApi.send("POST", "/Playlists", jellyfinCreateBody(name, trackIds.take(BATCH), JellyfinApi.userId()))
        val id = jellyfinCreatedId(made) ?: throw IOException("Jellyfin did not say which playlist it made")
        add(id, trackIds.drop(BATCH))
        runCatching { JellyfinLibrary.loadPlaylists() }
        id
    }

    override suspend fun entries(playlistId: String): List<RemoteEntry> = withContext(Dispatchers.IO) {
        parseJellyfinEntries(JellyfinApi.get("/Playlists/$playlistId/Items?userId=${JellyfinApi.userId()}"))
    }

    override suspend fun add(playlistId: String, trackIds: List<String>): Unit = withContext(Dispatchers.IO) {
        trackIds.chunked(BATCH).forEach { batch ->
            JellyfinApi.send("POST", "/Playlists/$playlistId/Items?ids=${batch.joinToString(",")}&userId=${JellyfinApi.userId()}")
        }
    }

    override suspend fun remove(playlistId: String, entries: List<RemoteEntry>): Unit = withContext(Dispatchers.IO) {
        entries.chunked(BATCH).forEach { batch ->
            JellyfinApi.send("DELETE", "/Playlists/$playlistId/Items?entryIds=${batch.joinToString(",") { it.entryId }}")
        }
    }

    override suspend fun reorder(playlistId: String, current: List<RemoteEntry>, wanted: List<RemoteEntry>): Unit =
        withContext(Dispatchers.IO) {
            // Jellyfin moves a row to a number, so the list is kept as it goes.
            val rows = current.toMutableList()
            movesBetween(current, wanted).forEach { move ->
                rows.remove(move.entry)
                val to = move.after?.let { rows.indexOf(it) + 1 } ?: 0
                rows.add(to, move.entry)
                JellyfinApi.send("POST", "/Playlists/$playlistId/Items/${move.entry.entryId}/Move/$to")
            }
        }

    override suspend fun delete(playlistId: String): Unit = withContext(Dispatchers.IO) {
        JellyfinApi.send("DELETE", "/Items/$playlistId")
        runCatching { JellyfinLibrary.loadPlaylists() }
    }
}

/** Finds a song in a server's own library: the same title first, then the app's matcher over those. */
class LibraryFinder(private val songs: List<Song>) {
    private val named = songs.map { plain(it.title) to it }

    /** The songs whose title and artist hold every word of [query], at most [limit]. */
    fun search(query: String, limit: Int): List<Song> {
        val words = query.split(' ').map(::plain).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        return songs.asSequence()
            .filter { song -> plain(song.title + song.artist).let { text -> words.all { it in text } } }
            .take(limit)
            .toList()
    }

    fun find(song: SyncSong): Song? {
        val wanted = plain(song.title.substringBefore('(').substringBefore('[').substringBefore(" - "))
        if (wanted.isEmpty()) return null
        return TrackMatcher.best(named.filter { wanted in it.first }.map { it.second }, song.target())
    }

    private fun plain(text: String) = text.lowercase().filter(Char::isLetterOrDigit)
}
