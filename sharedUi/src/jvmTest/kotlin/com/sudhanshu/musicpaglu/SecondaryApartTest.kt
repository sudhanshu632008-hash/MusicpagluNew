package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.sudhanshu.musicpaglu.ui.player.SECONDARY_MIN_DISTANCE
import com.sudhanshu.musicpaglu.ui.player.oklabDistance
import com.sudhanshu.musicpaglu.ui.player.playerAccentFor
import com.sudhanshu.musicpaglu.ui.player.squiggleSecondary
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The song's second colour always reads as a colour of its own beside the
 * first, sleeves of one hue included, and keeps a hue the sleeve has.
 */
class SecondaryApartTest {
    private data class Sleeve(val name: String, val tint: Color, val swatches: List<Color>)

    private val sleeves = listOf(
        Sleeve("Navy, one hue (M83-like)", Color(0xFF3D3DFF), listOf(Color(0xFF14193D), Color(0xFF1E2A66), Color(0xFF2B3C8F))),
        Sleeve("Navy with a yellow block (X&Y-like)", Color(0xFF3D3DFF), listOf(Color(0xFF16204A), Color(0xFFFFDF3D))),
        Sleeve("Teal with pink (Madeon-like)", Color(0xFF2FA7A0), listOf(Color(0xFF1C6E6A), Color(0xFFE0607E))),
        Sleeve("Red, one hue", Color(0xFFE03A3A), listOf(Color(0xFF7A1212), Color(0xFFB82020))),
        Sleeve("Forest green, one hue", Color(0xFF2E8B3E), listOf(Color(0xFF0F3318), Color(0xFF1E5E2A))),
        Sleeve("Pale pink, one hue", Color(0xFFF4A6C0), listOf(Color(0xFFF8D0DD), Color(0xFFE98DAE))),
        Sleeve("Purple, one hue", Color(0xFF8A4FFF), listOf(Color(0xFF2A1659), Color(0xFF5B2FB3))),
        Sleeve("Pale cyan, one hue", Color(0xFF9EE7F2), listOf(Color(0xFFCDF4FA), Color(0xFF7AD6E6))),
        Sleeve("Orange and blue (sunset)", Color(0xFFFF8A3D), listOf(Color(0xFFB34A12), Color(0xFF2E5BBF))),
        Sleeve("Orange with a near orange", Color(0xFFFF8A3D), listOf(Color(0xFFFFB13D), Color(0xFFCC6A26))),
    )

    /** The rule as it was before: a second sleeve colour at 0.72, else the same hue at 0.84. */
    private fun before(primary: Color, swatches: List<Color>): Color {
        val p = hsl(primary)
        val picked = swatches.map { hsl(it) }.filter { it[1] >= 0.25f && gap(it[0], p[0]) >= 35f }.maxByOrNull { it[1] }
            ?: return Color.hsl(p[0], (p[1] + 0.1f).coerceIn(0.45f, 0.95f), 0.84f)
        return Color.hsl(picked[0], picked[1].coerceIn(0.45f, 0.9f), 0.72f)
    }

    @Test
    fun everySleevesSecondReadsApartFromItsFirst() {
        val rows = sleeves.map { sleeve ->
            val primary = playerAccentFor(sleeve.tint)
            val old = before(primary, sleeve.swatches)
            val new = squiggleSecondary(primary, sleeve.swatches)
            assertTrue(
                "${sleeve.name}: ${hex(new)} is ${oklabDistance(new, primary)} from ${hex(primary)}",
                oklabDistance(new, primary) >= SECONDARY_MIN_DISTANCE - 0.005f,
            )
            // A hue the sleeve has (its first colour's, or one of its own).
            val hues = (sleeve.swatches + primary).map { hsl(it)[0] }
            assertTrue(sleeve.name, hues.any { gap(it, hsl(new)[0]) < 12f })
            "| ${sleeve.name} | ${hex(primary)} | ${hex(old)} (%.2f) | ${hex(new)} (%.2f) |"
                .format(oklabDistance(old, primary), oklabDistance(new, primary))
        }
        println("| Sleeve | Primary | Second before (Oklab gap) | Second after (Oklab gap) |")
        rows.forEach(::println)
    }

    private fun hex(c: Color) = "#%06X".format(c.toArgb() and 0xFFFFFF)

    private fun gap(a: Float, b: Float): Float {
        val d = abs(a - b) % 360f
        return if (d > 180f) 360f - d else d
    }

    private fun hsl(c: Color): FloatArray {
        val mx = maxOf(c.red, c.green, c.blue)
        val mn = minOf(c.red, c.green, c.blue)
        val l = (mx + mn) / 2f
        val d = mx - mn
        if (d == 0f) return floatArrayOf(0f, 0f, l)
        val s = if (l > 0.5f) d / (2f - mx - mn) else d / (mx + mn)
        val h = when (mx) {
            c.red -> ((c.green - c.blue) / d + (if (c.green < c.blue) 6f else 0f))
            c.green -> ((c.blue - c.red) / d + 2f)
            else -> ((c.red - c.green) / d + 4f)
        } * 60f
        return floatArrayOf(h, s, l)
    }
}
