package com.sudhanshu.musicpaglu.ui.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import kotlinx.coroutines.launch

/**
 * A [ModalBottomSheet] that answers a predictive back swipe itself.
 *
 * The sheet shrinks toward the middle of its visible bottom edge as the swipe
 * goes, as every slide-up menu in the app does (see [predictiveBackShrink]);
 * letting go slides it off the bottom from there, and a cancelled swipe grows
 * it back. (The name is from when the swipe slid it down instead.)
 *
 * M3's own back stays off: from Android 13 it goes straight onto the window's
 * dispatcher, ahead of any back handler the sheet's content has, so a page
 * inside a sheet could not take back first.
 *
 * Takes only the parameters the app's sheets pass; everything else is M3's
 * default. The player sheet is not one of these: it runs its own motion.
 *
 * While Liquid Glass is on the sheet is made of it, like the app's menus,
 * rather than a slab of [containerColor]: it bends and frosts the page behind
 * it, as every menu does (see [glassMenu]). [containerColor] is the fill again with glass off, unsupported
 * or under "reduce dynamic blur". The glass samples the app's pages, so a sheet
 * that opens over something that is not one of them (the player, the Replay
 * story) passes [glass] false and keeps its solid fill.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlideDownBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(),
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    glass: Boolean = true,
    /**
     * What the glass bends, in place of the app's pages: the player's own
     * recording, for a sheet that opens over the player.
     */
    backdrop: com.sudhanshu.musicpaglu.ui.components.backdrop.Backdrop? = null,
    /**
     * The style its surface wears, where that is not the app's: the player's
     * own, for a sheet that opens over the player.
     */
    style: com.sudhanshu.musicpaglu.data.settings.AppStyle? = null,
    // A sheet that is always the whole screen below the status bar, however
    // much it holds. Give it a [sheetState] that skips the half-open stop.
    fullScreen: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Over the player (its recording given as [backdrop]), the sheet is in the
    // player's colours, not the app's: the player is dark whatever the app's
    // theme, so with a light app the rows were dark words on the dark glass.
    // See [playerSheetTone].
    val myFill = if (backdrop != null) com.sudhanshu.musicpaglu.ui.player.materialYouMenuFill()?.copy(alpha = 1f) else null
    when (playerSheetTone(overPlayer = backdrop != null, materialYouFill = myFill)) {
        PlayerSheetTone.APP -> SlideDownBottomSheetBody(
            onDismissRequest, sheetState, containerColor, dragHandle, glass, backdrop, style, fullScreen, null, content,
        )
        PlayerSheetTone.DARK -> com.sudhanshu.musicpaglu.ui.theme.ChromeTheme(dark = true) {
            // The second lines a step lighter than Dark's grey: on the player's
            // dark glass (its colours show through) that grey fell under 4.5:1.
            val dark = MaterialTheme.colorScheme
            val scheme = remember(dark) { dark.copy(onSurfaceVariant = PLAYER_SHEET_SUBTEXT) }
            MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
                SlideDownBottomSheetBody(
                    onDismissRequest, sheetState, PLAYER_SHEET_DARK_FILL, dragHandle, glass, backdrop, style, fullScreen, true, content,
                )
            }
        }
        PlayerSheetTone.ACCENT -> {
            val fill = myFill!!
            val base = MaterialTheme.colorScheme
            val scheme = remember(fill, base) { playerSheetAccentScheme(base, fill) }
            MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
                // Solid, as the Material You player's own drawers are.
                SlideDownBottomSheetBody(
                    onDismissRequest, sheetState, fill, dragHandle, false, null, style, fullScreen, null, content,
                )
            }
        }
    }
}

/** How a sheet is coloured: the app's theme, or over the player its dark glass or its Material You accent. */
enum class PlayerSheetTone { APP, DARK, ACCENT }

/**
 * A sheet's colours: the app's own away from the player; over it, the
 * Material You player's accent fill where that player is up ([materialYouFill]),
 * else the player's dark (light words on its dark glass, as its own drawers
 * have), whatever the app's theme. Pure, for the tests.
 */
fun playerSheetTone(overPlayer: Boolean, materialYouFill: Color?): PlayerSheetTone = when {
    !overPlayer -> PlayerSheetTone.APP
    materialYouFill != null -> PlayerSheetTone.ACCENT
    else -> PlayerSheetTone.DARK
}

/**
 * [base] on the Material You player's accent [fill]: its words in the ink
 * that reads on it, the second lines a shade of the fill toward it, both at
 * 4.5:1 or more. Pure, for the tests.
 */
