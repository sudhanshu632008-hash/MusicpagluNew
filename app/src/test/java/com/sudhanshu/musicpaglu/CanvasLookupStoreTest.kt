package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.canvas.CanvasArtwork
import com.sudhanshu.musicpaglu.data.canvas.CanvasLookupStore
import com.sudhanshu.musicpaglu.data.canvas.CanvasRepository
import com.sudhanshu.musicpaglu.data.canvas.CanvasSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CanvasLookupStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clip = CanvasArtwork(
        url = "https://clips/a.m3u8",
        fallbackUrl = "https://clips/a.mp4",
        portraitUrl = "https://clips/a-tall.m3u8",
        title = "Title",
        artist = "Artist",
        album = "Album",
        source = CanvasSource.SPOTIFY,
    )

    private fun lookup(key: String, artwork: CanvasArtwork? = clip) =
        CanvasLookupStore.Lookup(key, artwork, withAlbum = true, best = artwork != null, atMs = 1234)

    @Test
    fun `hits and misses come back as they were`() {
        val kept = listOf(lookup("one"), lookup("none", artwork = null))
        CanvasLookupStore.write(folder.root, kept)
        assertEquals(kept, CanvasLookupStore.read(folder.root))
    }

    @Test
    fun `only the last ones asked for are kept`() {
        CanvasLookupStore.write(folder.root, (1..CanvasLookupStore.CAP + 5).map { lookup("$it") })
        val kept = CanvasLookupStore.read(folder.root)
        assertEquals(CanvasLookupStore.CAP, kept.size)
        assertEquals("6", kept.first().key)
    }

    @Test
    fun `a music video and a file on the device are not written down`() {
        CanvasLookupStore.write(
            folder.root,
            listOf(
                lookup("video", clip.copy(musicVideoId = "abc")),
                lookup("file", CanvasArtwork(url = "file:///sdcard/a.mp4")),
                lookup("content", CanvasArtwork(url = "https://clips/b.mp4", fallbackUrl = "content://media/1")),
                lookup("web"),
            ),
        )
        assertEquals(listOf("web"), CanvasLookupStore.read(folder.root).map { it.key })
    }

    @Test
    fun `a damaged file gives nothing, and goes`() {
        val file = CanvasLookupStore.file(folder.root)
        file.writeText("not gzip")
        assertTrue(CanvasLookupStore.read(folder.root).isEmpty())
        assertFalse(file.exists())
    }

    private fun stands(found: Boolean, best: Boolean, ageMs: Long, hadAlbum: Boolean = true) =
        CanvasRepository.stillStands(found, best, hadAlbum, haveAlbum = true, ageMs)

    @Test
    fun `the first kind of clip stands for thirty days`() {
        assertTrue(stands(found = true, best = true, ageMs = CanvasLookupStore.HIT_MS - 1))
        assertFalse(stands(found = true, best = true, ageMs = CanvasLookupStore.HIT_MS))
        assertTrue(stands(found = true, best = true, ageMs = 0, hadAlbum = false))
    }

    @Test
    fun `no clip stands for a day, unless the album is known now`() {
        assertTrue(stands(found = false, best = false, ageMs = CanvasLookupStore.MISS_MS - 1))
        assertFalse(stands(found = false, best = false, ageMs = CanvasLookupStore.MISS_MS))
        assertFalse(stands(found = false, best = false, ageMs = 0, hadAlbum = false))
    }

    @Test
    fun `a clip of a lower kind is soon asked again`() {
        assertTrue(stands(found = true, best = false, ageMs = 60_000))
        assertFalse(stands(found = true, best = false, ageMs = 11 * 60_000L))
    }

    @Test
    fun `a clock set back asks again`() {
        assertFalse(stands(found = true, best = true, ageMs = -1))
    }
}
