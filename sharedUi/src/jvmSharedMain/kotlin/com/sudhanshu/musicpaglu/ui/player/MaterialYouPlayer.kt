package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.PlayerLayout
import com.sudhanshu.musicpaglu.sharedui.resources.*
import com.sudhanshu.musicpaglu.ui.components.PlayPauseGlyph
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

// The Material You player: the YT Music layout with these differences. The
// layout reads [isMaterialYouPlayer] where it differs, so nothing is copied.

/** Whether the player is in its Material You layout. */
@Composable
internal fun isMaterialYouPlayer(): Boolean {
    val layout by PlayerSettings.playerLayout.collectAsStateWithLifecycle()
    return layout == PlayerLayout.MATERIAL_YOU
}

// ── The play button's two shapes ─────────────────────────────────────────

/**
 * A squircle's radius at [theta] (radians), 1 across its flat sides: the
 * superellipse |x|^n + |y|^n = 1. [n] 4 gives the soft, continuous corners of
 * Material You's rounded square.
 */
fun squircleRadius(theta: Float, n: Float = SQUIRCLE_POWER): Float {
    val c = abs(cos(theta)).pow(n)
    val s = abs(sin(theta)).pow(n)
    return 1f / (c + s).pow(1f / n)
}

/**
 * The 12-sided cookie's radius at [theta]: round lobes and round valleys,
 * [depth] of the radius deep, peaking at 1.
 */
fun cookieRadius(theta: Float, lobes: Int = COOKIE_LOBES, depth: Float = COOKIE_DEPTH): Float =
    1f - depth * (0.5f - 0.5f * cos(lobes * theta))

/**
 * The play button's outline at [theta], [morph] of the way from the squircle
 * (0, paused) to the cookie (1, playing), as a share of half its box. Each
 * fills its box (the box itself grows with the morph: see [playButtonSizeDp]).
 */
fun playShapeRadius(theta: Float, morph: Float): Float {
    val t = morph.coerceIn(0f, 1f)
    val square = squircleRadius(theta) * SQUIRCLE_SCALE
    return square + (cookieRadius(theta) - square) * t
}

/**
 * Where a spin stops when the music does: the next upright angle on the way
 * round (clockwise), a quarter turn at most, so the squircle lands square.
 */
fun uprightAfter(degrees: Float): Float = ceil(degrees / 90f) * 90f

/** How far the cookie turns while playing, in degrees per second: one turn in [SPIN_SECONDS]. */
const val SPIN_DEGREES_PER_SECOND: Float = 360f / 14f

/** The corners of the four shaped controls, as percents: top start, top end, bottom end, bottom start. */
data class ControlCorners(val topStart: Int, val topEnd: Int, val bottomEnd: Int, val bottomStart: Int) {
    fun shape(): RoundedCornerShape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)
}

enum class MaterialYouControl { SHUFFLE, PREVIOUS, NEXT, REPEAT }

/**
 * Each control's corners: previous and next are rounded squares; shuffle and
 * repeat are too, with their outer side (shuffle's start, repeat's end)
 * rounded all the way, so the row reads as a pair of pills round the middle.
 */
fun materialYouCorners(control: MaterialYouControl): ControlCorners = when (control) {
    MaterialYouControl.PREVIOUS, MaterialYouControl.NEXT ->
        ControlCorners(SQUARE_CORNER, SQUARE_CORNER, SQUARE_CORNER, SQUARE_CORNER)
    MaterialYouControl.SHUFFLE -> ControlCorners(50, SQUARE_CORNER, SQUARE_CORNER, 50)
    MaterialYouControl.REPEAT -> ControlCorners(SQUARE_CORNER, 50, 50, SQUARE_CORNER)
}

/**
 * The ink for a glyph or a word on [fill], "colour flipped": the fill's own
 * hue, very dark on a light fill and very light on a dark one (whichever of
 * the two stands further from the fill), pushed on toward black or white
 * until it is at least [MIN_INK_CONTRAST] from the fill.
 */
fun tonalInk(fill: Color): Color {
    val solid = fill.copy(alpha = 1f)
    val (h, s, _) = hslTriple(solid)
    val dark = Color.hsl(h, (s * 0.8f).coerceIn(0f, 0.7f), 0.15f)
    val light = Color.hsl(h, (s * 0.5f).coerceIn(0f, 0.6f), 0.94f)
    val darkWins = inkContrast(dark, solid) >= inkContrast(light, solid)
    var ink = if (darkWins) dark else light
    val pole = if (darkWins) Color.Black else Color.White
    var steps = 0
    while (inkContrast(ink, solid) < MIN_INK_CONTRAST && steps < 10) {
        ink = androidx.compose.ui.graphics.lerp(ink, pole, 0.35f)
        steps++
    }
    if (inkContrast(ink, solid) >= MIN_INK_CONTRAST) return ink
    // A fill of middling brightness can be one that only the other ink clears:
    // pushed to its pole and still short, the first one gives way to it.
    var other = if (darkWins) light else dark
    val otherPole = if (darkWins) Color.White else Color.Black
    steps = 0
    while (inkContrast(other, solid) < MIN_INK_CONTRAST && steps < 10) {
        other = androidx.compose.ui.graphics.lerp(other, otherPole, 0.35f)
        steps++
    }
    return if (inkContrast(other, solid) > inkContrast(ink, solid)) other else ink
}

