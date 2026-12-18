package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.components.COOKIE_ART_DEPTH
import com.sudhanshu.musicpaglu.ui.components.COOKIE_ART_LOBES
import com.sudhanshu.musicpaglu.ui.components.cookieArtRadius
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The circular mini player's cover: a scalloped cookie while playing, a circle when paused. */
class CookieArtTest {
    private fun radii(depth: Float) = (0 until 3600).map { cookieArtRadius((2 * Math.PI * it / 3600).toFloat(), depth) }

    @Test
    fun playingItIsScallopedInsideItsBox() {
        val r = radii(COOKIE_ART_DEPTH)
        assertEquals(1f, r.max(), 1e-4f)
        assertEquals(1f - COOKIE_ART_DEPTH, r.min(), 1e-4f)
        val peaks = r.indices.count { i -> r[i] > r[(i - 1 + r.size) % r.size] && r[i] >= r[(i + 1) % r.size] }
        assertEquals(COOKIE_ART_LOBES, peaks)
        assertTrue(COOKIE_ART_LOBES in 8..10)
    }

    @Test
    fun pausedItIsACircle() {
        radii(0f).forEach { assertEquals(1f, it, 0f) }
    }
}