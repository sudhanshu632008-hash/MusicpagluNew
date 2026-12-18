package com.sudhanshu.musicpaglu.ui.screens

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.QuickThemes
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A setting a Quick Theme decides, while one is picked: [content] greyed
 * ([QUICK_THEME_LOCKED_ALPHA]) and not to be changed; a tap anywhere on it
 * asks whether to change to the Custom theme ([QuickThemeLockDialog]), which
 * frees it. Unlocked (Custom), it is as it always was. One wrapper for every
 * such row, in Settings and the dial's menu alike.
 */
@Composable
fun QuickThemeLock(locked: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var asking by remember { mutableStateOf(false) }
    // One shape locked or not, so what is in it keeps its state across the change.
    // A row is several pieces (its title, then its tabs or slider) stacked as
    // its group's column stacks them, so they go in a column here too: in a
    // plain box they were all laid over each other.
    Box(modifier) {
        Column(Modifier.graphicsLayer { alpha = if (locked) QUICK_THEME_LOCKED_ALPHA else 1f }) { content() }
        if (locked) {
            // Over the row, so its switches, tabs and sliders under it take nothing.
            Box(
                Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { asking = true },
            )
        }
    }
    if (asking) {
        QuickThemeLockDialog(
            onDismiss = { asking = false },
            // As a tap on Custom: the saved Custom theme, its settings free to change.
            onSwap = {
                QuickThemes.selectCustom()
                asking = false
            },
        )
    }
}

/**
 * "This setting is locked while using a Quick Theme. Would you like to swap
 * to the custom theme?", with No and Yes. It grows out of the middle of the
 * screen on a spring as the dim comes up, shrinks with a back swipe, and
 * sinks away before what closed it happens.
 */
@Composable
fun QuickThemeLockDialog(onDismiss: () -> Unit, onSwap: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        // The dim is this dialog's own, so it can fade with the card.
        (LocalView.current.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
        val reduceMotion by com.sudhanshu.musicpaglu.data.settings.AppSettings.reduceAnimation
            .collectAsStateWithLifecycle()
        val shown = remember { Animatable(0f) }
        var closing by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit) {
            if (reduceMotion) shown.snapTo(1f) else shown.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 420f))
        }
        val close: (() -> Unit) -> Unit = { then ->
            if (!closing) {
                closing = true
                if (reduceMotion) {
                    then()
                } else {
                    scope.launch {
                        shown.animateTo(0f, tween(LOCK_DIALOG_EXIT_MS, easing = FastOutLinearInEasing))
                        then()
                    }
                }
            }
        }
        PredictiveBackHandler(enabled = !closing) { events ->
            try {
                events.collect { event -> shown.snapTo(1f - 0.2f * event.progress.coerceIn(0f, 1f)) }
                close(onDismiss)
            } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
                if (!closing) withContext(NonCancellable) { shown.animateTo(1f, spring(stiffness = 420f)) }
                throw cancelled
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = shown.value.coerceIn(0f, 1f) }
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { close(onDismiss) },
            contentAlignment = Alignment.Center,
        ) {
            val google = com.sudhanshu.musicpaglu.ui.components.googleTheme()
            val accent = if (google) {
                com.sudhanshu.musicpaglu.ui.player.rememberSecondaryAccentTone()
            } else {
                com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.primary
            }.copy(alpha = 1f)
            val onAccent = remember(accent) { com.sudhanshu.musicpaglu.ui.player.tonalInk(accent) }
            Column(
                Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.86f)
                    .graphicsLayer {
                        val p = shown.value
                        val s = LOCK_DIALOG_FROM + (1f - LOCK_DIALOG_FROM) * p
                        scaleX = s
                        scaleY = s
                        alpha = p.coerceIn(0f, 1f)
                    }
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(28.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {}
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
            ) {
                Text(
                    text = stringResource(R.string.quick_theme_locked_ask),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { close(onDismiss) }) {
                        Text(stringResource(R.string.no), color = MaterialTheme.colorScheme.onSurface)
                    }
                    Button(
                        onClick = { close(onSwap) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    ) {
                        Text(stringResource(R.string.yes))
                    }
                }
            }
        }
    }
}

/** How small the card starts, and how long it takes to go. */
private const val LOCK_DIALOG_FROM = 0.85f
private const val LOCK_DIALOG_EXIT_MS = 180

/** How much of a locked setting shows: greyed, still there to read. */
const val QUICK_THEME_LOCKED_ALPHA = 0.4f
