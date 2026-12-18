package com.sudhanshu.musicpaglu.ui.player

import kotlinx.coroutines.flow.first
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.sudhanshu.musicpaglu.ui.theme.rememberNowPlayingTintTarget
import kotlinx.coroutines.delay

/**
 * The playing song's two colours, as the whole app shows them: [primary], the
 * accent the Material You player's buttons and chips are made from (the
 * sleeve's accent, as the seek bar wears it), and [secondary], its second
 * colour off the same sleeve (the play button's). Everything else (the dark
 * and light fills, the queue, the Color ground, the Google theme's mini
 * player, tab pill and die) is worked out from these two.
 */
@Immutable
data class SongColors(
    val primary: Color,
    val secondary: Color,
    /**
     * The page the Vibrant theme paints for [primary] ([SongPalette.pageOf]),
     * worked out at the ends of a change and eased with the other two: worked
     * out from a colour mid-way instead, it leapt where the theme's rules for
     * it do (into and out of a grey song's grey page), ahead of the rest.
     */
    val page: Color? = null,
    /**
     * [secondaryToneForWhite] of these colours, worked out at the ends of a
     * change and eased with the rest, for the same reason as [page]: its
     * darkening in steps stalled and leapt when worked out mid-way.
     */
    val whiteTone: Color? = null,
)

/** The second colour's tone for white words (see [SongColors.whiteTone]). */
fun SongColors.toneForWhite(): Color = whiteTone ?: secondaryToneForWhite(this)

/**
 * The one place the playing song's colours are kept. [shown] is what is on
 * screen this frame: when a new song's colours are known it moves to them in
 * one ease, every colour together, from wherever it is. Every piece that
 * wears the song's colours reads it, so none can be at another point of the
 * change, and none shows a colour the song never had.
 */
object SongPalette {
    var shown by mutableStateOf<SongColors?>(null)
        internal set

    /** The Vibrant theme's page for a song's first colour; set by the app, which knows the theme. */
    var pageOf: ((Color) -> Color)? = null
}

/** How long the colours take to move from one song's to the next's. */
const val SONG_PALETTE_FADE_MS = 600

/** How long a new song's colours are waited on, so a quick run of skips lands on the last. */
const val SONG_PALETTE_SETTLE_MS = 150L

/** The player's accent for the sleeve accent [tint]: as the seek bar and the Material You buttons wear it. */
fun playerAccentFor(tint: Color): Color = waveAccentsFor(tint).let { lerp(it.accent, it.light, 0.4f) }

/**
 * A song's colours once both are known: its sleeve's accent ([tint]) and its
 * sleeve's colours ([swatches]); null while either is still being read, so
 * nothing half-read (no stock colour, no last song's, no colour guessed off a
 * primary not yet known) is ever a target.
 */
fun settledSongColors(tint: Color?, swatches: List<Color>?): SongColors? {
    if (tint == null || swatches == null) return null
    val primary = playerAccentFor(tint)
    val colors = SongColors(primary, squiggleSecondary(primary, swatches), SongPalette.pageOf?.invoke(primary))
    return colors.copy(whiteTone = secondaryToneForWhite(colors))
}

/** [from] eased [fraction] of the way to [to], each colour in Oklab (as Compose mixes colours). */
fun mixSongColors(from: SongColors, to: SongColors, fraction: Float): SongColors = SongColors(
    primary = lerp(from.primary, to.primary, fraction),
    secondary = lerp(from.secondary, to.secondary, fraction),
    page = mixOptional(from.page, to.page, fraction),
    whiteTone = mixOptional(from.whiteTone, to.whiteTone, fraction),
)

/** Two worked-out colours eased; where either end has none, none until the end (it is worked out from the mix meanwhile). */
private fun mixOptional(from: Color?, to: Color?, fraction: Float): Color? = when {
    from != null && to != null -> lerp(from, to, fraction)
    fraction >= 1f -> to
    fraction <= 0f -> from
    else -> null
}

/**
 * Keeps [SongPalette] for the song whose sleeve is [artworkUrl]: waits for
 * both its colours to be read, waits [SONG_PALETTE_SETTLE_MS] more for a
 * newer song, then eases [SongPalette.shown] to them over
 * [SONG_PALETTE_FADE_MS] from where it is. A new target mid-way starts again
 * from the colours on screen. Composed once, at the app's root.
 */
