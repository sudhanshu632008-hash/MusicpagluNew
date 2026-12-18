package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylist
import com.sudhanshu.musicpaglu.data.spotify.isSpotifyDj
import com.sudhanshu.musicpaglu.ui.screens.musicPlaylists
import com.sudhanshu.musicpaglu.ui.screens.randomPlaylist
import com.sudhanshu.musicpaglu.ui.screens.toShelfItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class PlaylistPageItemsTest {
    private fun card(id: String) = ShelfItem(id, "", null, null, id)

    private fun ids(shelves: List<HomeShelf>) = musicPlaylists(shelves).map { it.browseId }

    @Test
    fun `the podcast lists of YouTube Music are left out`() {
        val shelves = listOf(
            HomeShelf("Playlists", listOf(card("VLLM"), card("VLRDPN"), card("VLSE"), card("VLPLmusic"))),
        )
        assertEquals(listOf("VLLM", "VLPLmusic"), ids(shelves))
    }

    @Test
    fun `a show is left out, as a show or as its playlist`() {
        val shelves = listOf(
            HomeShelf("Playlists", listOf(card("MPSPPLone"), card("VLPLtwo"), card("VLPLmusic"))),
            HomeShelf("Podcasts", listOf(card("MPSPPLtwo"))),
        )
        assertEquals(listOf("VLPLmusic"), ids(shelves))
    }

    @Test
    fun `no playlists shelf gives nothing`() {
        assertEquals(emptyList<String>(), ids(listOf(HomeShelf("Albums", listOf(card("MPREb_a"))))))
    }

    /** Every id that 200 picks give. */
    private fun picks(items: List<ShelfItem>, playing: String? = null): Set<String?> {
        val random = Random(7)
        return List(200) { randomPlaylist(items, playing, random)?.browseId }.toSet()
    }

    @Test
    fun `a pick can be any playlist on the page`() {
        assertEquals(setOf("VLa", "VLb", "VLc"), picks(listOf(card("VLa"), card("VLb"), card("VLc"))))
    }

    @Test
    fun `a podcast list and a card with no page are never picked`() {
        val noPage = ShelfItem("x", "", null, null, null)
        assertEquals(setOf("VLa"), picks(listOf(card("VLSE"), card("VLRDPN"), noPage, card("VLa"))))
    }

    @Test
    fun `the playlist that is playing is not picked again, unless it is the only one`() {
        assertEquals(setOf("VLb"), picks(listOf(card("VLa"), card("VLb")), playing = "VLa"))
        assertEquals(setOf("VLa"), picks(listOf(card("VLa")), playing = "VLa"))
    }

    @Test
    fun `an empty page gives no pick`() {
        assertNull(randomPlaylist(emptyList(), null))
    }

    @Test
    fun `Spotify's DJ is not a playlist to show`() {
        assertTrue(isSpotifyDj(SpotifyPlaylist("37i9dQZF1EYkqdzj48dyYq", "DJ", "Spotify", null)))
        assertTrue(isSpotifyDj(SpotifyPlaylist("other", "DJ", "Spotify", null)))
        assertFalse(isSpotifyDj(SpotifyPlaylist("mine", "DJ", "Me", null)))
        assertFalse(isSpotifyDj(SpotifyPlaylist("mix", "DJ set", "Spotify", null)))
    }

    @Test
    fun `a Spotify playlist opens by its Spotify id`() {
        val item = SpotifyPlaylist("abc", "Mix", null, "art").toShelfItem("Spotify")
        assertEquals("spotify:playlist:abc", item.browseId)
        assertEquals("Spotify", item.subtitle)
    }
}
