package com.sudhanshu.musicpaglu

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.ui.components.googleSurfaceTone
import com.sudhanshu.musicpaglu.ui.components.splitSegmentShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Google theme's flat controls: a fill a step off the page, split-button segments. */
class GoogleSurfacesTest {
    @Test
    fun controlsStandALittleOffThePage() {
        listOf(Color(0xFF14142B), Color(0xFF0B1E2A), Color.Black).forEach { page ->
            val fill = googleSurfaceTone(page)
            assertTrue("lighter than $page", fill.luminance() > page.luminance())
            assertTrue("only a step", fill.luminance() - page.luminance() < 0.08f)
        }
        val light = Color(0xFFF7F2FA)
        assertTrue(googleSurfaceTone(light).luminance() < light.luminance())
    }

    @Test
    fun segmentsAreRoundAtTheEndsAndSmallInside() {
        val density = Density(1f)
        val size = Size(60f, 40f)
        val first = splitSegmentShape(first = true, last = false)
        val middle = splitSegmentShape(first = false, last = false)
        assertEquals(20f, first.topStart.toPx(size, density), 0.01f)
        assertEquals(4f, first.topEnd.toPx(size, density), 0.01f)
        assertEquals(4f, middle.topStart.toPx(size, density), 0.01f)
        assertEquals(4f, middle.bottomEnd.toPx(size, density), 0.01f)
        val picked = splitSegmentShape(first = false, last = true, inner = 22.dp)
        assertEquals(20f, picked.topEnd.toPx(size, density), 0.01f)
    }
}