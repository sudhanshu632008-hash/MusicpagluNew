package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.player.marqueeFractionOf
import com.sudhanshu.musicpaglu.ui.player.marqueeMillisLeft
import org.junit.Assert.assertEquals
import org.junit.Test

/** A crawling line held (the queue up) and let go goes on from where it stood. */
class MarqueeResumeTest {
    @Test
    fun aLineHeldPartWayFinishesItsPassFromThereAtTheSamePace() {
        // 600 px a pass at 0.06 px/ms: a whole pass 10 s, half of it 5 s.
        assertEquals(10_000, marqueeMillisLeft(offset = 0f, travelPx = 600, pxPerMs = 0.06f))
        assertEquals(5_000, marqueeMillisLeft(offset = -300f, travelPx = 600, pxPerMs = 0.06f))
        // At the end of a pass: next to nothing left, never back to a whole one.
        assertEquals(16, marqueeMillisLeft(offset = -600f, travelPx = 600, pxPerMs = 0.06f))
    }

    @Test
    fun theHeadersCopyStandsAtTheSameFractionOfItsOwnTravel() {
        assertEquals(0.5f, marqueeFractionOf(0.5f), 0f)
        assertEquals(1f, marqueeFractionOf(1.4f), 0f)
        assertEquals(0f, marqueeFractionOf(-0.2f), 0f)
    }
}
