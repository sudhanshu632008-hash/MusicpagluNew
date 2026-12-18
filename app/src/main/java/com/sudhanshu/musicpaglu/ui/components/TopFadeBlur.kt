package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.EaseInOut
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * The run the fade needs below the bar to get from full blur to none without
 * the eye finding where it got there.
 *
 * Shortened from 120, then from 88: the blur is meant to belong to the top of
 * the screen, and at 88 the strip came to 167dp on a 1080p phone — over a fifth
 * of the display held under a blur that was only ever there to carry a 52dp
 * bar. It reads as a hazy band the page scrolls through rather than as glass
 * behind the bar.
 *
 * Shortening it is safe in the direction that used to be the problem. The
 * gradient is eased across the whole strip rather than across this run alone,
 * so a shorter strip decays to nothing *sooner in absolute distance*: the first
 * heading, which sits a fixed distance down the screen, ends up with less blur
 * behind it than before rather than more. What it costs is intensity over the
 * bar's own glyphs, which is why this cannot keep going — the tail still has to
 * reach nothing before the layer ends, or the layer's end is the edge the whole
 * fade exists to hide.
 */
private val FADE_RUN = 32.dp

/**
 * How much blur the fade reaches at its outer edge — short of all of it.
 *
 * The last quarter buys almost nothing visually and costs the most: a blur has
 * nothing to sample past the edge of its own layer, so the harder it is pushed
 * there the more of the layer is flat material colour rather than blurred
 * content, and the more that edge reads as a band of colour laid over the page.
 * Stopping at three quarters keeps the ramp and loses the band.
 */
private const val PEAK = 0.75f

/**
 * How dark the readability scrim starts, at the very top of the strip.
 *
 * Modest on purpose: it is there to give white glyphs a floor on a pale sleeve,
 * not to grey out the artwork. Anything heavier and the bar stops being a fade
 * over a picture and starts being a header with a picture behind it.
 */
private const val SCRIM_PEAK = 0.42f

/** Enough stops that the ramp does not band across a near-flat colour. */
private const val SCRIM_STOPS = 12

/**
 * The glass behind artwork-led top bars: full blur along the top edge, ramping
 * to nothing on the way down.
 *
 * A bar carrying a uniform pane is a rectangle sitting on the page, and its
 * bottom edge is a line drawn across whatever scrolls under it. That reads
 * worst on a detail page, whose artwork runs up under the status bar, but it
 * is the same hard edge on a feed. Ordinary pages now deliberately accept that
 * bounded pane and use [TopBarBlur]. Artwork-led pages, including Replay, now
 * use their own full-bleed background with no status-bar effect layered over
 * it, so this progressive variant is no longer mounted by the app chrome.
 *
 * Fading out instead leaves the title and back arrow something to be legible
 * against and the page nothing to be interrupted by.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun TopFadeBlur(
    hazeState: HazeState,
    /** What shows where the blur has nothing to sample: the page's own colour. */
    pageColor: Color,
    modifier: Modifier = Modifier,
) {
    // As upstream BitChord draws it: the page itself blurred, hardest at the
    // top edge and eased out to none, with no material, tint or scrim laid
    // over it, and the strip's own foot faded out so it ends on no line.
    // The material and the scrim this drew before turned the blur's sampling
    // into visible blocks of flat colour.
    // Kept in the Solid style too (which is "Reduce dynamic blur"): the header's
    // fade is part of the page's look, not one of the glass surfaces Solid
    // flattens. Settings › Performance's "Blur under the top bar" still
    // turns it off.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(topBarHeight() + UPSTREAM_FADE_RUN)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(UpstreamFootFade, blendMode = BlendMode.DstIn)
            }
            .hazeEffect(state = hazeState) {
                backgroundColor = pageColor
                tints = emptyList()
                blurRadius = UPSTREAM_BLUR_MAX
                noiseFactor = 0f
                inputScale = HazeInputScale.Fixed(0.33f)
                progressive = HazeProgressive.verticalGradient(
                    easing = EaseInOut,
                    startIntensity = 1f,
                    endIntensity = 0f,
                )
            },
    )
}

/** Upstream's figures: how far below the bar the blur runs out, and how strong it is at the top. */
private val UPSTREAM_FADE_RUN = 16.dp
private val UPSTREAM_BLUR_MAX = 24.dp

/** Where down the strip it starts handing over to the page beneath, as a fraction of its height. */
private const val UPSTREAM_FOOT_FADE_START = 0.6f
private const val UPSTREAM_FOOT_FADE_STOPS = 8

/** The strip's opacity: whole down to the start of its foot, then eased out to none. */
private val UpstreamFootFade = Brush.verticalGradient(
    colorStops = Array(UPSTREAM_FOOT_FADE_STOPS + 1) { i ->
        val t = i / UPSTREAM_FOOT_FADE_STOPS.toFloat()
        val at = UPSTREAM_FOOT_FADE_START + (1f - UPSTREAM_FOOT_FADE_START) * t
        at to Color.Black.copy(alpha = 1f - EaseInOut.transform(t))
    },
)

/**
 * The uniform glass used by ordinary top bars.
 *
 * Unlike [TopFadeBlur], this occupies only the status-bar inset and the 52dp
 * bar itself. Its material is deliberately identical to [FloatingBottomBar]'s
 * non-liquid-glass surface: the same regular Haze material, the same surface
 * colour and the same reduced-resolution sampling supplied by
 * [optimizedHazeEffect]. [FrostedTopBar] draws the hairline at its lower edge.
 *
 * Replay and artwork detail pages draw neither component and let their own
 * full-bleed background show through unchanged.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun TopBarBlur(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    // FrostedTopBar supplies the solid surface when dynamic blur is reduced.
    if (reduceDynamicBlur) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(topBarHeight())
            .optimizedHazeEffect(
                state = hazeState,
                style = HazeMaterials.regular(MaterialTheme.colorScheme.surface),
            ),
    )
}
