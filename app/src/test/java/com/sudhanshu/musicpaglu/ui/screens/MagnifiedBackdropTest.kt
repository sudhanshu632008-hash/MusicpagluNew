package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import com.sudhanshu.musicpaglu.ui.components.backdrop.Backdrop
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The selector's lens wraps the labels' LayerBackdrop, which records its
 * layer only while it has readers. The wrapper must pass reader attach and
 * detach on, or the lens draws an empty layer and the labels under the
 * lifted thumb go missing.
 */
class MagnifiedBackdropTest {

    private class CountingBackdrop : Backdrop {
        var readers = 0
        override val isCoordinatesDependent: Boolean = true
        override fun DrawScope.drawBackdrop(
            density: Density,
            coordinates: LayoutCoordinates?,
            layerBlock: (GraphicsLayerScope.() -> Unit)?,
        ) = Unit
        override fun onReaderAttached() { readers++ }
        override fun onReaderDetached() { readers-- }
    }

    @Test
    fun forwardsReaderAttachAndDetach() {
        val labels = CountingBackdrop()
        val lens = MagnifiedBackdrop(labels) { 1f }

        lens.onReaderAttached()
        assertEquals(1, labels.readers)

        lens.onReaderDetached()
        assertEquals(0, labels.readers)
    }
}
