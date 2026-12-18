package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

/**
 * How long the drawn value takes to reach a reading. A little over the tenth
 * of a second the readings are apart at most, so the next one arrives while
 * the ring is still on its way and it never stands still between two.
 */
internal const val PROGRESS_GLIDE_MS = 240

/**
 * Where the drawn value goes for a new reading: true to take it at once.
 * Forward it glides; back (a retry, or the next batch starting from nothing)
 * it is taken as it is, so a ring is never seen to run backwards.
 */
internal fun progressSnaps(shown: Float, reading: Float): Boolean = reading <= shown

/**
 * The value to draw for a download's progress. [target] is told in steps (one
 * percent, or a tenth of a second: see `ProgressSteps`), and a ring or bar
 * drawn straight from it is seen to tick; this follows it at an even pace.
 *
 * The answer is a reader for where the value is drawn — the indicators take
 * it as their `progress` — so a download in flight redraws its ring and
 * recomposes nothing.
 */
@Composable
fun rememberSmoothProgress(target: Float): () -> Float {
    val shown = remember { Animatable(target.coerceIn(0f, 1f)) }
    LaunchedEffect(target) {
        val reading = target.coerceIn(0f, 1f)
        if (progressSnaps(shown.value, reading)) {
            shown.snapTo(reading)
        } else {
            shown.animateTo(reading, tween(PROGRESS_GLIDE_MS, easing = LinearEasing))
        }
    }
    return remember(shown) { { shown.value } }
}
