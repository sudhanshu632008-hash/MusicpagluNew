package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.LocalLinks
import com.sudhanshu.musicpaglu.data.SongMetadataFixes
import com.sudhanshu.musicpaglu.data.YouTubeTwin
import com.sudhanshu.musicpaglu.data.model.Song
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A song fix used as a YouTube Music song carries that song with it, so the
 * link is there wherever the fix is (a backup, another device), and a file
 * keeps its likes and comments whichever details were kept for it.
 */
class FixLinkAdoptionTest {
    private val uri = "content://media/external/audio/media/31"
    private val file = Song(videoId = uri, title = "03 night drive", artist = "Unknown", thumbnailUrl = null, localUri = uri)
    private val track = Song(
        videoId = "abcdefghijk",
        title = "Night Drive",
        artist = "Velvet Harbor",
        thumbnailUrl = null,
        albumId = "MPREb_album",
        artistId = "UCartist",
    )

    @After
    fun reset() {
        LocalLinks.unlink(file)
        SongMetadataFixes.load(emptyMap())
        YouTubeTwin.resolver = { null }
    }

    private fun fixOf(details: SongMetadataFixes.Details) =
        SongMetadataFixes.Fix(details, SongMetadataFixes.Details(title = file.title, artist = file.artist))

    @Test
    fun aLinkedFixWithNoLinkOnTheDeviceIsLinked() {
        // The file's title and artist kept: no found artist or album id, the song's id all the same.
        val fixes = mapOf(uri to fixOf(SongMetadataFixes.Details(title = file.title, artist = file.artist, linkedVideoId = track.videoId)))
        val adopted = LocalLinks.adopted(emptyMap(), fixes)
        assertEquals(LocalLinks.Link(track.videoId, null, null), adopted[uri])
        // An upload is linked by its own key.
        val upload = mapOf("UPLOADid_01" to fixes.getValue(uri))
        assertEquals(setOf("upload:UPLOADid_01"), LocalLinks.adopted(emptyMap(), upload).keys)
    }

    @Test
    fun aSongLinkedAlreadyOrAFixLeftUnlinkedIsLeftAlone() {
        val linked = mapOf(uri to LocalLinks.Link("otherSong01", "UCother", "MPREb_other"))
        val fixes = mapOf(uri to fixOf(SongMetadataFixes.Details(title = "a", artist = "b", linkedVideoId = track.videoId)))
        assertTrue(LocalLinks.adopted(linked, fixes).isEmpty())
        val unlinked = mapOf(uri to fixOf(SongMetadataFixes.Details(title = "a", artist = "b")))
        assertTrue(LocalLinks.adopted(emptyMap(), unlinked).isEmpty())
    }

    @Test
    fun mixedDetailsStillAnswerAsTheSong() {
        YouTubeTwin.resolver = { song -> LocalLinks.linkFor(song)?.videoId }
        // As the compare page applies it: the file's title and artist kept, linked.
        val renamed = SongMetadataFixes.fix(
            file,
            track.copy(title = file.title, artist = file.artist, artistId = null, albumId = null),
            linked = true,
        )!!
        LocalLinks.link(file, track)
        assertEquals(track.videoId, YouTubeTwin.idOf(renamed))
        assertEquals(track.videoId, SongMetadataFixes.fixOf(file)!!.details.linkedVideoId)
        // Let go of by hand: the fix no longer brings the link back.
        LocalLinks.unlink(file)
        assertNull(SongMetadataFixes.fixOf(file)!!.details.linkedVideoId)
        assertNull(YouTubeTwin.idOf(renamed))
    }
}
