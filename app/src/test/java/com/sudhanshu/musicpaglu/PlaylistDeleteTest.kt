package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistCopy
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistDeletion
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistLink
import com.sudhanshu.musicpaglu.data.playlistsync.ServicePlaylist
import com.sudhanshu.musicpaglu.data.playlistsync.SyncService
import com.sudhanshu.musicpaglu.data.playlistsync.deleteInTurn
import com.sudhanshu.musicpaglu.data.playlistsync.ownsSpotifyPlaylist
import com.sudhanshu.musicpaglu.data.playlistsync.syncedWith
import com.sudhanshu.musicpaglu.data.playlistsync.withoutDeleted
import com.sudhanshu.musicpaglu.data.spotify.SpotifyLibrary
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistDeleteTest {

    private val links = listOf(
        PlaylistLink(
            "yt1",
            "Mine",
            listOf(PlaylistCopy(SyncService.SPOTIFY, "sp1"), PlaylistCopy(SyncService.PLEX, "px1", server = "home")),
        ),
        PlaylistLink("yt2", "Other", listOf(PlaylistCopy(SyncService.SPOTIFY, "sp2"))),
    )
    private val youTube = ServicePlaylist(SyncService.YOUTUBE_MUSIC, "yt1", "Mine")
    private val spotify = ServicePlaylist(SyncService.SPOTIFY, "sp1", "Mine")
    private val plex = ServicePlaylist(SyncService.PLEX, "px1", "Mine", server = "home")

    @Test
    fun `a playlist is offered with its copies, and a copy with the others`() {
        assertEquals(listOf(spotify, plex), links.syncedWith(youTube))
        assertEquals(listOf(youTube, plex), links.syncedWith(spotify))
    }

    @Test
    fun `a playlist that is not synced is offered with nothing`() {
        assertEquals(emptyList<ServicePlaylist>(), links.syncedWith(ServicePlaylist(SyncService.SPOTIFY, "else", "x")))
        // The same id on another service is another playlist.
        assertEquals(emptyList<ServicePlaylist>(), links.syncedWith(ServicePlaylist(SyncService.JELLYFIN, "sp1", "x")))
    }

    @Test
    fun `only ticked playlists are deleted with the one asked for`() {
        val deletion = PlaylistDeletion(youTube, links.syncedWith(youTube))
        assertEquals(listOf(youTube), deletion.chosen(emptySet()))
        assertEquals(listOf(youTube, plex), deletion.chosen(setOf(plex)))
    }

    @Test
    fun `deleting the original ends its sync, whatever copies stay`() {
        assertEquals(listOf(links[1]), links.withoutDeleted(listOf(youTube)))
    }

    @Test
    fun `deleting a copy ends only that copy's sync`() {
        val after = links.withoutDeleted(listOf(spotify))
        assertEquals(listOf(SyncService.PLEX), after.first { it.youTubeId == "yt1" }.copies.map { it.service })
        assertEquals(links[1], after.first { it.youTubeId == "yt2" })
        assertEquals(listOf(links[1]), links.withoutDeleted(listOf(spotify, plex)))
    }

    @Test
    fun `a copy that will not delete does not stop the others`() = runBlocking {
        val result = deleteInTurn(listOf(youTube, spotify, plex)) { it != spotify }
        assertEquals(listOf(youTube, plex), result.gone)
        assertEquals(listOf(spotify), result.failed)
    }

    @Test
    fun `nothing else is deleted when the one asked for stays`() = runBlocking {
        val asked = ArrayList<ServicePlaylist>()
        val result = deleteInTurn(listOf(youTube, spotify)) {
            asked += it
            false
        }
        assertEquals(listOf(youTube), asked)
        assertEquals(listOf(youTube), result.failed)
        assertEquals(emptyList<ServicePlaylist>(), result.gone)
    }

    @Test
    fun `only the account's own Spotify playlists can be deleted`() {
        assertTrue(ownsSpotifyPlaylist("p", "me", "me"))
        assertFalse(ownsSpotifyPlaylist("p", "Spotify", "me"))
        assertFalse(ownsSpotifyPlaylist("p", "me", null))
        assertFalse(ownsSpotifyPlaylist("p", null, null))
        assertFalse(ownsSpotifyPlaylist(SpotifyLibrary.LIKED_ID, "me", "me"))
    }
}
