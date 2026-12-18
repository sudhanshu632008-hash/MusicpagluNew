package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.LibraryMerge
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.LIBRARY_PART_LIKED
import com.sudhanshu.musicpaglu.data.model.LIBRARY_PART_SONGS
import com.sudhanshu.musicpaglu.data.model.LibraryPage
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryMergeTest {
    private fun song(id: String, title: String = id) = Song(videoId = id, title = title, artist = "A", thumbnailUrl = null)
    private fun card(id: String, title: String = id) =
        ShelfItem(title = title, subtitle = "", thumbnailUrl = null, videoId = null, browseId = id)

    private fun page(
        liked: List<Song> = emptyList(),
        added: List<Song> = emptyList(),
        shelves: List<HomeShelf> = emptyList(),
        failed: Set<String> = emptySet(),
    ) = LibraryPage(likedSongs = liked, librarySongs = added, shelves = shelves, failedParts = failed)

    @Test
    fun `no page on screen gives the fresh page without its failed marks`() {
        val fresh = page(added = listOf(song("a")), failed = setOf("Albums"))
        val merged = LibraryMerge.merge(null, fresh)
        assertEquals(fresh.librarySongs, merged.librarySongs)
        assertTrue(merged.failedParts.isEmpty())
    }

    @Test
    fun `a read that changed nothing is the page on screen`() {
        val old = page(
            liked = listOf(song("l1")),
            shelves = listOf(HomeShelf("Albums", listOf(card("x"), card("y")))),
        )
        val fresh = page(
            liked = listOf(song("l1")),
            shelves = listOf(HomeShelf("Albums", listOf(card("x"), card("y")))),
        )
        assertSame(old, LibraryMerge.merge(old, fresh))
    }

    @Test
    fun `added and removed cards follow the fresh order and unchanged cards stay the same objects`() {
        val x = card("x")
        val y = card("y")
        val old = page(shelves = listOf(HomeShelf("Albums", listOf(x, y))))
        val fresh = page(shelves = listOf(HomeShelf("Albums", listOf(card("new"), card("x"), card("z")))))
        val merged = LibraryMerge.merge(old, fresh)
        val items = merged.shelves.single().items
        assertEquals(listOf("new", "x", "z"), items.map { it.browseId })
        assertSame(x, items[1])
    }

    @Test
    fun `a changed card is replaced`() {
        val old = page(shelves = listOf(HomeShelf("Playlists", listOf(card("p", "Old name")))))
        val fresh = page(shelves = listOf(HomeShelf("Playlists", listOf(card("p", "New name")))))
        val merged = LibraryMerge.merge(old, fresh)
        assertEquals("New name", merged.shelves.single().items.single().title)
    }

    @Test
    fun `a shelf the account no longer has is dropped`() {
        val old = page(shelves = listOf(HomeShelf("Albums", listOf(card("x"))), HomeShelf("Artists", listOf(card("a")))))
        val fresh = page(shelves = listOf(HomeShelf("Artists", listOf(card("a")))))
        assertEquals(listOf("Artists"), LibraryMerge.merge(old, fresh).shelves.map { it.title })
    }

    @Test
    fun `a shelf that failed to load keeps its old cards and its place`() {
        val old = page(
            shelves = listOf(
                HomeShelf("Playlists", listOf(card("p"))),
                HomeShelf("Albums", listOf(card("x"))),
                HomeShelf("Artists", listOf(card("a"))),
            ),
        )
        val fresh = page(
            shelves = listOf(HomeShelf("Playlists", listOf(card("p"))), HomeShelf("Artists", listOf(card("a")))),
            failed = setOf("Albums"),
        )
        val merged = LibraryMerge.merge(old, fresh)
        assertEquals(listOf("Playlists", "Albums", "Artists"), merged.shelves.map { it.title })
        assertSame(old, merged)
    }

    @Test
    fun `liked and added songs that failed to load keep the old ones`() {
        val old = page(liked = listOf(song("l")), added = listOf(song("s")))
        val fresh = page(failed = setOf(LIBRARY_PART_LIKED, LIBRARY_PART_SONGS))
        val merged = LibraryMerge.merge(old, fresh)
        assertEquals(listOf("l"), merged.likedSongs.map { it.videoId })
        assertEquals(listOf("s"), merged.librarySongs.map { it.videoId })
    }

    @Test
    fun `liked songs that loaded empty are empty`() {
        val old = page(liked = listOf(song("l")), added = listOf(song("s")))
        val merged = LibraryMerge.merge(old, page(added = listOf(song("s"))))
        assertTrue(merged.likedSongs.isEmpty())
    }

    @Test
    fun `a continuation token is taken from the fresh read`() {
        val old = page(added = listOf(song("s")))
        val merged = LibraryMerge.merge(old, LibraryPage(emptyList(), listOf(song("s")), emptyList(), likedContinuation = "next"))
        assertEquals("next", merged.likedContinuation)
    }

    @Test
    fun `songs read again keep the songs that did not change`() {
        val a = song("a")
        val old = listOf(a, song("b"))
        val merged = LibraryMerge.mergeSongs(old, listOf(song("c"), song("a"), song("b", "Renamed")))
        assertEquals(listOf("c", "a", "b"), merged.map { it.videoId })
        assertSame(a, merged[1])
        assertEquals("Renamed", merged[2].title)
    }

    @Test
    fun `songs read again that did not change are the held list`() {
        val old = listOf(song("a"), song("b"))
        assertSame(old, LibraryMerge.mergeSongs(old, listOf(song("a"), song("b"))))
        assertNotSame(old, LibraryMerge.mergeSongs(old, listOf(song("b"), song("a"))))
    }

    @Test
    fun `nothing held gives the songs read`() {
        val fresh = listOf(song("a"))
        assertSame(fresh, LibraryMerge.mergeSongs(null, fresh))
    }

    @Test
    fun `a song added to the library goes first and one taken out goes`() {
        val songs = listOf(song("a"), song("b"))
        assertEquals(listOf("n", "a", "b"), LibraryMerge.withSong(songs, "n", true, song("n")).map { it.videoId })
        assertEquals(listOf("b"), LibraryMerge.withSong(songs, "a", false, null).map { it.videoId })
    }

    @Test
    fun `adding a song already there, or one not known, or removing one not there, changes nothing`() {
        val songs = listOf(song("a"))
        assertSame(songs, LibraryMerge.withSong(songs, "a", true, song("a")))
        assertSame(songs, LibraryMerge.withSong(songs, "n", true, null))
        assertSame(songs, LibraryMerge.withSong(songs, "z", false, null))
    }

    @Test
    fun `a repeated key gets a number and the first keeps the plain key`() {
        val keys = LibraryMerge.uniqueKeys(listOf(song("a"), song("b"), song("a"), song("a")), LibraryMerge::songKey)
        assertEquals(listOf("a", "b", "a#2", "a#3"), keys)
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `a song's key does not depend on its place`() {
        val before = LibraryMerge.uniqueKeys(listOf(song("a"), song("b")), LibraryMerge::songKey)
        val after = LibraryMerge.uniqueKeys(listOf(song("new"), song("a"), song("b")), LibraryMerge::songKey)
        assertEquals(before[0], after[1])
        assertEquals(before[1], after[2])
    }

    @Test
    fun `a card without an id is keyed by its words`() {
        val noId = ShelfItem(title = "T", subtitle = "S", thumbnailUrl = null, videoId = null, browseId = null)
        assertEquals("T|S", LibraryMerge.shelfItemKey(noId))
    }
}
