package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.screens.dialDotLit
import com.sudhanshu.musicpaglu.ui.screens.mixesTriangle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Mixes Dial's place in the dots: a triangle pointing left, inside its box. */
class DialDotsTest {
    @Test
    fun theTrianglePointsLeftInsideItsBox() {
        val corners = mixesTriangle(12f, 12f)
        assertTrue(corners.all { it.x in 0f..12f && it.y in 0f..12f })
        // Its point is at the left, in the middle; its flat side at the right.
        val point = corners.minBy { it.x }
        assertTrue(point.x < 3f && kotlin.math.abs(point.y - 6f) < 0.01f)
        assertTrue(corners.count { it.x > 9f } == 2)
    }

    @Test
    fun theLitDotFollowsTheDialPage() {
        fun lit(onMixes: Boolean, current: Int, across: Int, pages: Int) =
            (0 until pages).filter { dialDotLit(it, onMixes, current, across) }
        // One page in view: the dot of the page shown, on every page, either way.
        for (page in 0 until 4) assertEquals(listOf(page), lit(false, page, 1, 4))
        for (page in 3 downTo 0) assertEquals(listOf(page), lit(false, page, 1, 4))
        // Two side by side (a wide screen): both their dots.
        assertEquals(listOf(1, 2), lit(false, 1, 2, 3))
        // On the mixes, no dot: the triangle is the one lit.
        assertEquals(emptyList<Int>(), lit(true, 2, 1, 3))
        // Two pages, and a count that changes under the row.
        assertEquals(listOf(1), lit(false, 1, 1, 2))
        assertEquals(listOf(4), lit(false, 4, 1, 5))
    }
}