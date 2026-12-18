package com.sudhanshu.musicpaglu.ui.components

import com.sudhanshu.musicpaglu.ui.components.LocalSegmentGroups
import com.sudhanshu.musicpaglu.ui.components.SEGMENT_INNER_CORNER
import com.sudhanshu.musicpaglu.ui.components.SEGMENT_ROW_GAP
import com.sudhanshu.musicpaglu.ui.components.SegmentGroups
import com.sudhanshu.musicpaglu.ui.components.menuSegment
import com.sudhanshu.musicpaglu.ui.components.menuSegmentBreak
import com.sudhanshu.musicpaglu.ui.components.segmentPanel
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.ui.components.backdrop.Backdrop
import com.sudhanshu.musicpaglu.ui.utils.containSheetGestures
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlin.math.roundToInt

/**
 * The colours of an iOS-style menu panel: a charcoal or frost slab with its
 * own label greys, rather than the theme's surface roles — the panel floats
 * over artwork as often as over a page, and the theme's containers were tuned
 * for neither.
 */
@Immutable
data class IosMenuColors(
    val dark: Boolean,
    val fill: Color,
    val rim: Color,
    val label: Color,
    val secondaryLabel: Color,
    val separator: Color,
    /** The rounded fill under the row a finger is on. */
    val pressed: Color,
)

private val DarkMenu = IosMenuColors(
    dark = true,
    fill = Color(0xFF1C1C1E),
    rim = Color.White.copy(alpha = 0.10f),
    label = Color.White,
    secondaryLabel = Color.White.copy(alpha = 0.70f),
    separator = Color.White.copy(alpha = 0.10f),
    pressed = Color.White.copy(alpha = 0.10f),
)

private val LightMenu = IosMenuColors(
    dark = false,
    fill = Color(0xFFF6F6F7),
    rim = Color.Black.copy(alpha = 0.06f),
    label = Color(0xFF1A1A1A),
    secondaryLabel = Color(0xFF1A1A1A).copy(alpha = 0.55f),
    separator = Color.Black.copy(alpha = 0.09f),
    pressed = Color.Black.copy(alpha = 0.07f),
)

/**
 * A fill for the menu panels below this point, with colour-flipped words on
 * it: the Material You player's "…" menu, in its controls' accent. Null for
 * the theme's own panels.
 */
val LocalMenuFill = androidx.compose.runtime.staticCompositionLocalOf<Color?> { null }

/**
 * The fill the menus here are solid in, or null for the theme's own panels:
 * [LocalMenuFill] where one is set (the Material You player), and in the
 * Google theme the accent, as Material 3's menus wear it: the page's colour
 * on an album, artist or playlist page ([PageChromeAccent]), the song's
 * accent as the theme's filled controls wear it on the main tabs.
 */
@Composable
fun menuFill(): Color? {
    // Every read made every time: a composable read on one side of an elvis
    // moves the slots when the theme flips.
    val own = LocalMenuFill.current
    val google = googleTheme()
    val page = PageChromeAccent.current
    // The song's first colour as the Google theme wears it on its filled
    // controls (the Material You player's buttons): the scheme's own primary
    // container is Material's stock purple, which the theme never sets.
    val song = com.sudhanshu.musicpaglu.ui.player.googleSongColors()?.primary
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primary = MaterialTheme.colorScheme.primary
    val accent = remember(song, primary, dark) { com.sudhanshu.musicpaglu.ui.player.materialYouFill(song ?: primary, dark) }
    return own ?: if (google) googleMenuFill(page, accent) else null
}

/**
 * A popup's own row in Material 3's grouped containers where its panel is
 * grouped (the Google theme): inset from the panel's sides, in its container
 * ([menuSegment]), which also shapes its press. Nothing elsewhere.
 */
@Composable
fun Modifier.groupedRow(): Modifier =
    if (LocalSegmentGroups.current != null) padding(horizontal = 8.dp).menuSegment() else this

/** The Google theme's menu fill: the [page]'s colour where it has one, else the app's [accent]. Pure. */
fun googleMenuFill(page: Color?, accent: Color): Color = (page ?: accent).copy(alpha = 1f)