/** The least contrast between a control's fill and its glyph or word: WCAG's 4.5:1 for text. */
const val MIN_INK_CONTRAST: Float = 4.5f

/** WCAG's contrast ratio between [a] and [b]. */
fun inkContrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

internal fun hslTriple(color: Color): Triple<Float, Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val mx = maxOf(r, g, b)
    val mn = minOf(r, g, b)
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

/**
 * The second line of words on [fill] (a menu's subtitles): the fill's own hue,
 * a dark shade of it on a bright fill and a light one on a dark fill (as
 * [tonalInk] picks), not grey, and still [MIN_INK_CONTRAST] from the fill.
 */
fun accentSubtext(fill: Color): Color {
    val solid = fill.copy(alpha = 1f)
    val (h, s, _) = hslTriple(solid)
    val darkWords = tonalInk(solid).luminance() < solid.luminance()
    val sat = if (s < 0.08f) s else s.coerceIn(0.45f, 0.85f)
    return readableOn(Color.hsl(h, sat, if (darkWords) 0.32f else 0.80f), solid, MIN_INK_CONTRAST)
}

/**
 * [color] moved in lightness (its hue kept) away from [fill] until the two are
 * [min] apart: darker on a light fill, lighter on a dark one.
 */
fun readableOn(color: Color, fill: Color, min: Float): Color {
    val solid = fill.copy(alpha = 1f)
    val (h, s, l0) = hslTriple(color.copy(alpha = 1f))
    val darker = solid.luminance() > 0.18f
    var l = l0
    var out = color.copy(alpha = 1f)
    var steps = 0
    while (inkContrast(out, solid) < min && steps < 40) {
        l = (if (darker) l - 0.025f else l + 0.025f).coerceIn(0f, 1f)
        out = Color.hsl(h, s, l)
        steps++
        if (l <= 0f || l >= 1f) break
    }
    return out
}

/**
 * The second lines of words (an artist, a count, a caption) on [fill] in
 * Material You: the player's second accent, moved in lightness (its hue
 * kept) until it reads at [MIN_INK_CONTRAST] on the fill. For the queue and
 * the "…" menu's pages.
 */
@Composable
fun materialYouSubtextFor(fill: Color): Color {
    val song = MaterialYouSongColors.secondary
    if (song != null) return remember(fill, song) { readableOn(song, fill, MIN_INK_CONTRAST) }
    val palette = rememberArtworkColors(PlayerColorArt.url)
    return remember(fill, palette) { secondAccentSubtext(fill, palette.art + palette.colors) }
}

/**
 * The song's second accent as the Material You player shows it, eased from
 * one song's to the next's: written by the player ([rememberSongSecondary]),
 * read by every piece drawn in it (the play button, the queue's second lines,
 * the "…" menu's marks, the squiggle), so they all change together in one
 * smooth step. Null before the player has shown.
 */
internal object MaterialYouSongColors {
    /** The song's second colour as it is on screen this frame: see [SongPalette]. */
    val secondary: Color? get() = SongPalette.shown?.secondary

    /** The song's first colour, the buttons' and chips' accent, as it is on screen this frame. */
    val primary: Color? get() = SongPalette.shown?.primary
}

/** How long the second accent takes from one song's to the next's: as long as the accent itself. */
const val SONG_COLOR_FADE_MS = 900

/**
 * The second accent for the controls' [accent]: the cover's second colour
 * ([squiggleSecondary]) eased toward each new target from where it is now,
 * so a target that changes again before it lands is followed, never jumped to.
 */
@Composable
internal fun rememberSongSecondary(accent: Color, reduceAnimation: Boolean): Color {
    val palette = rememberArtworkColors(PlayerColorArt.url)
    val target = remember(accent, palette) { squiggleSecondary(accent, palette.art + palette.colors) }
    val spec: androidx.compose.animation.core.AnimationSpec<Color> =
        if (reduceAnimation) androidx.compose.animation.core.snap() else tween(SONG_COLOR_FADE_MS, easing = FastOutSlowInEasing)
    return animateColorAsState(target, spec, label = "songSecondary").value
}

/** See [materialYouSubtextFor]. Pure, for the tests: [swatches] are the cover's colours. */
fun secondAccentSubtext(fill: Color, swatches: List<Color>): Color =
    readableOn(squiggleSecondary(fill, swatches), fill, MIN_INK_CONTRAST)

