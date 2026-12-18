package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.player.PANEL_SHADOW_RAMP
import com.sudhanshu.musicpaglu.ui.player.panelShadowFade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The glass player panel's drop shadow follows the pull: none on the pill,
 * which casts none (no shadow the moment a pull starts, none left to vanish
 * the moment a close lands), then in by small steps.
 */
class PanelShadowFadeTest {
    @Test
    fun noneOnThePillAllOnceUp() {
        assertEquals(0f, panelShadowFade(0f), 0f)
        assertEquals(0f, panelShadowFade(-0.2f), 0f)
        assertEquals(1f, panelShadowFade(PANEL_SHADOW_RAMP), 0f)
        assertEquals(1f, panelShadowFade(1f), 0f)
    }

    @Test
    fun itMovesByLittleStepsNeverAJump() {
        var last = panelShadowFade(0f)
        for (i in 1..400) {
            val now = panelShadowFade(i / 400f)
            assertTrue("no jump at ${i / 400f}", now - last <= 0.011f)
            assertTrue(now >= last)
            last = now
        }
    }
}
