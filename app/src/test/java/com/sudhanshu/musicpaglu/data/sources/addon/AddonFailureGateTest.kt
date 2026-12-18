package com.sudhanshu.musicpaglu.data.sources.addon

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddonFailureGateTest {
    @Test
    fun threeFailuresInARowSkipForThirtySeconds() {
        val gate = AddonFailureGate()
        assertFalse(gate.recordFailure(0L))
        assertFalse(gate.recordFailure(1_000L))
        assertTrue(gate.recordFailure(2_000L))
        assertTrue(gate.skipping(2_000L))
        assertTrue(gate.skipping(31_999L))
        assertFalse(gate.skipping(32_000L))
    }

    @Test
    fun anAnswerBetweenFailuresClearsTheCount() {
        val gate = AddonFailureGate()
        gate.recordFailure(0L)
        gate.recordFailure(0L)
        gate.recordAnswer()
        assertFalse(gate.recordFailure(0L))
        assertFalse(gate.skipping(0L))
    }

    @Test
    fun afterASkipThreeMoreFailuresAreNeeded() {
        val gate = AddonFailureGate()
        repeat(3) { gate.recordFailure(0L) }
        assertFalse(gate.recordFailure(40_000L))
        assertFalse(gate.recordFailure(41_000L))
        assertTrue(gate.recordFailure(42_000L))
        assertTrue(gate.skipping(43_000L))
    }
}
