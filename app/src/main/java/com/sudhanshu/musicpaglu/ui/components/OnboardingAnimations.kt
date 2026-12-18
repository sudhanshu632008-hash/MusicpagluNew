package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.QuickTheme
import com.sudhanshu.musicpaglu.data.settings.QuickThemes
import com.sudhanshu.musicpaglu.ui.screens.activeQuickTheme
import com.sudhanshu.musicpaglu.ui.theme.AccentRed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Direction for [SwipeGestureOverlay]'s animated touch dot and motion trail. */
internal enum class SwipeDirection { RIGHT, LEFT_AND_RIGHT, UP }

/**
 * Floating animated touch-dot, gradient motion trail, and frosted instruction pill
 * rendered over the real UI area being demonstrated (Dial, MiniPlayer, or For You).
 */
@Composable
internal fun SwipeGestureOverlay(
    bounds: Rect,
    direction: SwipeDirection,
    instruction: String,
    accent: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "swipeGesture")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (direction == SwipeDirection.LEFT_AND_RIGHT) 1800 else 1550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "swipePhase",
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (!reduceMotion) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = bounds.center.x
                val cy = bounds.center.y
                val spanX = (bounds.width * 0.34f).coerceIn(72.dp.toPx(), 150.dp.toPx())
                val spanY = (bounds.height * 0.36f).coerceIn(46.dp.toPx(), 110.dp.toPx())

                val (start, end, alpha) = when (direction) {
                    SwipeDirection.RIGHT -> {
                        val p = (phase / 0.72f).coerceIn(0f, 1f)
                        val fade = when {
                            phase < 0.12f -> phase / 0.12f
                            phase > 0.78f -> ((1f - phase) / 0.22f).coerceIn(0f, 1f)
                            else -> 1f
                        }
                        val x0 = cx - spanX * 0.55f
                        val x1 = x0 + spanX * p
                        Triple(Offset(x0, cy), Offset(x1, cy), fade)
                    }
                    SwipeDirection.LEFT_AND_RIGHT -> {
                        val wave = sin(phase * 2f * PI.toFloat())
                        val x0 = cx
                        val x1 = cx + wave * spanX * 0.55f
                        Triple(Offset(x0, cy), Offset(x1, cy), 0.92f)
                    }
                    SwipeDirection.UP -> {
                        val p = (phase / 0.72f).coerceIn(0f, 1f)
                        val fade = when {
                            phase < 0.12f -> phase / 0.12f
                            phase > 0.78f -> ((1f - phase) / 0.22f).coerceIn(0f, 1f)
                            else -> 1f
                        }
                        val y0 = cy + spanY * 0.45f
                        val y1 = y0 - spanY * p
                        Triple(Offset(cx, y0), Offset(cx, y1), fade)
                    }
                }

                // Glowing trail behind the moving touch indicator.
                if ((end - start).getDistance() > 2f) {
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(accent.copy(alpha = 0f), accent.copy(alpha = 0.78f * alpha)),
                            start = start,
                            end = end,
                        ),
                        start = start,
                        end = end,
                        strokeWidth = 7.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Outer soft halo + solid white core touch dot.
                drawCircle(
                    color = accent.copy(alpha = 0.32f * alpha),
                    radius = 22.dp.toPx(),
                    center = end,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.95f * alpha),
                    radius = 10.dp.toPx(),
                    center = end,
                )
                drawCircle(
                    color = accent.copy(alpha = 0.9f * alpha),
                    radius = 10.dp.toPx(),
                    center = end,
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            }
        }

        // Crisp floating pill instruction anchored directly alongside the gesture.
        val icon: ImageVector = when (direction) {
            SwipeDirection.RIGHT -> Icons.Rounded.SwipeRight
            SwipeDirection.LEFT_AND_RIGHT -> Icons.Rounded.SwipeLeft
            SwipeDirection.UP -> Icons.Rounded.SwipeUp
        }
        val pillY = when (direction) {
            SwipeDirection.UP -> (bounds.top - 52f).coerceAtLeast(96f)
            else -> (bounds.top + 14f).coerceAtLeast(96f)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, pillY.roundToInt()) }
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.78f))
                .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = instruction,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.W600),
                color = Color.White,
            )
        }
    }
}

