package com.sudhanshu.musicpaglu.ui.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A clip's remembered frame stands in only at about its own shape. */
class CanvasFrameFitTest {
    @Test fun sameShapeFits() {
        assertTrue(frameAspectFits(405, 720, 1272, 2772))
        assertTrue(frameAspectFits(720, 720, 1000, 1100))
    }

    @Test fun aSidewaysFrameDoesNotStandInUpright() {
        assertFalse(frameAspectFits(720, 330, 1272, 2772))
        assertFalse(frameAspectFits(330, 720, 2772, 1272))
    }

    @Test fun unknownSizesPass() {
        assertTrue(frameAspectFits(720, 330, 0, 0))
    }
}
