package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.settings.AlloFontSettings
import com.sudhanshu.musicpaglu.data.settings.AppFont
import com.sudhanshu.musicpaglu.data.settings.AppStyle
import com.sudhanshu.musicpaglu.data.settings.MiniPlayerShape
import com.sudhanshu.musicpaglu.data.settings.PlayerLayout
import com.sudhanshu.musicpaglu.data.settings.PlayerStyle
import com.sudhanshu.musicpaglu.data.settings.ProgressBarStyle
import com.sudhanshu.musicpaglu.data.settings.QuickTheme
import com.sudhanshu.musicpaglu.data.settings.QuickThemes
import com.sudhanshu.musicpaglu.data.settings.ThemeMode
import com.sudhanshu.musicpaglu.ui.components.DialTileStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings › Appearance's Quick Themes: what each sets, and which one is on. */
class QuickThemesTest {

    @Test
    fun defaultTheme() {
        val v = QuickThemes.values(QuickTheme.DEFAULT)
        assertEquals(ThemeMode.SYSTEM, v.themeMode)
        assertEquals(AppFont.ALLO, v.appFont)
        assertEquals(AlloFontSettings.DEFAULT, v.alloFont)
        assertEquals(AppStyle.FROST, v.appStyle)
        assertTrue(v.ambientBackground)
        assertTrue(v.ambientFollowsArtwork)
        assertEquals(PlayerStyle.FOLLOW_APP, v.playerStyle)
        assertEquals(ProgressBarStyle.GLOW, v.progressBar)
        assertEquals(MiniPlayerShape.SQUARED, v.miniPlayerShape)
        assertEquals(DialTileStyle.EDGE, v.dialTileStyle)
        assertEquals(PlayerLayout.YT_MUSIC, v.playerLayout)
    }

    @Test
    fun appleTheme() {
        val v = QuickThemes.values(QuickTheme.APPLE)
        assertEquals(ThemeMode.SYSTEM, v.themeMode)
        assertEquals(AppFont.CLASSIC, v.appFont)
        assertEquals(AppStyle.GLASS, v.appStyle)
        // Off when picked, and free after: turning it on keeps the theme.
        assertFalse(v.ambientBackground)
        assertTrue(QuickThemes.matchesTheme(QuickTheme.APPLE, v.copy(ambientBackground = true)))
        assertFalse(QuickThemes.matchesTheme(QuickTheme.DEFAULT, QuickThemes.values(QuickTheme.DEFAULT).copy(ambientBackground = false)))
        assertTrue(v.ambientFollowsArtwork)
        assertEquals(PlayerStyle.FOLLOW_APP, v.playerStyle)
        assertEquals(ProgressBarStyle.PLAIN, v.progressBar)
        assertEquals(MiniPlayerShape.CIRCULAR, v.miniPlayerShape)
        assertEquals(DialTileStyle.GLASS, v.dialTileStyle)
        assertEquals(PlayerLayout.APPLE_MUSIC, v.playerLayout)
    }

    @Test
    fun googleTheme() {
        val v = QuickThemes.values(QuickTheme.GOOGLE)
        assertEquals(ThemeMode.VIBRANT, v.themeMode)
        assertEquals(AppFont.ALLO, v.appFont)
        assertEquals(100, v.alloFont.roundness)
        assertEquals(AlloFontSettings.DEFAULT.weight, v.alloFont.weight)
        assertEquals(AppStyle.SOLID, v.appStyle)
        assertFalse(v.ambientBackground)
        assertTrue(v.ambientFollowsArtwork)
        assertEquals(ProgressBarStyle.SQUIGGLE, v.progressBar)
        assertEquals(MiniPlayerShape.CIRCULAR, v.miniPlayerShape)
        assertEquals(DialTileStyle.NONE, v.dialTileStyle)
        assertEquals(PlayerLayout.MATERIAL_YOU, v.playerLayout)
    }

    @Test
    fun eachPresetIsRecognisedAndAChangeEndsIt() {
        QuickTheme.entries.forEach { theme ->
            assertEquals(theme, QuickThemes.matching(QuickThemes.values(theme)))
        }
        val changed = QuickThemes.values(QuickTheme.GOOGLE).copy(appStyle = AppStyle.GLASS)
        assertNull(QuickThemes.matching(changed))
        val rounder = QuickThemes.values(QuickTheme.DEFAULT).copy(alloFont = AlloFontSettings(roundness = 80))
        assertNull(QuickThemes.matching(rounder))
    }

