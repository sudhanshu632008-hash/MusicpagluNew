package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.ceil

/*
 * Material 3 Expressive's contained loading indicator, as an "I'm Feeling
 * Lucky" die: a rounded die that turns a quarter at a time on a 650 ms beat,
 * swelling to a cushion between beats, inside an orbit that turns once in
 * 4666 ms, its six pips gliding apart and together through the faces. When
 * the roll lands, the frame it is on is taken as it stands and sprung
 * (680 ms) to an upright face, so nothing jumps. All in the draw phase.
 */

/** One turn of the orbit, in ms. */
const val DIE_ORBIT_MS = 4666f

/** One beat of the die, in ms: four make its round of turns, six the pips' round. */
const val DIE_BEAT_MS = 650f

/** How long the die takes to spring to its face when the roll lands. */
const val DIE_SETTLE_MS = 680

/** The die's side as a share of the orbit's, and the orbit's of the tile''s shorter side. */
private const val DIE_SHARE = 0.64f
private const val ORBIT_SHARE = 0.7917f

/** A pip's side as a share of the die's; a pip's offsets below are percents of its own side. */
private const val PIP_SHARE = 0.20f

/** The die's corner at rest, and the cushion's two corners, as percents of its side. */
private const val CORNER_REST = 28f
private const val CORNER_WIDE = 42f
private const val CORNER_NARROW = 24f

/**
 * The spatial spring of the spec (damping 0.6, about 9.5% over), as the CSS
 * `linear()` it gives: points of (time, value) joined by straight lines.
 */
val DieSpring: Easing = PiecewiseEasing(
    floatArrayOf(0f, 0.03f, 0.07f, 0.12f, 0.18f, 0.25f, 0.33f, 0.42f, 0.49f, 0.58f, 0.68f, 0.78f, 0.88f, 0.95f, 1f),
    floatArrayOf(0f, 0.068f, 0.256f, 0.504f, 0.742f, 0.924f, 1.036f, 1.086f, 1.095f, 1.076f, 1.042f, 1.012f, 0.994f, 0.996f, 1f),
)

/** An easing through points ([times], [values]), straight between them. */
class PiecewiseEasing(private val times: FloatArray, private val values: FloatArray) : Easing {
    override fun transform(fraction: Float): Float {
        val f = fraction.coerceIn(0f, 1f)
        for (i in 1 until times.size) {
            if (f <= times[i]) {
                val span = times[i] - times[i - 1]
                val t = if (span > 0f) (f - times[i - 1]) / span else 1f
                return values[i - 1] + (values[i] - values[i - 1]) * t
            }
        }
        return values.last()
    }
}

/** The die's pose: its turn (degrees), its stretch, and its two corners (percents). */
data class DiePose(val angle: Float, val scaleX: Float, val scaleY: Float, val cornerA: Float, val cornerB: Float)

private val REST = DiePose(0f, 1f, 1f, CORNER_REST, CORNER_REST)
private fun cushion(angle: Float) = DiePose(angle, 0.9f, 1.07f, CORNER_WIDE, CORNER_NARROW)
private fun rest(angle: Float) = REST.copy(angle = angle)

/** The die's round of four quarter turns, as the spec's keyframes (percent of the round, pose). */
private val DIE_KEYS: List<Pair<Float, DiePose>> = listOf(
    0f to rest(0f), 6f to rest(0f), 14f to cushion(45f),
    25f to rest(90f), 31f to rest(90f), 39f to cushion(135f),
    50f to rest(180f), 56f to rest(180f), 64f to cushion(225f),
    75f to rest(270f), 81f to rest(270f), 89f to cushion(315f),
    100f to rest(360f),
)

/** The die's pose at [fraction] of its round, each step on [DieSpring], as CSS eases each keyframe. */
fun diePoseAt(fraction: Float): DiePose {
    val p = (fraction % 1f) * 100f
    for (i in 1 until DIE_KEYS.size) {
        val (t1, b) = DIE_KEYS[i]
        if (p <= t1) {
            val (t0, a) = DIE_KEYS[i - 1]
            val e = DieSpring.transform(if (t1 > t0) (p - t0) / (t1 - t0) else 1f)
            return DiePose(
                angle = a.angle + (b.angle - a.angle) * e,
                scaleX = a.scaleX + (b.scaleX - a.scaleX) * e,
                scaleY = a.scaleY + (b.scaleY - a.scaleY) * e,
                cornerA = a.cornerA + (b.cornerA - a.cornerA) * e,
                cornerB = a.cornerB + (b.cornerB - a.cornerB) * e,
            )
        }
    }
    return rest(360f)
}