/** The queue's second lines, where a layout sets them (Material You); null keeps the player's faded ink. */
internal val LocalQueueSubtext = androidx.compose.runtime.compositionLocalOf<Color?> { null }

/** The least contrast for a checkmark, a switch or a button's fill against a menu's fill: 3:1. */
const val MIN_MARK_CONTRAST: Float = 3f

/**
 * The second accent on the Material You "…" menu of [fill]: the player's own
 * (its cover's second colour, as the play button has it), moved in lightness
 * until it stands at least [MIN_MARK_CONTRAST] from the menu's fill, for the
 * checkmarks and the button at the foot of a page.
 */
@Composable
fun materialYouSecondaryFor(fill: Color): Color {
    val song = MaterialYouSongColors.secondary
    if (song != null) return remember(fill, song) { readableOn(song, fill, MIN_MARK_CONTRAST) }
    val palette = rememberArtworkColors(PlayerColorArt.url)
    return remember(fill, palette) {
        readableOn(squiggleSecondary(fill, palette.art + palette.colors), fill, MIN_MARK_CONTRAST)
    }
}

// ── The colour scheme ───────────────────────────────────────────────────

/**
 * Whether Material You is in its dark scheme here: the controls, the queue,
 * the chips and the "…" menu a DARK tone of the song's accent
 * ([materialYouDeep]) with light words, as Material's own dark theme fills its
 * containers; otherwise the bright accent itself with dark words. From the
 * listener's Material You Colors setting (Match App, Dark or Light); Match App
 * takes the app's theme, and with the System theme the phone's dark or light.
 * Every fill below takes this as its `dark`, so the setting turns them all.
 */
@Composable
fun materialYouDark(): Boolean {
    val scheme by PlayerSettings.materialYouScheme.collectAsStateWithLifecycle()
    val appDark by PlayerSettings.appThemeDark.collectAsStateWithLifecycle()
    val phoneDark = androidx.compose.foundation.isSystemInDarkTheme()
    return com.sudhanshu.musicpaglu.data.settings.materialYouSchemeIsDark(scheme, appDark ?: phoneDark)
}

/** The lightness a dark fill starts at, before it is darkened for its light words. */
const val DEEP_LIGHTNESS: Float = 0.28f

/** How far white must stand from a dark fill, so its light words (a tint, not pure white) read at 4.5:1. */
const val DEEP_MIN_WHITE_CONTRAST: Float = 5.5f

/** The least step between the play button's fill and the other buttons', and the Color ground and the controls. */
const val MIN_FILL_STEP: Float = 1.3f

/**
 * A dark tone of [color]: its hue, most of its saturation (kept between 45%
 * and 80%, so it is clearly coloured, not grey; a grey stays grey), at
 * [DEEP_LIGHTNESS], darkened until white stands [DEEP_MIN_WHITE_CONTRAST] from it.
 */
fun materialYouDeep(color: Color): Color {
    val (h, s, _) = hslTriple(color.copy(alpha = 1f))
    val sat = if (s < 0.08f) s else s.coerceIn(0.45f, 0.8f)
    var l = DEEP_LIGHTNESS
    var out = Color.hsl(h, sat, l)
    while (inkContrast(Color.White, out) < DEEP_MIN_WHITE_CONTRAST && l > 0.08f) {
        l -= 0.01f
        out = Color.hsl(h, sat, l)
    }
    return out
}

/** The fill for anything in the song's [accent] in Material You, [dark] or bright: see [materialYouDark]. */
fun materialYouFill(accent: Color, dark: Boolean): Color =
    if (dark) materialYouDeep(accent) else accent.copy(alpha = 1f)

/**
 * The play button's fill, from the song's [secondary] accent, next to the
 * other buttons' [primaryFill], as drawn: never the same colour at a glance.
 * It has to stand apart from the primary by [fillsStandApart], measured
 * on these final fills (a cover of one
 * hue gave two dark tones of one red, a step apart in lightness and no more).
 *
 * Dark scheme: the secondary's dark tone, kept where it already stands apart;
 * else lifted, lighter and a little stronger, as far as a light salmon on a
 * dark red (its words turn dark where a light fill needs them, always at
 * [MIN_INK_CONTRAST]); else darker. Light scheme: the secondary itself where
 * it stands apart, else moved darker or lighter the same way. The hue is the
 * secondary's throughout.
 */
fun materialYouSecondFill(primaryFill: Color, secondary: Color, dark: Boolean): Color {
    val primary = primaryFill.copy(alpha = 1f)
    val start = if (dark) materialYouDeep(secondary) else secondary.copy(alpha = 1f)
    return fillApartFrom(start, primary, lighterFirst = dark)
}