/**
 * Animated long-press + pin badge + drag-to-reorder visual overlay rendered
 * directly over two tiles of the real Speed Dial grid on Step 2.
 */
@Composable
internal fun PinAndDragOverlay(
    dialBounds: Rect,
    instruction: String,
    accent: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "pinDragDemo")
    // 0.00..0.28: press & hold with ring fill
    // 0.28..0.44: pin badge pops in & tile lifts
    // 0.44..0.78: tile glides across to slot 2
    // 0.78..1.00: settles & fades before looping
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2900, easing = LinearEasing), RepeatMode.Restart),
        label = "pinDragPhase",
    )

    val holdProgress = (t / 0.28f).coerceIn(0f, 1f)
    val pinScale = when {
        t < 0.26f -> 0f
        t < 0.38f -> ((t - 0.26f) / 0.12f).coerceIn(0f, 1f)
        t < 0.86f -> 1f
        else -> ((1f - t) / 0.14f).coerceIn(0f, 1f)
    }
    val dragProgress = if (reduceMotion) 0f else ((t - 0.42f) / 0.34f).coerceIn(0f, 1f).let {
        FastOutSlowInEasing.transform(it)
    }
    val liftScale = if (reduceMotion) 1f else when {
        t in 0.26f..0.80f -> 1.09f
        else -> 1f
    }
    val alpha = when {
        t < 0.08f -> t / 0.08f
        t > 0.88f -> ((1f - t) / 0.12f).coerceIn(0f, 1f)
        else -> 1f
    }

    Box(modifier = modifier.fillMaxSize()) {
        val tileSizePx = (dialBounds.width / 3.35f).coerceIn(72f, 140f)
        val gapPx = tileSizePx * 0.14f
        val tile1Left = dialBounds.left + (dialBounds.width - (tileSizePx * 3 + gapPx * 2)) / 2f
        val tileTop = dialBounds.top + 14f
        val tile2Left = tile1Left + tileSizePx + gapPx
        val currentLeft = tile1Left + (tile2Left - tile1Left) * dragProgress

        Canvas(Modifier.fillMaxSize()) {
            val radius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
            // Dashed drop-target outline on slot 2 while dragging.
            if (dragProgress > 0.02f) {
                drawRoundRect(
                    color = accent.copy(alpha = 0.72f * dragProgress * alpha),
                    topLeft = Offset(tile2Left, tileTop),
                    size = Size(tileSizePx, tileSizePx),
                    cornerRadius = radius,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                    ),
                )
            }

            // Lifted ghost highlight frame around the tile being pinned & dragged.
            val cx = currentLeft + tileSizePx / 2f
            val cy = tileTop + tileSizePx / 2f
            withTransform({
                scale(liftScale, liftScale, pivot = Offset(cx, cy))
            }) {
                drawRoundRect(
                    color = accent.copy(alpha = 0.22f * alpha),
                    topLeft = Offset(currentLeft, tileTop),
                    size = Size(tileSizePx, tileSizePx),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.95f * alpha),
                    topLeft = Offset(currentLeft, tileTop),
                    size = Size(tileSizePx, tileSizePx),
                    cornerRadius = radius,
                    style = Stroke(width = 3.dp.toPx()),
                )
            }

            // Hold-progress ring & touch dot at center of moving tile.
            val touchCenter = Offset(cx, cy)
            if (t < 0.34f) {
                drawArc(
                    color = Color.White.copy(alpha = 0.95f * alpha),
                    startAngle = -90f,
                    sweepAngle = 360f * holdProgress,
                    useCenter = false,
                    topLeft = Offset(touchCenter.x - 20.dp.toPx(), touchCenter.y - 20.dp.toPx()),
                    size = Size(40.dp.toPx(), 40.dp.toPx()),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            drawCircle(
                color = Color.White.copy(alpha = 0.92f * alpha),
                radius = 9.dp.toPx(),
                center = touchCenter,
            )
            drawCircle(
                color = accent.copy(alpha = 0.95f * alpha),
                radius = 9.dp.toPx(),
                center = touchCenter,
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        // Animated pin badge popping into the top-right corner of the lifted tile.
        if (pinScale > 0.01f) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (currentLeft + tileSizePx - 30f).roundToInt(),
                            (tileTop - 8f).roundToInt(),
                        )
                    }
                    .size(28.dp)
                    .graphicsLayer {
                        scaleX = pinScale
                        scaleY = pinScale
                        this.alpha = pinScale
                    }
                    .clip(CircleShape)
                    .background(accent),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Instruction pill tucked right below the animated tile row.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, (tileTop + tileSizePx + 18f).roundToInt()) }
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.78f))
                .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = instruction,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.W600),
                color = Color.White,
            )
        }
    }
}

