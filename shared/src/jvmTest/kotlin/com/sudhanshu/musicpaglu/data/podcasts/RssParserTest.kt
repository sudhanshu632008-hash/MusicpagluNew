package com.sudhanshu.musicpaglu.data.podcasts

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Reading a podcast's own feed: RSS with iTunes tags, Atom, and feeds that are not. */
class RssParserTest {
    private val rss = """<?xml version="1.0" encoding="UTF-8"?>
<rss version="2.0" xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd">
  <channel>
    <title>Test Show</title>
    <itunes:author>Jo Host</itunes:author>
    <itunes:image href="/art/show.jpg"/>
    <description><![CDATA[<p>About <b>things</b></p>]]></description>
    <item>
      <title>Older</title>
      <guid>ep-1</guid>
      <pubDate>Mon, 02 Jan 2023 10:00:00 +0000</pubDate>
      <itunes:duration>1:02:03</itunes:duration>
      <itunes:episode>1</itunes:episode>
      <itunes:season>2</itunes:season>
      <enclosure url="https://cdn.example.com/1.mp3" length="12345" type="audio/mpeg"/>
    </item>
    <item>
      <title>Newer</title>
      <pubDate>Tue, 03 Jan 2023 10:00:00 GMT</pubDate>
      <itunes:duration>3600</itunes:duration>
      <itunes:image href="https://img.example.com/2.jpg"/>
      <enclosure url="audio/2.mp3" type="audio/mpeg"/>
    </item>
    <item>
      <title>No audio, so not an episode</title>
    </item>
  </channel>
</rss>"""

    @Test
    fun rssWithItunesTags() {
        val show = RssParser.parse(rss, "https://feeds.example.com/show/feed.xml")
        assertEquals("Test Show", show.title)
        assertEquals("Jo Host", show.author)
        assertEquals("https://feeds.example.com/art/show.jpg", show.imageUrl)
        assertEquals("About things", show.description)
        assertEquals(listOf("Newer", "Older"), show.episodes.map { it.title })
        val older = show.episodes.last()
        assertEquals(3723, older.durationSeconds)
        assertEquals(1, older.episodeNumber)
        assertEquals(2, older.seasonNumber)
        assertEquals(12345L, older.lengthBytes)
        assertEquals("ep-1", older.id)
        // A relative enclosure, made whole against the feed.
        assertEquals("https://feeds.example.com/show/audio/2.mp3", show.episodes.first().audioUrl)
        assertEquals("https://img.example.com/2.jpg", show.episodes.first().imageUrl)
    }

    @Test
    fun atom() {
        val atom = """<feed xmlns="http://www.w3.org/2005/Atom">
  <title>Atom Show</title>
  <author><name>A. Writer</name></author>
  <entry>
    <title>One</title>
    <id>urn:1</id>
    <published>2024-05-01T10:00:00Z</published>
    <link rel="enclosure" href="https://a.example.com/1.m4a" type="audio/mp4"/>
  </entry>
</feed>"""
        val show = RssParser.parse(atom, "https://a.example.com/atom")
        assertEquals("Atom Show", show.title)
        assertEquals("A. Writer", show.author)
        assertEquals("https://a.example.com/1.m4a", show.episodes.single().audioUrl)
        assertTrue(show.episodes.single().published != null)
    }

    @Test
    fun missingDurationsAndDatesAreLeftOut() {
        val bare = """<rss><channel><title>Bare</title><item><title>E</title><enclosure url="https://x.example.com/e.mp3"/></item></channel></rss>"""
        val episode = RssParser.parse(bare, "https://x.example.com/f").episodes.single()
        assertNull(episode.durationSeconds)
        assertNull(episode.published)
    }

    @Test
    fun aPageThatIsNotAFeedOrHasNoEpisodes() {
        assertEquals(
            RssException.Reason.NOT_A_FEED,
            assertFailsWith<RssException> { RssParser.parse("<html><body>hi</body></html>", "https://x.example.com") }.reason,
        )
        assertEquals(
            RssException.Reason.NOT_A_FEED,
            assertFailsWith<RssException> { RssParser.parse("not xml at all", "https://x.example.com") }.reason,
        )
        assertEquals(
            RssException.Reason.NO_EPISODES,
            assertFailsWith<RssException> { RssParser.parse("<rss><channel><title>Empty</title></channel></rss>", "https://x.example.com") }.reason,
        )
    }

    @Test
    fun durations() {
        assertEquals(90, RssParser.durationSeconds("1:30"))
        assertEquals(3723, RssParser.durationSeconds("01:02:03"))
        assertEquals(45, RssParser.durationSeconds("45"))
        assertNull(RssParser.durationSeconds("soon"))
    }
}