/** Where each of the six pips stands on each face, in percents of a pip's side from the die's centre. */
val DIE_FACE_COORDS: Map<Int, List<Offset>> = mapOf(
    1 to List(6) { Offset(0f, 0f) },
    2 to listOf(o(-125, 125), o(125, -125), o(125, -125), o(-125, 125), o(-125, 125), o(125, -125)),
    3 to listOf(o(0, 0), o(-125, -125), o(0, 0), o(0, 0), o(125, 125), o(0, 0)),
    4 to listOf(o(-125, 125), o(-125, -125), o(125, -125), o(-125, 125), o(125, 125), o(125, -125)),
    5 to listOf(o(0, 0), o(-125, -125), o(125, -125), o(-125, 125), o(125, 125), o(0, 0)),
    6 to listOf(o(-125, 0), o(-125, -125), o(125, -125), o(-125, 125), o(125, 125), o(125, 0)),
)

private fun o(x: Int, y: Int) = Offset(x.toFloat(), y.toFloat())

/** Each pip's six stops through its round (1, 5, 3, 6, 2, 4 and home), held a while at each. */
private val PIP_STOPS: List<List<Offset>> = listOf(
    listOf(o(0, 0), o(0, 0), o(0, 0), o(-125, 0), o(-125, 125), o(-125, 125)),
    listOf(o(0, 0), o(-125, -125), o(-125, -125), o(-125, -125), o(125, -125), o(-125, -125)),
    listOf(o(0, 0), o(125, -125), o(0, 0), o(125, -125), o(125, -125), o(125, -125)),
    listOf(o(0, 0), o(-125, 125), o(0, 0), o(-125, 125), o(-125, 125), o(-125, 125)),
    listOf(o(0, 0), o(125, 125), o(125, 125), o(125, 125), o(-125, 125), o(125, 125)),
    listOf(o(0, 0), o(0, 0), o(0, 0), o(125, 0), o(125, -125), o(125, -125)),
)

/** The pips' keyframe times: each stop held from its start to 7% later, then the glide to the next. */
private val PIP_TIMES = floatArrayOf(0f, 7f, 16.67f, 23.67f, 33.33f, 40.33f, 50f, 57f, 66.67f, 73.67f, 83.33f, 90.33f, 100f)

/** Pip [index]'s place at [fraction] of the pips' round, each glide on [DieSpring]. */
fun pipAt(index: Int, fraction: Float): Offset {
    val stops = PIP_STOPS[index]
    val keys = List(13) { k -> if (k == 12) Offset.Zero else stops[k / 2] }
    val p = (fraction % 1f) * 100f
    for (i in 1 until PIP_TIMES.size) {
        if (p <= PIP_TIMES[i]) {
            val t0 = PIP_TIMES[i - 1]
            val t1 = PIP_TIMES[i]
            val e = DieSpring.transform(if (t1 > t0) (p - t0) / (t1 - t0) else 1f)
            return keys[i - 1] + (keys[i] - keys[i - 1]) * e
        }
    }
    return Offset.Zero
}

/**
 * Where a landing turns to: on, from the orbit's [orbit] and the die's [die]
 * angles, to the next upright (a multiple of 180 degrees, every face reading
 * the same at both) at least 20 degrees ahead; the orbit takes a quarter of
 * the way, the die the rest. Returns the orbit's and the die's angles.
 */
fun dieSettleTarget(orbit: Float, die: Float): Pair<Float, Float> {
    val total = orbit + die
    val target = ceil((total + 20f) / 180f) * 180f
    val delta = target - total
    return (orbit + delta * 0.25f) to (die + delta * 0.75f)
}

/**
 * The die itself, filling the tile it is put in: [body] for the die, [pip]
 * for its pips (the tile's own fill). While [rolling] it turns and its pips
 * glide; let go, it springs to [face]. With [animate] off (Reduce animation)
 * it is the face, still.
 */