/**
 * Animated press-and-hold radial progress ring + pulsing touch cue centered over
 * [anchor] (used before opening `⋯` menu, tapping mood chips, opening the nav bar
 * FAB menu, and long-pressing the Play button for Audio Settings).
 */
@Composable
internal fun HoldGestureOverlay(
    anchor: Rect,
    instruction: String,
    accent: Color,
    holdFillProgress: Float,
    pillAbove: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val center = anchor.center
            val baseRadius = (maxOf(anchor.width, anchor.height) / 2f + 10.dp.toPx()).coerceIn(22.dp.toPx(), 42.dp.toPx())
            drawCircle(
                color = accent.copy(alpha = 0.24f),
                radius = baseRadius * (1f + 0.14f * holdFillProgress),
                center = center,
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * holdFillProgress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(center.x - baseRadius, center.y - baseRadius),
                size = Size(baseRadius * 2f, baseRadius * 2f),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = 7.dp.toPx(),
                center = center,
            )
        }

        val pillY = if (pillAbove) {
            (anchor.top - 58f).coerceAtLeast(72f)
        } else {
            anchor.bottom + 18f
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, pillY.roundToInt()) }
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.80f))
                .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.TouchApp,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = instruction,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.W600),
                color = Color.White,
            )
        }
    }
}

/**
 * Interactive 3-card Quick Theme chooser for Step 1 (`Default`, `Apple`, `Google`).
 * Selecting any card calls [QuickThemes.select] immediately so the real app behind
 * the onboarding card transforms live.
 */
