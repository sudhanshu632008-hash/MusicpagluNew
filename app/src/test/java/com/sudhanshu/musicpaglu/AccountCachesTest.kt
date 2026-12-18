package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.AccountCaches
import com.sudhanshu.musicpaglu.data.HomeDiskCache
import com.sudhanshu.musicpaglu.data.LibraryDiskCache
import com.sudhanshu.musicpaglu.data.TopPicks
import com.sudhanshu.musicpaglu.data.model.LibraryPage
import com.sudhanshu.musicpaglu.data.model.Song
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AccountCachesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val cache: File by lazy { folder.newFolder("cache") }
    private val files: File by lazy { folder.newFolder("files") }

    // The key form the app uses: "account:profile".
    private val leaving = "account-a:profile-1"
    private val staying = "account-b:profile-1"

    private val song = Song(videoId = "v1", title = "T", artist = "A", thumbnailUrl = null)

    private fun fill(listener: String) {
        LibraryDiskCache.writePage(cache, listener, LibraryPage(listOf(song), emptyList(), emptyList()))
        LibraryDiskCache.writeSongs(cache, listener, listOf(song))
        LibraryDiskCache.writeLiked(cache, listener, setOf("v1"))
        HomeDiskCache.file(cache, listener).writeText("[]")
    }

    private fun writeTopPicks(owner: String) {
        AccountCaches.topPicksFile(files).writeText(TopPicks.encode(TopPicks.Stored(owner, "2026-12-10T01", emptyList())))
    }

    @Test
    fun `the leaving account's files go and the other account's stay`() {
        fill(leaving)
        fill(staying)

        AccountCaches.clearFor(cache, files, leaving)

        assertNull(LibraryDiskCache.readPage(cache, leaving))
        assertNull(LibraryDiskCache.readSongs(cache, leaving))
        assertNull(LibraryDiskCache.readLiked(cache, leaving))
        assertFalse(HomeDiskCache.file(cache, leaving).exists())
        assertNotNull(LibraryDiskCache.readPage(cache, staying))
        assertNotNull(LibraryDiskCache.readSongs(cache, staying))
        assertNotNull(LibraryDiskCache.readLiked(cache, staying))
        assertTrue(HomeDiskCache.file(cache, staying).exists())
    }

    @Test
    fun `top picks go with their owner`() {
        writeTopPicks(leaving)
        AccountCaches.clearFor(cache, files, leaving)
        assertFalse(AccountCaches.topPicksFile(files).exists())
    }

    @Test
    fun `another account's top picks stay`() {
        writeTopPicks(staying)
        AccountCaches.clearFor(cache, files, leaving)
        assertTrue(AccountCaches.topPicksFile(files).exists())
    }
}
