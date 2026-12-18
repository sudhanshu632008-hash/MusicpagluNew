package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.AppStyle
import com.sudhanshu.musicpaglu.ui.player.tonalInk

/**
 * The accent of the page on top, where it wears its artwork's colours (an
 * album, a playlist, an artist): the Solid style's bars (the tab bar, the
 * mini player, the top pills) take it on while the page is up. Kept by
 * owner, the page on top last: a page only takes back what it put there.
 */
object PageChromeAccent {
    private val pages = mutableStateListOf<Pair<Any, Color>>()

    /** The accent of the page on top, or null on the main tabs. */
    val current: Color? get() = pages.lastOrNull()?.second

    /** The accent of the page under the one on top, where a back swipe goes. */
    val beneath: Color? get() = pages.getOrNull(pages.size - 2)?.second

    /** How far a back swipe has taken the page on top away, 0 to 1; set by the app. */
    var backProgress: () -> Float = { 0f }

    fun set(owner: Any, accent: Color) {
        val at = pages.indexOfFirst { it.first === owner }
        if (at >= 0) pages[at] = owner to accent else pages += owner to accent
    }

    fun clear(owner: Any) {
        pages.removeAll { it.first === owner }
    }
}

/**
 * How long the bars take to turn to a page's colour, or back: the length of
 * the page's own way in, so the colour changes as the page comes, not after.
 */
const val PAGE_CHROME_MS = 380

/**
 * [content], a bar, in the colours of the page on top ([PageChromeAccent]) in
 * the Solid style: the page's accent as its Shuffle and save buttons wear it
 * ([detailButtonFill], darkened so white reads on it), with white words and
 * glyphs that never flip. The bar's colour and its words move together, in
 * one ease (Oklab, as Compose eases colours), from whatever they are showing
 * to the page's, and back to the theme's when the page closes.
 */
