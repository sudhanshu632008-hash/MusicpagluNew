package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** The Solid style's bars on the tabs: the Vibrant bar's colour, a little darker, its hue kept. */
class SolidBarToneTest {
    @Test
    fun darkerKeepsTheHueAndScalesTheBrightness() {
        val vibrant = Color(0.20f, 0.40f, 0.60f)
        val dark = darkerBy(vibrant, SOLID_BAR_DARKEN)
        assertEquals(0.20f * SOLID_BAR_DARKEN, dark.red, 0.005f)
        assertEquals(0.40f * SOLID_BAR_DARKEN, dark.green, 0.005f)
        assertEquals(0.60f * SOLID_BAR_DARKEN, dark.blue, 0.005f)
        assertEquals(1f, dark.alpha, 0.001f)
    }

    private val surface = Color(0xFF1C1B1F)

    @Test
    fun solidControlsTakeTheBarsAccentToneOnTheTabs() {
        // The bars' resting tone (a dark tone of the accent; see [solidBarTone]).
        val rest = Color(0xFF3A1724)
        assertEquals(rest, solidControlTone(rest, surface, pageColour = false, inPlayer = false))
        assertNotEquals(surface, solidControlTone(rest, surface, pageColour = false, inPlayer = false))
    }

    @Test
    fun solidControlsKeepTheSurfaceWhereTheBarsDo() {
        // A light theme or the Google theme: no resting tone.
        assertEquals(surface, solidControlTone(rest = null, surface = surface, pageColour = false, inPlayer = false))
        // A page in its own colours keeps its rule; the player has its own.
        val rest = Color(0xFF3A1724)
        assertEquals(surface, solidControlTone(rest, surface, pageColour = true, inPlayer = false))
        assertEquals(surface, solidControlTone(rest, surface, pageColour = false, inPlayer = true))
    }

    @Test
    fun theBarsAreTonedFromTheAccentTheChosenTabWears() {
        val song = Color(0xFFD0587E)
        val playing = Color(0xFF4080FF)
        val grey = Color(0xFFBDBDBD)
        // The accent that follows the song first, then the playing song's tint, then the theme's.
        assertEquals(song, solidAccentOf(ambient = song, nowPlaying = playing, primary = grey))
        assertEquals(playing, solidAccentOf(ambient = null, nowPlaying = playing, primary = grey))
        assertEquals(grey, solidAccentOf(ambient = null, nowPlaying = null, primary = grey))
    }
}