/**
 * [start] moved in lightness (and, lifting, a little in saturation) until it
 * stands apart from [primary] ([fillsStandApart]) with words
 * on it reading at [MIN_INK_CONTRAST]: [lighterFirst] or darker first, then
 * the other way; where neither gets there, the one that comes furthest. Pure.
 */
fun fillApartFrom(start: Color, primary: Color, lighterFirst: Boolean): Color {
    fun apart(c: Color): Boolean = fillsStandApart(c, primary)
    fun reads(c: Color) = inkContrast(tonalInk(c), c) >= MIN_INK_CONTRAST
    if (apart(start)) return start
    val (h, s, l0) = hslTriple(start)
    var best = start
    var bestGap = oklabDistance(start, primary)
    fun walk(up: Boolean): Color? {
        var l = l0
        while (if (up) l < 0.86f else l > 0.06f) {
            l += if (up) 0.01f else -0.01f
            // Lifted, a little stronger: a clear salmon, not a washed-out pink.
            val sat = if (up && s >= 0.08f) (s + (l - l0) * 0.4f).coerceIn(s, 0.9f) else s
            val c = Color.hsl(h, sat, l)
            if (!reads(c)) continue
            if (apart(c)) return c
            val gap = oklabDistance(c, primary)
            if (gap > bestGap) { best = c; bestGap = gap }
        }
        return null
    }
    return walk(lighterFirst) ?: walk(!lighterFirst) ?: best
}

/**
 * Whether the play button's [fill] and the other buttons' [primary], as drawn,
 * are two colours at a glance: a [MIN_FILL_STEP] apart in lightness, and
 * either [MIN_FILL_DISTANCE] apart in Oklab (one hue: a light coral beside a
 * dark brick red) or plainly two hues ([MIN_FILL_HUE_GAP] in colour alone and
 * [SECONDARY_MIN_DISTANCE] in all).
 */
fun fillsStandApart(fill: Color, primary: Color): Boolean {
    if (inkContrast(fill, primary) < MIN_FILL_STEP) return false
    val gap = oklabDistance(fill, primary)
    return gap >= MIN_FILL_DISTANCE || (gap >= SECONDARY_MIN_DISTANCE && oklabHueGap(fill, primary) >= MIN_FILL_HUE_GAP)
}

/** The least Oklab distance between the play button's fill and the other buttons' where they share a hue. */
const val MIN_FILL_DISTANCE: Float = 0.28f

/** The least Oklab distance in colour alone for two fills to count as two hues. */
const val MIN_FILL_HUE_GAP: Float = 0.12f

/**
 * The Color ground behind Material You's dark controls of [fill]: the same
 * hue, a little less saturated, at least [MIN_FILL_STEP] darker than the
 * controls; where the controls are too dark for that, as much lighter instead.
 */
fun materialYouGround(fill: Color): Color {
    val solid = fill.copy(alpha = 1f)
    val (h, s, l0) = hslTriple(solid)
    val sat = s * 0.85f
    var l = l0 * 0.6f
    while (l > 0f) {
        val ground = Color.hsl(h, sat, l)
        if (inkContrast(ground, solid) >= MIN_FILL_STEP) return ground
        l -= 0.01f
    }
    l = l0
    while (l < 0.6f) {
        l += 0.01f
        val ground = Color.hsl(h, sat, l)
        if (inkContrast(ground, solid) >= MIN_FILL_STEP) return ground
    }
    return Color.hsl(h, sat, 0f)
}

/**
 * The flat ground behind the controls of [controls] (the bright accent they
 * are drawn from): in Material You's dark scheme [materialYouGround] of their
 * dark fill, otherwise the Color style's own [playerColorBackground].
 */
fun controlsGround(controls: Color, materialYou: Boolean, dark: Boolean): Color =
    if (materialYou && dark) {
        materialYouGround(materialYouFill(controls, dark = true))
    } else {
        playerColorBackground(controls)
    }

/** The accent tab where the queue pulls up: the controls' own fill. */
fun materialYouTabFill(accent: Color, dark: Boolean): Color = materialYouFill(accent, dark)

/**
 * A chip on the queue, which is [accent] too: a step away from the queue's
 * fill so its edge shows; darker in the dark scheme (its light words read
 * better still), toward the ink in the bright one.
 */
fun materialYouChipOnQueue(accent: Color, dark: Boolean): Color {
    val fill = materialYouTabFill(accent, dark)
    val toward = if (dark) Color.Black else tonalInk(fill)
    return androidx.compose.ui.graphics.lerp(fill, toward, QUEUE_CHIP_TOWARD_INK)
}

/** How much lower in lightness the open queue's top section is than its body. */
const val QUEUE_HEADER_DARKER: Float = 0.15f

/** The least step between the open queue's top section and its body. */
const val MIN_HEADER_STEP: Float = 1.15f

