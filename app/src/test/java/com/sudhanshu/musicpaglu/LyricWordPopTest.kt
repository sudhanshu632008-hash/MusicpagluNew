package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.lyrics.LyricLine
import com.sudhanshu.musicpaglu.data.lyrics.LyricWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Pop lyric style: which word is lit, and how far each word has grown. */
class LyricWordPopTest {
    private val line = LyricLine(
        timeMs = 1_000,
        text = "Hold me now",
        words = listOf(
            LyricWord(1_000, 1_600, "Hold"),
            LyricWord(1_600, 2_000, "me"),
            LyricWord(2_400, 3_400, "now"),
        ),
    )

    @Test
    fun theWordThatHasStartedIsTheOneBeingSung() {
        assertEquals(-1, line.wordAt(999))
        assertEquals(0, line.wordAt(1_000))
        assertEquals(0, line.wordAt(1_599))
        assertEquals(1, line.wordAt(1_600))
        // In the pause before the next word, the last one sung.
        assertEquals(1, line.wordAt(2_200))
        assertEquals(2, line.wordAt(9_000))
    }

    @Test
    fun aWordIsAtRestBeforeItStarts() {
        assertEquals(0f, line.wordPop(0, 1_000), 0f)
        assertEquals(0f, line.wordPop(2, 2_399), 0f)
    }

    @Test
    fun aWordComesUpToItsSizeWithASmallBumpAndStaysThere() {
        // Part of the way in, it is a little over its size: the bump.
        val peak = (1_000L..1_160L step 10).maxOf { line.wordPop(0, it) }
        assertTrue("peak $peak", peak > 1.02f && peak < 1.15f)
        // Then it holds at its size while the word is sung.
        assertEquals(1f, line.wordPop(0, 1_400), 0.001f)
        assertEquals(1f, line.wordPop(2, 3_000), 0.001f)
    }

    @Test
    fun aWordGoesBackWhenTheNextOneStarts() {
        val falling = line.wordPop(0, 1_700)
        assertTrue("falling $falling", falling > 0f && falling < 1f)
        assertEquals(0f, line.wordPop(0, 1_900), 0f)
    }

    @Test
    fun aWordWhoseTimeEndsEarlyStaysUpUntilTheNextWord() {
        // "me" ends at 2 000 in the file, but "now" starts only at 2 400.
        assertEquals(1600L, line.popEndMs(0))
        assertEquals(2_400L, line.popEndMs(1))
        assertEquals(1f, line.wordPop(1, 2_300), 0.001f)
        // The last word has no next word: its own end.
        assertEquals(3_400L, line.popEndMs(2))
    }

    @Test
    fun aLineIsStillOutsideItsWords() {
        assertFalse(line.isPopping(1_000))
        assertTrue(line.isPopping(1_001))
        assertTrue(line.isPopping(3_500))
        assertFalse(line.isPopping(3_700))
        assertFalse(LyricLine(timeMs = 0, text = "No word times").isPopping(500))
    }
}
