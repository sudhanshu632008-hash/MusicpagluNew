package com.sudhanshu.musicpaglu.ui.player

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasRecoveryTest {

    @Test
    fun retriesWithGrowingWaitsThenGivesUp() {
        val recovery = CanvasRecovery()
        val waits = (1..CANVAS_MAX_RETRIES).map {
            (recovery.onFailure(CanvasFailure.NETWORK, hasFallback = false, onFallback = false) as CanvasRecovery.Step.Retry).afterMs
        }
        assertEquals(listOf(1_000L, 2_000L, 4_000L), waits)
        assertEquals(CanvasRecovery.Step.GiveUp, recovery.onFailure(CanvasFailure.NETWORK, false, false))
    }

    @Test
    fun decoderErrorAsksForALowerRenditionAndTheOtherOneAtOnce() {
        val recovery = CanvasRecovery()
        val step = recovery.onFailure(CanvasFailure.DECODER, hasFallback = true, onFallback = false) as CanvasRecovery.Step.Retry
        assertTrue(step.lowerVariant)
        assertTrue(step.useFallback)
        // Kept lower after that, whatever the next failure is.
        val next = recovery.onFailure(CanvasFailure.NETWORK, hasFallback = true, onFallback = true) as CanvasRecovery.Step.Retry
        assertTrue(next.lowerVariant)
        assertFalse(next.useFallback)
    }

    @Test
    fun otherRenditionOnlyFromTheSecondFailureOfAnyOtherKind() {
        val recovery = CanvasRecovery()
        val first = recovery.onFailure(CanvasFailure.STALL, hasFallback = true, onFallback = false) as CanvasRecovery.Step.Retry
        assertFalse(first.useFallback)
        val second = recovery.onFailure(CanvasFailure.STALL, hasFallback = true, onFallback = false) as CanvasRecovery.Step.Retry
        assertTrue(second.useFallback)
        val noFallback = CanvasRecovery()
        noFallback.onFailure(CanvasFailure.STALL, hasFallback = false, onFallback = false)
        val again = noFallback.onFailure(CanvasFailure.STALL, hasFallback = false, onFallback = false) as CanvasRecovery.Step.Retry
        assertFalse(again.useFallback)
    }

    @Test
    fun aLongHealthyStretchForgetsTheFailures() {
        val recovery = CanvasRecovery()
        recovery.onFailure(CanvasFailure.STALL, false, false)
        recovery.onFailure(CanvasFailure.STALL, false, false)
        recovery.onPlaying(0L)
        recovery.onPlaying(CANVAS_HEALTHY_MS - 1)
        assertEquals(2, recovery.attempts)
        recovery.onPlaying(CANVAS_HEALTHY_MS)
        assertEquals(0, recovery.attempts)
    }

    @Test
    fun aBreakInTheHealthyStretchStartsItOver() {
        val recovery = CanvasRecovery()
        recovery.onFailure(CanvasFailure.STALL, false, false)
        recovery.onPlaying(0L)
        recovery.onNotPlaying()
        recovery.onPlaying(CANVAS_HEALTHY_MS)
        assertEquals(1, recovery.attempts)
        recovery.onPlaying(CANVAS_HEALTHY_MS * 2)
        assertEquals(0, recovery.attempts)
    }

    @Test
    fun errorCodesSortIntoKinds() {
        assertEquals(CanvasFailure.DECODER, canvasFailureOf(PlaybackException.ERROR_CODE_DECODER_INIT_FAILED))
        assertEquals(CanvasFailure.DECODER, canvasFailureOf(PlaybackException.ERROR_CODE_DECODING_FAILED))
        assertEquals(CanvasFailure.NETWORK, canvasFailureOf(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS))
        assertEquals(CanvasFailure.NETWORK, canvasFailureOf(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED))
        assertEquals(CanvasFailure.OTHER, canvasFailureOf(PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED))
    }

    @Test
    fun progressWatchFiresOnceWhenThePositionStandsStill() {
        val watch = ProgressWatch(stallMs = 4_000L)
        assertFalse(watch.sample(true, 100L, 0L))
        assertFalse(watch.sample(true, 100L, 3_999L))
        assertTrue(watch.sample(true, 100L, 4_000L))
        // Counted afresh after firing.
        assertFalse(watch.sample(true, 100L, 4_500L))
        assertFalse(watch.sample(true, 100L, 8_000L))
        assertTrue(watch.sample(true, 100L, 8_500L))
    }

    @Test
    fun progressWatchIgnoresAPlayerThatIsMovingOrNotMeantToPlay() {
        val watch = ProgressWatch(stallMs = 4_000L)
        var position = 0L
        for (now in 0L..20_000L step 1_000L) {
            position += 1_000L
            assertFalse(watch.sample(true, position, now))
        }
        assertTrue(watch.moving)
        // Paused: never a stall, however long.
        for (now in 20_000L..40_000L step 1_000L) assertFalse(watch.sample(false, position, now))
        // Looping back to the start is movement too.
        assertFalse(watch.sample(true, 5_000L, 41_000L))
        assertFalse(watch.sample(true, 0L, 42_000L))
        assertTrue(watch.moving)
    }

    @Test
    fun failuresAreHeldForAMinuteOnly() {
        val keys = listOf("https://clip/a.m3u8", "https://clip/a-tall.m3u8")
        CanvasFailures.clear(keys)
        CanvasFailures.mark(keys, nowMs = 1_000L)
        assertTrue(CanvasFailures.failedRecently("https://clip/a-tall.m3u8", nowMs = 1_000L + CANVAS_FAIL_HOLD_MS - 1))
        assertEquals(1L, CanvasFailures.remainingMs("https://clip/a.m3u8", nowMs = 1_000L + CANVAS_FAIL_HOLD_MS - 1))
        assertFalse(CanvasFailures.failedRecently("https://clip/a.m3u8", nowMs = 1_000L + CANVAS_FAIL_HOLD_MS))
        assertFalse(CanvasFailures.failedRecently("https://clip/other.m3u8", nowMs = 1_000L))
        CanvasFailures.mark(keys, nowMs = 5_000L)
        CanvasFailures.clear(keys)
        assertFalse(CanvasFailures.failedRecently("https://clip/a.m3u8", nowMs = 5_000L))
    }

    @Test
    fun anEndedMusicVideoGoesBackOnlyForASeekInsideIt() {
        // The song moved back inside the picture: back to that moment.
        assertTrue(musicVideoShouldRestart(pictureMs = 60_000L, pictureDurationMs = 200_000L))
        // Still at (or past) its end: stays ended.
        assertFalse(musicVideoShouldRestart(pictureMs = 199_800L, pictureDurationMs = 200_000L))
        assertFalse(musicVideoShouldRestart(pictureMs = 230_000L, pictureDurationMs = 200_000L))
        // Length unknown.
        assertFalse(musicVideoShouldRestart(pictureMs = 1_000L, pictureDurationMs = -1L))
    }

    @Test
    fun anEndedMusicVideoGivesWayToTheCoverOnlyWithTheSongStillGoing() {
        assertTrue(musicVideoEndedEarly(audioPositionMs = 180_000L, audioDurationMs = 240_000L))
        // Its last moments: the final frame stays to the end.
        assertFalse(musicVideoEndedEarly(audioPositionMs = 239_000L, audioDurationMs = 240_000L))
        assertFalse(musicVideoEndedEarly(audioPositionMs = 10_000L, audioDurationMs = -1L))
    }
}
