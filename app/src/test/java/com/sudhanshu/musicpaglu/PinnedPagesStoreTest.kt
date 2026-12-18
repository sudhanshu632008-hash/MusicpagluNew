package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.PinnedPagesStore
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.DetailPage
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.UiState
import com.sudhanshu.musicpaglu.ui.screens.detailRowKeys
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PinnedPagesStoreTest {
    private lateinit var dir: File

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("pinned").toFile()
        PinnedPagesStore.forgetMemory()
    }

    @After
    fun tearDown() {
        PinnedPagesStore.forgetMemory()
        dir.deleteRecursively()
    }

    private fun song(id: String, setId: String? = null) =
        Song(videoId = id, title = "Title $id", artist = "Artist", thumbnailUrl = "https://art/$id", setVideoId = setId)

    private fun page(id: String, songs: List<Song>, continuation: String? = null) = DetailPage(
        browseId = id,
        title = "Mix",
        subtitle = "Playlist",
        thumbnailUrl = "https://art/cover",
        songs = UiState.Success(songs),
        type = BrowseType.PLAYLIST,
        continuation = continuation,
    )

    @Test
    fun aPageComesBackAfterARestart() {
        val saved = page("VLPL1", listOf(song("a", "set-a"), song("b")))
        PinnedPagesStore.save(dir, "me", saved, now = 42)
        PinnedPagesStore.forgetMemory()
        assertNull(PinnedPagesStore.get("VLPL1", "me"))

        PinnedPagesStore.load(dir, "me", setOf("VLPL1"))
        val kept = PinnedPagesStore.get("VLPL1", "me")!!
        assertEquals(saved, kept.page)
        assertEquals(42L, kept.savedAtMs)
        assertFalse(kept.partial)
        assertTrue(PinnedPagesStore.holds("me", saved))
    }

    @Test
    fun anotherListenerSeesNothing() {
        PinnedPagesStore.save(dir, "me", page("VLPL1", listOf(song("a"))))
        assertNull(PinnedPagesStore.get("VLPL1", "you"))
        PinnedPagesStore.forgetMemory()
        PinnedPagesStore.load(dir, "you", setOf("VLPL1"))
        assertNull(PinnedPagesStore.get("VLPL1", "you"))
    }

    @Test
    fun whatIsNoLongerPinnedIsDeleted() {
        PinnedPagesStore.save(dir, "me", page("VLPL1", listOf(song("a"))))
        PinnedPagesStore.save(dir, "me", page("VLPL2", listOf(song("b"))))
        PinnedPagesStore.save(dir, "you", page("VLPL3", listOf(song("c"))))
        PinnedPagesStore.load(dir, "me", setOf("VLPL2"))
        assertNull(PinnedPagesStore.get("VLPL1", "me"))
        assertNotNull(PinnedPagesStore.get("VLPL2", "me"))
        // The other listener's file is theirs, and stays.
        assertEquals(2, dir.listFiles()!!.size)
    }

    @Test
    fun aLongPlaylistIsCutAndMarked() {
        PinnedPagesStore.save(dir, "me", page("VLPL1", List(PinnedPagesStore.MAX_SONGS + 5) { song("s$it") }))
        val kept = PinnedPagesStore.get("VLPL1", "me")!!
        assertEquals(PinnedPagesStore.MAX_SONGS, (kept.page.songs as UiState.Success).data.size)
        assertTrue(kept.partial)
    }

    @Test
    fun aPageWithMoreToReadIsMarked() {
        PinnedPagesStore.save(dir, "me", page("VLPL1", listOf(song("a")), continuation = "token"))
        PinnedPagesStore.forgetMemory()
        PinnedPagesStore.load(dir, "me", setOf("VLPL1"))
        val kept = PinnedPagesStore.get("VLPL1", "me")!!
        assertTrue(kept.partial)
        // The token goes stale: it is not kept.
        assertNull(kept.page.continuation)
    }

    @Test
    fun clearDeletesOneListenersPages() {
        PinnedPagesStore.save(dir, "me", page("VLPL1", listOf(song("a"))))
        PinnedPagesStore.save(dir, "you", page("VLPL2", listOf(song("b"))))
        PinnedPagesStore.clear(dir, "me")
        assertNull(PinnedPagesStore.get("VLPL1", "me"))
        assertNotNull(PinnedPagesStore.get("VLPL2", "you"))
        assertEquals(1, dir.listFiles()!!.size)
    }

    @Test
    fun onlyYouTubeMusicPlaylistsAreKept() {
        assertTrue(PinnedPagesStore.keeps("VLPL123"))
        assertTrue(PinnedPagesStore.keeps("VLLM"))
        assertTrue(PinnedPagesStore.keeps("VLRDTMAK5uy"))
        assertFalse(PinnedPagesStore.keeps("VLOLAK5uy"))
        assertFalse(PinnedPagesStore.keeps("MPREb_123"))
        assertFalse(PinnedPagesStore.keeps("UC123"))
        assertFalse(PinnedPagesStore.keeps("local:downloads"))
    }

    @Test
    fun aRowKeepsItsKeyWhenTheListChangesAroundIt() {
        val before = listOf(song("a"), song("b"), song("a"))
        val keys = detailRowKeys(before, swapsInPlace = false)
        // One song twice is two rows, with two keys: a lazy list refuses a repeat.
        assertEquals(3, keys.toSet().size)
        val after = detailRowKeys(listOf(song("new")) + before, swapsInPlace = false)
        assertEquals(keys, after.drop(1))
    }

    @Test
    fun theSameSongAddedTwiceIsToldApartByItsPlaceInThePlaylist() {
        val first = song("a", "set-1")
        val second = song("a", "set-2")
        val keys = detailRowKeys(listOf(first, second), swapsInPlace = false)
        // Taking the first out leaves the second with the key it had.
        assertEquals(keys.drop(1), detailRowKeys(listOf(second), swapsInPlace = false))
    }
}
