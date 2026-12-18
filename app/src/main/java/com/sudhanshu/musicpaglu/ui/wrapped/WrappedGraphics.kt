package com.sudhanshu.musicpaglu.ui.wrapped

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.data.model.CARD_ART_PX
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.data.stats.RankedEntry
import com.sudhanshu.musicpaglu.ui.replay.InitialTile
import com.sudhanshu.musicpaglu.ui.replay.grouped
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

// ── Staggered Kinetic Entrance ──────────────────────────────────────────────

@Composable
internal fun WrappedPopIn(
    active: Boolean,
    delayMs: Long = 0L,
    reduceAnimation: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(if (reduceAnimation) 1f else 0f) }
    LaunchedEffect(active, reduceAnimation) {
        if (!active) return@LaunchedEffect
        if (reduceAnimation) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            if (delayMs > 0L) delay(delayMs)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }
    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value.coerceIn(0f, 1.15f)
            alpha = p.coerceIn(0f, 1f)
            translationY = (1f - p) * 34f
            val s = 0.92f + 0.08f * p
            scaleX = s
            scaleY = s
        },
    ) {
        content()
    }
}

// ── Rolling Kinetic Stat Counter ────────────────────────────────────────────

@Composable
internal fun WrappedRollingCounter(
    target: Long,
    active: Boolean,
    style: TextStyle,
    color: Color,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
    suffix: String = "",
    durationMs: Int = 950,
) {
    val value = remember(target) { Animatable(if (reduceAnimation) target.toFloat() else 0f) }
    LaunchedEffect(active, target, reduceAnimation) {
        if (!active) return@LaunchedEffect
        if (reduceAnimation) {
            value.snapTo(target.toFloat())
        } else {
            value.snapTo(0f)
            value.animateTo(
                targetValue = target.toFloat(),
                animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            )
        }
    }
    val formatted = grouped(value.value.roundToLong().coerceAtLeast(0L))
    Text(
        text = if (suffix.isEmpty()) formatted else "$formatted$suffix",
        style = style,
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}

// ── Kinetic Concentric Soundwave Rings ──────────────────────────────────────

/** Values an animation holds when it does not run. */
private val HeldAt0: () -> Float = { 0f }
private val HeldAt035: () -> Float = { 0.35f }
private val HeldAt05: () -> Float = { 0.5f }

/** A reader of this state, for the draw, layer or placement phase. */
@Composable
private fun State<Float>.reader(): () -> Float = remember(this) { { value } }

/** An offset of ([x], [y]), plus [extraYDp] dp down, read at placement time. */
private fun Modifier.bobOffset(x: Dp, y: Dp, extraYDp: () -> Float): Modifier =
    offset { IntOffset(x.roundToPx(), (y + extraYDp().dp).roundToPx()) }

@Composable
internal fun WrappedKineticRings(
    accent: Color,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    // Each animated value here is read in the draw, the layer or the
    // placement, so a frame of it is a redraw, not a recomposition.
    val phase: () -> Float = if (reduceAnimation) {
        HeldAt035
    } else {
        val infinite = rememberInfiniteTransition(label = "wrappedRings")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4_800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ringPhase",
        ).reader()
    }

    Canvas(modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.5f, size.height * 0.44f)
        val maxR = size.minDimension * 0.72f
        for (i in 0 until 4) {
            val t = (phase() + i * 0.25f) % 1f
            val r = maxR * (0.18f + 0.82f * t)
            val a = (1f - t) * 0.22f
            drawCircle(
                color = accent.copy(alpha = a),
                radius = r,
                center = center,
                style = Stroke(width = (2.5f - t * 1.5f).dp.toPx()),
            )
        }
    }
}

// ── Celebratory Confetti Particles (Intro & Finale) ─────────────────────────

@Composable
internal fun WrappedConfettiOverlay(
    active: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    if (reduceAnimation || !active) return
    val progress = remember { Animatable(0f) }
    LaunchedEffect(active) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 2_800, easing = FastOutSlowInEasing))
    }

    val colors = remember {
        listOf(
            Color(0xFFFF6B6B),
            Color(0xFFFFD93D),
            Color(0xFF6BCB77),
            Color(0xFF4D96FF),
            Color(0xFFC77DFF),
            Color(0xFFFFFFFF),
        )
    }

    Canvas(modifier.fillMaxSize()) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@Canvas
        val fade = ((1f - t) * 2.2f).coerceIn(0f, 1f)
        val origin = Offset(size.width * 0.5f, size.height * 0.36f)
        for (i in 0 until 26) {
            val angle = (i / 26f) * (2f * PI.toFloat()) + (i % 3) * 0.14f
            val speed = 0.28f + (i % 5) * 0.14f
            val dist = size.minDimension * speed * t
            val x = origin.x + cos(angle) * dist
            val y = origin.y + sin(angle) * dist + (t * t * size.height * 0.26f)
            val w = (6f + (i % 4) * 2.5f).dp.toPx()
            val h = w * 0.55f
            drawRoundRect(
                color = colors[i % colors.size].copy(alpha = fade * 0.85f),
                topLeft = Offset(x - w * 0.5f, y - h * 0.5f),
                size = Size(w, h),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }
    }
}

