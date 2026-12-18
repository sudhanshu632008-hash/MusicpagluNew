package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.AppStyle
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.QuickTheme
import com.sudhanshu.musicpaglu.data.settings.QuickThemeValues
import com.sudhanshu.musicpaglu.data.settings.QuickThemes

/** Every setting a Quick Theme writes, as it is now, read so a change of any recomposes. */
@Composable
internal fun currentQuickThemeValues(): QuickThemeValues {
    val themeMode by AppSettings.themeMode.collectAsStateWithLifecycle()
    val appFont by CustomizationSettings.appFont.collectAsStateWithLifecycle()
    val alloFont by CustomizationSettings.alloFont.collectAsStateWithLifecycle()
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val ambient by CustomizationSettings.ambientBackground.collectAsStateWithLifecycle()
    val ambientFollows by CustomizationSettings.ambientFollowsArtwork.collectAsStateWithLifecycle()
    val playerStyle by AppSettings.playerStyle.collectAsStateWithLifecycle()
    val progressBar by CustomizationSettings.progressBarStyle.collectAsStateWithLifecycle()
    val miniShape by CustomizationSettings.miniPlayerShape.collectAsStateWithLifecycle()
    val dialTile by CustomizationSettings.dialTileStyle.collectAsStateWithLifecycle()
    val playerLayout by AppSettings.playerLayout.collectAsStateWithLifecycle()
    val playerTheme by AppSettings.playerTheme.collectAsStateWithLifecycle()
    return QuickThemeValues(
        themeMode = themeMode,
        appFont = appFont,
        alloFont = alloFont,
        appStyle = AppStyle.of(liquidGlass, reduceDynamicBlur),
        ambientBackground = ambient,
        ambientFollowsArtwork = ambientFollows,
        playerStyle = playerStyle,
        progressBar = progressBar,
        miniPlayerShape = miniShape,
        dialTileStyle = dialTile,
        playerLayout = playerLayout,
        playerTheme = playerTheme,
    )
}

/**
 * Debug builds' "look_preview": the Quick Theme and app style the app draws as,
 * in memory only, so a synced device can be shown in another look without a
 * setting being written. Off (the settings' own) unless a debug command sets it.
 */
object LookPreview {
    var on by androidx.compose.runtime.mutableStateOf(false)
    var quick by androidx.compose.runtime.mutableStateOf<QuickTheme?>(null)
    var style by androidx.compose.runtime.mutableStateOf<com.sudhanshu.musicpaglu.data.settings.AppStyle?>(null)
}

/** The Quick Theme the app is in now, or null for Custom (see [QuickThemes.active]). */
@Composable
fun activeQuickTheme(): QuickTheme? {
    if (LookPreview.on) return LookPreview.quick
    val stored by CustomizationSettings.quickThemeSelected.collectAsStateWithLifecycle()
    return QuickThemes.active(stored, currentQuickThemeValues())
}