@Composable
internal fun ExpressiveLuckyDie(
    rolling: Boolean,
    face: Int,
    body: Color,
    pip: Color,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    // The live frame: the orbit's and the die's turns, the die's pose and the pips.
    var orbit by remember { mutableFloatStateOf(0f) }
    var pose by remember { mutableStateOf(rest(0f)) }
    var pips by remember { mutableStateOf(DIE_FACE_COORDS.getValue(face.coerceIn(1, 6))) }
    val currentFace by rememberUpdatedState(face.coerceIn(1, 6))
    val settle = remember { Animatable(1f) }
    // Settles only after a roll: put up at rest, it is simply the face.
    var rolled by remember { mutableStateOf(false) }
    LaunchedEffect(rolling, animate) {
        if (!animate) {
            orbit = 0f
            pose = rest(0f)
            pips = DIE_FACE_COORDS.getValue(currentFace)
            return@LaunchedEffect
        }
        if (!rolling && !rolled) {
            pips = DIE_FACE_COORDS.getValue(currentFace)
            return@LaunchedEffect
        }
        if (rolling) {
            rolled = true
            // On from where it stands: the turns go on from the face's, and the
            // pips leave it over the first beat rather than jumping home.
            val orbitFrom = orbit
            val dieFrom = pose.angle
            val pipsFrom = pips
            val start = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val ms = (now - start) / 1_000_000f
                orbit = orbitFrom + ms / DIE_ORBIT_MS * 360f
                val round = diePoseAt(ms / (DIE_BEAT_MS * 4f))
                pose = round.copy(angle = dieFrom + round.angle)
                val leave = (ms / DIE_BEAT_MS).coerceIn(0f, 1f)
                pips = List(6) { i ->
                    val live = pipAt(i, ms / (DIE_BEAT_MS * 6f))
                    pipsFrom[i] + (live - pipsFrom[i]) * leave
                }
            }
        } else {
            // The frame as it stands, sprung to the upright face.
            val orbitFrom = orbit
            val poseFrom = pose
            val pipsFrom = pips
            val (orbitTo, dieTo) = dieSettleTarget(orbitFrom, poseFrom.angle)
            val pipsTo = DIE_FACE_COORDS.getValue(currentFace)
            settle.snapTo(0f)
            settle.animateTo(1f, tween(DIE_SETTLE_MS, easing = LinearEasing)) {
                val e = DieSpring.transform(value)
                orbit = orbitFrom + (orbitTo - orbitFrom) * e
                pose = DiePose(
                    angle = poseFrom.angle + (dieTo - poseFrom.angle) * e,
                    scaleX = poseFrom.scaleX + (1f - poseFrom.scaleX) * e,
                    scaleY = poseFrom.scaleY + (1f - poseFrom.scaleY) * e,
                    cornerA = poseFrom.cornerA + (CORNER_REST - poseFrom.cornerA) * e,
                    cornerB = poseFrom.cornerB + (CORNER_REST - poseFrom.cornerB) * e,
                )
                pips = List(6) { i -> pipsFrom[i] + (pipsTo[i] - pipsFrom[i]) * e }
            }
        }
    }
    // A face picked while it stands still (Reduce animation, or a new face at rest).
    LaunchedEffect(face, animate) { if (!animate) pips = DIE_FACE_COORDS.getValue(currentFace) }
    val path = remember { Path() }
    Canvas(modifier) {
        val orbitSide = size.minDimension * ORBIT_SHARE
        val side = orbitSide * DIE_SHARE
        val pipSide = side * PIP_SHARE
        val c = center
        rotate(orbit, c) {
            rotate(pose.angle, c) {
                scale(pose.scaleX, pose.scaleY, c) {
                    val a = CornerRadius(side * pose.cornerA / 100f)
                    val b = CornerRadius(side * pose.cornerB / 100f)
                    path.reset()
                    path.addRoundRect(
                        RoundRect(
                            left = c.x - side / 2f,
                            top = c.y - side / 2f,
                            right = c.x + side / 2f,
                            bottom = c.y + side / 2f,
                            topLeftCornerRadius = a,
                            topRightCornerRadius = b,
                            bottomRightCornerRadius = a,
                            bottomLeftCornerRadius = b,
                        ),
                    )
                    drawPath(path, body)
                    pips.forEach { at ->
                        drawCircle(pip, radius = pipSide / 2f, center = c + at * (pipSide / 100f))
                    }
                }
            }
        }
    }
}