/** The panel colours for the theme in force, or for [menuFill] where there is one. */
@Composable
fun iosMenuColors(): IosMenuColors {
    menuFill()?.let { fill ->
        val sub = com.sudhanshu.musicpaglu.ui.player.materialYouSubtextFor(fill.copy(alpha = 1f))
        return remember(fill, sub) { accentMenuColors(fill, sub) }
    }
    return if (MaterialTheme.colorScheme.background.luminance() < 0.5f) DarkMenu else LightMenu
}

/** A menu panel filled with [fill]: its words, lines and pressed rows in [fill]'s colour-flipped ink. */
fun accentMenuColors(fill: Color, subtext: Color = com.sudhanshu.musicpaglu.ui.player.accentSubtext(fill.copy(alpha = 1f))): IosMenuColors {
    val solid = fill.copy(alpha = 1f)
    val ink = com.sudhanshu.musicpaglu.ui.player.tonalInk(solid)
    return IosMenuColors(
        dark = solid.luminance() < 0.4f,
        fill = solid,
        rim = ink.copy(alpha = 0.14f),
        label = ink,
        secondaryLabel = subtext,
        separator = ink.copy(alpha = 0.16f),
        pressed = ink.copy(alpha = 0.10f),
    )
}

private val IOS_MENU_RADIUS = 26.dp

/** The panel's silhouette: a large, rounded corner. */
val IosMenuShape = RoundedCornerShape(IOS_MENU_RADIUS)

/** Wide enough for "Remove from listening history" on one line or two. */
val IosMenuWidth = 256.dp

/**
 * What a menu's own content asks of the panel it is in: kept clear of the
 * status bar and the camera cutout (even with the bar hidden), and wide
 * enough for a page with a long title. The panel follows both smoothly.
 */
class MenuPanelRequest {
    var belowBars by mutableStateOf(false)
    var wide by mutableStateOf(false)

    /** The menu's own scrolling list keeps the room at its top and foot (see [menuScrollPadding]). */
    var padsItself by mutableStateOf(false)
}

/**
 * The room at the top and foot of a menu, kept inside its scrolling list
 * rather than round it: the list then reaches the panel's edges, and what
 * scrolls past them is cut by the panel's own rounded corners, not by a
 * straight line just inside them. Outside a panel, nothing.
 */
@Composable
fun Modifier.menuScrollPadding(): Modifier {
    val request = LocalMenuPanelRequest.current ?: LocalMenuScrollRoom.current ?: return this
    androidx.compose.runtime.DisposableEffect(request) {
        request.padsItself = true
        onDispose { request.padsItself = false }
    }
    return padding(vertical = MENU_PANEL_PADDING)
}

/** The room at a menu panel's top and foot. */
private val MENU_PANEL_PADDING = 8.dp

/**
 * Set by a menu panel that only wants its room kept inside its list (see
 * [menuScrollPadding]) and asks nothing else of what is in it: the menu a
 * held row lifts into ([HeldContextMenu]).
 */
val LocalMenuScrollRoom = androidx.compose.runtime.staticCompositionLocalOf<MenuPanelRequest?> { null }

/** Set by [IosMenuPopover] around its content; null where a menu has no panel to ask. */
val LocalMenuPanelRequest = androidx.compose.runtime.staticCompositionLocalOf<MenuPanelRequest?> { null }

/** How wide the panel gets for a page that asks for [MenuPanelRequest.wide]. */
private val IosMenuWidePageWidth = 336.dp

