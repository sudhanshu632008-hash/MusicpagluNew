package com.sudhanshu.musicpaglu.data.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * How big the thumbnails in a grid are: [SMALL] fits more of them across, so
 * a phone shows three; [LARGE] fits fewer, so it shows two. A tablet fits
 * more of either, which is why the setting is a size and not a column count.
 *
 * Saved as the number of columns a phone shows, which is what the Playlists
 * grid's setting always saved: 3 is [SMALL] and 2 is [LARGE]. So a value saved
 * by an earlier version means the same size now; do not change [columns].
 */
enum class GridSize(val columns: Int) {
    LARGE(2),
    SMALL(3),
    ;

    /** The other size: what a tap on the toggle gives. */
    val other: GridSize get() = if (this == SMALL) LARGE else SMALL

    /**
     * The narrowest a card may be, in dp, in a grid that is fitted to its
     * width, where [largeDp] is its width for [LARGE]. [SMALL] cards are two
     * thirds as wide: a phone fits three where it fitted two.
     */
    fun minCardDp(largeDp: Int): Int = if (this == SMALL) largeDp * 2 / 3 else largeDp

    companion object {
        /** The size a saved column count means. A count that is not 2 or 3 is read as the nearest. */
        fun fromColumns(columns: Int): GridSize = if (columns >= SMALL.columns) SMALL else LARGE
    }
}

/** The size the Playlists page's grid is set to. */
@Composable
fun rememberPlaylistsGridSize(): GridSize {
    val columns by CustomizationSettings.playlistsGridColumns.collectAsStateWithLifecycle()
    return GridSize.fromColumns(columns)
}

/** The size the grid of one Library page is set to: [tab] 0 is Songs, 1 Artists, 2 Albums. */
@Composable
fun rememberLibraryGridSize(tab: Int): GridSize {
    val columns by CustomizationSettings.libraryTabGridColumns.collectAsStateWithLifecycle()
    return GridSize.fromColumns(columns.getOrElse(tab) { CustomizationSettings.DEFAULT_LIBRARY_GRID_COLUMNS })
}