// ── Floating Artwork Orbit (Intro Cover) ────────────────────────────────────

@Composable
internal fun WrappedArtworkOrbit(
    albumUrls: List<String>,
    artistUrls: List<String>,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    val covers = remember(albumUrls) { albumUrls.distinct().take(3) }
    val faces = remember(artistUrls, covers) { artistUrls.distinct().filterNot { it in covers }.take(3) }

    val bob: () -> Float = if (reduceAnimation) {
        HeldAt0
    } else {
        val inf = rememberInfiniteTransition(label = "orbitBob")
        inf.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(3_200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "orbitOffset",
        ).reader()
    }

    BoxWithConstraints(modifier.fillMaxWidth().height(230.dp)) {
        val w = maxWidth
        val h = maxHeight

        // Center-hero album sleeve
        covers.getOrNull(0)?.let { url ->
            AsyncImage(
                model = url.artworkAt(CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.Center)
                    .bobOffset(0.dp, 0.dp) { bob() * 0.7f }
                    .size(134.dp)
                    .rotate(-4f)
                    .shadow(18.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
            )
        }
        // Left-top cover
        covers.getOrNull(1)?.let { url ->
            AsyncImage(
                model = url.artworkAt(CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .bobOffset(w * 0.06f, h * 0.06f) { -bob() * 0.6f }
                    .size(72.dp)
                    .rotate(-12f)
                    .shadow(10.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
            )
        }
        // Right-bottom cover
        covers.getOrNull(2)?.let { url ->
            AsyncImage(
                model = url.artworkAt(CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .bobOffset(w * 0.72f, h * 0.54f) { bob() * 0.8f }
                    .size(70.dp)
                    .rotate(10f)
                    .shadow(10.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
            )
        }
        // Right-top artist circle
        faces.getOrNull(0)?.let { url ->
            AsyncImage(
                model = url.artworkAt(CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .bobOffset(w * 0.70f, h * 0.04f) { bob() * 0.65f }
                    .size(66.dp)
                    .shadow(12.dp, CircleShape)
                    .clip(CircleShape)
                    .border(2.dp, Color.White.copy(alpha = 0.60f), CircleShape),
            )
        }
        // Left-bottom artist circle
        faces.getOrNull(1)?.let { url ->
            AsyncImage(
                model = url.artworkAt(CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .bobOffset(w * 0.08f, h * 0.58f) { -bob() * 0.75f }
                    .size(60.dp)
                    .shadow(10.dp, CircleShape)
                    .clip(CircleShape)
                    .border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape),
            )
        }
    }
}

// ── Live Animated Equalizer Soundwave Bars ──────────────────────────────────

@Composable
internal fun WrappedSoundWaveBars(
    playing: Boolean,
    accent: Color,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 5,
) {
    val phase: () -> Float = if (!playing || reduceAnimation) {
        HeldAt05
    } else {
        val inf = rememberInfiniteTransition(label = "eqWave")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI.toFloat()),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "eqPhase",
        ).reader()
    }

    Canvas(modifier.size(width = (barCount * 5 + (barCount - 1) * 3).dp, height = 18.dp)) {
        val gap = 3.dp.toPx()
        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        for (i in 0 until barCount) {
            val hFrac = if (!playing) 0.25f else (0.30f + 0.70f * ((sin(phase() + i * 1.15f) + 1f) * 0.5f))
            val barH = size.height * hFrac
            val left = i * (barW + gap)
            drawRoundRect(
                color = accent,
                topLeft = Offset(left, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f),
            )
        }
    }
}

// ── Spinning Vinyl Spotlight ────────────────────────────────────────────────

@Composable
internal fun WrappedVinylSpotlight(
    artworkUrl: String?,
    title: String,
    accent: Color,
    size: Dp,
    spinning: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    val peek = size * 0.28f
    val angle: () -> Float = if (spinning && !reduceAnimation) {
        val inf = rememberInfiniteTransition(label = "wrappedVinyl")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wrappedVinylAngle",
        ).reader()
    } else {
        HeldAt0
    }

    Box(
        modifier = modifier
            .width(size + peek)
            .height(size),
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(size * 0.90f)
                .graphicsLayer { rotationZ = angle() },
        ) {
            val r = this.size.minDimension * 0.5f
            val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF2B2B30), Color(0xFF0E0E12), Color(0xFF1D1D22)),
                    center = center,
                    radius = r,
                ),
                radius = r,
                center = center,
            )
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = -35f,
                sweepAngle = 58f,
                useCenter = true,
            )
            listOf(0.84f, 0.72f, 0.58f).forEach { frac ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = r * frac,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            drawCircle(color = accent, radius = r * 0.32f, center = center)
            drawCircle(color = Color(0xFF0E0E12), radius = r * 0.08f, center = center)
        }

        val shape = RoundedCornerShape(18.dp)
        Box(
            modifier = Modifier
                .size(size)
                .shadow(18.dp, shape, ambientColor = accent, spotColor = accent)
                .clip(shape)
                .border(1.5.dp, Color.White.copy(alpha = 0.25f), shape),
        ) {
            if (artworkUrl != null) {
                AsyncImage(
                    model = artworkUrl.artworkAt(CARD_ART_PX),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                InitialTile(title, size, shape)
            }
        }
    }
}

