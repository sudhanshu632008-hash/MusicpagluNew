package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistChange
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistCopy
import com.sudhanshu.musicpaglu.data.playlistsync.RemoteEntry
import com.sudhanshu.musicpaglu.data.playlistsync.SyncService
import com.sudhanshu.musicpaglu.data.playlistsync.SyncSong
import com.sudhanshu.musicpaglu.data.playlistsync.SyncTarget
import com.sudhanshu.musicpaglu.data.playlistsync.applyChange
import com.sudhanshu.musicpaglu.data.playlistsync.jellyfinCreateBody
import com.sudhanshu.musicpaglu.data.playlistsync.jellyfinCreatedId
import com.sudhanshu.musicpaglu.data.playlistsync.parseJellyfinEntries
import com.sudhanshu.musicpaglu.data.playlistsync.parsePlexEntries
import com.sudhanshu.musicpaglu.data.playlistsync.plexAddPath
import com.sudhanshu.musicpaglu.data.playlistsync.plexCreatedKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PlaylistSyncChangeTest {

    /** A service whose one playlist is a list in memory; it has every song except those titled "missing". */
    private class Fake(vararg start: String) : SyncTarget {
        val songs = start.toMutableList()
        var writes = 0
        override val service = SyncService.SPOTIFY
        override val connected = true
        override suspend fun playlistNamed(name: String): String? = null
        override suspend fun find(song: SyncSong) = "t-${song.videoId}".takeUnless { song.title == "missing" }
        override suspend fun create(name: String, trackIds: List<String>) = "p"
        override suspend fun entries(playlistId: String) = songs.map { RemoteEntry("e-$it", it) }
        override suspend fun add(playlistId: String, trackIds: List<String>) {
            writes++
            songs += trackIds
        }
        override suspend fun remove(playlistId: String, entries: List<RemoteEntry>) {
            writes++
            songs.removeAll(entries.map { it.trackId }.toSet())
        }
        override suspend fun reorder(playlistId: String, current: List<RemoteEntry>, wanted: List<RemoteEntry>) {
            writes++
            songs.clear()
            songs += wanted.map { it.trackId }
        }
        override suspend fun delete(playlistId: String) {
            writes++
            songs.clear()
        }
    }

    private val copy = PlaylistCopy(SyncService.SPOTIFY, "p", tracks = mapOf("a" to "t-a", "b" to "t-b"))
    private fun song(id: String, title: String = id) = SyncSong(id, title, "artist")
    private fun change(
        added: List<SyncSong> = emptyList(),
        removed: List<String> = emptyList(),
        order: List<String> = emptyList(),
    ) = PlaylistChange("PL1", SyncService.SPOTIFY, added, removed, order)

    @Test
    fun `added songs are found and put at the end`() = runBlocking {
        val there = Fake("t-a", "t-b")
        val after = applyChange(there, copy, change(added = listOf(song("c"), song("d", "missing"))))
        assertEquals(listOf("t-a", "t-b", "t-c"), there.songs)
        assertEquals(mapOf("a" to "t-a", "b" to "t-b", "c" to "t-c"), after.tracks)
    }

    @Test
    fun `a removal leaves songs added on the other service alone`() = runBlocking {
        val there = Fake("t-a", "theirs", "t-b")
        val after = applyChange(there, copy, change(removed = listOf("a")))
        assertEquals(listOf("theirs", "t-b"), there.songs)
        assertEquals(mapOf("b" to "t-b"), after.tracks)
    }

    @Test
    fun `a new order is copied`() = runBlocking {
        val there = Fake("t-a", "theirs", "t-b")
        applyChange(there, copy, change(order = listOf("b", "a")))
        assertEquals(listOf("t-b", "theirs", "t-a"), there.songs)
    }

    @Test
    fun `making a change a second time writes nothing`() = runBlocking {
        val there = Fake("t-a", "t-b")
        val once = change(added = listOf(song("c")), removed = listOf("a"))
        val after = applyChange(there, copy, once)
        val writes = there.writes
        applyChange(there, after, once)
        assertEquals(writes, there.writes)
        assertEquals(listOf("t-b", "t-c"), there.songs)
    }

    @Test
    fun `Plex rows and the new playlist are read`() {
        val rows = """{"MediaContainer":{"Metadata":[{"playlistItemID":7,"ratingKey":"100"},{"ratingKey":"101"}]}}"""
        assertEquals(listOf(RemoteEntry("7", "100")), parsePlexEntries(rows))
        assertEquals("55", plexCreatedKey("""{"MediaContainer":{"Metadata":[{"ratingKey":"55"}]}}"""))
        assertEquals(
            "/playlists/55/items?uri=server%3A%2F%2Fabc%2Fcom.plexapp.plugins.library%2Flibrary%2Fmetadata%2F1%2C2",
            plexAddPath("abc", "55", listOf("1", "2")),
        )
    }

    @Test
    fun `an answer that is not a playlist is an error, not an empty one`() {
        assertThrows(IllegalArgumentException::class.java) { parsePlexEntries("<html>") }
        assertThrows(IllegalArgumentException::class.java) { parseJellyfinEntries("{}") }
    }

    @Test
    fun `Jellyfin rows, the new playlist and the request`() {
        val rows = """{"Items":[{"Id":"song1","PlaylistItemId":"row1"},{"Id":"song2"}]}"""
        assertEquals(listOf(RemoteEntry("row1", "song1")), parseJellyfinEntries(rows))
        assertEquals("new", jellyfinCreatedId("""{"Id":"new"}"""))
        assertEquals(
            """{"Name":"Mix","Ids":["a","b"],"UserId":"u","MediaType":"Audio"}""",
            jellyfinCreateBody("Mix", listOf("a", "b"), "u"),
        )
    }
}
