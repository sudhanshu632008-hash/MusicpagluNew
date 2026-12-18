package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.PlaylistDraft
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.playlistEntriesOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistDraftTest {
    private fun song(id: String, entry: String? = null, uri: String? = null) =
        Song(videoId = id, title = id, artist = "", thumbnailUrl = null, setVideoId = entry, localUri = uri)

    private fun draft(vararg ids: String) = PlaylistDraft(playlistEntriesOf(ids.map { song(it) }))

    private fun PlaylistDraft.ids() = entries.map { it.song.videoId }

    @Test
    fun `a new draft has nothing to save`() {
        val draft = draft("a", "b", "c")
        assertFalse(draft.changed)
        assertFalse(draft.reordered)
        assertTrue(draft.removed.isEmpty())
    }

    @Test
    fun `a moved row is a change of order and no removal`() {
        val draft = draft("a", "b", "c").move(2, 0)
        assertEquals(listOf("c", "a", "b"), draft.ids())
        assertTrue(draft.changed)
        assertTrue(draft.reordered)
        assertTrue(draft.removed.isEmpty())
    }

    @Test
    fun `a row moved back is no change`() {
        assertFalse(draft("a", "b", "c").move(0, 2).move(2, 0).changed)
    }

    @Test
    fun `a move outside the list does nothing`() {
        val draft = draft("a", "b")
        assertEquals(draft, draft.move(0, 5))
        assertEquals(draft, draft.move(-1, 0))
    }

    @Test
    fun `a removal is a change and leaves the order alone`() {
        val draft = draft("a", "b", "c").remove(setOf("b"))
        assertEquals(listOf("a", "c"), draft.ids())
        assertTrue(draft.changed)
        assertFalse(draft.reordered)
        assertEquals(listOf("b"), draft.removed.map { it.song.videoId })
    }

    @Test
    fun `the same song twice is two rows`() {
        val entries = playlistEntriesOf(listOf(song("a"), song("a")))
        assertEquals(2, entries.map { it.key }.toSet().size)
        val draft = PlaylistDraft(entries).remove(setOf(entries[1].key))
        assertEquals(listOf("a"), draft.ids())
    }

    @Test
    fun `a YouTube row is keyed by its own entry id`() {
        assertEquals(listOf("one", "two"), playlistEntriesOf(listOf(song("a", "one"), song("a", "two"))).map { it.key })
    }

    @Test
    fun `saved removals leave only the order to save`() {
        val left = draft("a", "b", "c").remove(setOf("b")).move(1, 0).removalsSaved()
        assertTrue(left.removed.isEmpty())
        assertTrue(left.reordered)
        assertEquals(listOf("a", "c"), left.original.map { it.song.videoId })
        assertEquals(listOf("c", "a"), left.ids())
    }

    @Test
    fun `a row the editor did not show keeps its place`() {
        val stored = listOf("a", "gone", "b", "c").map { song(it, uri = "file:$it") }
        val shown = stored.filterNot { it.videoId == "gone" }
        val draft = PlaylistDraft(playlistEntriesOf(shown)).move(2, 0)
        assertEquals(listOf("c", "gone", "a", "b"), draft.applyTo(stored).map { it.videoId })
    }

    @Test
    fun `removals apply to a list with rows the editor did not show`() {
        val stored = listOf("a", "gone", "b", "c").map { song(it, uri = "file:$it") }
        val shown = stored.filterNot { it.videoId == "gone" }
        val draft = PlaylistDraft(playlistEntriesOf(shown)).remove(setOf("file:a"))
        assertEquals(listOf("b", "gone", "c"), draft.applyTo(stored).map { it.videoId })
    }
}