// ── 24-Hour Radial Polar Listening Clock ────────────────────────────────────

/**
 * Custom animated 24-hour polar clock: midnight at 12 o'clock, 6 AM at 3 o'clock,
 * noon at 6 o'clock, 6 PM at 9 o'clock, with sweeping radial bars and a glowing
 * peak-hour ray!
 */
@Composable
internal fun WrappedRadialClockChart(
    hours: List<Long>,
    peakHour: Int?,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    val maxMs = remember(hours) { hours.maxOrNull()?.coerceAtLeast(1L) ?: 1L }
    val sweep = remember(hours) { Animatable(if (reduceAnimation) 1f else 0f) }

    LaunchedEffect(active, hours, reduceAnimation) {
        if (!active) return@LaunchedEffect
        if (reduceAnimation) {
            sweep.snapTo(1f)
        } else {
            sweep.snapTo(0f)
            sweep.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
        }
    }

    Box(modifier = modifier.size(216.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(20.dp)) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val outerR = size.minDimension * 0.5f
            val innerR = outerR * 0.34f
            val span = outerR - innerR
            val progress = sweep.value

            // Concentric dial rings
            listOf(0.34f, 0.67f, 1f).forEach { frac ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = outerR * frac,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            // 24 radial rays around the clock
            for (hr in 0 until 24) {
                val ms = hours.getOrElse(hr) { 0L }
                val angleDeg = (hr * 15f) - 90f
                val angleRad = angleDeg * (PI / 180.0)
                val rayProgress = ((progress * 1.35f) - (hr / 24f) * 0.35f).coerceIn(0f, 1f)
                val norm = (ms.toFloat() / maxMs).coerceIn(0.06f, 1f) * rayProgress
                val tipR = innerR + span * norm

                val start = Offset(
                    center.x + (cos(angleRad) * innerR).toFloat(),
                    center.y + (sin(angleRad) * innerR).toFloat(),
                )
                val end = Offset(
                    center.x + (cos(angleRad) * tipR).toFloat(),
                    center.y + (sin(angleRad) * tipR).toFloat(),
                )
                val isPeak = hr == peakHour
                val rayColor = when {
                    isPeak -> accent
                    ms > 0L -> Color.White.copy(alpha = 0.28f + 0.52f * (ms.toFloat() / maxMs))
                    else -> Color.White.copy(alpha = 0.12f)
                }

                if (isPeak && rayProgress > 0.5f) {
                    drawCircle(
                        color = accent.copy(alpha = 0.32f),
                        radius = 8.dp.toPx(),
                        center = end,
                    )
                }
                drawLine(
                    color = rayColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isPeak) 6.dp.toPx() else 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Cardinal clock labels around perimeter
        Text(
            text = "12a",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.W700,
            color = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.align(Alignment.TopCenter),
        )
        Text(
            text = "6a",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.W700,
            color = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.align(Alignment.CenterEnd),
        )
        Text(
            text = "12p",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.W700,
            color = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        Text(
            text = "6p",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.W700,
            color = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.align(Alignment.CenterStart),
        )
    }
}

// ── Animated Ring Gauge (% share / completion rate) ─────────────────────────

@Composable
internal fun WrappedRingGauge(
    fraction: Float,
    label: String,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 78.dp,
) {
    val anim = remember(fraction) { Animatable(if (reduceAnimation) fraction else 0f) }
    LaunchedEffect(active, fraction, reduceAnimation) {
        if (!active) return@LaunchedEffect
        if (reduceAnimation) {
            anim.snapTo(fraction)
        } else {
            anim.snapTo(0f)
            anim.animateTo(fraction.coerceIn(0f, 1f), tween(820, easing = FastOutSlowInEasing))
        }
    }

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 7.dp.toPx()
            val inset = stroke * 0.5f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = Color.White.copy(alpha = 0.15f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * anim.value,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.W900,
            color = Color.White,
        )
    }
}

// ── Multi-Segment Audio Quality Donut ───────────────────────────────────────

internal data class WrappedSlice(
    val label: String,
    val fraction: Float,
    val color: Color,
)

@Composable
internal fun WrappedMultiDonut(
    slices: List<WrappedSlice>,
    centerText: String,
    active: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
) {
    val sweep = remember(slices) { Animatable(if (reduceAnimation) 1f else 0f) }
    LaunchedEffect(active, slices, reduceAnimation) {
        if (!active) return@LaunchedEffect
        if (reduceAnimation) {
            sweep.snapTo(1f)
        } else {
            sweep.snapTo(0f)
            sweep.animateTo(1f, tween(820, easing = FastOutSlowInEasing))
        }
    }

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 11.dp.toPx()
            val inset = stroke * 0.5f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke),
            )
            var startDeg = -90f
            val totalSweep = 360f * sweep.value
            slices.forEach { slice ->
                val deg = (totalSweep * slice.fraction).coerceAtLeast(0f)
                if (deg > 1f) {
                    drawArc(
                        color = slice.color,
                        startAngle = startDeg,
                        sweepAngle = (deg - 3f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    startDeg += deg
                }
            }
        }
        Text(
            text = centerText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.W800,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

// ── Animated Segmented Split Bar ────────────────────────────────────────────

@Composable
internal fun WrappedSegmentedBar(
    slices: List<WrappedSlice>,
    active: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
) {
    val anim = remember(slices) { Animatable(if (reduceAnimation) 1f else 0f) }
    LaunchedEffect(active, slices, reduceAnimation) {
        if (!active) return@LaunchedEffect
        if (reduceAnimation) {
            anim.snapTo(1f)
        } else {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.12f)),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        slices.filter { it.fraction > 0.01f }.forEach { slice ->
            Box(
                modifier = Modifier
                    .weight(slice.fraction.coerceAtLeast(0.04f))
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = anim.value
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    }
                    .clip(RoundedCornerShape(999.dp))
                    .background(slice.color),
            )
        }
    }
}

// ── Rising Circular Artist Podium (Top 3) ───────────────────────────────────

@Composable
internal fun WrappedArtistPodium(
    topThree: List<RankedEntry>,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
    formatTime: (Long) -> String,
    modifier: Modifier = Modifier,
) {
    // Visual podium order: #2 left, #1 center tallest, #3 right.
    val ordered = remember(topThree) {
        listOfNotNull(
            topThree.getOrNull(1)?.let { 2 to it },
            topThree.getOrNull(0)?.let { 1 to it },
            topThree.getOrNull(2)?.let { 3 to it },
        )
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        ordered.forEach { (rank, artist) ->
            val pedestalHeight = when (rank) {
                1 -> 68.dp
                2 -> 46.dp
                else -> 32.dp
            }
            val avatarSize = if (rank == 1) 82.dp else 64.dp
            val delay = when (rank) {
                1 -> 120L
                2 -> 240L
                else -> 340L
            }
            WrappedPopIn(
                active = active,
                delayMs = delay,
                reduceAnimation = reduceAnimation,
                modifier = Modifier.weight(1f),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.BottomCenter) {
                        Box(
                            modifier = Modifier
                                .size(avatarSize)
                                .then(
                                    if (rank == 1) {
                                        Modifier
                                            .border(2.5.dp, accent, CircleShape)
                                            .padding(3.dp)
                                    } else {
                                        Modifier.border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                                    },
                                )
                                .clip(CircleShape),
                        ) {
                            if (artist.artworkUrl != null) {
                                AsyncImage(
                                    model = artist.artworkUrl.artworkAt(CARD_ART_PX),
                                    contentDescription = artist.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                InitialTile(artist.title, avatarSize, CircleShape)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = artist.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.W800,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = formatTime(artist.ms),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(pedestalHeight)
                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        if (rank == 1) accent.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.24f),
                                        Color.White.copy(alpha = 0.06f),
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.W900,
                            color = Color.White,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
