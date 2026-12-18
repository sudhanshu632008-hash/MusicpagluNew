package com.sudhanshu.musicpaglu.ui.components.squareglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.sudhanshu.musicpaglu.ui.components.backdrop.Backdrop
import com.sudhanshu.musicpaglu.ui.components.backdrop.drawBackdrop
import com.sudhanshu.musicpaglu.ui.components.backdrop.effects.blur
import com.sudhanshu.musicpaglu.ui.components.backdrop.effects.lens
import com.sudhanshu.musicpaglu.ui.components.backdrop.highlight.Highlight
import com.sudhanshu.musicpaglu.ui.components.backdrop.shadow.Shadow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Square's continuous folding Liquid Glass bottom bar for Music Paglu.
 * - Expanded mini-player height is 60.dp so artwork + title + artist never clip.
 * - Folding is driven by one [fold] float read only in measure/draw (zero recomposition).
 */
@Composable
fun SquareBottomBar(
    fold: State<Float>,
    selectedIndex: Int,
    accessoryVisible: Boolean,
    modifier: Modifier = Modifier,
    tabSpacing: Dp = 8.dp,
    openHeight: Dp = 64.dp,
    foldedHeight: Dp = 54.dp,
    accessoryHeight: Dp = 60.dp,
    accessoryGap: Dp = 8.dp,
    capsule: @Composable (fold: () -> Float) -> Unit,
    standalone: @Composable () -> Unit,
    accessory: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val spacingPx = with(density) { tabSpacing.roundToPx() }
    val openPx = with(density) { openHeight.roundToPx() }
    val foldedPx = with(density) { foldedHeight.roundToPx() }
    val accessoryPx = with(density) { accessoryHeight.roundToPx() }
    val gapPx = with(density) { accessoryGap.roundToPx() }

    val foldState = rememberUpdatedState(fold.value)
    val readFold = remember { { foldState.value } }

    Layout(
        modifier = modifier,
        content = {
            Box(Modifier.layoutId(SlotCapsule)) { capsule(readFold) }
            Box(Modifier.layoutId(SlotStandalone)) { standalone() }
            if (accessoryVisible) {
                Box(Modifier.layoutId(SlotAccessory)) { accessory() }
            }
        },
    ) { measurables, constraints ->
        val f = readFold()
        val width = constraints.maxWidth
        val rowHeight = lerp(openPx, foldedPx, f)

        val standaloneNode = measurables.first { it.layoutId == SlotStandalone }
        val standalonePlaceable = standaloneNode.measure(
            Constraints.fixed(rowHeight, rowHeight),
        )

        val capsuleNode = measurables.first { it.layoutId == SlotCapsule }
        val capsuleOpen = (width - standalonePlaceable.width - spacingPx).coerceAtLeast(rowHeight)
        val capsuleWidth = lerp(capsuleOpen, rowHeight, f)
        val capsulePlaceable = capsuleNode.measure(Constraints.fixed(capsuleWidth, rowHeight))

        val accessoryNode = measurables.firstOrNull { it.layoutId == SlotAccessory }
        val accessoryOpenWidth = width
        val accessoryFoldedWidth =
            (width - capsuleWidth - standalonePlaceable.width - spacingPx * 2).coerceAtLeast(0)
        val accessoryWidth = lerp(accessoryOpenWidth, accessoryFoldedWidth, f)
        val accessoryPlaceable = accessoryNode?.measure(
            Constraints.fixed(accessoryWidth.coerceAtLeast(1), lerp(accessoryPx, rowHeight, f)),
        )

        val totalHeight = if (accessoryPlaceable != null) {
            lerp(accessoryPx + gapPx + openPx, foldedPx, f)
        } else {
            rowHeight
        }

        layout(width, totalHeight) {
            val rowTop = totalHeight - rowHeight
            capsulePlaceable.place(0, rowTop)
            standalonePlaceable.place(width - standalonePlaceable.width, rowTop)
            accessoryPlaceable?.place(
                x = lerp(0, capsuleWidth + spacingPx, f),
                y = lerp(0, rowTop, f),
            )
        }
    }
}

