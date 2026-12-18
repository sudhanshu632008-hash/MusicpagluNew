package com.sudhanshu.musicpaglu.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtworkPaletteTest {
    @Test
    fun grayscaleDoesNotAcquireTheDefaultRedHue() {
        assertEquals(0f, adaptedArtworkSaturation(0f, minimum = 0.20f, maximum = 0.62f), 0f)
        assertEquals(0f, adaptedArtworkSaturation(0f, minimum = 0.55f, maximum = 1f), 0f)
    }

    @Test
    fun nearlyNeutralArtworkKeepsItsSubtleSaturation() {
        assertEquals(0.08f, adaptedArtworkSaturation(0.08f, minimum = 0.20f, maximum = 0.62f), 0f)
    }

    @Test
    fun genuinelyChromaticArtworkIsStillStrengthenedAndCapped() {
        assertEquals(0.55f, adaptedArtworkSaturation(0.25f, minimum = 0.55f, maximum = 1f), 0f)
        assertEquals(0.62f, adaptedArtworkSaturation(0.90f, minimum = 0.20f, maximum = 0.62f), 0f)
    }

    /** The table gives, bit for bit, what the sum worked out per pixel gave. */
    @Test
    fun relativeLuminanceIsWhatThePowerPerChannelGave() {
        fun linear(channel: Int): Float {
            val srgb = channel / 255f
            return if (srgb <= 0.04045f) srgb / 12.92f else Math.pow(((srgb + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
        }
        fun old(argb: Int): Float =
            0.2126f * linear((argb shr 16) and 0xFF) +
                0.7152f * linear((argb shr 8) and 0xFF) +
                0.0722f * linear(argb and 0xFF)
        for (value in 0..255) {
            assertEquals(linear(value).toRawBits(), srgbToLinear(value).toRawBits())
            val other = 255 - value
            for (argb in intArrayOf(
                (0xFF shl 24) or (value shl 16) or (value shl 8) or value,
                (0xFF shl 24) or (value shl 16) or (other shl 8) or 0x40,
                (other shl 16) or (value shl 8) or 0xC0,
                (0x80 shl 24) or (0x11 shl 16) or (other shl 8) or value,
            )) {
                assertEquals(old(argb).toRawBits(), relativeLuminance(argb).toRawBits())
            }
        }
    }

    @Test
    fun bandBrightnessCountsAHalfWhiteBandAsBright() {
        val white = 0xFFFFFFFF.toInt()
        val black = 0xFF000000.toInt()
        // Half white, half black: the mean would call it mid-grey; the text over
        // the white half is what has to stay readable.
        val half = IntArray(100) { if (it % 2 == 0) white else black }
        assertEquals(1f, bandBrightness(half), 0.0001f)
        // Mostly black with a little white stays dark.
        val mostlyDark = IntArray(100) { if (it < 20) white else black }
        assertEquals(0f, bandBrightness(mostlyDark), 0.0001f)
        assertEquals(0f, bandBrightness(IntArray(0)), 0f)
    }

    @Test
    fun accentPrefersASaturatedColourOverCommonWhiteAndPale() {
        val white = 0xFFF4F4F4.toInt() to 900
        val cream = 0xFFF0E6C8.toInt() to 600
        val green = 0xFF3CC83C.toInt() to 200
        assertEquals(green.first, pickAccentSwatch(listOf(white, cream, green)))
    }

    @Test
    fun accentNeverPicksNearBlack() {
        val black = 0xFF0A0A12.toInt() to 5000
        val mutedPurple = 0xFF8A70B0.toInt() to 40
        assertEquals(mutedPurple.first, pickAccentSwatch(listOf(black, mutedPurple)))
    }

    @Test
    fun aDeepColourOfARealHueIsTheAccentWhereTheSleeveIsMadeOfIt() {
        // A deep wine (lightness ~0.12, strongly red) covering most of the sleeve:
        // its colour, lifted later to a usable red, not a speck of purple.
        val black = 0xFF0A0A12.toInt() to 5000
        val deepWine = 0xFF3A0508.toInt() to 3000
        val mutedPurple = 0xFF8A70B0.toInt() to 40
        assertEquals(deepWine.first, pickAccentSwatch(listOf(black, deepWine, mutedPurple)))
    }

    @Test
    fun allNearBlackFallsBackToTheBrightest() {
        val a = 0xFF050505.toInt() to 100
        val b = 0xFF1A1A1A.toInt() to 10
        assertEquals(b.first, pickAccentSwatch(listOf(a, b)))
    }
}