fun playerSheetAccentScheme(base: androidx.compose.material3.ColorScheme, fill: Color): androidx.compose.material3.ColorScheme {
    val ink = com.sudhanshu.musicpaglu.ui.player.tonalInk(fill)
    val sub = com.sudhanshu.musicpaglu.ui.player.readableOn(androidx.compose.ui.graphics.lerp(fill, ink, 0.72f), fill, 4.5f)
    return base.copy(
        background = fill,
        onBackground = ink,
        surface = fill,
        onSurface = ink,
        surfaceVariant = androidx.compose.ui.graphics.lerp(fill, ink, 0.12f),
        onSurfaceVariant = sub,
        outline = androidx.compose.ui.graphics.lerp(fill, ink, 0.24f),
        primary = ink,
        onPrimary = fill,
    )
}

/** The fill of a sheet over the player without glass (Solid, or glass off): the player's dark. */
private val PLAYER_SHEET_DARK_FILL = Color(0xFF1C1C1E)

/** Under the glass of a sheet over the player: the player's own drawers' dark tint, so light words always read. */
val PLAYER_SHEET_GLASS_TINT = Color(0xFF121212).copy(alpha = 0.6f)

/** The second lines on a sheet over the player. */
val PLAYER_SHEET_SUBTEXT = Color(0xFFC8C8CE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlideDownBottomSheetBody(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    containerColor: Color,
    dragHandle: @Composable (() -> Unit)?,
    glass: Boolean,
    backdrop: com.sudhanshu.musicpaglu.ui.components.backdrop.Backdrop?,
    style: com.sudhanshu.musicpaglu.data.settings.AppStyle?,
    fullScreen: Boolean,
    /** The glass's tone, where it is not the app's: dark over the player. */
    glassDark: Boolean?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    // A style of its own decides for itself whether it blurs: the player's
    // Frost holds over an app that is Solid.
    val blurs = style?.let { it != com.sudhanshu.musicpaglu.data.settings.AppStyle.SOLID } ?: !reduceDynamicBlur
    val useGlass = glass && LocalLiquidGlassEnabled.current && isGlassSupported() && blurs
    val scrim = BottomSheetDefaults.ScrimColor
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismissRequest)
    // How far through a back swipe the listener is, 0..1, and where the
    // sheet's visible bottom edge is as a fraction of its height (the point it
    // shrinks toward).
    val backProgress = remember { Animatable(0f) }
    var backPivotY by remember { mutableFloatStateOf(1f) }
    // The window the sheet is laid out in, top to bottom, so the part of the
    // sheet actually on screen can be told from the part below the fold.
    var windowHeight by remember { mutableIntStateOf(0) }
    var sheetWidth by remember { mutableIntStateOf(0) }
    var sheetHeight by remember { mutableIntStateOf(0) }
    // Read out here, in the app's own window, where the bar is always reported.
    val statusBarTop = WindowInsets.statusBars.getTop(LocalDensity.current)
    // The handle and the insets go inside the sheet when it draws its own
    // surface to the full height, as they do on glass.
    val ownChrome = useGlass || fullScreen
    // Exactly the window less the status bar. A sheet left to its content
    // changes height as the content does: near full height its top slips
    // under the status bar and back, and M3 re-seats it on every change.
    val fill = if (fullScreen) {
        Modifier.layout { measurable, constraints ->
            if (!constraints.hasBoundedHeight) {
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            } else {
                val height = (constraints.maxHeight - statusBarTop).coerceAtLeast(0)
                val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                layout(placeable.width, height) { placeable.place(0, 0) }
            }
        }
    } else {
        Modifier
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier
            .onGloballyPositioned {
                sheetWidth = it.size.width
                sheetHeight = it.size.height
                windowHeight = it.findRootCoordinates().size.height
                // Kept up to date as the sheet settles (a list arriving changes its
                // height), not only when a swipe starts: a swipe started while it
                // was still growing or shrinking shrank about a stale point, and
                // the foot of the sheet floated off the screen's.
                if (backProgress.value == 0f && sheetHeight > 0) {
                    val top = it.positionInRoot().y
                    backPivotY = ((windowHeight - top) / sheetHeight).coerceIn(0f, 1f)
                }
            }
            .predictiveBackShrink({ backProgress.value }, { backPivotY }),
        sheetState = sheetState,
        shape = SheetShape,
        containerColor = if (useGlass) Color.Transparent else containerColor,
        scrimColor = scrim,
        // On glass the handle and the insets move inside the glass, so the
        // glass runs the sheet's whole height, under the navigation bar too.
        dragHandle = if (ownChrome) null else dragHandle,
        contentWindowInsets = if (ownChrome) {
            { WindowInsets(0, 0, 0, 0) }
        } else {
            { BottomSheetDefaults.windowInsets }
        },
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
    ) {
        // Over the player with its status bar hidden, the sheet's own window
        // would bring the bar back.
        com.sudhanshu.musicpaglu.ui.theme.FollowBarsAway()
        // With M3's back off, the dialog's dispatcher ends here.
        PredictiveBackHandler(enabled = sheetState.isVisible) { events ->
            // Only what is on screen: a half-open sheet is laid out at full
            // height with the rest of it below the window's edge.
            val top = runCatching { sheetState.requireOffset() }.getOrNull()
            backPivotY = if (top != null && windowHeight > 0 && sheetHeight > 0) {
                ((windowHeight - top) / sheetHeight).coerceIn(0f, 1f)
            } else {
                1f
            }
            try {
                events.collect { event -> backProgress.snapTo(event.progress) }
                // Carried on from where the swipe left it, as a drag would be.
                scope.launch {
                    try {
                        sheetState.hide()
                    } finally {
                        dismiss()
                        backProgress.snapTo(0f)
                    }
                }
            } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
                scope.launch { backProgress.animateTo(0f, spring()) }
                throw cancelled
            }
        }
        if (ownChrome) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .then(fill)
                    .predictiveBackShrinkContent({ backProgress.value }, { sheetWidth }, { sheetHeight }, { backPivotY }),
            ) {
                if (useGlass) {
                    // Behind the rows, and on past the foot of the sheet, so
                    // the glass's rim shows at its top and sides only: open all
                    // the way, its bottom edge was a line along the screen's foot.
                    // In [style] where one is given: glass, frost or solid.
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalStyleOverride provides (style ?: LocalStyleOverride.current),
                    ) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .layout { measurable, constraints ->
                                val overhang = SHEET_OVERHANG.roundToPx()
                                val placeable = measurable.measure(
                                    constraints.copy(
                                        minHeight = constraints.minHeight + overhang,
                                        maxHeight = constraints.maxHeight + overhang,
                                    ),
                                )
                                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                            }
                            // Over the sheet's scrim, which the backdrop doesn't
                            // record, and frosted at least enough that the page's
                            // text doesn't come through sharp behind the rows.
                            .then(
                                if (backdrop != null) {
                                    Modifier.glassMenu(SheetShape, backdrop = backdrop, underlay = if (glassDark == true) PLAYER_SHEET_GLASS_TINT.compositeOver(scrim) else scrim, minBlurDp = SHEET_MIN_BLUR_DP, dark = glassDark)
                                } else {
                                    Modifier.glassMenu(SheetShape, underlay = scrim, minBlurDp = SHEET_MIN_BLUR_DP, dark = glassDark)
                                },
                            ),
                    )
                    }
                }
                if (style == com.sudhanshu.musicpaglu.data.settings.AppStyle.FROST) {
                    // Run on past the foot, as the glass is, so the hairline
                    // is along the top and down the sides only.
                    Box(
                        Modifier
                            .matchParentSize()
                            .layout { measurable, constraints ->
                                val overhang = SHEET_OVERHANG.roundToPx()
                                val placeable = measurable.measure(
                                    constraints.copy(
                                        minHeight = constraints.minHeight + overhang,
                                        maxHeight = constraints.maxHeight + overhang,
                                    ),
                                )
                                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                            }
                            .border(GLASS_EDGE_WIDTH, surfaceEdgeColor(), SheetShape),
                    )
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .then(if (fullScreen) Modifier.fillMaxHeight() else Modifier)
                        .windowInsetsPadding(BottomSheetDefaults.windowInsets),
                ) {
                    if (dragHandle != null) {
                        Box(Modifier.align(Alignment.CenterHorizontally)) { dragHandle() }
                    }
                    content()
                }
            }
        } else {
            content()
        }
    }
}

/** M3's own sheet shape, as a [RoundedCornerShape]: the glass's lens needs a corner-based one. */
private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** How far a glass sheet's glass runs on past the foot of the sheet: see [SlideDownBottomSheet]. */
private val SHEET_OVERHANG = 16.dp

/** The least frost a glass sheet gives the page behind it, in dp. */
private const val SHEET_MIN_BLUR_DP = 16f
