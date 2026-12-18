package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.lyrics.LyricLine
import com.sudhanshu.musicpaglu.data.lyrics.LyricWord
import com.sudhanshu.musicpaglu.ui.player.LYRIC_FRAMES_NEEDED
import com.sudhanshu.musicpaglu.ui.player.LYRIC_IDLE_TICK_MS
import com.sudhanshu.musicpaglu.ui.player.lyricIdlePauseMs
import com.sudhanshu.musicpaglu.ui.player.lyricsAnimateWithinLines
import com.sudhanshu.musicpaglu.ui.player.panelNextChangeMs
import com.sudhanshu.musicpaglu.ui.player.stripNextChangeMs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The lyric clock rests only where nothing on screen moves with it, and it
 * always wakes before the next change it has to show.
 */
class LyricClockPacingTest {
    private val plain = listOf(
        LyricLine(timeMs = 0, text = ""),
        LyricLine(timeMs = 5_000, text = "first line"),
        LyricLine(timeMs = 9_000, text = "second line"),
        LyricLine(timeMs = 12_000, text = ""),
        LyricLine(timeMs = 20_000, text = "after the break"),
    )

    private val never: (LyricLine) -> Boolean = { false }

    @Test
    fun pauseIsHalfTheGapAndNeverLongerThanATick() {
        assertEquals(0L, lyricIdlePauseMs(1_000, LYRIC_FRAMES_NEEDED))
        assertEquals(0L, lyricIdlePauseMs(1_000, 1_040))
        assertEquals(100L, lyricIdlePauseMs(1_000, 1_200))
        assertEquals(LYRIC_IDLE_TICK_MS, lyricIdlePauseMs(1_000, 9_000))
        assertEquals(LYRIC_IDLE_TICK_MS, lyricIdlePauseMs(1_000, Long.MAX_VALUE))
    }

    @Test
    fun stripRestsOnAPlainLineUntilTheNextOne() {
        assertEquals(9_000L, stripNextChangeMs(plain, 6_000, never))
        assertEquals(12_000L, stripNextChangeMs(plain, 10_000, never))
    }

    @Test
    fun stripRunsFramesWhereSomethingMoves() {
        // The intro bar, and the break bar.
        assertEquals(LYRIC_FRAMES_NEEDED, stripNextChangeMs(plain, 2_000, never))
        assertEquals(LYRIC_FRAMES_NEEDED, stripNextChangeMs(plain, 15_000, never))
        // The first moments of a line.
        assertEquals(LYRIC_FRAMES_NEEDED, stripNextChangeMs(plain, 5_100, never))
        // A line too long for its space scrolls.
        assertEquals(LYRIC_FRAMES_NEEDED, stripNextChangeMs(plain, 6_000) { it.text == "first line" })
        // A line with word timing sweeps.
        val worded = listOf(
            LyricLine(
                timeMs = 1_000,
                text = "a b",
                words = listOf(LyricWord(1_000, 1_500, "a"), LyricWord(1_500, 3_000, "b")),
            ),
            LyricLine(timeMs = 4_000, text = "c"),
        )
        assertEquals(LYRIC_FRAMES_NEEDED, stripNextChangeMs(worded, 2_000, never))
    }

    @Test
    fun panelWakesBeforeTheScrollLeadOfTheNextLine() {
        assertEquals(9_000L - 500L, panelNextChangeMs(plain, 6_000, scrollLeadMaxMs = 500))
        assertEquals(LYRIC_FRAMES_NEEDED, panelNextChangeMs(plain, 15_000, scrollLeadMaxMs = 500))
    }

    @Test
    fun onlyLineTimedSongsMayRest() {
        assertFalse(lyricsAnimateWithinLines(plain))
        val withBacking = plain + LyricLine(
            timeMs = 30_000,
            text = "lead",
            background = LyricLine(timeMs = 30_500, text = "(echo)"),
        )
        assertTrue(lyricsAnimateWithinLines(withBacking))
    }
}
