package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

internal const val THUMB_UP_ANIMATION_MS = 920
internal const val THUMB_DOWN_ANIMATION_MS = 640
internal const val THUMB_UNFILL_MS = 210

private const val THUMB_GRID = 24f
private const val THUMB_STROKE = 1.85f

private val SnapOutEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val SoftSettleEasing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

/**
 * Drives the fill, rock/dip, confetti, or smooth unfill animation for one
 * [ThumbUpIcon] or [ThumbDownIcon].
 *
 * Triggered explicitly from the button's tap handler ([onToggle]) rather than
 * from reactive state changes, so tracks that arrive already liked/disliked,
 * late-loading states, or skips never fire the animation spuriously.
 */
@Stable
class ThumbAnimation internal constructor(
    private val scope: CoroutineScope,
    private val durationMs: Int,
) {
    /** `0f -> 1f` while an activate animation is running; `1f` at rest. */
    internal val activateProgress = Animatable(1f)

    /** `0f -> 1f` while a smooth unfill is running; `1f` at rest. */
    internal val unfillProgress = Animatable(1f)

    private var job: Job? = null

    /** True while the celebratory/weighted activate animation is playing. */
    val isActivating: Boolean get() = activateProgress.value < 1f

    /** True while the smooth unfill transition is playing. */
    val isUnfilling: Boolean get() = unfillProgress.value < 1f

    /**
     * Call from the control's click handler with the state it had *before* the
     * tap. Activating runs the full fill + motion (+ confetti for thumbs up);
     * deactivating plays a brief smooth unfill.
     */
    fun onToggle(wasActive: Boolean, reduceAnimation: Boolean = false) {
        job?.cancel()
        job = scope.launch {
            if (reduceAnimation) {
                activateProgress.snapTo(1f)
                unfillProgress.snapTo(1f)
                return@launch
            }
            if (wasActive) {
                activateProgress.snapTo(1f)
                unfillProgress.snapTo(0f)
                unfillProgress.animateTo(1f, tween(THUMB_UNFILL_MS, easing = LinearEasing))
            } else {
                unfillProgress.snapTo(1f)
                activateProgress.snapTo(0f)
                activateProgress.animateTo(1f, tween(durationMs, easing = LinearEasing))
            }
        }
    }

    /** Stops any running animation immediately (e.g., when the opposing thumb is tapped). */
    fun cancel() {
        job?.cancel()
        job = scope.launch {
            activateProgress.snapTo(1f)
            unfillProgress.snapTo(1f)
        }
    }
}

@Composable
fun rememberThumbUpAnimation(): ThumbAnimation {
    val scope = rememberCoroutineScope()
    return remember(scope) { ThumbAnimation(scope, THUMB_UP_ANIMATION_MS) }
}

@Composable
fun rememberThumbDownAnimation(): ThumbAnimation {
    val scope = rememberCoroutineScope()
    return remember(scope) { ThumbAnimation(scope, THUMB_DOWN_ANIMATION_MS) }
}

// ── Pure motion curves (unit-tested in RatingThumbTest) ────────────────────

/** Bottom-to-top ink fill fraction (`0f..1f`) during the thumbs-up activation. */
internal fun thumbUpFill(p: Float): Float = when {
    p >= 1f -> 1f
    p <= 0.08f -> 0f
    p < 0.36f -> FastOutSlowInEasing.transform(segment(p, 0.08f, 0.36f))
    else -> 1f
}

/**
 * Wrist rotation in degrees for thumbs up (pivoted around the left cuff base):
 * brief forward wind-up (`+14°`), snappy backward rock (`-24°`), then a damped
 * settle (`+6° -> -2° -> 0°`). Negative angles rotate counter-clockwise,
 * rocking the upright thumb backwards toward the wrist.
 */
internal fun thumbUpRotation(p: Float): Float = when {
    p <= 0f || p >= 0.84f -> 0f
    p < 0.14f -> 14f * FastOutSlowInEasing.transform(segment(p, 0f, 0.14f))
    p < 0.38f -> 14f - 38f * SnapOutEasing.transform(segment(p, 0.14f, 0.38f))
    p < 0.56f -> -24f + 30f * SoftSettleEasing.transform(segment(p, 0.38f, 0.56f))
    p < 0.70f -> 6f - 8f * SoftSettleEasing.transform(segment(p, 0.56f, 0.70f))
    else -> -2f + 2f * FastOutSlowInEasing.transform(segment(p, 0.70f, 0.84f))
}

