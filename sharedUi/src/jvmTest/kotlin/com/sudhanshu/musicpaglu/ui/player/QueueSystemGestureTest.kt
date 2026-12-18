package com.sudhanshu.musicpaglu.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueSystemGestureTest {
    @Test
    fun noSystemGestureLeavesNothingOut() {
        assertEquals(0f, systemGestureZone(gestureBottom = 0, navigationBottom = 144, slack = 72f), 0.001f)
        assertFalse(inSystemGestureZone(startY = 2000f, columnHeight = 2000f, zone = 0f))
    }

    @Test
    fun gestureNavigationLeavesTheSlackAboveTheBar() {
        // The bar and the gesture area are the same height: only the slack is left over.
        assertEquals(72f, systemGestureZone(gestureBottom = 72, navigationBottom = 72, slack = 72f), 0.001f)
        // A gesture area taller than the bar adds the difference.
        assertEquals(112f, systemGestureZone(gestureBottom = 112, navigationBottom = 72, slack = 72f), 0.001f)
    }

    @Test
    fun startInsideTheZoneIsTheSystems() {
        val zone = 72f
        assertTrue(inSystemGestureZone(startY = 1990f, columnHeight = 2000f, zone = zone))
        assertTrue(inSystemGestureZone(startY = 1928f, columnHeight = 2000f, zone = zone))
        assertFalse(inSystemGestureZone(startY = 1900f, columnHeight = 2000f, zone = zone))
    }

    @Test
    fun pauseRightAfterOpenPutsTheQueueAway() {
        assertTrue(queueOpenedByLeavingSwipe(openedAtMs = 10_000L, pausedAtMs = 10_300L))
        assertTrue(queueOpenedByLeavingSwipe(openedAtMs = 10_000L, pausedAtMs = 10_000L + QUEUE_UNDO_WINDOW_MS))
    }

    @Test
    fun laterPauseKeepsTheQueue() {
        assertFalse(queueOpenedByLeavingSwipe(openedAtMs = 10_000L, pausedAtMs = 10_000L + QUEUE_UNDO_WINDOW_MS + 1))
        assertFalse(queueOpenedByLeavingSwipe(openedAtMs = 10_000L, pausedAtMs = 9_000L))
    }

    @Test
    fun restoredQueueIsNeverUndone() {
        assertFalse(queueOpenedByLeavingSwipe(openedAtMs = null, pausedAtMs = 500L))
        val clock = QueueOpenClock(startedOpen = true)
        clock.changed(open = true, nowMs = 100L)
        assertNull(clock.openedAtMs)
    }

    @Test
    fun clockTimesOnlyAnOpenAfterTheStart() {
        val clock = QueueOpenClock(startedOpen = false)
        clock.changed(open = false, nowMs = 1L)
        assertNull(clock.openedAtMs)
        clock.changed(open = true, nowMs = 5_000L)
        assertEquals(5_000L, clock.openedAtMs)
        clock.changed(open = false, nowMs = 6_000L)
        assertNull(clock.openedAtMs)
    }

    @Test
    fun restoredQueueClosedAndOpenedAgainIsTimed() {
        val clock = QueueOpenClock(startedOpen = true)
        clock.changed(open = true, nowMs = 100L)
        clock.changed(open = false, nowMs = 200L)
        clock.changed(open = true, nowMs = 9_000L)
        assertEquals(9_000L, clock.openedAtMs)
    }
}
