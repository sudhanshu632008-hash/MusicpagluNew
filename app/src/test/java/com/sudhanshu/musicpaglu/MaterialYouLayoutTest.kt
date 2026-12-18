package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.settings.PlayerLayout
import com.sudhanshu.musicpaglu.data.settings.ProgressBarStyle
import com.sudhanshu.musicpaglu.data.settings.switchesSquiggleOn
import com.sudhanshu.musicpaglu.data.settings.shownPlayerStyle
import com.sudhanshu.musicpaglu.data.settings.PlayerStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Switching the player to Material You puts the seek bar in its Squiggle, once. */
class MaterialYouLayoutTest {

    @Test
    fun onlyAMoveIntoMaterialYouTurnsTheSquiggleOn() {
        assertTrue(switchesSquiggleOn(from = PlayerLayout.YT_MUSIC, to = PlayerLayout.MATERIAL_YOU))
        assertTrue(switchesSquiggleOn(from = PlayerLayout.APPLE_MUSIC, to = PlayerLayout.MATERIAL_YOU))
        // Already in it: the listener's own pick since stands.
        assertFalse(switchesSquiggleOn(from = PlayerLayout.MATERIAL_YOU, to = PlayerLayout.MATERIAL_YOU))
        // Leaving it does not change the bar back.
        assertFalse(switchesSquiggleOn(from = PlayerLayout.MATERIAL_YOU, to = PlayerLayout.YT_MUSIC))
        assertFalse(switchesSquiggleOn(from = PlayerLayout.APPLE_MUSIC, to = PlayerLayout.YT_MUSIC))
    }

    @Test
    fun squiggleIsOneOfTheStyles() {
        assertTrue(ProgressBarStyle.SQUIGGLE in ProgressBarStyle.entries)
    }

    @Test
    fun settingsShowsSolidLockedForMaterialYouAndKeepsTheChoice() {
        assertEquals(PlayerStyle.SOLID, shownPlayerStyle(PlayerLayout.MATERIAL_YOU, PlayerStyle.GLASS))
        // Another layout brings the stored choice back.
        assertEquals(PlayerStyle.GLASS, shownPlayerStyle(PlayerLayout.YT_MUSIC, PlayerStyle.GLASS))
        assertEquals(PlayerStyle.FOLLOW_APP, shownPlayerStyle(PlayerLayout.APPLE_MUSIC, PlayerStyle.FOLLOW_APP))
    }
}