/** Squash-pop-settle scale for thumbs up (`1.0 -> 0.86 -> 1.24 -> 0.96 -> 1.0`). */
internal fun thumbUpScale(p: Float): Float = when {
    p <= 0f || p >= 0.72f -> 1f
    p < 0.14f -> 1f - 0.14f * FastOutSlowInEasing.transform(segment(p, 0f, 0.14f))
    p < 0.36f -> 0.86f + 0.38f * SnapOutEasing.transform(segment(p, 0.14f, 0.36f))
    p < 0.54f -> 1.24f - 0.28f * SoftSettleEasing.transform(segment(p, 0.36f, 0.54f))
    else -> 0.96f + 0.04f * FastOutSlowInEasing.transform(segment(p, 0.54f, 0.72f))
}

/** Vertical translation as a fraction of icon size (negative lifts upward). */
internal fun thumbUpLiftFraction(p: Float): Float = when {
    p <= 0f || p >= 0.66f -> 0f
    p < 0.14f -> 0.06f * FastOutSlowInEasing.transform(segment(p, 0f, 0.14f))
    p < 0.38f -> 0.06f - 0.20f * SnapOutEasing.transform(segment(p, 0.14f, 0.38f))
    else -> -0.14f * (1f - SoftSettleEasing.transform(segment(p, 0.38f, 0.66f)))
}

/** Top-to-bottom ink fill fraction (`0f..1f`) during the thumbs-down activation. */
internal fun thumbDownFill(p: Float): Float = when {
    p >= 1f -> 1f
    p <= 0.08f -> 0f
    p < 0.38f -> FastOutSlowInEasing.transform(segment(p, 0.08f, 0.38f))
    else -> 1f
}

/**
 * Wrist rotation in degrees for thumbs down (pivoted around the right cuff top):
 * brief upward cock (`+10°`), weighted downward plunge (`-20°`), gentle
 * recovery (`+4° -> 0°`). Because the cuff is on the right, negative
 * (counter-clockwise) rotation drives the left hand & thumb firmly downward.
 */
internal fun thumbDownRotation(p: Float): Float = when {
    p <= 0f || p >= 0.84f -> 0f
    p < 0.14f -> 10f * FastOutSlowInEasing.transform(segment(p, 0f, 0.14f))
    p < 0.38f -> 10f - 30f * SnapOutEasing.transform(segment(p, 0.14f, 0.38f))
    p < 0.62f -> -20f + 24f * SoftSettleEasing.transform(segment(p, 0.38f, 0.62f))
    else -> 4f * (1f - FastOutSlowInEasing.transform(segment(p, 0.62f, 0.84f)))
}

/** Weighted scale pulse for thumbs down (`1.0 -> 0.92 -> 1.12 -> 0.94 -> 1.0`). */
internal fun thumbDownScale(p: Float): Float = when {
    p <= 0f || p >= 0.76f -> 1f
    p < 0.14f -> 1f - 0.08f * FastOutSlowInEasing.transform(segment(p, 0f, 0.14f))
    p < 0.34f -> 0.92f + 0.20f * SnapOutEasing.transform(segment(p, 0.14f, 0.34f))
    p < 0.50f -> 1.12f - 0.18f * SoftSettleEasing.transform(segment(p, 0.34f, 0.50f))
    else -> 0.94f + 0.06f * FastOutSlowInEasing.transform(segment(p, 0.50f, 0.76f))
}

/** Vertical translation as a fraction of icon size (positive drops downward). */
internal fun thumbDownDropFraction(p: Float): Float = when {
    p <= 0f || p >= 0.74f -> 0f
    p < 0.14f -> -0.07f * FastOutSlowInEasing.transform(segment(p, 0f, 0.14f))
    p < 0.38f -> -0.07f + 0.21f * SnapOutEasing.transform(segment(p, 0.14f, 0.38f))
    else -> 0.14f * (1f - SoftSettleEasing.transform(segment(p, 0.38f, 0.74f)))
}

