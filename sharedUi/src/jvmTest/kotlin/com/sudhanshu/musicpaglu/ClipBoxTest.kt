package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.player.ytBandOpaqueTop
import com.sudhanshu.musicpaglu.ui.player.ytClipBoxHeight
import com.sudhanshu.musicpaglu.ui.player.ytClipBoxHeightAt
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Material You player's music video box: down to the band at least, the screen at most, never narrower than the screen. */
class ClipBoxTest {
    @Test
    fun aWideVideoReachesTheBand() {
        // 16:9 on a 1000 wide screen is 562 tall: below the band's 1400 top, it is stretched down to it.
        assertEquals(1400f, ytClipBoxHeight(width = 1000f, aspect = 16f / 9f, bandTop = 1400f, screen = 2200f), 0.5f)
    }

    @Test
    fun aTallVideoKeepsTheScreensWidth() {
        // 9:16 is 1778 tall at 1000 wide: past the band, its own height.
        assertEquals(1777.8f, ytClipBoxHeight(width = 1000f, aspect = 9f / 16f, bandTop = 1400f, screen = 2200f), 0.5f)
        // Taller than the screen: the screen.
        assertEquals(2200f, ytClipBoxHeight(width = 1000f, aspect = 0.3f, bandTop = 1400f, screen = 2200f), 0.5f)
    }

    @Test
    fun noShapeYetIsTheWholeScreen() {
        assertEquals(2200f, ytClipBoxHeight(width = 1000f, aspect = 0f, bandTop = 1400f, screen = 2200f), 0.5f)
    }

    @Test
    fun theBoxReachesPastTheBandsFade() {
        // A band from 1400 to 2200 fades in over its first quarter: solid from 1600.
        assertEquals(1600f, ytBandOpaqueTop(bandTop = 1400f, screen = 2200f), 0.5f)
        // A 16:9 video is stretched down past that, not stopped at the fade's top.
        assertEquals(1600f, ytClipBoxHeight(width = 1000f, aspect = 16f / 9f, bandTop = ytBandOpaqueTop(1400f, 2200f), screen = 2200f), 0.5f)
    }

    @Test
    fun withTheControlsStoodDownTheVideoRunsToTheFootOfTheScreen() {
        assertEquals(1420f, ytClipBoxHeightAt(boxed = 1420f, screen = 2200f, compact = 0f), 0.01f)
        assertEquals(2200f, ytClipBoxHeightAt(boxed = 1420f, screen = 2200f, compact = 1f), 0.01f)
        assertEquals(1810f, ytClipBoxHeightAt(boxed = 1420f, screen = 2200f, compact = 0.5f), 0.01f)
    }
}
