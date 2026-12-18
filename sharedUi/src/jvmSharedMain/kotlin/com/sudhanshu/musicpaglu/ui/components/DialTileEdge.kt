package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.ceil
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp

/** How the dials' tiles are edged; kept with the rest of the dial layout in shared code. */
typealias DialTileStyle = com.sudhanshu.musicpaglu.data.settings.DialTileStyle

val LocalDialTileStyle = staticCompositionLocalOf { DialTileStyle.GLASS }

/**
 * The edge [DialTileStyle.GLASS] draws, handed down by the app, which owns the
 * glass. Without one, glass tiles fall back to the [DialTileStyle.EDGE] rim.
 */
val LocalDialTileGlassEdge = staticCompositionLocalOf<((Shape) -> Modifier)?> { null }

/**
 * How far past its cell a tile reaches on each side, set by the app: tiles
 * grow outward a little, their art filling them edge to edge. The same for
 * every [DialTileStyle], so all styles are the Glass style's size.
 */
val LocalDialTileOutset = staticCompositionLocalOf { 0.dp }

/**
 * The app's colour (the playing song's, the one picked in Settings, or the
 * Vibrant theme's), laid faintly into the Edge and Glass rims. Null for none.
 */
val LocalDialTileAccent = androidx.compose.runtime.compositionLocalOf<Color?> { null }

/**
 * A dial tile drawn [LocalDialTileOutset] past its cell on every side, the
 * cell itself, and so the grid, left where it was. Goes before the tile's
 * clip, so the clip grows with it.
 */
fun Modifier.dialTileOutset(): Modifier = composed {
    val outset = LocalDialTileOutset.current
    if (outset <= 0.dp) return@composed Modifier
    Modifier.layout { measurable, constraints ->
        val grow = outset.roundToPx()
        val placeable = measurable.measure(constraints.offset(2 * grow, 2 * grow))
        layout(
            (placeable.width - 2 * grow).coerceAtLeast(0),
            (placeable.height - 2 * grow).coerceAtLeast(0),
        ) {
            placeable.place(-grow, -grow)
        }
    }
}

/**
 * A graphics layer for a whole dial tile, [LocalDialTileOutset] included.
 * A layer laid over the cell alone ends at the cell: while it fades (alpha
 * under 1) it is drawn in a buffer of its own size, and the part of the tile
 * past the cell, its rounded corners and its rim, is cut off until the fade
 * ends. This one is the tile's full size; what is in it is the cell again,
 * which [dialTileOutset] then grows to fill it.
 */
fun Modifier.dialTileLayer(block: GraphicsLayerScope.() -> Unit): Modifier = composed {
    val outset = LocalDialTileOutset.current
    if (outset <= 0.dp) return@composed Modifier.graphicsLayer(block)
    Modifier
        .layout { measurable, constraints ->
            val grow = outset.roundToPx()
            val placeable = measurable.measure(constraints.offset(2 * grow, 2 * grow))
            layout(
                (placeable.width - 2 * grow).coerceAtLeast(0),
                (placeable.height - 2 * grow).coerceAtLeast(0),
            ) {
                placeable.place(-grow, -grow)
            }
        }
        .graphicsLayer(block)
        .layout { measurable, constraints ->
            val grow = outset.roundToPx()
            val placeable = measurable.measure(constraints.offset(-2 * grow, -2 * grow))
            layout(placeable.width + 2 * grow, placeable.height + 2 * grow) {
                placeable.place(grow, grow)
            }
        }
}

/**
 * Where a tile's title sits in from its bottom-left corner: 8dp in and 6dp
 * up, or, on a tile grown past its cell by [LocalDialTileOutset], closer to
 * the edge by more than the tile grew, so the title moves outward with it.
 */
fun Modifier.dialTileLabelPadding(): Modifier = composed {
    val outset = LocalDialTileOutset.current.coerceAtLeast(0.dp)
    padding(
        horizontal = (8.dp - outset * 1.5f).coerceAtLeast(4.dp),
        vertical = (6.dp - outset).coerceAtLeast(3.dp),
    )
}

/**
 * A dial tile's edge, as [LocalDialTileStyle] says: the hairline every
 * thumbnail has; a bevelled rim that catches the light — bright along the top,
 * fading down the sides, a faint return along the foot — with a soft sheen
 * just inside it; or liquid glass's rim, frosting the art along the edge without
 * bending it.
 */
