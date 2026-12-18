package com.sudhanshu.musicpaglu.data.monochrome

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MonochromeDataTest {

    private val searchAnswer = """
        {"tracks":[
          {"id":"153399480845078528","trackId":"153399480845078528","title":"Never Gonna Give You Up",
           "artistIds":["153399498104639488"],"artistNames":["Rick Astley"],"releaseId":"153399457407307776",
           "artwork":"https://tracks.monochrome.st/proxy/mi/153399457407307776-1A01.jpg","explicit":false,
           "playable":true,"duration":213573,"isrc":"GBARL9300135","recordingId":"154351121719103488"},
          {"trackId":"9","title":"Gone","artistNames":["X"],"playable":false,"duration":1000},
          {"trackId":"10","title":"","artistNames":["Y"]}
        ],"releases":[]}
    """.trimIndent()

    private val row get() = MonochromeData.searchRows(searchAnswer).single()

    /** An account with a liked track, an album, a stray top-level key and one playlist. */
    private val account = """
        {"appUserId":"u1","profile":{"username":"s"},
         "library":{
           "tracks":{"111":{"id":"111","title":"Old","addedAt":1,"artists":[{"id":"a","name":"Old Artist"}]}},
           "albums":{"al1":{"id":"al1","title":"An album"}},
           "artists":{},"playlists":{},"mixes":{},
           "somethingNew":{"k":"v"}
         },
         "history":[],
         "userPlaylists":{"p1":{"id":"p1","name":"Mine","tracks":[{"id":"111","title":"Old"}],"numberOfTracks":1}},
         "userFolders":{}}
    """.trimIndent()

    @Test
    fun searchRows_readsPlayableRowsOnly() {
        val rows = MonochromeData.searchRows(searchAnswer)
        assertEquals(1, rows.size)
        val r = rows.single()
        assertEquals("153399480845078528", r.id)
        assertEquals("Rick Astley", r.artist)
        assertEquals(214, r.durationSec)
        assertEquals("GBARL9300135", r.isrc)
        assertEquals("153399457407307776", r.releaseId)
    }

    @Test
    fun searchRows_unreadableIsEmpty() {
        assertTrue(MonochromeData.searchRows("<html>").isEmpty())
        assertTrue(MonochromeData.searchRows("{}").isEmpty())
    }

    @Test
    fun minifiedTrack_hasTheWebAppShape() {
        val track = MonochromeData.minifiedTrack(row, addedAt = 42L)
        val expectedKeys = setOf(
            "id", "addedAt", "title", "duration", "explicit", "artist", "artists", "album", "copyright", "isrc",
            "trackNumber", "streamStartDate", "version", "mixes", "isPodcast", "enclosureUrl", "enclosureType",
            "enclosureLength",
        )
        assertEquals(expectedKeys, track.keys)
        assertEquals("153399480845078528", track["id"]!!.jsonPrimitive.content)
        assertEquals(42L, track["addedAt"]!!.jsonPrimitive.long)
        assertEquals(214, track["duration"]!!.jsonPrimitive.int)
        assertEquals("Rick Astley", track["artist"]!!.jsonObject["name"]!!.jsonPrimitive.content)
        assertEquals("tracks", track["artist"]!!.jsonObject["provider"]!!.jsonPrimitive.content)
        val artist = track["artists"]!!.jsonArray.single().jsonObject
        assertEquals(setOf("id", "name"), artist.keys)
        val album = track["album"]!!.jsonObject
        assertEquals(setOf("id", "title", "cover", "releaseDate", "vibrantColor", "artist", "numberOfTracks"), album.keys)
        assertEquals("153399457407307776", album["id"]!!.jsonPrimitive.content)
        assertTrue(album["cover"]!!.jsonPrimitive.content.startsWith("https://"))
        assertEquals(JsonNull, album["title"])
    }

    @Test
    fun parseSnapshot_readsFieldsAndStringFields() {
        val snapshot = MonochromeData.parseSnapshot(account)
        assertEquals(setOf("111"), snapshot.trackIds)
        assertEquals(setOf("p1"), snapshot.userPlaylists.keys)

        // Older records keep a field as a JSON string.
        val stringy = """{"library":"{\"tracks\":{\"5\":{\"id\":\"5\"}}}","userPlaylists":null}"""
        val parsed = MonochromeData.parseSnapshot(stringy)
        assertEquals(setOf("5"), parsed.trackIds)
        assertTrue(parsed.userPlaylists.isEmpty())
    }

    @Test
    fun parseSnapshot_refusesWhatItCannotRead() {
        assertThrows(MonochromeData.UnreadableAnswer::class.java) { MonochromeData.parseSnapshot("error code: 523") }
        assertThrows(MonochromeData.UnreadableAnswer::class.java) {
            MonochromeData.parseSnapshot("""{"library":"{not json"}""")
        }
        assertThrows(MonochromeData.UnreadableAnswer::class.java) {
            MonochromeData.parseSnapshot("""{"library":[1,2]}""")
        }
    }

    @Test
    fun addTracks_addsAndKeepsEverythingElse() {
        val before = MonochromeData.parseSnapshot(account).library
        val after = MonochromeData.addTracks(before, listOf(MonochromeData.minifiedTrack(row, 7L)))
        assertEquals(setOf("111", row.id), MonochromeData.trackIdsOf(after))
        assertEquals(before["albums"], after["albums"])
        assertEquals(before["somethingNew"], after["somethingNew"])
        assertEquals(before.keys, after.keys)
        assertTrue(MonochromeData.lostKeys(before, after).isEmpty())
    }

    @Test
    fun addTracks_keepsATrackThatIsAlreadyThere() {
        val before = MonochromeData.parseSnapshot(account).library
        val again = JsonObject(mapOf("id" to JsonPrimitive("111"), "title" to JsonPrimitive("Replaced")))
        val after = MonochromeData.addTracks(before, listOf(again))
        assertSame(before, after)
        assertEquals("Old", MonochromeData.trackOf(after, "111")!!["title"]!!.jsonPrimitive.content)
    }

    @Test
    fun addTracks_toALibraryWithNoTracks() {
        val after = MonochromeData.addTracks(JsonObject(emptyMap()), listOf(MonochromeData.minifiedTrack(row, 1L)))
        assertEquals(setOf(row.id), MonochromeData.trackIdsOf(after))
    }

    @Test
    fun removeTrack_removesOnlyThatTrack() {
        val start = MonochromeData.addTracks(
            MonochromeData.parseSnapshot(account).library,
            listOf(MonochromeData.minifiedTrack(row, 1L)),
        )
        val after = MonochromeData.removeTrack(start, "111")
        assertEquals(setOf(row.id), MonochromeData.trackIdsOf(after))
        assertEquals(start["albums"], after["albums"])
        assertEquals(listOf("tracks.111"), MonochromeData.lostKeys(start, after))
        assertTrue(MonochromeData.lostKeys(start, after, allowed = setOf("tracks.111")).isEmpty())
        // Not there: unchanged.
        assertSame(after, MonochromeData.removeTrack(after, "nope"))
    }

    @Test
    fun addPlaylist_addsByNewIdAndNeverReplaces() {
        val before = MonochromeData.parseSnapshot(account).userPlaylists
        val tracks = listOf(MonochromeData.minifiedTrack(row, 1L))
        val fresh = MonochromeData.userPlaylist("p2", "From YouTube", tracks, now = 5L)
        val after = MonochromeData.addPlaylist(before, fresh)
        assertEquals(setOf("p1", "p2"), after.keys)
        assertEquals(before["p1"], after["p1"])
        assertTrue(MonochromeData.lostKeys(before, after).isEmpty())
        val clash = MonochromeData.userPlaylist("p1", "Clash", tracks, now = 5L)
        assertSame(before, MonochromeData.addPlaylist(before, clash))
    }

    @Test
    fun userPlaylist_hasTheSyncUserPlaylistShape() {
        val playlist = MonochromeData.userPlaylist("id", "Name", listOf(MonochromeData.minifiedTrack(row, 1L)), now = 9L)
        assertEquals(
            setOf("id", "name", "cover", "tracks", "createdAt", "updatedAt", "numberOfTracks", "images", "isPublic"),
            playlist.keys,
        )
        assertEquals(1, playlist["numberOfTracks"]!!.jsonPrimitive.int)
        assertEquals(1, (playlist["images"] as JsonArray).size)
    }

    @Test
    fun addTracksToPlaylist_addsOnlyMissing() {
        val before = MonochromeData.parseSnapshot(account).userPlaylists
        val old = JsonObject(mapOf("id" to JsonPrimitive("111")))
        val new = MonochromeData.minifiedTrack(row, 1L)
        val after = MonochromeData.addTracksToPlaylist(before, "p1", listOf(old, new, new), now = 99L)
        val playlist = after["p1"]!!.jsonObject
        val ids = playlist["tracks"]!!.jsonArray.map { it.jsonObject["id"]!!.jsonPrimitive.content }
        assertEquals(listOf("111", row.id), ids)
        assertEquals(2, playlist["numberOfTracks"]!!.jsonPrimitive.int)
        assertEquals(99L, playlist["updatedAt"]!!.jsonPrimitive.long)
        assertEquals("Mine", playlist["name"]!!.jsonPrimitive.content)
        // Nothing new, or no such playlist: unchanged.
        assertSame(after, MonochromeData.addTracksToPlaylist(after, "p1", listOf(new), now = 100L))
        assertSame(after, MonochromeData.addTracksToPlaylist(after, "missing", listOf(new), now = 100L))
    }

    @Test
    fun lostKeys_findsDroppedFieldsAndItems() {
        val before = MonochromeData.parseSnapshot(account).library
        val withoutAlbums = JsonObject(before - "albums")
        assertEquals(listOf("albums"), MonochromeData.lostKeys(before, withoutAlbums))
        val emptied = JsonObject(before + ("tracks" to JsonObject(emptyMap())))
        assertEquals(listOf("tracks.111"), MonochromeData.lostKeys(before, emptied))
    }

    @Test
    fun looksSafe_refusesAnEmptyLibraryAfterAFullOne() {
        val empty = MonochromeData.parseSnapshot("""{"library":{}}""")
        assertFalse(MonochromeData.looksSafe(empty, lastGoodTrackCount = 3))
        assertTrue(MonochromeData.looksSafe(empty, lastGoodTrackCount = 0))
        assertTrue(MonochromeData.looksSafe(MonochromeData.parseSnapshot(account), lastGoodTrackCount = 3))
    }

    @Test
    fun patchBody_setsOnlyThatField() {
        val library = MonochromeData.parseSnapshot(account).library
        val body = MonochromeData.json.parseToJsonElement(MonochromeData.patchBody("library", library)).jsonObject
        assertEquals(setOf("library"), body.keys)
        assertEquals(library, body["library"])
    }

    @Test
    fun storedTrack_readsTitleAndArtists() {
        val stored = MonochromeData.storedTrack("1", MonochromeData.minifiedTrack(row, 1L))!!
        assertEquals("Never Gonna Give You Up", stored.title)
        assertEquals("Rick Astley", stored.artist)
        assertEquals(214, stored.durationSec)
        val bare = JsonObject(mapOf("title" to JsonPrimitive("T"), "artist" to JsonObject(mapOf("name" to JsonPrimitive("A")))))
        assertEquals("A", MonochromeData.storedTrack("2", bare)!!.artist)
        assertNull(MonochromeData.storedTrack("3", JsonObject(emptyMap())))
    }

    @Test
    fun diff_namesAddedAndRemoved() {
        val diff = MonochromeData.diff(setOf("a", "b"), setOf("b", "c"))
        assertEquals(listOf("c"), diff.added)
        assertEquals(listOf("a"), diff.removed)
    }

    @Test
    fun echoKey_ignoresDecorationAndFeatures() {
        assertEquals(
            MonochromeSync.echoKey("Song (Remastered 2011)", "Artist feat. Other"),
            MonochromeSync.echoKey("song - Remastered", "Artist, Other"),
        )
    }
}
