package com.sudhanshu.musicpaglu.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** Material 3's segmented list: where each menu row falls in its group. */
class SegmentedListTest {
    @Test
    fun aRowsPlaceInItsGroup() {
        assertEquals(SegmentPlace.ONLY, segmentPlace(0, 1))
        assertEquals(SegmentPlace.FIRST, segmentPlace(0, 3))
        assertEquals(SegmentPlace.MIDDLE, segmentPlace(1, 3))
        assertEquals(SegmentPlace.LAST, segmentPlace(2, 3))
        assertEquals("outer" to "inner", segmentCorners(SegmentPlace.FIRST, "outer", "inner"))
        assertEquals("inner" to "outer", segmentCorners(SegmentPlace.LAST, "outer", "inner"))
    }

    @Test
    fun breaksSplitTheRowsIntoGroups() {
        // Tiles at the top (a break at 0), three rows, a separator at 200, two rows, a separator at 320, one row.
        val rows = mapOf("a" to 60f, "b" to 110f, "c" to 160f, "d" to 210f, "e" to 260f, "f" to 330f)
        val breaks = listOf(0f, 200f, 320f)
        assertEquals(SegmentPlace.FIRST, segmentPlaceOf("a", rows, breaks))
        assertEquals(SegmentPlace.MIDDLE, segmentPlaceOf("b", rows, breaks))
        assertEquals(SegmentPlace.LAST, segmentPlaceOf("c", rows, breaks))
        assertEquals(SegmentPlace.FIRST, segmentPlaceOf("d", rows, breaks))
        assertEquals(SegmentPlace.LAST, segmentPlaceOf("e", rows, breaks))
        assertEquals(SegmentPlace.ONLY, segmentPlaceOf("f", rows, breaks))
        // Not yet placed: round all round.
        assertEquals(SegmentPlace.ONLY, segmentPlaceOf("g", rows, breaks))
    }
}
