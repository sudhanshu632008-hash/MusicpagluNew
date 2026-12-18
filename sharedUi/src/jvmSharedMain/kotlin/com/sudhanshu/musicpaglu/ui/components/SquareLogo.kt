package com.sudhanshu.musicpaglu.ui.components

import com.sudhanshu.musicpaglu.ui.screens.ARTIST_DIAL_PAGE_KEY
import com.sudhanshu.musicpaglu.ui.screens.SPEED_DIAL_PAGE_KEYS
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.exp
import kotlin.math.min

/** The logo is three squares across and four down, in a 3:4 box. */
const val SQUARE_LOGO_ASPECT = 3f / 4f

/** The logo's own grid: 44-unit squares with 10 between them, 152 x 206 over all. */
private const val LOGO_CELL = 44f
private const val LOGO_GAP = 10f

/** A square's corner: the speed dial tile's own, 10dp on a tile about 121dp across, at this size. */
private const val LOGO_CORNER = 3.6f
private const val LOGO_GRID_WIDTH = 3 * LOGO_CELL + 2 * LOGO_GAP
private const val LOGO_GRID_HEIGHT = 4 * LOGO_CELL + 3 * LOGO_GAP

/** How much of the box's height the grid fills; the rest is the margin round it. */
private const val LOGO_GRID_FILL = 11f / 12f

/** Columns and rows of the lit (true) and dim (false) squares that make the mark. */
private val LOGO_LIT = arrayOf(
    booleanArrayOf(true, true, true),
    booleanArrayOf(true, false, true),
    booleanArrayOf(true, true, true),
    booleanArrayOf(true, false, false),
)

private const val DIM_ALPHA = 0.2f

/** Every square in the grid, lit or not: 3 x 4. */
private const val LOGO_SQUARES = 12

/**
 * Where each edge square sits on the loop the spinner runs round, clockwise
 * from the top left: A1, B1, C1, C2, C3, C4, B4, A4, A3, A2. The two in the
 * middle (B2, B3) aren't on it (-1). Indexed by `row * 3 + column`.
 */
private val LOOP_POSITION = floatArrayOf(
    0f, 1f, 2f,
    9f, -1f, 3f,
    8f, -1f, 4f,
    7f, 6f, 5f,
)

private const val LOOP_LENGTH = 10f

/** Where the spinner comes to rest when a refresh ends: A3. */
private const val STOP_AT = 7f

/**
 * The order the squares light in as the logo builds itself back up, the same
 * as the launch splash's: A3, A4, B4, B3, B2, B1, C1. Each is `row * 3 + column`.
 */
private val BUILD_ORDER = intArrayOf(9, 6, 3, 0, 1, 2, 5, 8, 7)

/** One lap of the spinner. */
private const val SPIN_SECONDS = 1.1f

/** How far, in squares, the light trails behind the spinner's head: short, a single square's tail. */
private const val TRAIL_LENGTH = 0.8f

/** How long the logo takes to build itself back up after a refresh. */
private const val BUILD_MS = 9 * 85

private enum class LogoMode { Rest, Spin, Build }

/**
 * The app's mark, drawn as squares so it can come apart and go back together.
 *
 * At rest it is the logo: the lit squares solid, the others faint. Pulled down,
 * the squares light row by row from the top as [pullFraction] goes to 1. While
 * [refreshing], a single light runs clockwise round the edge of the grid; when
 * the refresh ends it carries on to A3, stops there, and the logo builds itself
 * back up from that square in the launch splash's order.
 */