@Composable
fun PageChromeTheme(
    /** Where this bar rests on a main tab in the Solid style, in place of the theme's surface: see [solidBarRest]. */
    restTone: Color? = null,
    /** Whether this bar takes on the page's colours at all (the Google theme's mini player does not). */
    followPage: Boolean = true,
    content: @Composable () -> Unit,
) {
    // The style drawn, as every other surface reads it (a look previewed in
    // memory included): read from the two switches alone, the bars kept the
    // stored style's colours under a previewed one.
    val style = appStyle()
    val solid = style == AppStyle.SOLID
    // Frost takes the page's colour too, as the tint of its frost (the bars
    // frost the page in their surface colour): it stayed a near-black grey
    // over an album in its own colours. Glass shows the page through itself.
    val colours = solid || style == AppStyle.FROST
    val target = PageChromeAccent.current.takeIf { colours && followPage }
    val base = MaterialTheme.colorScheme
    // Where the bars rest on a main tab: the theme's surface, or in the Google
    // theme its flat controls' own fill (see [googleSurfaceTone]).
    // Read every time, not only past the ?: — a composable called on one side of
    // it moves the slots when the style flips, and Compose then crashes.
    val google = googleTheme()
    val rest = restTone?.takeIf { solid }
        ?: if (google) googleSurfaceTone(base.background) else base.surface
    val spec = tween<Float>(PAGE_CHROME_MS, easing = FastOutSlowInEasing)
    val wanted = target ?: rest
    val wantedInk = if (target != null) Color.White else base.onSurface
    // Eased only when a page's colour comes or goes (or changes): from what
    // was on screen to where the bar is going, over [PAGE_CHROME_MS]. A colour
    // the theme itself moves (the song's, in the Google or Vibrant theme) is
    // followed on the same frame, so the bar turns with the page and the mini
    // player and not after them: an ease started afresh on each of the
    // theme's frames sat still until the theme's own change was over.
    val ease = remember { ChromeEase(target, wanted, wantedInk) }
    val progress = remember { androidx.compose.animation.core.Animatable(1f) }
    if (ease.target != target) {
        ease.target = target
        ease.fromFill = ease.shownFill
        ease.fromInk = ease.shownInk
        ease.waiting = true
    }
    androidx.compose.runtime.LaunchedEffect(target) {
        if (!ease.waiting) return@LaunchedEffect
        // A back swipe already brought the colour most of the way: the page's
        // close lands it, rather than easing back over the colour it left.
        if (PageChromeAccent.backProgress() > 0.5f) {
            progress.snapTo(1f)
            ease.waiting = false
        } else {
            progress.snapTo(0f)
            ease.waiting = false
            progress.animateTo(1f, spec)
        }
    }
    val p = progress.value.let { if (ease.waiting) 0f else it }
    val easedFill = chromeColour(ease.fromFill, wanted, p)
    val easedInk = chromeColour(ease.fromInk, wantedInk, p)
    // Under a back swipe, the colour goes toward the page below's as the
    // finger goes, and comes back if the swipe is given up.
    val back = if (colours && target != null) PageChromeAccent.backProgress().coerceIn(0f, 1f) else 0f
    val under = (PageChromeAccent.beneath.takeIf { colours && followPage } ?: rest)
    val underInk = if (PageChromeAccent.beneath != null && colours && followPage) Color.White else base.onSurface
    val fill = if (back > 0f) lerp(easedFill, under, back) else easedFill
    val ink = if (back > 0f) lerp(easedInk, underInk, back) else easedInk
    ease.shownFill = fill
    ease.shownInk = ink
    // At rest on a main tab: the theme as it is, nothing laid over it. The
    // same tree either way, so what is inside (the player, in its panel) is
    // not composed afresh each time a page's colour comes or goes.
    val atRest = target == null && fill == base.surface && ink == base.onSurface
    val scheme = if (atRest) {
        base
    } else {
        base.copy(
            surface = fill,
            onSurface = ink,
            onBackground = ink,
            surfaceVariant = lerp(fill, ink, 0.14f),
            onSurfaceVariant = lerp(fill, ink, 0.78f),
            outline = lerp(fill, ink, 0.24f),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        CompositionLocalProvider(LocalPageChromeFill provides fill.takeUnless { atRest }, content = content)
    }
}
/**
 * A bar's colour this frame: [wanted] (the theme's colour as it is now, or the
 * page's) once a page-colour ease is over, so it moves on the same frame as
 * everything else the theme colours; [progress] of the way from [from] to it
 * while the ease runs. Pure, for the tests.
 */
internal fun chromeColour(from: Color, wanted: Color, progress: Float): Color =
    if (progress >= 1f) wanted else lerp(from, wanted, progress.coerceIn(0f, 1f))

/** What [PageChromeTheme] was showing, and what its page-colour ease runs from. */
private class ChromeEase(var target: Color?, fill: Color, ink: Color) {
    var fromFill = fill
    var fromInk = ink
    var shownFill = fill
    var shownInk = ink
    /** A page's colour has changed and its ease is still to start: the bar holds at [fromFill]. */
    var waiting by mutableStateOf(false)
}

/**
 * Where the tab bar and the mini player rest on a main tab in the Solid style
 * with a dark theme: the app's accent, as the Vibrant theme's bars wear it,
 * [SOLID_BAR_DARKEN] darker. Not black: the Solid bars had the theme's near
 * black surface, while every other style shows something of the page or the
 * accent through them. Null where the bars keep the theme's own surface (a
 * light theme, the Google quick theme).
 */
@Composable
fun solidBarRest(): Color? {
    if (googleTheme()) return null
    val base = MaterialTheme.colorScheme
    if (base.background.luminance() >= 0.5f) return null
    // The accent the tab bar's chosen tab wears (the song's, where the accent
    // follows it): the theme's primary alone was a grey in a Custom theme
    // whose accent is the song's, and the Solid bars came out grey.
    val accent = solidAccentOf(
        ambient = LocalAmbientAccent.current,
        nowPlaying = com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint.current,
        primary = base.primary,
    )
    return remember(accent) { solidBarTone(accent) }
}

/** The accent the Solid bars are toned from: as the tab bar's chosen tab picks its colour. Pure, for the tests. */
fun solidAccentOf(ambient: Color?, nowPlaying: Color?, primary: Color): Color = ambient ?: nowPlaying ?: primary

/**
 * The fill of a control in the Solid style (the top right pill, the Home
 * category chips, a search bar, a menu): the bars' resting tone
 * ([solidBarRest]) where the bars wear one, so the controls carry the accent
 * as the bars do, and not the theme's near-black surface beside them. The
 * theme's surface where the bars keep theirs (a light theme, the Google
 * theme), on a page in its own colours, and in the player, which has its own.
 */
@Composable
fun solidControlFill(): Color {
    val surface = MaterialTheme.colorScheme.surface
    val rest = solidBarRest()
    return solidControlTone(
        rest = rest,
        surface = surface,
        pageColour = PageChromeAccent.current != null || LocalPageChromeFill.current != null,
        inPlayer = LocalStyleOverride.current != null,
    )
}

/** [solidControlFill]'s choice. Pure, for the tests. */
fun solidControlTone(rest: Color?, surface: Color, pageColour: Boolean, inPlayer: Boolean): Color =
    if (rest == null || pageColour || inPlayer) surface else rest

/** [solidBarRest] for an [accent]. Pure, for the tests. */
fun solidBarTone(accent: Color): Color =
    darkerBy(com.sudhanshu.musicpaglu.ui.theme.vibrantScheme(accent).surface, SOLID_BAR_DARKEN)

/** [color] with its brightness (HSV value) times [factor], hue and saturation kept. Pure. */
fun darkerBy(color: Color, factor: Float): Color =
    Color(color.red * factor, color.green * factor, color.blue * factor, 1f)

/** How much darker the Solid style's bars are than the Vibrant theme's. */
const val SOLID_BAR_DARKEN = 0.85f

/**
 * The bar's fill while it is in a page's colours (or easing out of them), for
 * the Google theme's flat controls, which otherwise wear their own fill.
 */
val LocalPageChromeFill = staticCompositionLocalOf<Color?> { null }

/** [base] with a bar of [fill]: the fill itself, white words, its quieter words and lines from those. */
fun accentBarScheme(base: ColorScheme, fill: Color): ColorScheme {
    val solid = fill.copy(alpha = 1f)
    val ink = Color.White
    return base.copy(
        surface = solid,
        onSurface = ink,
        onBackground = ink,
        surfaceVariant = lerp(solid, ink, 0.14f),
        onSurfaceVariant = lerp(solid, ink, 0.78f),
        outline = lerp(solid, ink, 0.24f),
    )
}
/** [from] turned [share] of the way to [to], in the colours a bar is drawn in. */
internal fun blendScheme(from: ColorScheme, to: ColorScheme, share: Float): ColorScheme = from.copy(
    background = lerp(from.background, to.background, share),
    onBackground = lerp(from.onBackground, to.onBackground, share),
    surface = lerp(from.surface, to.surface, share),
    onSurface = lerp(from.onSurface, to.onSurface, share),
    surfaceVariant = lerp(from.surfaceVariant, to.surfaceVariant, share),
    onSurfaceVariant = lerp(from.onSurfaceVariant, to.onSurfaceVariant, share),
    outline = lerp(from.outline, to.outline, share),
)

/**
 * The page's buttons in the Solid style: Shuffle and save in one solid
 * [fill] (the page's accent, as Play wore it) with their glyphs colour
 * flipped ([ink]); Play white ([playFill]) with its word and glyph in the
 * accent made to read on white ([playInk]). Null keeps their glass.
 */
data class DetailButtonColors(val fill: Color, val ink: Color, val playFill: Color, val playInk: Color)

val LocalDetailButtonColors = staticCompositionLocalOf<DetailButtonColors?> { null }

/**
 * The page's accent laid as Play laid it: [accent] at [DETAIL_ACCENT_ALPHA]
 * over the page's [wash], one solid colour.
 */
fun detailButtonFill(accent: Color, wash: Color): Color =
    whiteReads(accent.copy(alpha = DETAIL_ACCENT_ALPHA).compositeOver(wash.copy(alpha = 1f)))

/**
 * [color] darkened, its hue and as much of its colour kept as can be, until
 * white words on it read at 4.5:1: the page's buttons and bars keep white
 * words whatever the page's colour.
 */
fun whiteReads(color: Color): Color {
    var out = color.copy(alpha = 1f)
    var steps = 0
    while (com.sudhanshu.musicpaglu.ui.player.inkContrast(Color.White, out) < com.sudhanshu.musicpaglu.ui.player.MIN_INK_CONTRAST && steps < 60) {
        out = lerp(out, Color.Black, 0.04f)
        steps++
    }
    return out
}

/** How much of the accent Play laid over the page (its fill). */
const val DETAIL_ACCENT_ALPHA = 0.70f

/** The page's buttons for [accent] over [wash]: see [DetailButtonColors]. */
fun detailButtonColors(accent: Color, wash: Color): DetailButtonColors {
    val fill = detailButtonFill(accent, wash)
    return DetailButtonColors(
        fill = fill,
        ink = Color.White,
        playFill = Color.White,
        playInk = com.sudhanshu.musicpaglu.ui.player.readableOn(accent, Color.White, com.sudhanshu.musicpaglu.ui.player.MIN_INK_CONTRAST),
    )
}

/** [content] with the page's buttons in [accent] over [wash] (see [DetailButtonColors]), in the Solid style. */
@Composable
fun ProvideDetailButtonColors(accent: Color, wash: Color, content: @Composable () -> Unit) {
    val glass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduce by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val solid = AppStyle.of(glass, reduce) == AppStyle.SOLID
    val colors = if (solid) remember(accent, wash) { detailButtonColors(accent, wash) } else null
    CompositionLocalProvider(LocalDetailButtonColors provides colors, content = content)
}

/**
 * What a detail page's loading bars and circles are drawn in: the Solid
 * style's button tone, the one Shuffle and save turn up in; elsewhere a
 * see-through tone of the page's ink, so they sit on the page's own colour.
 * The theme's own grey was the home screen's, and on a page of another
 * colour it showed as dark blots.
 */
@Composable
fun detailSkeletonColors(accent: Color, wash: Color, ink: Color): Pair<Color, Color> {
    val glass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val reduce by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val solid = AppStyle.of(glass, reduce) == AppStyle.SOLID
    return remember(solid, accent, wash, ink) { detailSkeletonTones(solid, accent, wash, ink) }
}

/** See [detailSkeletonColors]: the block's colour and its sweep's. Pure, for the tests. */
fun detailSkeletonTones(solid: Boolean, accent: Color, wash: Color, ink: Color): Pair<Color, Color> {
    val base = if (solid) detailButtonFill(accent, wash) else ink.copy(alpha = DETAIL_SKELETON_ALPHA)
    val sweep = ink.copy(alpha = DETAIL_SKELETON_SWEEP_ALPHA).compositeOver(base)
    return base to sweep
}

private const val DETAIL_SKELETON_ALPHA = 0.16f
private const val DETAIL_SKELETON_SWEEP_ALPHA = 0.14f
