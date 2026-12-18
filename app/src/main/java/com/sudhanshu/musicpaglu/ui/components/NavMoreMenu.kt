package com.sudhanshu.musicpaglu.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Indication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.NavPage
import com.sudhanshu.musicpaglu.data.settings.OrderedToggle
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.player.tonalInk
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

/**
 * Where the nav bar's tab that was held is on screen, in the root's terms: the
 * More menu ([NavMoreMenu]) opens out of it. [positions] has every tab's, by
 * its label, kept by whichever bar is drawing them.
 */
object NavSearchAnchor {
    var bounds by mutableStateOf<Rect?>(null)
    val positions = HashMap<String, Rect>()
}

/** Whether the page a tab is for can be swapped for another from the More menu: all but Home and Search. Pure. */
fun replaceableNavPage(page: NavPage?): Boolean = page != null && page != NavPage.HOME && page != NavPage.SEARCH

/**
 * The bar's pages with [to] in [from]'s place, switched on, and [from] where
 * [to] was, switched off: the More menu's pick, held from [from]'s tab. The
 * rest as they were. Unchanged where either is not in [tabs], or [from] is
 * not one to replace. Pure, for the tests.
 */
fun replaceNavPage(tabs: List<OrderedToggle<NavPage>>, from: NavPage, to: NavPage): List<OrderedToggle<NavPage>> {
    if (!replaceableNavPage(from) || from == to) return tabs
    val at = tabs.indexOfFirst { it.item == from }
    val was = tabs.indexOfFirst { it.item == to }
    if (at < 0 || was < 0) return tabs
    return tabs.toMutableList().apply {
        this[at] = OrderedToggle(to, true)
        this[was] = OrderedToggle(from, false)
    }
}

/**
 * The pages the bar could show and doesn't: those switched off in the nav
 * bar's settings, in the order set there. Search is always on the bar, so
 * never one of them. Pure, for the tests.
 */
fun unpinnedNavPages(tabs: List<OrderedToggle<NavPage>>): List<NavPage> =
    tabs.filter { !it.enabled && it.item != NavPage.SEARCH }.map { it.item }.distinct()

/**
 * A bar's tab: tapped as before, and where it has a long press ([BottomTab.onLongClick],
 * any tab while pages are left off the bar), held for the More menu, with
 * that named for TalkBack. Reports where it is for the menu to open from,
 * and comes in on a spring where it has just taken another's place.
 */
