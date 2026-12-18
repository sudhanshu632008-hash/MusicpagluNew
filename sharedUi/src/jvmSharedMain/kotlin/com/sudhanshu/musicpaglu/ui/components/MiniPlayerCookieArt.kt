package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/*
 * The circular mini player's cover, as Material's expressive players have it:
 * cut to a soft scalloped "cookie" that turns slowly clockwise while the song
 * plays; paused, the scallops smooth away to a plain circle and the turning
 * eases to a stop, and both come back as it plays again.
 */

/** The cover's scallops, and how deep they are while playing (a share of its radius). */
const val COOKIE_ART_LOBES = 9
const val COOKIE_ART_DEPTH = 0.07f

/** One turn of the cover while playing, in seconds. */
const val COOKIE_ART_TURN_S = 22f

/** How long the scallops take to smooth away or come back, and the turning to stop or start. */
const val COOKIE_ART_EASE_MS = 400

/**
 * The cover's edge at angle [theta] (radians), as a share of its largest
 * radius, with scallops [depth] deep (0 for a circle): the bumps touch the
 * cover's box, the dips go [depth] in.
 */
fun cookieArtRadius(theta: Float, depth: Float): Float =
    1f - depth * (1f - cos(COOKIE_ART_LOBES * theta)) / 2f

