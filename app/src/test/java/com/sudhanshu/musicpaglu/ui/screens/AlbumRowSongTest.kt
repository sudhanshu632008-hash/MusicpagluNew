package com.sudhanshu.musicpaglu.ui.screens

import com.sudhanshu.musicpaglu.data.KnownReleaseLibrary
import com.sudhanshu.musicpaglu.data.model.LibraryState
import com.sudhanshu.musicpaglu.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlbumRowSongTest {
    private val copy = Song(videoId = "v", title = "Lifelike", artist = "Porter Robinson", thumbnailUrl = null, downloadFormat = "AAC · 131 kbps")

    @Test
    fun aReleaseRowLeavesTheDownloadedFormatOff() {
        assertNull(albumRowSong(copy, onDevicePage = false).downloadFormat)
        assertEquals("Porter Robinson", albumRowSong(copy, onDevicePage = false).artist)
    }

    @Test
    fun aPageOfTheDeviceKeepsIt() {
        assertEquals("AAC · 131 kbps", albumRowSong(copy, onDevicePage = true).downloadFormat)
    }

    @Test
    fun aKnownSavedStateReadsBackAsItWasKept() {
        val saved = LibraryState(playlistId = "OLAK5uy_abc", saved = true)
        assertEquals(saved, KnownReleaseLibrary.decode(KnownReleaseLibrary.encode(saved)))
        val not = LibraryState(playlistId = "MPREb_x", saved = false)
        assertEquals(not, KnownReleaseLibrary.decode(KnownReleaseLibrary.encode(not)))
        assertNull(KnownReleaseLibrary.decode(null))
        assertNull(KnownReleaseLibrary.decode("x"))
        assertNull(KnownReleaseLibrary.decode("2abc"))
    }
}

class ClosingArtTest {
    @Test
    fun theBannerComesBackToTheTilesSquareOnTheWayBack() {
        assertEquals(1500, closingArtHeight(full = 1500, width = 1080, placed = 1f))
        assertEquals(1080, closingArtHeight(full = 1500, width = 1080, placed = 0f))
        assertEquals(1290, closingArtHeight(full = 1500, width = 1080, placed = 0.5f))
        assertEquals(1.25f, closingArtZoom(1.25f, 1f), 0f)
        assertEquals(1f, closingArtZoom(1.25f, 0f), 0f)
    }
}
