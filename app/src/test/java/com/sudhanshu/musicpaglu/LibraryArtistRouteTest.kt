package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.model.ArtistRef
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.ui.screens.artistStarPageId
import com.sudhanshu.musicpaglu.ui.screens.libraryGroupId
import com.sudhanshu.musicpaglu.ui.screens.libraryPageKey
import com.sudhanshu.musicpaglu.ui.screens.matchedLibraryPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Library › Artists and Albums: a grouping of songs from YouTube Music opens
 * the artist's or album's own page; only one with no YouTube Music id opens
 * the page of its songs, and that page has no star to wait on.
 */
class LibraryArtistRouteTest {
    private val coldplay = "UCDPM_n1atn2ijUwHd0NNRQw"

    private fun yt(id: String, title: String, artist: String, artistId: String? = null, artists: List<ArtistRef> = emptyList(), albumId: String? = null) =
        Song(videoId = id, title = title, artist = artist, thumbnailUrl = null, artistId = artistId, artists = artists, albumId = albumId)

    private fun file(title: String, artist: String, album: String? = null) =
        Song(videoId = "local:$title", title = title, artist = artist, thumbnailUrl = null, albumName = album, localUri = "content://media/$title")

    @Test
    fun aLibraryArtistFromYouTubeMusicOpensTheArtistsOwnPage() {
        val songs = listOf(
            yt("aaaaaaaaaaa", "Yellow", "Coldplay", artistId = coldplay),
            yt("bbbbbbbbbbb", "A Sky Full of Stars", "Coldplay", artists = listOf(ArtistRef("Coldplay", coldplay))),
            // A duet: the id of the artist the page is for, not the first one's.
            yt("ccccccccccc", "Something Just Like This", "The Chainsmokers & Coldplay",
                artists = listOf(ArtistRef("The Chainsmokers", "UCRzzwLpLiUNIs6YOPe33eMg"), ArtistRef("Coldplay", coldplay))),
            // Files of the same artist with no id don't outvote it.
            file("Fix You (live)", "Coldplay"),
            file("Clocks (demo)", "Coldplay"),
            file("Viva (bootleg)", "Coldplay"),
            file("Paradise (radio)", "Coldplay"),
        )
        assertEquals(coldplay, matchedLibraryPage(songs, BrowseType.ARTIST, "Coldplay"))
        assertEquals(coldplay, libraryPageKey(BrowseType.ARTIST, "Coldplay", "", songs))
    }

    @Test
    fun anArtistWithNoYouTubeIdOpensItsSongsWithNoStarToWaitOn() {
        val songs = listOf(file("Demo 1", "Local Band"), file("Demo 2", "Local Band"))
        assertNull(matchedLibraryPage(songs, BrowseType.ARTIST, "Local Band"))
        val page = libraryPageKey(BrowseType.ARTIST, "Local Band", "", songs)
        assertEquals(libraryGroupId(BrowseType.ARTIST, "Local Band", ""), page)
        assertNull(artistStarPageId(page))
        assertEquals(coldplay, artistStarPageId(coldplay))
        // Another artist's id on the songs is never taken for this one.
        val other = listOf(yt("ddddddddddd", "X", "Someone", artistId = "UCsomeoneelse12345"))
        assertNull(matchedLibraryPage(other, BrowseType.ARTIST, "Coldplay"))
    }

    @Test
    fun aLibraryAlbumMostlyOfOneReleaseOpensThatRelease() {
        val album = "MPREb_parachutes1"
        val songs = listOf(
            yt("aaaaaaaaaaa", "Yellow", "Coldplay", albumId = album),
            yt("bbbbbbbbbbb", "Trouble", "Coldplay", albumId = album),
            file("Shiver (demo)", "Coldplay", "Parachutes"),
        )
        assertEquals(album, matchedLibraryPage(songs, BrowseType.ALBUM))
        // Mostly files with no id: the grouping's own page.
        val mostlyFiles = songs.take(1) + List(3) { file("t$it", "Coldplay", "Parachutes") }
        assertNull(matchedLibraryPage(mostlyFiles, BrowseType.ALBUM))
    }
}