    @Test
    fun classicIgnoresTheUnusedAlloAxes() {
        // With Classic the Allo settings are not in use, so they do not stop Apple matching.
        val apple = QuickThemes.values(QuickTheme.APPLE).copy(alloFont = AlloFontSettings(weight = 120, roundness = 10))
        assertEquals(QuickTheme.APPLE, QuickThemes.matching(apple))
    }

    @Test
    fun aPickedPresetHoldsUntilOneOfItsSettingsChanges() {
        val google = QuickThemes.values(QuickTheme.GOOGLE)
        assertEquals(QuickTheme.GOOGLE, QuickThemes.active("GOOGLE", google))
        // Changed: Custom.
        assertNull(QuickThemes.active("GOOGLE", google.copy(appFont = com.sudhanshu.musicpaglu.data.settings.AppFont.CLASSIC)))
        // The progress bar is free in it: another style keeps the theme.
        assertEquals(QuickTheme.GOOGLE, QuickThemes.active("GOOGLE", google.copy(progressBar = ProgressBarStyle.WAVE)))
        assertTrue(QuickThemes.freeProgressBar(QuickTheme.GOOGLE))
        assertTrue(QuickThemes.freeProgressBar(QuickTheme.DEFAULT))
        // Custom picked, even on a preset's very settings.
        assertNull(QuickThemes.active(QuickThemes.CUSTOM, google))
        // Never picked: the settings name it, as before.
        assertEquals(QuickTheme.GOOGLE, QuickThemes.active(null, google))
        assertNull(QuickThemes.active(null, google.copy(appFont = com.sudhanshu.musicpaglu.data.settings.AppFont.CLASSIC)))
    }

    @Test
    fun aSavedCustomThemeComesBackWhole() {
        val custom = com.sudhanshu.musicpaglu.data.settings.CustomThemeValues(
            values = QuickThemes.values(QuickTheme.APPLE).copy(
                progressBar = ProgressBarStyle.WAVE,
                alloFont = AlloFontSettings(weight = 120, roundness = 80, opticalSize = 30),
            ),
            materialYouScheme = com.sudhanshu.musicpaglu.data.settings.MaterialYouScheme.LIGHT,
            miniPlayerColor = com.sudhanshu.musicpaglu.data.settings.MiniPlayerColor.DEFAULT,
        )
        assertEquals(custom, QuickThemes.decodeCustom(QuickThemes.encodeCustom(custom)))
    }

    @Test
    fun googleSetsTheCircleButLeavesTheShapeFree() {
        val google = QuickThemes.values(QuickTheme.GOOGLE)
        val squared = google.copy(miniPlayerShape = MiniPlayerShape.SQUARED)
        // Changed after: still Google.
        assertEquals(QuickTheme.GOOGLE, QuickThemes.active("GOOGLE", squared))
        assertEquals(QuickTheme.GOOGLE, QuickThemes.matching(squared))
        assertFalse(QuickThemes.heldMiniShape(QuickTheme.GOOGLE))
        // Apple holds its own; Default leaves it free, as Google does.
        assertTrue(QuickThemes.heldMiniShape(QuickTheme.APPLE))
        assertFalse(QuickThemes.heldMiniShape(QuickTheme.DEFAULT))
        val apple = QuickThemes.values(QuickTheme.APPLE)
        assertNull(QuickThemes.active("APPLE", apple.copy(miniPlayerShape = MiniPlayerShape.SQUARED)))
    }

    @Test
    fun googleHoldsTheColorBlurStyleTheOthersLeaveItFree() {
        val google = QuickThemes.values(QuickTheme.GOOGLE)
        assertEquals(com.sudhanshu.musicpaglu.data.settings.PlayerTheme.COLOR, google.playerTheme)
        assertNull(QuickThemes.active("GOOGLE", google.copy(playerTheme = com.sudhanshu.musicpaglu.data.settings.PlayerTheme.DEFAULT)))
        val default = QuickThemes.values(QuickTheme.DEFAULT)
        assertNull(default.playerTheme)
        assertEquals(
            QuickTheme.DEFAULT,
            QuickThemes.active("DEFAULT", default.copy(playerTheme = com.sudhanshu.musicpaglu.data.settings.PlayerTheme.LEGACY)),
        )
    }

