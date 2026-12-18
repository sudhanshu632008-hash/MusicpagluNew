package com.sudhanshu.musicpaglu.ui.replay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.model.CARD_ART_PX
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.data.stats.DailyListening
import com.sudhanshu.musicpaglu.data.stats.RankedEntry
import com.sudhanshu.musicpaglu.data.stats.ReplayPeriod
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.player.MeshPalette
import com.sudhanshu.musicpaglu.ui.screens.pressShade
import com.sudhanshu.musicpaglu.ui.screens.pressSink
import com.sudhanshu.musicpaglu.ui.screens.rememberPressDent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// ── Tactile press wrapper ───────────────────────────────────────────────────

/**
 * Interactive container that uses Dial's [rememberPressDent] sink & shade
 * physics plus haptic feedback so every tappable card, portrait, album, or
 * button on the Stats screen feels alive under the finger.
 */
@Composable
internal fun StatsPressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    haptic: Haptic = Haptic.Tap,
    enabled: Boolean = true,
    contentAlignment: Alignment = Alignment.CenterStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val dent = rememberPressDent()
    val haptics = rememberHaptics()
    Box(
        modifier = modifier
            .pressSink(dent)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = dent.interactions,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptics.play(haptic)
                    onClick()
                },
            )
            .pressShade(dent),
        contentAlignment = contentAlignment,
        content = content,
    )
}

// ── Accent extraction ───────────────────────────────────────────────────────

/**
 * [accent] moved only as far as it must be to read as text on [background]
 * (4.5:1): lighter on a dark page, darker on a light one, its hue kept.
 */
internal fun readableOn(accent: Color, background: Color): Color {
    val bg = background.copy(alpha = 1f)
    fun contrast(c: Color): Float {
        val a = c.luminance() + 0.05f
        val b = bg.luminance() + 0.05f
        return maxOf(a, b) / minOf(a, b)
    }
    val solid = accent.copy(alpha = 1f)
    if (contrast(solid) >= 4.5f) return accent
    // Toward white on a dark page, toward black on a light one, a step at a time.
    val toward = if (bg.luminance() < 0.5f) Color.White else Color.Black
    var t = 0f
    var c = solid
    while (t < 1f && contrast(c) < 4.5f) {
        t += 0.05f
        c = androidx.compose.ui.graphics.lerp(solid, toward, t)
    }
    return c
}

/** The hero card's moving backdrop, from the app's two colours rather than one cover's. */
internal fun statsMeshPalette(accent: Color, second: Color): MeshPalette {
    fun shade(c: Color, by: Float) = Color(ColorUtils.blendARGB(c.toArgb(), android.graphics.Color.BLACK, by))
    return MeshPalette(colors = listOf(accent, second, shade(accent, 0.45f), shade(second, 0.35f)))
}

/** Deterministic vivid color for a genre label. */
internal fun genreSpectrumColor(name: String, dark: Boolean): Color {
    val hue = ((name.lowercase(Locale.ROOT).hashCode() % 360) + 360) % 360
    return Color.hsl(
        hue = hue.toFloat(),
        saturation = if (dark) 0.70f else 0.64f,
        lightness = if (dark) 0.60f else 0.46f,
    )
}

// ── Entrance reveal ─────────────────────────────────────────────────────────

/**
 * Subtle staggered fade + rise reveal for Stats sections. Immediately settles
 * when [reduceAnimation] is enabled.
 */
@Composable
internal fun StaggeredReveal(
    key: Any?,
    index: Int,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember(key) { Animatable(if (reduceAnimation) 1f else 0f) }
    LaunchedEffect(key, reduceAnimation) {
        if (reduceAnimation) {
            progress.snapTo(1f)
        } else {
            delay((index.coerceAtMost(6) * 42L))
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }
    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p.coerceIn(0f, 1f)
            translationY = (1f - p) * 26f
        },
    ) {
        content()
    }
}

// ── Rolling number counter ──────────────────────────────────────────────────

/**
 * Smoothly rolls a numeric statistic from its previous value to [target] when
 * periods change, snapping immediately if [reduceAnimation] is enabled.
 */
