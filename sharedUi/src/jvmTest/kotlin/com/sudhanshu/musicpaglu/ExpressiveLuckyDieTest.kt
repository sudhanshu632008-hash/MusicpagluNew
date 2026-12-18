package com.sudhanshu.musicpaglu

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import com.sudhanshu.musicpaglu.ui.player.squiggleSecondary
import com.sudhanshu.musicpaglu.ui.player.tonalInk
import com.sudhanshu.musicpaglu.ui.screens.DIE_FACE_COORDS
import com.sudhanshu.musicpaglu.ui.screens.DieSpring
import com.sudhanshu.musicpaglu.ui.screens.dieSettleTarget
import com.sudhanshu.musicpaglu.ui.screens.diePoseAt
import com.sudhanshu.musicpaglu.ui.screens.pipAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Google theme's Material 3 Expressive die: its faces, its spring, its landing and its colours. */
class ExpressiveLuckyDieTest {

    @Test
    fun eachFaceShowsItsPips() {
        (1..6).forEach { face ->
            val spots = DIE_FACE_COORDS.getValue(face).toSet()
            // Pips that stand together read as one: a face shows as many spots as its number.
            assertEquals("face $face", face, spots.size)
        }
        // Five: the corners and the middle.
        assertEquals(
            setOf(Offset(0f, 0f), Offset(-125f, -125f), Offset(125f, -125f), Offset(-125f, 125f), Offset(125f, 125f)),
            DIE_FACE_COORDS.getValue(5).toSet(),
        )
    }

    @Test
    fun theSpringOvershootsAboutNinePercentAndComesToRest() {
        assertEquals(0f, DieSpring.transform(0f), 0f)
        assertEquals(1f, DieSpring.transform(1f), 0f)
        val peak = (0..100).maxOf { DieSpring.transform(it / 100f) }
        assertEquals(1.095f, peak, 0.002f)
    }

    @Test
    fun aLandingTurnsOnToAnUprightAtLeastTwentyDegreesAhead() {
        listOf(0f to 0f, 30f to 100f, 359f to 271f, 1000f to 45f, 12.5f to 167.5f).forEach { (orbit, die) ->
            val (o, d) = dieSettleTarget(orbit, die)
            val total = o + d
            assertEquals("upright for $orbit/$die", 0f, total % 180f, 0.001f)
            assertTrue("ahead for $orbit/$die", total >= orbit + die + 20f - 0.001f)
            assertTrue("forward only", o >= orbit && d >= die)
        }
    }

    @Test
    fun theRoundsBeginAndEndAtRest() {
        val start = diePoseAt(0f)
        assertEquals(0f, start.angle, 0f)
        assertEquals(1f, start.scaleX, 0f)
        // Halfway through a beat the die is a cushion, turned on toward the next quarter.
        val mid = diePoseAt(0.14f)
        assertEquals(45f, mid.angle, 0.01f)
        assertTrue(mid.scaleY > 1f)
        (0 until 6).forEach { assertEquals(Offset.Zero, pipAt(it, 0f)) }
    }

    @Test
    fun theDieReadsOnTheSecondAccent() {
        listOf(
            Color(0xFFE8C46A), Color(0xFF7FA8FF), Color(0xFFFF7FAA), Color(0xFF2E5BFF),
            Color(0xFF3E2723), Color(0xFF8CE6A0), Color(0xFFFFF59D),
        ).forEach { primary ->
            val fill = squiggleSecondary(primary, emptyList())
            assertTrue("die on $fill", inkContrast(tonalInk(fill), fill) >= 4.5f)
        }
    }

    @Test
    fun theTileIsASixLobedCookieInsideItsBox() {
        val samples = 3600
        val radii = (0 until samples).map { com.sudhanshu.musicpaglu.ui.screens.tileCookieRadius((2 * Math.PI * it / samples).toFloat()) }
        // Inside the box, touching it at the lobes, shallow notches.
        assertTrue(radii.all { it <= 1f + 1e-6f && it >= 1f - com.sudhanshu.musicpaglu.ui.screens.TILE_NOTCH_DEPTH - 1e-6f })
        assertEquals(1f, radii.max(), 1e-4f)
        // Six lobes: six notches between them round the edge (the lobes are
        // broad and flat-topped, so the notches are what is counted).
        val notches = radii.indices.count { i ->
            val prev = radii[(i - 1 + samples) % samples]
            val next = radii[(i + 1) % samples]
            radii[i] < prev && radii[i] <= next && radii[i] < 1f - com.sudhanshu.musicpaglu.ui.screens.TILE_NOTCH_DEPTH / 2f
        }
        assertEquals(6, notches)
    }

    @Test
    fun theTileSpeedsUpForARollWithoutAJump() {
        val rest = com.sudhanshu.musicpaglu.ui.screens.tileSpinSpeed(false)
        val roll = com.sudhanshu.musicpaglu.ui.screens.tileSpinSpeed(true)
        assertTrue(roll > rest * 10)
        // Rest is a turn in about fifty seconds.
        assertEquals(360f / 50f, rest, 0.01f)
        val ramp = (0..100).map { com.sudhanshu.musicpaglu.ui.screens.tileSpeedRamp(rest, roll, it / 100f) }
        assertEquals(rest, ramp.first(), 1e-4f)
        assertEquals(roll, ramp.last(), 1e-3f)
        ramp.zipWithNext().forEach { (a, b) ->
            assertTrue("only up", b >= a - 1e-4f)
            assertTrue("no jump", b - a < (roll - rest) * 0.05f)
        }
    }}
