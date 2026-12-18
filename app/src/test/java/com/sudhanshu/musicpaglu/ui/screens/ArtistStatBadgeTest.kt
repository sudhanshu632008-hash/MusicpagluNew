package com.sudhanshu.musicpaglu.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** An artist page's count badges: up while looked for, then the number or "Failed to fetch.", never gone. */
class ArtistStatBadgeTest {
    @Test
    fun loadingThenTheNumber() {
        assertEquals(StatBadgeState.LOADING, statBadgeState(offered = true, value = null, looking = true))
        assertEquals(StatBadgeState.NUMBER, statBadgeState(offered = true, value = "1.2M", looking = true))
        assertEquals(StatBadgeState.NUMBER, statBadgeState(offered = true, value = "1.2M", looking = false))
    }

    @Test
    fun aLookupOverWithNoNumberSaysItFailedInsteadOfGoing() {
        assertEquals(StatBadgeState.FAILED, statBadgeState(offered = true, value = null, looking = false))
    }

    @Test
    fun aNumberThatComesAfterTheFailureIsShown() {
        val sequence = listOf(
            statBadgeState(true, null, looking = true),
            statBadgeState(true, null, looking = false),
            statBadgeState(true, "11.7M", looking = false),
        )
        assertEquals(listOf(StatBadgeState.LOADING, StatBadgeState.FAILED, StatBadgeState.NUMBER), sequence)
        assertFalse(StatBadgeState.GONE in sequence)
    }

    @Test
    fun withTheCountNotOfferedThereIsNoBadge() {
        assertEquals(StatBadgeState.GONE, statBadgeState(offered = false, value = null, looking = true))
        assertEquals(StatBadgeState.GONE, statBadgeState(offered = false, value = "1.2M", looking = false))
    }

    @Test
    fun aTapOnAFailedBadgeRetriesOnceAndTapsWhileItLooksDoNothing() {
        val retry = StatRetry()
        // Not failed: nothing to retry.
        assertFalse(retry.tap(StatBadgeState.LOADING))
        assertFalse(retry.tap(StatBadgeState.NUMBER))
        // Failed: one retry, the badge back to its squiggle.
        assertTrue(retry.tap(StatBadgeState.FAILED))
        assertTrue(retry.running)
        assertEquals(StatBadgeState.LOADING, statBadgeState(true, null, looking = retry.running))
        // More taps while it looks start nothing.
        assertFalse(retry.tap(StatBadgeState.FAILED))
        retry.done()
        assertFalse(retry.running)
        // Failed again: another tap may try again.
        assertEquals(StatBadgeState.FAILED, statBadgeState(true, null, looking = retry.running))
        assertTrue(retry.tap(StatBadgeState.FAILED))
    }

    @Test
    fun theBadgeNumberIsTheFirstWord() {
        assertEquals("1.2M", statCount("1.2M subscribers"))
        assertNull(statCount(null))
        assertNull(statCount(" "))
    }
}
