package com.sudhanshu.musicpaglu

import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.ui.screens.speedDialAcross
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The speed dial's pages side by side in a wide window. */
class SpeedDialAcrossTest {

    @Test
    fun `a window taller than it is wide keeps one page across`() {
        assertNull(speedDialAcross(contentWidth = 380.dp, rows = 4, maxShelfHeight = 640.dp, pageCount = 3))
        assertNull(speedDialAcross(contentWidth = 900.dp, rows = 4, maxShelfHeight = null, pageCount = 3))
    }

    @Test
    fun `a tablet on its side shows all three pages, each as tall as the room`() {
        val across = speedDialAcross(contentWidth = 1260.dp, rows = 4, maxShelfHeight = 640.dp, pageCount = 3)!!
        assertEquals(3, across.pages)
        // All of them fit across.
        assertTrue(across.pageWidth * 3 + 24.dp <= 1260.dp)
    }

    @Test
    fun `tiles get smaller to fit more pages, but not below the least size`() {
        val across = speedDialAcross(contentWidth = 700.dp, rows = 4, maxShelfHeight = 600.dp, pageCount = 3)!!
        assertTrue(across.pages in 1..3)
        assertTrue(across.pages == 1 || across.side >= 84.dp)
        assertTrue(across.pageWidth * across.pages <= 700.dp)
    }

    @Test
    fun `no more pages across than the dial has`() {
        val across = speedDialAcross(contentWidth = 1260.dp, rows = 4, maxShelfHeight = 640.dp, pageCount = 1)!!
        assertEquals(1, across.pages)
    }

}
