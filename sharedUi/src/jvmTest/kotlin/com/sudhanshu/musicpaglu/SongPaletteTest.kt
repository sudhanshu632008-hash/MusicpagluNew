package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.sudhanshu.musicpaglu.ui.player.SongColors
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import com.sudhanshu.musicpaglu.ui.player.mixSongColors
import com.sudhanshu.musicpaglu.ui.player.secondaryToneForWhite
import com.sudhanshu.musicpaglu.ui.player.settledSongColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The one palette: one target per song, and one even move from the old colours to the new. */
class SongPaletteTest {
    private val tint = Color(0xFF2E5BFF)
    private val swatches = listOf(Color(0xFFE8A04A), Color(0xFF2E5BFF), Color(0xFF101010))

    @Test
    fun onlyASongWithBothColoursReadIsATarget() {
        // Loading, the tint read but not the sleeve, the sleeve read but not the tint: no target.
        val emissions = listOf(null to null, tint to null, null to swatches, tint to swatches)
        val targets = emissions.map { (t, s) -> settledSongColors(t, s) }
        assertNull(targets[0])
        assertNull(targets[1])
        assertNull(targets[2])
        // Exactly one target, from the full read.
        assertEquals(1, targets.filterNotNull().distinct().size)
    }

    @Test
    fun theMoveStaysOnTheLineFromOldToNew() {
        val old = SongColors(Color(0xFFB98A3E), Color(0xFF8FB7E8))
        val new = settledSongColors(tint, swatches)!!
        assertEquals(old, mixSongColors(old, new, 0f))
        assertEquals(new, mixSongColors(old, new, 1f))
        // Each colour moves one way only through Oklab, no detour through other hues.
        listOf<(SongColors) -> Color>({ it.primary }, { it.secondary }).forEach { pick ->
            val a = pick(old).convert(ColorSpaces.Oklab)
            val b = pick(new).convert(ColorSpaces.Oklab)
            var lastT = -1f
            for (i in 0..20) {
                val c = pick(mixSongColors(old, new, i / 20f)).convert(ColorSpaces.Oklab)
                // Where along a to b this colour is, by its largest component change.
                val axis = listOf(b.red - a.red, b.green - a.green, b.blue - a.blue).withIndex().maxBy { kotlin.math.abs(it.value) }
                val t = when (axis.index) {
                    0 -> (c.red - a.red) / axis.value
                    1 -> (c.green - a.green) / axis.value
                    else -> (c.blue - a.blue) / axis.value
                }
                assertTrue("moves forward", t >= lastT - 1e-3f)
                lastT = t
            }
        }
    }

    @Test
    fun thePageIsEasedWithTheSongsColoursNotWorkedOutMidWay() {
        // A rule with a step in it, as the Vibrant page's is at grey.
        com.sudhanshu.musicpaglu.ui.player.SongPalette.pageOf = { if (it.red > it.blue) Color(0xFF402010) else Color(0xFF202040) }
        try {
            val old = settledSongColors(Color(0xFFE07030), listOf(Color(0xFFE07030)))!!
            val new = settledSongColors(Color(0xFF3050E0), listOf(Color(0xFF3050E0)))!!
            assertEquals(Color(0xFF402010), old.page)
            assertEquals(Color(0xFF202040), new.page)
            // Each step of the change moves the page by a little, never at once.
            var last = old.page!!
            for (i in 1..20) {
                val page = mixSongColors(old, new, i / 20f).page!!
                val jump = kotlin.math.abs(page.red - last.red) + kotlin.math.abs(page.green - last.green) + kotlin.math.abs(page.blue - last.blue)
                assertTrue("no leap at step $i", jump < 0.05f)
                last = page
            }
            assertEquals(new.page, mixSongColors(old, new, 1f).page)
            // The tone white words go on moves the same way: a little at each step.
            var tone = old.whiteTone!!
            for (i in 1..20) {
                val t = mixSongColors(old, new, i / 20f).whiteTone!!
                assertTrue("tone moves a little at step $i", kotlin.math.abs(t.red - tone.red) + kotlin.math.abs(t.green - tone.green) + kotlin.math.abs(t.blue - tone.blue) < 0.15f)
                assertTrue("white reads on it at step $i", com.sudhanshu.musicpaglu.ui.player.inkContrast(Color.White, t) >= 4.4f)
                tone = t
            }
        } finally {
            com.sudhanshu.musicpaglu.ui.player.SongPalette.pageOf = null
        }
    }

    @Test
    fun theGoogleToneAlwaysCarriesWhiteWords() {
        listOf(Color(0xFFFFF59D), Color(0xFF8CE6A0), Color(0xFF2E5BFF), Color(0xFFE8C46A), Color(0xFF9E9E9E)).forEach { second ->
            val tone = secondaryToneForWhite(SongColors(Color(0xFFE8C46A), second))
            assertTrue("white on $tone", inkContrast(Color.White, tone) >= 4.5f)
        }
    }
}