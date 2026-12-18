package com.sudhanshu.musicpaglu.ui.seasonal

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.sin
import kotlin.random.Random

/**
 * Snow falling behind the main tabs in the winter holidays (see [Seasons]),
 * with Seasonal Decorations on: small soft flakes in three depths, the far
 * ones smaller, slower and fainter, swaying a little as they fall. Quiet
 * enough that the page over it reads as before.
 *
 * Cheap by design: one Canvas in a layer of its own, the flakes in arrays
 * stepped by frame time (no object per flake, nothing allocated per frame),
 * and no frames at all while it is not on, the app is not in front, or
 * Battery Saver is on. [on] is the caller's say: the setting, the page, and
 * "Reduce animation" off.
 */
@Composable
fun SeasonalSnow(on: Boolean, modifier: Modifier = Modifier) {
    val season = remember { Seasons.now() }
    val forced = Seasons.forced
    val resumed by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val saver = rememberBatterySaver()
    val running = on && (season == Season.WINTER_HOLIDAYS || forced) &&
        resumed.isAtLeast(Lifecycle.State.RESUMED) && !saver
    AnimatedVisibility(
        visible = running,
        enter = fadeIn(tween(SNOW_FADE_MS)),
        exit = fadeOut(tween(SNOW_FADE_MS / 2)),
        modifier = modifier,
    ) {
        SnowCanvas()
    }
}

@Composable
private fun SnowCanvas() {
    val field = remember { SnowField(seed = SNOW_SEED) }
    // Read in the draw pass only: a frame of snow redraws the Canvas, and
    // nothing above it recomposes or is drawn again.
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(field) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) field.step(((now - last) / 1e9f).coerceAtMost(MAX_STEP_SECONDS))
                last = now
                frame = now
            }
        }
    }
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    // On a light page a cool grey-blue, faint; on a dark or coloured one, white.
    val ink = if (light) LIGHT_FLAKE else Color.White
    val strength = if (light) LIGHT_STRENGTH else DARK_STRENGTH
    Canvas(Modifier.fillMaxSize().graphicsLayer()) {
        frame // the frame's read, for the redraw
        field.size(size.width, size.height, density)
        for (i in 0 until field.count) {
            val depth = field.depth[i]
            drawCircle(
                color = ink.copy(alpha = FLAKE_ALPHA[depth] * strength),
                radius = FLAKE_RADIUS_DP[depth] * density,
                center = Offset(field.x[i] + sin(field.phase[i]) * field.sway[i], field.y[i]),
            )
        }
    }
}

/** Whether Battery Saver is on, following it as it changes. */
@Composable
private fun rememberBatterySaver(): Boolean {
    val context = LocalContext.current
    val power = remember(context) { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
    var saver by remember { mutableStateOf(power?.isPowerSaveMode == true) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                saver = power?.isPowerSaveMode == true
            }
        }
        context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return saver
}

/**
 * The flakes: where each is, how fast it falls, how far it sways. Held in
 * arrays, sized once for the most there can be, and stepped in place.
 * Deterministic for a [seed], for the tests.
 */
class SnowField(seed: Int) {
    private val random = Random(seed)
    val x = FloatArray(MAX_FLAKES)
    val y = FloatArray(MAX_FLAKES)
    val phase = FloatArray(MAX_FLAKES)
    val sway = FloatArray(MAX_FLAKES)
    private val fall = FloatArray(MAX_FLAKES)
    private val drift = FloatArray(MAX_FLAKES)
    private val swaySpeed = FloatArray(MAX_FLAKES)
    val depth = IntArray(MAX_FLAKES)

    /** How many flakes are in use: scaled to the area, see [flakesFor]. */
    var count = 0
        private set
    private var width = 0f
    private var height = 0f
    private var density = 1f

    /** Sets the field to a [width] by [height] px area; flakes are laid out afresh only when it changes. */
    fun size(width: Float, height: Float, density: Float) {
        if (width == this.width && height == this.height && density == this.density) return
        this.width = width
        this.height = height
        this.density = density
        count = flakesFor(width / density, height / density)
        for (i in 0 until count) spawn(i, y = random.nextFloat() * height)
    }

    /** Moves every flake on by [seconds]; one that has fallen past the foot starts again at the top. */
    fun step(seconds: Float) {
        if (count == 0) return
        for (i in 0 until count) {
            y[i] += fall[i] * seconds
            x[i] += drift[i] * seconds
            phase[i] += swaySpeed[i] * seconds
            val r = FLAKE_RADIUS_DP[depth[i]] * density
            if (y[i] - r > height) {
                spawn(i, y = -r)
            } else if (x[i] < -sway[i] - r) {
                x[i] += width + 2 * (sway[i] + r)
            } else if (x[i] > width + sway[i] + r) {
                x[i] -= width + 2 * (sway[i] + r)
            }
        }
    }

    private fun spawn(i: Int, y: Float) {
        val d = when {
            random.nextFloat() < FAR_SHARE -> 0
            random.nextFloat() < MID_SHARE -> 1
            else -> 2
        }
        depth[i] = d
        x[i] = random.nextFloat() * width
        this.y[i] = y
        fall[i] = (FALL_DP_PER_SECOND[d] * (0.8f + random.nextFloat() * 0.4f)) * density
        drift[i] = (random.nextFloat() - 0.5f) * DRIFT_DP_PER_SECOND * density
        sway[i] = (SWAY_DP_MIN + random.nextFloat() * (SWAY_DP_MAX - SWAY_DP_MIN)) * density
        swaySpeed[i] = 0.6f + random.nextFloat() * 0.9f
        phase[i] = random.nextFloat() * 6.2832f
    }

    companion object {
        /** The most flakes a field ever has, whatever its size. */
        const val MAX_FLAKES = 70

        /** The fewest, on the smallest screen. */
        const val MIN_FLAKES = 24

        /** One flake to about this many square dp: about 40 on a phone. */
        private const val DP2_PER_FLAKE = 9_000f

        /** How many flakes an area [widthDp] by [heightDp] gets. Pure, for the tests. */
        fun flakesFor(widthDp: Float, heightDp: Float): Int =
            ((widthDp * heightDp) / DP2_PER_FLAKE).toInt().coerceIn(MIN_FLAKES, MAX_FLAKES)
    }
}

/** Near, middle and far: the far ones smallest, slowest and faintest. */
private val FLAKE_RADIUS_DP = floatArrayOf(1.3f, 2.1f, 3.0f)
private val FLAKE_ALPHA = floatArrayOf(0.35f, 0.55f, 0.75f)
private val FALL_DP_PER_SECOND = floatArrayOf(16f, 26f, 40f)

/** How the flakes are shared between the depths: half far, then most of the rest middle. */
private const val FAR_SHARE = 0.5f
private const val MID_SHARE = 0.65f

private const val DRIFT_DP_PER_SECOND = 10f
private const val SWAY_DP_MIN = 4f
private const val SWAY_DP_MAX = 12f

/** How strong the flakes are on a dark or coloured page, and on a light one. */
private const val DARK_STRENGTH = 0.55f
private const val LIGHT_STRENGTH = 0.6f
private val LIGHT_FLAKE = Color(0xFF8FA5BD)

/** A frame's step is never longer than this: a stall does not throw the snow down the screen. */
private const val MAX_STEP_SECONDS = 0.05f

private const val SNOW_FADE_MS = 600
private const val SNOW_SEED = 1225