/**
 * The top of the queue when it is fully open (the small header with the song
 * and play or pause, and the band behind it; the queue's own heading, its
 * name and repeat, stays on the queue's fill): [body], the queue's fill,
 * [QUEUE_HEADER_DARKER] lower in lightness, its hue and saturation kept, and
 * darker still until it is [MIN_HEADER_STEP] from the body. A body too near
 * black for that gets a lighter top instead. Its words are its own
 * [tonalInk].
 */
fun materialYouQueueHeaderFill(body: Color): Color {
    val solid = body.copy(alpha = 1f)
    val (h, s, l0) = hslTriple(solid)
    var l = (l0 - QUEUE_HEADER_DARKER).coerceAtLeast(0f)
    while (true) {
        val darker = Color.hsl(h, s, l)
        if (inkContrast(darker, solid) >= MIN_HEADER_STEP && headerReads(darker)) return darker
        if (l <= 0f) break
        l = (l - 0.01f).coerceAtLeast(0f)
    }
    l = l0
    while (l < 1f) {
        l = (l + 0.01f).coerceAtMost(1f)
        val lighter = Color.hsl(h, s, l)
        if (inkContrast(lighter, solid) >= MIN_HEADER_STEP && headerReads(lighter)) return lighter
    }
    return Color.hsl(h, s, 0f)
}

/** Whether the words on a top of [fill] (its [tonalInk]) read there. */
private fun headerReads(fill: Color): Boolean = inkContrast(tonalInk(fill), fill) >= MIN_INK_CONTRAST

/** How much higher in lightness the playing song's row may go than the queue. */
const val PLAYING_ROW_LIGHTER: Float = 0.14f

/** The least step the playing song's row should stand from the queue. */
const val MIN_PLAYING_STEP: Float = 1.1f

/**
 * The playing song's row on the queue's [body]: a LIGHTER tone of it (its
 * hue and saturation kept), [PLAYING_ROW_LIGHTER] higher in lightness, on
 * toward white for a pale queue that needs more to show, as far as words of
 * the queue's kind ([ink]: dark or light) still read on it at
 * [MIN_INK_CONTRAST]. The row's words are its own [tonalInk], and its second
 * lines their own shade ([materialYouPlayingSubtext]). Where no lighter
 * tone both shows and reads (light words already at the edge of a dark
 * queue, or a queue all but white), a darker tone instead, so the playing
 * song always stands out.
 */
fun materialYouPlayingFill(body: Color, ink: Color): Color {
    val solid = body.copy(alpha = 1f)
    val (h, s, l0) = hslTriple(solid)
    val lightWords = ink.luminance() > solid.luminance()
    fun reads(fill: Color): Boolean {
        val own = tonalInk(fill)
        return (own.luminance() > fill.luminance()) == lightWords && inkContrast(own, fill) >= MIN_INK_CONTRAST
    }
    var best = solid
    var l = l0
    val top = (l0 + PLAYING_ROW_LIGHTER).coerceAtMost(1f)
    while (l < 1f) {
        l = (l + 0.01f).coerceAtMost(1f)
        val lighter = Color.hsl(h, s, l)
        if (!reads(lighter)) break
        best = lighter
        if (l >= top && inkContrast(best, solid) >= MIN_PLAYING_STEP) break
    }
    if (inkContrast(best, solid) >= MIN_PLAYING_STEP) return best
    l = l0
    while (l > 0f) {
        l = (l - 0.01f).coerceAtLeast(0f)
        val darker = Color.hsl(h, s, l)
        if (inkContrast(darker, solid) >= MIN_PLAYING_STEP && reads(darker)) return darker
    }
    return best
}

/** The playing row's second lines: the queue's [subtext], moved in lightness until it reads on [row] at 4.5:1. */
fun materialYouPlayingSubtext(subtext: Color, row: Color): Color = readableOn(subtext, row, MIN_INK_CONTRAST)

/** The playing row's words, where a layout sets them (Material You): the [tonalInk] of its fill. */
internal val LocalQueuePlayingInk = androidx.compose.runtime.compositionLocalOf<Color?> { null }

/** The playing row's second lines, where a layout sets them (Material You). */
internal val LocalQueuePlayingSubtext = androidx.compose.runtime.compositionLocalOf<Color?> { null }

/** The playing song's row in the queue, where a layout sets it (Material You); null keeps the queue's own. */
internal val LocalQueuePlayingFill = androidx.compose.runtime.compositionLocalOf<Color?> { null }

/** How far a chip on the queue moves from the queue's accent toward its ink. */
const val QUEUE_CHIP_TOWARD_INK: Float = 0.16f

/**
 * The fill of the player's "…" menu in the Material You layout: the controls'
 * accent (as the YT Music layout derives it from the song's accent), solid.
 * Null in any other layout, which keeps its own menu.
 */
