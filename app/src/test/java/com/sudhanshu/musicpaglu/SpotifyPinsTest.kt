package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylist
import com.sudhanshu.musicpaglu.data.spotify.decodeSpotifyPins
import com.sudhanshu.musicpaglu.data.spotify.encodeSpotifyPins
import com.sudhanshu.musicpaglu.data.spotify.hasPinRoom
import com.sudhanshu.musicpaglu.ui.screens.pinnedSpotifyCards
import com.sudhanshu.musicpaglu.ui.screens.toShelfItem
import com.sudhanshu.musicpaglu.ui.screens.toSpotifyPlaylist
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyPinsTest {
    private val mix = SpotifyPlaylist("a", "Road \"mix\", part 2 ✓", "Me", "https://x/a.png")
    private val bare = SpotifyPlaylist("b", "Bare", null, null)

    @Test
    fun `the saved pins come back as they were written`() {
        assertEquals(listOf(mix, bare), decodeSpotifyPins(encodeSpotifyPins(listOf(mix, bare))))
    }

    @Test
    fun `missing or damaged text gives no pins`() {
        assertEquals(emptyList<SpotifyPlaylist>(), decodeSpotifyPins(null))
        assertEquals(emptyList<SpotifyPlaylist>(), decodeSpotifyPins("[{\"id\":"))
        assertEquals(emptyList<SpotifyPlaylist>(), decodeSpotifyPins("{}"))
        assertEquals(emptyList<SpotifyPlaylist>(), decodeSpotifyPins("[{\"n\":\"no id\"}, 3]"))
    }

    @Test
    fun `the pinned cards come in pin order, without the other playlists`() {
        val cards = pinnedSpotifyCards(
            pinned = listOf("spotify:playlist:b", "VLPLyoutube", "spotify:playlist:a"),
            saved = listOf(mix, bare),
            latest = emptyList(),
            spotify = "Spotify",
        )
        assertEquals(listOf(bare.toShelfItem("Spotify"), mix.toShelfItem("Spotify")), cards)
    }

    @Test
    fun `a card takes the name Spotify has now, and an unpinned one is gone`() {
        val renamed = mix.copy(name = "New name")
        val cards = pinnedSpotifyCards(listOf("spotify:playlist:a"), listOf(mix, bare), listOf(renamed), "Spotify")
        assertEquals(listOf("New name"), cards.map { it.title })
    }

    @Test
    fun `only a Spotify card is a Spotify playlist`() {
        assertEquals(mix, mix.toShelfItem("Spotify").toSpotifyPlaylist())
        assertNull(ShelfItem("T", "", null, null, "VLPL1").toSpotifyPlaylist())
    }

    @Test
    fun `Spotify pins have their own five places`() {
        val others = List(5) { "VLPL$it" }
        assertFalse(hasPinRoom(others, "VLPLsix", 5))
        assertTrue(hasPinRoom(others, "spotify:playlist:a", 5))
        val spotify = List(5) { "spotify:playlist:$it" }
        assertFalse(hasPinRoom(others.take(2) + spotify, "spotify:playlist:six", 5))
        assertTrue(hasPinRoom(others.take(2) + spotify, "VLPLthree", 5))
    }
}
