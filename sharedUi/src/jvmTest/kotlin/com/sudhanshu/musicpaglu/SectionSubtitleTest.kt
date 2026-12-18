package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import com.sudhanshu.musicpaglu.ui.screens.sectionSubtitleTone
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Home's lines under a section's name: the accent, readable on the page, not the theme's plain white or black. */
class SectionSubtitleTest {
    @Test
    fun theLineIsTheAccentAndReads() {
        val accents = listOf(Color(0xFF6B6BFF), Color(0xFFE8C46A), Color(0xFF2E5BFF), Color(0xFFFF7FAA), Color(0xFF3E2723))
        listOf(Color.Black, Color(0xFF14142B), Color.White).forEach { page ->
            accents.forEach { accent ->
                val tone = sectionSubtitleTone(accent, page)
                assertTrue("reads on $page: $accent", inkContrast(tone, page) >= 4.5f)
                assertNotEquals("not white", Color.White, tone)
                assertNotEquals("not black", Color.Black, tone)
            }
        }
    }
}