/**
 * The menu's material, without its contents.
 *
 * With Liquid Glass on, it is Dial's liquid glass, sampling [backdrop] (the
 * app's pages, or the player's own) and following the user's Liquid Glass
 * options — transparency, tint and blur. With it off, it is the frosted slab
 * iOS draws: [hazeState] blurred under a translucent fill when there is a page
 * haze to blur, and the plain slab when there is not.
 *
 * "Reduce dynamic blur" turns both off and leaves the opaque slab: an unblurred
 * page seen through it is exactly what the frost was there to prevent.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun Modifier.iosMenuPanel(
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    colors: IosMenuColors = iosMenuColors(),
    /** False where the caller casts [iosMenuShadow] itself, apart from the panel. */
    castsShadow: Boolean = true,
    /** The scrim the panel is drawn on, for its glass; see [LocalGlassUnderlay]. */
    underlay: Color = LocalGlassUnderlay.current,
): Modifier {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val glass = LocalLiquidGlassEnabled.current && isGlassSupported() && !reduceDynamicBlur && backdrop != null
    val accentFill = menuFill()
    val shadowed = if (castsShadow && (!glass || accentFill != null)) iosMenuShadow() else this
    return when {
        // The Material You player's "…" menu: solid, in its accent.
        accentFill != null -> shadowed
            .clip(IosMenuShape)
            .background(accentFill.copy(alpha = 1f))
            .border(0.5.dp, colors.rim, IosMenuShape)
        glass -> shadowed.clip(IosMenuShape).glassMenu(IosMenuShape, backdrop = backdrop!!, underlay = underlay)
        // The Frost style's material, as the mini player and the sheets wear
        // it: the page blurred 24 dp under the theme's surface, see-through.
        // A thin material with a second fill over it was far darker.
        !reduceDynamicBlur && hazeState != null -> shadowed
            .clip(IosMenuShape)
            .optimizedHazeEffect(
                state = hazeState,
                style = dev.chrisbanes.haze.HazeStyle(
                    backgroundColor = colors.fill,
                    tints = listOf(dev.chrisbanes.haze.HazeTint(frostFill())),
                    blurRadius = 24.dp,
                    noiseFactor = 0f,
                    fallbackTint = dev.chrisbanes.haze.HazeTint(colors.fill.copy(alpha = 0.92f)),
                ),
            )
            .border(GLASS_EDGE_WIDTH, surfaceEdgeColor(), IosMenuShape)
        // Solid: the theme's own surface, as the Home and Library "…" menus
        // ([popupSurface]) are filled. That surface carries the accent colour
        // when it is on; the charcoal slab never did, so the player's "…"
        // menu stayed grey in the Solid style.
        reduceDynamicBlur -> shadowed
            .clip(IosMenuShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(GLASS_EDGE_WIDTH, surfaceEdgeColor(), IosMenuShape)
        else -> shadowed
            .clip(IosMenuShape)
            .background(colors.fill)
            .border(0.5.dp, colors.rim, IosMenuShape)
    }
}

/** The shadow the menu panel casts. */
fun Modifier.iosMenuShadow(): Modifier = shadow(
    elevation = 24.dp,
    shape = IosMenuShape,
    ambientColor = Color.Black.copy(alpha = 0.30f),
    spotColor = Color.Black.copy(alpha = 0.30f),
    clip = false,
)

/** The break between groups: a hairline inset from the panel's edges, with air either side. */
@Composable
fun IosMenuSeparator(colors: IosMenuColors = iosMenuColors()) {
    // Material 3's segmented list: the gap between groups is the break.
    if (com.sudhanshu.musicpaglu.ui.components.LocalSegmentGroups.current != null) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(com.sudhanshu.musicpaglu.ui.components.SEGMENT_GROUP_GAP - com.sudhanshu.musicpaglu.ui.components.SEGMENT_ROW_GAP)
                .menuSegmentBreak(),
        )
        return
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(17.dp)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.separator),
        )
    }
}

/** How far a menu row or tile that can't be used now fades: [IosMenuRow]'s disabled look. */
const val MENU_DISABLED_ALPHA = 0.4f

/** How long a quick tile takes to fade to [MENU_DISABLED_ALPHA]. */
const val MENU_TILE_DIM_MS = 300

/** The tiles across the top of a menu: the actions reached for most, side by side. */
@Composable
fun IosMenuQuickActions(content: @Composable RowScope.() -> Unit) {
    val segmented = LocalSegmentGroups.current != null
    val tiles = remember { QuickTiles() }
    androidx.compose.runtime.CompositionLocalProvider(LocalQuickTiles provides tiles.takeIf { segmented }) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Its own group in a segmented panel: the rows either side of it start and end theirs here.
            .menuSegmentBreak()
            .then(if (segmented) Modifier.padding(bottom = SEGMENT_GROUP_GAP - SEGMENT_ROW_GAP) else Modifier)
            .height(if (segmented) 84.dp else 66.dp)
            .padding(horizontal = if (segmented) 8.dp else 10.dp),
        horizontalArrangement = Arrangement.spacedBy(if (segmented) SEGMENT_ROW_GAP else 4.dp),
        content = content,
    )
    }
}