// ── The tile: a six-lobed cookie, turning ───────────────────────────────

/** The tile's lobes, and how deep the notches between them go (a share of the radius). */
const val TILE_LOBES = 6
// As shallow as the reference's: its notches come in about 7% of the radius.
const val TILE_NOTCH_DEPTH = 0.08f

/** One turn of the tile at rest, and while the die rolls, in seconds. */
const val TILE_TURN_REST_S = 50f
// 75% faster than the first 3.5 s a turn.
const val TILE_TURN_ROLL_S = 3.5f / 1.75f

/** How long the tile takes to speed up for a roll, or slow back down after. */
const val TILE_SPEED_RAMP_MS = 900

/**
 * The tile's edge at angle [theta] (radians), as a share of its largest
 * radius: wide round lobes, at full radius where they touch the tile's box,
 * and short shallow notches between them (the notch eased in by squaring, so
 * the lobes stay broad).
 */
fun tileCookieRadius(theta: Float): Float {
    val wave = (1f - kotlin.math.cos(TILE_LOBES * theta)) / 2f
    return 1f - TILE_NOTCH_DEPTH * wave * wave
}

/** The tile's turning speed, in degrees a second, at rest or rolling. */
fun tileSpinSpeed(rolling: Boolean): Float = 360f / if (rolling) TILE_TURN_ROLL_S else TILE_TURN_REST_S

/**
 * The speed [fraction] of the way through a ramp from [from] to [to] (degrees
 * a second), on Material's standard ease: it only ever moves toward [to].
 */
fun tileSpeedRamp(from: Float, to: Float, fraction: Float): Float =
    from + (to - from) * androidx.compose.animation.core.FastOutSlowInEasing.transform(fraction.coerceIn(0f, 1f))

/**
 * The Google theme's die tile: a six-lobed cookie of [fill] in its box,
 * always turning very slowly clockwise, faster while [rolling], the speed
 * eased between the two and the angle carried on from it so it never jumps.
 * Still with [animate] off (Reduce animation).
 */
@Composable
internal fun ExpressiveDieTile(fill: Color, rolling: Boolean, animate: Boolean, modifier: Modifier = Modifier) {
    var angle by remember { mutableFloatStateOf(0f) }
    var speed by remember { mutableFloatStateOf(tileSpinSpeed(false)) }
    val currentRolling by rememberUpdatedState(rolling)
    // Turning only while someone can see it: not with the app in the
    // background or Now Playing over Home. It keeps its angle meanwhile.
    val running = animate && com.sudhanshu.musicpaglu.ui.rememberIsForeground() && LocalArtworkMotion.current
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        var from = speed
        var target = tileSpinSpeed(currentRolling)
        var rampStart = last
        while (true) {
            val now = withFrameNanos { it }
            val wanted = tileSpinSpeed(currentRolling)
            if (wanted != target) {
                // A new speed asked for: the ramp goes on from the speed it has now.
                from = speed
                target = wanted
                rampStart = now
            }
            val ramp = (now - rampStart) / 1_000_000f / TILE_SPEED_RAMP_MS
            speed = tileSpeedRamp(from, target, ramp)
            angle = (angle + speed * (now - last) / 1_000_000_000f) % 360f
            last = now
        }
    }
    // The outline does not change as the tile turns, so it is made once for
    // each size, and the turn is a layer rotation: no new path, and no new
    // draw of it, on each frame.
    val path = remember { Path() }
    val pathSize = remember { floatArrayOf(-1f, -1f) }
    Canvas(
        modifier.graphicsLayer {
            rotationZ = if (animate) angle else 0f
        },
    ) {
        if (pathSize[0] != size.width || pathSize[1] != size.height) {
            pathSize[0] = size.width
            pathSize[1] = size.height
            val r = size.minDimension / 2f
            val c = center
            path.reset()
            val steps = 144
            for (i in 0..steps) {
                val theta = (2.0 * Math.PI * i / steps).toFloat()
                val rad = r * tileCookieRadius(theta)
                val x = c.x + rad * kotlin.math.cos(theta)
                val y = c.y + rad * kotlin.math.sin(theta)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
        }
        drawPath(path, fill)
    }
}