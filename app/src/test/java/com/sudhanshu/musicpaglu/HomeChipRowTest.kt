package com.sudhanshu.musicpaglu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The row of category chips held over Home: where it starts as the mark goes
 * from beside the chips up into the top bar.
 */
class HomeChipRowTest {

    // In px, as on a phone at 3 px to the dp: the page margin 16 dp, the mark 45 dp wide, 14 dp after it.
    private val margin = 48f
    private val besideMark = 225f

    @Test
    fun `beside the mark the first chip is where it always was`() {
        val start = chipRowStart(besideMark, margin, rise = 0f)

        // The row starts its lead-in before the first chip.
        assertEquals(besideMark, start + margin, 0.001f)
    }

    @Test
    fun `with the mark in the top bar the row starts at the screen's edge`() {
        val start = chipRowStart(besideMark, margin, rise = 1f)

        // Nothing cuts the chips before the edge of the screen ...
        assertEquals(0f, start, 0.001f)
        // ... and the first chip rests at the page's margin.
        assertEquals(margin, start + margin, 0.001f)
    }

    @Test
    fun `the row moves over with the mark's rise`() {
        val half = chipRowStart(besideMark, margin, rise = 0.5f)

        assertEquals((besideMark + margin) / 2f, half + margin, 0.001f)
    }

    @Test
    fun `a rise past its ends is held to them`() {
        assertEquals(chipRowStart(besideMark, margin, 0f), chipRowStart(besideMark, margin, -0.4f), 0f)
        assertEquals(chipRowStart(besideMark, margin, 1f), chipRowStart(besideMark, margin, 1.7f), 0f)
    }

    @Test
    fun `the row never starts before the screen`() {
        assertEquals(0f, chipRowStart(besideMarkPx = 20f, leadInPx = margin, rise = 0f), 0f)
    }

    // ---- The fade where the row ends beside the mark ------------------------------------------

    private val extra = 18f

    @Test
    fun `a row at its start fades only its empty lead-in`() {
        // The first chip starts where the lead-in ends: none of it is in the fade.
        assertEquals(margin, chipLeadFadeWidth(margin, scrolledPx = 0f, extraPx = extra), 0f)
    }

    @Test
    fun `the fade widens over the first of the scroll and no further`() {
        assertEquals(margin + 10f, chipLeadFadeWidth(margin, scrolledPx = 10f, extraPx = extra), 0f)
        assertEquals(margin + extra, chipLeadFadeWidth(margin, scrolledPx = extra, extraPx = extra), 0f)
        assertEquals(margin + extra, chipLeadFadeWidth(margin, scrolledPx = 900f, extraPx = extra), 0f)
    }

    @Test
    fun `the fade is drawn only beside the mark and only once the row is scrolled`() {
        // Beside the mark, scrolled: a chip is going under the row's edge.
        assertTrue(chipLeadFadeOn(strength = 1f, scrolledPx = 4f))
        // At rest nothing is there to fade: the row is drawn as it always was.
        assertFalse(chipLeadFadeOn(strength = 1f, scrolledPx = 0f))
        // With the mark up in the top bar the chips go to the screen's edge whole.
        assertFalse(chipLeadFadeOn(strength = 0f, scrolledPx = 300f))
    }
}
