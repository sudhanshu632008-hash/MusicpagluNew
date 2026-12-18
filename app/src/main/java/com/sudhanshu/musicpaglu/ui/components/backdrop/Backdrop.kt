/*
 * Vendored from Kyant0/backdrop v2.0.0 (io.github.kyant0:backdrop)
 * https://github.com/Kyant0/backdrop — Copyright 2025 Kyant0, Apache License 2.0
 *
 * Vendored so the library ships as source with this app (binary AARs compiled
 * against older Compose broke at runtime) and to add a backdrop resolution
 * scale for cheaper effect rendering. KMP expect/actual declarations were
 * merged into this single Android source set. Package renamed accordingly.
 */
package com.sudhanshu.musicpaglu.ui.components.backdrop

import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density

interface Backdrop {

    val isCoordinatesDependent: Boolean

    fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)? = null
    )

    /**
     * Vendored addition: a surface that draws this backdrop came onto the
     * screen. A [com.sudhanshu.musicpaglu.ui.components.backdrop.backdrops.LayerBackdrop]
     * records its source only while it has at least one such surface, so a
     * backdrop that wraps others must pass this on to each of them.
     */
    fun onReaderAttached() {}

    /** Vendored addition: the opposite of [onReaderAttached]. */
    fun onReaderDetached() {}
}