/** Restrained horizontal disapproving micro-shake after the downward stamp. */
internal fun thumbDownShakeFraction(p: Float): Float {
    if (p <= 0.34f || p >= 0.84f) return 0f
    val t = segment(p, 0.34f, 0.84f)
    val damping = (1f - t).pow(1.6f)
    return sin(t * 2.5f * PI.toFloat()) * damping * 0.09f
}

/** Remaining fill (`1f -> 0f`) during a smooth unfill tap. */
internal fun thumbUnfillAmount(u: Float): Float = when {
    u <= 0f -> 1f
    u >= 1f -> 0f
    else -> 1f - FastOutSlowInEasing.transform(u)
}

/** Gentle release tilt during a smooth unfill (`0 -> peak -> 0`). */
internal fun thumbUnfillTilt(u: Float, peakDegrees: Float): Float {
    if (u <= 0f || u >= 1f) return 0f
    return sin(u * PI.toFloat()) * peakDegrees
}

/** Gentle breath scale during a smooth unfill (`1.0 -> 0.92 -> 1.0`). */
internal fun thumbUnfillScale(u: Float): Float {
    if (u <= 0f || u >= 1f) return 1f
    return 1f - 0.08f * sin(u * PI.toFloat())
}

// ── Precomputed confetti descriptors (zero per-frame allocations) ──────────

private enum class ConfettiKind { RIBBON, DOT, SPARKLE }

private data class ConfettiPiece(
    val angleDeg: Float,
    val reach: Float,
    val color: Color,
    val kind: ConfettiKind,
    val sizeScale: Float,
    val spinDeg: Float,
    val delay: Float,
    val gravity: Float,
    val flutterCycles: Float,
)

private val ConfettiCoral = Color(0xFFFF3B5C)
private val ConfettiGold = Color(0xFFFFCC00)
private val ConfettiMint = Color(0xFF34D399)
private val ConfettiSky = Color(0xFF38BDF8)
private val ConfettiViolet = Color(0xFFA78BFA)
private val ConfettiTangerine = Color(0xFFFF8A3D)
private val ConfettiRing = Color(0xFFFFD644)

/**
 * 12 hand-tuned confetti pieces fanning out from the thumb with an upward,
 * rightward celebratory bias and subtle natural gravity + 3D ribbon flutter.
 */
private val CONFETTI_PIECES: List<ConfettiPiece> = listOf(
    ConfettiPiece(-118f, 1.48f, ConfettiCoral, ConfettiKind.RIBBON, 1.10f, -260f, 0.00f, 0.30f, 2.2f),
    ConfettiPiece(-86f, 1.62f, ConfettiGold, ConfettiKind.SPARKLE, 1.15f, 140f, 0.01f, 0.24f, 1.0f),
    ConfettiPiece(-56f, 1.54f, ConfettiSky, ConfettiKind.RIBBON, 1.05f, 310f, 0.00f, 0.28f, 2.6f),
    ConfettiPiece(-26f, 1.38f, ConfettiMint, ConfettiKind.DOT, 1.00f, 0f, 0.03f, 0.34f, 1.0f),
    ConfettiPiece(6f, 1.32f, ConfettiViolet, ConfettiKind.RIBBON, 0.95f, 240f, 0.02f, 0.36f, 2.0f),
    ConfettiPiece(42f, 1.16f, ConfettiTangerine, ConfettiKind.SPARKLE, 0.90f, -150f, 0.05f, 0.26f, 1.0f),
    ConfettiPiece(-146f, 1.30f, ConfettiMint, ConfettiKind.DOT, 0.95f, 0f, 0.04f, 0.32f, 1.0f),
    ConfettiPiece(-172f, 1.12f, ConfettiViolet, ConfettiKind.RIBBON, 0.88f, -220f, 0.06f, 0.30f, 1.8f),
    ConfettiPiece(-102f, 1.18f, ConfettiTangerine, ConfettiKind.DOT, 0.85f, 0f, 0.05f, 0.22f, 1.0f),
    ConfettiPiece(-40f, 1.20f, ConfettiCoral, ConfettiKind.SPARKLE, 0.95f, 180f, 0.04f, 0.22f, 1.0f),
    ConfettiPiece(-70f, 1.32f, ConfettiViolet, ConfettiKind.RIBBON, 0.92f, -300f, 0.03f, 0.26f, 2.4f),
    ConfettiPiece(145f, 1.06f, ConfettiSky, ConfettiKind.DOT, 0.82f, 0f, 0.06f, 0.24f, 1.0f),
)

