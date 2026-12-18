package com.sudhanshu.musicpaglu.data

import com.sudhanshu.musicpaglu.data.model.BrowseItem
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.SearchResult
import com.sudhanshu.musicpaglu.data.model.Song

/**
 * The pure parts of the Song fixes searches ("Find this song's details" and
 * "Incorrect song version"): what is searched for, how the songs search is
 * widened, and how an album's tracks are made ready to be picked.
 *
 * Why the songs search is widened: YouTube Music's Songs search shows one
 * copy of a song that is out on more than one release. For Coldplay's "In My
 * Place" it shows the 2002 single, never the track on "A Rush of Blood to
 * the Head". The search box's suggestions do name the album track, so those
 * are put next to their twin. See [merge].
 */
object SongFixSearch {

    /** The first songs search for [song]: its title and artist. */
    fun songQuery(song: Song): String =
        listOf(song.title, song.artist).filter { it.isNotBlank() }.joinToString(" ")

    /**
     * The first albums search for [song]: its album and artist, or its
     * title and artist when it names no album.
     */
    fun albumQuery(song: Song): String =
        listOf(song.albumName?.takeIf { it.isNotBlank() } ?: song.title, song.artist)
            .filter { it.isNotBlank() }
            .joinToString(" ")

    /**
     * The Songs search's rows, with the song rows of the search box's
     * suggestions ([suggested]) added where they help:
     *
     * - A suggestion that is the same song as a row (same title and artist,
     *   other release) goes straight after that row.
     * - A suggestion whose title, before any "(…)" or "[…]", is in [query]
     *   goes at the end.
     * - Any other suggestion is left out: the suggestions are for a half-typed
     *   query, and can name other songs by the artist.
     *
     * Videos are left out, and a song already in the list is not added again.
     */
    fun merge(query: String, songs: List<Song>, suggested: List<Song>): List<Song> {
        val seen = songs.mapTo(HashSet()) { it.videoId }
        val out = songs.toMutableList()
        val tail = mutableListOf<Song>()
        val asked = key(query)
        for (suggestion in suggested) {
            if (suggestion.isVideo || !seen.add(suggestion.videoId)) continue
            val twin = out.indexOfLast { sameSong(it, suggestion) }
            if (twin >= 0) {
                out.add(twin + 1, suggestion)
            } else {
                val title = key(baseTitle(suggestion.title))
                if (title.isNotEmpty() && asked.contains(title)) tail += suggestion
            }
        }
        return out + tail
    }

    /** The song rows of a search or suggestions page, in order: no videos. */
    fun songsOf(rows: List<SearchResult>): List<Song> = rows.mapNotNull {
        when (it) {
            is SearchResult.Track -> it.song
            is SearchResult.TopTrack -> it.song
            is SearchResult.Browse -> null
        }
    }.filterNot { it.isVideo }.distinctBy { it.videoId }

    /** The albums (and singles and EPs) of an Albums search, in order. */
    fun albumsOf(rows: List<SearchResult>): List<BrowseItem> = rows
        .filterIsInstance<SearchResult.Browse>()
        .map { it.item }
        .filter { it.type == BrowseType.ALBUM || it.browseId.startsWith(ALBUM_PREFIX) }
        .distinctBy { it.browseId }

    /**
     * [track] from [album]'s track list, made whole for a pick: an album
     * page's rows can leave off the album, its id, the cover or the artist,
     * which the album itself names.
     */
    fun albumTrack(track: Song, album: BrowseItem, cover: String? = null): Song = track.copy(
        artist = track.artist.takeUnless { it.isBlank() } ?: albumArtist(album.subtitle).orEmpty(),
        albumName = track.albumName?.takeIf { it.isNotBlank() } ?: album.title,
        albumId = track.albumId ?: album.browseId,
        thumbnailUrl = track.thumbnailUrl ?: cover ?: album.thumbnailUrl,
    )

    /**
     * The artist in an album search row's second line, "Album • Coldplay •
     * 2002": the part after the kind of release, with the year left off.
     * Null when the line names nothing else.
     */
    fun albumArtist(subtitle: String): String? {
        val parts = subtitle.split('•', '·').map { it.trim() }
            .filter { it.isNotEmpty() && !YEAR.matches(it) }
        return when {
            parts.size >= 2 -> parts[1]
            else -> null
        }
    }

    private const val ALBUM_PREFIX = "MPREb"
    private val YEAR = Regex("""\d{4}""")

    private fun sameSong(a: Song, b: Song): Boolean =
        key(a.title) == key(b.title) && key(a.artist) == key(b.artist)

    private fun baseTitle(title: String): String =
        title.substringBefore('(').substringBefore('[')

    /** Letters and digits only, in lower case: "In My Place" and "in my place!" are one key. */
    private fun key(text: String): String = text.lowercase().filter { it.isLetterOrDigit() }
}