@Composable
fun PublishSongPalette(artworkUrl: String?, reduceAnimation: Boolean, songId: String? = null) {
    val tint = rememberNowPlayingTintTarget(artworkUrl)
    val palette = rememberArtworkColorsOrNull(artworkUrl)
    val target = remember(tint, palette) { settledSongColors(tint, palette?.let { it.art + it.colors }) }
    val progress = remember { Animatable(1f) }
    // Known: a layout leading the change (see [SongChange]) may start its cover now.
    // Keyed on both, and only for colours read off this song's own cover.
    LaunchedEffect(target, songId) {
        if (target != null && songId != null) SongChange.paletteReadyFor = songId
    }
    LaunchedEffect(target, reduceAnimation) {
        val to = target ?: return@LaunchedEffect
        val from = SongPalette.shown
        if (from == null || reduceAnimation) {
            SongPalette.shown = to
            return@LaunchedEffect
        }
        if (from == to) return@LaunchedEffect
        val led = songId != null && SongChange.leaders > 0
        if (led) {
            // With the cover of the player on screen, on the same frame as it,
            // for the same time: never on their own, before or after it.
            kotlinx.coroutines.withTimeoutOrNull(SONG_CHANGE_COLOURS_WAIT_MS) {
                androidx.compose.runtime.snapshotFlow { SongChange.artInFor }.first { it == songId }
            }
        } else {
            delay(SONG_PALETTE_SETTLE_MS)
        }
        // From what is on screen now, which a change cut short left mid-way.
        val start = SongPalette.shown ?: from
        progress.snapTo(0f)
        val spec = if (led) {
            tween<Float>(SONG_CHANGE_MS, easing = SongChangeEasing)
        } else {
            tween(SONG_PALETTE_FADE_MS, easing = FastOutSlowInEasing)
        }
        progress.animateTo(1f, spec) {
            SongPalette.shown = mixSongColors(start, to, value)
        }
    }
}

/**
 * The song's second colour as the Google theme's mini player, selected tab
 * and die wear it: the play button's dark tone (as the Material You player's
 * dark scheme fills it), darkened further only if white words would not read
 * on it at 4.5:1, so their words are always white.
 */
fun secondaryToneForWhite(colors: SongColors): Color {
    val primaryFill = materialYouFill(colors.primary, dark = true)
    // Not the play button's own fill: since that one may be lifted to a light
    // salmon with dark words (to stand apart from the primary), and darkening
    // that back for white words landed on the primary's own red. This is the
    // second colour's tone for white words, moved apart from the primary in
    // white-word tones only.
    var out = secondaryWhiteFill(primaryFill, colors.secondary)
    var steps = 0
    while (inkContrast(Color.White, out) < MIN_INK_CONTRAST && steps < 60) {
        out = lerp(out, Color.Black, 0.04f)
        steps++
    }
    return out
}

/**
 * The dark tone of [secondary] that carries light words, [MIN_FILL_STEP] from
 * [primaryFill]: its dark tone where it already is; else lighter, only while
 * light words still read on it; else darker. Never a tone that needs dark
 * words. Pure.
 */
fun secondaryWhiteFill(primaryFill: Color, secondary: Color): Color {
    val primary = primaryFill.copy(alpha = 1f)
    val start = materialYouDeep(secondary)
    if (inkContrast(start, primary) >= MIN_FILL_STEP) return start
    val (h, s, l0) = hslTriple(start)
    var l = l0
    while (l < 0.7f) {
        l += 0.01f
        val lighter = Color.hsl(h, s, l)
        if (inkContrast(Color.White, lighter) < MIN_INK_CONTRAST) break
        if (inkContrast(lighter, primary) >= MIN_FILL_STEP) return lighter
    }
    l = l0
    while (l > 0.02f) {
        l -= 0.01f
        val darker = Color.hsl(h, s, l)
        if (inkContrast(darker, primary) >= MIN_FILL_STEP) return darker
    }
    return start
}

/**
 * The Google theme's mini player fill for the song's [colors]: the SECOND
 * colour's tone for white words ([toneForWhite]), never the primary's. Pure,
 * so a test holds it to that role.
 */
fun googleMiniPlayerFill(colors: SongColors): Color = colors.toneForWhite()

/** The song's colours where the Google quick theme takes the whole app's from the player; null otherwise. */
@Composable
fun googleSongColors(): SongColors? {
    val google by com.sudhanshu.musicpaglu.data.settings.DialSettings.googleTheme.collectAsState()
    return if (google) SongPalette.shown else null
}

/**
 * The second accent's tone that carries white words ([secondaryToneForWhite]),
 * as the mini player, the die and the Google theme's picked controls wear it:
 * from the song's colours, or before any are read, the app's accent's second.
 */
@Composable
fun rememberSecondaryAccentTone(): Color {
    SongPalette.shown?.let { return remember(it) { it.toneForWhite() } }
    val primary = com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint.current
        ?: androidx.compose.material3.MaterialTheme.colorScheme.primary
    return remember(primary) { squiggleSecondary(primary, emptyList()).copy(alpha = 1f) }
}

