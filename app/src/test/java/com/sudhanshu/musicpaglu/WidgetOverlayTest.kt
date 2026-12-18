package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.widget.MediaWidgetOverlay
import com.sudhanshu.musicpaglu.widget.WidgetOverlayConfig
import com.sudhanshu.musicpaglu.widget.WidgetSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for widget logo placement, 3×4 mark pattern, contrast-tuned
 * accent gradients, and cache-key invalidation.
 */
class WidgetOverlayTest {

    @Test
    fun defaultsMatchExpectedSettings() {
        val defaults = WidgetSettings.Values()
        assertFalse(defaults.showLogoOverArt)
        assertEquals(WidgetSettings.LogoCorner.TOP_LEFT, defaults.logoCorner)
        assertFalse(defaults.controlsAccentGradient)
    }

    @Test
    fun logoGridMatchesDial3x4Pattern() {
        val grid = MediaWidgetOverlay.LOGO_GRID
        assertEquals(4, grid.size)
        grid.forEach { row -> assertEquals(3, row.size) }
        val litCount = grid.sumOf { row -> row.count { it } }
        val dimCount = grid.sumOf { row -> row.count { !it } }
        assertEquals(9, litCount)
        assertEquals(3, dimCount)
        // Top row of Music Paglu "P" is fully lit; bottom-right cells are dim.
        assertTrue(grid[0][0])
        assertTrue(grid[0][1])
        assertTrue(grid[0][2])
        assertFalse(grid[3][1])
        assertFalse(grid[3][2])
    }

    @Test
    fun logoLayoutAnchorsToEachCornerInsideWidgetBounds() {
        val width = 440
        val height = 440
        val pxPerDp = 3f

        val tl = MediaWidgetOverlay.computeLogoLayout(width, height, WidgetSettings.LogoCorner.TOP_LEFT, wide = false, pxPerDp = pxPerDp)
        val tr = MediaWidgetOverlay.computeLogoLayout(width, height, WidgetSettings.LogoCorner.TOP_RIGHT, wide = false, pxPerDp = pxPerDp)
        val bl = MediaWidgetOverlay.computeLogoLayout(width, height, WidgetSettings.LogoCorner.BOTTOM_LEFT, wide = false, pxPerDp = pxPerDp)
        val br = MediaWidgetOverlay.computeLogoLayout(width, height, WidgetSettings.LogoCorner.BOTTOM_RIGHT, wide = false, pxPerDp = pxPerDp)

        assertEquals(0f, tl.cornerAnchorX, 0.01f)
        assertEquals(0f, tl.cornerAnchorY, 0.01f)
        assertTrue(tl.left > 0f && tl.right < width / 2f)
        assertTrue(tl.top > 0f && tl.bottom < height / 2f)

        assertEquals(width.toFloat(), tr.cornerAnchorX, 0.01f)
        assertEquals(0f, tr.cornerAnchorY, 0.01f)
        assertTrue(tr.left > width / 2f && tr.right < width.toFloat())
        assertEquals(tl.top, tr.top, 0.01f)

        assertEquals(0f, bl.cornerAnchorX, 0.01f)
        assertEquals(height.toFloat(), bl.cornerAnchorY, 0.01f)
        assertEquals(tl.left, bl.left, 0.01f)
        assertTrue(bl.top > height / 2f && bl.bottom < height.toFloat())

        assertEquals(width.toFloat(), br.cornerAnchorX, 0.01f)
        assertEquals(height.toFloat(), br.cornerAnchorY, 0.01f)
        assertEquals(tr.left, br.left, 0.01f)
        assertEquals(bl.top, br.top, 0.01f)

        // Logo maintains Dial's 152:206 aspect ratio.
        assertEquals(152f / 206f, tl.width / tl.height, 0.005f)
    }

    @Test
    fun tunedAccentGuaranteesReadableContrastForWhiteGlyphs() {
        val sampleAccents = listOf(
            0xFFFFFFFF.toInt(), // pure white cover
            0xFFFFF176.toInt(), // bright yellow
            0xFF80DEEA.toInt(), // pale cyan
            0xFFFA2D48.toInt(), // Dial red
            0xFF1E88E5.toInt(), // rich blue
            0xFF0A0A0A.toInt(), // near-black cover
            0xFF888888.toInt(), // neutral grey
        )
        for (raw in sampleAccents) {
            val tuned = MediaWidgetOverlay.tuneGradientAccent(raw)
            val contrast = MediaWidgetOverlay.contrastWithWhite(tuned)
            assertTrue(
                "Expected >= 4.5 contrast for tuned 0x${tuned.toUInt().toString(16)} from 0x${raw.toUInt().toString(16)}, got $contrast",
                contrast >= 4.5,
            )
        }
    }

    @Test
    fun pickAccentSwatchPrefersVibrantOverLargeNearBlackOrWhite() {
        val swatches = listOf(
            0xFF060606.toInt() to 10_000, // near-black background
            0xFFF8F8F8.toInt() to 5_000,  // near-white border
            0xFFE91E63.toInt() to 600,    // vivid magenta accent
        )
        assertEquals(0xFFE91E63.toInt(), MediaWidgetOverlay.pickAccentSwatch(swatches))
    }

    @Test
    fun cacheTokenChangesWheneverVisualOverlaySettingsChange() {
        val base = WidgetOverlayConfig()
        val withLogoTopLeft = base.copy(showLogo = true, logoCorner = WidgetSettings.LogoCorner.TOP_LEFT)
        val withLogoBottomRight = base.copy(showLogo = true, logoCorner = WidgetSettings.LogoCorner.BOTTOM_RIGHT)
        val withControlsGradient = base.copy(controlsAccentGradient = true)
        val withAccentOverride = withLogoTopLeft.copy(accentOverrideArgb = 0xFF3366FF.toInt())

        assertNotEquals(base.cacheToken, withLogoTopLeft.cacheToken)
        assertNotEquals(withLogoTopLeft.cacheToken, withLogoBottomRight.cacheToken)
        assertNotEquals(base.cacheToken, withControlsGradient.cacheToken)
        assertNotEquals(withLogoTopLeft.cacheToken, withAccentOverride.cacheToken)
    }
}
