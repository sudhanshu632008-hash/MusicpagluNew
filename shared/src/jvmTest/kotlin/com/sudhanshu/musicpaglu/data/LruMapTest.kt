package com.sudhanshu.musicpaglu.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LruMapTest {

    @Test
    fun oneMoreThanItHoldsDropsOnlyTheOldest() {
        val map = lruMap<String, Int>(3)
        map["a"] = 1
        map["b"] = 2
        map["c"] = 3
        map["d"] = 4

        assertNull(map["a"])
        assertEquals(listOf(2, 3, 4), listOf(map["b"], map["c"], map["d"]))
        assertEquals(3, map.size)
    }

    @Test
    fun anEntryThatWasReadIsNotTheOldest() {
        val map = lruMap<String, Int>(3)
        map["playing"] = 1
        map["b"] = 2
        map["c"] = 3
        assertEquals(1, map["playing"])
        map["d"] = 4
        map["e"] = 5

        assertEquals(1, map["playing"])
        assertNull(map["b"])
        assertNull(map["c"])
    }

    @Test
    fun aKeyWrittenAgainTakesNoNewPlace() {
        val map = lruMap<String, Int>(2)
        map["a"] = 1
        map["b"] = 2
        map["a"] = 3

        assertEquals(2, map.size)
        assertEquals(3, map["a"])
        assertEquals(2, map["b"])
    }
}