@Composable
fun materialYouMenuFill(): Color? {
    if (!isMaterialYouPlayer()) return null
    // The song's accent as the player shows it, from the one palette ([SongPalette]).
    val shown = MaterialYouSongColors.primary
    val accents = rememberWaveAccents(null)
    val bright = (shown ?: androidx.compose.ui.graphics.lerp(accents.accent, accents.light, 0.4f)).copy(alpha = 1f)
    // The same fill as the controls and the queue.
    return materialYouFill(bright, materialYouDark())
}

/** The ink on [fill]: see [tonalInk]. */
internal fun onColor(fill: Color): Color = tonalInk(fill)

// ── The transport ────────────────────────────────────────────────────────

/**
 * Shuffle, previous, play or pause, next and repeat, in Material You's
 * shapes: the play button in the song's [secondary] accent, the other four in
 * its [primary]. See [YtTransport] for what each does; this only dresses it.
 */
@Composable
internal fun MaterialYouTransport(
    compact: () -> Float,
    primary: Color,
    secondary: Color,
    shownPlaying: Boolean,
    slowLoading: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    hasNext: Boolean,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    controlsLocked: Boolean,
    reduceAnimation: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        // Close together in the middle: see [controlRowSpans].
        horizontalArrangement = Arrangement.spacedBy(CONTROL_GAP, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapedControl(
            control = MaterialYouControl.SHUFFLE,
            icon = BitChordIcons.Shuffle,
            contentDescription = stringResource(if (shuffleEnabled) Res.string.shuffle_on else Res.string.shuffle_off),
            fill = primary,
            on = shuffleEnabled,
            enabled = !controlsLocked,
            haptic = if (shuffleEnabled) Haptic.ToggleOff else Haptic.ToggleOn,
            size = SIDE_SIZE,
            bouncy = !reduceAnimation,
            onClick = onToggleShuffle,
            modifier = Modifier.graphicsLayer { alpha = 1f - compact() },
        )
        ShapedControl(
            control = MaterialYouControl.PREVIOUS,
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = stringResource(Res.string.widget_previous),
            fill = primary,
            on = true,
            enabled = !controlsLocked,
            haptic = Haptic.SkipPrevious,
            size = SEEK_SIZE,
            bouncy = !reduceAnimation,
            onClick = onPrevious,
        )
        MorphingPlayButton(
            primary = secondary,
            compact = compact,
            shownPlaying = shownPlaying,
            slowLoading = slowLoading,
            isPlaying = isPlaying,
            isLoading = isLoading,
            reduceAnimation = reduceAnimation,
            onPlayPause = onPlayPause,
        )
        ShapedControl(
            control = MaterialYouControl.NEXT,
            icon = Icons.Rounded.SkipNext,
            contentDescription = stringResource(Res.string.widget_next),
            fill = primary,
            on = hasNext,
            enabled = !controlsLocked && hasNext,
            haptic = Haptic.SkipNext,
            size = SEEK_SIZE,
            bouncy = !reduceAnimation,
            onClick = onNext,
        )
        Box(contentAlignment = Alignment.Center, modifier = Modifier.graphicsLayer { alpha = 1f - compact() }) {
            ShapedControl(
                control = MaterialYouControl.REPEAT,
                icon = BitChordIcons.Repeat,
                contentDescription = stringResource(
                    when (repeatMode) {
                        RepeatModes.ONE -> Res.string.repeat_one
                        RepeatModes.ALL -> Res.string.repeat_all
                        else -> Res.string.repeat_off
                    },
                ),
                fill = primary,
                on = repeatMode != RepeatModes.OFF,
                enabled = !controlsLocked,
                haptic = when (repeatMode) {
                    RepeatModes.OFF -> Haptic.ToggleOn
                    RepeatModes.ONE -> Haptic.ToggleOff
                    else -> Haptic.Select
                },
                size = SIDE_SIZE,
                bouncy = !reduceAnimation,
                onClick = onCycleRepeat,
                badge = if (repeatMode == RepeatModes.ONE) "1" else null,
            )
        }
    }
}

/**
 * One of the four shaped controls: filled with [fill] while [on], a pale
 * tone of it while off (shuffle and repeat off, next with nothing next).
 */
