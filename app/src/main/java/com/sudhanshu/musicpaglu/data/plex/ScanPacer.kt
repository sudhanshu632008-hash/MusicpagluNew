package com.sudhanshu.musicpaglu.data.plex

import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min

/**
 * The pace a library match scan asks YouTube Music at: one shared limit for
 * all its workers together (not per worker), and a back-off that pauses
 * every worker when YouTube says "slow down".
 *
 * - Starts at [startPerSecond] requests a second in all.
 * - A 429, or a 403 / captcha / consent answer, backs off at once; any other
 *   error backs off once it is the [ERRORS_TO_BACK_OFF]th in a row.
 * - A back-off pauses everyone for 30 s, then 1, 2, 4, 8 minutes (at most
 *   10), and halves the rate (not below [minPerSecond]) for the rest of the
 *   scan.
 * - After [MAX_BACK_OFFS] back-offs with no success between them, the scan
 *   is stopped; it resumes from where it was the next time it is started.
 *
 * Pure apart from [delay]: the clock is passed in, so the rules are tested.
 */
class ScanPacer(
    startPerSecond: Double = 3.0,
    private val minPerSecond: Double = 0.5,
    private val now: () -> Long = System::currentTimeMillis,
) {
    enum class Kind { RATE_LIMITED, BLOCKED, OTHER }

    sealed interface Decision {
        /** Carry on: the error was one of a kind that does not slow the scan yet. */
        data object Go : Decision

        /** Everyone waits [ms]; the request may be asked again after. */
        data class BackOff(val ms: Long) : Decision

        /** Too many back-offs in a row: the scan ends here. */
        data object Stop : Decision
    }

    /** Thrown to a worker waiting for its turn once the scan is stopped. */
    class Stopped : Exception("The scan was stopped")

    var intervalMs: Long = (1000.0 / startPerSecond).toLong()
        private set
    private var nextSlot = 0L
    private var pausedUntil = 0L
    private var errorsInRow = 0
    var backOffsInRow = 0
        private set

    @Volatile
    var stopped = false
        private set

    /** How long to wait before asking: 0 is now (the turn is taken), -1 is never (stopped). */
    @Synchronized
    fun reserve(): Long {
        if (stopped) return -1
        val t = now()
        if (t < pausedUntil) return pausedUntil - t
        if (t < nextSlot) return nextSlot - t
        nextSlot = t + intervalMs
        return 0
    }

    /** Waits for this worker's turn. Throws [Stopped] once the scan is stopped. */
    suspend fun acquire() {
        while (true) {
            val wait = reserve()
            if (wait < 0) throw Stopped()
            if (wait == 0L) return
            delay(wait)
        }
    }

    @Synchronized
    fun succeeded() {
        errorsInRow = 0
        backOffsInRow = 0
    }

    @Synchronized
    fun failed(kind: Kind): Decision {
        if (stopped) return Decision.Stop
        errorsInRow++
        if (kind == Kind.OTHER && errorsInRow < ERRORS_TO_BACK_OFF) return Decision.Go
        if (backOffsInRow >= MAX_BACK_OFFS) {
            stopped = true
            return Decision.Stop
        }
        val wait = min(FIRST_BACK_OFF_MS shl backOffsInRow, MAX_BACK_OFF_MS)
        backOffsInRow++
        errorsInRow = 0
        pausedUntil = max(pausedUntil, now() + wait)
        intervalMs = min(intervalMs * 2, (1000.0 / minPerSecond).toLong())
        return Decision.BackOff(wait)
    }

    /** Ends the scan from outside (the listener stopped it). */
    fun stop() {
        stopped = true
    }

    companion object {
        const val ERRORS_TO_BACK_OFF = 3
        const val MAX_BACK_OFFS = 5
        const val FIRST_BACK_OFF_MS = 30_000L
        const val MAX_BACK_OFF_MS = 10 * 60_000L

        /** What kind of refusal [error] is, from the status or page YouTube answered with. */
        fun kindOf(error: Throwable): Kind {
            val text = generateSequence(error) { it.cause }.take(4)
                .joinToString(" ") { it.message.orEmpty() }
                .lowercase()
            return when {
                "429" in text || "too many requests" in text -> Kind.RATE_LIMITED
                "403" in text || "captcha" in text || "consent" in text ||
                    "unusual traffic" in text || "/sorry" in text -> Kind.BLOCKED
                else -> Kind.OTHER
            }
        }
    }
}
