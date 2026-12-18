package com.sudhanshu.musicpaglu.jellyfin

import com.sudhanshu.musicpaglu.data.LocalLinks
import com.sudhanshu.musicpaglu.data.hasYouTubeId
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinArt
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinJson
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinLog
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.plex.PlexConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Jellyfin's names, addresses and answers, read without a server. */
class JellyfinTest {
    private val server = "4b1f0c2a9d8e4f6a8b7c6d5e4f3a2b1c"

    // ── Ids and addresses ──

    @Test
    fun songIdIsNeverAYouTubeIdAndNeverAPlexOne() {
        val id = JellyfinConfig.idFor(server, "9f8e7d6c")
        assertEquals("jellyfin:$server:9f8e7d6c", id)
        assertTrue(JellyfinConfig.isJellyfinId(id))
        assertFalse(PlexConfig.isPlexId(id))
        assertFalse(Song(videoId = id, title = "t", artist = "a", thumbnailUrl = null).hasYouTubeId())
        assertEquals("9f8e7d6c", JellyfinConfig.itemIdOf(id))
        assertNull(JellyfinConfig.itemIdOf("dQw4w9WgXcQ"))
    }

    @Test
    fun playAddressRoundTripsAndIsTheMatchKey() {
        val uri = JellyfinConfig.uriFor(server, "abc")
        assertEquals("jellyfin://$server/abc", uri)
        assertEquals(server to "abc", JellyfinConfig.parseUri(uri))
        assertNull(JellyfinConfig.parseUri("plex://$server/abc"))
        assertNull(JellyfinConfig.parseUri("jellyfin://$server/"))
        assertNull(JellyfinConfig.parseUri("jellyfin://$server/a/b"))
        // The YouTube Music match is kept under this address: a Plex song with
        // the same ids has another key, so the two never share a match.
        val song = Song(videoId = JellyfinConfig.idFor(server, "abc"), title = "t", artist = "a", thumbnailUrl = null, localUri = uri)
        val plex = Song(videoId = PlexConfig.idFor(server, "abc"), title = "t", artist = "a", thumbnailUrl = null, localUri = PlexConfig.uriFor(server, "abc"))
        assertEquals(uri, LocalLinks.keyOf(song))
        assertNotEquals(LocalLinks.keyOf(song), LocalLinks.keyOf(plex))
    }

    @Test
    fun coverAddressHasNoHostOrTokenAndRoundTrips() {
        val art = JellyfinConfig.artUrl(server, "album1", "tag9")!!
        assertEquals("jellyfinart://$server/album1/tag9", art)
        assertEquals(JellyfinConfig.Art(server, "album1", "tag9"), JellyfinConfig.parseArtUrl(art))
        assertEquals(JellyfinConfig.Art(server, "album1", null), JellyfinConfig.parseArtUrl("jellyfinart://$server/album1"))
        assertNull(JellyfinConfig.artUrl(server, null, "x"))
        assertNull(JellyfinConfig.parseArtUrl("jellyfinart://$server"))
        assertEquals(
            "/Items/album1/Images/Primary?maxWidth=360&maxHeight=360&quality=90&tag=tag9",
            JellyfinConfig.imagePath(JellyfinConfig.Art(server, "album1", "tag9"), 360),
        )
        val key = JellyfinArt.cacheKey(art, 160)
        assertEquals("$art#160", key)
        assertFalse("http" in key || "token" in key.lowercase() || "api_key" in key)
        assertEquals(160, JellyfinArt.sizeFor(100))
        assertEquals(720, JellyfinArt.sizeFor(null))
        assertEquals(1200, JellyfinArt.sizeFor(1080))
        assertEquals(1600, JellyfinArt.sizeFor(3000))
    }

    @Test
    fun playlistPagesRoundTrip() {
        val page = JellyfinConfig.playlistPageId("p1")
        assertEquals("local:jellyfinlist:p1", page)
        assertEquals("p1", JellyfinConfig.playlistIdOf(page))
        assertNull(JellyfinConfig.playlistIdOf("local:plexlist:p1"))
    }

    // ── What the listener types ──

    @Test
    fun anAddressWithASchemeIsTakenAsItIs() {
        assertEquals(listOf("http://music.lan:8096"), JellyfinConfig.candidates("  http://music.lan:8096/ "))
        assertEquals(listOf("https://example.com/jellyfin"), JellyfinConfig.candidates("https://example.com/jellyfin/"))
        assertEquals(listOf("https://example.com"), JellyfinConfig.candidates("HTTPS://Example.com:443"))
        assertEquals(listOf("http://[fd00::5]:8096"), JellyfinConfig.candidates("http://[fd00::5]:8096"))
    }

