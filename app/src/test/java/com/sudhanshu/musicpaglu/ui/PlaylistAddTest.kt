package com.sudhanshu.musicpaglu.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** An add to playlists: when it counts as done, and which line its notice says. */
class PlaylistAddTest {
    @Test
    fun anAddAnsweredAsDoneButNotInThePlaylistIsAFailure() {
        // YouTube named the rows it made: done.
        assertTrue(addLanded(listOf("a"), mapOf("a" to "set1"), after = emptySet()))
        // It named none, and a fresh reading shows one of them: done.
        assertTrue(addLanded(listOf("a", "b"), emptyMap(), after = setOf("x", "b")))
        // It named none, and the playlist does not have them: not done.
        assertFalse(addLanded(listOf("a", "b"), emptyMap(), after = setOf("x")))
        // No fresh reading to be had: not called a failure on no evidence.
        assertTrue(addLanded(listOf("a"), emptyMap(), after = null))
    }

    @Test
    fun aPlaylistThatRefusedIsNamedWhateverElseWentIn() {
        assertEquals(PlaylistAddNotice.FAILED, playlistAddNotice(2, 0, listOf("Random music")))
        assertEquals(PlaylistAddNotice.FAILED, playlistAddNotice(0, 1, listOf("Random music")))
        assertEquals(PlaylistAddNotice.ADDED_MANY, playlistAddNotice(2, 0, emptyList()))
        assertEquals(PlaylistAddNotice.ADDED_ONE, playlistAddNotice(1, 3, emptyList()))
        assertEquals(PlaylistAddNotice.ALREADY_THERE, playlistAddNotice(0, 1, emptyList()))
        assertEquals(PlaylistAddNotice.NOTHING, playlistAddNotice(0, 0, emptyList()))
    }

    @Test
    fun removingAnEntryKeepsTheSameSongsOtherRow() {
        fun song(id: String, entry: String) = com.sudhanshu.musicpaglu.data.model.Song(
            videoId = id, title = id, artist = "", thumbnailUrl = null, setVideoId = entry,
        )
        val list = listOf(song("a", "e1"), song("b", "e2"), song("a", "e3"))
        assertEquals(listOf("e2", "e3"), withoutEntry(list, "e1").map { it.setVideoId })
    }

    @Test
    fun undoPutsTheSongBackBeforeTheEntryThatFollowedItAndInItsOldRow() {
        fun song(id: String, entry: String) = com.sudhanshu.musicpaglu.data.model.Song(
            videoId = id, title = id, artist = "", thumbnailUrl = null, setVideoId = entry,
        )
        val list = listOf(song("a", "e1"), song("b", "e2"), song("c", "e3"))
        // On YouTube: back before the entry after it; none after the last, so the end.
        assertEquals("e3", removedSuccessor(list, "e2"))
        assertEquals(null, removedSuccessor(list, "e3"))
        // On the page: in its old row at once, never twice.
        val without = withoutEntry(list, "e2")
        assertEquals(listOf("e1", "e2", "e3"), withEntryBack(without, list[1], 1).map { it.setVideoId })
        assertEquals(listOf("e1", "e2", "e3"), withEntryBack(list, list[1], 1).map { it.setVideoId })
        // Its old place gone (the list shorter now): at the end.
        assertEquals(listOf("e1", "e2"), withEntryBack(listOf(list[0]), list[1], 5).map { it.setVideoId })
    }
}
