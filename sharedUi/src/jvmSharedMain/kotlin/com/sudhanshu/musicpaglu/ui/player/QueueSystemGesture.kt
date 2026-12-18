package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/*
 * Keeps the player's pull-up (which opens the queue) apart from the system's
 * own swipe up from the bottom edge (home, recents).
 *
 * With gesture navigation, Android first gives the app the start of a swipe up
 * from the bottom, and only then takes the touch over for the system. The
 * pull-up read that start as its own drag. It ended on a fast release, and a
 * fast release opens the queue ("flick"). So the queue was open when the user
 * came back from recents. Two guards, so that neither depends on how a phone
 * draws its gesture area:
 *
 *  1. A pull-up that starts in the system's gesture area, or just above it, is
 *     left to the system ([inSystemGestureZone]).
 *  2. A queue that a swipe opened, and that is followed within
 *     [QUEUE_UNDO_WINDOW_MS] by the app leaving the screen, is put away
 *     ([queueOpenedByLeavingSwipe]).
 */

/** How long after the queue opens an app pause still counts as the same swipe. */
internal const val QUEUE_UNDO_WINDOW_MS = 1200L

/**
 * Extra room above the system's gesture area that a pull-up leaves alone.
 * A thumb starts a swipe for recents a little above the true edge.
 */
internal val SYSTEM_GESTURE_SLACK = 24.dp

/**
 * True when a touch that went down at [startY] (the player column's own
 * coordinates, [columnHeight] tall) is inside the bottom [zone] pixels.
 * A [zone] of 0 or less is "no system gesture", so nothing is left out.
 */
internal fun inSystemGestureZone(startY: Float, columnHeight: Float, zone: Float): Boolean =
    zone > 0f && startY >= columnHeight - zone

/**
 * How tall, in pixels, the strip at the foot of the player column is that the
 * system keeps for its swipe up. Zero with 3-button navigation, which has no
 * such swipe.
 *
 * The column already stops above the navigation bar, so only the part of the
 * gesture area that is taller than the bar counts, plus [slack].
 */
internal fun systemGestureZone(gestureBottom: Int, navigationBottom: Int, slack: Float): Float =
    if (gestureBottom <= 0) 0f else (gestureBottom - navigationBottom).coerceAtLeast(0) + slack

/**
 * True when the app paused at [pausedAtMs] soon enough after the queue opened
 * at [openedAtMs] for the two to be one swipe. [openedAtMs] is null when the
 * queue was already open at the start (restored), which is never undone.
 */
internal fun queueOpenedByLeavingSwipe(
    openedAtMs: Long?,
    pausedAtMs: Long,
    windowMs: Long = QUEUE_UNDO_WINDOW_MS,
): Boolean = openedAtMs != null && pausedAtMs - openedAtMs in 0L..windowMs

/**
 * When the queue last turned open, in milliseconds. The first change that
 * [startedOpen] already explains is the player's own start: a queue open then
 * was restored, not swiped open, so it has no time.
 */
internal class QueueOpenClock(private var startedOpen: Boolean) {
    var openedAtMs: Long? = null
        private set

    fun changed(open: Boolean, nowMs: Long) {
        openedAtMs = if (open && !startedOpen) nowMs else null
        startedOpen = false
    }
}

/** [systemGestureZone] for this window, in pixels. A separate function keeps [NowPlayingScreen] smaller. */
@Composable
internal fun rememberSystemGestureZone(): Float {
    val density = LocalDensity.current
    val gestureBottom = systemGestureBottomPx()
    val navigationBottom = WindowInsets.navigationBars.getBottom(density)
    return systemGestureZone(gestureBottom, navigationBottom, with(density) { SYSTEM_GESTURE_SLACK.toPx() })
}

/**
 * Calls [putAway] when the app pauses right after [queueOpen] turned true.
 * See the note at the top of this file.
 */
@Composable
internal fun PutQueueAwayWhenLeftAtOnce(queueOpen: Boolean, putAway: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val open by rememberUpdatedState(queueOpen)
    val act by rememberUpdatedState(putAway)
    // A plain holder: nothing reads it to draw.
    val clock = remember { QueueOpenClock(startedOpen = queueOpen) }
    LaunchedEffect(queueOpen) { clock.changed(queueOpen, System.nanoTime() / 1_000_000L) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && open) {
                if (queueOpenedByLeavingSwipe(clock.openedAtMs, System.nanoTime() / 1_000_000L)) act()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
}
