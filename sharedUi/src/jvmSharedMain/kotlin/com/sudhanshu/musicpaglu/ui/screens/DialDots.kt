package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The dots under Home's dial, with the Mixes Dial in them: a small triangle
 * to the left of the speed dial's round page dots, lit while the mixes are in
 * view (as a dot is lit for its page), dim otherwise. One row for the two
 * dials, the same on either, so it always says where the listener is.
 */

/** What the dots row knows of the two dials; kept by the Mixes Dial's pager. */
@Stable
class DialDots {
    /** The speed dial's own pages, which page leads the view, and how many stand side by side. */
    var pageCount by mutableIntStateOf(1)
    var current by mutableIntStateOf(0)
    var across by mutableIntStateOf(1)

    /** The speed dial's pages run on as one row of columns (a tablet's split window): one dot for all of them. */
    var continuous by mutableStateOf(false)

    /** The mixes are in view. */
    var onMixes by mutableStateOf(false)

    /** Where the speed dial keeps the row's room, from the top of the window (NaN until it is laid out). */
    var rowTop by androidx.compose.runtime.mutableFloatStateOf(Float.NaN)

    /** Turns to the mixes; turns the speed dial to a page. */
    var showMixes: () -> Unit = {}
    var leaveMixes: () -> Unit = {}
    var showDialPage: (Int) -> Unit = {}
}

/**
 * The row the dials draw their dots from, where the Mixes Dial is beside the
 * speed dial; null where it is not (the speed dial then has its own dots alone).
 * [speedDial] is true for the speed dial itself, which also reports its pages.
 */
class DialDotsSlot(val dots: DialDots, val speedDial: Boolean)

val LocalDialDots = compositionLocalOf<DialDotsSlot?> { null }

/** The dots row: the Mixes Dial's triangle, then a round dot for each of the speed dial's pages. */
@Composable
internal fun DialDotsRow(dots: DialDots, modifier: Modifier = Modifier) {
    val on = MaterialTheme.colorScheme.onBackground
    Row(
        horizontalArrangement = Arrangement.spacedBy(DIAL_DOT_GAP, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        val quiet = remember { MutableInteractionSource() }
        // The Mixes Dial: a soft triangle pointing left, to where the mixes are.
        // The row is only as tall as a dot; the triangle and the tap room stand
        // out of it, centred, rather than being squeezed into it.
        Box(
            Modifier
                .requiredSize(DIAL_DOT_TAP)
                .clickable(interactionSource = quiet, indication = null) { dots.showMixes() },
            contentAlignment = Alignment.Center,
        ) {
        // Drawn opaque in a layer that carries the dimness, so the fill and
        // the softening stroke over its edge are one shape, not a rim.
        Canvas(
            Modifier
                .requiredSize(DIAL_TRIANGLE)
                .graphicsLayer {
                    alpha = if (dots.onMixes) DOT_LIT else DOT_DIM
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                },
        ) {
            val path = mixesTrianglePath(size.width, size.height)
            drawPath(path, on)
            // A round join softens its corners.
            drawPath(path, on, style = Stroke(width = size.width * 0.18f, join = StrokeJoin.Round))
        }
        }
        if (dots.continuous) {
            // One dot for the whole dial, lit while it is in view.
            Box(
                Modifier
                    .requiredSize(DIAL_DOT_TAP)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        if (dots.onMixes) dots.leaveMixes() else dots.showDialPage(0)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(DIAL_DOT)
                        .clip(CircleShape)
                        .background(on.copy(alpha = if (dots.onMixes) DOT_DIM else DOT_LIT)),
                )
            }
        } else if (dots.pageCount > dots.across) {
            repeat(dots.pageCount) { index ->
                val lit = dialDotLit(index, dots.onMixes, dots.current, dots.across)
                Box(
                    Modifier
                        .requiredSize(DIAL_DOT_TAP)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (dots.onMixes) dots.leaveMixes()
                            dots.showDialPage(index)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(DIAL_DOT)
                            .clip(CircleShape)
                            .background(on.copy(alpha = if (lit) DOT_LIT else DOT_DIM)),
                    )
                }
            }
        }
    }
}

/**
 * Whether the speed dial's dot [index] is lit: its page is in view (one of the
 * [across] pages from [current]) and the mixes are not. Pure, for the tests.
 */
fun dialDotLit(index: Int, onMixes: Boolean, current: Int, across: Int): Boolean =
    !onMixes && index in current until current + across.coerceAtLeast(1)

/** The triangle's corners in a box [w] by [h]: its point at the left, its flat side at the right. Pure, for the tests. */
fun mixesTriangle(w: Float, h: Float): List<androidx.compose.ui.geometry.Offset> {
    val inset = w * 0.12f
    return listOf(
        androidx.compose.ui.geometry.Offset(inset, h / 2f),
        androidx.compose.ui.geometry.Offset(w - inset, inset),
        androidx.compose.ui.geometry.Offset(w - inset, h - inset),
    )
}

private fun mixesTrianglePath(w: Float, h: Float): Path = Path().apply {
    val (a, b, c) = mixesTriangle(w, h)
    moveTo(a.x, a.y)
    lineTo(b.x, b.y)
    lineTo(c.x, c.y)
    close()
}

/** The dots' size, the triangle's, the room each takes to be tapped, and the gap between them. */
private val DIAL_DOT = 6.dp
private val DIAL_TRIANGLE = 8.dp
private val DIAL_DOT_TAP = 12.dp
private val DIAL_DOT_GAP: Dp = 0.dp

/** How bright a lit and an unlit dot are. */
private const val DOT_LIT = 0.9f
private const val DOT_DIM = 0.3f