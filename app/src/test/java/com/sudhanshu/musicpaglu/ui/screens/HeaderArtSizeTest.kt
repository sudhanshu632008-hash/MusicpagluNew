package com.sudhanshu.musicpaglu.ui.screens

import com.sudhanshu.musicpaglu.data.model.HEADER_ART_PX
import com.sudhanshu.musicpaglu.data.model.PLAYER_ART_PX
import org.junit.Assert.assertEquals
import org.junit.Test

/** A page's header picture is asked for at the size it is drawn, within limits. */
class HeaderArtSizeTest {
    @Test
    fun aPhonesHeaderKeepsTheUsualCopy() {
        assertEquals(HEADER_ART_PX, headerArtPxFor(680))
        assertEquals(HEADER_ART_PX, headerArtPxFor(HEADER_ART_PX))
    }

    @Test
    fun aWiderHeaderAsksForTheCopyThePlayerHas() {
        assertEquals(PLAYER_ART_PX, headerArtPxFor(1080))
        assertEquals(PLAYER_ART_PX, headerArtPxFor(1200))
    }

    @Test
    fun aTabletsZoomedHeaderAsksForMoreButNeverHuge() {
        assertEquals(1600, headerArtPxFor(1500))
        assertEquals(2048, headerArtPxFor(2000))
        assertEquals(2048, headerArtPxFor(3392))
    }
}
