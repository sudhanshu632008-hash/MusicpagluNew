package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.YouTubeTwin
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.sources.TrackMatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [TrackMatcher.doubt]: what the library scan shows a listener to judge. One
 * part in doubt is shown; a match is not, and neither is a different song.
 */
class TrackDoubtTest {
    private fun song(
        title: String,
        artist: String,
        durationText: String?,
        videoId: String = "dQw4w9WgXcQ",
        localUri: String? = null,
    ) = Song(
        videoId = videoId,
        title = title,
        artist = artist,
        thumbnailUrl = null,
        durationText = durationText,
        localUri = localUri,
    )

    private val file = TrackMatcher.targetOf(song("Blue Monday", "New Order", "7:29"))

    @After
    fun reset() {
        YouTubeTwin.resolver = { null }
    }

    @Test
    fun aMatchIsNotInDoubt() {
        val same = song("Blue Monday", "New Order", "7:29")
        assertNotNull(TrackMatcher.score(same, file))
        assertNull(TrackMatcher.doubt(same, file))
    }

    @Test
    fun aDifferentRunTimeIsInDoubt() {
        // Further out than a music video's allowance, so not a match.
        assertEquals(TrackMatcher.Doubt.RUNTIME, TrackMatcher.doubt(song("Blue Monday", "New Order", "5:40"), file))
    }

    @Test
    fun aMatchOnAVideoAllowanceIsForTheListenerToConfirm() {
        // A match for playback, 59 seconds out: the scan asks before it links.
        val video = song("Blue Monday", "New Order", "6:30")
        assertNotNull(TrackMatcher.score(video, file))
        assertTrue(TrackMatcher.matchedOnVideoDrift(video, file))
        assertFalse(TrackMatcher.matchedOnVideoDrift(song("Blue Monday", "New Order", "7:10"), file))
        // No run time on one side: nothing to doubt.
        assertFalse(TrackMatcher.matchedOnVideoDrift(song("Blue Monday", "New Order", null), file))
    }

    @Test
    fun aRunTimeFarOutIsAnotherRecording() {
        assertNull(TrackMatcher.doubt(song("Blue Monday", "New Order", "3:10"), file))
    }

    @Test
    fun aDifferentArtistIsInDoubt() {
        // Not to the second: an exact run time stands in for the credit, and is a match.
        assertEquals(TrackMatcher.Doubt.ARTIST, TrackMatcher.doubt(song("Blue Monday", "Orgy", "7:20"), file))
        assertNull(TrackMatcher.doubt(song("Blue Monday", "Orgy", "7:29"), file))
    }

    @Test
    fun aDifferentVersionIsInDoubt() {
        assertEquals(
            TrackMatcher.Doubt.VERSION,
            TrackMatcher.doubt(song("Blue Monday (Live)", "New Order", "7:29"), file),
        )
    }

    @Test
    fun aDifferentTitleIsInDoubtOnlyWithTheSameRunTime() {
        assertEquals(TrackMatcher.Doubt.TITLE, TrackMatcher.doubt(song("Temptation", "New Order", "7:29"), file))
        assertNull(TrackMatcher.doubt(song("Temptation", "New Order", "7:00"), file))
    }

    @Test
    fun twoPartsWrongIsADifferentSong() {
        assertNull(TrackMatcher.doubt(song("Blue Monday (Live)", "Orgy", "7:20"), file))
        assertNull(TrackMatcher.doubt(song("Temptation", "Orgy", "7:29"), file))
    }

    @Test
    fun aFileIsKnownByTheSongItIsMatchedTo() {
        val onDevice = song("Blue Monday", "New Order", "7:29", videoId = "local:42", localUri = "content://media/42")
        assertNull(YouTubeTwin.idOf(onDevice))
        YouTubeTwin.resolver = { if (it.localUri == "content://media/42") "dQw4w9WgXcQ" else null }
        assertEquals("dQw4w9WgXcQ", YouTubeTwin.idOf(onDevice))
        // A song with an id of its own keeps it.
        assertEquals("9bZkp7q19f0", YouTubeTwin.idOf(song("Other", "Artist", "3:00", videoId = "9bZkp7q19f0")))
    }
}