@Composable
fun SquareLogo(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    refreshing: Boolean = false,
    pullFraction: () -> Float = { 0f },
) {
    var mode by remember { mutableStateOf(LogoMode.Rest) }
    var head by remember { mutableFloatStateOf(STOP_AT) }
    // How far the spin has taken over from the pulled squares, and how far the
    // logo has built itself back up.
    val spinIn = remember { Animatable(0f) }
    val built = remember { Animatable(1f) }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            if (mode != LogoMode.Spin) {
                mode = LogoMode.Spin
                launch {
                    spinIn.snapTo(0f)
                    spinIn.animateTo(1f, tween(180))
                }
            }
            var last = androidx.compose.runtime.withFrameNanos { it }
            while (true) {
                val now = androidx.compose.runtime.withFrameNanos { it }
                head = (head + (now - last) / 1_000_000_000f / SPIN_SECONDS * LOOP_LENGTH) % LOOP_LENGTH
                last = now
            }
        } else if (mode == LogoMode.Spin) {
            // On round to A3, then stop there.
            var last = androidx.compose.runtime.withFrameNanos { it }
            while (true) {
                val now = androidx.compose.runtime.withFrameNanos { it }
                val step = (now - last) / 1_000_000_000f / SPIN_SECONDS * LOOP_LENGTH
                last = now
                val left = ((STOP_AT - head) % LOOP_LENGTH + LOOP_LENGTH) % LOOP_LENGTH
                if (step >= left) {
                    head = STOP_AT
                    break
                }
                head = (head + step) % LOOP_LENGTH
            }
            built.snapTo(0f)
            mode = LogoMode.Build
            built.animateTo(1f, tween(BUILD_MS, easing = LinearEasing))
            mode = LogoMode.Rest
        }
    }

    Canvas(modifier = modifier.aspectRatio(SQUARE_LOGO_ASPECT)) {
        // Squares and gaps are whole pixels, so every square has the same
        // clean edge and every gap is the same width at any size.
        val unit = min(size.width / LOGO_GRID_WIDTH, size.height * LOGO_GRID_FILL / LOGO_GRID_HEIGHT)
        val cell = (LOGO_CELL * unit).roundToInt().coerceAtLeast(1).toFloat()
        val pitch = cell + (LOGO_GAP * unit).roundToInt().coerceAtLeast(1)
        val originX = ((size.width - (2 * pitch + cell)) / 2f).roundToInt().toFloat()
        val originY = ((size.height - (3 * pitch + cell)) / 2f).roundToInt().toFloat()
        val corner = CornerRadius(cell * LOGO_CORNER / LOGO_CELL)
        val pull = pullFraction().coerceIn(0f, 1f)
        val pullBlend = (pull * 5f).coerceIn(0f, 1f)
        val currentMode = mode
        val spin = spinIn.value
        val buildLit = 1f + built.value * (BUILD_ORDER.size - 1)

        for (row in 0 until 4) {
            for (col in 0 until 3) {
                val index = row * 3 + col
                val rest = if (LOGO_LIT[row][col]) 1f else DIM_ALPHA
                // Pulled: rows light from the top, A1 first, as the pull goes on.
                val pulled = DIM_ALPHA + (1f - DIM_ALPHA) * (pull * 12f - index).coerceIn(0f, 1f)
                val beforeSpin = rest + (pulled - rest) * pullBlend
                val alpha = when (currentMode) {
                    LogoMode.Rest -> beforeSpin
                    LogoMode.Spin -> {
                        val loopAt = LOOP_POSITION[index]
                        val spinning = if (loopAt < 0f) {
                            DIM_ALPHA
                        } else {
                            var behind = (head - loopAt) % LOOP_LENGTH
                            if (behind < 0f) behind += LOOP_LENGTH
                            DIM_ALPHA + (1f - DIM_ALPHA) * exp(-behind / TRAIL_LENGTH)
                        }
                        beforeSpin + (spinning - beforeSpin) * spin
                    }
                    LogoMode.Build -> {
                        val order = BUILD_ORDER.indexOf(index)
                        if (order < 0) {
                            DIM_ALPHA
                        } else {
                            DIM_ALPHA + (1f - DIM_ALPHA) * (buildLit - order).coerceIn(0f, 1f)
                        }
                    }
                }
                drawRoundRect(
                    color = color.copy(alpha = color.alpha * alpha),
                    topLeft = Offset(originX + col * pitch, originY + row * pitch),
                    size = Size(cell, cell),
                    cornerRadius = corner,
                )
            }
        }
    }
}

/** The mark's height at rest, in the list's first row. */
val HOME_LOGO_LARGE = 60.dp

/** The mark's width at rest: [HOME_LOGO_LARGE] high, in the logo's 3:4 grid. */
val HOME_LOGO_WIDTH = HOME_LOGO_LARGE * SQUARE_LOGO_ASPECT

/** Space the list reserves at its top for the mark, so the first section clears it. */
val HOME_LOGO_RESERVE = 72.dp

/**
 * The mark on Home: in the list's first row at rest, and there for both
 * dials; scrolled on past them, it rides up to the top left, level with the
 * account button, at the same size.
 *
 * Meant to be drawn above the top bar, which is why it is not part of the list:
 * the fade the bar lays over scrolled content would otherwise wash it out.
 * [topPadding] is the list's own top content padding, from which the mark's
 * two resting places are measured.
 */
/**
 * One bump for each square that fills as the page is pulled down, the same
 * count [SquareLogo] lights them by. Only on the way down: letting go, or the
 * pull springing back, stays quiet. Shared by Home's mark and Library's, so a
 * pull feels the same on both tabs.
 */
@Composable
fun LogoPullHaptics(refreshing: Boolean, pullFraction: () -> Float) {
    val haptics = rememberHaptics()
    val latestRefreshing by rememberUpdatedState(refreshing)
    val latestPullFraction by rememberUpdatedState(pullFraction)
    LaunchedEffect(Unit) {
        var filled = 0
        snapshotFlow { (latestPullFraction().coerceIn(0f, 1f) * LOGO_SQUARES).toInt() }
            .collect { now ->
                if (now > filled && !latestRefreshing) haptics.play(Haptic.Bump)
                filled = now
            }
    }
}

/**
 * The Dial mark's colour where the app's own colour is picked by hand (the
 * app does not match the playing song): null to wear the song's colour.
 */