/** One tile of [IosMenuQuickActions]: the glyph over a short label. */
@Composable
fun RowScope.IosMenuQuickAction(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    enabled: Boolean = true,
    /**
     * Where it leads turned out not to be there (a video with no album page):
     * the glyph and label fade to [MENU_DISABLED_ALPHA] over
     * [MENU_TILE_DIM_MS], in their own colour, and the tile stays where it is
     * and still takes a tap (which says why). Never a change of colour.
     */
    dimmed: Boolean = false,
    /** Draws the glyph in place of [icon], given its tint and size — the like heart. */
    iconContent: (@Composable (tint: Color, size: Dp) -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = iosMenuColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val color = if (enabled) colors.label else colors.secondaryLabel
    // Read in the layer only: the fade redraws, it doesn't recompose.
    val dim = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (dimmed) MENU_DISABLED_ALPHA else 1f,
        animationSpec = androidx.compose.animation.core.tween(MENU_TILE_DIM_MS),
        label = "tileDim",
    )
    val dimLayer = Modifier.graphicsLayer { alpha = dim.value }
    // Material 3: a tonal tile, a step further off the panel than the rows.
    val tonal = LocalSegmentGroups.current?.let { quickActionTone(it.fill, colors.label) }
    // The tiles as one group across: the outer ends round, the inner corners small.
    val tiles = LocalQuickTiles.current
    val tileId = remember { Any() }
    if (tiles != null) androidx.compose.runtime.DisposableEffect(tiles) { onDispose { tiles.x.remove(tileId) } }
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .then(
                if (tiles != null && tonal != null) {
                    Modifier
                        .onGloballyPositioned { tiles.x[tileId] = it.positionInParent().x }
                        .graphicsLayer {
                            shape = tiles.shapeOf(tileId)
                            clip = true
                        }
                        .drawBehind { drawOutline(tiles.shapeOf(tileId).createOutline(size, layoutDirection, this), tonal) }
                } else {
                    Modifier.clip(RoundedCornerShape(16.dp))
                },
            )
            .background(if (pressed) colors.pressed else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (iconContent != null) {
            Box(dimLayer) { iconContent(tint ?: color, 23.dp) }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint ?: color,
                modifier = Modifier.size(23.dp).then(dimLayer),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = color,
            modifier = dimLayer,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * One line of an iOS-style menu: the glyph leading in a fixed column, so the
 * labels line up whether a row has one or not, then the label with an
 * optional dimmer line under it, and an optional value at the far end.
 *
 * Pressing paints a rounded fill under the row rather than a ripple, the way
 * the panel's own platform does it.
 */
@Composable
fun IosMenuRow(
    label: String,
    icon: ImageVector?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    description: String? = null,
    value: String? = null,
    iconTint: Color? = null,
    labelColor: Color? = null,
    valueColor: Color? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    /** Draws the glyph in place of [icon], given its tint and size — the like heart. */
    iconContent: (@Composable (tint: Color, size: Dp) -> Unit)? = null,
    /** A long press, where the row has one, and what it does for TalkBack. */
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
) {
    val colors = iosMenuColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha = if (enabled) 1f else MENU_DISABLED_ALPHA
    val foreground = labelColor ?: colors.label
    val segmented = LocalSegmentGroups.current != null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            // Its own container in a segmented panel (see [menuSegment]),
            // which also shapes the press fill.
            .then(if (segmented) Modifier.menuSegment() else Modifier.clip(RoundedCornerShape(14.dp)))
            .background(if (pressed) colors.pressed else Color.Transparent)
            .then(
                if (onClick != null && onLongClick != null) {
                    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        onLongClickLabel = longClickLabel,
                        onLongClick = onLongClick,
                        onClick = onClick,
                    )
                } else if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .heightIn(min = if (segmented) 56.dp else 44.dp)
            .padding(start = if (segmented) 14.dp else 12.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
            if (iconContent != null) {
                iconContent((iconTint ?: foreground).copy(alpha = alpha), 21.dp)
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = (iconTint ?: foreground).copy(alpha = alpha),
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                color = foreground.copy(alpha = alpha),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    letterSpacing = (-0.3).sp,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (description != null) {
                Text(
                    text = description,
                    color = colors.secondaryLabel.copy(alpha = colors.secondaryLabel.alpha * alpha),
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = value,
                color = (valueColor ?: colors.secondaryLabel).copy(alpha = alpha),
                fontSize = 15.sp,
                maxLines = 1,
            )
        }
        trailing?.invoke()
    }
}

/**
 * A menu hung off a button rather than lifted out of a list — the ⋮ on a row,
 * the ⋯ on a release page and the player's ⋯ all open their menu this way. The
 * panel lines its trailing edge up with [anchor]'s and grows out of the button
 * itself: for one in the lower half of the screen, as the player's ⋯ is, it
 * settles at the bottom; for one higher up, a row's ⋮ near the top of a list,
 * it hangs down from the button's top. With no anchor it takes the bottom end
 * and grows from its bottom corner.
 *
 * Drawn in place, over whatever it is composed on top of, on [iosMenuPanel]'s
 * material: Liquid Glass bending [backdrop] while that is on, the page's
 * [hazeState] frosted while it is off. Both of the app's accessibility switches
 * hold: "Reduce animation" (or the system's animator scale at zero) makes the
 * growth a short fade, and "Reduce dynamic blur" an opaque slab.
 *
 * [item] is non-null while the menu is wanted. The last one is kept so the
 * panel can play its way out after the caller has already let go of it, the
 * same arrangement [HeldContextMenu] uses.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun <T : Any> IosMenuPopover(
    item: T?,
    anchor: Rect?,
    onDismiss: () -> Unit,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    content: @Composable (T) -> Unit,
) {
    var last by remember { mutableStateOf<Pair<T, Rect?>?>(null) }
    val requested = item?.let { it to anchor }
    if (requested != null && requested.first != last?.first) {
        SideEffect { last = requested }
    }
    val shown = requested ?: last ?: return
    val (menuItem, menuAnchor) = shown
    val open = item != null

    val reduceMotion = menuReduceMotion()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    // Glass draws no shadow of its own; the frosted and solid slabs do, cast
    // here off the growing window rather than the full panel.
    // A solid accent panel (the Material You player, the Google theme) is no glass.
    val glass = LocalLiquidGlassEnabled.current && isGlassSupported() && !reduceDynamicBlur && backdrop != null &&
        menuFill() == null
    val density = LocalDensity.current
    val cornerRadius = with(density) { IOS_MENU_RADIUS.toPx() }
    val shadowPx = if (glass) 0f else with(density) { 24.dp.toPx() }

    val progress = remember { Animatable(0f) }
    // The panel turns into the button it hangs off — see [MenuMorph].
    LaunchedEffect(open) {
        progress.runMenuMorph(open, menuAnchor, reduceMotion)
        if (!open) last = null
    }
    val geometry = remember { MenuMorphGeometry() }

    // Composed after whatever it is drawn over, so back closes the menu first
    // — inside the player's sheet too, rather than taking the player down.
    // The swipe folds the panel back toward its button as it goes, and letting
    // go finishes the fold; abandoning it opens the panel out again.
    androidx.activity.compose.PredictiveBackHandler(enabled = open) { events ->
        var committed = false
        try {
            events.collect { event ->
                val value = 1f - MENU_BACK_FOLD * event.progress.coerceIn(0f, 1f)
                progress.snapTo(value)
                if (menuAnchor != null) MenuMorph.publish(menuAnchor, value)
            }
            committed = true
            onDismiss()
        } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
            if (!committed) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    progress.animateTo(1f, menuMorphOpenSpec(reduceMotion)) {
                        if (menuAnchor != null) MenuMorph.publish(menuAnchor, value)
                    }
                }
            }
            throw cancelled
        }
    }

    // Darker behind the menu in the dark theme, paler in the light one.
    val scrim = menuScrimColor()
    val insets = WindowInsets.safeDrawing
    val fullStatusBar = WindowInsets.statusBarsIgnoringVisibility
    val cameraCutout = WindowInsets.displayCutout
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    val keyboardUp = WindowInsets.isImeVisible
    val request = remember { MenuPanelRequest() }
    val belowBars by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (open && request.belowBars) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
        label = "menuBelowBars",
    )
    val wideness by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (open && request.wide) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
        label = "menuWide",
    )
    var overlayOffset by remember { mutableStateOf(Offset.Zero) }

    Layout(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOffset = it.positionInWindow() }
            // Nothing under the menu moves while it is up: a drag that the
            // rows didn't take would otherwise reach the sheet the player is
            // in and pull the whole player down. Taps still go through.
            .containSheetGestures(),
        content = {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                    .background(scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = open,
                        onClick = onDismiss,
                    ),
            )
            Box(
                Modifier
                    // Taps between rows land on the panel, not the scrim under it.
                    .pointerInput(Unit) {}
                    .iosMenuPanel(backdrop = backdrop, hazeState = hazeState, castsShadow = false, underlay = scrim)
                    .menuMorphRim(geometry, { progress.value }, cornerRadius, reduceMotion),
                propagateMinConstraints = true,
            ) {
                // The Google theme and the Material You player, on a solid
                // panel: the options as Material 3's segmented list. Glass and
                // frost keep their rows on the material.
                val segments = segmentedMenuGroups(
                    solid = menuFill() != null || (!glass && (reduceDynamicBlur || hazeState == null)),
                )
                Column(
                    Modifier
                        // The panel is placed clear of the bars and the keyboard
                        // (safeDrawing, below): its pages keep no room for them
                        // again. The new-playlist form's imePadding added the
                        // keyboard a second time and pushed the menu up off the top.
                        .consumeWindowInsets(insets)
                        .menuMorphContent({ progress.value }, reduceMotion)
                        .segmentPanel(segments)
                        // Kept by the list itself where it scrolls: see [menuScrollPadding].
                        .padding(vertical = if (request.padsItself) 0.dp else MENU_PANEL_PADDING),
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalMenuPanelRequest provides request,
                        LocalSegmentGroups provides segments,
                    ) {
                        // The Material You player's menu: its pages in the accent too.
                        val accentFill = menuFill()
                        if (accentFill != null) AccentMenuTheme(accentFill) { content(menuItem) } else content(menuItem)
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val margin = 14.dp.roundToPx()
        val anchorBounds = menuAnchor?.translate(-overlayOffset)
        // Kept below the status bar's full height and the camera, always: with
        // the status bar hidden the player's ⋯ is up in the bar's room, and a
        // menu let up to it crossed the camera. See [menuSafeTop].
        // A little air under it even for a menu that grows from a button up there.
        val insetTop = menuSafeTop(insets.getTop(this), fullStatusBar.getTop(this), cameraCutout.getTop(this)) +
            4.dp.roundToPx()
        val top = insetTop + 8.dp.roundToPx()
        val bottom = height - insets.getBottom(this) - 12.dp.roundToPx()
        // For a page that asks to clear the bars: below the status bar's full
        // height and the camera, whether or not the bar is showing.
        val barsTop = maxOf(
            insets.getTop(this),
            fullStatusBar.getTop(this),
            cameraCutout.getTop(this),
        ) + 8.dp.roundToPx()
        val clearTop = lerp(top, maxOf(top, barsTop), belowBars)

        val scrimPlaceable = measurables[0].measure(Constraints.fixed(width, height))
        val panelWidth = lerp(IosMenuWidth.roundToPx(), maxOf(IosMenuWidth, IosMenuWidePageWidth).roundToPx(), wideness)
            .coerceAtMost(width - margin * 2)
        val panel = measurables[1].measure(
            Constraints(minWidth = panelWidth, maxWidth = panelWidth, maxHeight = (bottom - clearTop).coerceAtLeast(0)),
        )
        val right = anchorBounds?.right?.roundToInt() ?: (width - margin)
        // Clear of a camera at either side too (a phone on its side).
        val leftEdge = maxOf(margin, insets.getLeft(this, layoutDirection) + 8.dp.roundToPx())
        val rightEdge = maxOf(margin, insets.getRight(this, layoutDirection) + 8.dp.roundToPx())
        val panelX = (right - panel.width)
            .coerceIn(leftEdge, (width - rightEdge - panel.width).coerceAtLeast(leftEdge))
        val panelY0 = hungMenuTop(
            anchorTop = anchorBounds?.top?.roundToInt(),
            anchorBottom = anchorBounds?.bottom?.roundToInt(),
            panelHeight = panel.height,
            insetTop = insetTop,
            top = top,
            bottom = bottom,
            screenHeight = height,
        )
        val hung = lerp(panelY0, maxOf(panelY0, clearTop), belowBars)
        // With the keyboard up (a page with a text field), the panel sits just
        // above it rather than hanging from its button up by the status bar.
        val panelY = if (keyboardUp) {
            // The keyboard's top in this layer's own room: the layer is moved up with what it is in.
            (bottom - overlayOffset.y.roundToInt().coerceAtMost(0) - panel.height)
                .coerceIn(clearTop.coerceAtMost(height - panel.height), (height - panel.height).coerceAtLeast(0))
        } else {
            hung
        }
        // With no button to grow from, a button-sized nub at its bottom end.
        val nub = 44.dp.toPx()
        geometry.source = anchorBounds?.translate(-panelX.toFloat(), -panelY.toFloat())
            ?: Rect(panel.width - nub, panel.height - nub, panel.width.toFloat(), panel.height.toFloat())
        val cardSize = Size(panel.width.toFloat(), panel.height.toFloat())

        layout(width, height) {
            scrimPlaceable.place(0, 0)
            panel.placeWithLayer(panelX, panelY) {
                applyMenuMorph(geometry.source, cardSize, progress.value, cornerRadius, reduceMotion, shadowPx)
            }
        }
    }
}

/** How much of its opening a menu gives up over a whole back swipe, before letting go finishes the fold. */
/** How far a menu folds back toward its button by the end of a predictive back swipe. */
internal const val MENU_BACK_FOLD = 0.75f

/**
 * The segmented groups for a menu panel (see [LocalSegmentGroups]): in the
 * Google theme or the Material You player's accent menu, on a [solid] panel;
 * null elsewhere, where the options keep their own look.
 */
@Composable
fun segmentedMenuGroups(solid: Boolean): SegmentGroups? {
    val accentFill = menuFill()
    val google = googleTheme()
    if (!solid || (accentFill == null && !google)) return null
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val colors = iosMenuColors()
    val panel = accentFill?.copy(alpha = 1f) ?: if (reduceDynamicBlur) MaterialTheme.colorScheme.surface else colors.fill
    return remember(panel) { SegmentGroups(menuRowTone(panel)) }
}

/**
 * A segmented row's container on a panel of [panel]: a step darker than the
 * panel, on a dark panel and a light one alike, so the options sit in the
 * menu rather than lift off it. A dark panel takes a larger share toward
 * black ([MENU_ROW_DARKEN_ON_DARK]) for the step to show as plainly as the
 * light one's ([MENU_ROW_DARKEN_ON_LIGHT]). Pure, for the tests.
 */
fun menuRowTone(panel: Color): Color = segmentContainerTone(panel)

/** How far toward black a segmented row's container is from a dark panel, and from a light one. */
const val MENU_ROW_DARKEN_ON_DARK = CONTAINER_DARKEN_ON_DARK
const val MENU_ROW_DARKEN_ON_LIGHT = CONTAINER_DARKEN_ON_LIGHT

/** A quick-action tile (Like, Artist, Album) on rows of [row]: the rows' own tone, a step darker than the panel. */
@Suppress("UNUSED_PARAMETER")
fun quickActionTone(row: Color, ink: Color): Color = row

/** The quick-action tiles of a segmented panel, by where they sit across, for their corners. */
@androidx.compose.runtime.Stable
class QuickTiles {
    val x = androidx.compose.runtime.mutableStateMapOf<Any, Float>()

    fun shapeOf(id: Any): androidx.compose.ui.graphics.Shape {
        val order = x.values.sorted()
        val at = x[id]?.let { order.indexOf(it) } ?: -1
        val outer = com.sudhanshu.musicpaglu.ui.components.SEGMENT_OUTER_CORNER
        val inner = SEGMENT_INNER_CORNER
        val first = at <= 0
        val last = at == order.lastIndex || at < 0
        return RoundedCornerShape(
            topStart = if (first) outer else inner,
            bottomStart = if (first) outer else inner,
            topEnd = if (last) outer else inner,
            bottomEnd = if (last) outer else inner,
        )
    }
}

private val LocalQuickTiles = androidx.compose.runtime.staticCompositionLocalOf<QuickTiles?> { null }
