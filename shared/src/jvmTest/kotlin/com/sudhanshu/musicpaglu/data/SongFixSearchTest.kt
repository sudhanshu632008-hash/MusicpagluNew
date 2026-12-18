package com.sudhanshu.musicpaglu.data

import com.sudhanshu.musicpaglu.data.model.BrowseItem
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.SearchResult
import com.sudhanshu.musicpaglu.data.model.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SongFixSearchTest {

    private fun song(
        id: String,
        title: String,
        artist: String = "Coldplay",
        album: String? = null,
        video: Boolean = false,
    ) = Song(videoId = id, title = title, artist = artist, thumbnailUrl = null, albumName = album, isVideo = video)

    // What YouTube Music answered for "In My Place Coldplay" (Songs search, then suggestions).
    private val single = song("KMpZQa2J_mo", "In My Place", album = "In My Place")
    private val myUniverse = song("TaZkqPK0sbw", "My Universe", artist = "Coldplay, BTS")
    private val tribute = song("H-ujYUzNpxE", "In My Place", artist = "Coldplay Metal Tribute")
    private val albumTrack = song("dFmO5_JeD_w", "In My Place", album = "A Rush of Blood to the Head")
    private val live = song("7_xkHrFOfuw", "In My Place (Live in Buenos Aires)", album = "Live in Buenos Aires")
    private val clocks = song("8Xv_Hg8o1fw", "Clocks", album = "A Rush of Blood to the Head")
    private val lyricVideo = song("-pH1y_hyGfg", "Coldplay - In My Place (Lyrics)", artist = "Unknown artist", video = true)

    @Test
    fun albumReleaseOfTheSameSongGoesRightAfterIt() {
        val merged = SongFixSearch.merge(
            "In My Place Coldplay",
            listOf(single, myUniverse, tribute),
            listOf(albumTrack, live, lyricVideo),
        )
        assertEquals(
            listOf(single, albumTrack, myUniverse, tribute, live).map { it.videoId },
            merged.map { it.videoId },
        )
    }

    @Test
    fun suggestionsForOtherSongsAreLeftOut() {
        val merged = SongFixSearch.merge("Coldplay In My Place", listOf(single), listOf(clocks))
        assertEquals(listOf(single.videoId), merged.map { it.videoId })
    }

    @Test
    fun aSongAlreadyInTheSearchIsNotAddedTwice() {
        val merged = SongFixSearch.merge("In My Place", listOf(single, albumTrack), listOf(albumTrack, single))
        assertEquals(listOf(single.videoId, albumTrack.videoId), merged.map { it.videoId })
    }

    @Test
    fun twinsMatchWhateverTheCaseAndPunctuation() {
        val shouted = song("x1", "IN MY PLACE!", artist = "coldplay")
        val merged = SongFixSearch.merge("something else", listOf(single, myUniverse), listOf(shouted))
        assertEquals(listOf(single.videoId, "x1", myUniverse.videoId), merged.map { it.videoId })
    }

    @Test
    fun severalTwinsKeepTheSuggestionsOrder() {
        val other = song("x2", "In My Place", album = "Parachutes Deluxe")
        val merged = SongFixSearch.merge("q", listOf(single, myUniverse), listOf(albumTrack, other))
        assertEquals(listOf(single.videoId, albumTrack.videoId, "x2", myUniverse.videoId), merged.map { it.videoId })
    }

    @Test
    fun suggestionsAloneFillAnEmptySearch() {
        val merged = SongFixSearch.merge("In My Place Coldplay", emptyList(), listOf(albumTrack, clocks))
        assertEquals(listOf(albumTrack.videoId), merged.map { it.videoId })
    }

    @Test
    fun queriesUseTitleOrAlbumWithTheArtist() {
        assertEquals("In My Place Coldplay", SongFixSearch.songQuery(albumTrack))
        assertEquals("A Rush of Blood to the Head Coldplay", SongFixSearch.albumQuery(albumTrack))
        assertEquals("In My Place Coldplay", SongFixSearch.albumQuery(song("a", "In My Place")))
        assertEquals("In My Place", SongFixSearch.albumQuery(song("a", "In My Place", artist = "", album = " ")))
    }

    @Test
    fun songsOfLeavesOutVideosAndBrowseRows() {
        val album = BrowseItem("MPREb_U4m9ZEeYxdi", "A Rush of Blood to the Head", "Album • Coldplay • 2002", null, BrowseType.ALBUM)
        val rows = listOf(
            SearchResult.TopTrack(single),
            SearchResult.Browse(album),
            SearchResult.Track(lyricVideo),
            SearchResult.Track(albumTrack),
            SearchResult.Track(single),
        )
        assertEquals(listOf(single.videoId, albumTrack.videoId), SongFixSearch.songsOf(rows).map { it.videoId })
    }

    @Test
    fun albumsOfKeepsReleasesOnly() {
        val album = BrowseItem("MPREb_U4m9ZEeYxdi", "A Rush of Blood to the Head", "Album • Coldplay • 2002", null, BrowseType.ALBUM)
        val single = BrowseItem("MPREb_fkc3botCaUX", "In My Place", "Single • Coldplay • 2002", null, BrowseType.OTHER)
        val artist = BrowseItem("UCIaFw5VBEK8qaW6nRpx_qnw", "Coldplay", "Artist", null, BrowseType.ARTIST)
        val rows = listOf(SearchResult.Browse(album), SearchResult.Browse(artist), SearchResult.Browse(single), SearchResult.Browse(album))
        assertEquals(listOf(album, single), SongFixSearch.albumsOf(rows))
    }

    @Test
    fun albumTrackFillsWhatTheRowLeftOff() {
        val album = BrowseItem("MPREb_U4m9ZEeYxdi", "A Rush of Blood to the Head", "Album • Coldplay • 2002", "album.jpg", BrowseType.ALBUM)
        val bare = Song(videoId = "dFmO5_JeD_w", title = "In My Place", artist = "", thumbnailUrl = null)
        val filled = SongFixSearch.albumTrack(bare, album, cover = "header.jpg")
        assertEquals("Coldplay", filled.artist)
        assertEquals("A Rush of Blood to the Head", filled.albumName)
        assertEquals("MPREb_U4m9ZEeYxdi", filled.albumId)
        assertEquals("header.jpg", filled.thumbnailUrl)
        assertEquals("album.jpg", SongFixSearch.albumTrack(bare, album).thumbnailUrl)
    }

    @Test
    fun albumTrackKeepsWhatTheRowHas() {
        val album = BrowseItem("MPREb_x", "Other", "Album • Someone • 2002", "album.jpg", BrowseType.ALBUM)
        val full = albumTrack.copy(albumId = "MPREb_U4m9ZEeYxdi", thumbnailUrl = "row.jpg")
        assertEquals(full, SongFixSearch.albumTrack(full, album, cover = "header.jpg"))
    }

    @Test
    fun albumArtistReadsTheSecondPart() {
        assertEquals("Coldplay", SongFixSearch.albumArtist("Album • Coldplay • 2002"))
        assertEquals("Coldplay & BTS", SongFixSearch.albumArtist("Single • Coldplay & BTS • 2021"))
        assertNull(SongFixSearch.albumArtist("Album • 2002"))
        assertNull(SongFixSearch.albumArtist(""))
    }
}
