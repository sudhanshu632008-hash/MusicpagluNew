package com.sudhanshu.musicpaglu.data.plex

import com.sudhanshu.musicpaglu.data.model.BrowseItem
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.SearchResult
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.sources.TrackMatcher
import java.util.Locale

/**
 * Matching a library a whole album at a time: one search for the album and
 * one read of its track list, then every song of it is matched against that
 * list, instead of one search (or two) per song.
 *
 * The album found only decides where to look. Each song is still held to
 * [TrackMatcher]'s standard of the same recording (title, artist, run time),
 * as a single-song search is; a song with no track good enough on the album
 * falls back to its own search. Pure, so it is tested off the network.
 */
object PlexAlbumMatch {
    /** Two or more songs of one album, by its album artist and title. */
    data class AlbumBatch(val artist: String, val album: String, val songs: List<Song>)

    data class Batches(val albums: List<AlbumBatch>, val singles: List<Song>)

    /**
     * [songs] by album: albums with at least two songs to match are batched,
     * everything else (one song of its album, or no album) goes alone.
     * [albumArtistOf] is the album's own artist where the library knows it;
     * the song's artist stands in otherwise.
     */
    fun group(songs: List<Song>, albumArtistOf: (Song) -> String?): Batches {
        val byAlbum = LinkedHashMap<String, MutableList<Song>>()
        val artistOf = HashMap<String, String>()
        val singles = ArrayList<Song>()
        for (song in songs) {
            val album = song.albumName?.takeIf { it.isNotBlank() }
            if (album == null) {
                singles += song
                continue
            }
            val artist = albumArtistOf(song)?.takeIf { it.isNotBlank() } ?: song.artist
            val key = fold(artist) + "\u0000" + fold(album)
            byAlbum.getOrPut(key) { ArrayList() } += song
            artistOf.putIfAbsent(key, artist)
        }
        val albums = ArrayList<AlbumBatch>()
        byAlbum.forEach { (key, list) ->
            if (list.size >= 2) {
                albums += AlbumBatch(artistOf.getValue(key), list.first().albumName!!, list)
            } else {
                singles += list
            }
        }
        return Batches(albums, singles)
    }

    /** What the album is searched for by. */
    fun query(batch: AlbumBatch): String =
        if (isVarious(batch.artist)) batch.album else "${batch.album} ${batch.artist}"

    /**
     * The album among [results] that is [batch]'s: an album whose title is
     * the same (editions and remasters aside) and whose artist shares a name
     * with the library's, the first such in YouTube's order. Null when none.
     */
    fun pick(results: List<SearchResult>, batch: AlbumBatch): BrowseItem? =
        results.asSequence()
            .mapNotNull { (it as? SearchResult.Browse)?.item }
            .filter { it.type == BrowseType.ALBUM || it.browseId.startsWith("MPREb") }
            .firstOrNull { item ->
                sameTitle(batch.album, item.title) &&
                    (isVarious(batch.artist) || subtitleParts(item.subtitle).any { TrackMatcher.sharesArtist(batch.artist, it) })
            }

    /**
     * [song]'s track on [album] (its rows, [tracks]), or null. Rows that left
     * the artist off (an album page often does) carry the album's; the row
     * at the song's own track number is tried first, so of two equal
     * candidates the one in the same place on the record wins.
     */
    fun matchOnAlbum(song: Song, tracks: List<Song>, album: BrowseItem, albumArtist: String): Song? {
        if (tracks.isEmpty()) return null
        val filled = tracks.map { track ->
            track.copy(
                artist = track.artist.ifBlank { albumArtist },
                albumName = track.albumName ?: album.title,
                albumId = track.albumId ?: album.browseId,
                thumbnailUrl = track.thumbnailUrl ?: album.thumbnailUrl,
            )
        }
        val atNumber = song.trackNumber?.let { n -> filled.getOrNull(n - 1) }
        val ordered = if (atNumber != null) listOf(atNumber) + (filled - atNumber) else filled
        val target = TrackMatcher.targetOf(song)
        val match = TrackMatcher.best(ordered, target) ?: return null
        // Its run time is well out: not linked unasked, the song's own search decides.
        if (TrackMatcher.matchedOnVideoDrift(match, target)) return null
        return match
    }

    /** "Album • Artist • 2019" into its parts. */
    internal fun subtitleParts(subtitle: String): List<String> =
        subtitle.split('•', '·').map { it.trim() }.filter { it.isNotEmpty() }

    internal fun sameTitle(wanted: String, got: String): Boolean {
        val a = titleKey(wanted)
        val b = titleKey(got)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        // "Abbey Road" and "Abbey Road (Super Deluxe)" once the brackets are off;
        // a short title must be whole, so "Live" is not "Live at Leeds".
        val (short, long) = if (a.length <= b.length) a to b else b to a
        return short.length >= 6 && long.startsWith("$short ")
    }

    private fun titleKey(raw: String): String =
        fold(raw.replace(BRACKETED, " ").replace(EDITION_TAIL, " "))

    private fun isVarious(artist: String): Boolean = fold(artist) in VARIOUS

    private fun fold(text: String): String =
        text.lowercase(Locale.ROOT)
            .replace('&', ' ')
            .replace(NON_WORD, " ")
            .trim()
            .replace(SPACES, " ")

    private val BRACKETED = Regex("""[(\[{][^)\]}]*[)\]}]""")
    private val EDITION_TAIL = Regex(
        """\s+[-–—]\s+.*\b(edition|remaster(ed)?|deluxe|expanded|anniversary|version)\b.*$""",
        RegexOption.IGNORE_CASE,
    )
    private val NON_WORD = Regex("""[^\p{L}\p{N}]+""")
    private val SPACES = Regex("""\s+""")
    private val VARIOUS = setOf("various artists", "various", "va", "verschiedene interpreten", "artistes divers")
}