fun Modifier.dialTileBorder(shape: Shape): Modifier = composed {
    val glassEdge = LocalDialTileGlassEdge.current
    val accent = LocalDialTileAccent.current
    when (LocalDialTileStyle.current) {
        DialTileStyle.NONE -> return@composed thumbnailBorder(shape)
        DialTileStyle.GLASS -> if (glassEdge != null) {
            return@composed glassEdge(shape).then(accent?.let { accentRim(shape, it) } ?: Modifier)
        }
        DialTileStyle.EDGE -> Unit
    }
    drawWithCache {
        val rimWidth = 1.5.dp.toPx()
        // Inset by half the stroke so the whole rim sits inside the clip.
        val outline = shape.createOutline(
            size.copy(width = size.width - rimWidth, height = size.height - rimWidth),
            layoutDirection,
            this,
        )
        val rim = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.55f),
            0.18f to Color.White.copy(alpha = 0.22f),
            0.5f to Color.White.copy(alpha = 0.07f),
            0.85f to Color.White.copy(alpha = 0.05f),
            1f to Color.White.copy(alpha = 0.16f),
        )
        val sheen = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.10f),
            0.12f to Color.Transparent,
        )
        onDrawWithContent {
            drawContent()
            drawRect(sheen)
            translate(rimWidth / 2f, rimWidth / 2f) {
                drawOutline(outline, rim, style = Stroke(rimWidth))
            }
        }
    }.then(accent?.let { accentRim(shape, it) } ?: Modifier)
}

/**
 * A soft, faint glow of [accent] from the tile's edge inward, over the Edge
 * or Glass rim: strongest at the edge and easing out to nothing a few dp in,
 * in many thin steps so it has no edge of its own.
 */
private fun Modifier.accentRim(shape: Shape, accent: Color): Modifier = drawWithCache {
    // Drawn once into a picture that every tile of the size shares: the
    // fourteen thin rings were drawn again on every frame for every tile, each
    // one rasterised on the CPU, and a swipe between dial pages ran at a third
    // of the screen's rate.
    val glow = AccentRimCache.picture(size, shape, accent, layoutDirection, this)
    onDrawWithContent {
        drawContent()
        if (glow != null) drawImage(glow)
    }
}

/** The accent glow pictures, by what they were drawn for: a few at most, one per tile size and colour. */
private object AccentRimCache {
    private val pictures = object : LinkedHashMap<List<Any>, ImageBitmap>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<List<Any>, ImageBitmap>?) = size > 6
    }

    fun picture(
        size: Size,
        shape: Shape,
        accent: Color,
        layoutDirection: LayoutDirection,
        density: Density,
    ): ImageBitmap? {
        val w = ceil(size.width).toInt()
        val h = ceil(size.height).toInt()
        if (w <= 0 || h <= 0) return null
        val key = listOf(w, h, shape, accent, layoutDirection, density.density)
        synchronized(pictures) { pictures[key]?.let { return it } }
        val picture = ImageBitmap(w, h)
        CanvasDrawScope().draw(density, layoutDirection, Canvas(picture), size) {
            val step = ACCENT_GLOW_DEPTH.toPx() / ACCENT_GLOW_STEPS
            // Each ring a little further in, each fainter, eased so the fade ends softly.
            for (i in 0 until ACCENT_GLOW_STEPS) {
                val inset = step * (i + 0.5f)
                val t = i / (ACCENT_GLOW_STEPS - 1f)
                val alpha = ACCENT_GLOW_ALPHA * (1f - t) * (1f - t)
                val outline = shape.createOutline(
                    size.copy(width = size.width - inset * 2f, height = size.height - inset * 2f),
                    layoutDirection,
                    density,
                )
                translate(inset, inset) { drawOutline(outline, accent.copy(alpha = alpha), style = Stroke(step)) }
            }
        }
        synchronized(pictures) { pictures[key] = picture }
        return picture
    }
}

/** How far in the accent glow reaches, in how many steps, and how strong it is at the edge. */
private val ACCENT_GLOW_DEPTH = 10.dp
private const val ACCENT_GLOW_STEPS = 14
private const val ACCENT_GLOW_ALPHA = 0.16f
