package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.screens.savedClipZoom
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A downloaded album's saved animated cover is the tall 3:4 cut. On the album's
 * page it is drawn in until it shows what the square cut shows there.
 */
class SavedClipZoomTest {

    private val tall = 3f / 4f

    /** How much of the clip's width a box shows, once the clip covers it and is drawn in by [zoom]. */
    private fun widthShown(width: Float, height: Float, clipAspect: Float, zoom: Float): Float {
        val coveredWidth = maxOf(width, clipAspect * height) * zoom
        return width / coveredWidth
    }

    @Test
    fun `the tall cut is drawn in until its middle square runs the banner's height`() {
        // An album's banner: as wide as the page, and taller by 1 / 0.92.
        val width = 1080f
        val height = width / 0.92f
        val zoom = savedClipZoom(width, height, tall)

        assertEquals(1f / 0.92f, zoom, 0.0001f)
        // The square cut, covering the banner, shows 92% of its width. So does this.
        assertEquals(0.92f, widthShown(width, height, tall, zoom), 0.0001f)
        // And the whole height of the middle square: its side is the clip's width.
        val squareSide = maxOf(width, tall * height) * zoom
        assertEquals(height, squareSide, 0.01f)
    }

    @Test
    fun `in a square tile the tall cut already shows its middle square`() {
        assertEquals(1f, savedClipZoom(600f, 600f, tall), 0.0001f)
    }

    @Test
    fun `in a wide banner the middle square runs the banner's width`() {
        assertEquals(1f, savedClipZoom(1600f, 900f, tall), 0.0001f)
    }

    @Test
    fun `a banner taller than the clip is drawn in to the middle square too`() {
        // The clip covers by height here, and is 0.75 * 2000 = 1500 wide; the square is 2000.
        assertEquals(2000f / 1500f, savedClipZoom(1000f, 2000f, tall), 0.0001f)
    }

    @Test
    fun `a square or wide clip is left as it is`() {
        assertEquals(1f, savedClipZoom(1080f, 1174f, 1f), 0f)
        assertEquals(1f, savedClipZoom(1080f, 1174f, 16f / 9f), 0f)
    }

    @Test
    fun `a clip whose shape is not known yet is left as it is`() {
        assertEquals(1f, savedClipZoom(1080f, 1174f, 0f), 0f)
        assertEquals(1f, savedClipZoom(1080f, 1174f, Float.NaN), 0f)
        assertEquals(1f, savedClipZoom(0f, 0f, tall), 0f)
    }
}
