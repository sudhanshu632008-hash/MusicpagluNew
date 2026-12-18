package com.sudhanshu.musicpaglu.data.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Keeps what the shared screens need to know of the Quick Theme in step with
 * it, for the parts drawn outside the app's own code: today, whether the
 * speed dial's die is the Google theme's ([DialSettings.expressiveDie]).
 */
object QuickThemeWatcher {
    private var started = false

    fun start() {
        if (started) return
        started = true
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val watched = listOf(
            CustomizationSettings.quickThemeSelected,
            AppSettings.themeMode,
            CustomizationSettings.appFont,
            CustomizationSettings.alloFont,
            AppSettings.liquidGlass,
            AppSettings.reduceDynamicBlur,
            CustomizationSettings.ambientBackground,
            CustomizationSettings.ambientFollowsArtwork,
            AppSettings.playerStyle,
            CustomizationSettings.progressBarStyle,
            CustomizationSettings.miniPlayerShape,
            CustomizationSettings.dialTileStyle,
            AppSettings.playerLayout,
            AppSettings.playerTheme,
        )
        combine(watched) { QuickThemes.active(CustomizationSettings.quickThemeSelected.value, QuickThemes.current()) }
            .onEach {
                DialSettings.expressiveDie.value = it == QuickTheme.GOOGLE
                DialSettings.googleTheme.value = it == QuickTheme.GOOGLE
                DialSettings.appleTheme.value = it == QuickTheme.APPLE
            }
            .launchIn(scope)
    }
}