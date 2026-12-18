package com.sudhanshu.musicpaglu.ui

import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.data.settings.TabletLayout
import com.sudhanshu.musicpaglu.ui.tablet.TABLET_PAGES_MIN_WIDTH
import com.sudhanshu.musicpaglu.ui.tablet.TABLET_PANE_MAX_WIDTH
import com.sudhanshu.musicpaglu.ui.tablet.TABLET_PANE_MIN_WIDTH
import com.sudhanshu.musicpaglu.ui.tablet.tabletPlayerPaneWidth
import com.sudhanshu.musicpaglu.ui.tablet.tabletSplitOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When a large window splits, and how wide the player pane is. */
class TabletSplitTest {
    @Test
    fun aPhoneNeverSplits() {
        // A phone upright and on its side, and half a tablet in multi-window.
        for (width in listOf(360, 412, 480, 640, 839).map { it.dp }) {
            assertFalse("$width", tabletSplitOn(TabletLayout.SPLIT, width))
        }
    }

    @Test
    fun aLargeWindowSplitsUnlessClassicIsPicked() {
        // The OnePlus Pad 3 upright (914dp) and on its side (1292dp).
        assertTrue(tabletSplitOn(TabletLayout.SPLIT, 914.dp))
        assertTrue(tabletSplitOn(TabletLayout.SPLIT, 1292.dp))
        assertFalse(tabletSplitOn(TabletLayout.CLASSIC, 1292.dp))
    }

    @Test
    fun thePlayerTakesAboutTwoFifthsWithinItsLimits() {
        assertEquals(TABLET_PANE_MAX_WIDTH, tabletPlayerPaneWidth(1600.dp))
        assertEquals(1000.dp * 0.4f, tabletPlayerPaneWidth(1000.dp))
        assertEquals(TABLET_PANE_MIN_WIDTH, tabletPlayerPaneWidth(860.dp))
        // The pages always keep their room.
        for (width in listOf(840, 914, 1100, 1292, 2000).map { it.dp }) {
            assertTrue("$width", width - tabletPlayerPaneWidth(width) >= TABLET_PAGES_MIN_WIDTH)
        }
    }

    @Test
    fun onAFoldableThePlayerHasTheScreenRightOfTheHinge() {
        // An open book foldable, 1700dp across, a 20dp hinge in the middle.
        val panes = com.sudhanshu.musicpaglu.ui.tablet.tabletSplitPanes(
            1700.dp,
            com.sudhanshu.musicpaglu.ui.tablet.HingeSpan(start = 840.dp, end = 860.dp),
        )
        assertEquals(840.dp, panes.player)
        // The pages end where the hinge starts: nothing is drawn in it.
        assertEquals(860.dp, panes.lane)
        assertEquals(840.dp, 1700.dp - panes.lane)
    }

    @Test
    fun aFoldableOpenedFlatSplitsEvenBelowTheTabletWidth() {
        // A book foldable's inner screen, 720dp across, folded down the middle.
        val hinge = com.sudhanshu.musicpaglu.ui.tablet.HingeSpan(start = 360.dp, end = 360.dp)
        assertTrue(tabletSplitOn(TabletLayout.SPLIT, 720.dp, hinge))
        assertFalse(tabletSplitOn(TabletLayout.CLASSIC, 720.dp, hinge))
        assertFalse(tabletSplitOn(TabletLayout.SPLIT, 720.dp))
    }

    @Test
    fun aFoldWithNoGapStillSplitsOnIt() {
        val panes = com.sudhanshu.musicpaglu.ui.tablet.tabletSplitPanes(
            1200.dp,
            com.sudhanshu.musicpaglu.ui.tablet.HingeSpan(start = 600.dp, end = 600.dp),
        )
        assertEquals(600.dp, panes.player)
        assertEquals(600.dp, panes.lane)
    }

    @Test
    fun aHingeTooNearAnEdgeIsNotFollowed() {
        // A side under the minimum: the usual two fifths instead.
        val panes = com.sudhanshu.musicpaglu.ui.tablet.tabletSplitPanes(
            1200.dp,
            com.sudhanshu.musicpaglu.ui.tablet.HingeSpan(start = 1000.dp, end = 1010.dp),
        )
        assertEquals(tabletPlayerPaneWidth(1200.dp), panes.player)
        assertEquals(panes.player, panes.lane)
        // No hinge at all: the same.
        assertEquals(panes, com.sudhanshu.musicpaglu.ui.tablet.tabletSplitPanes(1200.dp))
    }
}
