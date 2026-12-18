package com.sudhanshu.musicpaglu.ui.player

import android.util.Log
import androidx.media3.common.PlaybackException
import com.sudhanshu.musicpaglu.data.TrackLog

/**
 * How a Canvas clip, or a music video standing in as one, gets over a
 * failure: tried again a few times with a growing wait, on a lower rendition
 * after a decoder error, on the other rendition when there is one, and then
 * given up on for a while — the cover shows meanwhile. Pure: the players
 * act on its answers.
 */
internal class CanvasRecovery(
    private val maxRetries: Int = CANVAS_MAX_RETRIES,
    private val firstWaitMs: Long = CANVAS_RETRY_FIRST_WAIT_MS,
) {
    /** What to do about the failure just reported. */
    sealed interface Step {
        /** Try again after [afterMs]; on the other rendition, or a lower one, when said. */
        data class Retry(val afterMs: Long, val useFallback: Boolean, val lowerVariant: Boolean) : Step

        /** Out of tries: show the cover, and leave the clip alone for [CANVAS_FAIL_HOLD_MS]. */
        data object GiveUp : Step
    }

    /** Failures since the clip last played well. */
    var attempts = 0
        private set

    /** Whether a decoder error has asked for the lower renditions from now on. */
    var lowerVariant = false
        private set

    private var healthySinceMs = -1L

    fun onFailure(kind: CanvasFailure, hasFallback: Boolean, onFallback: Boolean): Step {
        healthySinceMs = -1L
        attempts++
        if (attempts > maxRetries) return Step.GiveUp
        if (kind == CanvasFailure.DECODER) lowerVariant = true
        // The other rendition after a decoder error at once, or after a
        // second failure of any kind: the first one may be the broken file.
        val useFallback = hasFallback && !onFallback && (kind == CanvasFailure.DECODER || attempts >= 2)
        val wait = firstWaitMs shl (attempts - 1).coerceIn(0, 10)
        return Step.Retry(wait, useFallback, lowerVariant)
    }

    /**
     * The clip is moving on screen. Once it has done so for
     * [CANVAS_HEALTHY_MS] straight, the failures are forgotten, so a blip
     * much later gets the full set of tries again.
     */
    fun onPlaying(nowMs: Long) {
        if (attempts == 0) return
        if (healthySinceMs < 0L) {
            healthySinceMs = nowMs
        } else if (nowMs - healthySinceMs >= CANVAS_HEALTHY_MS) {
            attempts = 0
            healthySinceMs = -1L
        }
    }

    /** Not moving (paused, hidden): the healthy stretch starts over next time. */
    fun onNotPlaying() {
        healthySinceMs = -1L
    }

    fun reset() {
        attempts = 0
        lowerVariant = false
        healthySinceMs = -1L
    }
}

internal enum class CanvasFailure { NETWORK, DECODER, STALL, OTHER }

/** The kind of failure a player error is, for [CanvasRecovery]. */
internal fun canvasFailureOf(errorCode: Int): CanvasFailure = when (errorCode) {
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED,
    -> CanvasFailure.DECODER
    in 2000..2999 -> CanvasFailure.NETWORK
    else -> CanvasFailure.OTHER
}

/**
 * Notices a player that should be moving and isn't: its position has not
 * changed for [stallMs] while it was meant to play. A position that moves,
 * or a stretch where it was not meant to play, starts the count over.
 */
internal class ProgressWatch(private val stallMs: Long) {
    private var lastPositionMs = Long.MIN_VALUE
    private var stillSinceMs = -1L

    /** Whether the position moved on the last [sample]. */
    var moving = false
        private set

    /** True once, when the player has been stuck for [stallMs]; the count then starts over. */
    fun sample(shouldPlay: Boolean, positionMs: Long, nowMs: Long): Boolean {
        if (!shouldPlay) {
            reset()
            return false
        }
        if (positionMs != lastPositionMs) {
            moving = lastPositionMs != Long.MIN_VALUE
            lastPositionMs = positionMs
            stillSinceMs = nowMs
            return false
        }
        moving = false
        if (stillSinceMs >= 0L && nowMs - stillSinceMs >= stallMs) {
            reset()
            return true
        }
        return false
    }

    fun reset() {
        lastPositionMs = Long.MIN_VALUE
        stillSinceMs = -1L
        moving = false
    }
}

/**
 * Clips given up on lately, by every url they go by, with when. Kept for
 * [CANVAS_FAIL_HOLD_MS] only: after that a clip is tried afresh.
 */
internal object CanvasFailures {
    private val failedAt = HashMap<String, Long>()

    @Synchronized
    fun mark(keys: List<String>, nowMs: Long = System.currentTimeMillis()) {
        keys.forEach { failedAt[it] = nowMs }
        // A handful at most: anything older than the hold is no longer news.
        failedAt.entries.removeAll { nowMs - it.value >= CANVAS_FAIL_HOLD_MS }
    }

    @Synchronized
    fun failedRecently(key: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        remainingMs(key, nowMs) > 0L

    /** How long [key] is still left alone; zero when it isn't. */
    @Synchronized
    fun remainingMs(key: String, nowMs: Long = System.currentTimeMillis()): Long {
        val at = failedAt[key] ?: return 0L
        return (CANVAS_FAIL_HOLD_MS - (nowMs - at)).coerceAtLeast(0L)
    }

    @Synchronized
    fun clear(keys: List<String>) {
        keys.forEach { failedAt.remove(it) }
    }
}

/**
 * Whether a music video that has played to its end should be sent back to
 * the audio's moment: the audio has been moved back inside the picture
 * (a seek back), rather than run on past where the picture ends.
 */
internal fun musicVideoShouldRestart(pictureMs: Long, pictureDurationMs: Long): Boolean =
    pictureDurationMs > 0L && pictureMs < pictureDurationMs - MUSIC_VIDEO_END_SLACK_MS

/**
 * Whether a music video that has ended leaves the song with nothing to show:
 * the audio still has more than [MUSIC_VIDEO_EARLY_END_MS] to go. The last
 * moments of a music video playing as itself keep its final frame.
 */
internal fun musicVideoEndedEarly(audioPositionMs: Long, audioDurationMs: Long): Boolean =
    audioDurationMs > 0L && audioDurationMs - audioPositionMs > MUSIC_VIDEO_EARLY_END_MS

/** One tag for every Canvas recovery line, in logcat and in Copy Log. */
internal const val CANVAS_HEALTH_TAG = "CanvasHealth"

internal fun canvasHealth(message: String, about: String? = null) {
    Log.w(CANVAS_HEALTH_TAG, message)
    if (about != null) TrackLog.w(CANVAS_HEALTH_TAG, message, about = about) else TrackLog.w(CANVAS_HEALTH_TAG, message)
}

internal const val CANVAS_MAX_RETRIES = 3
internal const val CANVAS_RETRY_FIRST_WAIT_MS = 1_000L
internal const val CANVAS_FAIL_HOLD_MS = 60_000L
internal const val CANVAS_HEALTHY_MS = 15_000L

/** A clip meant to play whose position stands still this long has stalled. */
internal const val CANVAS_STALL_MS = 4_000L

/** The same for the music video, whose stream takes longer to fetch again. */
internal const val MUSIC_VIDEO_STALL_MS = 6_000L

internal const val MUSIC_VIDEO_END_SLACK_MS = 500L
internal const val MUSIC_VIDEO_EARLY_END_MS = 2_000L