    @Test
    fun defaultAndAppleStartWithTheClassicDieAndKeepTheirThemeWhenItChanges() {
        assertEquals(com.sudhanshu.musicpaglu.data.settings.LuckyDieStyle.CLASSIC, QuickThemes.dieStyleFor(QuickTheme.DEFAULT))
        assertEquals(com.sudhanshu.musicpaglu.data.settings.LuckyDieStyle.CLASSIC, QuickThemes.dieStyleFor(QuickTheme.APPLE))
        assertEquals(null, QuickThemes.dieStyleFor(QuickTheme.GOOGLE))
        // Default and Apple start the player on the Default blur style, and leave it free.
        assertEquals(com.sudhanshu.musicpaglu.data.settings.PlayerTheme.DEFAULT, QuickThemes.startingPlayerThemeFor(QuickTheme.DEFAULT))
        assertEquals(com.sudhanshu.musicpaglu.data.settings.PlayerTheme.DEFAULT, QuickThemes.startingPlayerThemeFor(QuickTheme.APPLE))
        assertEquals(null, QuickThemes.startingPlayerThemeFor(QuickTheme.GOOGLE))
        assertEquals(null, QuickThemes.values(QuickTheme.DEFAULT).playerTheme)
        assertEquals(null, QuickThemes.values(QuickTheme.APPLE).playerTheme)
        // Not one of the settings a theme holds: another die does not make it Custom.
        assertEquals(
            QuickThemes.values(QuickTheme.DEFAULT).toString().contains("Die", ignoreCase = true),
            false,
        )
    }

    @Test
    fun defaultAndAppleLeaveTheThemeFreeAndAppleTheDynamicAccent() {
        val default = QuickThemes.values(QuickTheme.DEFAULT)
        val apple = QuickThemes.values(QuickTheme.APPLE)
        val google = QuickThemes.values(QuickTheme.GOOGLE)
        // System when picked, any other after, the theme kept.
        assertEquals(ThemeMode.SYSTEM, default.themeMode)
        assertEquals(ThemeMode.SYSTEM, apple.themeMode)
        assertTrue(QuickThemes.matchesTheme(QuickTheme.DEFAULT, default.copy(themeMode = ThemeMode.DARK)))
        assertTrue(QuickThemes.matchesTheme(QuickTheme.APPLE, apple.copy(themeMode = ThemeMode.VIBRANT)))
        assertFalse(QuickThemes.matchesTheme(QuickTheme.GOOGLE, google.copy(themeMode = ThemeMode.DARK)))
        // Apple: Dynamic Color Accent on when picked, off after keeps the theme.
        assertTrue(apple.ambientFollowsArtwork)
        assertTrue(QuickThemes.matchesTheme(QuickTheme.APPLE, apple.copy(ambientFollowsArtwork = false)))
        assertFalse(QuickThemes.matchesTheme(QuickTheme.DEFAULT, default.copy(ambientFollowsArtwork = false)))
        assertFalse(QuickThemes.matchesTheme(QuickTheme.GOOGLE, google.copy(ambientFollowsArtwork = false)))
    }

    @Test
    fun appleLeavesThePlayerLayoutAndProgressBarFree() {
        val apple = QuickThemes.values(QuickTheme.APPLE)
        assertEquals(PlayerLayout.APPLE_MUSIC, apple.playerLayout)
        assertEquals(ProgressBarStyle.PLAIN, apple.progressBar)
        for (layout in PlayerLayout.entries) {
            assertTrue("$layout", QuickThemes.matchesTheme(QuickTheme.APPLE, apple.copy(playerLayout = layout)))
        }
        // Material You's squiggle, set as the layout is picked, keeps the theme too.
        assertTrue(
            QuickThemes.matchesTheme(
                QuickTheme.APPLE,
                apple.copy(playerLayout = PlayerLayout.MATERIAL_YOU, progressBar = ProgressBarStyle.SQUIGGLE),
            ),
        )
        // The rest of the Apple look is still held.
        assertFalse(QuickThemes.matchesTheme(QuickTheme.APPLE, apple.copy(appStyle = AppStyle.SOLID)))
        // Default and Google hold theirs.
        val default = QuickThemes.values(QuickTheme.DEFAULT)
        assertFalse(QuickThemes.matchesTheme(QuickTheme.DEFAULT, default.copy(playerLayout = PlayerLayout.APPLE_MUSIC)))
    }

