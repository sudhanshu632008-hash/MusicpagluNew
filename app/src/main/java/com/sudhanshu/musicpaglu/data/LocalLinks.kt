package com.sudhanshu.musicpaglu.data

import android.content.Context
import android.content.SharedPreferences
import com.sudhanshu.musicpaglu.data.model.ArtistRef
import com.sudhanshu.musicpaglu.data.model.SearchFilter
import com.sudhanshu.musicpaglu.data.model.SearchResult
import com.sudhanshu.musicpaglu.data.innertube.UploadedTracks
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.sources.TrackMatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * A file on the device tied to its track on YouTube Music, so the file can
 * open its artist and album there: the song menu's Open artist and Open
 * album, and holding the cover in the player.
 *
 * A file's tags carry names, never YouTube Music's ids, so nothing on the
 * device could ever lead there before. A link is made three ways:
 * - from the All library, where a file and a YouTube Music track were found
 *   to be the same song ([learn]) — no network at all;
 * - by looking the file up ([resolve]) the first time its menu or the player
 *   needs it, accepted only when [TrackMatcher] calls it the same recording;
 * - by hand, picking the track from a search ([candidates], [link]).
 *
 * Keyed by the file's content uri, which is this device's own, so links are
 * kept apart from the settings a backup carries.
 */
object LocalLinks {
    data class Link(
        val videoId: String,
        val artistId: String?,
        val albumId: String?,
        val artists: List<ArtistRef> = emptyList(),
    )

    private const val PREF_NAME = "local_links"
    private const val KEY_LINKS = "links"
    private const val CANDIDATES = 8

    private var prefs: SharedPreferences? = null

    private val _links = MutableStateFlow<Map<String, Link>>(emptyMap())

    /** A file's content uri to its link. */
    val links: StateFlow<Map<String, Link>> = _links.asStateFlow()

