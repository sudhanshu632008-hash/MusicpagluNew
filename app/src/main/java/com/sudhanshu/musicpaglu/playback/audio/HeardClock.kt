package com.sudhanshu.musicpaglu.playback.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * How far the player's clock has fallen behind the sound, in ms.
 *
 * On Bluetooth the player's position sometimes stops for half a second or so
 * while the sound goes on (seen on a OnePlus 15 over LDAC and AAC, every ten
 * seconds or so on a long podcast). Everything timed to that position, the
 * music video and the lyrics, then ran that far behind the sound until the
 * next pause or seek set it right.
 *
 * The audio output's own frame counter ([OutputLatency.heardMs]) does not
 * stop. From a moment when the two agree (an anchor), the sound is where the
 * anchor's position plus the frames heard since, at the playback speed. When
 * the position falls behind that by more than [STALL_MS], [lagMs] is the
 * difference, and the video and the lyrics add it. It is zero whenever the two
 * agree, so on a phone whose clock does not stop nothing changes.
 *
 * Anchored again on anything that changes the relation between the two: a
 * new audio track, a pause, a seek, a change of speed, or the position
 * running ahead of the frames (a seek or a skip it was not told about).
 */
object HeardClock {

    private val _lagMs = MutableStateFlow(0L)

    /** How far the position is behind the sound now: 0 when they agree. */
    val lagMs: StateFlow<Long> = _lagMs.asStateFlow()

    private var anchorTrack = 0
    private var anchorHeardMs = -1L
    private var anchorPositionMs = 0L
    private var anchorSpeed = 1f
    private var lastPositionMs = -1L
    private var lastAtMs = 0L

    /** Forgets the anchor: a pause, a seek, a new song. The next [update] anchors afresh. */
    @Synchronized
    fun reset() {
        anchorHeardMs = -1L
        lastPositionMs = -1L
        _lagMs.value = 0L
    }

    /**
     * One reading, about four times a second while the audio plays:
     * [positionMs] the player's position, [speed] its playback speed, [nowMs]
     * the elapsed-realtime clock.
     */
    @Synchronized
    fun update(positionMs: Long, speed: Float, nowMs: Long) {
        val heard = OutputLatency.heardMs()
        if (heard == null) {
            reset()
            return
        }
        // The position moved further than the time since the last reading
        // allows: a seek or a skip. Anchor on where it is now.
        val jumped = lastPositionMs >= 0L &&
            abs((positionMs - lastPositionMs) - (nowMs - lastAtMs) * speed) > JUMP_MS
        lastPositionMs = positionMs
        lastAtMs = nowMs
        if (anchorHeardMs < 0L || heard.track != anchorTrack || heard.ms < anchorHeardMs ||
            speed != anchorSpeed || jumped
        ) {
            anchor(heard, positionMs, speed)
            return
        }
        val expected = anchorPositionMs + ((heard.ms - anchorHeardMs) * speed).toLong()
        val behind = expected - positionMs
        when {
            // The position ran ahead of the sound: it is the anchor that is
            // stale (a gap in the frames, a flush it was not told about).
            behind < -STALL_MS -> anchor(heard, positionMs, speed)
            behind > STALL_MS -> _lagMs.value = behind.coerceAtMost(MAX_LAG_MS)
            else -> {
                _lagMs.value = 0L
                // Agreeing: move the anchor up now and then, so the speed's
                // rounding and the counters' small drift never add up.
                if (heard.ms - anchorHeardMs > REANCHOR_MS) anchor(heard, positionMs, speed)
            }
        }
    }

    private fun anchor(heard: OutputLatency.Heard, positionMs: Long, speed: Float) {
        anchorTrack = heard.track
        anchorHeardMs = heard.ms
        anchorPositionMs = positionMs
        anchorSpeed = speed
        _lagMs.value = 0L
    }

    /** Less than this apart is reading noise, not a stopped clock. */
    private const val STALL_MS = 150L

    /** A stop longer than this is not a stop but something the anchor missed. */
    private const val MAX_LAG_MS = 3_000L

    /** A move of the position this far from the time passed is a seek. */
    private const val JUMP_MS = 1_500L

    private const val REANCHOR_MS = 5_000L
}
