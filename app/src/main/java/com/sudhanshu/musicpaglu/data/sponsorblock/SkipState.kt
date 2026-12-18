package com.sudhanshu.musicpaglu.data.sponsorblock

/**
 * The skipping for one play of one video, as a state machine: pure, so every
 * case is tested off the device.
 *
 * - The position enters a part ([SponsorBlock.plan]'s): skip to its end, once.
 * - The listener seeks into a part by hand, or taps Undo: that part is left
 *   alone for the rest of this play.
 * - A part running to the end of the track: the track ends there (the next
 *   one plays, by the queue's own rules).
 */
class SkipState(private val segments: List<SponsorBlock.Segment>) {
    sealed interface Action {
        /** Seek to [toMs], past [segment]. */
        data class SeekTo(val toMs: Long, val segment: SponsorBlock.Segment) : Action

        /** The part runs to the end: the track is over. */
        data class EndTrack(val segment: SponsorBlock.Segment) : Action
    }

    /** Parts the listener chose to hear (sought into, or undone). */
    private val leftAlone = HashSet<String>()

    /** Parts already skipped this play: once each. */
    private val skipped = HashSet<String>()

    val parts: List<SponsorBlock.Segment> get() = segments

    /**
     * What to do at [positionMs] of a track [durationMs] long (unknown: 0 or
     * less). [TOLERANCE_MS] before a part's end counts as past it.
     */
    fun at(positionMs: Long, durationMs: Long): Action? {
        val part = segments.firstOrNull {
            positionMs >= it.startMs - START_EARLY_MS && positionMs < it.endMs - TOLERANCE_MS
        } ?: return null
        if (part.uuid in leftAlone || part.uuid in skipped) return null
        skipped += part.uuid
        return if (durationMs > 0 && part.endMs >= durationMs - END_SLACK_MS) {
            Action.EndTrack(part)
        } else {
            Action.SeekTo(part.endMs, part)
        }
    }

    /** The listener sought to [positionMs] by hand: a part it landed in is theirs to hear. */
    fun soughtTo(positionMs: Long) {
        segments.firstOrNull { positionMs >= it.startMs && positionMs < it.endMs - TOLERANCE_MS }
            ?.let { leftAlone += it.uuid }
    }

    /** Undo on the skip of [uuid]: heard after all, and not skipped again this play. */
    fun undo(uuid: String) {
        leftAlone += uuid
    }

    /** The part starting the track, when there is one, to start past it. */
    fun startPart(): SponsorBlock.Segment? = segments.firstOrNull { it.startMs <= START_EARLY_MS }

    companion object {
        /** Close enough to a part's end to call it past. */
        const val TOLERANCE_MS = 300L

        /** A tick may land a little before a part starts: taken as in it. */
        const val START_EARLY_MS = 150L

        /** A part ending this close to the track's end runs to its end. */
        const val END_SLACK_MS = 1_000L

        /**
         * How much of [fromMs] to [toMs] was heard, with [skipped] parts taken
         * out: listening time never counts what was skipped.
         */
        fun heardMs(fromMs: Long, toMs: Long, skipped: List<SponsorBlock.Segment>): Long {
            if (toMs <= fromMs) return 0L
            val cut = skipped.sumOf { s -> (minOf(toMs, s.endMs) - maxOf(fromMs, s.startMs)).coerceAtLeast(0L) }
            return (toMs - fromMs - cut).coerceAtLeast(0L)
        }
    }
}
