package com.sudhanshu.musicpaglu.data.sources.addon

/**
 * Skips an addon for a short while after it fails a few times in a row.
 *
 * An addon that is down does not answer fast: each search or stream call
 * waits for its time limit before it fails, and the next track asks again
 * and waits again. After [failuresToSkip] failures with no success between
 * them, the addon is not asked for [skipMs], so the next source is tried at
 * once. After that time it is asked again, and the count starts from
 * nothing: three more failures in a row skip it again.
 *
 * Only faults count. A miss (the addon does not hold the track) is an answer,
 * and so is a success.
 */
class AddonFailureGate(
    private val failuresToSkip: Int = FAILURES_TO_SKIP,
    private val skipMs: Long = SKIP_MS,
) {
    private var failuresInARow = 0
    private var skipUntilMs = 0L

    /** Whether the addon is not to be asked now, at [nowMs]. */
    @Synchronized
    fun skipping(nowMs: Long): Boolean = nowMs < skipUntilMs

    /** The addon answered (a success or a miss). */
    @Synchronized
    fun recordAnswer() {
        failuresInARow = 0
    }

    /**
     * The addon failed at [nowMs]. True when this failure starts a skip.
     */
    @Synchronized
    fun recordFailure(nowMs: Long): Boolean {
        failuresInARow++
        if (failuresInARow < failuresToSkip) return false
        failuresInARow = 0
        skipUntilMs = nowMs + skipMs
        return true
    }

    companion object {
        const val FAILURES_TO_SKIP = 3
        const val SKIP_MS = 30_000L
    }
}
