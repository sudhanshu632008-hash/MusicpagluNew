package com.sudhanshu.musicpaglu.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The song rows' swipe to queue: where a release queues the song, and the band turns blue. */
class QueueSwipeTest {

    @Test
    fun aRowQueuesFromFortyFivePercentOfItsWidthEitherWay() {
        assertFalse(queueSwipeCommits(offsetPx = 0f, widthPx = 1000f))
        assertFalse(queueSwipeCommits(offsetPx = 449f, widthPx = 1000f))
        assertFalse(queueSwipeCommits(offsetPx = -449f, widthPx = 1000f))
        assertTrue(queueSwipeCommits(offsetPx = 450f, widthPx = 1000f))
        assertTrue(queueSwipeCommits(offsetPx = -450f, widthPx = 1000f))
        assertTrue(queueSwipeCommits(offsetPx = -1000f, widthPx = 1000f))
    }

    @Test
    fun aRowThatHasNotBeenMeasuredNeverQueues() {
        assertFalse(queueSwipeCommits(offsetPx = 500f, widthPx = 0f))
    }
}