    @Test
    fun defaultLeavesThePlayerStyleProgressBarAndMiniShapeFree() {
        val default = QuickThemes.values(QuickTheme.DEFAULT)
        val changed = default.copy(
            playerStyle = PlayerStyle.entries.first { it != default.playerStyle },
            progressBar = ProgressBarStyle.SQUIGGLE,
            miniPlayerShape = MiniPlayerShape.CIRCULAR,
        )
        assertTrue(QuickThemes.matchesTheme(QuickTheme.DEFAULT, changed))
        assertEquals(QuickTheme.DEFAULT, QuickThemes.active("DEFAULT", changed))
        assertTrue(QuickThemes.freePlayerStyle(QuickTheme.DEFAULT))
        // Apple and Google keep holding their player style.
        assertFalse(QuickThemes.freePlayerStyle(QuickTheme.APPLE))
        assertFalse(QuickThemes.freePlayerStyle(QuickTheme.GOOGLE))
        val google = QuickThemes.values(QuickTheme.GOOGLE)
        assertFalse(QuickThemes.matchesTheme(QuickTheme.GOOGLE, google.copy(playerStyle = PlayerStyle.entries.first { it != google.playerStyle })))
    }

    @Test
    fun defaultSetsFrostOnceAndLeavesTheAppStyleFree() {
        val default = QuickThemes.values(QuickTheme.DEFAULT)
        // Picking Default sets Frost.
        assertEquals(AppStyle.FROST, default.appStyle)
        // Any other style after: still Default, picked or only matched.
        AppStyle.entries.forEach { style ->
            val changed = default.copy(appStyle = style)
            assertTrue(style.name, QuickThemes.matchesTheme(QuickTheme.DEFAULT, changed))
            assertEquals(style.name, QuickTheme.DEFAULT, QuickThemes.active("DEFAULT", changed))
        }
        assertTrue(QuickThemes.freeAppStyle(QuickTheme.DEFAULT))
        // Apple and Google keep holding theirs: another style ends them.
        assertFalse(QuickThemes.freeAppStyle(QuickTheme.APPLE))
        assertFalse(QuickThemes.freeAppStyle(QuickTheme.GOOGLE))
        QuickTheme.entries.filter { it != QuickTheme.DEFAULT }.forEach { theme ->
            val preset = QuickThemes.values(theme)
            val other = AppStyle.entries.first { it != preset.appStyle }
            assertNull(theme.name, QuickThemes.active(theme.name, preset.copy(appStyle = other)))
        }
    }

    @Test
    fun saveFromAPresetKeepsEverythingInEffectAsCustomAndPicksCustom() {
        // Every key a manual Custom save writes, from the Google preset's values.
        val fromGoogle = com.sudhanshu.musicpaglu.data.settings.CustomThemeValues(
            values = QuickThemes.values(QuickTheme.GOOGLE),
            materialYouScheme = com.sudhanshu.musicpaglu.data.settings.MaterialYouScheme.DARK,
            miniPlayerColor = com.sudhanshu.musicpaglu.data.settings.MiniPlayerColor.DEFAULT,
        )
        val line = QuickThemes.encodeCustom(fromGoogle)
        listOf("theme", "font", "weight", "roundness", "optical", "style", "ambient", "dynamic", "player", "bar", "mini", "tile", "layout", "blur", "my", "miniColor")
            .forEach { key -> assertTrue(key, line.contains("$key=")) }
        // Read back whole: picking Custom later brings back the Google look exactly.
        assertEquals(fromGoogle, QuickThemes.decodeCustom(line))
        // And picked as Custom: no preset is active on the stored pick.
        assertNull(QuickThemes.active(QuickThemes.CUSTOM, fromGoogle.values))
    }

    @Test
    fun nothingButTheDieStyleSettingEverTurnsTheDieToAccent() {
        // No preset sets Accent: Default and Apple start on Classic, Google leaves it be.
        QuickTheme.entries.forEach { theme ->
            assertTrue(theme.name, QuickThemes.dieStyleFor(theme) != com.sudhanshu.musicpaglu.data.settings.LuckyDieStyle.ACCENT)
        }
        // A Custom theme saved with the die in it (before this change) brings no die back,
        // and a new save carries none.
        val old = "theme=SYSTEM;font=CLASSIC;style=GLASS;layout=APPLE_MUSIC;my=MATCH_APP;die=ACCENT;miniColor=ACCENT"
        val read = QuickThemes.decodeCustom(old)!!
        assertFalse(QuickThemes.encodeCustom(read).contains("die="))
        assertEquals(com.sudhanshu.musicpaglu.data.settings.MiniPlayerColor.ACCENT, read.miniPlayerColor)
    }

    @Test
    fun theDieStartsClassic() {
        assertEquals(com.sudhanshu.musicpaglu.data.settings.LuckyDieStyle.CLASSIC, com.sudhanshu.musicpaglu.data.settings.LuckyDieStyle.entries.first())
    }
}
