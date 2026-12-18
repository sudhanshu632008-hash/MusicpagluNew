package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.components.LOADING_SHAPES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The contained loading indicator's shapes: seven, each inside its circle and never pinched to nothing. */
class ContainedLoadingIndicatorTest {
    @Test
    fun everyShapeStaysInsideItsCircle() {
        assertEquals(7, LOADING_SHAPES.size)
        LOADING_SHAPES.forEach { shape ->
            for (i in 0 until 360) {
                val r = shape((i / 360f) * 2f * Math.PI.toFloat())
                assertTrue("radius $r", r in 0.5f..1.001f)
            }
        }
    }
}
