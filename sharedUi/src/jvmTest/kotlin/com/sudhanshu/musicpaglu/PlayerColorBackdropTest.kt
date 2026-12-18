package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.sudhanshu.musicpaglu.data.settings.PlayerTheme
import com.sudhanshu.musicpaglu.ui.player.FullBackdropLayer
import com.sudhanshu.musicpaglu.ui.player.MIN_TEXT_CONTRAST
import com.sudhanshu.musicpaglu.ui.player.fullBackdropLayer
import com.sudhanshu.musicpaglu.ui.player.playerColorBackground
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

/** Player Blur Style's Color: the accent, darkened well below the controls, with white text readable on it. */
class PlayerColorBackdropTest {

    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
    }

    private val controls = listOf(
        Color(0xFFFFB074), Color(0xFF7FA8FF), Color(0xFFFF7FAA), Color(0xFF8CE6A0),
        Color(0xFFFFF08A), Color(0xFFC7A6FF), Color(0xFFB0B0B0), Color(0xFF2E5BFF),
    )

    @Test
    fun alwaysDarkerThanTheControls() {
        controls.forEach { control ->
            val ground = playerColorBackground(control)
            assertTrue("$control -> $ground", ground.luminance() < control.luminance())
            assertTrue("$control -> $ground", contrast(ground, control) >= 2.5f)
        }
    }

    @Test
    fun whiteTextReadsOnIt() {
        controls.forEach { control ->
            assertTrue(contrast(playerColorBackground(control), Color.White) >= MIN_TEXT_CONTRAST)
        }
    }

    @Test
    fun itKeepsTheSongsHue() {
        // A blue accent gives a blue ground, an orange one a warm one.
        val blue = playerColorBackground(Color(0xFF7FA8FF))
        assertTrue(blue.blue > blue.red)
        val orange = playerColorBackground(Color(0xFFFFB074))
        assertTrue(orange.red > orange.blue)
    }

    @Test
    fun colorDrawsNoCoverUnderAnyLayout() {
        // The YT Music and Material You layouts draw this ground as their whole
        // backdrop: with Color it must be the flat colour, not the blurred cover.
        assertEquals(FullBackdropLayer.FLAT_COLOR, fullBackdropLayer(PlayerTheme.COLOR))
        PlayerTheme.entries.filter { it != PlayerTheme.COLOR }.forEach {
            assertEquals(FullBackdropLayer.ARTWORK_BLUR, fullBackdropLayer(it))
        }
    }
}