@Composable
internal fun AnimatedStatCounter(
    target: Long,
    style: TextStyle,
    color: Color,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.W800,
    suffix: String = "",
) {
    val animated = remember { Animatable(target.toFloat()) }
    LaunchedEffect(target, reduceAnimation) {
        if (reduceAnimation) {
            animated.snapTo(target.toFloat())
        } else {
            animated.animateTo(
                targetValue = target.toFloat(),
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            )
        }
    }
    val display = grouped(animated.value.roundToLong().coerceAtLeast(0L))
    Text(
        text = if (suffix.isEmpty()) display else "$display$suffix",
        style = style,
        fontWeight = fontWeight,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

// ── 7-Day Activity Pulse Graphic ────────────────────────────────────────────

/**
 * Interactive 7-day listening pulse graphic combining staggered spring-animated
 * gradient bars with a smooth cubic Bezier trend curve behind them.
 *
 * Users can tap or drag horizontally across the 7 days to inspect any day's
 * exact date and listening duration with light [Haptic.Tick] detents.
 */
@Composable
internal fun WeeklyPulseChart(
    days: List<DailyListening>,
    accent: Color,
    dark: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    if (days.isEmpty()) return
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val textColor = if (dark) Color.White else Color.Black
    val cardBg = textColor.copy(alpha = if (dark) 0.08f else 0.06f)

    val maxMs = remember(days) { days.maxOfOrNull { it.ms }?.coerceAtLeast(1L) ?: 1L }
    val peakIndex = remember(days) {
        days.withIndex().filter { it.value.ms > 0L }.maxByOrNull { it.value.ms }?.index ?: days.lastIndex
    }
    var selectedIndex by remember(days) { mutableIntStateOf(peakIndex) }
    val dayAnimatables = remember(days.size) { List(days.size) { Animatable(if (reduceAnimation) 1f else 0f) } }

    LaunchedEffect(days, reduceAnimation) {
        selectedIndex = peakIndex
        dayAnimatables.forEachIndexed { i, anim ->
            launch {
                if (reduceAnimation) {
                    anim.snapTo(1f)
                } else {
                    anim.snapTo(0f)
                    delay(i * 45L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.68f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
            }
        }
    }

    val activeDay = days.getOrNull(selectedIndex) ?: days.last()
    val weekTotalMs = remember(days) { days.sumOf { it.ms } }
    val activeCount = remember(days) { days.count { it.ms > 0L } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBg)
            .border(1.dp, textColor.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        // Header row: selected day live readout pill + weekly total summary.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.stats_week_pulse_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.W800,
                    color = textColor,
                )
                Text(
                    text = stringResource(
                        R.string.stats_week_pulse_subtitle,
                        formatListening(context, weekTotalMs),
                        activeCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.60f),
                )
            }

            AnimatedContent(
                targetState = activeDay,
                transitionSpec = {
                    (fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.92f)) togetherWith
                        (fadeOut(tween(100)) + scaleOut(tween(100), targetScale = 0.94f))
                },
                label = "weekDayPill",
            ) { day ->
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = if (dark) 0.22f else 0.14f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (day.ms > 0L) formatListening(context, day.ms) else "0m",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.W800,
                        color = if (dark) Color.White else accent,
                    )
                    Text(
                        text = formatDay(context, day.date),
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.65f),
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Interactive canvas + bars: tap or scrub across the 7 days.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .pointerInput(days) {
                    detectTapGestures { offset ->
                        if (size.width <= 0) return@detectTapGestures
                        val idx = ((offset.x / size.width) * days.size).toInt().coerceIn(0, days.lastIndex)
                        if (idx != selectedIndex) {
                            selectedIndex = idx
                            haptics.play(Haptic.Tick)
                        }
                    }
                }
                .pointerInput(days) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (size.width <= 0) return@detectHorizontalDragGestures
                        val idx = ((change.position.x / size.width) * days.size).toInt().coerceIn(0, days.lastIndex)
                        if (idx != selectedIndex) {
                            selectedIndex = idx
                            haptics.play(Haptic.Tick)
                        }
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val count = days.size
                if (count == 0) return@Canvas
                val slotWidth = size.width / count
                val topPad = 14.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val barWidth = (slotWidth * 0.44f).coerceIn(14.dp.toPx(), 28.dp.toPx())

                // Subtle horizontal guide lines
                listOf(0.25f, 0.60f).forEach { lineFraction ->
                    val y = size.height - bottomPad - usableHeight * lineFraction
                    drawLine(
                        color = textColor.copy(alpha = 0.07f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                // Compute animated bar top centers for the smooth trend spline.
                val points = List(count) { i ->
                    val ratio = (days[i].ms.toFloat() / maxMs).coerceIn(0f, 1f)
                    val animatedRatio = ratio * dayAnimatables[i].value
                    val barH = if (days[i].ms > 0L) {
                        (usableHeight * animatedRatio).coerceAtLeast(10.dp.toPx())
                    } else {
                        5.dp.toPx() * dayAnimatables[i].value
                    }
                    val cx = slotWidth * i + slotWidth * 0.5f
                    val topY = size.height - bottomPad - barH
                    Offset(cx, topY)
                }

                // Draw smooth cubic Bezier area wash & spline curve behind the bars.
                if (points.size >= 2 && weekTotalMs > 0L) {
                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 0 until points.lastIndex) {
                            val p0 = points[i]
                            val p1 = points[i + 1]
                            val midX = (p0.x + p1.x) * 0.5f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, size.height - bottomPad)
                        lineTo(points.first().x, size.height - bottomPad)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = if (dark) 0.24f else 0.18f),
                                Color.Transparent,
                            ),
                            startY = topPad,
                            endY = size.height - bottomPad,
                        ),
                    )
                    drawPath(
                        path = linePath,
                        color = accent.copy(alpha = 0.50f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Draw each rounded gradient bar + selected halo dot.
                points.forEachIndexed { i, pt ->
                    val isSelected = i == selectedIndex
                    val hasData = days[i].ms > 0L
                    val barTop = pt.y
                    val barHeight = (size.height - bottomPad - barTop).coerceAtLeast(4.dp.toPx())
                    val width = if (isSelected) barWidth * 1.14f else barWidth
                    val left = pt.x - width * 0.5f
                    val radius = width * 0.45f

                    if (isSelected && hasData) {
                        drawCircle(
                            color = accent.copy(alpha = 0.28f),
                            radius = width * 0.85f,
                            center = Offset(pt.x, barTop + radius),
                        )
                    }

                    val barBrush = when {
                        isSelected -> Brush.verticalGradient(
                            listOf(accent, accent.copy(alpha = 0.65f)),
                            startY = barTop,
                            endY = size.height - bottomPad,
                        )
                        hasData -> Brush.verticalGradient(
                            listOf(
                                textColor.copy(alpha = if (dark) 0.44f else 0.34f),
                                textColor.copy(alpha = if (dark) 0.16f else 0.12f),
                            ),
                            startY = barTop,
                            endY = size.height - bottomPad,
                        )
                        else -> Brush.verticalGradient(
                            listOf(textColor.copy(alpha = 0.10f), textColor.copy(alpha = 0.06f)),
                            startY = barTop,
                            endY = size.height - bottomPad,
                        )
                    }

                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(left, barTop),
                        size = Size(width, barHeight),
                        cornerRadius = CornerRadius(radius, radius),
                    )

                    if (isSelected) {
                        drawCircle(
                            color = Color.White,
                            radius = 3.2.dp.toPx(),
                            center = Offset(pt.x, (barTop - 6.dp.toPx()).coerceAtLeast(4.dp.toPx())),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Day-of-week labels underneath, bolding the selected day.
        Row(Modifier.fillMaxWidth()) {
            days.forEachIndexed { index, day ->
                val isSelected = index == selectedIndex
                val isToday = index == days.lastIndex
                val shortDay = remember(day.date) { shortWeekday(day.date) }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = shortDay,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected || isToday) FontWeight.W800 else FontWeight.W500,
                        color = when {
                            isSelected -> accent
                            isToday -> textColor.copy(alpha = 0.85f)
                            else -> textColor.copy(alpha = 0.50f)
                        },
                    )
                }
            }
        }
    }
}

private fun shortWeekday(iso: String): String = runCatching {
    LocalDate.parse(iso).dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
        .take(3)
}.getOrDefault(iso.takeLast(2))

// ── Interactive 24-Hour Listening Rhythm Chart ──────────────────────────────

/**
 * Animated, scrubbable 24-hour listening rhythm graphic with a time-of-day
 * persona pill (Early Bird / Afternoon / Evening / Night Owl) and live hourly
 * tooltip on touch or horizontal drag.
 */
@Composable
internal fun InteractiveHourChart(
    hours: List<Long>,
    peak: Int?,
    accent: Color,
    dark: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val textColor = if (dark) Color.White else Color.Black
    val maxMs = remember(hours) { hours.maxOrNull()?.takeIf { it > 0L } } ?: return
    val defaultHour = peak ?: 0
    var inspectedHour by remember(hours, peak) { mutableIntStateOf(defaultHour) }
    val growth = remember(hours) { Animatable(if (reduceAnimation) 1f else 0f) }

    LaunchedEffect(hours, reduceAnimation) {
        inspectedHour = defaultHour
        if (reduceAnimation) {
            growth.snapTo(1f)
        } else {
            growth.snapTo(0f)
            growth.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
            )
        }
    }

    val persona = remember(peak) { hourPersona(peak ?: 12) }
    val inspectedMs = hours.getOrElse(inspectedHour) { 0L }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(textColor.copy(alpha = if (dark) 0.08f else 0.06f))
            .border(1.dp, textColor.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent.copy(alpha = if (dark) 0.20f else 0.13f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Icon(
                    imageVector = persona.icon,
                    contentDescription = null,
                    tint = if (dark) Color.White else accent,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(persona.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.W700,
                    color = if (dark) Color.White else accent,
                )
            }

            AnimatedContent(
                targetState = inspectedHour to inspectedMs,
                transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(90)) },
                label = "hourInspectReadout",
            ) { (hr, ms) ->
                Text(
                    text = "${formatHour(context, hr)} · ${if (ms > 0L) formatListening(context, ms) else "0m"}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.W700,
                    color = textColor.copy(alpha = 0.85f),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .pointerInput(hours) {
                    detectTapGestures { offset ->
                        if (size.width <= 0) return@detectTapGestures
                        val hr = ((offset.x / size.width) * 24).toInt().coerceIn(0, 23)
                        if (hr != inspectedHour) {
                            inspectedHour = hr
                            haptics.play(Haptic.Tick)
                        }
                    }
                }
                .pointerInput(hours) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (size.width <= 0) return@detectHorizontalDragGestures
                        val hr = ((change.position.x / size.width) * 24).toInt().coerceIn(0, 23)
                        if (hr != inspectedHour) {
                            inspectedHour = hr
                            haptics.play(Haptic.Tick)
                        }
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val count = 24
                val gap = 3.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                val maxBarH = size.height - 10.dp.toPx()
                val progress = growth.value

                for (hour in 0 until count) {
                    val ms = hours.getOrElse(hour) { 0L }
                    // Subtle wave stagger across the 24 hours
                    val stagger = ((progress * 1.35f) - (hour / 24f) * 0.35f).coerceIn(0f, 1f)
                    val fraction = (ms.toFloat() / maxMs).coerceIn(0.04f, 1f) * stagger
                    val barH = (maxBarH * fraction).coerceAtLeast(3.dp.toPx())
                    val left = hour * (barW + gap)
                    val top = size.height - barH

                    val isInspected = hour == inspectedHour
                    val isPeak = hour == peak
                    val barColor = when {
                        isInspected -> accent
                        isPeak -> accent.copy(alpha = 0.65f)
                        ms > 0L -> textColor.copy(alpha = (0.16f + 0.34f * (ms.toFloat() / maxMs)))
                        else -> textColor.copy(alpha = 0.08f)
                    }

                    if (isInspected) {
                        drawCircle(
                            color = accent.copy(alpha = 0.30f),
                            radius = barW * 1.15f,
                            center = Offset(left + barW * 0.5f, (top - 3.dp.toPx()).coerceAtLeast(4.dp.toPx())),
                        )
                    }

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, top),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW * 0.45f, barW * 0.45f),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth()) {
            listOf(0, 6, 12, 18).forEach { hour ->
                Text(
                    text = formatHour(context, hour),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.52f),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private data class HourPersona(val labelRes: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private fun hourPersona(hour: Int): HourPersona = when (hour) {
    in 5..10 -> HourPersona(R.string.stats_persona_morning, Icons.Rounded.WbTwilight)
    in 11..16 -> HourPersona(R.string.stats_persona_afternoon, Icons.Rounded.WbSunny)
    in 17..21 -> HourPersona(R.string.stats_persona_evening, Icons.Rounded.WbTwilight)
    else -> HourPersona(R.string.stats_persona_night, Icons.Rounded.NightsStay)
}

// ── Genre Spectrum Bar ──────────────────────────────────────────────────────

/**
 * Proportional animated genre spectrum bar with interactive selectable chips.
 * Tapping a genre highlights its slice and displays its percentage share.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GenreSpectrumBar(
    genres: List<RankedEntry>,
    dark: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    val top = remember(genres) { genres.take(6) }
    val totalMs = remember(top) { top.sumOf { it.ms }.coerceAtLeast(1L) }
    if (top.isEmpty()) return

    val context = LocalContext.current
    val haptics = rememberHaptics()
    val textColor = if (dark) Color.White else Color.Black
    var selectedGenre by remember(top) { mutableStateOf<String?>(top.firstOrNull()?.title) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(textColor.copy(alpha = if (dark) 0.08f else 0.06f))
            .border(1.dp, textColor.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        // Segmented animated spectrum bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(999.dp)),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            top.forEach { genre ->
                val share = (genre.ms.toFloat() / totalMs).coerceAtLeast(0.05f)
                val isSelected = selectedGenre == genre.title
                val color = genreSpectrumColor(genre.title, dark)
                val alpha by animateFloatAsState(
                    targetValue = if (selectedGenre == null || isSelected) 1f else 0.34f,
                    animationSpec = tween(if (reduceAnimation) 0 else 200),
                    label = "genreAlpha",
                )
                Box(
                    modifier = Modifier
                        .weight(share)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(color.copy(alpha = alpha))
                        .clickable {
                            haptics.play(Haptic.Tick)
                            selectedGenre = genre.title
                        },
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Interactive genre pills
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            top.forEach { genre ->
                val isSelected = selectedGenre == genre.title
                val dotColor = genreSpectrumColor(genre.title, dark)
                val pct = ((genre.ms.toDouble() / totalMs) * 100.0).roundToInt().coerceAtLeast(1)
                val bg by animateColorAsState(
                    targetValue = if (isSelected) dotColor.copy(alpha = if (dark) 0.24f else 0.16f)
                    else textColor.copy(alpha = 0.06f),
                    animationSpec = tween(if (reduceAnimation) 0 else 180),
                    label = "genreChipBg",
                )
                StatsPressable(
                    onClick = { selectedGenre = genre.title },
                    haptic = Haptic.Tick,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .background(bg)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) dotColor.copy(alpha = 0.65f) else Color.Transparent,
                                shape = RoundedCornerShape(999.dp),
                            )
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Text(
                            text = genre.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.W800 else FontWeight.W600,
                            color = textColor,
                            maxLines = 1,
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.60f),
                        )
                    }
                }
            }
        }

        // Selected genre detail line
        val active = top.firstOrNull { it.title == selectedGenre }
        AnimatedVisibility(visible = active != null) {
            active?.let { entry ->
                Text(
                    text = "${entry.title} · ${formatListening(context, entry.ms)} · ${
                        context.replayCount(entry.plays, R.plurals.replay_play_count)
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.65f),
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

// ── Vinyl-Peek Album Art ────────────────────────────────────────────────────

/**
 * Square album artwork with a subtly peeking, slowly rotating vinyl LP disc
 * behind it (used to spotlight the #1 album). Respects [reduceAnimation].
 */
@Composable
internal fun VinylPeekCover(
    artworkUrl: String?,
    fallbackTitle: String,
    accent: Color,
    size: Dp,
    spinning: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    val peek = size * 0.24f
    // The angle is read in the layer, so a frame of the spin is a redraw of
    // the disc alone, not a recomposition of the card.
    val rotation: () -> Float = if (spinning && !reduceAnimation) {
        val infinite = rememberInfiniteTransition(label = "vinylSpin")
        val angle = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "vinylAngle",
        )
        remember(angle) { { angle.value } }
    } else {
        StillAngle
    }

    Box(
        modifier = modifier
            .width(size + peek)
            .height(size),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Peeking vinyl disc on the right
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(size * 0.90f)
                .graphicsLayer { rotationZ = rotation() },
        ) {
            val r = this.size.minDimension * 0.5f
            val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            // Disc body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF28282C), Color(0xFF101014), Color(0xFF1D1D22)),
                    center = center,
                    radius = r,
                ),
                radius = r,
                center = center,
            )
            // Subtle light sheen wedge so rotation is gently visible
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = -35f,
                sweepAngle = 55f,
                useCenter = true,
            )
            // Grooves
            listOf(0.84f, 0.72f, 0.60f).forEach { frac ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = r * frac,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            // Center artwork-tinted label & spindle hole
            drawCircle(color = accent, radius = r * 0.32f, center = center)
            drawCircle(color = Color(0xFF101014), radius = r * 0.08f, center = center)
        }

        // Front album sleeve
        val coverShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .size(size)
                .shadow(12.dp, coverShape, ambientColor = accent, spotColor = accent)
                .clip(coverShape),
        ) {
            if (artworkUrl != null) {
                AsyncImage(
                    model = artworkUrl.artworkAt(CARD_ART_PX),
                    contentDescription = fallbackTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                InitialTile(fallbackTitle, size, coverShape)
            }
        }
    }
}