/** The cover's shape, scallops [depth] deep (a circle at 0), the scallops turned [angle] degrees clockwise. */
class CookieArtShape(private val depth: Float, private val angle: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = size.minDimension / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val path = Path()
        val steps = 180
        val turn = Math.toRadians(angle.toDouble()).toFloat()
        for (i in 0..steps) {
            val theta = (2.0 * Math.PI * i / steps).toFloat()
            // The shape turns; the picture under it does not.
            val rad = r * cookieArtRadius(theta - turn, depth)
            val x = cx + rad * cos(theta)
            val y = cy + rad * sin(theta)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean = other is CookieArtShape && other.depth == depth && other.angle == angle
    override fun hashCode(): Int = 31 * depth.hashCode() + angle.hashCode()
}

/** Where the cover is: how deep its scallops are and how far it has turned. */
@Stable
class CookieArtState {
    var depth by mutableFloatStateOf(0f)
    var angle by mutableFloatStateOf(0f)

    private var cachedShape: CookieArtShape? = null
    private var cachedDepth = Float.NaN

    /**
     * The cover's shape at rest (angle 0), for the current [depth]. The same
     * object for as long as the depth does not change, so the layer that is
     * cut to it makes its 181-point outline once, not on every frame of the
     * turn. [cookieArt] turns the layer instead.
     */
    fun restingShape(): CookieArtShape {
        val d = depth
        val cached = cachedShape
        if (cached != null && cachedDepth == d) return cached
        return CookieArtShape(d, 0f).also {
            cachedShape = it
            cachedDepth = d
        }
    }
}

/**
 * The cover's state for a song that is [playing]. While playing, it turns
 * (one turn in [COOKIE_ART_TURN_S]) with its scallops out; paused, the
 * scallops ease away and the turning eases to rest, its angle kept for the
 * next play. With [animate] off (Reduce animation) it does not turn: the
 * scallops are simply there while playing and gone while paused.
 */
@Composable
fun rememberCookieArt(playing: Boolean, animate: Boolean, active: Boolean = true): CookieArtState {
    // One cover state for the mini player, so the pill's stand-in on the
    // opening player and the flying cover wear the very same turn.
    val state = MiniCookieArt.state
    val depth = remember { Animatable(if (playing) COOKIE_ART_DEPTH else 0f) }
    val speed = remember { Animatable(0f) }
    LaunchedEffect(playing, animate, active) {
        val target = if (playing) COOKIE_ART_DEPTH else 0f
        // Not on screen (the app is in the background, or the player is over
        // the pill): no frame clock. The cover takes its end state at once and
        // turns again from the angle it had when it comes back.
        if (!animate || !active) {
            depth.snapTo(target)
            speed.snapTo(if (animate && playing) 360f / COOKIE_ART_TURN_S else 0f)
            state.depth = target
            return@LaunchedEffect
        }
        val spec = tween<Float>(COOKIE_ART_EASE_MS, easing = FastOutSlowInEasing)
        coroutineScope {
            launch { depth.animateTo(target, spec) { state.depth = value } }
            launch { speed.animateTo(if (playing) 360f / COOKIE_ART_TURN_S else 0f, spec) }
            // Turning: only while there is speed in it, so a paused cover costs nothing.
            var last = withFrameNanos { it }
            while (playing || speed.value > 0f || speed.isRunning) {
                val now = withFrameNanos { it }
                state.angle = (state.angle + speed.value * (now - last) / 1_000_000_000f) % 360f
                last = now
            }
        }
    }
    return state
}

/** The mini player's one cover state: driven by the mini player, read by whatever stands in for its cover. */
object MiniCookieArt {
    val state = CookieArtState()
}

/**
 * The cover cut to its cookie, the cookie turned and the picture upright; read
 * in the draw phase only. The outer layer is cut to the resting cookie and
 * turned; the inner layer turns the picture back by the same angle. This is
 * the same as a cookie turned by [CookieArtState.angle] over an upright
 * picture, but the outline is made only when the depth changes.
 */
fun Modifier.cookieArt(state: CookieArtState): Modifier = this
    .graphicsLayer {
        shape = state.restingShape()
        clip = true
        rotationZ = state.angle
    }
    .graphicsLayer { rotationZ = -state.angle }

/**
 * The edge of a rounded rectangle [halfW] by [halfH] (from its middle) with
 * corners [corner] round, along the ray at angle [theta] from its middle:
 * how far out it is.
 */
internal fun roundRectRadius(theta: Float, halfW: Float, halfH: Float, corner: Float): Float {
    val dx = kotlin.math.abs(cos(theta)).coerceAtLeast(1e-6f)
    val dy = kotlin.math.abs(sin(theta)).coerceAtLeast(1e-6f)
    val c = corner.coerceIn(0f, minOf(halfW, halfH))
    val toBox = minOf(halfW / dx, halfH / dy)
    val px = toBox * dx
    val py = toBox * dy
    if (px <= halfW - c || py <= halfH - c || c == 0f) return toBox
    // In a corner: where the ray meets the corner's circle.
    val cx = halfW - c
    val cy = halfH - c
    val along = dx * cx + dy * cy
    val disc = along * along - (cx * cx + cy * cy) + c * c
    return along + kotlin.math.sqrt(disc.coerceAtLeast(0f))
}

/**
 * The mini player's cover in flight, [rect] on screen: [mix] of the way
 * (0 at the mini player, 1 in the player) from the turning cookie of [state]
 * (its scallops smoothing out as it goes) to a rounded rectangle of [corner].
 * One outline all the way, so the cookie never turns into a plain circle
 * between one frame and the next.
 */
fun cookieFlightPath(path: Path, rect: androidx.compose.ui.geometry.Rect, corner: Float, state: CookieArtState, mix: Float) {
    path.rewind()
    val m = mix.coerceIn(0f, 1f)
    val halfW = rect.width / 2f
    val halfH = rect.height / 2f
    val r = minOf(halfW, halfH)
    val depth = state.depth * (1f - m)
    val turn = Math.toRadians(state.angle.toDouble()).toFloat()
    val cx = rect.center.x
    val cy = rect.center.y
    val steps = 180
    for (i in 0..steps) {
        val theta = (2.0 * Math.PI * i / steps).toFloat()
        val cookie = r * cookieArtRadius(theta - turn, depth)
        val box = roundRectRadius(theta, halfW, halfH, corner)
        val rad = cookie + (box - cookie) * m
        val x = cx + rad * cos(theta)
        val y = cy + rad * sin(theta)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}
