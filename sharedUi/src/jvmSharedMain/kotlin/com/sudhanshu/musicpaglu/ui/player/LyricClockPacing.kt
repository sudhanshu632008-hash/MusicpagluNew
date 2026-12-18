package com.sudhanshu.musicpaglu.ui.player

import com.sudhanshu.musicpaglu.data.lyrics.LyricLine

/**
 * When the lyric clock may rest between frames.
 *
 * The clock runs on every frame so that a word sweep keeps up with the
 * singer. A line with no word timing does not move between its start and the
 * next line: it is drawn the same on every frame. For those stretches the
 * clock wakes only to catch the next change, which takes the phone off a
 * render-every-frame loop for most of a line-synced song.
 *
 * A function here gives the song position (in ms) of the next change that
 * the lyrics show, or [LYRIC_FRAMES_NEEDED] when something on screen moves
 * with the clock now.
 */
internal const val LYRIC_FRAMES_NEEDED = Long.MIN_VALUE

/** The longest the clock rests at one time, so a late reading is never far behind. */
internal const val LYRIC_IDLE_TICK_MS = 250L

/** A change nearer than this is caught on frames, not after a rest. */
internal const val LYRIC_IDLE_MIN_GAP_MS = 48L

/**
 * Frames run for this long after a line starts. This covers the strip's
 * hand-over animation and the first layout of the new line, before the
 * clock can know whether that line overflows.
 */
internal const val LYRIC_IDLE_GRACE_MS = 500L

/**
 * How long the clock may rest now, in ms, with the next change at
 * [nextChangeMs]. Zero means: run the next frame.
 *
 * The rest is half the distance to the change, at most [LYRIC_IDLE_TICK_MS].
 * Half, so that the clock is still early at twice the normal speed.
 */
internal fun lyricIdlePauseMs(nowMs: Long, nextChangeMs: Long): Long {
    if (nextChangeMs == LYRIC_FRAMES_NEEDED) return 0L
    val gap = nextChangeMs - nowMs
    if (gap <= LYRIC_IDLE_MIN_GAP_MS) return 0L
    return minOf(gap / 2, LYRIC_IDLE_TICK_MS)
}

/**
 * The next change for the one-line strip above the scrubber.
 *
 * Frames are needed for a word-synced line (the sweep), a break or the intro
 * (the bar fills), a plain line that [overflows] its space (the marquee), and
 * the first [LYRIC_IDLE_GRACE_MS] of every line.
 */
internal fun stripNextChangeMs(
    lines: List<LyricLine>,
    positionMs: Long,
    overflows: (LyricLine) -> Boolean,
): Long {
    if (lines.isEmpty()) return Long.MAX_VALUE
    val index = lines.indexOfLast { it.timeMs <= positionMs }
    val firstSung = lines.indexOfFirst { !it.isGap }
    if (index < 0) {
        // Before the first line: the intro bar counts down to the first sung line.
        return if (firstSung >= 0) LYRIC_FRAMES_NEEDED else lines.first().timeMs
    }
    val line = lines[index]
    if (positionMs - line.timeMs < LYRIC_IDLE_GRACE_MS) return LYRIC_FRAMES_NEEDED
    if (line.isWordSynced) return LYRIC_FRAMES_NEEDED
    if (firstSung >= 0 && (index < firstSung || line.isGap)) return LYRIC_FRAMES_NEEDED
    if (!line.isGap && overflows(line)) return LYRIC_FRAMES_NEEDED
    return lines.getOrNull(index + 1)?.timeMs ?: Long.MAX_VALUE
}

/**
 * The next change for the full lyrics panel.
 *
 * Only a song where no line has word timing, no answering vocal and no
 * timed translation can rest: everything else animates with the clock. In
 * such a song, frames are needed through a break (the dots fill) and the
 * first [LYRIC_IDLE_GRACE_MS] of every line. Otherwise the next change is the
 * nearest line start, line end, or the point [scrollLeadMaxMs] before a line
 * start where the panel can begin to scroll to it.
 */
internal fun panelNextChangeMs(
    lines: List<LyricLine>,
    positionMs: Long,
    scrollLeadMaxMs: Long,
): Long {
    val index = lines.indexOfLast { it.timeMs <= positionMs }
    if (index >= 0) {
        val line = lines[index]
        if (positionMs - line.timeMs < LYRIC_IDLE_GRACE_MS) return LYRIC_FRAMES_NEEDED
        if (line.isGap) {
            val until = lines.getOrNull(index + 1)?.timeMs ?: line.endMs
            if (positionMs < until) return LYRIC_FRAMES_NEEDED
        }
    }
    var next = Long.MAX_VALUE
    fun consider(at: Long) {
        if (at > positionMs && at < next) next = at
    }
    for (line in lines) {
        consider(line.timeMs - scrollLeadMaxMs)
        consider(line.timeMs)
        consider(line.endMs)
        consider(line.animatesFromMs)
        consider(line.animatesUntilMs)
    }
    return next
}

/** Whether any line of the song animates with the clock between its start and the next line. */
internal fun lyricsAnimateWithinLines(lines: List<LyricLine>): Boolean = lines.any { line ->
    line.isWordSynced || line.background != null || line.timingSource != null
}
