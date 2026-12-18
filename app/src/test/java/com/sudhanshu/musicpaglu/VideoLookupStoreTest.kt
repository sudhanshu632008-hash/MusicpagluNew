package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.VideoCanvases
import com.sudhanshu.musicpaglu.data.canvas.VideoLookupStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class VideoLookupStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    @After
    fun forget() = VideoCanvases.forgetAll()

    private val now = 100L * 24 * 60 * 60 * 1000

    private fun found(song: String, at: Long = now) = VideoCanvases.Found(song, "video-$song", at)

    private fun missed(song: String, at: Long = now) = VideoCanvases.Missed(song, at)

    @Test
    fun `found and missed come back as they were`() {
        val kept = VideoCanvases.Snapshot(listOf(found("a")), listOf(missed("b")))
        VideoLookupStore.write(folder.root, kept)
        assertEquals(kept, VideoLookupStore.read(folder.root, now))
    }

    @Test
    fun `a video stands for thirty days and no video for seven`() {
        val old = VideoCanvases.Snapshot(
            listOf(found("stands", now - VideoLookupStore.FOUND_MS + 1), found("gone", now - VideoLookupStore.FOUND_MS)),
            listOf(missed("still", now - VideoLookupStore.MISS_MS + 1), missed("again", now - VideoLookupStore.MISS_MS)),
        )
        VideoLookupStore.write(folder.root, old)
        val read = VideoLookupStore.read(folder.root, now)
        assertEquals(listOf("stands"), read.found.map { it.songVideoId })
        assertEquals(listOf("still"), read.missed.map { it.songVideoId })
    }

    @Test
    fun `the oldest go when there are too many`() {
        val many = (1..VideoLookupStore.CAP + 3).map { missed("$it", now - 10_000 + it) }
        VideoLookupStore.write(folder.root, VideoCanvases.Snapshot(emptyList(), many))
        val read = VideoLookupStore.read(folder.root, now)
        assertEquals(VideoLookupStore.CAP, read.missed.size)
        assertEquals("4", read.missed.first().songVideoId)
    }

    @Test
    fun `a damaged file gives nothing, and goes`() {
        val file = VideoLookupStore.file(folder.root)
        file.writeText("not gzip")
        assertTrue(VideoLookupStore.read(folder.root, now).found.isEmpty())
        assertFalse(file.exists())
    }

    @Test
    fun `a restored pair shows at once, and forgetting it lets it be looked for again`() {
        VideoCanvases.restoreKept(VideoCanvases.Snapshot(listOf(found("a")), listOf(missed("b"))))
        assertEquals("video-a", VideoCanvases.foundFor("a"))
        assertEquals(listOf("b"), VideoCanvases.snapshot().missed.map { it.songVideoId })
        VideoCanvases.forget("a")
        VideoCanvases.forget("b")
        assertNull(VideoCanvases.foundFor("a"))
        assertTrue(VideoCanvases.snapshot().missed.isEmpty())
    }

    @Test
    fun `forgetting keeps the video a song was played in place of`() {
        VideoCanvases.link("song", "tapped")
        VideoCanvases.forget("song")
        assertEquals("tapped", VideoCanvases.foundFor("song"))
    }

    @Test
    fun `sign-out deletes the file and what is held`() {
        VideoCanvases.link("song", "video")
        VideoLookupStore.write(folder.root, VideoCanvases.snapshot())
        VideoLookupStore.forgetAll(folder.root)
        assertNull(VideoCanvases.foundFor("song"))
        assertFalse(VideoLookupStore.file(folder.root).exists())
    }
}
