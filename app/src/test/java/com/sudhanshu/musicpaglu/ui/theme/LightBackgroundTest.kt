package com.sudhanshu.musicpaglu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Light theme's page is #EDEDED, and its cards and sheets stay lighter than it. */
class LightBackgroundTest {
    @Test
    fun theLightPageIsASoftGreyUnderLighterSurfaces() {
        assertEquals(Color(0xFFEDEDED), LightBackground)
        // The surfaces the Light theme lays on it (see Theme.kt's LightColors).
        assertTrue(Color(0xFFF7F7F9).luminance() > LightBackground.luminance())
        assertTrue(Color(0xFFF2F2F7).luminance() > LightBackground.luminance())
    }
}
