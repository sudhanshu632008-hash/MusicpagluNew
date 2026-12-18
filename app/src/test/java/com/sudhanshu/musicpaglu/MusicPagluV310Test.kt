package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.download.DownloadStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicPagluV310Test {

    private val song = Song(
        videoId = "test_01",
        title = "Kun Faya Kun",
        artist = "A. R. Rahman",
        thumbnailUrl = "https://example.com/thumb.jpg",
        fromAutoplay = false,
        albumName = "Rockstar",
    )

    @Test
    fun downloadFolderStructuresFormatExpectedSubpaths() {
        assertNull(DownloadStore.foldersForStructure(song, AppSettings.DownloadFolderStructure.SINGLE_FOLDER))
        assertEquals("A. R. Rahman", DownloadStore.foldersForStructure(song, AppSettings.DownloadFolderStructure.BY_ARTIST))
        assertEquals("Rockstar", DownloadStore.foldersForStructure(song, AppSettings.DownloadFolderStructure.BY_ALBUM))
        assertEquals(
            "A. R. Rahman/Rockstar/Kun Faya Kun",
            DownloadStore.foldersForStructure(song, AppSettings.DownloadFolderStructure.ARTIST_ALBUM_TITLE),
        )
    }

    @Test
    fun downloadFolderPathSanitizerStripsStorageAndMusicPrefixes() {
        assertEquals("MusicPaglu", AppSettings.sanitizeDownloadFolderPath("Music/MusicPaglu"))
        assertEquals("", AppSettings.sanitizeDownloadFolderPath("Music"))
        assertEquals("Hindi/Lossless", AppSettings.sanitizeDownloadFolderPath("/storage/emulated/0/Music/Hindi/Lossless/"))
    }
}
