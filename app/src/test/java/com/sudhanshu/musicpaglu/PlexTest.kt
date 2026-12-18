package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.hasYouTubeId
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.plex.PlexConfig
import com.sudhanshu.musicpaglu.data.plex.PlexConnection
import com.sudhanshu.musicpaglu.data.plex.PlexJson
import com.sudhanshu.musicpaglu.data.plex.PlexLink
import com.sudhanshu.musicpaglu.data.plex.PlexMatchScan
import com.sudhanshu.musicpaglu.data.plex.PlexTrack
import com.sudhanshu.musicpaglu.playback.PlexDataSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlexTest {

    private val server = "0123456789abcdef0123456789abcdef01234567"

    // ── Ids and addresses ──

    @Test
    fun songIdIsNeverAYouTubeId() {
        val id = PlexConfig.idFor(server, "4711")
        assertEquals("plex:$server:4711", id)
        assertTrue(PlexConfig.isPlexId(id))
        assertFalse(Song(videoId = id, title = "t", artist = "a", thumbnailUrl = null).hasYouTubeId())
        assertEquals("4711", PlexConfig.ratingKeyOf(id))
        assertNull(PlexConfig.ratingKeyOf("dQw4w9WgXcQ"))
    }

    @Test
    fun playAddressRoundTrips() {
        val uri = PlexConfig.uriFor(server, "4711")
        assertEquals("plex://$server/4711", uri)
        assertEquals(server to "4711", PlexConfig.parseUri(uri))
        assertNull(PlexConfig.parseUri("smb://nas/Music/a.mp3"))
        assertNull(PlexConfig.parseUri("plex://$server/"))
        assertNull(PlexConfig.parseUri("plex://$server/a/b"))
    }

    @Test
    fun coverAddressHasNoTokenAndRoundTrips() {
        val art = PlexConfig.artUrl(server, "/library/metadata/120/thumb/1600000000")!!
        assertEquals("plexart://$server/library/metadata/120/thumb/1600000000", art)
        assertFalse("token" in art.lowercase())
        assertEquals(server to "/library/metadata/120/thumb/1600000000", PlexConfig.parseArtUrl(art))
        assertNull(PlexConfig.artUrl(server, null))
        assertNull(PlexConfig.artUrl(server, "relative/path"))
        assertEquals(
            "/photo/:/transcode?width=600&height=600&minSize=1&upscale=1&url=%2Flibrary%2Fmetadata%2F1%2Fthumb",
            PlexConfig.transcodePath("/library/metadata/1/thumb", 600),
        )
    }

    @Test
    fun coverSizeFollowsTheDrawnSizeAndTheCacheKeyHasNoTokenOrHost() {
        assertEquals(160, com.sudhanshu.musicpaglu.data.plex.PlexArt.sizeFor(140))
        assertEquals(360, com.sudhanshu.musicpaglu.data.plex.PlexArt.sizeFor(300))
        assertEquals(1200, com.sudhanshu.musicpaglu.data.plex.PlexArt.sizeFor(1080))
        assertEquals(1600, com.sudhanshu.musicpaglu.data.plex.PlexArt.sizeFor(2400))
        assertEquals(720, com.sudhanshu.musicpaglu.data.plex.PlexArt.sizeFor(null))
        val art = PlexConfig.artUrl(server, "/library/metadata/120/thumb/1")!!
        val key = com.sudhanshu.musicpaglu.data.plex.PlexArt.cacheKey(art, 160)
        assertEquals("plexart://$server/library/metadata/120/thumb/1#160", key)
        assertFalse("plex.direct" in key || "token" in key.lowercase() || "http" in key)
    }
    @Test
    fun signInPageCarriesClientAndCode() {
        val url = PlexConfig.authUrl("client-1", "abc123")
        assertEquals(
            "https://app.plex.tv/auth#?clientID=client-1&code=abc123&context%5Bdevice%5D%5Bproduct%5D=Dial",
            url,
        )
    }

    @Test
    fun playlistPageIds() {
        val page = PlexConfig.playlistPageId("500")
        assertEquals("local:plexlist:500", page)
        assertEquals("500", PlexConfig.playlistKeyOf(page))
        assertNull(PlexConfig.playlistKeyOf(PlexConfig.BROWSE_ID))
    }

    @Test
    fun runTimes() {
        assertEquals("3:35", PlexConfig.durationText(215_000))
        assertEquals("1:02:03", PlexConfig.durationText(3_723_000))
        assertNull(PlexConfig.durationText(0))
        assertNull(PlexConfig.durationText(null))
    }

    // ── Sign-in ──

    @Test
    fun readsAPinBeforeAndAfterSignIn() {
        val waiting = PlexJson.parsePin(
            """{"id":123456,"code":"abcd1234","product":"Dial","trusted":false,"expiresIn":1800,"authToken":null}""",
        )
        assertEquals(123456L, waiting.id)
        assertEquals("abcd1234", waiting.code)
        assertNull(waiting.authToken)
        assertEquals(1800L, waiting.expiresInSeconds)

        val done = PlexJson.parsePin("""{"id":123456,"code":"abcd1234","authToken":"secret-token"}""")
        assertEquals("secret-token", done.authToken)
    }

    @Test
    fun readsServersAndLeavesOutPlayers() {
        val servers = PlexJson.parseResources(RESOURCES)
        assertEquals(1, servers.size)
        val home = servers.single()
        assertEquals("srv1", home.id)
        assertEquals("Home", home.name)
        assertEquals("server-token", home.accessToken)
        assertTrue(home.owned)
        assertEquals(4, home.connections.size)
        // The token never shows in a log line by way of toString.
        assertFalse("server-token" in home.toString())
    }

    @Test
    fun triesLocalThenRemoteThenRelayAndHttpsOnly() {
        val order = PlexJson.connectionOrder(PlexJson.parseResources(RESOURCES).single().connections).map { it.uri }
        assertEquals(
            listOf(
                "https://192-168-1-2.abc.plex.direct:32400",
                "https://1-2-3-4.abc.plex.direct:32400",
                "https://relay.abc.plex.direct:8443",
            ),
            order,
        )
    }

    @Test
    fun keepsTheFirstAddressThatAnswers() {
        val connections = PlexJson.parseResources(RESOURCES).single().connections
        val asked = mutableListOf<String>()
        val picked = PlexLink.firstWorking(connections) { uri ->
            asked += uri
            !uri.contains("192-168")
        }
        assertEquals("https://1-2-3-4.abc.plex.direct:32400", picked)
        assertEquals(2, asked.size)
        assertNull(PlexLink.firstWorking(connections) { error("down") })
    }

    @Test
    fun readsMusicLibrariesOnly() {
        val sections = PlexJson.parseSections(
            """{"MediaContainer":{"size":3,"Directory":[
                {"key":"1","type":"movie","title":"Films"},
                {"key":"3","type":"artist","title":"Music"},
                {"key":7,"type":"artist","title":"Live"}]}}""",
        )
        assertEquals(listOf("3" to "Music", "7" to "Live"), sections.map { it.key to it.title })
        assertEquals("machine-1", PlexJson.parseIdentity("""{"MediaContainer":{"size":0,"machineIdentifier":"machine-1"}}"""))
    }

    // ── Library ──

    @Test
    fun readsTracks() {
        val page = PlexJson.parseTracks(TRACKS)
        assertEquals(20000, page.totalSize)
        assertEquals(2, page.items.size)
        val first = page.items[0]
        assertEquals("123", first.ratingKey)
        assertEquals("Song A", first.title)
        // The track's own artist when it differs from the album's.
        assertEquals("Guest", first.artist)
        assertEquals("Band", first.albumArtist)
        assertEquals("Album", first.album)
        assertEquals(215_000L, first.durationMs)
        assertEquals("/library/metadata/120/thumb/1", first.thumb)
        assertEquals(3, first.index)
        assertEquals(1_600_000_000L, first.addedAt)
        assertEquals("/library/parts/9/1600000000/file.flac", first.partKey)
        val second = page.items[1]
        assertEquals("124", second.ratingKey)
        assertEquals("Band", second.artist)
        assertNull(second.partKey)
    }

    @Test
    fun trackBecomesASongWithNoTokenAnywhere() {
        val track = PlexJson.parseTracks(TRACKS).items.first()
        val song = PlexJson.songOf(track, server)
        assertEquals("plex:$server:123", song.videoId)
        assertEquals("plex://$server/123", song.localUri)
        assertEquals("plexart://$server/library/metadata/120/thumb/1", song.thumbnailUrl)
        assertEquals("3:35", song.durationText)
        assertEquals("Album", song.albumName)
        assertEquals(PlexConfig.BROWSE_ID, song.playbackSourceId)
        assertEquals(3, song.trackNumber)
        listOfNotNull(song.videoId, song.localUri, song.thumbnailUrl).forEach {
            assertFalse("token" in it.lowercase())
        }
    }

    @Test
    fun keepsTheLibraryCompactOnDisk() {
        val track = PlexTrack("1", "T", "A", partKey = "/library/parts/1/2/f.mp3")
        val text = PlexJson.json.encodeToString(PlexTrack.serializer(), track)
        assertEquals("""{"k":"1","t":"T","a":"A","p":"/library/parts/1/2/f.mp3"}""", text)
        assertEquals(track, PlexJson.json.decodeFromString(PlexTrack.serializer(), text))
    }

    @Test
    fun readsAudioPlaylists() {
        val page = PlexJson.parsePlaylists(
            """{"MediaContainer":{"size":2,"Metadata":[
                {"ratingKey":"500","title":"Faves","playlistType":"audio","leafCount":42,"composite":"/playlists/500/composite/1"},
                {"ratingKey":"501","title":"Clips","playlistType":"video","leafCount":3}]}}""",
        )
        assertEquals(1, page.items.size)
        assertEquals("500", page.items[0].ratingKey)
        assertEquals(42, page.items[0].count)
        assertEquals("/playlists/500/composite/1", page.items[0].thumb)
    }

    // ── Playback ──

    @Test
    fun streamAddressIsConnectionPlusPart() {
        assertEquals(
            "https://1-2-3-4.abc.plex.direct:32400/library/parts/9/1600000000/file.flac",
            PlexDataSource.streamUrl("https://1-2-3-4.abc.plex.direct:32400/", "/library/parts/9/1600000000/file.flac"),
        )
    }

    // ── Match scan ──

    @Test
    fun scanSkipsMatchedAndListedSongs() {
        val songs = (1..5).map { PlexJson.songOf(PlexTrack("$it", "Song $it", "Artist"), server) }
        val linked = setOf(songs[0].localUri!!)
        val listed = setOf(songs[1].localUri!!)
        val toCheck = PlexMatchScan.toCheck(songs, linked, listed)
        assertEquals(listOf("3", "4", "5"), toCheck.map { PlexConfig.parseUri(it.localUri!!)!!.second })
        // Resumed with everything done: nothing to look up.
        assertTrue(PlexMatchScan.toCheck(songs, songs.mapNotNull { it.localUri }.toSet(), emptySet()).isEmpty())
    }

    @Test
    fun rescanLooksUpOnlyTheNoMatchList() {
        val songs = (1..5).map { PlexJson.songOf(PlexTrack("r$it", "Song $it", "Artist"), server) }
        val listed = setOf(songs[1].localUri!!, songs[2].localUri!!, songs[3].localUri!!)
        // Matched by hand since it was listed: not looked up again.
        val linked = setOf(songs[3].localUri!!)
        val again = PlexMatchScan.toRescan(songs, linked, listed)
        assertEquals(listOf("r2", "r3"), again.map { PlexConfig.parseUri(it.localUri!!)!!.second })
    }
    @Test
    fun noMatchListEntryRebuildsTheSongItsKeyIsFor() {
        val song = PlexJson.songOf(PlexJson.parseTracks(TRACKS).items.first(), server)
        val entry = com.sudhanshu.musicpaglu.data.plex.LibraryMatchScan.Entry.of(song.localUri!!, song)
        val text = PlexJson.json.encodeToString(com.sudhanshu.musicpaglu.data.plex.LibraryMatchScan.Entry.serializer(), entry)
        val back = PlexJson.json.decodeFromString(com.sudhanshu.musicpaglu.data.plex.LibraryMatchScan.Entry.serializer(), text).song()
        assertEquals(song.videoId, back.videoId)
        assertEquals(song.localUri, back.localUri)
        assertEquals(song.title, back.title)
        assertEquals(song.artist, back.artist)
        assertEquals(song.durationText, back.durationText)
        assertEquals(com.sudhanshu.musicpaglu.data.LocalLinks.keyOf(song), com.sudhanshu.musicpaglu.data.LocalLinks.keyOf(back))
    }

    private companion object {
        val RESOURCES = """
            [
              {"name":"Phone","provides":"player","clientIdentifier":"p1","accessToken":"t","connections":[]},
              {"name":"Home","product":"Plex Media Server","provides":"server","clientIdentifier":"srv1",
               "accessToken":"server-token","owned":true,
               "connections":[
                 {"protocol":"https","uri":"https://relay.abc.plex.direct:8443","local":false,"relay":true},
                 {"protocol":"https","uri":"https://1-2-3-4.abc.plex.direct:32400","local":false,"relay":false},
                 {"protocol":"http","uri":"http://192.168.1.2:32400","local":true,"relay":false},
                 {"protocol":"https","uri":"https://192-168-1-2.abc.plex.direct:32400/","local":true,"relay":false}
               ]}
            ]
        """.trimIndent()

        val TRACKS = """
            {"MediaContainer":{"size":2,"totalSize":20000,"offset":0,"Metadata":[
              {"ratingKey":"123","key":"/library/metadata/123","type":"track","title":"Song A",
               "grandparentTitle":"Band","originalTitle":"Guest","parentTitle":"Album","index":3,
               "thumb":"/library/metadata/123/thumb/1","parentThumb":"/library/metadata/120/thumb/1",
               "duration":215000,"addedAt":1600000000,
               "Media":[{"duration":215000,"audioCodec":"flac","Part":[{"key":"/library/parts/9/1600000000/file.flac"}]}]},
              {"ratingKey":124,"type":"track","title":"Song B","grandparentTitle":"Band","parentTitle":"Album"}
            ]}}
        """.trimIndent()
    }
}
