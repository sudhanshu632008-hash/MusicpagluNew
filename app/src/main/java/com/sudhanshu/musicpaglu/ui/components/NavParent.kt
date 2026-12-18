package com.sudhanshu.musicpaglu.ui.components

/**
 * Which tab on the bar a page belongs under, for the Playlists pages.
 *
 * The Playlists page is a tab of its own when it is pinned to the bar, and a
 * page of the Library's when it is not: opened from the Library (or its menu)
 * it is then shown under Library, Library lit, and back returns to the
 * Library. Spotify's playlists page belongs to Playlists when Playlists is on
 * the bar, and to the Library otherwise.
 *
 * Pure, on tab ids, for the tests.
 */
object NavParent {
    /** Whether opening the Playlists page switches to its own tab (pinned), rather than opening it under the Library. */
    fun playlistsIsTab(barPages: List<Int>, playlistsTab: Int): Boolean = playlistsTab in barPages

    /** Whether [selectedTab] is the Playlists page shown as a page of the Library (not pinned). */
    fun playlistsUnderLibrary(selectedTab: Int, barPages: List<Int>, playlistsTab: Int): Boolean =
        selectedTab == playlistsTab && !playlistsIsTab(barPages, playlistsTab)

    /**
     * The tab the bar lights for what is up, or null to leave the light where
     * it was (a page reached some other way than the bar).
     */
    fun litTab(
        selectedTab: Int,
        spotifyOpen: Boolean,
        barPages: List<Int>,
        playlistsTab: Int,
        libraryTab: Int,
    ): Int? = when {
        spotifyOpen && playlistsIsTab(barPages, playlistsTab) -> playlistsTab
        spotifyOpen && libraryTab in barPages -> libraryTab
        selectedTab in barPages -> selectedTab
        selectedTab == playlistsTab && libraryTab in barPages -> libraryTab
        else -> null
    }

    /**
     * The tab a Playlists-menu shortcut (Spotify, New playlist) switches to
     * before it runs: Playlists where it is on the bar, else the Library.
     */
    fun playlistsShortcutTab(barPages: List<Int>, playlistsTab: Int, libraryTab: Int): Int =
        if (playlistsIsTab(barPages, playlistsTab)) playlistsTab else libraryTab
}