@Composable
private fun ShapedControl(
    control: MaterialYouControl,
    icon: ImageVector,
    contentDescription: String,
    fill: Color,
    on: Boolean,
    enabled: Boolean,
    haptic: Haptic,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    /** Squeezed under the finger and sprung back with a wobble; off with Reduce animation. */
    bouncy: Boolean = true,
) {
    val haptics = rememberHaptics()
    val shape = remember(control) { materialYouCorners(control).shape() }
    val press = remember { MutableInteractionSource() }
    val squeeze by rememberBouncyPress(press, bouncy)
    val solid = fill.copy(alpha = 1f)
    val offDim = materialYouDark()
    // The fill is the palette's as it is this frame (it eases with the song,
    // with everything else); only on and off fade here.
    val onShare by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, tween(200), label = "myControlOn")
    val background = solid.copy(alpha = OFF_FILL_ALPHA + (1f - OFF_FILL_ALPHA) * onShare)
    val content by animateColorAsState(
        if (on) onColor(solid) else PlayerInk.copy(alpha = if (offDim) OFF_GLYPH_ALPHA_DARK else OFF_GLYPH_ALPHA),
        tween(200),
        label = "myControlGlyph",
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = squeeze
                scaleY = squeeze
            }
            .size(size)
            .clip(shape)
            .background(background)
            .clickable(
                interactionSource = press,
                indication = null,
                enabled = enabled,
            ) {
                haptics.play(haptic)
                onClick()
            }
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = content, modifier = Modifier.size(size * 0.5f))
        if (badge != null) {
            androidx.compose.material3.Text(
                text = badge,
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                color = content,
                modifier = Modifier.align(Alignment.TopEnd).graphicsLayer {
                    translationX = -(size.toPx() * 0.16f)
                    translationY = size.toPx() * 0.1f
                },
            )
        }
    }
}

/**
 * Play and pause: a squircle while paused, a 12-sided cookie while playing,
 * turning slowly clockwise. The shape morphs between the two; the glyph in
 * it stays upright. The spin runs only while the music plays and the player
 * is open, and is read in the draw phase.
 */
@Composable
private fun MorphingPlayButton(
    primary: Color,
    compact: () -> Float,
    shownPlaying: Boolean,
    slowLoading: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    reduceAnimation: Boolean,
    onPlayPause: () -> Unit,
) {
    val haptics = rememberHaptics()
    val morph = remember { Animatable(if (shownPlaying) 1f else 0f) }
    val spin = remember { Animatable(0f) }
    val dock = LocalPlayerDock.current
    val playingNow by rememberUpdatedState(shownPlaying)
    // Read in the spin's snapshotFlow: no spin while the app is off the screen.
    val foreground = rememberUpdatedState(com.sudhanshu.musicpaglu.ui.rememberIsForeground())
    LaunchedEffect(shownPlaying, reduceAnimation) {
        val target = if (shownPlaying) 1f else 0f
        if (reduceAnimation) {
            morph.snapTo(target)
            spin.snapTo(0f)
            return@LaunchedEffect
        }
        if (!shownPlaying) {
            // Back to upright on the way round, with the morph.
            val stop = uprightAfter(spin.value)
            coroutineScope {
                launch { morph.animateTo(0f, tween(MORPH_MS, easing = FastOutSlowInEasing)) }
                spin.animateTo(stop, tween(MORPH_MS, easing = FastOutSlowInEasing))
            }
            spin.snapTo(spin.value % 360f)
            return@LaunchedEffect
        }
        coroutineScope {
            launch { morph.animateTo(1f, tween(MORPH_MS, easing = FastOutSlowInEasing)) }
            // Only while the player is open: a closed player costs no frames.
            snapshotFlow { (dock?.openFraction() ?: 1f) > 0.01f && foreground.value }.collectLatest { open ->
                if (!open || !playingNow) return@collectLatest
                var last = System.nanoTime()
                while (true) {
                    val dt = withFrameNanos {
                        val now = System.nanoTime()
                        val elapsed = (now - last).coerceIn(0L, 100_000_000L) / 1_000_000_000f
                        last = now
                        elapsed
                    }
                    spin.snapTo((spin.value + dt * SPIN_DEGREES_PER_SECOND) % 360f)
                }
            }
        }
    }
    val fill = primary.copy(alpha = 1f)
    val glyph = onColor(fill)
    // Held: Audio Effects, growing out of the button (see [PlayFxButton]).
    PlayFxButton(
        enabled = !isLoading,
        onTap = {
            haptics.play(if (shownPlaying) Haptic.Pause else Haptic.Resume)
            onPlayPause()
        },
    ) { hold ->
    Box(
        modifier = Modifier
            // As wide as the shape is now: the squircle smaller, the cookie
            // larger, so the buttons either side move out as it opens and back
            // in as it closes, with the morph. Read in layout, not composition.
            .height(PLAY_PLAYING_SIZE)
            .layout { measurable, constraints ->
                val side = playButtonSizeDp(morph.value).dp.roundToPx()
                val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(side, PLAY_PLAYING_SIZE.roundToPx()))
                layout(side, placeable.height) { placeable.place(0, 0) }
            }
            .then(hold),
        contentAlignment = Alignment.Center,
    ) {
        // The shape, in a layer of its own that turns: the outline is made
        // again only when the morph or the size changes (it settles at 0 or 1),
        // not on every frame of the spin; the turn is the layer's rotation.
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { rotationZ = spin.value }
                .drawWithCache {
                    val r = size.minDimension / 2f
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val shape = morph.value
                    val path = Path()
                    for (i in 0..OUTLINE_POINTS) {
                        val theta = (i.toFloat() / OUTLINE_POINTS) * 2f * PI.toFloat()
                        val radius = r * playShapeRadius(theta, shape)
                        val x = cx + radius * cos(theta)
                        val y = cy + radius * sin(theta)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    onDrawBehind {
                        val shown = 1f - compact()
                        if (shown > 0f) drawPath(path, fill.copy(alpha = shown))
                    }
                },
        )
        if (slowLoading) {
            CircularProgressIndicator(color = glyph, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
        } else {
            PlayPauseGlyph(
                isPlaying = shownPlaying,
                tint = glyph,
                contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                modifier = Modifier.size(40.dp).graphicsLayer { alpha = 1f - compact() },
            )
            // Stood down, the glyph alone in the player's ink.
            PlayPauseGlyph(
                isPlaying = shownPlaying,
                tint = PlayerInk,
                contentDescription = null,
                modifier = Modifier.size(46.dp).graphicsLayer { alpha = compact() },
            )
        }
    }
    }
}

