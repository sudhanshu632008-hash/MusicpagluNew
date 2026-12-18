package com.sudhanshu.musicpaglu.ui.seasonal

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** When the winter touches run, and the snow they draw. */
class SeasonalTest {
    @Test
    fun theWinterHolidaysRunFromTheFirstOfDecemberToTheFifthOfJanuary() {
        assertNull(Seasons.seasonOn(11, 30))
        assertEquals(Season.WINTER_HOLIDAYS, Seasons.seasonOn(12, 1))
        assertEquals(Season.WINTER_HOLIDAYS, Seasons.seasonOn(12, 25))
        assertEquals(Season.WINTER_HOLIDAYS, Seasons.seasonOn(12, 31))
        assertEquals(Season.WINTER_HOLIDAYS, Seasons.seasonOn(1, 1))
        assertEquals(Season.WINTER_HOLIDAYS, Seasons.seasonOn(1, 5))
        assertNull(Seasons.seasonOn(1, 6))
        assertNull(Seasons.seasonOn(7, 4))
    }

    @Test
    fun theSameSeedSnowsTheSameWay() {
        val a = SnowField(seed = 7)
        val b = SnowField(seed = 7)
        for (field in listOf(a, b)) {
            field.size(1080f, 2400f, 2.625f)
            repeat(600) { field.step(1f / 120f) }
        }
        assertArrayEquals(a.x, b.x, 0f)
        assertArrayEquals(a.y, b.y, 0f)
    }

    @Test
    fun theFlakesStayOnTheScreenAndComeBackAtTheTop() {
        val field = SnowField(seed = 3)
        field.size(1080f, 2400f, 2.625f)
        // Ten minutes of snow, a frame at a time.
        repeat(72_000) { field.step(1f / 120f) }
        for (i in 0 until field.count) {
            assertTrue("flake $i above", field.y[i] >= -20f)
            assertTrue("flake $i below", field.y[i] <= 2400f + 20f)
            assertTrue("flake $i left", field.x[i] >= -80f)
            assertTrue("flake $i right", field.x[i] <= 1080f + 80f)
        }
    }

    @Test
    fun aPhoneHasAboutFortyFlakesAndNothingHasMoreThanTheCap() {
        assertEquals(41, SnowField.flakesFor(411f, 900f))
        assertEquals(SnowField.MAX_FLAKES, SnowField.flakesFor(1292f, 914f))
        assertEquals(SnowField.MIN_FLAKES, SnowField.flakesFor(200f, 300f))
    }
}
