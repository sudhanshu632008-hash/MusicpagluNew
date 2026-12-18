package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.sharedui.resources.*
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import org.jetbrains.compose.resources.stringResource

/**
 * The full player's Play button and its hold: Audio Effects (speed, pitch,
 * reverb and the rest) live in a window of the app's (see the app's
 * AudioEffectsWindow), which a hold on the button opens, growing out of the
 * button. This module only knows how to ask for it: [openWindow], given the
 * button's place on screen (null: from the middle of the screen).
 */
object PlayFx {
    var openWindow: (anchor: Rect?) -> Unit = {}
}

/**
 * The full player's Play button: a tap plays or pauses as before ([onTap]); a
 * hold of [HOLD_MS] opens Audio Effects ([PlayFx.openWindow]) from the button,
 * with the button sinking a little under the finger. [content] is the button
 * as the layout draws it, given the modifier that takes its touches.
 */
@Composable
fun PlayFxButton(
    enabled: Boolean,
    onTap: () -> Unit,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable (Modifier) -> Unit,
) {
    val haptics = rememberHaptics()
    val reduceMotion = PlayerSettings.reduceAnimation.collectAsStateWithLifecycle().value
    val currentOnTap by rememberUpdatedState(onTap)
    var pressed by remember { mutableStateOf(false) }
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = if (reduceMotion) tween(120) else spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "playFxScale",
    )
    val audioEffects = stringResource(Res.string.fx_audio_effects)
    val open = {
        val at = coordinates[0]?.takeIf { it.isAttached }?.let { c ->
            val origin = c.positionOnScreen()
            Rect(origin.x, origin.y, origin.x + c.size.width, origin.y + c.size.height)
        }
        PlayFx.openWindow(at)
    }
    content(
        Modifier
            .onGloballyPositioned { c ->
                coordinates[0] = c
                // Where Play is, for the onboarding tour's hold demonstration.
                if (com.sudhanshu.musicpaglu.ui.screens.OnboardingCue.active && c.isAttached) {
                    val origin = c.positionOnScreen()
                    com.sudhanshu.musicpaglu.ui.screens.OnboardingCue.playButtonBounds =
                        Rect(origin.x, origin.y, origin.x + c.size.width, origin.y + c.size.height)
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick { currentOnTap(); true }
                onLongClick(audioEffects) { open(); true }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    val press = PressInteraction.Press(down.position)
                    interactionSource?.tryEmit(press)
                    // Under the hold time: a tap, or a move that is someone else's (a swipe).
                    val early = withTimeoutOrNull(HOLD_MS) {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull EARLY_GONE
                            if (!change.pressed) return@withTimeoutOrNull EARLY_TAP
                            if (change.isConsumed || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                return@withTimeoutOrNull EARLY_GONE
                            }
                        }
                        @Suppress("UNREACHABLE_CODE")
                        EARLY_GONE
                    }
                    if (early == EARLY_TAP) {
                        currentEvent.changes.forEach { it.consume() }
                        currentOnTap()
                    } else if (early == null) {
                        // Held: the window opens now; the lift that follows is the window's.
                        haptics.play(Haptic.Expand)
                        open()
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (!change.pressed) break
                        }
                    }
                    pressed = false
                    interactionSource?.tryEmit(PressInteraction.Release(press))
                }
            },
    )
}

private const val HOLD_MS = 240L
private const val EARLY_TAP = 1
private const val EARLY_GONE = 2
