package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistCopy
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistLink
import com.sudhanshu.musicpaglu.data.playlistsync.RemoteEntry
import com.sudhanshu.musicpaglu.data.playlistsync.SyncService
import com.sudhanshu.musicpaglu.data.playlistsync.entriesToRemove
import com.sudhanshu.musicpaglu.data.playlistsync.idsToAdd
import com.sudhanshu.musicpaglu.data.playlistsync.linkTouching
import com.sudhanshu.musicpaglu.data.playlistsync.movesBetween
import com.sudhanshu.musicpaglu.data.playlistsync.reordered
import com.sudhanshu.musicpaglu.data.playlistsync.withCopy
import com.sudhanshu.musicpaglu.data.playlistsync.withoutCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PlaylistSyncModelTest {
    private fun rows(vararg tracks: String) = tracks.map { RemoteEntry("e-$it", it) }

    @Test
    fun `only songs the copy does not hold are added`() {
        assertEquals(listOf("b", "c"), idsToAdd(listOf("a", "b", "c", "b"), listOf("a", "z")))
    }

    @Test
    fun `a removal takes out only the matched song`() {
        val entries = rows("a", "b", "own")
        val tracks = mapOf("v1" to "a", "v2" to "b")
        assertEquals(rows("b"), entriesToRemove(entries, tracks, listOf("v2")))
    }

    @Test
    fun `a video the sync never matched removes nothing`() {
        assertTrue(entriesToRemove(rows("a", "own"), mapOf("v1" to "a"), listOf("v9")).isEmpty())
    }

    @Test
    fun `a song another video still stands for stays`() {
        val tracks = mapOf("v1" to "a", "v2" to "a")
        assertTrue(entriesToRemove(rows("a"), tracks, listOf("v1")).isEmpty())
        assertEquals(rows("a"), entriesToRemove(rows("a"), tracks, listOf("v1", "v2")))
    }

    @Test
    fun `a new order moves matched songs and leaves the rest in place`() {
        val entries = rows("a", "own", "b", "c")
        val tracks = mapOf("v1" to "a", "v2" to "b", "v3" to "c")
        assertEquals(rows("c", "own", "a", "b"), reordered(entries, tracks, listOf("v3", "v1", "v2")))
    }

    private fun apply(start: List<RemoteEntry>, wanted: List<RemoteEntry>): List<RemoteEntry> {
        val list = start.toMutableList()
        movesBetween(start, wanted).forEach { move ->
            list.remove(move.entry)
            list.add(move.after?.let { list.indexOf(it) + 1 } ?: 0, move.entry)
        }
        return list
    }

    @Test
    fun `one song dragged to the end is one move`() {
        val start = rows("a", "b", "c", "d")
        val wanted = rows("b", "c", "d", "a")
        assertEquals(1, movesBetween(start, wanted).size)
        assertEquals(wanted, apply(start, wanted))
    }

    @Test
    fun `moves reach any order`() {
        val random = Random(7)
        val start = rows(*Array(12) { "s$it" })
        repeat(200) {
            val wanted = start.shuffled(random)
            assertEquals(wanted, apply(start, wanted))
        }
        assertTrue(movesBetween(start, start).isEmpty())
    }

    @Test
    fun `a copy is added, replaced and taken away`() {
        val spotify = PlaylistCopy(SyncService.SPOTIFY, "s1")
        val plex = PlaylistCopy(SyncService.PLEX, "42")
        var links = emptyList<PlaylistLink>().withCopy("VLPL1", "Mix", spotify).withCopy("PL1", "Mix", plex)
        assertEquals(listOf(spotify, plex), links.single().copies)
        links = links.withCopy("PL1", "Mix", spotify.copy(playlistId = "s2"))
        assertEquals(listOf("42", "s2"), links.single().copies.map { it.playlistId })
        links = links.withoutCopy("VLPL1", SyncService.PLEX)
        assertEquals(1, links.single().copies.size)
        assertTrue(links.withoutCopy("PL1", SyncService.SPOTIFY).isEmpty())
    }

    @Test
    fun `a page is found as the original or as a copy`() {
        val links = emptyList<PlaylistLink>().withCopy("PL1", "Mix", PlaylistCopy(SyncService.SPOTIFY, "s1"))
        assertNotNull(links.linkTouching("VLPL1"))
        assertNotNull(links.linkTouching("spotify:playlist:s1"))
        assertNull(links.linkTouching("spotify:playlist:other"))
        assertNull(links.linkTouching("local:plexlist:s1"))
    }
}
