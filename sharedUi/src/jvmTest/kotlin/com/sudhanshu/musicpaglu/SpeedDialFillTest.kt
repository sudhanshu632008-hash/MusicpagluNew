package com.sudhanshu.musicpaglu

import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.ui.screens.SLOT_BLANK
import com.sudhanshu.musicpaglu.ui.screens.SLOT_HISTORY
import com.sudhanshu.musicpaglu.ui.screens.SLOT_LUCKY
import com.sudhanshu.musicpaglu.ui.screens.dialSlots
import com.sudhanshu.musicpaglu.ui.screens.finishDialPages
import com.sudhanshu.musicpaglu.ui.screens.speedDialFill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A tablet's split-window dial: tiles that fill the height, and a last page finished with spare picks. */
class SpeedDialFillTest {
    private fun tile(id: String, art: String? = "https://art/$id") = ShelfItem(title = id, subtitle = "", thumbnailUrl = art, videoId = id, browseId = null)
    private val dial = (1..36).map { tile("d$it") }
    private val spares = (1..36).map { tile("s$it") }

    @Test
    fun onItsSideTheDialKeepsItsRowsAndFillsTheHeight() {
        // The Pad 3's pages pane on its side: about 760dp across, 720dp for the dial.
        val fill = speedDialFill(contentWidth = 760.dp, rows = 4, maxShelfHeight = 720.dp)
        assertEquals(4, fill.rows)
        // Four rows and their gaps take the whole height, the page heading and dots aside.
        val used = fill.side * 4 + 8.dp * 3
        assertEquals((720 - 24 - 16).toFloat(), used.value, 0.5f)
    }

    @Test
    fun uprightItHasAsManyRowsAsFillTheHeight() {
        // The pane upright: about 530dp across and 1100dp for the dial.
        val fill = speedDialFill(contentWidth = 530.dp, rows = 4, maxShelfHeight = 1100.dp)
        assertTrue("more rows than the setting", fill.rows > 4)
        // No wider than three across the width allows, and the height filled.
        assertTrue(fill.side <= (530.dp - 16.dp) / 3)
        assertEquals((1100 - 24 - 16).toFloat(), (fill.side * fill.rows + 8.dp * (fill.rows - 1)).value, 0.5f)
    }

    @Test
    fun theLastPageIsFinishedWithSparesTheDieAndHistoryInTheirPlaces() {
        for (rows in 4..7) {
            val perPage = 3 * rows
            val items = finishDialPages(dial, spares, perPage, extraSlots = 2)
            val slots = dialSlots(items.size, pinned = 0, perPage = perPage, lucky = true, history = true)
            // Whole pages: the last column is full, nothing blank before the history tile.
            assertEquals("rows $rows", 0, slots.size % perPage)
            assertFalse("rows $rows", slots.any { it == SLOT_BLANK })
            // The die is the bottom tile of the third column; the history tile is last.
            assertEquals("rows $rows", SLOT_LUCKY, slots[perPage - 1])
            assertEquals("rows $rows", SLOT_HISTORY, slots.last())
            // The dial's 36 first and in their order, then the spares in theirs.
            val shown = slots.filter { it >= 0 }.map { items[it].videoId }
            assertEquals("rows $rows", dial.map { it.videoId }, shown.take(36))
            assertTrue("rows $rows", shown.drop(36).all { it!!.startsWith("s") })
            assertEquals("rows $rows", shown.drop(36), spares.map { it.videoId }.take(shown.size - 36))
        }
    }

    @Test
    fun aSpareWithNoArtIsLeftOut() {
        val items = finishDialPages(dial, listOf(tile("s1", art = null), tile("s2")), perPage = 12, extraSlots = 2)
        assertEquals(listOf("s2"), items.drop(36).map { it.videoId })
    }

    @Test
    fun aSpareAlreadyOnTheDialIsNotShownTwice() {
        val items = finishDialPages(dial, listOf(tile("d1"), tile("s1"), tile("s1"), tile("s2")), perPage = 12, extraSlots = 2)
        assertEquals(listOf("s1", "s2"), items.drop(36).map { it.videoId })
    }
}
