package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

/**
 * Shared scroll-minimize geometry & animation for navigation bars on
 * tablets/foldables when the player is docked in the right pane (so there is
 * no miniplayer on the left side to dock inline with).
 *
 * Instead of collapsing the whole tab pill down to a single circle (which on a
 * phone makes room for the inline miniplayer), every tab stays visible and
 * tappable while:
 * - Each tab's text label smoothly shrinks and fades away, collapsing its
 *   layout height to zero so the icons re-center cleanly.
 * - Vertical padding and bar inset tighten (~40% shorter vertically).
 * - Horizontal inset eases in gently (~8–9% narrower horizontally).
 */
internal object TabletNavBarCompact {
    /** Extra inset added to each horizontal edge when minimized. */
    val HORIZONTAL_INSET: Dp = 20.dp

    /** Vertical padding inside each tab cell when minimized (expanded is [TAB_VERTICAL_PADDING]). */
    val COMPACT_TAB_VERTICAL_PADDING: Dp = 5.dp

    /** Outer pill inset when minimized (expanded is [PILL_INSET]). */
    val COMPACT_PILL_INSET: Dp = 4.dp

    /** Slight icon scale settle when minimized so icons stay crisp and balanced. */
    const val COMPACT_ICON_SCALE: Float = 0.90f

    /** Duration of the expand/minimize transition when animations are enabled. */
    const val SHRINK_MS: Int = 240

    fun horizontalInset(progress: Float): Dp =
        lerp(0.dp, HORIZONTAL_INSET, progress.coerceIn(0f, 1f))

    fun tabVerticalPadding(progress: Float): Dp =
        lerp(TAB_VERTICAL_PADDING, COMPACT_TAB_VERTICAL_PADDING, progress.coerceIn(0f, 1f))

    fun pillInset(progress: Float): Dp =
        lerp(PILL_INSET, COMPACT_PILL_INSET, progress.coerceIn(0f, 1f))

    fun iconScale(progress: Float): Float =
        lerp(1f, COMPACT_ICON_SCALE, progress.coerceIn(0f, 1f))
}

/**
 * Smoothly animates between `0f` (expanded) and `1f` (minimized on scroll) for
 * the tablet/foldable navigation bar, snapping immediately when
 * [reduceAnimation] is enabled.
 */
@Composable
internal fun rememberTabletCompactProgress(
    compact: Boolean,
    reduceAnimation: Boolean,
): State<Float> = animateFloatAsState(
    targetValue = if (compact) 1f else 0f,
    animationSpec = if (reduceAnimation) {
        snap()
    } else {
        tween(durationMillis = TabletNavBarCompact.SHRINK_MS, easing = FastOutSlowInEasing)
    },
    label = "tabletNavCompact",
)

/**
 * Collapses a tab label smoothly from full height (`shown = 1f`) down to zero
 * height (`shown = 0f`) while gently scaling and fading it away so the icon
 * above settles smoothly into the vertical center of the shorter bar.
 */
internal fun Modifier.shrinkAwayVertically(shown: Float): Modifier {
    val t = shown.coerceIn(0f, 1f)
    return this
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val height = (placeable.height * t).roundToInt().coerceAtLeast(0)
            layout(placeable.width, height) {
                if (height > 0) {
                    placeable.place(0, height - placeable.height)
                }
            }
        }
        .graphicsLayer {
            alpha = t
            val s = 0.76f + 0.24f * t
            scaleX = s
            scaleY = s
            transformOrigin = TransformOrigin(0.5f, 0f)
        }
}
