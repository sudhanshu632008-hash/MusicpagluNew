package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.sudhanshu.musicpaglu.ui.components.m3SecondaryContainer
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import com.sudhanshu.musicpaglu.ui.player.tonalInk
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Google theme's Material 3 navigation bar: its picked tab's pill and the icon on it. */
class M3NavigationBarTest {
    @Test
    fun thePillIsAToneOfTheSecondAccentAndItsIconReads() {
        listOf(
            Color(0xFFE8C46A), Color(0xFF7FA8FF), Color(0xFFFF7FAA), Color(0xFF2E5BFF),
            Color(0xFF3E2723), Color(0xFF8CE6A0), Color(0xFF9E9E9E),
        ).forEach { secondary ->
            val dark = m3SecondaryContainer(secondary, dark = true)
            val light = m3SecondaryContainer(secondary, dark = false)
            assertTrue("deep on a dark bar for $secondary", dark.luminance() < 0.2f)
            assertTrue("pale on a light bar for $secondary", light.luminance() > 0.5f)
            assertTrue("icon on $dark", inkContrast(tonalInk(dark), dark) >= 4.5f)
            assertTrue("icon on $light", inkContrast(tonalInk(light), light) >= 4.5f)
        }
    }
}