package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.SongLibrary
import com.sudhanshu.musicpaglu.data.SongLibrary.MenuLoad
import com.sudhanshu.musicpaglu.data.SongLibrary.Row
import com.sudhanshu.musicpaglu.data.model.LikeStatus
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.SongMenu
import com.sudhanshu.musicpaglu.data.innertube.InnertubeParser
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongLibraryTest {

    private val id = "dQw4w9WgXcQ"
    private val saved = SongMenu(LikeStatus.LIKE, inLibrary = true, addToLibraryToken = "add", removeFromLibraryToken = "remove")
    private val notSaved = saved.copy(inLibrary = false)

    private fun song(videoId: String = id, localUri: String? = null) =
        Song(videoId = videoId, title = "t", artist = "a", thumbnailUrl = null, localUri = localUri)

    @Test
    fun rowWaitsUntilThisSongsLookupIsIn() {
        assertEquals(Row.Loading, SongLibrary.rowFor(null, id))
        assertEquals(Row.Loading, SongLibrary.rowFor(MenuLoad(id, null, done = false), id))
        // A finished lookup for the song whose menu was open before is not this one's answer.
        assertEquals(Row.Loading, SongLibrary.rowFor(MenuLoad("otherSong1", saved, done = true), id))
    }

    @Test
    fun rowSaysTheLibraryState() {
        assertEquals(Row.Ready(inLibrary = true), SongLibrary.rowFor(MenuLoad(id, saved, true), id))
        assertEquals(Row.Ready(inLibrary = false), SongLibrary.rowFor(MenuLoad(id, notSaved, true), id))
    }

    @Test
    fun rowIsHiddenWithoutAToggle() {
        assertEquals(Row.Hidden, SongLibrary.rowFor(MenuLoad(id, null, true), id))
        val noToggle = SongMenu(null, inLibrary = false, addToLibraryToken = null, removeFromLibraryToken = null)
        assertEquals(Row.Hidden, SongLibrary.rowFor(MenuLoad(id, noToggle, true), id))
    }

    @Test
    fun aTapSendsTheTokenForTheOtherState() {
        assertEquals("remove", SongLibrary.tokenToToggle(saved))
        assertEquals("add", SongLibrary.tokenToToggle(notSaved))
    }

    @Test
    fun toggledKeepsBothTokensSoTheNextTapGoesBack() {
        val after = SongLibrary.toggled(notSaved)
        assertTrue(after.inLibrary)
        assertEquals("remove", SongLibrary.tokenToToggle(after))
        assertEquals("add", SongLibrary.tokenToToggle(SongLibrary.toggled(after)))
    }

    @Test
    fun likeAddsOnlyWhenTheSettingIsOnAndTheSongIsNotSaved() {
        assertEquals("add", SongLibrary.addTokenAfterLike(settingOn = true, menu = notSaved))
        assertNull(SongLibrary.addTokenAfterLike(settingOn = false, menu = notSaved))
        assertNull(SongLibrary.addTokenAfterLike(settingOn = true, menu = saved))
        assertNull(SongLibrary.addTokenAfterLike(settingOn = true, menu = null))
    }

    @Test
    fun unlikeRemovesOnlyWhenTheSettingIsOnAndTheSongIsSaved() {
        assertEquals("remove", SongLibrary.removeTokenAfterUnlike(settingOn = true, menu = saved))
        // Setting off: the library is never touched.
        assertNull(SongLibrary.removeTokenAfterUnlike(settingOn = false, menu = saved))
        // Not in the library: nothing to do, and no error.
        assertNull(SongLibrary.removeTokenAfterUnlike(settingOn = true, menu = notSaved))
        assertNull(SongLibrary.removeTokenAfterUnlike(settingOn = true, menu = null))
    }

    @Test
    fun offeredOnlyForYouTubeMusicSongsWithAnAccount() {
        assertTrue(SongLibrary.offeredFor(song(), signedIn = true))
        assertFalse(SongLibrary.offeredFor(song(), signedIn = false))
        // A file on the device.
        assertFalse(SongLibrary.offeredFor(song(localUri = "content://media/1"), signedIn = true))
        // Tracks from other sources (Spotify, Plex, Jellyfin, addons) are keyed, not video ids.
        assertFalse(SongLibrary.offeredFor(song(videoId = "src:plex-1::12345"), signedIn = true))
        assertFalse(SongLibrary.offeredFor(song(videoId = "spotify:track:abc"), signedIn = true))
    }

    private fun queueRow(defaultIcon: String, toggledIcon: String, isToggled: Boolean? = null) = Json.parseToJsonElement(
        """
        {"contents":[{"playlistPanelVideoRenderer":{"videoId":"$id","menu":{"menuRenderer":{"items":[
          {"toggleMenuServiceItemRenderer":{
            "defaultIcon":{"iconType":"KEEP"},"toggledIcon":{"iconType":"KEEP_OFF"},
            "defaultServiceEndpoint":{"feedbackEndpoint":{"feedbackToken":"pin"}},
            "toggledServiceEndpoint":{"feedbackEndpoint":{"feedbackToken":"unpin"}}}},
          {"toggleMenuServiceItemRenderer":{
            "defaultIcon":{"iconType":"$defaultIcon"},"toggledIcon":{"iconType":"$toggledIcon"},${isToggled?.let { "\"isToggled\":$it," } ?: ""}
            "defaultServiceEndpoint":{"feedbackEndpoint":{"feedbackToken":"first"}},
            "toggledServiceEndpoint":{"feedbackEndpoint":{"feedbackToken":"second"}}}}
        ]}}}}]}
        """.trimIndent(),
    )

    @Test
    fun bookmarkIconsAreTheLibraryToggle() {
        // Not saved yet: "Save to library" (BOOKMARK_BORDER) leads.
        val notIn = InnertubeParser.parseSongMenu(queueRow("BOOKMARK_BORDER", "BOOKMARK"), id)!!
        assertFalse(notIn.inLibrary)
        assertEquals("first", notIn.addToLibraryToken)
        assertEquals("second", notIn.removeFromLibraryToken)
        // Saved: "Remove from library" (BOOKMARK) leads.
        val saved = InnertubeParser.parseSongMenu(queueRow("BOOKMARK", "BOOKMARK_BORDER"), id)!!
        assertTrue(saved.inLibrary)
        assertEquals("second", saved.addToLibraryToken)
        assertEquals("first", saved.removeFromLibraryToken)
    }

    @Test
    fun todaysMenusSayASavedSongWithIsToggled() {
        // As YouTube sends it now: "Save to library" always leads.
        val saved = InnertubeParser.parseSongMenu(queueRow("BOOKMARK_BORDER", "BOOKMARK", isToggled = true), id)!!
        assertTrue(saved.inLibrary)
        assertEquals("first", saved.addToLibraryToken)
        assertEquals("second", saved.removeFromLibraryToken)
        assertEquals("second", SongLibrary.tokenToToggle(saved))
        val notIn = InnertubeParser.parseSongMenu(queueRow("BOOKMARK_BORDER", "BOOKMARK", isToggled = false), id)!!
        assertFalse(notIn.inLibrary)
        assertEquals("first", SongLibrary.tokenToToggle(notIn))
    }

    @Test
    fun aFeedbackReplyThatWasNotProcessedIsAFailure() {
        assertTrue(InnertubeParser.feedbackProcessed(Json.parseToJsonElement("{\"feedbackResponses\":[{\"isProcessed\":true}]}")))
        assertFalse(InnertubeParser.feedbackProcessed(Json.parseToJsonElement("{\"feedbackResponses\":[{\"isProcessed\":false}]}")))
        // A 200 with no answer, or with one answer of two not processed, changed nothing for sure.
        assertFalse(InnertubeParser.feedbackProcessed(Json.parseToJsonElement("{}")))
        assertFalse(InnertubeParser.feedbackProcessed(Json.parseToJsonElement("{\"feedbackResponses\":[{\"isProcessed\":true},{\"isProcessed\":false}]}")))
        assertFalse(InnertubeParser.feedbackProcessed(Json.parseToJsonElement("{\"feedbackResponses\":[{}]}")))
        assertEquals(listOf("true", null), InnertubeParser.feedbackStatuses(Json.parseToJsonElement("{\"feedbackResponses\":[{\"isProcessed\":true},{}]}")))
    }

    @Test
    fun aChangeIsKeptOnlyWhenAFreshLookConfirmsIt() {
        assertTrue(SongLibrary.confirmed(wanted = true, after = saved))
        assertFalse(SongLibrary.confirmed(wanted = true, after = notSaved))
        assertTrue(SongLibrary.confirmed(wanted = false, after = notSaved))
        assertFalse(SongLibrary.confirmed(wanted = false, after = saved))
        // The look itself failed: the processed reply stands.
        assertTrue(SongLibrary.confirmed(wanted = true, after = null))
    }

    @Test
    fun olderLibraryIconsStillWork() {
        val notIn = InnertubeParser.parseSongMenu(queueRow("LIBRARY_ADD", "LIBRARY_SAVED"), id)!!
        assertFalse(notIn.inLibrary)
        assertEquals("first", notIn.addToLibraryToken)
    }

    @Test
    fun anUnlikeThatReadsNotSavedLooksOnceMore() {
        // YouTube's own save after a like can show late: an unlike that reads
        // "not saved" reads again before it leaves the song in the library.
        assertTrue(SongLibrary.lookAgain(liked = false, menu = notSaved))
        // Saved already: the removal goes at once.
        assertFalse(SongLibrary.lookAgain(liked = false, menu = saved))
        // A like acts on "not saved" (it adds the song): no wait.
        assertFalse(SongLibrary.lookAgain(liked = true, menu = notSaved))
        // No way to remove the song at all (an upload, a video): no wait.
        assertFalse(SongLibrary.lookAgain(liked = false, menu = notSaved.copy(removeFromLibraryToken = null)))
    }
}
