package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.player.SONG_CHANGE_HOLD_MS
import com.sudhanshu.musicpaglu.ui.player.songChangeArtGoes
import com.sudhanshu.musicpaglu.ui.player.songChangeGoes
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A change of song as one move: nothing of the new song before its cover and colours, or the hold. */
class SongChangeTest {
    @Test
    fun theChangeWaitsForBothTheCoverAndTheColours() {
        assertFalse(songChangeGoes(artReady = true, coloursReady = false, waitedMs = 100))
        assertFalse(songChangeGoes(artReady = false, coloursReady = true, waitedMs = 100))
        assertTrue(songChangeGoes(artReady = true, coloursReady = true, waitedMs = 0))
    }

    @Test
    fun theHoldEndsTheWait() {
        assertFalse(songChangeGoes(artReady = false, coloursReady = false, waitedMs = SONG_CHANGE_HOLD_MS - 1))
        assertTrue(songChangeGoes(artReady = false, coloursReady = false, waitedMs = SONG_CHANGE_HOLD_MS))
    }

    @Test
    fun theCoverWaitsForTheColoursOnlyAMoment() {
        // Never before it is in.
        assertFalse(songChangeArtGoes(artReady = false, coloursReady = true, waitedForColoursMs = 10_000))
        // In, with the colours: at once, together.
        assertTrue(songChangeArtGoes(artReady = true, coloursReady = true, waitedForColoursMs = 0))
        // In, the colours late: it waits, then goes on alone.
        assertFalse(songChangeArtGoes(artReady = true, coloursReady = false, waitedForColoursMs = 100, coloursWaitMs = 700))
        assertTrue(songChangeArtGoes(artReady = true, coloursReady = false, waitedForColoursMs = 700, coloursWaitMs = 700))
    }
}