private val IMPACT_TICK_ANGLES_DEG = floatArrayOf(58f, 96f, 134f)
private val IMPACT_TICK_REACH = floatArrayOf(0.56f, 0.64f, 0.54f)

// ── Burst draw helpers & unclipped overlay modifiers ───────────────────────

/**
 * Draws the colorful confetti pop and subtle impact ring around [origin]
 * (in the current [DrawScope]'s pixel coordinates). Zero allocations per frame
 * when passed a remembered [sparklePath].
 */
internal fun DrawScope.drawThumbUpConfetti(
    p: Float,
    origin: Offset,
    iconSizePx: Float,
    sparklePath: Path,
) {
    if (p <= 0.18f || p >= 0.95f || iconSizePx <= 0f) return

    // Brief subtle golden pop ring right as the thumb snaps backwards.
    if (p < 0.48f) {
        val rt = FastOutSlowInEasing.transform(segment(p, 0.18f, 0.48f))
        val ringAlpha = (1f - rt) * 0.42f
        if (ringAlpha > 0.01f) {
            drawCircle(
                color = ConfettiRing.copy(alpha = ringAlpha),
                radius = iconSizePx * (0.28f + 0.62f * rt),
                center = origin,
                style = Stroke(width = (iconSizePx * 0.09f * (1f - rt * 0.7f)).coerceAtLeast(1f)),
            )
        }
    }

    val t = segment(p, 0.22f, 0.94f)
    if (t <= 0f || t >= 1f) return

    val burstCenter = Offset(origin.x + iconSizePx * 0.08f, origin.y - iconSizePx * 0.10f)
    for (i in CONFETTI_PIECES.indices) {
        val piece = CONFETTI_PIECES[i]
        val lt = segment(t, piece.delay, 1f)
        if (lt <= 0f || lt >= 1f) continue

        // Cubic ease-out pop with a gentle downward gravity arc.
        val inv = 1f - lt
        val travel = 1f - inv * inv * inv
        val rad = piece.angleDeg * (PI / 180f).toFloat()
        val dist = iconSizePx * piece.reach * travel
        val x = burstCenter.x + cos(rad) * dist
        val y = burstCenter.y + sin(rad) * dist + iconSizePx * piece.gravity * lt * lt

        val popScale = when {
            lt < 0.14f -> 0.25f + 0.75f * FastOutSlowInEasing.transform(lt / 0.14f)
            lt < 0.58f -> 1f
            else -> 1f - 0.55f * ((lt - 0.58f) / 0.42f)
        }
        val alpha = when {
            lt < 0.08f -> lt / 0.08f
            lt < 0.58f -> 1f
            else -> 1f - (lt - 0.58f) / 0.42f
        }.coerceIn(0f, 1f)
        if (alpha <= 0.01f) continue

        val drawColor = piece.color.copy(alpha = alpha)
        val pieceSize = iconSizePx * piece.sizeScale * popScale
        val pos = Offset(x, y)

        when (piece.kind) {
            ConfettiKind.DOT -> {
                drawCircle(
                    color = drawColor,
                    radius = (pieceSize * 0.085f).coerceAtLeast(1f),
                    center = pos,
                )
            }
            ConfettiKind.RIBBON -> {
                val w = (pieceSize * 0.24f).coerceAtLeast(1.5f)
                val h = (pieceSize * 0.11f).coerceAtLeast(1f)
                val flutter = 0.42f + 0.58f * abs(cos(lt * piece.flutterCycles * PI.toFloat()))
                val rot = piece.angleDeg + 90f + piece.spinDeg * lt
                rotate(degrees = rot, pivot = pos) {
                    scale(scaleX = 1f, scaleY = flutter, pivot = pos) {
                        drawRoundRect(
                            color = drawColor,
                            topLeft = Offset(pos.x - w / 2f, pos.y - h / 2f),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(h * 0.35f, h * 0.35f),
                        )
                    }
                }
            }
            ConfettiKind.SPARKLE -> {
                val r = (pieceSize * 0.135f).coerceAtLeast(1.5f)
                val inner = r * 0.36f
                sparklePath.reset()
                sparklePath.moveTo(pos.x, pos.y - r)
                sparklePath.lineTo(pos.x + inner, pos.y - inner)
                sparklePath.lineTo(pos.x + r, pos.y)
                sparklePath.lineTo(pos.x + inner, pos.y + inner)
                sparklePath.lineTo(pos.x, pos.y + r)
                sparklePath.lineTo(pos.x - inner, pos.y + inner)
                sparklePath.lineTo(pos.x - r, pos.y)
                sparklePath.lineTo(pos.x - inner, pos.y - inner)
                sparklePath.close()
                rotate(degrees = piece.spinDeg * lt, pivot = pos) {
                    drawPath(sparklePath, color = drawColor)
                }
            }
        }
    }
}