val LocalLogoTint = androidx.compose.runtime.compositionLocalOf<Color?> { null }

/**
 * How far Home's mark has risen from its place at rest to its pinned place in
 * the top bar, 0 to 1, for what is laid out beside it (the category chips).
 */
fun homeMarkRise(listState: LazyListState, travelPx: Float, restPx: Float, lift: Float = 0f): Float {
    if (travelPx <= 0f) return lift.coerceIn(0f, 1f)
    val scrolled = homeMarkScrolled(listState, travelPx, restPx)
    return maxOf(scrolled / travelPx, lift).coerceIn(0f, 1f)
}

/**
 * How far the list has gone past where Home's mark rests, in px, for the mark
 * to rise by: measured from the page the list opens on (the speed dial, or the
 * artists' dial where it is the first). Measured from whichever dial page was
 * showing, the mark came down as the Artists page came up into view from the
 * feed, and went back up as that page took the mark up with it: a bump.
 */
internal fun homeMarkScrolled(listState: LazyListState, travelPx: Float, restPx: Float): Float {
    val visible = listState.layoutInfo.visibleItemsInfo
    val first = visible.firstOrNull { it.index <= 2 && it.key in SPEED_DIAL_PAGE_KEYS }
        ?: visible.firstOrNull { it.index <= 1 && it.key == ARTIST_DIAL_PAGE_KEY }
    return when {
        first != null -> restPx - first.offset
        listState.firstVisibleItemIndex == 0 -> listState.firstVisibleItemScrollOffset.toFloat()
        else -> travelPx
    }
}

@Composable
fun HomeStickyLogo(
    listState: LazyListState,
    topPadding: Dp,
    refreshing: Boolean,
    pullFraction: () -> Float,
    modifier: Modifier = Modifier,
    /**
     * A tap on the mark, or null for none. Home's mark takes one only while a
     * category filters the page: the tap goes back to the whole of Home.
     */
    onLogoClick: (() -> Unit)? = null,
    /** Drawn beside the mark and moving with it, e.g. the app's name. */
    trailing: @Composable RowScope.() -> Unit = {},
    /**
     * 0 to 1: how far up into its pinned place the mark is held whatever the
     * scroll, for a page whose title needs the room beside the mark (Home's
     * Artists page, under the category chips).
     */
    lift: () -> Float = { 0f },
) {
    // The Google theme: the top bar shows the pull (see [MarkPull]); the mark holds still.
    val pullIndicator = MarkPull.indicator
    val handsOff = pullIndicator != null
    if (!handsOff) LogoPullHaptics(refreshing = refreshing, pullFraction = pullFraction)
    // Where the mark sits at rest, and where it ends up pinned: centred on the
    // top bar, whose content is 52dp high with TopBarContentGap (12dp) below it.
    // It rides up there with the page but never shrinks.
    val restTop = topPadding - 20.dp
    val pinnedTop = topPadding - 12.dp - 26.dp - HOME_LOGO_LARGE / 2
    // As tall as the mark's lowest place reaches, so the mark is inside its
    // parent wherever it rides: a tap on it lands only there. Moved in
    // placement rather than in a graphics layer, so where it takes taps is
    // where it is drawn.
    Box(modifier.fillMaxWidth().height(restTop + HOME_LOGO_LARGE)) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .offset {
                val travel = (restTop - pinnedTop).toPx()
                // Measured from the page Home opens on (see homeMarkScrolled):
                // the mark rides up as the list leaves that page, to the place
                // the Artists page holds it at, and stays there over the feed.
                val rest = HOME_LOGO_RESERVE.toPx()
                val scrolled = homeMarkScrolled(listState, travel, rest)
                val held = maxOf(scrolled.coerceIn(0f, travel), travel * lift().coerceIn(0f, 1f))
                IntOffset(0, (restTop.toPx() - held).roundToInt())
            }
            // Clear of the account button on the right.
            .padding(start = PAGE_GUTTER, end = 84.dp)
            .height(HOME_LOGO_LARGE),
    ) {
        SquareLogo(
            // Wears the playing song's colour (or the colour picked for the
            // app); its own while nothing plays.
            // The Google theme: the song's first colour, as the player shows it.
            color = com.sudhanshu.musicpaglu.ui.player.googleSongColors()?.primary
                ?: LocalLogoTint.current ?: LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.onBackground,
            refreshing = refreshing && !handsOff,
            pullFraction = if (handsOff) ({ 0f }) else pullFraction,
            modifier = Modifier
                .fillMaxHeight()
                .then(
                    if (onLogoClick != null) {
                        Modifier.clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = onLogoClick,
                        )
                    } else {
                        Modifier
                    },
                ),
        )
        trailing()
    }
    // The Google theme: Material 3's indicator for the pull, out from under
    // the mark's row (and the category chips beside it, drawn over this layer).
    pullIndicator?.invoke(refreshing, pullFraction, restTop + HOME_LOGO_LARGE, Modifier.align(Alignment.TopCenter))
    }
}
