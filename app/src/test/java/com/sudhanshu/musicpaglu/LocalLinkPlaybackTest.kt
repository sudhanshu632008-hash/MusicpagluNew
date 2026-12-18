package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.LocalLinks
import com.sudhanshu.musicpaglu.data.model.Song
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A YouTube Music song that a file is matched to plays from the file, while the file is there. */
class LocalLinkPlaybackTest {
    private val file = Song(
        videoId = "content://media/external/audio/media/7",
        title = "Blue Monday",
        artist = "New Order",
        thumbnailUrl = null,
        localUri = "content://media/external/audio/media/7",
    )
    private val track = Song(
        videoId = "dQw4w9WgXcQ",
        title = "Blue Monday",
        artist = "New Order",
        thumbnailUrl = null,
        albumId = "MPREb_album",
        artistId = "UC_artist",
    )

    @After
    fun reset() {
        LocalLinks.unlink(file)
        LocalLinks.seen(emptySet())
    }

    @Test
    fun aMatchedSongPlaysFromTheFile() {
        LocalLinks.link(file, track)
        LocalLinks.seen(listOf(file.localUri!!))
        assertEquals(file.localUri, LocalLinks.fileFor("dQw4w9WgXcQ"))
        assertNull(LocalLinks.fileFor("9bZkp7q19f0"))
    }

    @Test
    fun aFileNoLongerOnTheDeviceIsNotPlayed() {
        LocalLinks.link(file, track)
        LocalLinks.seen(emptySet())
        assertNull(LocalLinks.fileFor("dQw4w9WgXcQ"))
    }

    @Test
    fun anUploadIsKnownByTheCatalogueSongItIsMatchedTo() {
        val upload = Song(videoId = "UPLOADid_01", title = "Blue Monday", artist = "New Order", thumbnailUrl = null)
        com.sudhanshu.musicpaglu.data.innertube.UploadedTracks.mark(upload.videoId)
        try {
            assertNull(LocalLinks.linkFor(upload))
            LocalLinks.link(upload, track)
            assertEquals("dQw4w9WgXcQ", LocalLinks.twinOf(upload)?.videoId)
            // An upload is not a file: nothing plays from it in its song's place.
            LocalLinks.seen(listOf("upload:UPLOADid_01"))
            assertNull(LocalLinks.fileFor("dQw4w9WgXcQ"))
        } finally {
            LocalLinks.unlink(upload)
            com.sudhanshu.musicpaglu.data.innertube.UploadedTracks.clear()
        }
    }

    @Test
    fun aLetGoMatchIsNotPlayed() {
        LocalLinks.link(file, track)
        LocalLinks.seen(listOf(file.localUri!!))
        LocalLinks.unlink(file)
        assertNull(LocalLinks.fileFor("dQw4w9WgXcQ"))
    }
}
