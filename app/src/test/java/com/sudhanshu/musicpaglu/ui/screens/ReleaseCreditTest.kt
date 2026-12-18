package com.sudhanshu.musicpaglu.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

/** An album opened from a tile that did not name its artist: the tracks do. */
class ReleaseCreditTest {
    @Test
    fun theListedCreditStands() {
        assertEquals("Porter Robinson", releaseCredit("Porter Robinson", isAlbum = true, listOf("Someone Else")))
    }

    @Test
    fun anAlbumListedWithoutOneTakesTheArtistMostTracksName() {
        val tracks = listOf("Porter Robinson", "Porter Robinson", "Porter Robinson, Urban Cone", "Porter Robinson")
        assertEquals("Porter Robinson", releaseCredit("", isAlbum = true, tracks))
    }

    @Test
    fun aPlaylistOrAnAlbumWithNoTracksYetStaysBlank() {
        assertEquals("", releaseCredit("", isAlbum = false, listOf("A", "A")))
        assertEquals("", releaseCredit("", isAlbum = true, emptyList()))
        assertEquals("", releaseCredit("", isAlbum = true, listOf(" ", "")))
    }
}
