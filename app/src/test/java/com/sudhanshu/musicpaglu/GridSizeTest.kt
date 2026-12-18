package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.GridSize
import com.sudhanshu.musicpaglu.ui.screens.playlistGridColumns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GridSizeTest {
    @Test
    fun `saved column counts keep their meaning`() {
        // These are the values the Playlists toggle has always saved.
        assertEquals(GridSize.SMALL, GridSize.fromColumns(3))
        assertEquals(GridSize.LARGE, GridSize.fromColumns(2))
        assertEquals(3, GridSize.SMALL.columns)
        assertEquals(2, GridSize.LARGE.columns)
    }

    @Test
    fun `a value out of range is read as the nearest size`() {
        assertEquals(GridSize.LARGE, GridSize.fromColumns(0))
        assertEquals(GridSize.LARGE, GridSize.fromColumns(1))
        assertEquals(GridSize.SMALL, GridSize.fromColumns(4))
    }

    @Test
    fun `a tap gives the other size`() {
        assertEquals(GridSize.LARGE, GridSize.SMALL.other)
        assertEquals(GridSize.SMALL, GridSize.LARGE.other)
    }

    @Test
    fun `the Library grids start at the size they always had`() {
        assertEquals(GridSize.LARGE, GridSize.fromColumns(CustomizationSettings.DEFAULT_LIBRARY_GRID_COLUMNS))
        assertEquals(GridSize.SMALL, GridSize.fromColumns(CustomizationSettings.DEFAULT_PLAYLISTS_GRID_COLUMNS))
    }

    @Test
    fun `the Playlists grid keeps its column counts`() {
        // A phone: 3 across for Small, 2 for Large; a tablet adds one for each column more its width fits.
        assertEquals(3, playlistGridColumns(GridSize.SMALL.columns, 2))
        assertEquals(2, playlistGridColumns(GridSize.LARGE.columns, 2))
        assertEquals(5, playlistGridColumns(GridSize.SMALL.columns, 4))
    }

    /** What a fitted grid does with its width: the same sum Compose's adaptive cells make. */
    private fun fitted(widthDp: Int, spacingDp: Int, minDp: Int) = maxOf((widthDp + spacingDp) / (minDp + spacingDp), 1)

    @Test
    fun `a phone fits two Large and three Small in the Library grids`() {
        // 411 dp wide, 16 dp gutters, 12 dp between cards; 140 dp songs and albums, 130 dp artists.
        val width = 411 - 32
        listOf(140, 130).forEach { large ->
            assertEquals(2, fitted(width, 12, GridSize.LARGE.minCardDp(large)))
            assertEquals(3, fitted(width, 12, GridSize.SMALL.minCardDp(large)))
        }
    }

    @Test
    fun `a wider screen fits more of either size and Small always fits more`() {
        listOf(600, 800, 1000, 1400).forEach { w ->
            val avail = w - 32
            assertTrue(fitted(avail, 12, GridSize.SMALL.minCardDp(140)) > fitted(avail, 12, GridSize.LARGE.minCardDp(140)))
        }
    }

    @Test
    fun `Large keeps the width the grids always had`() {
        assertEquals(140, GridSize.LARGE.minCardDp(140))
        assertEquals(130, GridSize.LARGE.minCardDp(130))
    }

    @Test
    fun `every language has the five size words`() {
        val resDir = listOf("app/src/main/res", "src/main/res").map { File(it) }.first { it.exists() }
        val keys = listOf("grid_show_small", "grid_show_large", "grid_size", "grid_size_small", "grid_size_large")
        val folders = resDir.listFiles().orEmpty().filter { File(it, "fork_strings.xml").exists() }
        assertTrue("20 languages and English: ${folders.map { it.name }}", folders.size >= 21)
        folders.forEach { folder ->
            val text = File(folder, "fork_strings.xml").readText()
            keys.forEach { key -> assertTrue("${folder.name}/fork_strings.xml lacks $key", text.contains("name=\"$key\"")) }
            assertTrue(
                "${folder.name} still has the old names",
                !text.contains("grid_show_two_columns") && !text.contains("grid_show_three_columns"),
            )
        }
    }
}
