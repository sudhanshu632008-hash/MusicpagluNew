package com.sudhanshu.musicpaglu.playback

import com.sudhanshu.musicpaglu.playback.audio.AudioBlock
import com.sudhanshu.musicpaglu.playback.audio.ReverbProcessor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** The Play button's reverb, and its pitch shift's rate. */
class ReverbProcessorTest {
    @After
    fun off() {
        ReverbProcessor.target = 0f
    }

    private fun impulse(): AudioBlock = AudioBlock(channelCount = 2, capacityFrames = 48_000).apply {
        setFrameCount(48_000)
        samples[0] = 1f
        samples[1] = 1f
    }

    @Test
    fun noReverbLeavesTheSoundAlone() {
        val reverb = ReverbProcessor().apply { configure(48_000, 2) }
        val block = impulse()
        reverb.process(block)
        assertEquals(1f, block.samples[0], 0f)
        assertTrue((2 until block.samples.size).all { block.samples[it] == 0f })
    }

    @Test
    fun aRoomRingsOnAfterTheSound() {
        ReverbProcessor.target = ReverbProcessor.amountFor(100)
        val reverb = ReverbProcessor().apply { configure(48_000, 2) }
        val block = impulse()
        reverb.process(block)
        // A tail, well after the click, and nothing that blows up.
        val tail = (24_000 until 48_000).maxOf { abs(block.samples[it]) }
        assertTrue("tail $tail", tail > 1e-5f)
        assertTrue(block.samples.all { abs(it) < 2f })
    }

    @Test
    fun aFifthIsHeardAndTheTopLeavesTheSongInFront() {
        assertTrue(ReverbProcessor.wetFor(0.2f) > 0.3f)
        assertTrue(ReverbProcessor.dryFor(1f) >= 0.65f)
        assertEquals(0f, ReverbProcessor.wetFor(0f), 0f)
        assertTrue(ReverbProcessor.feedbackFor(1f) < 0.95f)
    }

    @Test
    fun thePitchMovesWithTheSpeedOnlyWhenShifted() {
        assertEquals(1f, dialPitch(false, 1.6f), 0f)
        assertEquals(1.6f, dialPitch(true, 1.6f), 0f)
        assertEquals(0.4f, dialPitch(true, 0.4f), 0f)
    }
}
