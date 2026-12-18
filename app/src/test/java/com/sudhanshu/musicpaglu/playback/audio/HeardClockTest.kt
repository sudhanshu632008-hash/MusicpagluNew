package com.sudhanshu.musicpaglu.playback.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class HeardClockTest {
    // HeardClock reads the output itself; with no track playing it resets.
    @Test
    fun noTrackMeansNoLag() {
        HeardClock.update(positionMs = 10_000L, speed = 1f, nowMs = 1_000L)
        assertEquals(0L, HeardClock.lagMs.value)
    }
}
