package com.sudhanshu.musicpaglu.ui.tablet

import androidx.compose.foundation.background
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.R

/**
 * The player docked on the right of a split window ([tabletSplitOn]), or the
 * whole window while [fullScreen]: the player itself ([content]), a hairline
 * between it and the pages, a soft band under the status bar, and the button
 * at its top left that takes it to the full window and back.
 *
 * The way between the two is a grow: the pane's left edge travels to the
 * window's ([grow] 0 to 1) while the player, already laid out at the size it
 * is going to (so never squeezed), is uncovered as the edge passes and comes
 * up from [shown] 0 to 1. It slides as the edge goes: its middle travels from
 * the pane's middle to the window's, so the controls move over to the left
 * with the edge, in one motion.
 */
@Composable
fun BoxScope.DockedPlayerPane(
    paneWidth: Dp,
    windowWidth: Dp,
    fullScreen: Boolean,
    onToggleFullScreen: () -> Unit,
    shown: () -> Float,
    grow: () -> Float,
    /** Off with nothing playing: there is no player to make bigger. */
    fullScreenButton: Boolean = true,
    content: @Composable () -> Unit,
) {
    val divider = MaterialTheme.colorScheme.onBackground.copy(alpha = PANE_DIVIDER_ALPHA)
    val floor = MaterialTheme.colorScheme.background
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .fillMaxHeight()
            // The edge, between the pane's and the window's.
            .layout { measurable, constraints ->
                val g = grow().coerceIn(0f, 1f)
                val width = (paneWidth.toPx() + (windowWidth.toPx() - paneWidth.toPx()) * g).roundToInt()
                    .coerceIn(0, constraints.maxWidth)
                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(width, placeable.height) { placeable.place(0, 0) }
            }
            .graphicsLayer { clip = true }
            // Under the player, for the part of the edge's travel it does not cover.
            .drawBehind { drawRect(floor) },
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .fillMaxHeight()
                // Laid out at the size it is going to be, whatever the edge is doing.
                .wrapContentWidth(Alignment.End, unbounded = true)
                .width(if (fullScreen) windowWidth else paneWidth)
                .graphicsLayer {
                    alpha = shown()
                    // The player slides with the edge, not in place under it:
                    // the full screen player's middle sits over the pane's
                    // middle as the edge starts out, and the pane's player
                    // sits over the window's middle as it ends.
                    val gap = (windowWidth.toPx() - paneWidth.toPx()) / 2f
                    val g = grow().coerceIn(0f, 1f)
                    translationX = if (fullScreen) gap * (1f - g) else -gap * g
                }
                .drawWithContent {
                    drawContent()
                    // The status bar's glyphs are the pages' beside it: a soft band
                    // under them in their contrast, so they read on any sleeve.
                    if (!fullScreen) {
                        val band = statusTop.toPx() * STATUS_BAND_DEPTH
                        val tone = if (com.sudhanshu.musicpaglu.ui.theme.PageStatusBarIcons.dark) {
                            Color.White.copy(alpha = STATUS_BAND_LIGHT_ALPHA)
                        } else {
                            Color.Black.copy(alpha = STATUS_BAND_DARK_ALPHA)
                        }
                        drawRect(
                            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                0f to tone,
                                0.55f to tone.copy(alpha = tone.alpha * 0.6f),
                                1f to Color.Transparent,
                                startY = 0f,
                                endY = band,
                            ),
                            size = Size(size.width, band),
                        )
                    }
                },
        ) {
            content()
            // With the player, wherever the edge is. Out of the way of a
            // subview's own header (the lyrics, the queue), which starts where
            // it sits; back as the subview goes.
            val subviewUp = com.sudhanshu.musicpaglu.ui.player.PlayerSubviews.open && !fullScreen
            androidx.compose.animation.AnimatedVisibility(
                // Gone too while the controls are stood down over a clip, and back with them.
                visible = fullScreenButton && !subviewUp && !com.sudhanshu.musicpaglu.ui.player.PlayerSubviews.controlsAway,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 12.dp, top = 8.dp),
            ) {
                FullScreenButton(fullScreen = fullScreen, onClick = onToggleFullScreen)
            }
        }
        // Over the player, so its own artwork does not hide it.
        Box(
            Modifier
                .fillMaxHeight()
                .width(PANE_DIVIDER)
                .drawBehind { if (grow() < 1f) drawRect(divider) },
        )
    }
}

/**
 * The docked player's way to the full window and back: a round button over
 * the player's top left, dark glass with a white glyph, as the player's own
 * buttons over its artwork are, so it reads on any sleeve.
 */
@Composable
private fun FullScreenButton(fullScreen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(if (fullScreen) R.string.player_exit_full_screen else R.string.player_full_screen)
    Box(
        modifier
            .size(FULL_SCREEN_BUTTON)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.32f))
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (fullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * The docked pane with nothing to play: the app's mark and a line saying so,
 * quiet on the page's own colour, rather than an empty column.
 */
@Composable
fun NothingPlayingPane(modifier: Modifier = Modifier) {
    // Said only once nothing has come for a moment: at launch the last queue
    // is still being put back, and the line would flash up before the player.
    val shown = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(NOTHING_PLAYING_WAIT_MS)
        shown.animateTo(1f, androidx.compose.animation.core.tween(PANE_SWITCH_IN_MS))
    }
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .graphicsLayer { alpha = shown.value }
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        com.sudhanshu.musicpaglu.ui.components.SquareLogo(
            modifier = Modifier.size(56.dp),
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.player_nothing_playing),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.player_nothing_playing_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** The hairline between the pages and the docked player. */
private val PANE_DIVIDER = 1.dp

/** How strong that hairline is, of the page's text colour: a hint, not a bar. */
private const val PANE_DIVIDER_ALPHA = 0.10f

/** How far below the status bar the band under its glyphs fades out, in status bars. */
private const val STATUS_BAND_DEPTH = 1.8f

/** The band's strength under dark glyphs (a light page beside), and under light ones. */
private const val STATUS_BAND_LIGHT_ALPHA = 0.42f
private const val STATUS_BAND_DARK_ALPHA = 0.34f

/** The full screen button's size: the player's own small round buttons' size. */
private val FULL_SCREEN_BUTTON = 40.dp

/** How long the empty pane waits for a song before it says there is none. */
private const val NOTHING_PLAYING_WAIT_MS = 1_500L

/** How long the docked player takes to fade out, before it changes shape. */
const val PANE_SWITCH_OUT_MS = 90

/** How long it takes to fade back in, in its new shape. */
const val PANE_SWITCH_IN_MS = 280

/** How long the pane's edge takes to travel to the window's edge, or back. */
const val PANE_GROW_MS = 380
