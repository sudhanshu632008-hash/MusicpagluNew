package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Audio output drawer on the Material You (Google theme) player's accent
 * fill: every word at 4.5:1 on what it sits on, the playing output in the
 * second accent with its own ink, the marks at 3:1 on the rows.
 */
class AudioOutputColorsTest {
    private fun contrast(a: Color, b: Color): Float {
        val x = a.copy(alpha = 1f).luminance() + 0.05f
        val y = b.copy(alpha = 1f).luminance() + 0.05f
        return maxOf(x, y) / minOf(x, y)
    }

    private val cases = listOf(
        // A dark fill (dark scheme) with a bright second accent.
        Triple(Color(0xFF2B1F4A), Color(0xFFFFB0C8), Color(0xFFB9A7FF)),
        // A light fill (light scheme) with a deep second accent.
        Triple(Color(0xFFD7E3FF), Color(0xFF7A2E4F), Color(0xFF3B4B8C)),
        // A mid-tone fill.
        Triple(Color(0xFF6B8E5A), Color(0xFFF3D36B), Color(0xFFE8F0C8)),
    )

    @Test
    fun everyWordReadsOnWhatItSitsOn() {
        cases.forEach { (fill, secondary, sub) ->
            val c = DrawerColors.accent(fill, secondary, sub)
            assertTrue("ink on row for $fill", contrast(c.ink, c.row) >= 4.5f)
            assertTrue("second line on row for $fill", contrast(c.sub, c.row) >= 4.5f)
            assertTrue("playing output's words for $fill", contrast(c.inkActive, c.rowActive) >= 4.5f)
            assertTrue("icons on row for $fill", contrast(c.icon, c.row) >= 3f)
        }
    }

    @Test
    fun switchesAndSlidersStandOutOnTheRows() {
        // Shared by the lyrics provider picker, the lyrics timing and Listen Together.
        cases.forEach { (fill, secondary, sub) ->
            val c = DrawerColors.accent(fill, secondary, sub)
            assertTrue("switch track on row for $fill", contrast(c.switchTrackOn, c.row) >= 3f)
            assertTrue("switch thumb on its track for $fill", contrast(c.switchThumbOn, c.switchTrackOn) >= 3f)
            assertTrue("slider on row for $fill", contrast(c.sliderActive, c.row) >= 3f)
        }
    }

    @Test
    fun thePlayingOutputIsInTheSecondAccent() {
        val (fill, secondary, sub) = cases.first()
        val c = DrawerColors.accent(fill, secondary, sub)
        assertTrue(c.rowActive == secondary)
        assertTrue(c.row != fill)
    }
}
