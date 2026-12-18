package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.MiniPlayerColor
import com.sudhanshu.musicpaglu.data.settings.QuickTheme
import com.sudhanshu.musicpaglu.ui.player.accentSubtext
import com.sudhanshu.musicpaglu.ui.player.rememberArtworkColors
import com.sudhanshu.musicpaglu.ui.player.squiggleSecondary
import com.sudhanshu.musicpaglu.ui.player.tonalInk
import com.sudhanshu.musicpaglu.ui.screens.activeQuickTheme

/**
 * The app's second accent: the Secondary Color picked in Settings while
 * Dynamic Theme is off, else the second colour of the cover at
 * [artworkUrl] next to [primary], as the player's play button has it.
 */
@Composable
fun rememberAppSecondaryAccent(primary: Color, artworkUrl: String?): Color {
    val follows by CustomizationSettings.ambientFollowsArtwork.collectAsStateWithLifecycle()
    val picked by CustomizationSettings.appColorSecondary.collectAsStateWithLifecycle()
    val palette = rememberArtworkColors(artworkUrl)
    val chosen = picked
    if (!follows && chosen != null) return Color(chosen)
    return remember(primary, palette) { squiggleSecondary(primary, palette.art + palette.colors) }
}

/**
 * The mini player's fill with the Google quick theme and its Color on Accent:
 * the app's second accent ([rememberAppSecondaryAccent]); null otherwise,
 * for the usual surface.
 */
@Composable
fun miniPlayerAccentFill(primary: Color, artworkUrl: String?): Color? {
    val choice by CustomizationSettings.miniPlayerColor.collectAsStateWithLifecycle()
    val google = activeQuickTheme() == QuickTheme.GOOGLE
    if (!google || choice != MiniPlayerColor.ACCENT) return null
    // The player's second colour in the tone that always carries white words
    // (the same tone the tab pill and the die wear): see [secondaryToneForWhite].
    com.sudhanshu.musicpaglu.ui.player.SongPalette.shown?.let {
        return remember(it) { com.sudhanshu.musicpaglu.ui.player.googleMiniPlayerFill(it) }
    }
    return rememberAppSecondaryAccent(primary, artworkUrl).copy(alpha = 1f)
}

/**
 * [content] on [fill]: its words and glyphs colour flipped ([tonalInk]), its
 * second lines a shade of the fill ([accentSubtext]), both at 4.5:1. A null
 * fill leaves the theme as it is.
 */
@Composable
fun MiniPlayerAccentTheme(fill: Color?, content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    // One shape of tree with or without a fill. Called in a branch of its own
    // without one, [content] (the whole player, inside the panel) was a new
    // composition each time the fill came and went, as it does for a moment
    // at each change of song: the player was rebuilt from nothing twice per
    // skip, and with it its hold on the status bar, which came down each time.
    val scheme = if (fill == null) base else remember(fill, base) {
        // White words, always: the fill is a tone that carries them.
        val ink = if (com.sudhanshu.musicpaglu.ui.player.inkContrast(Color.White, fill) >= 4.5f) Color.White else tonalInk(fill)
        base.copy(
            surface = fill,
            onBackground = ink,
            onSurface = ink,
            onSurfaceVariant = androidx.compose.ui.graphics.lerp(fill, ink, 0.8f),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        content()
    }
}
