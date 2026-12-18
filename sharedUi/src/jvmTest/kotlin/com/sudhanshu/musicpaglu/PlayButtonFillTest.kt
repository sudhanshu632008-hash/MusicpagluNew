package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.sudhanshu.musicpaglu.ui.player.deepenedForWhite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The YT Music play button's circle, under a glyph that is always white. */
class PlayButtonFillTest {
    @Test fun lightAccentIsDeepenedUntilWhiteReads() {
        val gold = Color(0xFFDCC68C)
        val fill = deepenedForWhite(gold)
        assertTrue(fill.luminance() <= 0.3f)
        // Only as far as it needs: close to the limit, not black.
        assertTrue(fill.luminance() > 0.25f)
    }

    @Test fun darkAccentIsLeftAsItIs() {
        val red = Color(0xFF9C2A2A)
        assertEquals(red, deepenedForWhite(red))
    }
}
