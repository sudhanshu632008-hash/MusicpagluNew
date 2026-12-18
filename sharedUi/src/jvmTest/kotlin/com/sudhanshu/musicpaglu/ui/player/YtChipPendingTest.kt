package com.sudhanshu.musicpaglu.ui.player

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

/** While the next song's lyrics and counts are looked for, the chips keep their places. */
class YtChipPendingTest {
    @Test
    fun aPendingRowKeepsTheChipsItHadAndIsMarkedSo() {
        val shown = YtChipFacts(counts = null, lyrics = true, lyricRow = true)
        val pending = ytPendingFacts(shown)
        assertTrue(pending.pending)
        assertEquals(true, pending.lyrics)
        assertEquals(true, pending.lyricRow)
    }

    @Test
    fun theChipsMoveSlowerThanBeforeAndDimOverHalfASecondOrMore() {
        assertTrue(YT_CHIP_MOVE_MS > 340)
        assertTrue(YT_CHIP_DIM_MS in 500..600)
    }

    @Test
    fun betweenTwoSongsWithLyricsTheLyricsChipNeverLeaves() {
        // The last song had lyrics; the next one does too, but its lookup is
        // restarted a moment after the skip, and reads "none yet" until then.
        val last = YtChipFacts(counts = null, lyrics = true, lyricRow = true)
        val stillLooking = YtChipFacts(counts = null, lyrics = false, lyricRow = false)
        for (phase in 0..2) {
            val facts = ytChipFactsAt(phase, now = stillLooking, shown = last, searched = false)
            assertTrue("phase $phase keeps the chip", facts.lyrics)
            assertTrue("phase $phase keeps the line's row", facts.lyricRow)
        }
        assertTrue(ytChipFactsAt(2, stillLooking, last, searched = false).lyricsPending)
        // Found: this song's, lit.
        val found = YtChipFacts(counts = null, lyrics = true, lyricRow = true)
        val lit = ytChipFactsAt(2, found, last, searched = true)
        assertTrue(lit.lyrics)
        assertFalse(lit.lyricsPending)
        // Confirmed none: only then does it go.
        assertFalse(ytChipFactsAt(2, stillLooking, last, searched = true).lyrics)
    }

    @Test
    fun aCountBeingLookedForIsTheWaveAndNotTheOldNumber() {
        assertEquals(YT_COUNT_LOADING, ytShownCount("2K", pending = true))
        assertEquals("2K", ytShownCount("2K", pending = false))
        assertEquals(null, ytShownCount(null, pending = true))
    }
}
