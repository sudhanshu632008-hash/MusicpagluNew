package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudhanshu.musicpaglu.ui.components.BAR_GUTTER
import com.sudhanshu.musicpaglu.ui.components.TopBarContentHeight
import com.sudhanshu.musicpaglu.ui.components.topBarHeight

/**
 * A Settings page's name as it scrolls up into the top bar: it leaves its
 * place at the head of the page, rises and shrinks into the bar beside the
 * back button, and holds there; scrolled back down, it goes back the same
 * way. One copy of the name throughout: the page's own stands still until it
 * starts, and from then the app draws it ([Overlay]), over the bar's blur,
 * which would otherwise go over it with the rows.
 */
object SettingsTitleDock : PageTitleDock(besideBack = true)

/**
 * The Explore page's big name, docking the same way into the bar's left
 * (there is no back button on a main tab to sit beside).
 */
object ExploreTitleDock : PageTitleDock(besideBack = false)

/** The Stats page's "Your Stats", docking beside its back button. */
object StatsTitleDock : PageTitleDock(besideBack = true)

/** A page's big name docking into the top bar as the page scrolls: see [SettingsTitleDock]. */
open class PageTitleDock(private val besideBack: Boolean) {
    /** The page's name while a Settings page is open, null otherwise. */
    var title by mutableStateOf<String?>(null)

    /** Where the name rests at the head of the page with it scrolled to its top, in the window, px. */
    var restLeft by mutableFloatStateOf(0f)
    var restTop by mutableFloatStateOf(0f)

    /** How far the page is scrolled, px. Read when drawing. */
    var scroll: () -> Float = { 0f }

    /** Where the docking starts and how far it runs, px; set by [Overlay] from the bar's size. */
    var startScroll by mutableFloatStateOf(Float.MAX_VALUE)
    var rangePx by mutableFloatStateOf(1f)

    /** 0 with the name in its place, 1 once it is in the bar. */
    fun progress(): Float = dockProgress(scroll(), startScroll, rangePx)

    /**
     * The name in the bar, drawn by the app over the bar's blur: from its
     * place in the page (scrolled), shrinking and rising, to beside the back
     * button. Nothing while no Settings page is open or the name is at rest.
     */
    @Composable
    fun Overlay() {
        val shown = title ?: return
        val density = LocalDensity.current
        val style = MaterialTheme.typography.displayLarge
        // The bar, found from where the page's name rests under it (the page starts
        // TopBarContentGap below the bar, the name 8 dp into the page), so both are
        // measured the same way, whatever insets this part of the window was given.
        val barBottom = restTop - with(density) { (com.sudhanshu.musicpaglu.ui.components.TopBarContentGap + TITLE_TOP_PADDING).toPx() }
        val barTop = barBottom - with(density) { TopBarContentHeight.toPx() }
        val barCentre = barBottom - with(density) { (TopBarContentHeight / 2).toPx() }
        val dockLeft = with(density) {
            (if (besideBack) BAR_GUTTER + SETTINGS_DOCK_BACK_WIDTH + SETTINGS_DOCK_GAP else BAR_GUTTER + SETTINGS_DOCK_GAP).toPx()
        }
        val bigPx = with(density) { (if (style.fontSize.isSp) style.fontSize else 45.sp).toPx() }
        val smallPx = with(density) { SETTINGS_DOCKED_SIZE.toPx() }
        val endScale = (smallPx / bigPx).coerceIn(0.1f, 1f)
        // Docks once the name's top reaches the bar's foot, over the next stretch of scroll.
        startScroll = restTop - (barTop + with(density) { TopBarContentHeight.toPx() })
        rangePx = with(density) { SETTINGS_DOCK_RANGE.toPx() }
        Text(
            text = shown,
            style = style,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.graphicsLayer {
                val p = progress()
                if (p <= 0f) {
                    alpha = 0f
                    return@graphicsLayer
                }
                alpha = 1f
                transformOrigin = TransformOrigin(0f, 0f)
                val s = 1f + (endScale - 1f) * p
                scaleX = s
                scaleY = s
                // From where the page has it now to beside the back button, its
                // middle on the bar's.
                val naturalTop = restTop - scroll()
                val dockTop = barCentre - size.height * endScale / 2f
                translationX = restLeft + (dockLeft - restLeft) * p
                // Docked, it sits in the bar: no sum through a far-off page position.
                translationY = if (p >= 1f) dockTop else naturalTop + (dockTop - naturalTop) * p
            },
        )
    }
}

/** How far through the docking a page scrolled [scroll] px is. Pure, for the tests. */
internal fun dockProgress(scroll: Float, startScroll: Float, rangePx: Float): Float =
    if (startScroll == Float.MAX_VALUE) 0f else ((scroll - startScroll) / rangePx.coerceAtLeast(1f)).coerceIn(0f, 1f)

/** The air above a page's name inside the page. */
private val TITLE_TOP_PADDING = 8.dp

/** The back button's width, and the air between it and the docked name. */
private val SETTINGS_DOCK_BACK_WIDTH = 44.dp
private val SETTINGS_DOCK_GAP = 12.dp

/** The name's size once docked, and how much scroll the docking takes. */
private val SETTINGS_DOCKED_SIZE = 22.sp
private val SETTINGS_DOCK_RANGE = 72.dp

/**
 * The Explore heading's side of [ExploreTitleDock]: where it rests, how far
 * the page is scrolled (past the heading, the whole way), and its own copy
 * hidden once the docking one has taken over.
 */
@Composable
fun exploreTitleDocking(list: androidx.compose.foundation.lazy.LazyListState): Modifier =
    pageTitleDocking(ExploreTitleDock, list, androidx.compose.ui.res.stringResource(com.sudhanshu.musicpaglu.R.string.explore))

/**
 * A page heading's side of its [dock]: where it rests, how far [list] is
 * scrolled (past the heading, the whole way), and its own copy hidden once
 * the docking one has taken over. The heading must be the list's first row.
 */
@Composable
fun pageTitleDocking(
    dock: PageTitleDock,
    list: androidx.compose.foundation.lazy.LazyListState,
    title: String,
): Modifier {
    androidx.compose.runtime.SideEffect {
        dock.title = title
        dock.scroll = { if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset.toFloat() else PAST_THE_HEADING }
    }
    androidx.compose.runtime.DisposableEffect(title) {
        onDispose { if (dock.title == title) dock.title = null }
    }
    return Modifier
        .then(
            Modifier.onGloballyPositioned { at ->
                // Only while the heading is the list's first row in view: past it the
                // list no longer says how far it has gone, and its last place holds.
                if (list.firstVisibleItemIndex == 0) {
                    val p = at.positionInRoot()
                    dock.restLeft = p.x
                    dock.restTop = p.y + list.firstVisibleItemScrollOffset
                }
            },
        )
        .graphicsLayer { alpha = if (dock.progress() > 0f) 0f else 1f }
}

/** The scroll reported once the heading is out of the list: well past any docking. */
private const val PAST_THE_HEADING = 100_000f
