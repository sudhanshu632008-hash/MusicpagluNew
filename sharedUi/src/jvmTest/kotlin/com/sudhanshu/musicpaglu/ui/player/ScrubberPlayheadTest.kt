package com.sudhanshu.musicpaglu.ui.player

import com.sudhanshu.musicpaglu.playback.PlaybackPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The player's seek bar is drawn off a clock that runs between the player's readings, so it
 * glides rather than moving in a step at each reading.
 */
class ScrubberPlayheadTest {

    private fun playhead(positionMs: Long, durationMs: Long = 200_000L, startMs: Long = 0L): ScrubberPlayhead {
        val position = PlaybackPosition().also { it.report(positionMs) }
        return ScrubberPlayhead(PlayerScrub(), position).also {
            it.startMs = startMs
            it.durationMs = durationMs
        }
    }

    @Test
    fun theTimesReadThePlayersOwnReading() {
        assertEquals(0.25f, playhead(positionMs = 50_000L)(), 0.0001f)
    }

    @Test
    fun theBarIsDrawnWhereTheClockSaysBetweenTwoReadings() {
        val p = playhead(positionMs = 50_000L)
        assertEquals(0.251f, p.at(50_200L), 0.0001f)
        assertEquals(0.25f, p(), 0.0001f)
    }

    @Test
    fun aSampleOfTheSongIsTheWholeBar() {
        val p = playhead(positionMs = 70_000L, durationMs = 20_000L, startMs = 60_000L)
        assertEquals(0.5f, p(), 0.0001f)
        assertEquals(0.75f, p.at(75_000L), 0.0001f)
        // Before the sample and past its end the bar stays at its ends.
        assertEquals(0f, p.at(10_000L), 0f)
        assertEquals(1f, p.at(90_000L), 0f)
    }

    @Test
    fun aDragWinsOverTheClock() {
        val scrub = PlayerScrub()
        val p = ScrubberPlayhead(scrub, PlaybackPosition().also { it.report(50_000L) }).also { it.durationMs = 200_000L }
        scrub.drag(0.8f)
        assertEquals(0.8f, p.at(50_200L), 0f)
        assertEquals(0.8f, p(), 0f)
        // Let go: the bar stays where it was dropped until the player gets there.
        scrub.release { }
        assertEquals(0.8f, p.at(50_400L), 0f)
    }

    @Test
    fun aThreeMinuteSongIsToldInStepsOfThirtyMilliseconds() {
        assertEquals(30L, playheadStepMs(180_000L))
        assertFalse(playheadMoved(drawnMs = 1_000L, nowMs = 1_029L, stepMs = 30L))
        assertTrue(playheadMoved(drawnMs = 1_000L, nowMs = 1_030L, stepMs = 30L))
        // A seek back is a move too.
        assertTrue(playheadMoved(drawnMs = 1_000L, nowMs = 400L, stepMs = 30L))
    }

    @Test
    fun aShortOrUnknownLengthIsToldOnEveryFrame() {
        assertEquals(1L, playheadStepMs(0L))
        assertEquals(5L, playheadStepMs(30_000L))
        assertEquals(0L, playheadRestMs(playheadStepMs(30_000L)))
        // A long song sleeps between two tellings, but never a whole step: the next lands on a frame.
        assertEquals(22L, playheadRestMs(30L))
        assertTrue(playheadRestMs(600L) < 600L)
    }

    @Test
    fun betweenTwoReadingsTheBarMovesOnEveryStepAndNeverBack() {
        // The player is read twice a second; the screen draws 120 times a second.
        val clock = LyricClock(startMs = 10_000L)
        var reported = 10_000L
        var sampledAt = 0.0
        var last = 10_000L
        var largest = 0L
        var frame = 0
        while (frame * FRAME_MS <= 6_000.0) {
            val now = frame * FRAME_MS
            if (now - sampledAt >= 500.0) {
                sampledAt = now
                reported = 10_000L + now.toLong()
            }
            val drawn = clock.frame(nowMs = now, reportedMs = reported, sampledAtMs = sampledAt, discontinuity = 0L)
            assertTrue("went back at $now: $last to $drawn", drawn >= last)
            largest = maxOf(largest, drawn - last)
            last = drawn
            frame++
        }
        // Off the readings alone every move was 500 ms of the song at once.
        assertTrue("largest move $largest ms", largest <= 2 * FRAME_MS.toLong() + 2L)
        assertEquals(16_000.0, last.toDouble(), 60.0)
    }

    @Test
    fun aSeekIsTakenAtOnce() {
        val clock = LyricClock(startMs = 10_000L)
        clock.frame(nowMs = 0.0, reportedMs = 10_000L, sampledAtMs = 0.0, discontinuity = 0L)
        clock.frame(nowMs = 8.0, reportedMs = 10_000L, sampledAtMs = 0.0, discontinuity = 0L)
        // The player says it jumped, and where it landed.
        val drawn = clock.frame(nowMs = 16.0, reportedMs = 150_000L, sampledAtMs = 16.0, discontinuity = 1L)
        assertEquals(150_000.0, drawn.toDouble(), 20.0)
    }

    private companion object {
        const val FRAME_MS = 1000.0 / 120.0
    }
}
