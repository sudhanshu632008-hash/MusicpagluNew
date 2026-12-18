package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.playlistsync.LibraryFinder
import com.sudhanshu.musicpaglu.data.playlistsync.syncSides
import com.sudhanshu.musicpaglu.data.playlistsync.withMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistSyncSidesTest {
    private fun song(id: String, title: String = id, artist: String = "") =
        Song(videoId = id, title = title, artist = artist, thumbnailUrl = null)

    private fun List<Song>.ids() = map { it.videoId }

    @Test
    fun `songs are sorted by whether the sync matched them`() {
        val sides = syncSides(
            tracks = mapOf("v1" to "s1"),
            youTube = listOf(song("v1"), song("own")),
            remote = listOf(song("s1"), song("s2"), song("s2")),
        )
        assertEquals(listOf("v1"), sides.synced.ids())
        assertEquals(listOf("s2"), sides.notOnYouTube.ids())
        assertEquals(listOf("own"), sides.notOnCopy.ids())
    }

    @Test
    fun `a match YouTube Music does not list yet is shown as the copy has it`() {
        val sides = syncSides(mapOf("v1" to "s1", "v2" to "s2"), listOf(song("v1")), listOf(song("s1"), song("s2")))
        assertEquals(listOf("v1", "s2"), sides.synced.ids())
        assertEquals(emptyList<String>(), sides.notOnYouTube.ids())
    }

    @Test
    fun `a copy that was not read still shows the songs without a match`() {
        val sides = syncSides(mapOf("v1" to "p1"), listOf(song("v1"), song("v2")), emptyList())
        assertEquals(listOf("v1"), sides.synced.ids())
        assertEquals(listOf("v2"), sides.notOnCopy.ids())
    }

    @Test
    fun `a match never takes a song that is tied to another`() {
        val tracks = mapOf("v1" to "s1")
        assertEquals(tracks, withMatch(tracks, "v1", "s1"))
        assertEquals(tracks + ("v2" to "s2"), withMatch(tracks, "v2", "s2"))
        assertNull(withMatch(tracks, "v1", "s2"))
        assertNull(withMatch(tracks, "v2", "s1"))
    }

    @Test
    fun `a library search needs every word in the title or artist`() {
        val library = LibraryFinder(listOf(song("a", "Blue Monday", "New Order"), song("b", "Blue Sky", "Other")))
        assertEquals(listOf("a"), library.search("blue order", 10).ids())
        assertEquals(listOf("a", "b"), library.search("Blue", 10).ids())
        assertEquals(emptyList<String>(), library.search("  ", 10).ids())
    }
}