/**
 * Draws 3 understated monochrome impact ticks flaring downward beneath the
 * downward thumb tip right as the thumbs-down lands.
 */
internal fun DrawScope.drawThumbDownImpact(
    p: Float,
    origin: Offset,
    iconSizePx: Float,
    tint: Color,
) {
    if (p <= 0.28f || p >= 0.72f || iconSizePx <= 0f) return
    val t = segment(p, 0.28f, 0.72f)
    val grow = FastOutSlowInEasing.transform(t)
    val alpha = (if (t < 0.28f) t / 0.28f else 1f - (t - 0.28f) / 0.72f).coerceIn(0f, 1f) * 0.65f
    if (alpha <= 0.01f) return

    val tipOrigin = Offset(origin.x - iconSizePx * 0.08f, origin.y + iconSizePx * 0.32f)
    val strokeWidth = (iconSizePx * 0.075f).coerceAtLeast(1f)
    val color = tint.copy(alpha = tint.alpha * alpha)
    for (i in IMPACT_TICK_ANGLES_DEG.indices) {
        val rad = IMPACT_TICK_ANGLES_DEG[i] * (PI / 180f).toFloat()
        val dir = Offset(cos(rad), sin(rad))
        val outer = iconSizePx * (0.16f + IMPACT_TICK_REACH[i] * grow)
        val len = iconSizePx * 0.22f * (1f - grow * 0.65f)
        drawLine(
            color = color,
            start = tipOrigin + dir * (outer - len),
            end = tipOrigin + dir * outer,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Draws a [ThumbUpIcon]'s confetti burst outside a clipped surface (such as
 * `YtRatingChip`'s rounded pill) so confetti pieces pop freely past the pill's
 * top and bottom edges. Reads animation state in the draw phase only.
 */
@Composable
fun Modifier.thumbUpConfettiOverlay(
    animation: ThumbAnimation,
    origin: () -> Offset,
    iconSize: Dp,
): Modifier {
    val sparklePath = remember { Path() }
    return drawWithContent {
        drawContent()
        val p = animation.activateProgress.value
        if (p < 1f) {
            val anchor = origin()
            if (anchor != Offset.Unspecified) {
                drawThumbUpConfetti(p, anchor, iconSize.toPx(), sparklePath)
            }
        }
    }
}

/**
 * Draws a [ThumbDownIcon]'s downward impact ticks outside a clipped surface.
 * Reads animation state in the draw phase only.
 */
@Composable
fun Modifier.thumbDownImpactOverlay(
    animation: ThumbAnimation,
    origin: () -> Offset,
    iconSize: Dp,
    tint: Color,
): Modifier = drawWithContent {
    drawContent()
    val p = animation.activateProgress.value
    if (p < 1f) {
        val anchor = origin()
        if (anchor != Offset.Unspecified) {
            drawThumbDownImpact(p, anchor, iconSize.toPx(), tint)
        }
    }
}

// ── Reusable 24x24 thumb path cache ────────────────────────────────────────

private class ThumbPaths {
    val cuffOutline = Path()
    val handOutline = Path()
    val cuffFill = Path()
    val handFill = Path()
    var outlineStroke = Stroke(
        width = THUMB_STROKE,
        cap = StrokeCap.Butt,
        join = StrokeJoin.Miter,
        miter = 4f,
    )
        private set
    private var builtUnit = -1f
    private var builtOx = 0f
    private var builtOy = 0f

    fun ensure(size: Size) {
        val u = size.minDimension / THUMB_GRID
        val ox = (size.width - THUMB_GRID * u) / 2f
        val oy = (size.height - THUMB_GRID * u) / 2f
        if (u == builtUnit && ox == builtOx && oy == builtOy) return
        builtUnit = u
        builtOx = ox
        builtOy = oy
        outlineStroke = Stroke(
            width = THUMB_STROKE * u,
            cap = StrokeCap.Butt,
            join = StrokeJoin.Miter,
            miter = 4f,
        )

        fun px(v: Float) = ox + v * u
        fun py(v: Float) = oy + v * u

        cuffOutline.reset()
        cuffOutline.moveTo(px(3.0f), py(9.0f))
        cuffOutline.lineTo(px(7.5f), py(9.0f))
        cuffOutline.lineTo(px(7.5f), py(19.75f))
        cuffOutline.lineTo(px(3.0f), py(19.75f))
        cuffOutline.close()

        handOutline.reset()
        handOutline.moveTo(px(7.5f), py(9.0f))
        handOutline.lineTo(px(13.6f), py(2.3f))
        handOutline.lineTo(px(15.0f), py(3.5f))
        handOutline.lineTo(px(13.3f), py(9.0f))
        handOutline.lineTo(px(20.9f), py(9.0f))
        handOutline.lineTo(px(20.9f), py(11.4f))
        handOutline.lineTo(px(18.2f), py(19.75f))
        handOutline.lineTo(px(7.5f), py(19.75f))

        cuffFill.reset()
        cuffFill.moveTo(px(2.08f), py(8.1f))
        cuffFill.lineTo(px(6.25f), py(8.1f))
        cuffFill.lineTo(px(6.25f), py(20.65f))
        cuffFill.lineTo(px(2.08f), py(20.65f))
        cuffFill.close()

        handFill.reset()
        handFill.moveTo(px(8.05f), py(8.6f))
        handFill.lineTo(px(13.65f), py(1.5f))
        handFill.lineTo(px(15.75f), py(3.35f))
        handFill.lineTo(px(14.35f), py(8.1f))
        handFill.lineTo(px(21.82f), py(8.1f))
        handFill.lineTo(px(21.82f), py(11.6f))
        handFill.lineTo(px(18.88f), py(20.65f))
        handFill.lineTo(px(8.05f), py(20.65f))
        handFill.close()
    }
}

private fun DrawScope.drawThumbGlyph(
    paths: ThumbPaths,
    fillAmount: Float,
    tint: Color,
    down: Boolean,
) {
    paths.ensure(size)
    val u = size.minDimension / THUMB_GRID
    val ox = (size.width - THUMB_GRID * u) / 2f
    val oy = (size.height - THUMB_GRID * u) / 2f

    fun paint() {
        val f = fillAmount.coerceIn(0f, 1f)
        if (f < 1f) {
            // Outline stays crisp while ink rises, fading cleanly right as the
            // solid fill locks in so the filled cuff slit stays sharp.
            val outlineAlpha = if (f <= 0.68f) 1f else 1f - (f - 0.68f) / 0.32f
            val strokeColor = tint.copy(alpha = tint.alpha * outlineAlpha)
            drawPath(paths.cuffOutline, color = strokeColor, style = paths.outlineStroke)
            drawPath(paths.handOutline, color = strokeColor, style = paths.outlineStroke)
        }
        if (f >= 1f) {
            drawPath(paths.cuffFill, color = tint)
            drawPath(paths.handFill, color = tint)
        } else if (f > 0f) {
            val sweepTop = oy + (21.5f - 20.5f * f) * u
            clipRect(
                left = ox,
                top = sweepTop,
                right = ox + THUMB_GRID * u,
                bottom = oy + 22.0f * u,
            ) {
                drawPath(paths.cuffFill, color = tint)
                drawPath(paths.handFill, color = tint)
            }
        }
    }

    // Rotating 180° around center mirrors both the silhouette and the fill
    // direction (bottom-to-top becomes top-to-bottom into the downward tip).
    if (down) {
        rotate(degrees = 180f, pivot = center) { paint() }
    } else {
        paint()
    }
}

// ── Public animated composables ────────────────────────────────────────────

/**
 * Animated geometric thumbs-up glyph for liking a song.
 *
 * On [animation]'s cue: cocks forward briefly, rocks backwards like an
 * enthusiastic thumbs-up while smoothly filling from bottom to top, pops
 * colorful confetti outward, and springs back to rest in [tint].
 *
 * Set [drawBurst] to `false` when placing inside a clipped pill and render the
 * confetti with [Modifier.thumbUpConfettiOverlay] on an outer unclipped container.
 */
@Composable
fun ThumbUpIcon(
    liked: Boolean,
    animation: ThumbAnimation,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    drawBurst: Boolean = true,
) {
    val paths = remember { ThumbPaths() }
    val sparklePath = remember { Path() }
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (drawBurst) {
                    Modifier.drawBehind {
                        val p = animation.activateProgress.value
                        if (p < 1f) {
                            drawThumbUpConfetti(p, center, this.size.minDimension, sparklePath)
                        }
                    }
                } else {
                    Modifier
                },
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    // Pivot at the wrist/cuff base so negative rotation rocks
                    // the hand backwards like giving a real thumbs-up.
                    transformOrigin = TransformOrigin(0.26f, 0.74f)
                    val p = animation.activateProgress.value
                    val u = animation.unfillProgress.value
                    when {
                        p < 1f -> {
                            rotationZ = thumbUpRotation(p)
                            val s = thumbUpScale(p)
                            scaleX = s
                            scaleY = s
                            translationY = thumbUpLiftFraction(p) * this.size.height
                        }
                        u < 1f -> {
                            rotationZ = thumbUnfillTilt(u, peakDegrees = 6f)
                            val s = thumbUnfillScale(u)
                            scaleX = s
                            scaleY = s
                        }
                    }
                },
        ) {
            val p = animation.activateProgress.value
            val u = animation.unfillProgress.value
            val fillAmount = when {
                p < 1f -> thumbUpFill(p)
                u < 1f -> thumbUnfillAmount(u)
                liked -> 1f
                else -> 0f
            }
            drawThumbGlyph(paths = paths, fillAmount = fillAmount, tint = tint, down = false)
        }
    }
}

