package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.LibraryDiskCache
import com.sudhanshu.musicpaglu.data.mixes.MixesDeal
import com.sudhanshu.musicpaglu.data.mixes.MixesDialStore
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.zip.GZIPOutputStream

class MixesDialStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun tile(id: String) = ShelfItem(title = "Mix $id", subtitle = "", thumbnailUrl = "https://art/$id", videoId = null, browseId = id)

    private fun tiles(ids: String) = ids.map { tile(it.toString()) }

    private fun ids(items: List<ShelfItem>) = items.joinToString("") { it.browseId.orEmpty() }

    private val deal = MixesDeal(dealtAtMs = 1_000_000, sleepTime = false, spotify = true, tiles = tiles("abc"), named = setOf("b"))

    private fun due(
        kept: MixesDeal? = deal,
        now: Long = deal.dealtAtMs + 1,
        sleepTime: Boolean = false,
        spotify: Boolean = true,
        pulled: Boolean = false,
    ) = MixesDialStore.shouldDeal(kept, now, sleepTime, spotify, pulled)

    @Test
    fun `a deal is kept for six hours`() {
        assertFalse(due())
        assertFalse(due(now = deal.dealtAtMs + MixesDialStore.FRESH_MS - 1))
        assertTrue(due(now = deal.dealtAtMs + MixesDialStore.FRESH_MS))
    }

    @Test
    fun `a new deal is due when there is none, on a pull, or when what it was dealt for changed`() {
        assertTrue(due(kept = null))
        assertTrue(due(pulled = true))
        assertTrue(due(sleepTime = true))
        assertTrue(due(spotify = false))
    }

    @Test
    fun `a clock set back deals again`() {
        assertTrue(due(now = deal.dealtAtMs - 1))
    }

    @Test
    fun `a tile in both deals stays where it was`() {
        assertEquals("xbyd", ids(MixesDialStore.merge(tiles("abcd"), tiles("dxby"))))
    }

    @Test
    fun `a shorter or longer deal has the size of the new one`() {
        assertEquals("xb", ids(MixesDialStore.merge(tiles("abcd"), tiles("bx"))))
        assertEquals("abxy", ids(MixesDialStore.merge(tiles("ab"), tiles("xbay"))))
    }

    @Test
    fun `a kept tile past the new end takes a free place`() {
        assertEquals("dx", ids(MixesDialStore.merge(tiles("abcd"), tiles("dx"))))
    }

    @Test
    fun `no tile is there twice`() {
        assertEquals("ab", ids(MixesDialStore.merge(tiles("aa"), tiles("aab"))))
    }

    @Test
    fun `the first deal is shown as dealt`() {
        assertEquals("cab", ids(MixesDialStore.merge(emptyList(), tiles("cab"))))
    }

    @Test
    fun `a deal that mostly failed does not replace the kept one`() {
        assertFalse(MixesDialStore.worthShowing(emptyList(), tiles("abcdef")))
        assertFalse(MixesDialStore.worthShowing(tiles("abc"), tiles("abcdef")))
        assertTrue(MixesDialStore.worthShowing(tiles("abcd"), tiles("abcdef")))
        assertTrue(MixesDialStore.worthShowing(tiles("a"), emptyList()))
    }

    @Test
    fun `a deal comes back from disk as it was`() {
        val dir = folder.root
        LibraryDiskCache.writeMixes(dir, "a:b", deal)
        assertEquals(deal, LibraryDiskCache.readMixes(dir, "a:b"))
        assertNull(LibraryDiskCache.readMixes(dir, "someone else"))
    }

    @Test
    fun `a file of another version or a damaged one gives nothing, and goes`() {
        val dir = folder.root
        val file = LibraryDiskCache.mixesFile(dir, null)
        file.outputStream().use { out -> GZIPOutputStream(out).use { it.write("""{"v":0,"kind":"mixes"}""".toByteArray()) } }
        assertNull(LibraryDiskCache.readMixes(dir, null))
        assertFalse(file.exists())
        file.writeText("not gzip")
        assertNull(LibraryDiskCache.readMixes(dir, null))
        assertFalse(file.exists())
    }

    @Test
    fun `sign-out deletes the listener's deal and no other`() {
        val dir = folder.root
        LibraryDiskCache.writeMixes(dir, "gone", deal)
        LibraryDiskCache.writeMixes(dir, "stays", deal)
        MixesDialStore.clear(dir, "gone")
        assertNull(LibraryDiskCache.readMixes(dir, "gone"))
        assertEquals(deal, LibraryDiskCache.readMixes(dir, "stays"))
    }
}
