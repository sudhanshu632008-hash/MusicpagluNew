package com.sudhanshu.musicpaglu.ui.replay

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Stats page wears the app's accent, moved only as far as text needs (4.5:1). */
class StatsAccentTest {
    private fun contrast(a: Color, b: Color): Float {
        val x = a.luminance() + 0.05f
        val y = b.luminance() + 0.05f
        return maxOf(x, y) / minOf(x, y)
    }

    @Test
    fun aReadableAccentIsLeftAsItIs() {
        val page = Color(0xFF121212)
        val accent = Color(0xFF8AB4F8)
        assertEquals(accent, readableOn(accent, page))
    }

    @Test
    fun aDarkAccentOnADarkPageIsLightened() {
        val page = Color(0xFF121212)
        val fixed = readableOn(Color(0xFF3A1E8C), page)
        assertTrue(contrast(fixed, page) >= 4.5f)
    }

    @Test
    fun aPaleAccentOnALightPageIsDarkened() {
        val page = Color(0xFFEDEDED)
        val fixed = readableOn(Color(0xFFFFE082), page)
        assertTrue(contrast(fixed, page) >= 4.5f)
    }
}
