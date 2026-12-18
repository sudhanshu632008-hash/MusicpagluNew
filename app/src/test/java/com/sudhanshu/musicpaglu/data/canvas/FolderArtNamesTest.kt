package com.sudhanshu.musicpaglu.data.canvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** "Hide from Google Photos": covers and Canvas videos under hidden names, the same files to Dial either way. */
class FolderArtNamesTest {
    @Test
    fun coversAndCanvasesGoByTheNameTheSwitchSays() {
        assertEquals(".Cover.jpg", SongFolderLayout.artName("Cover.jpg", hidden = true))
        assertEquals("Cover.jpg", SongFolderLayout.artName(".Cover.jpg", hidden = false))
        assertEquals(".Canvas.mp4", SongFolderLayout.artName("Canvas.mp4", hidden = true))
        assertEquals("Canvas.webm", SongFolderLayout.artName(".Canvas.webm", hidden = false))
        assertEquals(".Canvas.mp4", SongFolderLayout.artName(".Canvas.mp4", hidden = true))
    }

    @Test
    fun theMusicLyricsAndHalfWrittenFilesKeepTheirNames() {
        assertNull(SongFolderLayout.artName("01 Song.flac", hidden = true))
        assertNull(SongFolderLayout.artName("Lyrics.lrc", hidden = true))
        assertNull(SongFolderLayout.artName(".Canvas.mp4.part", hidden = false))
    }

    @Test
    fun eitherNameIsTheFoldersArt() {
        val folder = Files.createTempDirectory("art").toFile()
        File(folder, ".Cover.jpg").writeText("x")
        File(folder, ".Canvas.mp4").writeText("y")
        assertEquals(".Cover.jpg", SongFolderLayout.coverIn(folder)?.name)
        assertEquals(".Canvas.mp4", SongFolderLayout.canvasIn(folder)?.name)
        assertTrue(SongFolderLayout.isCover(".Cover.jpg"))
        folder.deleteRecursively()
    }
}
