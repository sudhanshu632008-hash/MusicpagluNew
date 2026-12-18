package com.sudhanshu.musicpaglu.data.lyrics

import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LyricsDiskCacheTest {
    private lateinit var folder: File

    @BeforeTest
    fun setUp() {
        folder = Files.createTempDirectory("lyrics").toFile()
        LyricsDiskCache.dir = folder
    }

    @AfterTest
    fun tearDown() {
        LyricsDiskCache.dir = null
        folder.deleteRecursively()
    }

    private val result = LyricsRepository.Result(
        LyricsSource.LRCLIB,
        listOf(
            LyricLine(
                timeMs = 1_000,
                text = "enough said",
                words = listOf(
                    LyricWord(
                        startMs = 1_000,
                        endMs = 2_000,
                        text = "enough",
                        syllables = listOf(LyricSyllable(1_000, 1_200, 0, 1), LyricSyllable(1_200, 2_000, 1, 6)),
                    ),
                    LyricWord(startMs = 2_000, endMs = 2_500, text = "said"),
                ),
                sungUntilMs = 2_500,
                background = LyricLine(timeMs = 1_800, text = "ooh", words = listOf(LyricWord(1_800, 2_900, "ooh"))),
                alignment = LyricAlignment.End,
                timingSource = LyricLine(timeMs = 1_000, text = "assez"),
            ),
            LyricLine(timeMs = 4_000, text = ""),
        ),
    )

    @Test
    fun everyPartOfALineComesBack() {
        LyricsDiskCache.keep("song", 200_000, "rules", result, savedAtMs = 42)
        assertEquals(LyricsDiskCache.Kept(result, "rules", 42), LyricsDiskCache.kept("song", 200_000))
        assertNull(LyricsDiskCache.kept("another", 200_000))
    }

    @Test
    fun anotherCutOfTheSongHasOtherTiming() {
        LyricsDiskCache.keep("song", 200_000, "rules", result)
        assertNotNull(LyricsDiskCache.kept("song", 202_000))
        assertNull(LyricsDiskCache.kept("song", 202_001))
        assertNull(LyricsDiskCache.kept("song", 197_000))
    }

    @Test
    fun aDamagedFileGivesNothingAndGoes() {
        LyricsDiskCache.keep("song", 200_000, "rules", result)
        folder.listFiles()!!.single().writeText("not gzip")
        assertNull(LyricsDiskCache.kept("song", 200_000))
        assertEquals(0, folder.listFiles()!!.size)
    }

    @Test
    fun pruneDropsTheLongestUnread() {
        repeat(4) { index ->
            LyricsDiskCache.keep("song$index", 200_000, "rules", result)
            // Each one older than the one after it.
            folder.listFiles()!!.filter { it.lastModified() > 10_000 }.forEach { it.setLastModified(1_000L * (index + 1)) }
        }
        LyricsDiskCache.prune(maxFiles = 2)
        assertNull(LyricsDiskCache.kept("song0", 200_000))
        assertNull(LyricsDiskCache.kept("song1", 200_000))
        assertNotNull(LyricsDiskCache.kept("song2", 200_000))
        assertNotNull(LyricsDiskCache.kept("song3", 200_000))
    }

    @Test
    fun pruneKeepsToTheBytesAllowed() {
        LyricsDiskCache.keep("song", 200_000, "rules", result)
        LyricsDiskCache.prune(maxBytes = 1)
        assertEquals(0, folder.listFiles()!!.size)
    }

    @Test
    fun removeAndClear() {
        LyricsDiskCache.keep("one", 200_000, "rules", result)
        LyricsDiskCache.keep("two", 200_000, "rules", result)
        LyricsDiskCache.remove("one")
        assertNull(LyricsDiskCache.kept("one", 200_000))
        assertNotNull(LyricsDiskCache.kept("two", 200_000))
        LyricsDiskCache.clear()
        assertNull(LyricsDiskCache.kept("two", 200_000))
    }

    @Test
    fun withNoFolderNothingIsKept() {
        LyricsDiskCache.dir = null
        LyricsDiskCache.keep("song", 200_000, "rules", result)
        assertNull(LyricsDiskCache.kept("song", 200_000))
    }
}
