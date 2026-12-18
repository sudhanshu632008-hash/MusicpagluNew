package com.sudhanshu.musicpaglu.ui

import com.sudhanshu.musicpaglu.data.ArtistPictures
import com.sudhanshu.musicpaglu.ui.screens.dockProgress
import org.junit.Assert.assertEquals
import org.junit.Test

/** A Settings page's name docking in the bar, and what an artist row shows. */
class SettingsDockAndArtistPictureTest {
    @Test
    fun theNameDocksOverItsStretchOfScrollAndHoldsThere() {
        // Not before its start, half way at the middle of its stretch, held from its end on.
        assertEquals(0f, dockProgress(scroll = 100f, startScroll = 200f, rangePx = 200f), 0f)
        assertEquals(0.5f, dockProgress(scroll = 300f, startScroll = 200f, rangePx = 200f), 0.0001f)
        assertEquals(1f, dockProgress(scroll = 900f, startScroll = 200f, rangePx = 200f), 0f)
        // A page that has not said where its name is: at rest.
        assertEquals(0f, dockProgress(scroll = 900f, startScroll = Float.MAX_VALUE, rangePx = 200f), 0f)
    }

    @Test
    fun anArtistRowShowsTheArtistsOwnPictureElseOneOfTheirCovers() {
        assertEquals("artist.jpg", ArtistPictures.shown("artist.jpg", "cover.jpg"))
        // None on YouTube Music for that name, or not asked yet: the cover.
        assertEquals("cover.jpg", ArtistPictures.shown("", "cover.jpg"))
        assertEquals("cover.jpg", ArtistPictures.shown(null, "cover.jpg"))
    }
}