    @Test
    fun aBareHostTriesHttpsFirstThenJellyfinsPort() {
        assertEquals(listOf("https://nas", "http://nas:8096"), JellyfinConfig.candidates("nas"))
        assertEquals(listOf("https://192.168.1.20:8096", "http://192.168.1.20:8096"), JellyfinConfig.candidates("192.168.1.20:8096"))
        assertEquals(listOf("https://nas:8920"), JellyfinConfig.candidates("nas:8920"))
        assertEquals(listOf("https://nas/jf", "http://nas:8096/jf"), JellyfinConfig.candidates("nas/jf/"))
    }

    @Test
    fun whatIsNotAnAddressGivesNothing() {
        assertTrue(JellyfinConfig.candidates("").isEmpty())
        assertTrue(JellyfinConfig.candidates("   ").isEmpty())
        assertTrue(JellyfinConfig.candidates("my server").isEmpty())
        assertTrue(JellyfinConfig.candidates("ftp://nas").isEmpty())
        // A user name and password in the address are never kept.
        assertTrue(JellyfinConfig.candidates("http://me:secret@nas:8096").isEmpty())
        assertTrue(JellyfinConfig.isPlainHttp("http://nas:8096"))
        assertFalse(JellyfinConfig.isPlainHttp("https://nas"))
    }

    // ── Requests ──

    @Test
    fun theAuthorizationHeaderNamesTheAppAndCarriesTheTokenOnlyWhenThereIsOne() {
        val signedOut = JellyfinConfig.authorization("Pixel \"9\"", "dev-1", "1.9.0", null)
        assertEquals("MediaBrowser Client=\"Music Paglu\", Device=\"Pixel 9\", DeviceId=\"dev-1\", Version=\"1.9.0\"", signedOut)
        val signedIn = JellyfinConfig.authorization("Pixel", "dev-1", "1.9.0", "tok")
        assertTrue(signedIn.endsWith(", Token=\"tok\""))
    }

    @Test
    fun theStreamHasNoTokenAndFollowsTheQuality() {
        val full = JellyfinConfig.streamPath("item1", "user1", "dev1", null)
        assertTrue(full.startsWith("/Audio/item1/universal?userId=user1&deviceId=dev1"))
        assertTrue("maxStreamingBitrate=${JellyfinConfig.MAX_BITRATE}" in full)
        assertTrue("enableRedirection=false" in full)
        assertFalse("api_key" in full || "Token" in full)
        val low = JellyfinConfig.streamPath("item1", "user1", "dev1", JellyfinConfig.bitrateFor(64))
        assertTrue("maxStreamingBitrate=64000" in low && "audioBitRate=64000" in low)
        assertNull(JellyfinConfig.bitrateFor(Int.MAX_VALUE))
    }

    // ── Answers ──

    @Test
    fun readsASignIn() {
        val result = JellyfinJson.parseAuth(
            """{"User":{"Name":"dial","ServerId":"srv","Id":"u1","Policy":{}},"SessionInfo":{"Id":"s"},"AccessToken":"tok","ServerId":"srv"}""",
        )
        assertEquals("u1", result.userId)
        assertEquals("dial", result.userName)
        assertEquals("srv", result.serverId)
        assertEquals("tok", result.token)
        assertFalse("tok" in result.toString())
    }

    @Test
    fun readsTheMusicViewsOnly() {
        val views = JellyfinJson.parseMusicViews(
            """{"Items":[{"Name":"Music","Id":"m1","CollectionType":"music"},{"Name":"Films","Id":"f1","CollectionType":"movies"},
               {"Name":"No type","Id":"x"},{"Name":"Old","Id":"m2","CollectionType":"Music"}],"TotalRecordCount":4}""",
        )
        assertEquals(listOf("m1", "m2"), views.map { it.id })
    }

    @Test
    fun readsAFullTrack() {
        val page = JellyfinJson.parseTracks(
            """{"Items":[{"Name":"Song","Id":"t1","Type":"Audio","RunTimeTicks":2450000000,"IndexNumber":3,"ParentIndexNumber":1,
               "ProductionYear":2001,"Album":"Album","AlbumId":"al1","AlbumPrimaryImageTag":"at","AlbumArtist":"Band",
               "Artists":["Singer","Guest"],"ImageTags":{"Primary":"own"},"Container":"flac","DateCreated":"2024-03-05T10:00:00.1234567Z"}],
               "TotalRecordCount":1200,"StartIndex":0}""",
        )
        assertEquals(1200, page.total)
        val t = page.items.single()
        assertEquals("Singer, Guest", t.artist)
        assertEquals("Band", t.albumArtist)
        assertEquals("al1" to "at", t.artItem to t.artTag)
        val song = JellyfinJson.songOf(t, server)
        assertEquals("4:05", song.durationText)
        assertEquals(3, song.trackNumber)
        assertEquals(1709632800L, song.localDateAddedSeconds)
        assertEquals("jellyfinart://$server/al1/at", song.thumbnailUrl)
        assertEquals("Jellyfin", song.playbackSource)
    }