    /** Files looked up this run and not found, so a menu doesn't search again. */
    private val missed = ConcurrentHashMap.newKeySet<String>()

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs = p
        _links.value = runCatching { read(p.getString(KEY_LINKS, null)) }.getOrDefault(emptyMap())
        // What only YouTube Music can answer about a song (its counts, its
        // comments) is asked for a matched file's song there.
        YouTubeTwin.resolver = { song -> linkFor(song)?.videoId }
        YouTubeTwin.changes = links
        // A Spotify song matched by hand plays as that song wherever it is listed.
        com.sudhanshu.musicpaglu.data.spotify.SpotifyImporter.pinned = { track ->
            spotifyLink(track.id)?.let { link ->
                Song(
                    videoId = link.videoId,
                    title = track.title,
                    artist = track.artist,
                    thumbnailUrl = track.imageUrl,
                    albumName = track.album,
                    durationText = track.durationMs.takeIf { it > 0 }?.let { ms -> "%d:%02d".format(ms / 60000, ms / 1000 % 60) },
                    artistId = link.artistId,
                    albumId = link.albumId,
                    artists = link.artists,
                )
            }
        }
        // A song fix keeps the song it is used as (see SongMetadataFixes.Details.linkedVideoId),
        // and goes where links don't: a backup restored, another device synced.
        // Its link is made here wherever there is none.
        writeScope.launch {
            SongMetadataFixes.fixes.collect { fixes ->
                // In one step with the links as they are: a link made by hand
                // meanwhile (with all its ids) is not written over.
                var added = false
                _links.update { current ->
                    val adopted = adopted(current, fixes)
                    added = adopted.isNotEmpty()
                    if (added) current + adopted else current
                }
                if (added) persist()
            }
        }
    }

    /**
     * The links [fixes] are used as that [current] doesn't have: a file's or
     * an upload's, by the key it is fixed under. A song linked already keeps
     * its link. Pure.
     */
    internal fun adopted(current: Map<String, Link>, fixes: Map<String, SongMetadataFixes.Fix>): Map<String, Link> =
        fixes.mapNotNull { (key, fix) ->
            val videoId = fix.details.linkedVideoId ?: return@mapNotNull null
            val linkKey = linkKeyOfFix(key)
            if (linkKey in current) return@mapNotNull null
            // The found artist and album, where they were kept: otherwise
            // they are looked up when the song is next opened (see [resolve]).
            linkKey to Link(videoId, fix.details.artistId, fix.details.albumId)
        }.toMap()

    /** The key a song fixed under [fixKey] (SongMetadataFixes.keyOf) is linked by: a file's uri, or an upload's id. */
    internal fun linkKeyOfFix(fixKey: String): String = if (':' in fixKey) fixKey else UPLOAD_PREFIX + fixKey

    /**
     * [file] as the YouTube Music song it is matched to, for what is done to
     * a song there: a like, a save to a playlist, a share. The file's own
     * title and cover stay; its id is the song's, and it is no longer a file.
     * Null for a file with no match, and for anything that is not a file.
     */
    fun twinOf(file: Song): Song? {
        val link = linkFor(file) ?: return null
        return file.linkedTo(link).copy(videoId = link.videoId, localUri = null, localPath = null)
    }

    private const val UPLOAD_PREFIX = "upload:"

    /** A Spotify song's key: its Spotify track id after this. */
    internal const val SPOTIFY_PREFIX = "spotify-track:"

    /** The YouTube Music song picked by hand for the Spotify track [trackId], or null. */
    fun spotifyLink(trackId: String): Link? = _links.value[SPOTIFY_PREFIX + trackId]

    /**
     * Ties the Spotify track [trackId] to [track]: Spotify pages then play
     * that YouTube Music song for it, with its likes, comments and the rest
     * ([com.sudhanshu.musicpaglu.data.spotify.SpotifyImporter.pinned]).
     */
    fun linkSpotify(trackId: String, track: Song) {
        put(mapOf(SPOTIFY_PREFIX + trackId to track.toLink()))
    }

    // The file each song is matched from, built again only when the links change.
    @Volatile
    private var byVideo: Pair<Map<String, Link>, Map<String, String>> = emptyMap<String, Link>() to emptyMap()

    // The files the last read of the device found. A link outlives a file
    // deleted from under it, and a content uri cannot be checked off the disk.
    @Volatile
    private var present: Set<String> = emptySet()

    /** Called with every file a read of the device found. */
    fun seen(files: Collection<String>) {
        present = files.toHashSet()
    }

    /**
     * The file matched to the YouTube Music song [videoId], or null. A song
     * that is on the device plays from there wherever it is opened from: an
     * album page, a search, a radio. Only a file the device was last seen to
     * hold.
     */
    fun fileFor(videoId: String): String? = fileKeyFor(videoId)?.takeIf { it in present }

    private fun fileKeyFor(videoId: String): String? {
        val links = _links.value
        if (links.isEmpty()) return null
        val cached = byVideo
        val map = if (cached.first === links) {
            cached.second
        } else {
            HashMap<String, String>(links.size).also { out ->
                // Files only: an upload is not played from here.
                links.forEach { (key, link) ->
                    if (!key.startsWith(UPLOAD_PREFIX) && !key.startsWith(SPOTIFY_PREFIX)) out.putIfAbsent(link.videoId, key)
                }
            }.also { byVideo = links to it }
        }
        return map[videoId]
    }

    /** The key a file is linked by: its content uri. Null for anything that isn't a file of the listener's own. */
    fun keyOf(song: Song): String? = song.localUri?.takeUnless { song.hasYouTubeId() }

    /**
     * The key [song] is matched by: a file's ([keyOf]), or a track the
     * listener uploaded to their YouTube Music library. An upload has an id
     * of its own, but no likes or comments, and it is matched to the
     * catalogue's song for those (Song fixes, Find this song's details).
     */
    fun linkKeyOf(song: Song): String? = keyOf(song) ?: (UPLOAD_PREFIX + song.videoId).takeIf {
        song.localUri == null && (it in _links.value || UploadedTracks.contains(song.videoId))
    }

    fun linkFor(song: Song): Link? = linkKeyOf(song)?.let { _links.value[it] }

    /** [song] carrying its link's artist and album, when it has one. */
    fun apply(song: Song): Song = linkFor(song)?.let { song.linkedTo(it) } ?: song

    /** Ties [file] to [track], replacing any link it had. */
    fun link(file: Song, track: Song) {
        val key = linkKeyOf(file) ?: return
        missed -= key
        put(mapOf(key to track.toLink()))
        // A song fix used as a song follows a pick made by hand since.
        SongMetadataFixes.keyOf(file)?.let { SongMetadataFixes.relink(it, track.videoId) }
    }

    fun unlink(file: Song) {
        val key = linkKeyOf(file) ?: return
        // Let go for good: a song fix made with the link doesn't make it again.
        SongMetadataFixes.keyOf(file)?.let { SongMetadataFixes.relink(it, null) }
        if (key !in _links.value) return
        _links.update { it - key }
        persist()
    }

    /**
     * Links each file in [groups] to the YouTube Music copy of the same song,
     * where that copy says where its artist or album is. A file already
     * linked keeps its link: it may have been picked by hand.
     */
    fun learn(groups: List<DuplicateGroup>) {
        val current = _links.value
        val found = HashMap<String, Link>()
        groups.forEach { group ->
            val file = group.fileCopy ?: return@forEach
            val track = group.youTubeCopy ?: return@forEach
            val key = keyOf(file) ?: return@forEach
            if (key in current || (track.artistId == null && track.albumId == null)) return@forEach
            found[key] = track.toLink()
        }
        if (found.isNotEmpty()) put(found)
    }

    /**
     * [file]'s link, looking the file up on YouTube Music when it has none:
     * a search on its title and artist, held to [TrackMatcher]'s standard of
     * the same recording. Null when nothing passes, or the network is out.
     */
    suspend fun resolve(file: Song): Link? {
        linkFor(file)?.let { link ->
            if (link.albumId != null && link.artistId != null) return link
            val track = Song(
                videoId = link.videoId,
                title = file.title,
                artist = file.artist,
                thumbnailUrl = null,
                artistId = link.artistId,
                albumId = link.albumId,
                artists = link.artists,
            )
            val filled = runCatching { withIds(track) }.getOrNull() ?: return link
            if (filled.albumId == link.albumId && filled.artistId == link.artistId) return link
            link(file, filled)
            return linkFor(file)
        }
        val key = keyOf(file) ?: return null
        if (key in missed) return null
        val target = TrackMatcher.targetOf(file)
        for (query in TrackMatcher.queries(target).take(2)) {
            val result = YtMusicRepository.search(query, SearchFilter.SONGS)
            val candidates = result.getOrNull()?.tracks() ?: return null
            val match = TrackMatcher.best(candidates, target) ?: continue
            link(file, withIds(match))
            return linkFor(file)
        }
        missed += key
        return null
    }

    /** What a look for [file]'s song on YouTube Music found: see [lookUp]. */
    sealed interface Lookup {
        /** The same recording, by [TrackMatcher]'s standard: linked. */
        data class Matched(val link: Link) : Lookup

        /** One part in doubt and every other part the same: for the listener to judge. */
        data class Unsure(val candidate: Song, val doubt: TrackMatcher.Doubt) : Lookup

        /** Nothing near enough to show. */
        data object None : Lookup

        /** The search did not answer: no network, or YouTube Music refused. */
        data object Failed : Lookup
    }

    /**
     * Looks [file] up on YouTube Music, as [resolve] does, and links it when
     * a song there is the same recording. Where none is, answers with the
     * nearest song that has only one part in doubt ([TrackMatcher.doubt]),
     * and links nothing: the library scan shows those for the listener to
     * accept or refuse.
     */
    suspend fun lookUp(file: Song): Lookup =
        lookUpWith(file, { query -> YtMusicRepository.search(query, SearchFilter.SONGS) }, ::withIds)

    /**
     * [lookUp], asking YouTube Music through [search] and filling a match's
     * ids through [ids]: a library scan passes its own signed-out, paced
     * calls (see [com.sudhanshu.musicpaglu.data.plex.PlexMatchScan]).
     */
    suspend fun lookUpWith(
        file: Song,
        search: suspend (String) -> Result<List<SearchResult>>,
        ids: suspend (Song) -> Song,
    ): Lookup {
        linkFor(file)?.let { return Lookup.Matched(it) }
        val key = keyOf(file) ?: return Lookup.None
        val target = TrackMatcher.targetOf(file)
        var unsure: Lookup.Unsure? = null
        for (query in TrackMatcher.queries(target).take(2)) {
            val candidates = search(query).getOrNull()?.tracks()
                ?: return unsure ?: Lookup.Failed
            val match = TrackMatcher.best(candidates, target)
            if (match != null && TrackMatcher.matchedOnVideoDrift(match, target)) {
                // The best there is, and its run time is well out: not linked unasked.
                return Lookup.Unsure(match, TrackMatcher.Doubt.RUNTIME)
            }
            if (match != null) {
                link(file, ids(match))
                return linkFor(file)?.let { Lookup.Matched(it) } ?: Lookup.None
            }
            if (unsure == null) {
                unsure = candidates.take(CANDIDATES).firstNotNullOfOrNull { candidate ->
                    TrackMatcher.doubt(candidate, target)?.let { Lookup.Unsure(candidate, it) }
                }
            }
        }
        if (unsure == null) missed += key
        return unsure ?: Lookup.None
    }

    /** YouTube Music's songs for [file]'s title and artist, best first, for linking by hand. */
    suspend fun candidates(file: Song): Result<List<Song>> {
        val query = TrackMatcher.queries(TrackMatcher.targetOf(file)).firstOrNull()
            ?: return Result.success(emptyList())
        return YtMusicRepository.search(query, SearchFilter.SONGS).map { it.tracks().take(CANDIDATES) }
    }

    /** [track] with its artist and album ids, asking for them when the search row left them off. */
    suspend fun withIds(track: Song): Song = withIdsFrom(track) { YtMusicRepository.trackLinks(it) }

    /** [withIds], asking for the ids through [ask]. */
    suspend fun withIdsFrom(track: Song, ask: suspend (String) -> Result<Song>): Song {
        if (track.artistId != null && track.albumId != null) return track
        val links = ask(track.videoId).getOrNull() ?: return track
        return track.copy(
            artistId = track.artistId ?: links.artistId,
            albumId = track.albumId ?: links.albumId,
            albumName = track.albumName ?: links.albumName,
            artists = track.artists.ifEmpty { links.artists },
        )
    }

    private fun List<SearchResult>.tracks(): List<Song> = mapNotNull {
        when (it) {
            is SearchResult.Track -> it.song
            is SearchResult.TopTrack -> it.song
            is SearchResult.Browse -> null
        }
    }.distinctBy { it.videoId }

    private fun Song.toLink() = Link(videoId = videoId, artistId = artistId, albumId = albumId, artists = artists)

    private fun put(added: Map<String, Link>) {
        _links.update { it + added }
        persist()
    }

    private val writeScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO,
    )
    private val writePending = java.util.concurrent.atomic.AtomicBoolean(false)

    /**
     * Writes the links a moment later, once for every change made meanwhile.
     * A library scan links a song every second or so, and a store of
     * thousands written whole for each one was megabytes a second.
     */
    private fun persist() {
        // Before the app has loaded the store there is nowhere to write it.
        if (prefs == null) return
        if (!writePending.compareAndSet(false, true)) return
        writeScope.launch {
            kotlinx.coroutines.delay(PERSIST_DELAY_MS)
            writePending.set(false)
            writeNow()
        }
    }

    private const val PERSIST_DELAY_MS = 1_500L

    private fun writeNow() {
        val p = prefs ?: return
        val array = JSONArray()
        _links.value.forEach { (key, link) ->
            array.put(
                JSONObject()
                    .put("k", key)
                    .put("v", link.videoId)
                    .putOpt("ar", link.artistId)
                    .putOpt("al", link.albumId)
                    .put(
                        "as",
                        JSONArray().apply {
                            link.artists.forEach { put(JSONObject().put("n", it.name).putOpt("id", it.browseId)) }
                        },
                    ),
            )
        }
        p.edit().putString(KEY_LINKS, array.toString()).apply()
    }

    private fun read(raw: String?): Map<String, Link> {
        raw ?: return emptyMap()
        val array = JSONArray(raw)
        val out = HashMap<String, Link>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val artists = obj.optJSONArray("as")
            out[obj.getString("k")] = Link(
                videoId = obj.getString("v"),
                artistId = obj.optString("ar").takeIf { it.isNotEmpty() },
                albumId = obj.optString("al").takeIf { it.isNotEmpty() },
                artists = buildList<ArtistRef> {
                    if (artists != null) {
                        for (j in 0 until artists.length()) {
                            val artist = artists.getJSONObject(j)
                            add(ArtistRef(artist.getString("n"), artist.optString("id").takeIf { it.isNotEmpty() }))
                        }
                    }
                },
            )
        }
        return out
    }
}

/** This file with [link]'s artist and album, which is all a link lends it: its own tags stay. */
fun Song.linkedTo(link: LocalLinks.Link): Song = copy(
    artistId = link.artistId ?: artistId,
    albumId = link.albumId ?: albumId,
    artists = link.artists.ifEmpty { artists },
)
