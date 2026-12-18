package com.sudhanshu.musicpaglu.ui.screens

/**
 * How much further a saved animated cover is drawn in, in a banner or a tile
 * of [width] by [height], on top of the cover crop the clip player already
 * gives it.
 *
 * A download saves the tall 3:4 cut of an Apple animated cover, the one the
 * phone player runs under the whole screen. A page that asks the services is
 * given the square cut instead, and the square is what the banner was made
 * for: covering the banner, it runs the banner's whole height (or width,
 * whichever is longer). The tall cut is that square with more picture above
 * and below it, so covering the same banner it comes out smaller, with part of
 * the extra showing.
 *
 * Drawn in by this much, the square in the middle of the tall cut is as large
 * as the square cut would be, and the banner shows the picture it always
 * showed. A clip that is not taller than wide ([clipAspect], width over
 * height, at 1 or more), or whose shape is not known yet, is left as it is.
 */
internal fun savedClipZoom(width: Float, height: Float, clipAspect: Float): Float {
    if (width <= 0f || height <= 0f || !clipAspect.isFinite() || clipAspect <= 0f || clipAspect >= 1f) return 1f
    // Covering the box, the clip is this wide; the square in its middle has this side.
    val coveredWidth = maxOf(width, clipAspect * height)
    // The square cut, covering the box, has this side.
    val squareSide = maxOf(width, height)
    return (squareSide / coveredWidth).coerceAtLeast(1f)
}
