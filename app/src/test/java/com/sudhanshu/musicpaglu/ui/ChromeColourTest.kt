package com.sudhanshu.musicpaglu.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.sudhanshu.musicpaglu.ui.components.chromeColour
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The bars' colour: at rest it is the theme's colour of this very frame, so a
 * song's colour moving the theme moves the bars with it, not after; only a
 * page's colour coming or going is eased.
 */
class ChromeColourTest {
    @Test
    fun atRestTheBarIsTheThemesColourOfThisFrame() {
        // The theme's colour mid-way through a song change, frame by frame.
        val frames = listOf(Color(0xFF203040), Color(0xFF283848), Color(0xFF304050))
        for (theme in frames) {
            assertEquals(theme, chromeColour(from = Color.Red, wanted = theme, progress = 1f))
        }
    }

    @Test
    fun aPagesColourIsEasedFromWhatWasShown() {
        val shown = Color(0xFF102030)
        val page = Color(0xFF805020)
        assertEquals(shown, chromeColour(shown, page, 0f))
        assertEquals(lerp(shown, page, 0.5f), chromeColour(shown, page, 0.5f))
        assertEquals(page, chromeColour(shown, page, 1f))
    }
}