private const val SlotCapsule = "capsule"
private const val SlotStandalone = "standalone"
private const val SlotAccessory = "accessory"
private const val PUCK_BACKDROP_SCALE = 0.50f

fun Modifier.foldAlpha(fold: () -> Float, until: Float = 0.40f): Modifier =
    graphicsLayer { alpha = (1f - fold() / until).coerceIn(0f, 1f) }

/** Collapses label height to 0 as the bar folds so the tab icon stays dead-center vertically. */
fun Modifier.foldHeight(fold: () -> Float, until: Float = 0.40f): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val keep = (1f - fold() / until).coerceIn(0f, 1f)
        val h = (placeable.height * keep).roundToInt()
        layout(placeable.width, h) { placeable.place(0, 0) }
    }

/**
 * Square's FoldingTabs with full-capsule smooth sliding refraction puck,
 * elastic lift & velocity squash-stretch, running at 0.45f resolution for 120fps.
 */
@Composable
fun FoldingTabs(
    fold: () -> Float,
    selectedIndex: Int,
    padding: Dp = 4.dp,
    puckColor: Color,
    backdrop: Backdrop? = null,
    tabCount: Int = 3,
    showPuck: Boolean = true,
    useGlassPuck: Boolean = true,
    reduceAnimation: Boolean = false,
    onTabSelected: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    tabs: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val paddingPx = with(density) { padding.roundToPx() }
    val selected = rememberUpdatedState(selectedIndex)
    val pillShape = remember { RoundedCornerShape(percent = 50) }

    val puck = remember { Animatable(selectedIndex.toFloat()) }
    val lift = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selectedIndex, reduceAnimation) {
        if (!dragging) {
            if (reduceAnimation) {
                lift.snapTo(0f)
                puck.snapTo(selectedIndex.toFloat())
            } else {
                launch {
                    lift.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 700f))
                    lift.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 320f))
                }
                puck.animateTo(
                    selectedIndex.toFloat(),
                    spring(dampingRatio = 0.74f, stiffness = 420f),
                )
            }
        }
    }

    val scope = rememberCoroutineScope()
    val dragScope = rememberUpdatedState(onTabSelected)
    // Attach horizontal drag across the ENTIRE capsule so sliding smoothly glides the glass puck
    val capsuleDrag = if (tabCount > 1) {
        Modifier.pointerInput(tabCount) {
            detectHorizontalDragGestures(
                onDragStart = {
                    if (fold() > 0.35f) return@detectHorizontalDragGestures
                    dragging = true
                    dragVelocity = 0f
                    scope.launch { lift.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 600f)) }
                },
                onDragCancel = {
                    dragging = false
                    dragVelocity = 0f
                    scope.launch {
                        launch { lift.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 340f)) }
                        puck.animateTo(selected.value.toFloat(), spring(dampingRatio = 0.75f, stiffness = 420f))
                    }
                },
                onHorizontalDrag = { _, amount ->
                    if (!dragging) return@detectHorizontalDragGestures
                    val step = (size.width - paddingPx * 2) / tabCount.toFloat()
                    if (step > 0f) {
                        val delta = amount / step
                        dragVelocity = (dragVelocity * 0.6f + delta * 0.4f).coerceIn(-0.4f, 0.4f)
                        scope.launch {
                            // Subtle rubber-band past ends
                            val raw = puck.value + delta
                            val maxIdx = (tabCount - 1).toFloat()
                            val clamped = when {
                                raw < 0f -> raw * 0.35f
                                raw > maxIdx -> maxIdx + (raw - maxIdx) * 0.35f
                                else -> raw
                            }
                            puck.snapTo(clamped.coerceIn(-0.18f, maxIdx + 0.18f))
                        }
                    }
                },
                onDragEnd = {
                    if (!dragging) return@detectHorizontalDragGestures
                    dragging = false
                    dragVelocity = 0f
                    val nearest = puck.value.roundToInt().coerceIn(0, tabCount - 1)
                    scope.launch {
                        launch { lift.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 320f)) }
                        puck.animateTo(
                            nearest.toFloat(),
                            spring(dampingRatio = 0.72f, stiffness = 400f),
                        )
                    }
                    if (nearest != selected.value) dragScope.value(nearest)
                },
            )
        }
    } else {
        Modifier
    }

    Box(modifier.then(capsuleDrag)) {
        if (showPuck) {
            val basePuck = Modifier
                .puckLayout(
                    fold = fold,
                    position = { puck.value },
                    count = tabCount,
                    paddingPx = paddingPx,
                )
                .graphicsLayer {
                    val l = lift.value * (1f - fold()).coerceIn(0f, 1f)
                    val stretch = abs(dragVelocity).coerceAtMost(0.22f)
                    scaleX = 1f + l * 0.08f + stretch * 0.6f
                    scaleY = 1f + l * 0.12f - stretch * 0.25f
                }
            if (backdrop != null && useGlassPuck) {
                Box(
                    basePuck.drawBackdrop(
                        backdrop = backdrop,
                        shape = { pillShape },
                        effects = {
                            val l = lift.value
                            blur((5f.dp.toPx() * (1f - l * 0.35f)).coerceAtLeast(1f))
                            lens(
                                refractionHeight = (10f + l * 4f).dp.toPx(),
                                refractionAmount = (14f + l * 6f).dp.toPx(),
                                chromaticAberration = true,
                            )
                        },
                        highlight = { Highlight(width = 0.85.dp, alpha = (0.65f + lift.value * 0.25f).coerceIn(0f, 1f)) },
                        shadow = { Shadow(radius = 10.dp, alpha = 0.28f + lift.value * 0.2f) },
                        onDrawSurface = {
                            drawRect(
                                puckColor.copy(
                                    alpha = (puckColor.alpha * (1f - lift.value * 0.35f)).coerceIn(0.08f, 0.85f),
                                ),
                            )
                        },
                        backdropScale = PUCK_BACKDROP_SCALE,
                    ),
                )
            } else {
                Box(basePuck.background(puckColor, pillShape))
            }
        }

        Layout(
            modifier = Modifier,
            content = tabs,
        ) { measurables, constraints ->
            val f = fold()
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val inner = (width - paddingPx * 2).coerceAtLeast(1)
            val count = measurables.size
            val open = if (count > 0) inner / count else inner
            val chosen = selected.value.coerceIn(0, (count - 1).coerceAtLeast(0))

            val widths = IntArray(count) { index ->
                lerp(open, if (index == chosen) inner else 0, f)
            }
            val placeables = measurables.mapIndexed { index, measurable ->
                measurable.measure(
                    Constraints.fixed(
                        widths[index].coerceAtLeast(1),
                        (height - paddingPx * 2).coerceAtLeast(1),
                    ),
                )
            }

            layout(width, height) {
                var x = paddingPx
                placeables.forEachIndexed { index, placeable ->
                    if (widths[index] > 0) {
                        placeable.place(x, paddingPx)
                    }
                    x += widths[index]
                }
            }
        }
    }
}

private fun Modifier.puckLayout(
    fold: () -> Float,
    position: () -> Float,
    count: Int,
    paddingPx: Int,
): Modifier = layout { measurable, constraints ->
    val f = fold()
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val inner = (width - paddingPx * 2).coerceAtLeast(1)
    val open = if (count > 0) inner / count else inner
    val puckWidth = lerp(open, inner, f)
    val placeable = measurable.measure(
        Constraints.fixed(
            puckWidth.coerceAtLeast(1),
            (height - paddingPx * 2).coerceAtLeast(1),
        ),
    )
    layout(width, height) {
        val x = paddingPx + lerp((position() * open).roundToInt(), 0, f)
        placeable.place(x, paddingPx)
    }
}
