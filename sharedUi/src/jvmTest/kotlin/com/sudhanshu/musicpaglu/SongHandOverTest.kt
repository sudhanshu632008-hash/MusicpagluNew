package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.player.SONG_HOLD_MS
import com.sudhanshu.musicpaglu.ui.player.songHandsOver
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A change of song: the words wait for the cover, a moment at most. */
class SongHandOverTest {
    @Test
    fun theWordsWaitForTheNewCover() {
        assertFalse(songHandsOver("a", "b", artReady = false, waitedMs = 0))
        assertTrue(songHandsOver("a", "b", artReady = true, waitedMs = 0))
    }

    @Test
    fun aCoverThatDoesNotComeIsNotWaitedForLong() {
        assertFalse(songHandsOver("a", "b", artReady = false, waitedMs = SONG_HOLD_MS - 1))
        assertTrue(songHandsOver("a", "b", artReady = false, waitedMs = SONG_HOLD_MS))
    }

    @Test
    fun theSameSongChangesAtOnce() {
        assertTrue(songHandsOver("a", "a", artReady = false, waitedMs = 0))
    }
}