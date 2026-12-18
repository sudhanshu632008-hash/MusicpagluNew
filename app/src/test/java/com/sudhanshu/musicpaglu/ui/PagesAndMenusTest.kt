package com.sudhanshu.musicpaglu.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.sudhanshu.musicpaglu.ui.components.googleMenuFill
import com.sudhanshu.musicpaglu.ui.components.menuRowTone
import com.sudhanshu.musicpaglu.ui.components.segmentContainerTone
import com.sudhanshu.musicpaglu.ui.components.menuSafeTop
import com.sudhanshu.musicpaglu.ui.components.quickActionTone
import com.sudhanshu.musicpaglu.ui.screens.releasePlayShare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The menus' grouped rows, where menus may reach, and the artist page's badges and Play. */
class PagesAndMenusTest {
    @Test
    fun aMenusGroupedRowsAreAStepDarkerThanItsWindowDarkOrLight() {
        for (panel in listOf(Color(0xFF2B2B2B), Color(0xFF1C1B1F), Color(0xFF5A3D7A), Color(0xFFEDEDED), Color.White)) {
            val row = menuRowTone(panel)
            assertTrue("$panel", row.luminance() < panel.luminance())
            // The top tiles wear the rows' own tone.
            assertEquals(row, quickActionTone(row, Color.White))
        }
        // White words still read on a dark panel's rows; dark words on a light one's.
        assertTrue(contrast(Color.White, menuRowTone(Color(0xFF2B2B2B))) > 7f)
        assertTrue(contrast(Color.Black, menuRowTone(Color(0xFFEDEDED))) > 7f)
    }

    @Test
    fun theGoogleThemesMenusWearThePagesColourElseTheAccent() {
        val page = Color(0xFF7A2E3B)
        val accent = Color(0xFF2E4A7A)
        assertEquals(page, googleMenuFill(page, accent))
        assertEquals(accent, googleMenuFill(null, accent))
        // Solid, whatever the colour was given at.
        assertEquals(1f, googleMenuFill(page.copy(alpha = 0.5f), accent).alpha)
    }

    @Test
    fun containersOnASolidPanelAreAStepDarkerNeverLighter() {
        // The comments' boxes, a menu page's fields and rows: the menus' own rule.
        for (panel in listOf(Color(0xFF3A2A5A), Color(0xFF0E3B2E), Color(0xFFE8DDF5), Color(0xFFFFD8B0))) {
            val box = segmentContainerTone(panel)
            assertTrue("$panel", box.luminance() < panel.luminance())
            assertEquals(menuRowTone(panel), box)
        }
    }

    @Test
    fun aMenuNeverReachesUpOverTheStatusBarOrTheCamera() {
        // The bar hidden (its visible inset 0), its full height 96 px, a camera 110 px deep.
        assertEquals(110, menuSafeTop(safeDrawingTop = 0, statusBarFullTop = 96, cutoutTop = 110))
        // No camera: the bar's full height, shown or not.
        assertEquals(96, menuSafeTop(safeDrawingTop = 0, statusBarFullTop = 96, cutoutTop = 0))
        assertEquals(96, menuSafeTop(safeDrawingTop = 96, statusBarFullTop = 96, cutoutTop = 0))
    }

    @Test
    fun playIsFortyPercentNarrowerOnATablet() {
        assertEquals(releasePlayShare(tablet = false) * 0.6f, releasePlayShare(tablet = true), 0.0001f)
    }

    private fun contrast(a: Color, b: Color): Float {
        val l1 = maxOf(a.luminance(), b.luminance()) + 0.05f
        val l2 = minOf(a.luminance(), b.luminance()) + 0.05f
        return l1 / l2
    }
}
