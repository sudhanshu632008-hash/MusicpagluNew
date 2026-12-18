package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The plate a held item lifts on, in the Google theme: the second accent, toned so the item's words read. */
class HeldPlateToneTest {
    private val accents = listOf(Color(0xFFF55F47), Color(0xFF5666F6), Color(0xFF1FD038), Color(0xFFFFE066), Color(0xFF7D1234), Color(0xFF3A3A3A))

    @Test
    fun whiteWordsReadOnItInTheDarkTheme() {
        accents.forEach { accent ->
            val plate = heldPlateTone(accent, Color.White)
            assertTrue("$accent -> $plate", inkContrast(Color.White, plate) >= 4.5f)
        }
    }

    @Test
    fun darkWordsReadOnItInTheLightTheme() {
        val ink = Color(0xFF1C1B1F)
        accents.forEach { accent ->
            val plate = heldPlateTone(accent, ink)
            assertTrue("$accent -> $plate", inkContrast(ink, plate) >= 4.5f)
        }
    }

    @Test
    fun anAccentThatAlreadyReadsIsLeftAsItIs() {
        val deep = Color(0xFF7D1234)
        assertEquals(deep, heldPlateTone(deep, Color.White))
    }
}
