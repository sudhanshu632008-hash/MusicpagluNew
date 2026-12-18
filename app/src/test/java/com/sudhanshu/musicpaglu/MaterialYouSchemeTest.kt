package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.MaterialYouScheme
import com.sudhanshu.musicpaglu.data.settings.ThemeMode
import com.sudhanshu.musicpaglu.data.settings.appThemeDarkOf
import com.sudhanshu.musicpaglu.data.settings.materialYouSchemeIsDark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Material You Colors: Match App reads the app's theme; System leaves it to the phone. */
class MaterialYouSchemeTest {

    @Test
    fun theAppThemeSaysDarkOrLightOrLeavesItToThePhone() {
        assertNull(appThemeDarkOf(ThemeMode.SYSTEM))
        assertEquals(false, appThemeDarkOf(ThemeMode.LIGHT))
        assertEquals(true, appThemeDarkOf(ThemeMode.DARK))
        // Vibrant is dark: light words on a darkened accent, as the app draws it.
        assertEquals(true, appThemeDarkOf(ThemeMode.VIBRANT))
    }

    @Test
    fun matchAppTakesTheAppsThemeAndThePhoneForSystem() {
        fun resolved(mode: ThemeMode, phoneDark: Boolean) =
            materialYouSchemeIsDark(MaterialYouScheme.MATCH_APP, appThemeDarkOf(mode) ?: phoneDark)
        assertTrue(resolved(ThemeMode.DARK, phoneDark = false))
        assertFalse(resolved(ThemeMode.LIGHT, phoneDark = true))
        assertTrue(resolved(ThemeMode.VIBRANT, phoneDark = false))
        assertTrue(resolved(ThemeMode.SYSTEM, phoneDark = true))
        assertFalse(resolved(ThemeMode.SYSTEM, phoneDark = false))
    }

    @Test
    fun matchAppIsTheDefault() {
        assertEquals(MaterialYouScheme.MATCH_APP, AppSettings.materialYouScheme.value)
    }
}