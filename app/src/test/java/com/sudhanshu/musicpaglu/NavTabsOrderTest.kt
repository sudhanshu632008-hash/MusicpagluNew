package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.NavPage
import com.sudhanshu.musicpaglu.data.settings.speedDialId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The bar's pages as they are read back from what was saved, and where the Podcasts page lands in them. */
class NavTabsOrderTest {

    private fun read(stored: String?): List<Pair<NavPage, Boolean>> =
        CustomizationSettings.readOrdered(
            stored,
            NavPage.pillPages,
            NavPage.defaultPill.toSet(),
            defaultOrder = NavPage.defaultOrder,
        ) { name ->
            NavPage.entries.firstOrNull { it.name == name }
        }.map { it.item to it.enabled }

    private fun shown(stored: String?) = read(stored).filter { it.second }.map { it.first }

    @After
    fun reset() {
        CustomizationSettings.setPodcastDialPins(emptyList())
        CustomizationSettings.setSpeedDialPins(emptyList())
    }

    @Test
    fun nothingSaved_showsHomePodcastsLibrary() {
        assertEquals(listOf(NavPage.HOME, NavPage.PODCASTS, NavPage.LIBRARY), shown(null))
        // Playlists and Explore are still there to switch on, after them and off.
        assertEquals(listOf(NavPage.PLAYLISTS to false, NavPage.EXPLORE to false), read(null).takeLast(2))
        // With Search, the bar reads Home, Podcasts, Library, Search.
        assertEquals(
            listOf(NavPage.HOME, NavPage.PODCASTS, NavPage.LIBRARY, NavPage.SEARCH),
            CustomizationSettings.visibleNavPages(read(null).map { com.sudhanshu.musicpaglu.data.settings.OrderedToggle(it.first, it.second) }),
        )
    }

    @Test
    fun aSavedBarWithPlaylistsOnKeepsIt() {
        // The new default is for a bar never set: a saved one keeps Playlists.
        assertEquals(
            listOf(NavPage.HOME, NavPage.PLAYLISTS, NavPage.PODCASTS, NavPage.LIBRARY),
            shown("HOME:1,PLAYLISTS:1,PODCASTS:1,LIBRARY:1,EXPLORE:0"),
        )
    }

    @Test
    fun aSavedChoiceKeepsExploreAndItsOrder() {
        // A listener who set the bar before keeps it as set: Explore stays on.
        assertEquals(
            listOf(NavPage.HOME, NavPage.EXPLORE, NavPage.PODCASTS, NavPage.LIBRARY),
            shown("HOME:1,EXPLORE:1,PODCASTS:1,LIBRARY:1,PLAYLISTS:0"),
        )
    }

    @Test
    fun orderSavedBeforeThereWasAPodcastsPage_getsItBeforeLibrary() {
        assertEquals(
            listOf(NavPage.HOME, NavPage.EXPLORE, NavPage.PODCASTS, NavPage.LIBRARY),
            shown("HOME:1,EXPLORE:1,LIBRARY:1,PLAYLISTS:0"),
        )
        // With Explore switched off, and Playlists on: still ahead of Library.
        assertEquals(
            listOf(NavPage.HOME, NavPage.PODCASTS, NavPage.LIBRARY, NavPage.PLAYLISTS),
            shown("HOME:1,EXPLORE:0,LIBRARY:1,PLAYLISTS:1"),
        )
    }

    @Test
    fun aSavedChoiceForPodcastsIsKept() {
        assertEquals(
            listOf(NavPage.HOME, NavPage.LIBRARY, NavPage.EXPLORE),
            shown("HOME:1,LIBRARY:1,PODCASTS:0,EXPLORE:1,PLAYLISTS:0"),
        )
        assertEquals(
            listOf(NavPage.PODCASTS, NavPage.HOME),
            shown("PODCASTS:1,HOME:1,EXPLORE:0,LIBRARY:0,PLAYLISTS:0"),
        )
    }

    @Test
    fun aPageTheSavedOrderLacks_withNothingAfterIt_goesLast() {
        assertEquals(
            listOf(NavPage.HOME, NavPage.EXPLORE, NavPage.PODCASTS, NavPage.LIBRARY, NavPage.PLAYLISTS),
            read("HOME:1,EXPLORE:1,PODCASTS:1,LIBRARY:1").map { it.first },
        )
    }

    @Test
    fun aPodcastShowIsPinnedToThePodcastsDial_notTheSpeedDial() {
        val show = ShelfItem("A show", "Publisher", null, null, "MPSPPL123")

        assertTrue(CustomizationSettings.toggleSpeedDial(show))
        assertEquals(listOf("MPSPPL123"), CustomizationSettings.podcastDialPins.value.map { it.speedDialId })
        assertTrue(CustomizationSettings.speedDialPins.value.isEmpty())
        assertTrue(CustomizationSettings.isPinnedToSpeedDial("MPSPPL123"))

        assertFalse(CustomizationSettings.toggleSpeedDial(show))
        assertTrue(CustomizationSettings.podcastDialPins.value.isEmpty())
        assertFalse(CustomizationSettings.isPinnedToSpeedDial("MPSPPL123"))
    }

    @Test
    fun aShowPinnedToTheSpeedDialBefore_comesOffTheSpeedDial() {
        val show = ShelfItem("A show", "Publisher", null, null, "MPSPPL456")
        CustomizationSettings.setSpeedDialPins(listOf(show))

        assertFalse(CustomizationSettings.toggleSpeedDial(show))
        assertTrue(CustomizationSettings.speedDialPins.value.isEmpty())
        assertTrue(CustomizationSettings.podcastDialPins.value.isEmpty())
    }
}
