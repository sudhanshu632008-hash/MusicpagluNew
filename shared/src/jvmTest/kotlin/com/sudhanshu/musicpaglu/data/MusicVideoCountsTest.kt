package com.sudhanshu.musicpaglu.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Which upload a song's like and comment counts come from: its own first,
 * and only what that has not from its music video.
 */
class MusicVideoCountsTest {
    private val song = "songSong001"
    private val video = "videoVideo1"

    @Test
    fun theSongsOwnCountsWinAndTheVideoIsNotAsked() {
        val own = SongInfo(likes = "12K", comments = "340")
        assertTrue(countsComplete(own))
        val merged = mergedCounts(song, own, video, SongInfo(likes = "9M", comments = "80K"))!!
        assertEquals("12K", merged.likes)
        assertEquals("340", merged.comments)
        assertEquals(song, merged.commentsVideoId)
        assertFalse(merged.fromMusicVideo)
    }

    @Test
    fun commentsTurnedOffOnTheSongComeFromItsVideo() {
        val own = SongInfo(likes = "12K", comments = null)
        assertFalse(countsComplete(own))
        val merged = mergedCounts(song, own, video, SongInfo(likes = "9M", comments = "80K"))!!
        // The song's own likes stay: only what it lacks is the video's.
        assertEquals("12K", merged.likes)
        assertEquals("80K", merged.comments)
        assertEquals(video, merged.commentsVideoId)
        assertTrue(merged.fromMusicVideo)
    }

    @Test
    fun aFileWithNoSongOfItsOwnTakesBothFromItsVideo() {
        val merged = mergedCounts(null, null, video, SongInfo(likes = "9M", comments = "80K"))!!
        assertEquals("9M", merged.likes)
        assertEquals("80K", merged.comments)
        assertEquals(video, merged.commentsVideoId)
        assertTrue(merged.fromMusicVideo)
    }

    @Test
    fun theSongsOwnCountsWithoutAVideo() {
        val own = SongInfo(likes = "12K")
        val merged = mergedCounts(song, own, null, null)!!
        assertEquals("12K", merged.likes)
        assertNull(merged.commentsVideoId)
        assertFalse(merged.fromMusicVideo)
    }

    @Test
    fun aVideoWithNothingMoreLeavesTheSongsOwn() {
        val own = SongInfo(likes = "12K")
        val merged = mergedCounts(song, own, video, SongInfo())!!
        assertEquals("12K", merged.likes)
        assertNull(merged.comments)
        assertFalse(merged.fromMusicVideo)
    }

    @Test
    fun theSongBeingItsOwnVideoIsNotAskedTwice() {
        val own = SongInfo(likes = "12K")
        assertEquals(own.copy(commentsVideoId = null), mergedCounts(song, own, song, SongInfo(comments = "5")))
    }

    @Test
    fun nothingReadAnywhere() {
        assertNull(mergedCounts(null, null, null, null))
        assertNull(mergedCounts(null, null, video, null))
        assertSame(null, mergedCounts(song, null, null, null))
    }
}
