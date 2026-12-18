package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val LikeRed = Color(0xFFFF2D55)
private val LikeRedBright = Color(0xFFFF7A93)
private const val LIKE_ANIMATION_MS = 1000

private data class FloatingMiniHeart(
    val angleRad: Float,
    val distanceFactor: Float,
    val scaleFactor: Float,
    val tiltDeg: Float,
    val startAt: Float,
)

private val FLOATING_HEARTS = listOf(
    FloatingMiniHeart(angleRad = -1.57f, distanceFactor = 1.65f, scaleFactor = 0.42f, tiltDeg = -8f, startAt = 0.04f),
    FloatingMiniHeart(angleRad = -1.05f, distanceFactor = 1.50f, scaleFactor = 0.36f, tiltDeg = 14f, startAt = 0.08f),
    FloatingMiniHeart(angleRad = -2.09f, distanceFactor = 1.52f, scaleFactor = 0.36f, tiltDeg = -16f, startAt = 0.10f),
    FloatingMiniHeart(angleRad = -0.62f, distanceFactor = 1.35f, scaleFactor = 0.30f, tiltDeg = 22f, startAt = 0.14f),
    FloatingMiniHeart(angleRad = -2.52f, distanceFactor = 1.38f, scaleFactor = 0.30f, tiltDeg = -20f, startAt = 0.16f),
    FloatingMiniHeart(angleRad = -1.32f, distanceFactor = 1.75f, scaleFactor = 0.28f, tiltDeg = 9f, startAt = 0.20f),
)

@Stable
class LikeAnimation internal constructor(private val scope: CoroutineScope) {
    internal val progress = Animatable(1f)
    private var job: Job? = null

    fun onToggle(wasLiked: Boolean) {
        job?.cancel()
        job = scope.launch {
            if (wasLiked) {
                progress.snapTo(1f)
            } else {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(LIKE_ANIMATION_MS, easing = LinearEasing))
            }
        }
    }
}

@Composable
fun rememberLikeAnimation(): LikeAnimation {
    val scope = rememberCoroutineScope()
    return remember(scope) { LikeAnimation(scope) }
}

internal fun segment(p: Float, from: Float, to: Float): Float =
    ((p - from) / (to - from)).coerceIn(0f, 1f)

private fun buildMiniHeartPath(sizePx: Float, outPath: Path): Path {
    outPath.reset()
    val w = sizePx
    val h = sizePx
    outPath.moveTo(0f, h * 0.30f)
    outPath.cubicTo(-w * 0.55f, -h * 0.22f, -w * 0.92f, h * 0.34f, 0f, h * 0.92f)
    outPath.cubicTo(w * 0.92f, h * 0.34f, w * 0.55f, -h * 0.22f, 0f, h * 0.30f)
    outPath.close()
    return outPath
}

internal fun DrawScope.drawLikeBurst(p: Float, base: Color, bright: Color) {
    if (p >= 1f) return
    val t = segment(p, 0.05f, 0.55f)
    if (t > 0f && t < 1f) {
        val grow = FastOutSlowInEasing.transform(t)
        val alpha = if (t < 0.45f) 1f else 1f - (t - 0.45f) / 0.55f
        val half = size.minDimension / 2f
        val outer = half * (0.75f + 0.72f * grow)
        val length = half * 0.34f * (1f - grow * 0.55f)
        val stroke = size.minDimension * 0.085f
        val color = lerp(base, bright, alpha * 0.5f).copy(alpha = alpha.coerceIn(0f, 1f))
        for (i in 0 until 8) {
            val angle = (i * 45f + 22.5f) * (PI / 180f).toFloat()
            val reach = if (i % 2 == 0) outer else outer * 0.86f
            val dir = Offset(cos(angle), sin(angle))
            drawLine(
                color = color,
                start = center + dir * (reach - length),
                end = center + dir * reach,
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }

    val baseRadius = size.minDimension * 0.52f
    val heartPath = Path()
    for (spec in FLOATING_HEARTS) {
        val localP = segment(p, spec.startAt, 1f)
        if (localP <= 0f || localP >= 1f) continue
        val eased = FastOutSlowInEasing.transform(localP)
        val travel = baseRadius * spec.distanceFactor * eased
        val swayX = sin(eased * PI.toFloat() * 1.5f + spec.angleRad) * (size.minDimension * 0.08f)
        val pos = center + Offset(cos(spec.angleRad) * travel + swayX, sin(spec.angleRad) * travel)
        val fadeIn = (localP / 0.18f).coerceIn(0f, 1f)
        val fadeOut = (1f - ((localP - 0.55f) / 0.45f).coerceIn(0f, 1f))
        val alpha = (fadeIn * fadeOut).coerceIn(0f, 1f)
        if (alpha <= 0f) continue
        val hSize = size.minDimension * spec.scaleFactor * (0.75f + 0.35f * fadeIn)
        val hColor = lerp(base, bright, 0.35f * (1f - eased)).copy(alpha = alpha)
        buildMiniHeartPath(hSize, heartPath)
        withTransform({
            translate(pos.x, pos.y)
            rotate(spec.tiltDeg * eased, pivot = Offset.Zero)
        }) {
            drawPath(path = heartPath, color = hColor)
        }
    }
}

internal fun likePopScale(q: Float): Float = when {
    q >= 1f -> 1f
    q < 0.20f -> 1.38f * FastOutSlowInEasing.transform(segment(q, 0f, 0.20f))
    q < 0.40f -> 1.38f - 0.54f * FastOutSlowInEasing.transform(segment(q, 0.20f, 0.40f))
    q < 0.64f -> 0.84f + 0.32f * FastOutSlowInEasing.transform(segment(q, 0.40f, 0.64f))
    else -> 1.16f - 0.16f * FastOutSlowInEasing.transform(segment(q, 0.64f, 1f))
}

@Composable
fun LikeHeart(
    liked: Boolean,
    animation: LikeAnimation,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    filledIcon: ImageVector = BitChordIcons.HeartFilled,
    outlineIcon: ImageVector = BitChordIcons.Heart,
    flash: Color = LikeRed,
    flashBright: Color = LikeRedBright,
) {
    Box(
        modifier = modifier
            .size(size)
            .drawBehind { drawLikeBurst(animation.progress.value, flash, flashBright) },
        contentAlignment = Alignment.Center,
    ) {
        val p = animation.progress.value
        val playing = p < 1f
        val filled = liked || playing
        val color = if (!playing) {
            tint
        } else {
            val bright = if (p < 0.45f) segment(p, 0.12f, 0.45f) else 1f - segment(p, 0.45f, 0.65f)
            val red = lerp(flash, flashBright, bright * 0.65f)
            lerp(red, tint, FastOutSlowInEasing.transform(segment(p, 0.58f, 1f)))
        }
        Icon(
            imageVector = if (filled) filledIcon else outlineIcon,
            contentDescription = contentDescription,
            tint = color,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    val s = likePopScale(animation.progress.value)
                    scaleX = s
                    scaleY = s
                },
        )
    }
}

val FavoriteYellow = Color(0xFFFFCC00)
val FavoriteYellowBright = Color(0xFFFFE680)
