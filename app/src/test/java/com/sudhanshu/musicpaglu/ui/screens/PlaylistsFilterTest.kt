package com.sudhanshu.musicpaglu.ui.screens

import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistCopy
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistLink
import com.sudhanshu.musicpaglu.data.playlistsync.SyncService
import com.sudhanshu.musicpaglu.ui.components.PlaylistsFilter
import com.sudhanshu.musicpaglu.ui.components.effectivePlaylistsFilter
import com.sudhanshu.musicpaglu.ui.components.playlistsFilterChoices
import com.sudhanshu.musicpaglu.ui.components.syncableSpotifyId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The Playlists page's filter: what it offers and what each choice shows. */
class PlaylistsFilterTest {
    private fun card(name: String) = ShelfItem(name, "", null, null, name)

    @Test
    fun aServiceIsOfferedOnlyOnceItIsThere() {
        assertEquals(
            listOf(PlaylistsFilter.ALL, PlaylistsFilter.YOUTUBE_MUSIC, PlaylistsFilter.LOCAL),
            playlistsFilterChoices(spotify = false, plex = false, jellyfin = false),
        )
        assertEquals(PlaylistsFilter.entries.toList(), playlistsFilterChoices(spotify = true, plex = true, jellyfin = true))
        assertEquals(
            listOf(PlaylistsFilter.ALL, PlaylistsFilter.YOUTUBE_MUSIC, PlaylistsFilter.PLEX, PlaylistsFilter.LOCAL),
            playlistsFilterChoices(spotify = false, plex = true, jellyfin = false),
        )
    }

    @Test
    fun aServiceThatSignedOutGivesAllAgain() {
        val without = playlistsFilterChoices(spotify = false, plex = false, jellyfin = false)
        assertEquals(PlaylistsFilter.ALL, effectivePlaylistsFilter(PlaylistsFilter.SPOTIFY, without))
        assertEquals(PlaylistsFilter.LOCAL, effectivePlaylistsFilter(PlaylistsFilter.LOCAL, without))
    }

    @Test
    fun allHasEveryListOfThePageAndAFilterOnlyItsOwn() {
        val youTube = listOf(card("yt"))
        val device = listOf(card("device"))
        val others = listOf(card("spotify"), card("plex"))
        fun shown(filter: PlaylistsFilter) = ownPlaylists(filter, youTube, device, others).map { it.title }
        assertEquals(listOf("yt", "device", "spotify", "plex"), shown(PlaylistsFilter.ALL))
        assertEquals(listOf("yt"), shown(PlaylistsFilter.YOUTUBE_MUSIC))
        assertEquals(listOf("device"), shown(PlaylistsFilter.LOCAL))
    }

    private val youTube = card("VLPL1")
    private val spotify = card("spotify:playlist:abc")
    private val plex = card("local:plexlist:7")

    private fun link(youTubeId: String, vararg copies: PlaylistCopy) = PlaylistLink(youTubeId, "Mix", copies.toList())

    private fun spotifyCopy(of: ShelfItem) =
        PlaylistCopy(SyncService.SPOTIFY, of.browseId!!.removePrefix("spotify:playlist:"))

    private fun shown(items: List<ShelfItem>, links: List<PlaylistLink>, pinned: List<String> = emptyList()) =
        oneCardEach(items, links, pinned, plexServer = "here", jellyfinServer = "").map { it.browseId }

    @Test
    fun syncedPlaylistsAreOneCardAndItIsYouTubeMusics() {
        val links = listOf(link("PL1", spotifyCopy(spotify), PlaylistCopy(SyncService.PLEX, "7", "here")))
        assertEquals(listOf("VLPL1", "other"), shown(listOf(youTube, card("other"), spotify, plex), links))
    }

    @Test
    fun aPinnedCopyStandsForTheOthers() {
        val links = listOf(link("PL1", spotifyCopy(spotify)))
        assertEquals(listOf(spotify.browseId), shown(listOf(youTube, spotify), links, pinned = listOf(spotify.browseId!!)))
    }

    @Test
    fun withoutTheYouTubeOneTheSpotifyOneIsShown() {
        val links = listOf(link("PL1", PlaylistCopy(SyncService.PLEX, "7", "here"), spotifyCopy(spotify)))
        assertEquals(listOf(spotify.browseId), shown(listOf(plex, spotify), links))
    }

    @Test
    fun aCopyOnAnotherServerHidesNothing() {
        val links = listOf(link("PL1", PlaylistCopy(SyncService.PLEX, "7", "elsewhere")))
        assertEquals(listOf("VLPL1", plex.browseId), shown(listOf(youTube, plex), links))
    }

    @Test
    fun twoLinksThatShareAPlaylistAreOneCard() {
        val links = listOf(link("PL1", spotifyCopy(spotify)), link("PL2", spotifyCopy(spotify)))
        assertEquals(listOf("VLPL1"), shown(listOf(youTube, card("VLPL2"), spotify), links))
    }

    @Test
    fun aCardListedTwiceIsShownOnce() {
        assertEquals(listOf(spotify.browseId), shown(listOf(spotify, spotify), emptyList()))
    }

    @Test
    fun onlyASpotifyPlaylistPageHasTheSyncButton() {
        assertEquals("abc", syncableSpotifyId("spotify:playlist:abc"))
        assertNull(syncableSpotifyId("VLPL1"))
        assertNull(syncableSpotifyId(null))
    }
}
