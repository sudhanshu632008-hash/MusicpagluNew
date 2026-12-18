package com.sudhanshu.musicpaglu.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Reading a cached entry's noted duration, to find the long uploads. */
class DurationTextTest {
    @Test fun readsHoursMinutesAndSeconds() {
        assertEquals(5001, durationTextSeconds("1:23:21"))
        assertEquals(245, durationTextSeconds("4:05"))
        assertEquals(59, durationTextSeconds("59"))
    }

    @Test fun refusesWhatIsNotADuration() {
        assertNull(durationTextSeconds(""))
        assertNull(durationTextSeconds("Live"))
        assertNull(durationTextSeconds("1:2:3:4"))
    }
}
