package com.sudhanshu.musicpaglu.data.lyrics

import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class YouTubeMusicLyricsTest {

    /** The Android app's answer, cut down to what is read. */
    private fun page(vararg rows: Triple<String, Long, Long>) = Json.parseToJsonElement(
        """{"contents":{"elementRenderer":{"newElement":{"type":{"componentType":{"model":
        {"timedLyricsModel":{"lyricsData":{"timedLyricsData":[""" +
            rows.joinToString(",") { (text, start, end) ->
                """{"lyricLine":"$text","cueRange":{"startTimeMilliseconds":"$start",
                "endTimeMilliseconds":"$end","metadata":{"id":"0"}}}"""
            } +
            """],"sourceMessage":"Source: somebody"}}}}}}}}}""",
    )

    @Test
    fun eachRowIsALineWithItsTimes() {
        val lines = YouTubeMusicLyrics.parseTimed(
            page(
                Triple("♪", 0, 13_540),
                Triple("first line", 13_540, 16_260),
                Triple("♪", 16_260, 27_370),
                Triple("second line", 27_370, 30_200),
            ),
        )
        assertEquals(
            listOf(
                LyricLine(0, ""),
                LyricLine(13_540, "first line", sungUntilMs = 16_260),
                LyricLine(16_260, ""),
                LyricLine(27_370, "second line", sungUntilMs = 30_200),
            ),
            lines,
        )
    }

    @Test
    fun aLongRunUpGetsABreak() {
        val lines = YouTubeMusicLyrics.parseTimed(page(Triple("first line", 9_000, 12_000)))
        assertEquals(listOf(LyricLine(0, ""), LyricLine(9_000, "first line", sungUntilMs = 12_000)), lines)
    }

    @Test
    fun thePlainPageHasNoTimes() {
        val plain = Json.parseToJsonElement(
            """{"contents":{"sectionListRenderer":{"contents":[{"musicDescriptionShelfRenderer":
            {"description":{"runs":[{"text":"first line\nsecond line"}]}}}]}}}""",
        )
        assertNull(YouTubeMusicLyrics.parseTimed(plain))
    }

    @Test
    fun rowsAllAtZeroAreNotTimed() {
        assertNull(YouTubeMusicLyrics.parseTimed(page(Triple("one", 0, 0), Triple("two", 0, 0))))
    }

    @Test
    fun aPlainAnswerSavedBeforeIsAskedAgain() {
        val folder: File = Files.createTempDirectory("lyrics").toFile()
        try {
            LyricsDiskCache.dir = folder
            val plain = LyricsRepository.Result(LyricsSource.YOUTUBE_MUSIC, listOf(LyricLine(0, "one")))

            // Saved now, a song with no times stays kept.
            LyricsDiskCache.keep("song", 200_000, "rules", plain)
            assertNotNull(LyricsDiskCache.kept("song", 200_000))

            // The same file as the build before wrote it: no mark.
            val old = """{"v":1,"id":"song","duration":200000,"source":"YOUTUBE_MUSIC","rules":"rules",""" +
                """"at":42,"lines":[{"t":0,"x":"one"}]}"""
            GZIPOutputStream(folder.listFiles()!!.single().outputStream()).use { it.write(old.toByteArray()) }
            assertNull(LyricsDiskCache.kept("song", 200_000))
        } finally {
            LyricsDiskCache.dir = null
            folder.deleteRecursively()
        }
    }
}
