package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.components.roundRectRadius
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sqrt

/** The flying cover's outline: the rounded rectangle it ends as. */
class CookieFlightTest {
    @Test
    fun theRoundedRectanglesEdgeAlongARay() {
        // Straight out to a side: the half width.
        assertEquals(50f, roundRectRadius(0f, 50f, 50f, 10f), 0.01f)
        assertEquals(50f, roundRectRadius((PI / 2).toFloat(), 50f, 50f, 10f), 0.01f)
        // Square corners: the diagonal reaches the corner.
        assertEquals(50f * sqrt(2f), roundRectRadius((PI / 4).toFloat(), 50f, 50f, 0f), 0.01f)
        // Fully round: a circle.
        assertEquals(50f, roundRectRadius((PI / 4).toFloat(), 50f, 50f, 50f), 0.01f)
        // A 10 round corner: the diagonal stops on its arc.
        val expected = 40f * sqrt(2f) + 10f
        assertEquals(expected, roundRectRadius((PI / 4).toFloat(), 50f, 50f, 10f), 0.01f)
    }
}
