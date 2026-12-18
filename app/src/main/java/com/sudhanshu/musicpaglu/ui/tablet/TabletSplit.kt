package com.sudhanshu.musicpaglu.ui.tablet

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.sudhanshu.musicpaglu.data.settings.TabletLayout

/*
 * The split layout of a large window: the app's pages on the left, the player
 * always open on the right (see MainActivity's BitChordApp). Pure, for the
 * tests: what decides it is the window's measured width alone, so a tablet
 * held either way, an open foldable and a wide multi-window half all get the
 * same answer, and a phone (or a narrow half) never splits.
 */

/** From this width the window splits: Material's Expanded width class. */
val TABLET_SPLIT_MIN_WIDTH: Dp = 840.dp

/** The player's share of the window's width. */
const val TABLET_PLAYER_SHARE = 0.4f

/** The player pane is never narrower than a small phone... */
val TABLET_PANE_MIN_WIDTH: Dp = 360.dp

/** ...nor wider than the portrait player is drawn for. */
val TABLET_PANE_MAX_WIDTH: Dp = 520.dp

/** The pages keep at least this much, whatever the player wants. */
val TABLET_PAGES_MIN_WIDTH: Dp = 440.dp

/**
 * Whether a window [windowWidth] wide shows the split, with [layout] picked in
 * Settings: from [TABLET_SPLIT_MIN_WIDTH], or on a foldable opened flat whose
 * [hinge] leaves room enough either side ([hingeSplits]), whatever its width.
 */
fun tabletSplitOn(layout: TabletLayout, windowWidth: Dp, hinge: HingeSpan? = null): Boolean =
    layout == TabletLayout.SPLIT && (windowWidth >= TABLET_SPLIT_MIN_WIDTH || hingeSplits(windowWidth, hinge))

/** Whether [hinge] leaves at least [HINGE_SIDE_MIN_WIDTH] either side of it in a window [windowWidth] wide. */
fun hingeSplits(windowWidth: Dp, hinge: HingeSpan?): Boolean =
    hinge != null && hinge.end >= hinge.start &&
        hinge.start >= HINGE_SIDE_MIN_WIDTH && windowWidth - hinge.end >= HINGE_SIDE_MIN_WIDTH

/**
 * The player pane's width in a split window [windowWidth] wide: about two
 * fifths, held between [TABLET_PANE_MIN_WIDTH] and [TABLET_PANE_MAX_WIDTH],
 * and never so wide the pages have less than [TABLET_PAGES_MIN_WIDTH].
 */
fun tabletPlayerPaneWidth(windowWidth: Dp): Dp =
    min(
        (windowWidth * TABLET_PLAYER_SHARE).coerceIn(TABLET_PANE_MIN_WIDTH, TABLET_PANE_MAX_WIDTH),
        windowWidth - TABLET_PAGES_MIN_WIDTH,
    ).coerceAtLeast(0.dp)

/**
 * A foldable's hinge that runs top to bottom and separates the window in two,
 * as left and right edges in dp from the window's left. [start] and [end] are
 * the same for a fold with no gap in the screen.
 */
data class HingeSpan(val start: Dp, val end: Dp)

/**
 * How a split window is shared: the player pane's width ([player]), and the
 * lane the pages give up for it ([lane]): the pane, and the hinge's own width
 * where there is one, so nothing is drawn in the hinge.
 */
data class TabletSplitPanes(val player: Dp, val lane: Dp)

/** The narrowest either side of a hinge may be for the split to sit on it. */
val HINGE_SIDE_MIN_WIDTH: Dp = 320.dp

/**
 * The split for a window [windowWidth] wide: on a foldable opened flat with a
 * [hinge] down the middle, the pages left of it and the player right of it,
 * each side the screen it is on; otherwise [tabletPlayerPaneWidth].
 */
fun tabletSplitPanes(windowWidth: Dp, hinge: HingeSpan? = null): TabletSplitPanes {
    if (hinge != null && hingeSplits(windowWidth, hinge)) {
        return TabletSplitPanes(player = windowWidth - hinge.end, lane = windowWidth - hinge.start)
    }
    val pane = tabletPlayerPaneWidth(windowWidth)
    return TabletSplitPanes(player = pane, lane = pane)
}

/**
 * What the pages half of the app needs to know of the split, in one value:
 * read by one of MainActivity's largest lambdas, where every local it reads
 * is an argument slot of its own and the JVM allows 255 (see
 * MainActivityClassSizeTest), so four become one.
 */
class PagesSplit(
    /** The player is docked beside the pages. */
    val docked: Boolean,
    /** What the pages give up for it: see [TabletSplitPanes.lane]. */
    val lane: Dp,
    /** The pages' own width. */
    val pagesWidth: Dp,
    /** Whether a seasonal touch behind the pages may run: the pages are in view, not under the full player. */
    val backdropShown: Boolean,
)
