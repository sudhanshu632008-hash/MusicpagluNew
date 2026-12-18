package com.sudhanshu.musicpaglu.data.podcasts

import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The RSS feeds added on the Subscriptions page: their addresses, their cards, their episodes. */
class RssFeedsTest {
    @After
    fun clear() {
        CustomizationSettings.setRssFeeds(emptyList())
    }

    @Test
    fun addressesAreTidiedAndNonsenseRefused() {
        assertEquals("https://example.com/feed.xml", RssFeeds.normalize("  example.com/feed.xml "))
        assertEquals("https://example.com/feed", RssFeeds.normalize("feed://example.com/feed"))
        assertEquals("https://example.com/f?id=3", RssFeeds.normalize("https://example.com/f?utm_source=x&id=3&fbclid=y"))
        assertEquals("http://example.com/f", RssFeeds.normalize("http://example.com/f"))
        assertNull(RssFeeds.normalize("not a url"))
        assertNull(RssFeeds.normalize("ftp://example.com/f"))
        assertNull(RssFeeds.normalize("localhost"))
    }

    private fun show(url: String, title: String) = RssShow(url, title, "Host", "https://i/$title.jpg", null, listOf(
        RssEpisode("1", "Ep", "https://a/1.mp3", "audio/mpeg", null, 0L, 61, "words", null, null, null),
    ))

    @Test
    fun feedsComeFirstNewestFirstThenTheLibraryNoneTwice() {
        val a = "https://a.example.com/f"
        val b = "https://b.example.com/f"
        val library = listOf(
            ShelfItem("Show B", "Host", null, null, "MPSPP1"),
            ShelfItem("Other", "Someone", null, null, "MPSPP2"),
        )
        val cards = RssFeeds.cards(listOf(b, a), mapOf(b to show(b, "Show B")), library, "RSS")
        assertEquals(listOf("rss:$b", "rss:$a", "MPSPP2"), cards.map { it.browseId })
        assertEquals("RSS · Host", cards.first().subtitle)
        // A feed not read yet is named by its host.
        assertEquals("a.example.com", cards[1].title)
    }

    @Test
    fun theListIsKeptOnceEachAndRoundTrips() {
        CustomizationSettings.setRssFeeds(listOf(" https://a/f ", "https://a/f", "", "https://b/f"))
        assertEquals(listOf("https://a/f", "https://b/f"), CustomizationSettings.rssFeeds.value)
        assertEquals("https://a/f", RssFeeds.feedOf(RssFeeds.idFor("https://a/f")))
        assertNull(RssFeeds.feedOf("MPSPP1"))
    }

    @Test
    fun episodesPlayFromTheirOwnFiles() {
        val songs = RssFeeds.songs(show("https://a/f", "Show"))
        val song = songs.single()
        assertEquals("https://a/1.mp3", song.videoId)
        assertEquals("1:01", song.durationText)
        assertTrue(song.episode != null)
        assertEquals("rss:https://a/f", song.episode?.showId)
    }
}
