package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.podcasts.PodcastsDial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** A YouTube show's picture is a signed address that expires: the dial asks for a new one. */
class PodcastShowArtTest {
    // Signed at 1795864216 (28 November 2026), as YouTube Music gave it.
    private val waveform = "https://i.ytimg.com/pl_c/PL70yIS6vx_Y2xaKD3w2qb6Eu06jNBdNJb/studio_square_thumbnail.jpg" +
        "?sqp=CJjtqtgG-oaymwEKCKAEEKAEIABIWqLzl_8DBgi90c2gBg&rs=AMzJL3nlLEFUbtr1wfoQj3o_cjh95mLRWQ"

    @Test fun readsWhenTheAddressWasSigned() {
        assertEquals(1795864216L, PodcastsDial.signedAtSeconds(waveform))
    }

    @Test fun anOldSignedPictureHasExpiredAndANewOneHasNot() {
        assertFalse(PodcastsDial.artExpired(waveform, nowSeconds = 1795864216L + 60))
        assertTrue(PodcastsDial.artExpired(waveform, nowSeconds = 1795864216L + 7 * 86_400))
    }

    @Test fun otherPicturesNeverExpire() {
        assertFalse(PodcastsDial.artExpired("https://yt3.googleusercontent.com/abc=w544-h544-l90-rj", nowSeconds = 4_000_000_000L))
        assertFalse(PodcastsDial.artExpired("https://i.ytimg.com/vi/abc/hqdefault.jpg", nowSeconds = 4_000_000_000L))
        assertFalse(PodcastsDial.artExpired(null))
    }

    @Test fun aTileTakesTheNewerPictureOfItsShow() {
        val pin = ShelfItem("Waveform Podcast", "", "old", null, "MPSPPL70")
        val other = ShelfItem("Other", "", "kept", null, "MPSPother")
        val out = PodcastsDial.withArt(listOf(pin, other), mapOf("MPSPPL70" to "new"))
        assertEquals("new", out[0].thumbnailUrl)
        assertEquals("kept", out[1].thumbnailUrl)
        // Nothing newer: the same list, so nothing is saved again.
        val same = listOf(other)
        assertSame(same, PodcastsDial.withArt(same, mapOf("MPSPPL70" to "new")))
    }
}
