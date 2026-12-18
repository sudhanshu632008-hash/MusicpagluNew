package com.sudhanshu.musicpaglu.ui.screens

import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.playcount.PlayCountSource
import com.sudhanshu.musicpaglu.ui.components.PLAY_COUNT_LOADING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A row's play count while Spotify's counts for the page are looked for. */
class PlayCountLoadingTest {
    @Test
    fun aRowWithNoSpotifyCountYetShowsTheWaveAloneWhileTheyLoad() {
        val label = playCountLabel("no-such-video", PlayCountSource.SPOTIFY, "%s", loading = true)
        assertEquals(PLAY_COUNT_LOADING, label)
        assertEquals(PLAY_COUNT_LOADING, playCountSubtitle(label, "Porter Robinson", PlayCountSource.SPOTIFY))
    }

    @Test
    fun withTheLookupOverARowWithNoCountIsItsArtistAgain() {
        val label = playCountLabel("no-such-video", PlayCountSource.SPOTIFY, "%s", loading = false)
        assertNull(label)
        assertEquals("Porter Robinson", playCountSubtitle(label, "Porter Robinson", PlayCountSource.SPOTIFY))
    }

    @Test
    fun noWaveWithCountsOffOrFromYouTubeWhichHasNoneToWaitFor() {
        assertNull(playCountLabel("no-such-video", PlayCountSource.OFF, "%s", loading = true))
        assertNull(playCountLabel("no-such-video", PlayCountSource.YOUTUBE, "%s", loading = true))
    }

    @Test
    fun spotifyIsOnlyAskedForArtistAndAlbumPagesOfSongsNotOnTheDevice() {
        assertTrue(spotifyCountsAsked(PlayCountSource.SPOTIFY, BrowseType.ALBUM, hasRemoteSongs = true))
        assertTrue(spotifyCountsAsked(PlayCountSource.SPOTIFY, BrowseType.ARTIST, hasRemoteSongs = true))
        assertFalse(spotifyCountsAsked(PlayCountSource.SPOTIFY, BrowseType.PLAYLIST, hasRemoteSongs = true))
        assertFalse(spotifyCountsAsked(PlayCountSource.SPOTIFY, BrowseType.ALBUM, hasRemoteSongs = false))
        assertFalse(spotifyCountsAsked(PlayCountSource.YOUTUBE, BrowseType.ALBUM, hasRemoteSongs = true))
    }
}
