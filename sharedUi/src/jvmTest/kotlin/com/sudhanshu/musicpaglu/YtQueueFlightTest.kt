package com.sudhanshu.musicpaglu

import androidx.compose.ui.geometry.Rect
import com.sudhanshu.musicpaglu.ui.player.fittedSquare
import com.sudhanshu.musicpaglu.ui.player.flightRect
import com.sudhanshu.musicpaglu.ui.player.ytQueueFlightAt
import com.sudhanshu.musicpaglu.ui.player.ytQueueFlying
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The cover and the words travelling between the player and the header above the full queue. */
class YtQueueFlightTest {
    @Test fun travelsOnlyBetweenTheHalfRestAndFull() {
        assertEquals(0f, ytQueueFlightAt(0.5f), 0f)
        assertEquals(0f, ytQueueFlightAt(1f), 0f)
        assertEquals(0.5f, ytQueueFlightAt(1.5f), 0.0001f)
        assertEquals(1f, ytQueueFlightAt(2f), 0f)
        assertFalse(ytQueueFlying(1f))
        assertTrue(ytQueueFlying(1.2f))
        assertFalse(ytQueueFlying(2f))
    }

    @Test fun theCoverIsTheSquareInItsPlace() {
        assertEquals(Rect(25f, 0f, 125f, 100f), fittedSquare(Rect(0f, 0f, 150f, 100f)))
    }

    @Test fun thePictureGoesStraightFromOnePlaceToTheOther() {
        val from = Rect(0f, 400f, 300f, 700f)
        val to = Rect(20f, 40f, 64f, 84f)
        assertEquals(from, flightRect(from, to, 0f))
        assertEquals(to, flightRect(from, to, 1f))
        assertEquals(Rect(10f, 220f, 182f, 392f), flightRect(from, to, 0.5f))
    }
}
