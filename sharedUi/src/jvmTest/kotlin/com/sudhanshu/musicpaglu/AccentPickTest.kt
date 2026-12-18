package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.sudhanshu.musicpaglu.ui.graphics.ColorUtils
import com.sudhanshu.musicpaglu.ui.theme.accentOf
import com.sudhanshu.musicpaglu.ui.theme.pickAccentSwatch
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The accent a sleeve gets, from its swatches (colour and share): the
 * sleeve's own main colour, a deep one lifted to a usable tone of its hue,
 * not a small or pale part of it.
 */
class AccentPickTest {
    private fun hue(c: Color): Float = FloatArray(3).also { ColorUtils.colorToHSL(c.toArgb(), it) }[0]
    private fun gap(a: Float, b: Float): Float = abs(a - b).let { min(it, 360f - it) }
    private fun pick(vararg swatches: Pair<Long, Int>): Color =
        accentOf(Color(pickAccentSwatch(swatches.map { (rgb, pop) -> rgb.toInt() to pop })), dark = true)

    // "You and the Night": the night sky and the figures navy, the moon cream, the logo crimson.
    private val m83 = arrayOf(0xFF141C4AL to 55, 0xFF0E1230L to 25, 0xFFD8CFA8L to 18, 0xFFB0203FL to 2)

    // "X&Y": deep navy all over, the coloured blocks small.
    private val xy = arrayOf(
        0xFF00003FL to 88, 0xFFFFD500L to 2, 0xFFE53935L to 2, 0xFF009245L to 2,
        0xFF0062B1L to 2, 0xFFF58233L to 2, 0xFFFFFFFFL to 2,
    )

    @Test fun aMostlyNavySleeveIsBlueNotTheYellowOfItsMoonOrItsSmallBlocks() {
        for (sleeve in listOf(m83, xy)) {
            val accent = pick(*sleeve)
            assertTrue("${hue(accent)}", gap(hue(accent), 232f) < 25f)
        }
    }

    @Test fun warmAndMulticolourSleevesKeepTheirOwnColour() {
        // A sunset: orange over a deep red and a dusk purple.
        val sunset = pick(0xFFF28C28L to 40, 0xFF7A1E1EL to 30, 0xFF3A1F5CL to 20, 0xFFFFD46BL to 10)
        assertTrue("${hue(sunset)}", hue(sunset) < 40f || hue(sunset) > 340f)
        // A bold red sleeve on black.
        val red = pick(0xFFC62828L to 70, 0xFF111111L to 30)
        assertTrue("${hue(red)}", hue(red) < 15f || hue(red) > 345f)
        // A pastel pink with a rose detail: pink, not grey.
        val pink = pick(0xFFF4C2D7L to 60, 0xFFFFFFFFL to 30, 0xFFD9668FL to 10)
        assertTrue("${hue(pink)}", gap(hue(pink), 335f) < 25f)
        // Four colours in equal parts: one of the four, not a hue between.
        val four = pick(0xFFE53935L to 25, 0xFF1E88E5L to 25, 0xFFFDD835L to 25, 0xFF43A047L to 25)
        assertTrue("${hue(four)}", listOf(1f, 208f, 54f, 123f).any { gap(it, hue(four)) < 10f })
    }

    @Test fun aGreySleeveStaysGreyAndNearBlackIsNeverItsColour() {
        val grey = pick(0xFF777777L to 60, 0xFF101010L to 30, 0xFFF0F0F0L to 10)
        val hsl = FloatArray(3).also { ColorUtils.colorToHSL(grey.toArgb(), it) }
        assertTrue("${hsl[1]}", hsl[1] < 0.15f)
        // A near-black with a speck of hue in its rounding loses to the real colour beside it.
        val speck = pick(0xFF0A0812L to 85, 0xFF2E7D32L to 15)
        assertTrue("${hue(speck)}", gap(hue(speck), 123f) < 20f)
    }
}
