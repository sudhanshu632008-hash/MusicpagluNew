package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.ui.components.backdrop.backdrops.LayerBackdrop
import com.sudhanshu.musicpaglu.ui.player.AppPlayerGlass
import com.sudhanshu.musicpaglu.ui.player.LocalPlayerGlass
import com.sudhanshu.musicpaglu.ui.player.PlayerDrawer
import com.sudhanshu.musicpaglu.ui.player.PlayerDrawerScrim
import dev.chrisbanes.haze.HazeState

/**
 * A page's long-press menu in the player's drawer: the same liquid glass, the
 * same slide up and away, the same predictive back swipe and the same rim kept
 * off the bottom edge as the Audio output drawer — see [PlayerDrawer].
 *
 * The glass bends the app's pages ([backdrop], null when nothing records them:
 * glass off, or "Reduce dynamic blur" on), and is the same glass every other
 * menu is made of; see [glassMenu].
 */
@Composable
fun GlassMenuDrawer(
    backdrop: LayerBackdrop?,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    /**
     * Drawn as the app's bars are, with no dim over the page and no wash of
     * its own, so it shows the glass exactly as the rest of the app wears it.
     * The Liquid Glass options drawer is one: it is the preview of what they do.
     */
    seeThrough: Boolean = false,
    /**
     * A menu's options (a dial tile's, a card's): in the Google theme the
     * drawer is then solid in the accent ([menuFill]) with its options in
     * Material 3's grouped containers, as the ⋮ menus are.
     */
    grouped: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val accentFill = menuFill()?.takeIf { grouped && !seeThrough }
    val segments = segmentedMenuGroups(solid = accentFill != null)
    val glass = remember(backdrop, accentFill) { backdrop?.takeIf { accentFill == null }?.let(::AppPlayerGlass) }
    val ground = accentFill ?: MaterialTheme.colorScheme.background
    CompositionLocalProvider(LocalPlayerGlass provides glass) {
        PlayerDrawer(
            hazeState = hazeState,
            title = null,
            onDismiss = onDismiss,
            handlesBack = true,
            glassTint = if (seeThrough) null else ground.copy(alpha = 0.6f),
            surfaceColor = ground,
            contentColor = if (accentFill != null) com.sudhanshu.musicpaglu.ui.player.tonalInk(accentFill) else MaterialTheme.colorScheme.onBackground,
            // The menu's rows carry their own inset, edge to edge.
            horizontalPadding = 0.dp,
            scrimColor = if (seeThrough) Color.Transparent else PlayerDrawerScrim,
            solid = accentFill != null,
        ) {
            if (accentFill == null) {
                content()
            } else {
                AccentMenuTheme(accentFill) {
                    CompositionLocalProvider(LocalSegmentGroups provides segments) {
                        androidx.compose.foundation.layout.Column(
                            androidx.compose.ui.Modifier.segmentPanel(segments),
                            content = content,
                        )
                    }
                }
            }
        }
    }
}