@Composable
internal fun OnboardingQuickThemePicker(
    contentColor: Color,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val active = activeQuickTheme()
    val themes = listOf(
        QuickThemeCardSpec(
            theme = QuickTheme.DEFAULT,
            label = stringResource(R.string.player_theme_default),
            tag = stringResource(R.string.onboarding_theme_default_tag),
            surface = Color(0xFF1A1E2B),
            cardAccent = Color(0xFFFA2D48),
            tileRadius = 8.dp,
            pillRadius = 10.dp,
        ),
        QuickThemeCardSpec(
            theme = QuickTheme.APPLE,
            label = stringResource(R.string.quick_theme_apple),
            tag = stringResource(R.string.onboarding_theme_apple_tag),
            surface = Color(0xFF141417),
            cardAccent = Color(0xFFFF375F),
            tileRadius = 9.dp,
            pillRadius = 50.dp,
        ),
        QuickThemeCardSpec(
            theme = QuickTheme.GOOGLE,
            label = stringResource(R.string.quick_theme_google),
            tag = stringResource(R.string.onboarding_theme_google_tag),
            surface = Color(0xFF1E2923),
            cardAccent = Color(0xFF6DD58C),
            tileRadius = 11.dp,
            pillRadius = 50.dp,
        ),
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        for (spec in themes) {
            val selected = active == spec.theme
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.03f else 1f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                label = "quickThemeScale_${spec.theme.name}",
            )
            val borderColor = if (selected) accent else contentColor.copy(alpha = 0.16f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (selected) accent.copy(alpha = 0.16f) else contentColor.copy(alpha = 0.06f),
                    )
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable {
                        // A preview only draws the theme; a real first run keeps it.
                        if (com.sudhanshu.musicpaglu.ui.screens.OnboardingCue.preview) {
                            OnboardingPreviewLook.show(spec.theme)
                        } else {
                            QuickThemes.select(spec.theme)
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            ) {
                // Stylized miniature Dial preview swatch.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(spec.surface)
                        .padding(7.dp),
                ) {
                    // Mini 3-tile row at top.
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        repeat(3) { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(spec.tileRadius))
                                    .background(
                                        if (idx == 0) spec.cardAccent.copy(alpha = 0.85f)
                                        else Color.White.copy(alpha = 0.16f),
                                    ),
                            )
                        }
                    }
                    // Mini player + nav bar pill at foot.
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(spec.pillRadius))
                            .background(Color.White.copy(alpha = if (spec.theme == QuickTheme.APPLE) 0.24f else 0.14f))
                            .border(
                                0.75.dp,
                                if (spec.theme == QuickTheme.APPLE) Color.White.copy(alpha = 0.45f)
                                else spec.cardAccent.copy(alpha = 0.45f),
                                RoundedCornerShape(spec.pillRadius),
                            ),
                    )
                    if (selected) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(accent),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = spec.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.W600),
                    color = contentColor,
                    maxLines = 1,
                )
                Text(
                    text = spec.tag,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = contentColor.copy(alpha = 0.62f),
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private data class QuickThemeCardSpec(
    val theme: QuickTheme,
    val label: String,
    val tag: String,
    val surface: Color,
    val cardAccent: Color,
    val tileRadius: androidx.compose.ui.unit.Dp,
    val pillRadius: androidx.compose.ui.unit.Dp,
)

// ---- Confetti Physics Engine (Step 7: bursts directly out of the Dial logo) ----

internal enum class ConfettiShape { SQUARE, RIBBON, CIRCLE }

/** Pure physics parameters for one confetti particle bursting out of the 3×4 Dial logo. */
internal data class ConfettiParticle(
    val angleRad: Float,
    val speedPxPerSec: Float,
    val sizeDp: Float,
    val spinDegPerSec: Float,
    val initialRotationDeg: Float,
    val colorArgb: Long,
    val shape: ConfettiShape,
    val lifetimeSec: Float,
    val delaySec: Float,
)

/** Computed frame state for one confetti particle at [elapsedSec]. */
internal data class ConfettiFrame(
    val x: Float,
    val y: Float,
    val rotationDeg: Float,
    val flipScaleX: Float,
    val alpha: Float,
)

private val CONFETTI_PALETTE = longArrayOf(
    0xFFFA2D48, // Dial red
    0xFFFFB300, // Warm gold
    0xFF29B6F6, // Sky cyan
    0xFF66BB6A, // Fresh green
    0xFFAB47BC, // Vivid violet
    0xFFFF7043, // Coral orange
    0xFFFFFFFF, // Crisp white
)

/**
 * Generates [count] radial burst confetti particles with a subtle two-wave
 * stagger so confetti erupts right out of the 3×4 Dial logo center.
 * Pure Kotlin for deterministic JVM unit tests.
 */
internal fun generateConfettiParticles(
    count: Int = 84,
    accentArgb: Long = AccentRed.value.toLong(),
    seed: Int = 42,
): List<ConfettiParticle> {
    val rng = Random(seed)
    val palette = LongArray(CONFETTI_PALETTE.size + 1) { idx ->
        if (idx == 0) accentArgb else CONFETTI_PALETTE[idx - 1]
    }
    return List(count) { i ->
        // Full 360° burst with slight upward bias so particles fountain dramatically.
        val angle = rng.nextFloat() * (2f * PI.toFloat())
        val upwardBias = if (sin(angle) < 0f) 1.28f else 0.92f
        val speed = (360f + rng.nextFloat() * 580f) * upwardBias
        val waveDelay = if (i < count * 2 / 3) rng.nextFloat() * 0.08f else 0.16f + rng.nextFloat() * 0.14f
        ConfettiParticle(
            angleRad = angle,
            speedPxPerSec = speed,
            sizeDp = 5.5f + rng.nextFloat() * 5.5f,
            spinDegPerSec = (if (rng.nextBoolean()) 1f else -1f) * (160f + rng.nextFloat() * 340f),
            initialRotationDeg = rng.nextFloat() * 360f,
            colorArgb = palette[i % palette.size],
            shape = ConfettiShape.entries[i % ConfettiShape.entries.size],
            lifetimeSec = 2.0f + rng.nextFloat() * 1.1f,
            delaySec = waveDelay,
        )
    }
}

/**
 * Evaluates a particle's screen position, tumble rotation, and fade alpha at
 * [elapsedSec] after launch from ([originX], [originY]). Pure Kotlin, JVM-testable.
 */
internal fun confettiFrameAt(
    particle: ConfettiParticle,
    elapsedSec: Float,
    originX: Float,
    originY: Float,
    gravityPxPerSec2: Float = 860f,
    drag: Float = 1.65f,
): ConfettiFrame? {
    val t = elapsedSec - particle.delaySec
    if (t <= 0f || t >= particle.lifetimeSec) return null

    // Exponential air drag: ∫ e^(-drag·s) ds = (1 - e^(-drag·t)) / drag
    val travelFactor = (1f - exp(-drag * t)) / drag
    val vx = cos(particle.angleRad) * particle.speedPxPerSec
    val vy = sin(particle.angleRad) * particle.speedPxPerSec

    val x = originX + vx * travelFactor
    val y = originY + vy * travelFactor + 0.5f * gravityPxPerSec2 * t * t
    val rot = particle.initialRotationDeg + particle.spinDegPerSec * t
    val flip = cos(t * 7.5f + particle.initialRotationDeg * 0.05f).coerceIn(-1f, 1f)
    val lifeFraction = t / particle.lifetimeSec
    val alpha = when {
        lifeFraction < 0.06f -> lifeFraction / 0.06f
        lifeFraction > 0.72f -> ((1f - lifeFraction) / 0.28f).coerceIn(0f, 1f)
        else -> 1f
    }
    return ConfettiFrame(x = x, y = y, rotationDeg = rot, flipScaleX = flip, alpha = alpha)
}

/**
 * Full-screen confetti cannon canvas bursting directly out of [origin].
 * Increment [burstTrigger] to fire another celebration wave (e.g. tapping the logo).
 */
@Composable
internal fun DialConfettiOverlay(
    origin: Offset,
    accent: Color,
    burstTrigger: Int,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    if (reduceMotion || origin == Offset.Unspecified) return
    val accentArgb = remember(accent) {
        val a = (accent.alpha * 255f).roundToInt().coerceIn(0, 255).toLong()
        val r = (accent.red * 255f).roundToInt().coerceIn(0, 255).toLong()
        val g = (accent.green * 255f).roundToInt().coerceIn(0, 255).toLong()
        val b = (accent.blue * 255f).roundToInt().coerceIn(0, 255).toLong()
        (a shl 24) or (r shl 16) or (g shl 8) or b
    }
    val particles = remember(burstTrigger, accentArgb) {
        generateConfettiParticles(count = 88, accentArgb = accentArgb, seed = 42 + burstTrigger * 17)
    }
    var elapsedSec by remember(burstTrigger) { mutableFloatStateOf(0f) }

    LaunchedEffect(burstTrigger) {
        elapsedSec = 0f
        val startNanos = withFrameNanos { it }
        while (elapsedSec < 3.4f) {
            val now = withFrameNanos { it }
            elapsedSec = (now - startNanos) / 1_000_000_000f
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = elapsedSec
        if (t <= 0f || t >= 3.4f) return@Canvas
        for (p in particles) {
            val frame = confettiFrameAt(p, t, origin.x, origin.y) ?: continue
            val px = p.sizeDp.dp.toPx()
            val color = Color(p.colorArgb).copy(alpha = frame.alpha)
            withTransform({
                translate(frame.x, frame.y)
                rotate(frame.rotationDeg, pivot = Offset.Zero)
                scale(scaleX = frame.flipScaleX.let { if (it in -0.25f..0.25f) 0.25f else it }, scaleY = 1f, pivot = Offset.Zero)
            }) {
                when (p.shape) {
                    ConfettiShape.SQUARE -> drawRoundRect(
                        color = color,
                        topLeft = Offset(-px / 2f, -px / 2f),
                        size = Size(px, px),
                        cornerRadius = CornerRadius(px * 0.22f, px * 0.22f),
                    )
                    ConfettiShape.RIBBON -> drawRoundRect(
                        color = color,
                        topLeft = Offset(-px * 0.68f, -px * 0.28f),
                        size = Size(px * 1.36f, px * 0.56f),
                        cornerRadius = CornerRadius(px * 0.2f, px * 0.2f),
                    )
                    ConfettiShape.CIRCLE -> drawCircle(
                        color = color,
                        radius = px * 0.42f,
                        center = Offset.Zero,
                    )
                }
            }
        }
    }
}
