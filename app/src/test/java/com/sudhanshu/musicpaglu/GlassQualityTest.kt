package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.settings.GlassQuality
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassQualityTest {

    @Test
    fun `new style glass is drawn at the quality's own resolution`() {
        assertEquals(0.5f, GlassQuality.LOW.scaleFor(1f))
        assertEquals(0.75f, GlassQuality.MEDIUM.scaleFor(1f))
        assertEquals(1f, GlassQuality.HIGH.scaleFor(1f))
    }

    @Test
    fun `glass that is drawn coarser already is left as it is`() {
        GlassQuality.entries.forEach { assertEquals(0.33f, it.scaleFor(0.33f)) }
    }

    @Test
    fun `nothing saved means medium`() {
        assertEquals(GlassQuality.MEDIUM, GlassQuality.fromSaved(null))
        assertEquals(GlassQuality.MEDIUM, GlassQuality.fromSaved("ULTRA"))
    }

    @Test
    fun `a saved choice stays`() {
        assertEquals(GlassQuality.LOW, GlassQuality.fromSaved("LOW"))
        assertEquals(GlassQuality.HIGH, GlassQuality.fromSaved("HIGH"))
    }
}
