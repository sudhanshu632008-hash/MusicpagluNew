package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.AppSettings

/**
 * A setting that slides out under the one above it while [visible] and
 * slides away again when not (a fade with it, [SETTINGS_SLIDE_MS]). With
 * Reduce animation on it just appears and goes.
 */
@Composable
internal fun SettingsSlide(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val enter = if (reduceAnimation) {
        EnterTransition.None
    } else {
        expandVertically(tween(SETTINGS_SLIDE_MS, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) +
            fadeIn(tween(SETTINGS_SLIDE_MS))
    }
    val exit = if (reduceAnimation) {
        ExitTransition.None
    } else {
        shrinkVertically(tween(SETTINGS_SLIDE_MS, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) +
            fadeOut(tween(SETTINGS_SLIDE_MS / 2))
    }
    AnimatedVisibility(visible = visible, enter = enter, exit = exit, modifier = modifier) { content() }
}

/** How long a setting takes to slide out or away. */
internal const val SETTINGS_SLIDE_MS = 280