fun Modifier.navTabClickable(
    tab: BottomTab,
    interactionSource: MutableInteractionSource,
    indication: Indication?,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = navTabClickable(tab.label, tab.onLongClick, tab.longClickLabel, interactionSource, indication, role, onClick)

/** [navTabClickable] for a bar that has the tab's parts rather than a [BottomTab]: the folding glass bar's. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.navTabClickable(
    label: String,
    onLongClick: (() -> Unit)?,
    longClickLabel: String?,
    interactionSource: MutableInteractionSource,
    indication: Indication?,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier {
    val longClick = onLongClick ?: return clickable(
        interactionSource = interactionSource,
        indication = indication,
        role = role,
        onClick = onClick,
    )
    return onGloballyPositioned { NavSearchAnchor.positions[label] = it.boundsInRoot() }
        .navTabArrival(label)
        .combinedClickable(
            interactionSource = interactionSource,
            indication = indication,
            role = role,
            onLongClickLabel = longClickLabel,
            onLongClick = {
                NavSearchAnchor.bounds = NavSearchAnchor.positions[label]
                longClick()
            },
            onClick = onClick,
        )
}

/**
 * The tab named [label], where it has just been put in another's place from
 * the More menu ([NavMore.arriving]): faded and grown in on a spring, once.
 */
private fun Modifier.navTabArrival(label: String): Modifier = composed {
    val shown = remember { Animatable(1f) }
    val reduceMotion = menuReduceMotion()
    // Keyed on the tab alone: clearing [NavMore.arriving] must not restart (and
    // so cancel) the spring half way, which left the tab at nothing, a blank
    // space where its glyph goes. Whatever ends it, it ends shown.
    LaunchedEffect(label) {
        if (NavMore.arriving != label) return@LaunchedEffect
        try {
            shown.snapTo(0f)
            shown.animateTo(1f, if (reduceMotion) tween(NAV_MORE_REDUCED_FADE_MS) else spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
        } finally {
            if (NavMore.arriving == label) NavMore.arriving = null
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { shown.snapTo(1f) }
        }
    }
    graphicsLayer {
        val p = shown.value
        alpha = p.coerceIn(0f, 1f)
        if (!reduceMotion) {
            scaleX = 0.6f + 0.4f * p
            scaleY = 0.6f + 0.4f * p
        }
    }
}

/**
 * Whether the More menu is up, and the pages in it: kept here rather than in
 * the app's own state, so the page frame that draws the menu takes nothing
 * more in (see MainActivityClassSizeTest).
 */
object NavMore {
    var open by mutableStateOf(false)
    var items by mutableStateOf(emptyList<NavMoreItem>())

    /** The page whose tab was held: a pick takes its place, unless it is Home or Search. */
    var from by mutableStateOf<NavPage?>(null)

    /** The label of a tab just put in another's place, for it to come in (see [navTabArrival]). */
    var arriving by mutableStateOf<String?>(null)

    /** Opens the menu, held from the tab of [page]. */
    fun openFrom(page: NavPage?) {
        from = page
        open = true
    }
}

/**
 * [NavMoreMenu] as [NavMore] has it: the page picked takes the place of the
 * tab that was held, where that is not Home or Search (Settings' Navigation
 * Bar changes with it, and syncs), and [onPick] goes to it.
 */
@Composable
fun NavMoreMenuHost(
    hazeState: HazeState,
    shortcutContext: NavShortcutContext,
    onShortcut: (NavShortcutSpec) -> Unit,
    onPick: (NavPage) -> Unit,
) {
    val from = NavMore.from
    // Kept while the menu closes, so its pills go as they came.
    val shortcuts = remember(from, shortcutContext) { navShortcuts(from, shortcutContext) }
    NavMoreMenu(
        visible = NavMore.open,
        items = NavMore.items,
        shortcuts = shortcuts,
        onShortcut = { spec ->
            NavMore.open = false
            onShortcut(spec)
        },
        hazeState = hazeState,
        onPick = { page ->
            NavMore.open = false
            if (from != null && replaceableNavPage(from)) {
                val tabs = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.navTabs.value
                val next = replaceNavPage(tabs, from, page)
                if (next != tabs) {
                    NavMore.arriving = NavMore.items.firstOrNull { it.page == page }?.tab?.label
                    com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.setNavTabs(next)
                }
            }
            onPick(page)
        },
        onDismiss = { NavMore.open = false },
    )
}

/** One page in the More menu: its glyph and its name. */
data class NavMoreItem(val page: NavPage, val tab: BottomTab)

/**
 * Material 3's FAB menu, opened by a long press on a nav bar tab: the pages
 * left off the bar ([items]), as pills stacked up from the tab, on its side
 * of the screen, and the tab itself turned into a close button. A tap goes
 * to the page and closes it; so does a tap outside, the close button, or
 * back. Held from a tab other than Home or Search, the pick takes its place.
 *
 * In the Google theme the pills are the accent's container and the close
 * button the accent, on Material 3's expressive spring, each pill unfolding
 * into place from 40° about its corner at the button, from the bar up; in the other themes
 * the app's own menu surface (glass, frost or solid), rising and growing
 * the same way with no turn. Either way a light tick as each pill comes.
 * With Reduce animation, a fade alone and the one tick as it opens.
 */
@Composable
fun NavMoreMenu(
    visible: Boolean,
    items: List<NavMoreItem>,
    hazeState: HazeState,
    /** The held tab's own shortcuts, below the pages and a separator: see [navShortcuts]. */
    shortcuts: List<NavShortcutSpec> = emptyList(),
    onShortcut: (NavShortcutSpec) -> Unit = {},
    onPick: (NavPage) -> Unit,
    onDismiss: () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(false) }
    val reduceMotion = menuReduceMotion()
    val haptics = rememberHaptics()
    LaunchedEffect(visible) {
        if (visible) {
            shown = true
            haptics.play(Haptic.Expand)
            progress.animateTo(
                1f,
                if (reduceMotion) tween(NAV_MORE_REDUCED_FADE_MS) else spring(dampingRatio = 0.62f, stiffness = NAV_MORE_STIFFNESS),
            )
        } else if (shown) {
            progress.animateTo(0f, tween(if (reduceMotion) NAV_MORE_REDUCED_FADE_MS else NAV_MORE_CLOSE_MS))
            shown = false
        }
    }
    if (!visible && !shown) return
    BackHandler(enabled = visible, onBack = onDismiss)

    val google = googleTheme()
    val scheme = MaterialTheme.colorScheme
    val accent = LocalNowPlayingTint.current ?: scheme.primary
    val dark = scheme.background.luminance() < 0.5f
    val pillFill = if (google) m3SecondaryContainer(accent, dark) else null
    val pillInk = pillFill?.let { tonalInk(it) } ?: popupContentColor()
    val closeFill = if (google) accent else null
    val closeInk = closeFill?.let { tonalInk(it) } ?: popupContentColor()
    val pillShape = RoundedCornerShape(percent = 50)
    val anchor = NavSearchAnchor.bounds
    var origin by remember { mutableStateOf(Offset.Zero) }
    var width by remember { mutableStateOf(0) }
    // Held from a tab on the left half: the pills from its left edge, rightwards.
    val fromLeft = anchor != null && width > 0 && anchor.center.x - origin.x < width / 2f

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                origin = it.positionInRoot()
                width = it.size.width
            },
    ) {
        // The scrim: a tap on it closes the menu.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .background(menuScrimColor())
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = visible,
                    onClick = onDismiss,
                ),
        )
        val density = androidx.compose.ui.platform.LocalDensity.current
        val closeSize = anchor?.let { with(density) { minOf(NAV_MORE_CLOSE_SIZE, it.width.toDp(), it.height.toDp()) } }
            ?: NAV_MORE_CLOSE_SIZE
        Layout(
            content = {
                Column(
                    // Scrolls where the list is taller than the room above the bar.
                    modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(NAV_MORE_ITEM_GAP),
                    horizontalAlignment = if (fromLeft) Alignment.Start else Alignment.End,
                ) {
                    // The pages to swap in at the top, then (after a thin line) the
                    // held tab's shortcuts, nearest the finger. One stagger for all of
                    // them, from the bar up.
                    val total = items.size + shortcuts.size
                    @Composable
                    fun pill(index: Int, key: Any, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
                        // Each pill on its own spring, a beat after the one under it:
                        // the one by the bar first, the top one last, with a bump as
                        // each lands. All together and quicker on the way closed;
                        // with Reduce animation a fade together and the one bump.
                        val fromButton = total - 1 - index
                        val own = remember(key) { Animatable(0f) }
                        LaunchedEffect(visible) {
                            if (visible) {
                                if (!reduceMotion) {
                                    kotlinx.coroutines.delay(unfoldDelayMs(fromButton))
                                    haptics.play(Haptic.Unfold)
                                }
                                own.animateTo(
                                    1f,
                                    if (reduceMotion) tween(NAV_MORE_REDUCED_FADE_MS) else spring(dampingRatio = 0.62f, stiffness = NAV_MORE_STIFFNESS),
                                )
                            } else {
                                own.animateTo(0f, tween(if (reduceMotion) NAV_MORE_REDUCED_FADE_MS else NAV_MORE_CLOSE_MS))
                            }
                        }
                        NavMorePill(
                            label = label,
                            icon = icon,
                            fill = pillFill,
                            ink = pillInk,
                            shape = pillShape,
                            hazeState = hazeState,
                            enabled = visible,
                            reduceMotion = reduceMotion,
                            fromLeft = fromLeft,
                            // The Google theme's unfold: each pill turned in about its
                            // corner at the button, as a fan opening.
                            unfold = google,
                            progress = { own.value },
                            onClick = onClick,
                        )
                    }
                    items.forEachIndexed { index, item ->
                        pill(index, item.page, item.tab.label, item.tab.icon) { onPick(item.page) }
                    }
                    if (items.isNotEmpty() && shortcuts.isNotEmpty()) {
                        Box(
                            Modifier
                                .padding(horizontal = 22.dp, vertical = 4.dp)
                                .width(48.dp)
                                .height(3.dp)
                                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                                .clip(CircleShape)
                                .background(pillFill ?: pillInk.copy(alpha = 0.55f)),
                        )
                    }
                    shortcuts.forEachIndexed { index, spec ->
                        pill(items.size + index, spec, spec.label(), spec.icon()) { onShortcut(spec) }
                    }
                }
                // The tab that was held, turned into the close button.
                Box(
                    Modifier
                        .size(closeSize)
                        .graphicsLayer {
                            val p = progress.value.coerceIn(0f, 1f)
                            alpha = p
                            if (!reduceMotion) {
                                scaleX = 0.7f + 0.3f * progress.value
                                scaleY = 0.7f + 0.3f * progress.value
                            }
                        }
                        .clip(CircleShape)
                        .then(if (closeFill != null) Modifier.background(closeFill) else Modifier.popupSurface(CircleShape, hazeState))
                        .clickable(enabled = visible, role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = closeInk,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer { if (!reduceMotion) rotationZ = 90f * (1f - progress.value) },
                    )
                }
            },
        ) { measurables, constraints ->
            val loose = Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight)
            val close = measurables[1].measure(loose)
            // The pills in the room above the held tab, scrolling past that.
            val above = (anchor?.top?.minus(origin.y) ?: (constraints.maxHeight - close.height.toFloat())).roundToInt() -
                PAGE_GUTTER.roundToPx() - NAV_MORE_ITEM_GAP.roundToPx() * 2
            val pills = measurables[0].measure(loose.copy(maxHeight = above.coerceIn(1, constraints.maxHeight)))
            layout(constraints.maxWidth, constraints.maxHeight) {
                val gap = NAV_MORE_ITEM_GAP.roundToPx() * 2
                val margin = PAGE_GUTTER.roundToPx()
                // Over the tab that was held, where it is; at the foot's right without one.
                val centerX = anchor?.center?.x?.minus(origin.x) ?: (constraints.maxWidth - margin - close.width / 2f)
                val centerY = anchor?.center?.y?.minus(origin.y) ?: (constraints.maxHeight - margin - close.height / 2f)
                val closeX = (centerX - close.width / 2f).roundToInt()
                val closeY = (centerY - close.height / 2f).roundToInt()
                close.place(closeX, closeY)
                // The pills' outer edge on the button's, kept on screen.
                val pillsX = if (fromLeft) {
                    closeX.coerceAtLeast(margin).coerceAtMost((constraints.maxWidth - margin - pills.width).coerceAtLeast(margin))
                } else {
                    val right = (closeX + close.width).coerceAtMost(constraints.maxWidth - margin)
                    (right - pills.width).coerceAtLeast(margin)
                }
                val pillsY = (closeY - gap - pills.height).coerceAtLeast(margin)
                pills.place(pillsX, pillsY)
            }
        }
    }
}

