package com.sudhanshu.musicpaglu.ui.components

import com.sudhanshu.musicpaglu.data.model.MoodGenre
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.NavPage
import com.sudhanshu.musicpaglu.ui.screens.playlistGridColumns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The nav bar's More menu shortcuts, the recent Explore categories, and the Playlists grid's columns. */
class NavShortcutsTest {
    private fun kinds(page: NavPage, context: NavShortcutContext) = navShortcuts(page, context).map { it.kind }

    @Test
    fun homeOffersItsDialsWhereTheyAreOnAndForYou() {
        assertEquals(
            listOf(NavShortcut.HOME_MIXES, NavShortcut.HOME_ARTISTS, NavShortcut.HOME_FOR_YOU),
            kinds(NavPage.HOME, NavShortcutContext(mixesDial = true, artistDial = true)),
        )
        assertEquals(listOf(NavShortcut.HOME_FOR_YOU), kinds(NavPage.HOME, NavShortcutContext()))
    }

    @Test
    fun playlistsOffersSpotifyAndANewPlaylistOnlyWhenSignedInThenTheLibrary() {
        assertEquals(
            listOf(NavShortcut.PLAYLISTS_SPOTIFY, NavShortcut.PLAYLISTS_NEW, NavShortcut.PLAYLISTS_LIBRARY),
            kinds(NavPage.PLAYLISTS, NavShortcutContext(spotify = true, signedIn = true)),
        )
        assertEquals(listOf(NavShortcut.PLAYLISTS_LIBRARY), kinds(NavPage.PLAYLISTS, NavShortcutContext()))
    }

    @Test
    fun libraryOffersItsPlaylistsArtistsAlbumsAndSongs() {
        assertEquals(
            listOf(NavShortcut.PLAYLISTS_PLAYLISTS, NavShortcut.PLAYLISTS_ARTISTS, NavShortcut.PLAYLISTS_ALBUMS, NavShortcut.PLAYLISTS_SONGS),
            kinds(NavPage.LIBRARY, NavShortcutContext()),
        )
        assertTrue(navPageHasShortcuts(NavPage.LIBRARY))
    }

    @Test
    fun podcastsOffersEpisodesForLaterWithAnAccountAndAlwaysSubscriptions() {
        assertEquals(listOf(NavShortcut.PODCASTS_LATER, NavShortcut.PODCASTS_SUBSCRIPTIONS), kinds(NavPage.PODCASTS, NavShortcutContext(signedIn = true)))
        assertEquals(listOf(NavShortcut.PODCASTS_SUBSCRIPTIONS), kinds(NavPage.PODCASTS, NavShortcutContext()))
    }

    @Test
    fun searchOffersItsSourcesAndThePodcastSearch() {
        val genres = (1..5).map { MoodGenre("G$it", "b$it", null) }
        assertEquals(
            listOf(NavShortcut.SEARCH_YOUTUBE, NavShortcut.SEARCH_SPOTIFY, NavShortcut.SEARCH_LIBRARY, NavShortcut.SEARCH_ADDONS, NavShortcut.SEARCH_PODCASTS),
            kinds(NavPage.SEARCH, NavShortcutContext(explore = genres)),
        )
    }

    @Test
    fun exploreOffersThreeCategories() {
        val genres = (1..5).map { MoodGenre("G$it", "b$it", null) }
        val specs = navShortcuts(NavPage.EXPLORE, NavShortcutContext(explore = genres))
        assertTrue(specs.all { it.kind == NavShortcut.EXPLORE_CATEGORY })
        assertEquals(listOf("G1", "G2", "G3"), specs.mapNotNull { it.category?.title })
        assertTrue(navPageHasShortcuts(NavPage.EXPLORE))
    }

    @Test
    fun theOtherTabsHaveNone() {
        assertFalse(navPageHasShortcuts(null))
        assertTrue(navShortcuts(null, NavShortcutContext(signedIn = true)).isEmpty())
        assertTrue(navPageHasShortcuts(NavPage.SEARCH))
    }

    @Test
    fun recentCategoriesAreNewestFirstOnceEachAndKeptShort() {
        val a = MoodGenre("A", "a", null)
        val b = MoodGenre("B", "b", null)
        var list = ExploreRecents.recorded(emptyList(), a, 2)
        list = ExploreRecents.recorded(list, b, 2)
        list = ExploreRecents.recorded(list, a, 2)
        assertEquals(listOf("A", "B"), list.map { it.title })
        list = ExploreRecents.recorded(list, MoodGenre("C", "c", null), 2)
        assertEquals(listOf("C", "A"), list.map { it.title })
    }

    @Test
    fun theThreeOfferedAreTheRecentOnesThenOthersAtRandomNoneTwice() {
        val recent = listOf(MoodGenre("A", "a", null))
        val available = listOf(MoodGenre("A", "a", null), MoodGenre("B", "b", null), MoodGenre("C", "c", null), MoodGenre("D", "d", null))
        val offered = ExploreRecents.offered(recent, available, Random(1))
        assertEquals(3, offered.size)
        assertEquals("A", offered.first().title)
        assertEquals(offered.size, offered.map { it.browseId }.distinct().size)
        // None opened yet: three at random.
        assertEquals(3, ExploreRecents.offered(emptyList(), available, Random(2)).size)
        // Nothing known: none, and no error.
        assertTrue(ExploreRecents.offered(emptyList(), emptyList(), Random(3)).isEmpty())
    }

    @Test
    fun theGridIsThreeAcrossUnlessTwoIsPickedAndWiderScreensAddTheirOwn() {
        assertEquals(3, CustomizationSettings.DEFAULT_PLAYLISTS_GRID_COLUMNS)
        assertEquals(3, playlistGridColumns(3, 2))
        assertEquals(2, playlistGridColumns(2, 2))
        assertEquals(4, playlistGridColumns(3, 3))
        assertEquals(3, playlistGridColumns(2, 3))
    }

    @Test
    fun eachPillsBumpLandsAsItStartsFromTheBarUp() {
        // The bump plays when the pill starts: the one by the bar at once, each above a beat later.
        val starts = (0 until 9).map { unfoldDelayMs(it) }
        assertEquals(0L, starts.first())
        assertTrue(starts.zipWithNext().all { (a, b) -> b - a == starts[1] })
        // Each bump its own: past the ~25 ms a vibrator needs between two.
        assertTrue(starts[1] >= 30L)
        // The six-pill Library menu ripples out within a fifth of a second.
        assertTrue(starts[5] <= 200L)
    }
}
