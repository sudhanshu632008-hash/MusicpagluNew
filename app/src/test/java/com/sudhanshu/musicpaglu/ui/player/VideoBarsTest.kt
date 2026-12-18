package com.sudhanshu.musicpaglu.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoBarsTest {
    private val black = 0xFF000000.toInt()
    private val grey = 0xFF808080.toInt()

    private fun frame(w: Int, h: Int, picture: (Int, Int) -> Boolean) =
        IntArray(w * h) { if (picture(it % w, it / w)) grey else black }

    @Test
    fun letterboxIsFound() {
        // 20 black rows above and below a 56-row picture.
        val px = frame(96, 96) { _, y -> y in 20 until 76 }
        val bars = VideoBars.measure(px, 96, 96)!!
        assertEquals(20.5f / 96, bars.top, 0.001f)
        assertEquals(20.5f / 96, bars.bottom, 0.001f)
        assertEquals(0f, bars.left, 0f)
        assertEquals(0f, bars.right, 0f)
    }

    @Test
    fun pillarboxIsFound() {
        val px = frame(96, 96) { x, _ -> x in 12 until 84 }
        val bars = VideoBars.measure(px, 96, 96)!!
        assertEquals(12.5f / 96, bars.left, 0.001f)
        assertEquals(12.5f / 96, bars.right, 0.001f)
        assertEquals(0f, bars.top, 0f)
    }

    @Test
    fun fullPictureHasNoBars() {
        assertTrue(VideoBars.measure(frame(96, 96) { _, _ -> true }, 96, 96)!!.isNone)
    }

    @Test
    fun thinEdgeIsNotCropped() {
        val px = frame(96, 96) { _, y -> y >= 1 }
        assertEquals(0f, VideoBars.measure(px, 96, 96)!!.top, 0f)
    }

    @Test
    fun darkFrameTellsNothing() {
        assertNull(VideoBars.measure(frame(96, 96) { _, _ -> false }, 96, 96))
        // A small light in a dark scene.
        assertNull(VideoBars.measure(frame(96, 96) { x, y -> x in 40..50 && y in 40..50 }, 96, 96))
    }

    @Test
    fun aBarIsNeverMoreThanTheCap() {
        val px = frame(96, 96) { _, y -> y in 33 until 96 }
        assertEquals(0.3f, VideoBars.measure(px, 96, 96)!!.top, 0f)
    }

    @Test
    fun barsSeenOnACroppedViewAreTakenBackToTheFrame() {
        // A 16:9 frame covering a taller view: twice as wide, moved left by half.
        val seen = VideoBars.Insets(0f, 0.2f, 0f, 0.2f)
        val bars = VideoBars.inFrame(seen, scaleX = 2f, scaleY = 1f, moveX = -0.5f, moveY = 0f)
        assertEquals(0.2f, bars.top, 0.0001f)
        assertEquals(0.2f, bars.bottom, 0.0001f)
        assertEquals(0f, bars.left, 0f)
        // Made taller instead: a bar seen at 10% of the view, with a sixth of the frame cut off at each end.
        val tall = VideoBars.inFrame(VideoBars.Insets(0f, 0.1f, 0f, 0.1f), 1f, 1.5f, 0f, -0.25f)
        assertEquals(0.2333f, tall.top, 0.001f)
        assertEquals(0.2333f, tall.bottom, 0.001f)
    }

    @Test
    fun smallestBarOfEachSideIsKept() {
        val a = VideoBars.Insets(0f, 0.2f, 0f, 0.25f)
        val b = VideoBars.Insets(0.1f, 0.22f, 0f, 0.2f)
        assertEquals(VideoBars.Insets(0f, 0.2f, 0f, 0.2f), a.min(b))
    }
}
