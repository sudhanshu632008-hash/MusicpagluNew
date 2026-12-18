package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.sudhanshu.musicpaglu.ui.screens.MIN_DIE_CONTRAST
import com.sudhanshu.musicpaglu.ui.screens.accentDieColors
import com.sudhanshu.musicpaglu.ui.screens.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Accent die: a solid ground in the second accent, lit squares in the first, always readable. */
class LuckyDieColorsTest {

    @Test
    fun contrastRatioIsWcags() {
        assertEquals(21f, contrastRatio(Color.Black, Color.White), 0.01f)
        assertEquals(1f, contrastRatio(Color.Red, Color.Red), 0.0001f)
    }

    @Test
    fun litSquaresStandOutOnEveryGround() {
        val accents = listOf(
            Color(0xFFFFA040), Color(0xFF3060FF), Color(0xFFE91E63), Color(0xFF00C853),
            Color(0xFFFFEB3B), Color(0xFF212121), Color(0xFFF5F5F5), Color(0xFF8B5CF6),
        )
        accents.forEach { primary ->
            accents.forEach { secondary ->
                val die = accentDieColors(primary, secondary)
                assertTrue(
                    "primary $primary on secondary $secondary: ${contrastRatio(die.ground, die.lit)}",
                    contrastRatio(die.ground, die.lit) >= MIN_DIE_CONTRAST,
                )
            }
        }
    }

    @Test
    fun theGroundKeepsItsHueAndTheLitSquareItsColourWhenTheyAlreadyRead() {
        // Near-white squares on a deep blue: nothing needs to move.
        val die = accentDieColors(primary = Color(0xFFFFF3E0), secondary = Color(0xFF0D2A80))
        assertEquals(Color(0xFFFFF3E0), die.lit)
        assertTrue(die.ground.blue > die.ground.red)
    }

    @Test
    fun anUnlitSquareIsDimButThere() {
        val die = accentDieColors(primary = Color(0xFFFFA040), secondary = Color(0xFF3060FF))
        val ground = contrastRatio(die.unlit, die.ground)
        val lit = contrastRatio(die.unlit, die.lit)
        assertTrue(ground > 1.05f)
        // Nearer the ground than the lit square.
        assertTrue(ground < lit)
        assertTrue(die.unlit.luminance() in minOf(die.ground.luminance(), die.lit.luminance())..maxOf(die.ground.luminance(), die.lit.luminance()))
    }
}
