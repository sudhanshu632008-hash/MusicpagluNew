package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.sudhanshu.musicpaglu.ui.player.MIN_FILL_DISTANCE
import com.sudhanshu.musicpaglu.ui.player.MIN_FILL_STEP
import com.sudhanshu.musicpaglu.ui.player.MIN_INK_CONTRAST
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import com.sudhanshu.musicpaglu.ui.player.materialYouDeep
import com.sudhanshu.musicpaglu.ui.player.materialYouFill
import com.sudhanshu.musicpaglu.ui.player.materialYouSecondFill
import com.sudhanshu.musicpaglu.ui.player.oklabDistance
import com.sudhanshu.musicpaglu.ui.player.playerAccentFor
import com.sudhanshu.musicpaglu.ui.player.squiggleSecondary
import com.sudhanshu.musicpaglu.ui.player.tonalInk
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The play button and the other buttons as Material You draws them (after the
 * dark scheme's dark tones, and in the light scheme): never one colour at a
 * glance, single-hue covers included. Checked on the final fills, which is
 * where a cover like "Cataract" (pink and red, one hue family) came out as two
 * dark tones of one brick red.
 */
class FinalFillsApartTest {
    private data class Sleeve(val name: String, val tint: Color, val swatches: List<Color>)

    private val sleeves = listOf(
        Sleeve("Cataract (pink and red, one family)", Color(0xFFE8503A), listOf(Color(0xFFF2A0B0), Color(0xFFF7D0C8), Color(0xFFD9485E))),
        Sleeve("Navy, one hue", Color(0xFF3D3DFF), listOf(Color(0xFF14193D), Color(0xFF2B3C8F))),
        Sleeve("Red, one hue", Color(0xFFE03A3A), listOf(Color(0xFF7A1212), Color(0xFFB82020))),
        Sleeve("Forest green, one hue", Color(0xFF2E8B3E), listOf(Color(0xFF0F3318), Color(0xFF1E5E2A))),
        Sleeve("Purple, one hue", Color(0xFF8A4FFF), listOf(Color(0xFF2A1659), Color(0xFF5B2FB3))),
        Sleeve("Pale pink, one hue", Color(0xFFF4A6C0), listOf(Color(0xFFF8D0DD), Color(0xFFE98DAE))),
        Sleeve("Teal with pink", Color(0xFF2FA7A0), listOf(Color(0xFF1C6E6A), Color(0xFFE0607E))),
    )

    /** The play button's dark fill before: only a 1.3 step in lightness from the primary. */
    private fun before(primaryFill: Color, secondary: Color): Color {
        val primary = primaryFill.copy(alpha = 1f)
        val start = materialYouDeep(secondary)
        if (inkContrast(start, primary) >= MIN_FILL_STEP) return start
        val hsl = FloatArray(3).also { android_hsl(start, it) }
        var l = hsl[2]
        while (l < 0.7f) {
            l += 0.01f
            val lighter = Color.hsl(hsl[0], hsl[1], l)
            val ink = tonalInk(lighter)
            if (ink.luminance() < lighter.luminance() || inkContrast(ink, lighter) < MIN_INK_CONTRAST) break
            if (inkContrast(lighter, primary) >= MIN_FILL_STEP) return lighter
        }
        return start
    }

    @Test
    fun thePlayButtonIsAColourOfItsOwnInEveryScheme() {
        val rows = ArrayList<String>()
        sleeves.forEach { sleeve ->
            val accent = playerAccentFor(sleeve.tint)
            val second = squiggleSecondary(accent, sleeve.swatches)
            for (dark in listOf(true, false)) {
                val primaryFill = materialYouFill(accent, dark)
                val play = materialYouSecondFill(primaryFill, second, dark)
                val gap = oklabDistance(play, primaryFill)
                assertTrue("${sleeve.name} (${if (dark) "dark" else "light"}): ${hex(play)} vs ${hex(primaryFill)} = $gap", com.sudhanshu.musicpaglu.ui.player.fillsStandApart(play, primaryFill))
                assertTrue("${sleeve.name}: words on the play button", inkContrast(tonalInk(play), play) >= MIN_INK_CONTRAST)
                rows += "| ${sleeve.name} ${if (dark) "dark" else "light"} | ${hex(primaryFill)} | ${hex(play)} (%.2f) |".format(gap)
                if (dark) {
                    val sq = com.sudhanshu.musicpaglu.ui.player.materialYouDarkSquiggle(accent, second)
                    assertTrue("${sleeve.name}: squiggle wave beside its playhead", oklabDistance(sq.played, sq.scrubber) >= com.sudhanshu.musicpaglu.ui.player.SECONDARY_MIN_DISTANCE)
                    rows += "|   squiggle | ${hex(sq.scrubber)} | ${hex(sq.played)} (%.2f) |".format(oklabDistance(sq.played, sq.scrubber))
                    val old = before(primaryFill, second)
                    rows += "| ${sleeve.name} | ${hex(primaryFill)} | ${hex(old)} (%.2f) | ${hex(play)} (%.2f) |"
                        .format(oklabDistance(old, primaryFill), gap)
                }
            }
        }
        println("| Cover (dark scheme) | Buttons | Play before (Oklab gap) | Play after (Oklab gap) |")
        rows.forEach(::println)
    }

    private fun hex(c: Color) = "#%06X".format(c.toArgb() and 0xFFFFFF)

    private fun android_hsl(c: Color, out: FloatArray) {
        val mx = maxOf(c.red, c.green, c.blue)
        val mn = minOf(c.red, c.green, c.blue)
        val l = (mx + mn) / 2f
        val d = mx - mn
        if (d == 0f) { out[0] = 0f; out[1] = 0f; out[2] = l; return }
        val s = if (l > 0.5f) d / (2f - mx - mn) else d / (mx + mn)
        val h = when (mx) {
            c.red -> ((c.green - c.blue) / d + (if (c.green < c.blue) 6f else 0f))
            c.green -> ((c.blue - c.red) / d + 2f)
            else -> ((c.red - c.green) / d + 4f)
        } * 60f
        out[0] = h; out[1] = s; out[2] = l
    }
}
