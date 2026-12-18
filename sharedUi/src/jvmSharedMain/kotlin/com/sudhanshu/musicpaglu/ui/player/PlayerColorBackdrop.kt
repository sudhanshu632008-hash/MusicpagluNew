package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.PlayerTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Player Blur Style's Color: the player's whole ground one flat colour, the
 * song's primary accent darkened ([playerColorBackground]). Drawn over the
 * mesh or the blurred cover (whichever the player has under it), so with
 * Color the ground is this and nothing else; clips and the cover stay on top.
 * Nothing at all for the other styles.
 */
@Composable
internal fun PlayerColorBackdrop(artworkUrl: String?, modifier: Modifier = Modifier) {
    val theme by PlayerSettings.playerTheme.collectAsStateWithLifecycle()
    if (theme != PlayerTheme.COLOR) return
    val accents = rememberWaveAccents(artworkUrl)
    // The colour the YT Music and Material You layouts draw their controls in.
    // Material You: the palette's accent as it is this frame ([SongPalette]).
    val shownPrimary = if (isMaterialYouPlayer()) MaterialYouSongColors.primary else null
    val controls = shownPrimary ?: lerp(accents.accent, accents.light, CONTROLS_LIGHT_SHARE)
    // Material You's dark controls get their own ground: see [controlsGround].
    val materialYou = isMaterialYouPlayer()
    val dark = materialYouDark()
    val target = remember(controls, materialYou, dark) { controlsGround(controls, materialYou, dark) }
    // Eased on its own only where the palette does not already ease it.
    val eased by animateColorAsState(target, tween(600, easing = FastOutSlowInEasing), label = "playerColorGround")
    val ground = if (shownPrimary != null) target else eased
    Box(modifier.drawBehind { drawRect(ground) })
}

/** What the player's full-screen ground is drawn as. */
enum class FullBackdropLayer { ARTWORK_BLUR, FLAT_COLOR }

/** The full-screen ground for [theme]: the blurred cover, or for Color one flat colour and nothing of the cover. */
fun fullBackdropLayer(theme: PlayerTheme): FullBackdropLayer =
    if (theme == PlayerTheme.COLOR) FullBackdropLayer.FLAT_COLOR else FullBackdropLayer.ARTWORK_BLUR

/** The cover the player is showing, as its backdrop was last asked for: what the Color ground takes its accent from. */
internal object PlayerColorArt {
    var url by androidx.compose.runtime.mutableStateOf<String?>(null)
}

/**
 * The Color style's ground for [controls] (the accent the controls are drawn
 * in): the same hue, a little less saturated, and dark: at most
 * [MAX_GROUND_LIGHTNESS], and always a good step darker than the controls
 * ([MIN_CONTROL_CONTRAST]), with white text on it at least [MIN_TEXT_CONTRAST].
 */
fun playerColorBackground(controls: Color): Color {
    val (h, s, l0) = hslOf(controls.copy(alpha = 1f))
    var l = min(l0 * 0.45f, MAX_GROUND_LIGHTNESS)
    val sat = (s * 0.85f).coerceIn(0f, 1f)
    var ground = Color.hsl(h, sat, l)
    var steps = 0
    while ((contrast(ground, controls) < MIN_CONTROL_CONTRAST || contrast(ground, Color.White) < MIN_TEXT_CONTRAST) &&
        l > 0.02f && steps < 40
    ) {
        l = max(0f, l - 0.02f)
        ground = Color.hsl(h, sat, l)
        steps++
    }
    return ground
}

/** The least contrast between the Color ground and the controls on it. */
const val MIN_CONTROL_CONTRAST: Float = 2.5f

/** The least contrast between the Color ground and white text: WCAG's 7:1 for small text. */
const val MIN_TEXT_CONTRAST: Float = 7f

private const val MAX_GROUND_LIGHTNESS = 0.22f
private const val CONTROLS_LIGHT_SHARE = 0.4f

private fun contrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
}

private fun hslOf(color: Color): Triple<Float, Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val mx = max(r, max(g, b))
    val mn = min(r, min(g, b))
    val l = (mx + mn) / 2f
    val d = mx - mn
    if (d == 0f) return Triple(0f, 0f, l)
    val s = (d / (1f - abs(2f * l - 1f))).coerceIn(0f, 1f)
    val h = when (mx) {
        r -> 60f * (((g - b) / d) % 6f)
        g -> 60f * ((b - r) / d + 2f)
        else -> 60f * ((r - g) / d + 4f)
    }
    return Triple((h + 360f) % 360f, s, l)
}