@Composable
private fun NavMorePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    fill: Color?,
    ink: Color,
    shape: RoundedCornerShape,
    hazeState: HazeState,
    enabled: Boolean,
    reduceMotion: Boolean,
    fromLeft: Boolean,
    unfold: Boolean,
    progress: () -> Float,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .graphicsLayer {
                val p = progress()
                alpha = p.coerceIn(0f, 1f)
                if (!reduceMotion) {
                    // Out of the button: up from below it, growing from its near end.
                    transformOrigin = TransformOrigin(if (fromLeft) 0f else 1f, 1f)
                    scaleX = 0.6f + 0.4f * p
                    scaleY = 0.6f + 0.4f * p
                    translationY = (1f - p) * NAV_MORE_RISE.toPx()
                    if (unfold) rotationZ = unfoldRotation(p, fromLeft)
                }
            }
            .height(NAV_MORE_ITEM_HEIGHT)
            .clip(shape)
            .then(if (fill != null) Modifier.background(fill) else Modifier.popupSurface(shape, hazeState))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(start = 20.dp, end = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            color = ink,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * How long after the menu opens the pill [fromButton] places above the bar
 * starts to unfold: the one by the bar at once, each above it a beat later.
 * Pure, for the tests.
 */
internal fun unfoldDelayMs(fromButton: Int): Long = NAV_MORE_STAGGER_MS * fromButton.coerceAtLeast(0)

/**
 * How far a pill is turned at [progress] of its unfold: [NAV_MORE_UNFOLD_DEGREES]
 * at the start, its far end down toward the bar, none in place. Mirrored for
 * pills opening rightwards, so both fan out from the button. Pure, for the tests.
 */
internal fun unfoldRotation(progress: Float, fromLeft: Boolean): Float =
    (1f - progress) * NAV_MORE_UNFOLD_DEGREES * (if (fromLeft) 1f else -1f)

private const val NAV_MORE_UNFOLD_DEGREES = 40f

/**
 * The beat between one pill's unfold and the next one up's: 35 ms, still
 * past the ~25 ms a phone's vibrator needs to tell two bumps apart, so each
 * pill keeps its own bump (six pills ripple over 175 ms).
 */
private const val NAV_MORE_STAGGER_MS = 35L

/**
 * The pills' spring: Material's medium-low x4.08. A spring settles in a time
 * that goes as 1/sqrt(stiffness), so x2 landed them in 0.71 of the time and
 * x4.08 in 0.71 x 0.7 = 0.49 of it.
 */
private const val NAV_MORE_STIFFNESS = Spring.StiffnessMediumLow * 4.08f
private const val NAV_MORE_CLOSE_MS = 80

/** With Reduce animation: the plain fade, at the speed it always had. */
private const val NAV_MORE_REDUCED_FADE_MS = 107
private val NAV_MORE_CLOSE_SIZE = 56.dp
private val NAV_MORE_ITEM_HEIGHT = 56.dp
private val NAV_MORE_ITEM_GAP = 8.dp
private val NAV_MORE_RISE = 24.dp