/**
 * Animated geometric thumbs-down glyph for disliking a song.
 *
 * On [animation]'s cue: cocks briefly upward, plunges decisively downward while
 * smoothly filling top-to-bottom into the thumb tip with subtle monochrome
 * impact ticks, then settles with a restrained disapproving micro-shake.
 *
 * Set [drawBurst] to `false` when placing inside a clipped pill and render the
 * impact ticks with [Modifier.thumbDownImpactOverlay] on an outer unclipped container.
 */
@Composable
fun ThumbDownIcon(
    disliked: Boolean,
    animation: ThumbAnimation,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    drawBurst: Boolean = true,
) {
    val paths = remember { ThumbPaths() }
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (drawBurst) {
                    Modifier.drawBehind {
                        val p = animation.activateProgress.value
                        if (p < 1f) {
                            drawThumbDownImpact(p, center, this.size.minDimension, tint)
                        }
                    }
                } else {
                    Modifier
                },
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    // Pivot at the right wrist/cuff top so negative rotation
                    // drives the left hand & downward thumb decisively down.
                    transformOrigin = TransformOrigin(0.74f, 0.26f)
                    val p = animation.activateProgress.value
                    val u = animation.unfillProgress.value
                    when {
                        p < 1f -> {
                            rotationZ = thumbDownRotation(p)
                            val s = thumbDownScale(p)
                            scaleX = s
                            scaleY = s
                            translationY = thumbDownDropFraction(p) * this.size.height
                            translationX = thumbDownShakeFraction(p) * this.size.width
                        }
                        u < 1f -> {
                            rotationZ = thumbUnfillTilt(u, peakDegrees = 5f)
                            val s = thumbUnfillScale(u)
                            scaleX = s
                            scaleY = s
                        }
                    }
                },
        ) {
            val p = animation.activateProgress.value
            val u = animation.unfillProgress.value
            val fillAmount = when {
                p < 1f -> thumbDownFill(p)
                u < 1f -> thumbUnfillAmount(u)
                disliked -> 1f
                else -> 0f
            }
            drawThumbGlyph(paths = paths, fillAmount = fillAmount, tint = tint, down = true)
        }
    }
}
