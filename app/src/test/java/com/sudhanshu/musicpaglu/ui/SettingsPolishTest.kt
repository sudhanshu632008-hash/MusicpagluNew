package com.sudhanshu.musicpaglu.ui

import com.sudhanshu.musicpaglu.ui.components.pullIndicatorAlpha
import com.sudhanshu.musicpaglu.ui.screens.jioSaavnOffered
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** JioSaavn offered only in India; the Google pull indicator fading in rather than cut off. */
class SettingsPolishTest {
    @Test
    fun jioSaavnOnlyWhereTheRegionIsIndia() {
        assertTrue(jioSaavnOffered("IN", "US"))
        assertTrue(jioSaavnOffered("", "IN"))
        assertTrue(jioSaavnOffered(" in ", "US"))
        assertFalse(jioSaavnOffered("", "US"))
        assertFalse(jioSaavnOffered("US", "IN"))
    }

    @Test
    fun thePullIndicatorFadesInOverTheFirstPartOfThePull() {
        assertEquals(0f, pullIndicatorAlpha(0f), 0f)
        assertTrue(pullIndicatorAlpha(0.1f) in 0.01f..0.5f)
        assertEquals(1f, pullIndicatorAlpha(0.45f), 0.0001f)
        assertEquals(1f, pullIndicatorAlpha(1.4f), 0f)
    }
}
