package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.sudhanshu.musicpaglu.ui.player.materialYouSecondaryFor
import com.sudhanshu.musicpaglu.ui.player.tonalInk
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint

/**
 * The Material You player's "…" menu and every page it opens (Add to
 * playlist, Song fixes and the rest) on its accent [fill]: the words colour
 * flipped ([tonalInk]), the second lines in the player's second accent made
 * to read on the fill, in place of grey, and the checkmarks, switches and
 * the button at the foot of a page in the player's second accent. Done as a
 * colour scheme, so the pages take it without each being told.
 */
@Composable
fun AccentMenuTheme(fill: Color, content: @Composable () -> Unit) {
    val secondary = materialYouSecondaryFor(fill)
    // The second lines in the second accent, made to read on the fill.
    val sub = com.sudhanshu.musicpaglu.ui.player.materialYouSubtextFor(fill.copy(alpha = 1f))
    val base = MaterialTheme.colorScheme
    val scheme = remember(fill, secondary, sub, base) {
        val solid = fill.copy(alpha = 1f)
        val ink = tonalInk(solid)
        val onSecondary = tonalInk(secondary)
        // Containers on the menu's pages (a field, a picked row, a playlist's
        // row): a step darker than the panel, as its grouped rows are, not
        // lifted toward the ink, which read brighter than the panel.
        val raised = segmentContainerTone(solid)
        base.copy(
            primary = secondary,
            onPrimary = onSecondary,
            primaryContainer = secondary,
            onPrimaryContainer = onSecondary,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondary,
            onSecondaryContainer = onSecondary,
            tertiary = secondary,
            onTertiary = onSecondary,
            background = solid,
            onBackground = ink,
            surface = solid,
            onSurface = ink,
            surfaceVariant = raised,
            onSurfaceVariant = sub,
            surfaceContainer = solid,
            surfaceContainerLow = solid,
            surfaceContainerHigh = raised,
            surfaceContainerHighest = raised,
            outline = ink.copy(alpha = 0.35f),
            outlineVariant = ink.copy(alpha = 0.16f),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        CompositionLocalProvider(
            LocalContentColor provides scheme.onSurface,
            LocalNowPlayingTint provides secondary,
            content = content,
        )
    }
}
