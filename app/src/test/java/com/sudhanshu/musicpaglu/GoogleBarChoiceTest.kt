package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.components.foldingNavBarFor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Google theme never gets the folding glass bar (whose mini player has no accent). */
class GoogleBarChoiceTest {
    @Test
    fun theGoogleThemeHasTheFlatBarAndItsAccentMiniPlayer() {
        assertFalse(foldingNavBarFor(glassActive = true, keepExpanded = false, googleTheme = true))
        assertFalse(foldingNavBarFor(glassActive = true, keepExpanded = true, googleTheme = true))
    }

    @Test
    fun otherThemesFoldWhenGlassAndNotKeptExpanded() {
        assertTrue(foldingNavBarFor(glassActive = true, keepExpanded = false, googleTheme = false))
        assertFalse(foldingNavBarFor(glassActive = true, keepExpanded = true, googleTheme = false))
        assertFalse(foldingNavBarFor(glassActive = false, keepExpanded = false, googleTheme = false))
    }
}
