package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.sudhanshu.musicpaglu.ui.components.PageChromeAccent
import com.sudhanshu.musicpaglu.ui.components.detailButtonFill
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import com.sudhanshu.musicpaglu.ui.player.tonalInk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Solid style on a page in its own colours: the bars follow the page on top; its buttons a darker solid tone. */
class PageChromeAccentTest {

    @Test
    fun theBarsFollowThePageOnTopAndComeBack() {
        val album = Any()
        val artist = Any()
        val olive = Color(0xFFB5B060)
        val blue = Color(0xFF2E5BFF)
        PageChromeAccent.set(album, olive)
        assertEquals(olive, PageChromeAccent.current)
        PageChromeAccent.set(artist, blue)
        assertEquals(blue, PageChromeAccent.current)
        // The page under it, as the one on top goes.
        PageChromeAccent.clear(artist)
        assertEquals(olive, PageChromeAccent.current)
        PageChromeAccent.clear(album)
        assertNull(PageChromeAccent.current)
    }

    @Test
    fun theButtonsAreTheAccentAsPlayWoreItAndPlayIsWhite() {
        val wash = Color(0xFF2A2A18)
        listOf(
            Color(0xFFB5B060), Color(0xFFE8C46A), Color(0xFF7FA8FF), Color(0xFFFF7FAA),
            Color(0xFF2E5BFF), Color(0xFF3E2723), Color(0xFF8CE6A0),
        ).forEach { accent ->
            val colors = com.sudhanshu.musicpaglu.ui.components.detailButtonColors(accent, wash)
            // The accent at Play's strength over the page, solid.
            assertEquals(1f, colors.fill.alpha, 0f)
            assertEquals(detailButtonFill(accent, wash), colors.fill)
            // White glyphs, always, reading at 4.5:1.
            assertEquals(Color.White, colors.ink)
            assertTrue("glyph on $accent", inkContrast(colors.ink, colors.fill) >= 4.5f)
            // Play: white, its word in the accent made to read.
            assertEquals(Color.White, colors.playFill)
            assertTrue("play word on $accent", inkContrast(colors.playInk, Color.White) >= 4.5f)
            // The bars: the same fill, their words flipped.
            val bar = com.sudhanshu.musicpaglu.ui.components.accentBarScheme(androidx.compose.material3.darkColorScheme(), colors.fill)
            assertEquals(colors.fill, bar.surface)
            assertTrue("bar words on $accent", inkContrast(bar.onSurface, bar.surface) >= 4.5f)
        }
    }
}