// ── Floating Art Mosaic (Hero Spotlight) ────────────────────────────────────

/** No motion: the value an animation holds when it does not run. */
private val StillAngle: () -> Float = { 0f }

/** An offset of [x], and of [yDp] dp down, read at placement time. */
private fun Modifier.bobOffset(x: Dp, yDp: () -> Float): Modifier =
    offset { IntOffset(x.roundToPx(), yDp().dp.roundToPx()) }

/**
 * Compact, tilted collage of top album sleeves (squares) and top artist faces
 * (circles) floating in the corner of the Hero Spotlight banner.
 */
@Composable
internal fun StatsArtworkMosaic(
    albumUrls: List<String>,
    artistUrls: List<String>,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    val covers = remember(albumUrls) { albumUrls.distinct().take(2) }
    val faces = remember(artistUrls, covers) { artistUrls.distinct().filterNot { it in covers }.take(2) }
    if (covers.isEmpty() && faces.isEmpty()) return

    // The bob is read in the placement, so a frame of it moves the pictures
    // without a recomposition of the banner.
    val floatAnim: () -> Float = if (!reduceAnimation) {
        val inf = rememberInfiniteTransition(label = "mosaicFloat")
        val bob = inf.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(3_800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "mosaicBob",
        )
        remember(bob) { { bob.value } }
    } else {
        StillAngle
    }

    BoxWithConstraints(modifier = modifier.size(134.dp, 126.dp)) {
        // Back tilted album cover
        covers.getOrNull(1)?.let { url ->
            AsyncImage(
                model = url.artworkAt(CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .bobOffset(x = (-2).dp) { 2f - floatAnim() * 0.6f }
                    .size(58.dp)
                    .rotate(9f)
                    .shadow(8.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
            )
        }

        // Secondary artist portrait circle
        faces.getOrNull(1)?.let { url ->
            AsyncImage(
                model = url.artworkAt(CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .bobOffset(x = (-4).dp) { -4f + floatAnim() * 0.5f }
                    .size(44.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .border(1.5.dp, Color.White.copy(alpha = 0.40f), CircleShape),
            )
        }

        // Primary #1 album/song cover
        covers.firstOrNull()?.let { url ->
            AsyncImage(
                model = url.artworkAt(CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .bobOffset(x = 6.dp) { floatAnim() * 0.8f }
                    .size(82.dp)
                    .rotate(-5f)
                    .shadow(14.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(14.dp)),
            )
        }

        // Primary #1 artist face badge overlapping bottom-left/center
        faces.firstOrNull()?.let { url ->
            AsyncImage(
                model = url.artworkAt(CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .bobOffset(x = 54.dp) { -2f - floatAnim() * 0.7f }
                    .size(50.dp)
                    .shadow(10.dp, CircleShape)
                    .clip(CircleShape)
                    .border(2.dp, Color.White.copy(alpha = 0.72f), CircleShape),
            )
        }
    }
}
