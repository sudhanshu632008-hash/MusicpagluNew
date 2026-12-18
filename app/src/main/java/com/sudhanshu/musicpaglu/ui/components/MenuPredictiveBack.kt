package com.sudhanshu.musicpaglu.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * Back on a popup menu or card while it is [open]: a predictive back swipe
 * folds it back toward the button it came out of as the swipe goes
 * ([MENU_BACK_FOLD] of the way by its end), letting go finishes the close
 * ([onDismiss]) and giving up opens it out again. [progress] is the card's
 * own open state (1 open, 0 folded into its button); [anchor] the button,
 * which is told how far the fold has gone. Composed after what is under it,
 * so a menu takes back before the page does; a handler of its own composed
 * inside it (a page within the menu) still comes first. With Reduce
 * animation there is no fold: back just closes it.
 */
@Composable
fun menuPredictiveBack(
    open: Boolean,
    reduceMotion: Boolean,
    progress: Animatable<Float, AnimationVector1D>,
    anchor: Rect?,
    onDismiss: () -> Unit,
) {
    val dismiss by rememberUpdatedState(onDismiss)
    if (reduceMotion) {
        BackHandler(enabled = open) { dismiss() }
        return
    }
    PredictiveBackHandler(enabled = open) { events ->
        var committed = false
        try {
            events.collect { event ->
                val value = 1f - MENU_BACK_FOLD * event.progress.coerceIn(0f, 1f)
                progress.snapTo(value)
                if (anchor != null) MenuMorph.publish(anchor, value)
            }
            committed = true
            dismiss()
        } catch (cancelled: CancellationException) {
            if (!committed) {
                withContext(NonCancellable) {
                    progress.animateTo(1f, menuMorphOpenSpec(reduceMotion)) {
                        if (anchor != null) MenuMorph.publish(anchor, value)
                    }
                }
            }
            throw cancelled
        }
    }
}