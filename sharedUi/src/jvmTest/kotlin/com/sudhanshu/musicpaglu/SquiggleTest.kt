package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.ui.player.squiggleAmplitudeTarget
import com.sudhanshu.musicpaglu.ui.player.squiggleSecondary
import com.sudhanshu.musicpaglu.ui.player.squiggleY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** The Squiggle seek bar: its wave, flat while paused, and its second colour. */
class SquiggleTest {

    @Test
    fun theWaveRisesAndFallsByItsAmplitude() {
        // A quarter wavelength in, a sine is at its top.
        assertEquals(4f, squiggleY(x = 10f, wavelength = 40f, amplitude = 4f, phase = 0f), 0.001f)
        assertEquals(0f, squiggleY(x = 20f, wavelength = 40f, amplitude = 4f, phase = 0f), 0.001f)
        assertEquals(-4f, squiggleY(x = 30f, wavelength = 40f, amplitude = 4f, phase = 0f), 0.001f)
    }

    @Test
    fun aMovingPhaseSlidesTheWave() {
        // Half a turn on, the top is where the bottom was.
        assertEquals(
            squiggleY(30f, 40f, 4f, 0f),
            squiggleY(10f, 40f, 4f, 0.5f),
            0.001f,
        )
    }

    @Test
    fun pausedIsAStraightLine() {
        assertEquals(1f, squiggleAmplitudeTarget(playing = true))
        assertEquals(0f, squiggleAmplitudeTarget(playing = false))
        // At no height the wave is flat wherever it is read.
        (0..40).forEach { x -> assertEquals(0f, squiggleY(x.toFloat(), 40f, 0f, 0.3f), 0f) }
    }

    @Test
    fun theSecondColourIsAnotherHueOfTheArtwork() {
        val orange = Color(0xFFFFA040)
        val blue = Color(0xFF3060FF)
        val picked = squiggleSecondary(orange, listOf(Color(0xFFFF9030), blue))
        // Not the near-orange swatch: the blue one, lightened to read at the playhead.
        assertTrue(picked.blue > picked.red)
    }

    @Test
    fun withNoOtherHueTheSecondIsTheFirstsOwnHuePaler() {
        val orange = Color(0xFFFFA040)
        val picked = squiggleSecondary(orange, listOf(Color(0xFFFF9838), Color.Gray))
        assertNotEquals(orange, picked)
        // Still orange (more red than green, more green than blue), not a hue the sleeve lacks.
        assertTrue(picked.red > picked.green)
        assertTrue(picked.green > picked.blue)
        // Paler than the primary.
        assertTrue(picked.blue > orange.blue)
    }
}
