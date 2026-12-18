package com.sudhanshu.musicpaglu.ui.player

/**
 * Black bars encoded into a music video's own picture: a wide film put in a
 * 16:9 frame has bands of black above and below it, and an old 4:3 clip has
 * them at the sides. Found from small frames read back from the surface, so
 * the player can crop them off and fill its place with the picture.
 */
internal object VideoBars {
    /** The size of the frame read back. The shape does not matter: the bars are fractions. */
    const val SIZE = 96

    /** Bars are measured on this many frames, and the smallest of each side is kept. */
    const val SAMPLES = 4

    /** Wall time between two frames read, while the video plays. */
    const val EVERY_MS = 1_500L

    /** A pixel brighter than this is picture, not bar. */
    private const val DARK = 30

    /** A line is bar when no more than this part of it is brighter. */
    private const val SPECKS = 0.03f

    /** A band thinner than this is not cropped: an edge, not a bar. */
    private const val MIN_BAR = 0.025f

    /** No side is cropped by more than this. */
    private const val MAX_BAR = 0.3f

    /** The part of the frame each side's bar takes, from 0 to [MAX_BAR]. */
    data class Insets(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val isNone: Boolean get() = left == 0f && top == 0f && right == 0f && bottom == 0f

        /** The smaller bar of each side: a dark scene does not make a bar wider. */
        fun min(other: Insets) = Insets(
            minOf(left, other.left),
            minOf(top, other.top),
            minOf(right, other.right),
            minOf(bottom, other.bottom),
        )
    }

    val NONE = Insets(0f, 0f, 0f, 0f)

    /**
     * The bars of one [width] by [height] frame of ARGB [pixels], or null for
     * a frame too dark to tell: all of it, or most of it, black.
     */
    fun measure(pixels: IntArray, width: Int, height: Int): Insets? {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return null
        val bright = BooleanArray(width * height) { luma(pixels[it]) > DARK }
        fun rowBar(y: Int): Boolean {
            var n = 0
            for (x in 0 until width) if (bright[y * width + x]) n++
            return n <= width * SPECKS
        }
        fun columnBar(x: Int): Boolean {
            var n = 0
            for (y in 0 until height) if (bright[y * width + x]) n++
            return n <= height * SPECKS
        }
        var top = 0
        while (top < height && rowBar(top)) top++
        if (top >= height) return null
        var bottom = 0
        while (bottom < height - top && rowBar(height - 1 - bottom)) bottom++
        var left = 0
        while (left < width && columnBar(left)) left++
        var right = 0
        while (right < width - left && columnBar(width - 1 - right)) right++
        // More bar than picture: a dark scene, not bars.
        if (top + bottom > height * 0.7f || left + right > width * 0.7f) return null
        return Insets(
            left = fraction(left, width),
            top = fraction(top, height),
            right = fraction(right, width),
            bottom = fraction(bottom, height),
        )
    }

    /**
     * Bars [seen] on a view that draws the frame scaled by [scaleX], [scaleY]
     * and moved by [moveX], [moveY] (as parts of the view's size), taken back
     * to parts of the frame itself. A side whose bar is not seen, being cut
     * off by the view, counts as none.
     */
    fun inFrame(seen: Insets, scaleX: Float, scaleY: Float, moveX: Float, moveY: Float): Insets {
        if (scaleX <= 0f || scaleY <= 0f) return NONE
        fun near(bar: Float, scale: Float, move: Float) =
            if (bar <= 0f) 0f else ((bar - move) / scale).coerceIn(0f, MAX_BAR)
        fun far(bar: Float, scale: Float, move: Float) =
            if (bar <= 0f) 0f else (1f - (1f - bar - move) / scale).coerceIn(0f, MAX_BAR)
        fun keep(f: Float) = if (f < MIN_BAR) 0f else f
        return Insets(
            left = keep(near(seen.left, scaleX, moveX)),
            top = keep(near(seen.top, scaleY, moveY)),
            right = keep(far(seen.right, scaleX, moveX)),
            bottom = keep(far(seen.bottom, scaleY, moveY)),
        )
    }

    /**
     * A bar of [lines] out of [of]. Half a line more, for the blurred line
     * where the bar meets the picture when the frame is scaled down.
     */
    private fun fraction(lines: Int, of: Int): Float {
        if (lines == 0) return 0f
        val f = (lines + 0.5f) / of
        return if (f < MIN_BAR) 0f else f.coerceAtMost(MAX_BAR)
    }

    private fun luma(argb: Int): Int {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (r * 299 + g * 587 + b * 114) / 1000
    }
}
