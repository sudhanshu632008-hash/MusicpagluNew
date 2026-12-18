package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import com.sudhanshu.musicpaglu.playback.PlaybackPosition
import com.sudhanshu.musicpaglu.ui.rememberIsForeground
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Where the seek bar's handle is, for the two things that show it.
 *
 * Called as a function it is the player's own reading, which arrives twice a
 * second: what the times under the bar say. [at] is the same place for any
 * other moment of the song, which is how the bar itself is drawn — off
 * [rememberPlayheadGlide]'s clock, in the draw phase. Drawn off the readings,
 * the bar moved in a visible step at each one.
 *
 * A drag, and a drop the player has not caught up with yet, win over both: see
 * [PlayerScrub.shown].
 */
@Stable
internal class ScrubberPlayhead(
    private val scrub: PlayerScrub,
    val position: PlaybackPosition,
) : () -> Float {
    /** Where the bar starts in the song, and how much of the song it covers: the AI Mix sample, or all of it. */
    var startMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)

    /** Whether the music is moving, so the bar moves between the readings too. */
    var playing by mutableStateOf(false)

    override fun invoke(): Float = at(position.positionMs)

    fun at(positionMs: Long): Float = scrub.shown(positionMs - startMs, durationMs)
}

/** One per song, so everything that follows it starts over with the song. */
@Composable
internal fun rememberScrubberPlayhead(
    scrub: PlayerScrub,
    position: PlaybackPosition,
    trackId: String,
    startMs: Long,
    durationMs: Long,
    playing: Boolean,
): ScrubberPlayhead {
    val playhead = remember(scrub, position, trackId) { ScrubberPlayhead(scrub, position) }
    playhead.startMs = startMs
    playhead.durationMs = durationMs
    playhead.playing = playing
    return playhead
}

/**
 * The drawn bar is told of the playhead in this many steps of the song: four
 * or more to the pixel on any phone, so a step is not a thing the eye can find.
 */
internal const val PLAYHEAD_STEPS = 6000L

/** A frame, for the wait between two tellings: the next one lands on a frame anyway. */
private const val PLAYHEAD_FRAME_MS = 8L

/** A step shorter than this is told on every frame. */
private const val PLAYHEAD_REST_FROM_MS = 24L

/** How far the playhead goes, in song time, before the bar is drawn again. */
internal fun playheadStepMs(durationMs: Long): Long = (durationMs / PLAYHEAD_STEPS).coerceAtLeast(1L)

/** Whether the bar drawn at [drawnMs] is out by a step, either way, with the playhead at [nowMs]. */
internal fun playheadMoved(drawnMs: Long, nowMs: Long, stepMs: Long): Boolean = abs(nowMs - drawnMs) >= stepMs

/**
 * How long the clock sleeps after a frame. A three-minute song moves its bar a
 * quarter of a pixel in 30 ms, and waking for each of the frames in between
 * only to find nothing to draw is the phone kept busy for nothing.
 */
internal fun playheadRestMs(stepMs: Long): Long =
    if (stepMs >= PLAYHEAD_REST_FROM_MS) stepMs - PLAYHEAD_FRAME_MS else 0L

/**
 * The song position for the seek bar, carried forward between the player's
 * readings so the bar glides. The same clock as the lyrics' — see [LyricClock]
 * — so it runs at the rate the song is really playing at, takes a seek at
 * once, and never steps back for a reading that is merely late.
 *
 * Returned as state for the bar to read where it draws: read in composition it
 * would recompose the scrubber on every step. Stopped, and with [enabled] off
 * (Reduce animation), it is the reading itself.
 */
@Composable
internal fun rememberPlayheadGlide(playhead: ScrubberPlayhead, enabled: Boolean): LongState {
    val position = playhead.position
    val clock = remember(playhead) {
        mutableLongStateOf(Snapshot.withoutReadObservation { position.positionMs })
    }
    val engine = remember(playhead) { LyricClock(clock.longValue) }
    val moving = playhead.playing && enabled

    if (!moving) {
        LaunchedEffect(engine, position) {
            snapshotFlow { position.positionMs }.collect { positionMs ->
                engine.hold(positionMs, nanosToMs(System.nanoTime()))
                clock.longValue = positionMs
            }
        }
    }

    // Only while the app is on screen, as the lyrics' clock: see rememberLyricClock.
    val foreground = rememberIsForeground()
    LaunchedEffect(engine, position, moving, foreground) {
        if (!moving || !foreground) return@LaunchedEffect
        engine.restart()
        while (true) {
            val stepMs = Snapshot.withoutReadObservation { playheadStepMs(playhead.durationMs) }
            withFrameNanos { frameNanos ->
                val system = System.nanoTime()
                val now = if (abs(system - frameNanos) < SAME_CLOCK_NANOS) frameNanos else system
                val sampledAt = position.sampledAtNanos
                val nowMs = engine.frame(
                    nowMs = nanosToMs(now),
                    reportedMs = position.positionMs,
                    sampledAtMs = if (sampledAt > 0L) nanosToMs(sampledAt) else Double.NaN,
                    discontinuity = position.seeks.toLong(),
                )
                if (playheadMoved(clock.longValue, nowMs, stepMs)) clock.longValue = nowMs
            }
            val rest = playheadRestMs(stepMs)
            if (rest > 0L) delay(rest)
        }
    }
    return clock
}
