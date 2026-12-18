package com.sudhanshu.musicpaglu.ui

import com.sudhanshu.musicpaglu.ui.components.NavParent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavParentTest {
    private val home = 0
    private val explore = 1
    private val library = 2
    private val search = 3
    private val playlists = 4
    private val podcasts = 5

    private val unpinned = listOf(home, podcasts, library, search)
    private val pinned = listOf(home, playlists, library, search)

    @Test
    fun playlistsOffTheBarOpensUnderTheLibrary() {
        assertFalse(NavParent.playlistsIsTab(unpinned, playlists))
        assertTrue(NavParent.playlistsUnderLibrary(playlists, unpinned, playlists))
        assertEquals(library, NavParent.litTab(playlists, spotifyOpen = false, unpinned, playlists, library))
    }

    @Test
    fun playlistsOnTheBarIsItsOwnTab() {
        assertTrue(NavParent.playlistsIsTab(pinned, playlists))
        assertFalse(NavParent.playlistsUnderLibrary(playlists, pinned, playlists))
        assertEquals(playlists, NavParent.litTab(playlists, spotifyOpen = false, pinned, playlists, library))
    }

    @Test
    fun spotifyLightsPlaylistsOnlyWhenPinned() {
        // Opened from the Library either way; the light follows the pin.
        assertEquals(playlists, NavParent.litTab(library, spotifyOpen = true, pinned, playlists, library))
        assertEquals(library, NavParent.litTab(library, spotifyOpen = true, unpinned, playlists, library))
        // Opened from the Playlists page off the bar: still the Library.
        assertEquals(library, NavParent.litTab(playlists, spotifyOpen = true, unpinned, playlists, library))
    }

    @Test
    fun spotifyShortcutGoesToTheTabItBelongsTo() {
        assertEquals(playlists, NavParent.playlistsShortcutTab(pinned, playlists, library))
        assertEquals(library, NavParent.playlistsShortcutTab(unpinned, playlists, library))
    }

    @Test
    fun otherPagesAreLeftAlone() {
        assertEquals(home, NavParent.litTab(home, spotifyOpen = false, unpinned, playlists, library))
        assertEquals(search, NavParent.litTab(search, spotifyOpen = false, pinned, playlists, library))
        // Off the bar and not Playlists: the bar keeps the light it had.
        assertNull(NavParent.litTab(explore, spotifyOpen = false, unpinned, playlists, library))
        // Neither Playlists nor the Library on the bar: nothing to light.
        assertNull(NavParent.litTab(playlists, spotifyOpen = false, listOf(home, search), playlists, library))
    }
}
