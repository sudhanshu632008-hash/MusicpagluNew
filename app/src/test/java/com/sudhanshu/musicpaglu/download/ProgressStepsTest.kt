package com.sudhanshu.musicpaglu.download

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressStepsTest {
    @Test
    fun theFirstReadingIsTold() {
        assertTrue(ProgressSteps().due(0f, nowMs = 0L))
    }

    @Test
    fun aReadingLessThanOnePercentOnIsHeldForATenthOfASecond() {
        val steps = ProgressSteps()
        assertTrue(steps.due(0.100f, nowMs = 1_000L))
        assertFalse(steps.due(0.101f, nowMs = 1_010L))
        assertFalse(steps.due(0.109f, nowMs = 1_099L))
        // The time is up, though it has hardly moved.
        assertTrue(steps.due(0.1095f, nowMs = 1_100L))
    }

    @Test
    fun aWholePercentIsToldAtOnce() {
        val steps = ProgressSteps()
        assertTrue(steps.due(0.10f, nowMs = 1_000L))
        assertTrue(steps.due(0.115f, nowMs = 1_001L))
        // Back, as after a retry, is told as well.
        assertTrue(steps.due(0.05f, nowMs = 1_002L))
    }

    @Test
    fun theEndIsAlwaysTold() {
        val steps = ProgressSteps()
        assertTrue(steps.due(0.995f, nowMs = 1_000L))
        assertTrue(steps.due(1f, nowMs = 1_001L))
    }
}
