package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.ui.screens.SAVE_MONO_FILL_ALPHA
import com.sudhanshu.musicpaglu.ui.screens.quickThemeSaveColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Quick Themes' Save: the accent only in the Google theme, monochrome in every other. */
class QuickThemeSaveColorsTest {
    @Test
    fun theGoogleThemeHasItsSecondAccent() {
        val accent = Color(0xFFA11911)
        val (fill, ink) = quickThemeSaveColors(accent, Color.White)
        assertEquals(accent, fill)
        assertTrue(ink == Color.White || ink.red > 0.8f)
    }

    @Test
    fun otherThemesAreMonochromeInThePagesInk() {
        // Plain inks, and a Vibrant theme's inks with a tint of the accent in them.
        listOf(Color.White, Color(0xFF1C1B1F), Color(0xFFFFE0E4), Color(0xFF2A1014)).forEach { onSurface ->
            val (fill, ink) = quickThemeSaveColors(null, onSurface)
            assertEquals(ink.copy(alpha = SAVE_MONO_FILL_ALPHA), fill)
            assertEquals(ink.red, ink.green, 0.001f)
            assertEquals(ink.green, ink.blue, 0.001f)
            // Grey: no hue of any accent in it.
            assertEquals(fill.red, fill.green, 0.001f)
            assertEquals(fill.green, fill.blue, 0.001f)
        }
    }
}
