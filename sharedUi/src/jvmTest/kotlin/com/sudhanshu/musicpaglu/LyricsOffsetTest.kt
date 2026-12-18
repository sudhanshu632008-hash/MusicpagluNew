package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.player.adjustedLyricsPosition
import com.sudhanshu.musicpaglu.ui.player.adjustedLyricsSeekTarget
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsOffsetTest {
    @Test
    fun `positive offset delays lyrics`() {
        assertEquals(8_850L, adjustedLyricsPosition(positionMs = 10_000L, offsetMs = 1_500))
    }

    @Test
    fun `negative offset advances lyrics`() {
        assertEquals(11_850L, adjustedLyricsPosition(positionMs = 10_000L, offsetMs = -1_500))
    }

    @Test
    fun `an offset of zero is the baseline, a little ahead of the lyric times`() {
        assertEquals(10_350L, adjustedLyricsPosition(positionMs = 10_000L, offsetMs = 0))
        assertEquals(9_650L, adjustedLyricsSeekTarget(lineTimeMs = 10_000L, offsetMs = 0))
    }

    @Test
    fun `offset never produces a negative lyric clock`() {
        assertEquals(0L, adjustedLyricsPosition(positionMs = 500L, offsetMs = 1_500))
    }

    @Test
    fun `seeking a lyric includes its offset`() {
        assertEquals(11_150L, adjustedLyricsSeekTarget(lineTimeMs = 10_000L, offsetMs = 1_500))
        assertEquals(8_150L, adjustedLyricsSeekTarget(lineTimeMs = 10_000L, offsetMs = -1_500))
    }
}