    @Test
    fun aTrackWithFieldsLeftOutNeverCrashes() {
        val page = JellyfinJson.parseTracks(
            """{"Items":[
                {"Name":"Bare","Id":"t1"},
                {"Id":"t2","Type":"Audio","ArtistItems":[{"Name":"Only Item","Id":"a"}],"RunTimeTicks":null,"ImageTags":null,
                 "IndexNumber":"x","DateCreated":"not a date","MediaSources":null},
                {"Name":"Own picture","Id":"t3","Type":"Audio","AlbumArtists":[{"Name":"AA","Id":"x"}],"ImageTags":{"Primary":"p"}},
                {"Name":"A film","Id":"v1","Type":"Movie"},
                {"Name":"No id","Type":"Audio"},
                "junk", 7, null
               ]}""",
        )
        assertEquals(listOf("t1", "t2", "t3"), page.items.map { it.id })
        // Rows that are not objects are not rows.
        assertEquals(5, page.rows)
        val (bare, items, own) = page.items
        assertEquals("Unknown Artist", bare.artist)
        assertNull(bare.ticks)
        assertNull(JellyfinJson.songOf(bare, server).thumbnailUrl)
        assertEquals("Unknown", items.title)
        assertEquals("Only Item", items.artist)
        assertNull(items.addedAt)
        assertEquals("AA", own.artist)
        assertEquals("t3" to "p", own.artItem to own.artTag)
        // Not JSON at all: an empty page, no crash.
        assertTrue(JellyfinJson.parseTracks("<html>").items.isEmpty())
        assertTrue(JellyfinJson.parseTracks("").items.isEmpty())
    }

    @Test
    fun readsAudioPlaylistsOnly() {
        val lists = JellyfinJson.parsePlaylists(
            """{"Items":[{"Name":"Mix","Id":"p1","Type":"Playlist","MediaType":"Audio","ChildCount":12,"ImageTags":{"Primary":"t"}},
               {"Name":"Clips","Id":"p2","Type":"Playlist","MediaType":"Video"},
               {"Name":"Old server","Id":"p3","Type":"Playlist"}],"TotalRecordCount":3}""",
        ).items
        assertEquals(listOf("p1", "p3"), lists.map { it.id })
        assertEquals(12, lists[0].count)
        assertEquals("t", lists[0].artTag)
        assertNull(lists[1].artTag)
    }

    @Test
    fun readsQuickConnectAndTheServer() {
        val qc = JellyfinJson.parseQuickConnect("""{"Authenticated":false,"Secret":"s","Code":"123456"}""")!!
        assertEquals("123456", qc.code)
        assertFalse(qc.authenticated)
        assertFalse("s\"" in qc.toString() || qc.toString().contains("secret=", ignoreCase = true))
        assertTrue(JellyfinJson.parseBool("true"))
        assertFalse(JellyfinJson.parseBool("{}"))
        val info = JellyfinJson.parseServerInfo("""{"ServerName":"Home","Version":"10.10.7","Id":"srv"}""")!!
        assertEquals("Home", info.name)
        assertNull(JellyfinJson.parseServerInfo("""{"ServerName":"No id"}"""))
    }

    @Test
    fun datesWithAndWithoutAZone() {
        assertEquals(1709632800L, JellyfinJson.epochSeconds("2024-03-05T10:00:00Z"))
        assertEquals(1709632800L, JellyfinJson.epochSeconds("2024-03-05T10:00:00.0000000Z"))
        assertEquals(1709632800L, JellyfinJson.epochSeconds("2024-03-05T10:00:00"))
        assertEquals(1709632800L, JellyfinJson.epochSeconds("2024-03-05T11:00:00+01:00"))
        assertNull(JellyfinJson.epochSeconds("soon"))
    }

    // ── The log ──

    @Test
    fun theLogNeverHoldsASecret() {
        JellyfinLog.toLogcat = false
        val lines = listOf(
            "Authorization: MediaBrowser Client=\"Dial\", Token=\"abc123\"",
            "MediaBrowser Client=\"Dial\", Token=\"abc123\"",
            "GET /Audio/1/stream?static=true&api_key=abc123",
            "X-Emby-Token: abc123",
            "{\"Username\":\"me\",\"Pw\":\"hunter2\"}",
            "{\"AccessToken\":\"abc123\",\"ServerId\":\"s\"}",
            "/QuickConnect/Connect?secret=qc999",
        )
        lines.forEach { line ->
            val out = JellyfinLog.redact(line)
            assertFalse(out, "abc123" in out || "hunter2" in out || "qc999" in out)
        }
        assertEquals("/Items", JellyfinLog.pathOnly("/Items?userId=u&api_key=abc123"))
        JellyfinLog.clear()
        JellyfinLog.failed("GET", "/Audio/1/universal?api_key=abc123&userId=u", 403, "not allowed")
        val text = JellyfinLog.text("header")
        assertTrue(text, "GET /Audio/1/universal → 403: not allowed" in text)
        assertFalse("abc123" in text)
    }
}
