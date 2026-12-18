package com.sudhanshu.musicpaglu.ui.components

import com.sudhanshu.musicpaglu.data.settings.NavPage
import com.sudhanshu.musicpaglu.data.settings.OrderedToggle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** A nav tab held: the pages left off the bar, in the bar's order; a pick takes the held tab's place (not Home's or Search's). */
class NavMoreMenuTest {
    @Test
    fun thePagesSwitchedOffInTheirOrder() {
        val tabs = listOf(
            OrderedToggle(NavPage.HOME, true),
            OrderedToggle(NavPage.PODCASTS, false),
            OrderedToggle(NavPage.LIBRARY, true),
            OrderedToggle(NavPage.EXPLORE, false),
            OrderedToggle(NavPage.PLAYLISTS, true),
        )
        assertEquals(listOf(NavPage.PODCASTS, NavPage.EXPLORE), unpinnedNavPages(tabs))
    }

    @Test
    fun nothingWhenEveryPageIsOnTheBar() {
        val tabs = NavPage.pillPages.map { OrderedToggle(it, true) }
        assertTrue(unpinnedNavPages(tabs).isEmpty())
    }

    @Test
    fun theDefaultBarLeavesPlaylistsAndExploreForTheMenu() {
        val tabs = NavPage.defaultOrder.map { OrderedToggle(it, it in NavPage.defaultPill) }
        assertEquals(listOf(NavPage.PLAYLISTS, NavPage.EXPLORE), unpinnedNavPages(tabs))
    }

    @Test
    fun thePillByTheBarUnfoldsFirstAndTheTopOneLast() {
        assertEquals(0L, unfoldDelayMs(0))
        assertTrue(unfoldDelayMs(1) > unfoldDelayMs(0))
        assertTrue(unfoldDelayMs(2) > unfoldDelayMs(1))
    }

    @Test
    fun theLongPressIsNamedInEveryLanguage() {
        val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }
        val files = res.listFiles()!!.filter { it.name.startsWith("values") }
            .map { File(it, "strings.xml") }.filter { it.isFile && it.readText().contains("name=\"could_not_undo\"") }
        assertTrue(files.size >= 20)
        files.forEach { assertTrue(it.path, it.readText().contains("name=\"more_destinations\"")) }
        files.forEach { assertTrue(it.path, it.readText().contains("name=\"stat_failed_to_fetch\">")) }
    }

    private val bar = listOf(
        OrderedToggle(NavPage.HOME, true),
        OrderedToggle(NavPage.PLAYLISTS, true),
        OrderedToggle(NavPage.PODCASTS, true),
        OrderedToggle(NavPage.LIBRARY, true),
        OrderedToggle(NavPage.EXPLORE, false),
    )

    @Test
    fun aPickTakesTheHeldTabsPlaceAndTheHeldPageGoesToTheMenu() {
        val next = replaceNavPage(bar, from = NavPage.LIBRARY, to = NavPage.EXPLORE)
        assertEquals(
            listOf(
                OrderedToggle(NavPage.HOME, true),
                OrderedToggle(NavPage.PLAYLISTS, true),
                OrderedToggle(NavPage.PODCASTS, true),
                OrderedToggle(NavPage.EXPLORE, true),
                OrderedToggle(NavPage.LIBRARY, false),
            ),
            next,
        )
        assertEquals(listOf(NavPage.LIBRARY), unpinnedNavPages(next))
        // Back again the same way.
        assertEquals(bar, replaceNavPage(next, from = NavPage.EXPLORE, to = NavPage.LIBRARY))
    }

    @Test
    fun homeAndSearchAreNeverReplaced() {
        assertFalse(replaceableNavPage(NavPage.HOME))
        assertFalse(replaceableNavPage(NavPage.SEARCH))
        assertFalse(replaceableNavPage(null))
        assertTrue(replaceableNavPage(NavPage.PODCASTS))
        assertEquals(bar, replaceNavPage(bar, from = NavPage.HOME, to = NavPage.EXPLORE))
        assertEquals(bar, replaceNavPage(bar, from = NavPage.SEARCH, to = NavPage.EXPLORE))
    }

    @Test
    fun everyPageThatCanBeSwappedInHasItsGlyphAndName() {
        // The bar's tabs and the menu's pills come from one table in MainActivity,
        // by page id: every page, Search included, has its own entry there.
        val main = listOf(File("src/main/java/com/sudhanshu/musicpaglu/MainActivity.kt"), File("app/src/main/java/com/sudhanshu/musicpaglu/MainActivity.kt"))
            .first { it.isFile }.readText()
        NavPage.entries.forEach { page ->
            val constant = Regex("private const val (TAB_[A-Z]+) = ${page.id}(?![0-9])").find(main)?.groupValues?.get(1)
            assertTrue("no tab id for $page", constant != null)
            assertTrue("no glyph and name for $page", main.contains("$constant to BottomTab(") && Regex("$constant to BottomTab[(][A-Za-z]+Label, ").containsMatchIn(main))
        }
    }

    @Test
    fun thePillsUnfoldFromFortyDegreesAndFanAwayFromTheButton() {
        assertEquals(-40f, unfoldRotation(0f, fromLeft = false), 0.001f)
        assertEquals(40f, unfoldRotation(0f, fromLeft = true), 0.001f)
        assertEquals(0f, unfoldRotation(1f, fromLeft = false), 0.001f)
        assertEquals(-20f, unfoldRotation(0.5f, fromLeft = false), 0.001f)
    }

    @Test
    fun aPageNotInTheListChangesNothing() {
        assertEquals(bar.dropLast(1), replaceNavPage(bar.dropLast(1), from = NavPage.LIBRARY, to = NavPage.EXPLORE))
    }
}
