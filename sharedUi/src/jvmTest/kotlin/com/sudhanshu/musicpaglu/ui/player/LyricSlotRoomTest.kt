package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A song with no lyric line: the line's room goes to the credits and the controls, and the
 * artwork keeps the place and size it has for a song with a line.
 */
class LyricSlotRoomTest {

    @Test
    fun withALineNothingIsGivenUp() {
        assertEquals(0f, lyricSlotFolded(shownPx = 96, slotPx = 96, fold = 0f, hold = 1f), 0f)
    }

    @Test
    fun withNoLineTheWholeSlotIsGivenUpOnceTheFoldHasRun() {
        assertEquals(48f, lyricSlotFolded(shownPx = 96, slotPx = 96, fold = 0.5f, hold = 1f), 0.001f)
        assertEquals(96f, lyricSlotFolded(shownPx = 96, slotPx = 96, fold = 1f, hold = 1f), 0f)
    }

    @Test
    fun aSlotThatStandsShorterWithNoLineHasGivenUpTheDifferenceAtOnce() {
        // The line stood 110 px tall; the empty slot is 96. The 14 went as the line did.
        assertEquals(14f, lyricSlotFolded(shownPx = 110, slotPx = 96, fold = 0f, hold = 1f), 0f)
        assertEquals(110f, lyricSlotFolded(shownPx = 110, slotPx = 96, fold = 1f, hold = 1f), 0f)
    }

    @Test
    fun aSlotTallerThanTheLineStoodGivesUpNothingBelowZero() {
        assertEquals(0f, lyricSlotFolded(shownPx = 90, slotPx = 96, fold = 0f, hold = 1f), 0f)
    }

    @Test
    fun withTheLineSwitchedOffNoPlaceIsKeptForIt() {
        assertEquals(0f, lyricSlotFolded(shownPx = 96, slotPx = 96, fold = 1f, hold = 0f), 0f)
        assertEquals(48f, lyricSlotFolded(shownPx = 96, slotPx = 96, fold = 1f, hold = 0.5f), 0.001f)
    }

    @Test
    fun theYtLayoutKeepsTheLinesRoomLessWhatOpensInItsStead() {
        assertEquals(30.dp, ytLineRoomKept(lineRoom = 36.dp, noLine = true, held = true))
        assertEquals(0.dp, ytLineRoomKept(lineRoom = 36.dp, noLine = false, held = true))
        // An episode, the comments, or the line switched off.
        assertEquals(0.dp, ytLineRoomKept(lineRoom = 36.dp, noLine = true, held = false))
        // A room smaller than what opens in its stead keeps nothing, not less than nothing.
        assertEquals(0.dp, ytLineRoomKept(lineRoom = 4.dp, noLine = true, held = true))
    }
}