private const val SQUIRCLE_POWER = 4f
/** The paused squircle fills its own box, edge to edge, so its gaps match the other buttons'. */
private const val SQUIRCLE_SCALE = 1f
private const val COOKIE_LOBES = 12
private const val COOKIE_DEPTH = 0.13f
private const val MORPH_MS = 350
private const val OUTLINE_POINTS = 144
private const val SQUARE_CORNER = 28
private const val OFF_FILL_ALPHA = 0.28f
private const val OFF_GLYPH_ALPHA = 0.85f

/** In the dark scheme an off toggle's faint fill is hard to tell from the band, so its glyph is dimmer too. */
private const val OFF_GLYPH_ALPHA_DARK = 0.55f
private val CONTROL_GAP = CONTROL_GAP_DP.dp
private val PLAY_PLAYING_SIZE = PLAY_PLAYING_DP.dp
private val SEEK_SIZE = SEEK_DP.dp
private val SIDE_SIZE = SIDE_DP.dp

/** The row's sizes, in dp: the gap, the side and seek buttons, the play button paused and playing. */
const val CONTROL_GAP_DP: Float = 4f
const val SIDE_DP: Float = 48f
const val SEEK_DP: Float = 56f
const val PLAY_PAUSED_DP: Float = 70f
const val PLAY_PLAYING_DP: Float = 86f

/** How wide the play button is at [morph] (0 paused, 1 playing), in dp. */
fun playButtonSizeDp(morph: Float): Float = PLAY_PAUSED_DP + (PLAY_PLAYING_DP - PLAY_PAUSED_DP) * morph.coerceIn(0f, 1f)

/**
 * Where each of the five buttons stands at [morph], in dp, centred on 0:
 * shuffle, previous, play, next, repeat. The play button grows with the
 * morph and the others move out by half its growth each side.
 */
fun controlRowSpans(morph: Float): List<ClosedFloatingPointRange<Float>> {
    val widths = listOf(SIDE_DP, SEEK_DP, playButtonSizeDp(morph), SEEK_DP, SIDE_DP)
    val total = widths.sum() + CONTROL_GAP_DP * (widths.size - 1)
    var x = -total / 2f
    return widths.map { w -> (x..(x + w)).also { x += w + CONTROL_GAP_DP } }
}

/** A press that squeezes to [BOUNCE_PRESSED] and springs back past rest with a wobble. */
@Composable
private fun rememberBouncyPress(press: MutableInteractionSource, enabled: Boolean): androidx.compose.runtime.State<Float> {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(press, enabled) {
        if (!enabled) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        var down: kotlinx.coroutines.Job? = null
        press.interactions.collect { interaction ->
            when (interaction) {
                is androidx.compose.foundation.interaction.PressInteraction.Press ->
                    down = launch { scale.animateTo(BOUNCE_PRESSED, tween(90)) }
                is androidx.compose.foundation.interaction.PressInteraction.Release,
                is androidx.compose.foundation.interaction.PressInteraction.Cancel -> {
                    val inward = down
                    launch {
                        // A quick tap still shows the whole squeeze before the spring.
                        inward?.join()
                        scale.animateTo(
                            1f,
                            androidx.compose.animation.core.spring(dampingRatio = BOUNCE_DAMPING, stiffness = BOUNCE_STIFFNESS),
                        )
                    }
                }
            }
        }
    }
    return scale.asState()
}

private const val BOUNCE_PRESSED = 0.82f
private const val BOUNCE_DAMPING = 0.3f
private const val BOUNCE_STIFFNESS = 380f
