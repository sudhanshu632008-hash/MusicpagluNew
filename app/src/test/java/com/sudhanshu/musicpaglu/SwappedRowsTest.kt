package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.model.SPOTIFY_PENDING_PREFIX
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.ui.screens.HeldRowArt
import com.sudhanshu.musicpaglu.ui.screens.detailRowKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SwappedRowsTest {

    private fun pending(id: String, art: String?) =
        Song(videoId = SPOTIFY_PENDING_PREFIX + id, title = id, artist = "", thumbnailUrl = art)

    private fun matched(id: String, art: String?) =
        Song(videoId = id, title = id, artist = "", thumbnailUrl = art)

    @Test
    fun `a row swapped in place keeps its key when its match lands`() {
        assertEquals(
            detailRowKeys(listOf(pending("a", "sp-a")), swapsInPlace = true),
            detailRowKeys(listOf(matched("yt-a", "yt-art-a")), swapsInPlace = true),
        )
        val twice = detailRowKeys(listOf(matched("yt-a", null), matched("yt-a", null)), swapsInPlace = true)
        assertNotEquals(twice[0], twice[1])
    }

    @Test
    fun `other pages still key a row by its song`() {
        val keys = detailRowKeys(listOf(matched("a", null), matched("b", null)), swapsInPlace = false)
        assertEquals(listOf("song_a", "song_b"), keys)
    }

    @Test
    fun `a matched row keeps the artwork it waited with`() {
        val art = HeldRowArt()
        art.over(listOf(pending("a", "sp-a"), pending("b", "sp-b")))
        val after = art.over(listOf(matched("yt-a", "yt-art-a"), pending("b", "sp-b")))
        assertEquals("sp-a", after["yt-a"])
        assertEquals("sp-b", after[SPOTIFY_PENDING_PREFIX + "b"])
    }

    @Test
    fun `rows that came in later pages of the playlist are held too`() {
        val art = HeldRowArt()
        art.over(listOf(pending("a", "sp-a")))
        art.over(listOf(pending("a", "sp-a"), pending("b", "sp-b")))
        val after = art.over(listOf(matched("yt-a", "x"), matched("yt-b", "y")))
        assertEquals(mapOf("yt-a" to "sp-a", "yt-b" to "sp-b"), after)
    }

    @Test
    fun `a page whose rows never waited holds nothing`() {
        assertTrue(HeldRowArt().over(listOf(matched("a", "x"), matched("b", null))).isEmpty())
    }

    @Test
    fun `a waiting row with no artwork takes its match's`() {
        val art = HeldRowArt()
        art.over(listOf(pending("a", null)))
        assertTrue(art.over(listOf(matched("yt-a", "yt-art-a"))).isEmpty())
    }
}
