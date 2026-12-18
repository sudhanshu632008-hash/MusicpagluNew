package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A detail page's loading shapes are drawn in the page's tones, not the home screen's grey. */
class DetailSkeletonTonesTest {
    private val accent = Color(0xFF4CAF50)
    private val wash = Color(0xFF2E5A2E)

    @Test
    fun solidTakesTheButtonsOwnTone() {
        val (base, sweep) = detailSkeletonTones(solid = true, accent, wash, Color.White)
        assertEquals(detailButtonFill(accent, wash), base)
        assertTrue("the sweep is lighter", sweep.red + sweep.green + sweep.blue > base.red + base.green + base.blue)
    }

    @Test
    fun otherStylesAreASeeThroughToneOfThePagesInk() {
        val (base, _) = detailSkeletonTones(solid = false, accent, wash, Color.White)
        assertTrue(base.alpha < 0.5f)
        assertEquals(1f, base.red, 0.001f)
    }
}
