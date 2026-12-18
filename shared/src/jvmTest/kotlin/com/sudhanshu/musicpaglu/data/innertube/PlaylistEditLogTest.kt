package com.sudhanshu.musicpaglu.data.innertube

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.sudhanshu.musicpaglu.data.isPermissionDenied
import com.sudhanshu.musicpaglu.data.model.AccountChannel
import com.sudhanshu.musicpaglu.data.ownerChannel

/** What the session log says about a playlist edit and about who may edit a playlist. */
class PlaylistEditLogTest {

    @Test
    fun anEditsToastIsReadFromItsActions() {
        val refused = Json.parseToJsonElement(
            """
            { "status": "STATUS_FAILED",
              "actions": [ { "addToToastAction": { "item": { "notificationActionRenderer": {
                "responseText": { "runs": [ { "text": "This playlist " }, { "text": "can't be edited" } ] } } } } } ] }
            """,
        ).jsonObject
        assertEquals("This playlist can't be edited", InnertubeParser.playlistEditToast(refused))

        val simple = Json.parseToJsonElement(
            """{ "actions": [ { "openPopupAction": { "popup": { "notificationActionRenderer": { "responseText": { "simpleText": "Saved to Random music" } } } } } ] }""",
        ).jsonObject
        assertEquals("Saved to Random music", InnertubeParser.playlistEditToast(simple))
    }

    @Test
    fun anEditWithNothingToSayHasNoToast() {
        assertNull(InnertubeParser.playlistEditToast(Json.parseToJsonElement("""{ "status": "STATUS_SUCCEEDED" }""").jsonObject))
        assertNull(InnertubeParser.playlistEditToast(Json.parseToJsonElement("""{ "actions": [] }""").jsonObject))
    }

    @Test
    fun theOwnerCluesNameTheHeaderItsIconsAndSave() {
        val editable = Json.parseToJsonElement("""{ "header": { "musicEditablePlaylistDetailHeaderRenderer": {} } }""")
        assertEquals("header=editable", InnertubeParser.playlistOwnerClues(editable))

        val shared = Json.parseToJsonElement(
            """
            { "header": { "musicResponsiveHeaderRenderer": {
                "buttons": [ { "menuRenderer": { "items": [
                  { "menuNavigationItemRenderer": { "icon": { "iconType": "SHARE" } } },
                  { "menuNavigationItemRenderer": { "icon": { "iconType": "EDIT" } } } ] } } ] } } }
            """,
        )
        assertEquals("header=responsive icons=SHARE,EDIT save=false by=none rowEdit=0/0", InnertubeParser.playlistOwnerClues(shared))

        assertEquals("header=none", InnertubeParser.playlistOwnerClues(Json.parseToJsonElement("{}")))
    }

    @Test
    fun aToastIsItsMessageWithoutItsButton() {
        val saved = Json.parseToJsonElement(
            """
            { "status": "STATUS_SUCCEEDED",
              "actions": [ { "addToToastAction": { "item": { "notificationActionRenderer": {
                "responseText": { "runs": [ { "text": "Saved to Ambient" } ] },
                "actionButton": { "buttonRenderer": { "text": { "runs": [ { "text": "Change" } ] } } } } } } } ] }
            """,
        ).jsonObject
        assertEquals("Saved to Ambient", InnertubeParser.playlistEditToast(saved))
    }

    private fun row(id: String, setVideoId: String?, removable: Boolean) = """
        { "musicResponsiveListItemRenderer": {
            ${if (setVideoId != null) "\"playlistItemData\": { \"videoId\": \"$id\", \"playlistSetVideoId\": \"$setVideoId\" }," else ""}
            "menu": { "menuRenderer": { "items": [
              { "menuServiceItemRenderer": { "icon": { "iconType": "QUEUE_PLAY_NEXT" } } }
              ${if (removable) ", { \"menuServiceItemRenderer\": { \"icon\": { \"iconType\": \"REMOVE_FROM_PLAYLIST\" }, \"serviceEndpoint\": { \"playlistEditEndpoint\": { \"playlistId\": \"PLx\" } } } }" else ""}
            ] } } } }
    """

    @Test
    fun rowsOfferingRemoveAreCountedAndOnlyThoseWithAnEntryId() {
        val editable = Json.parseToJsonElement("""{ "contents": [ ${row("a", "s1", true)}, ${row("b", "s2", true)} ] }""")
        assertEquals(2 to 2, InnertubeParser.playlistRowsEditable(editable))
        val foreign = Json.parseToJsonElement("""{ "contents": [ ${row("a", "s1", false)}, ${row("b", null, true)} ] }""")
        assertEquals(0 to 2, InnertubeParser.playlistRowsEditable(foreign))
    }

    @Test
    fun theMakerIsTheStrapline() {
        val page = Json.parseToJsonElement(
            """{ "header": { "musicResponsiveHeaderRenderer": { "straplineTextOne": { "runs": [ { "text": "shteeeb" } ] } } } }""",
        )
        assertEquals("shteeeb", InnertubeParser.playlistOwnerName(page))
        assertNull(InnertubeParser.playlistOwnerName(Json.parseToJsonElement("{}")))
    }

    private fun channel(name: String, handle: String, pageId: String?) =
        AccountChannel(name, handle, null, pageId, "sync-$name", activeOnWeb = false)

    @Test
    fun aRefusedEditGoesAsTheMakersChannelOnlyWhenItIsOneOfThisLogins() {
        val mine = channel("Stephen Kirby", "@stephenkirby1238", pageId = null)
        val brand = channel("shteeeb", "@shteeeb", pageId = "1234")
        val channels = listOf(mine, brand)
        // Acting as the login's own channel; the playlist is the brand channel's.
        assertEquals(brand, ownerChannel(channels, listOf("shteeeb", "127 tracks"), activePageId = null))
        // By handle as well as by name.
        assertEquals(brand, ownerChannel(channels, listOf("@shteeeb"), activePageId = null))
        // Never the channel already acting: that is the one refused.
        assertNull(ownerChannel(channels, listOf("Stephen Kirby"), activePageId = null))
        // A stranger's playlist: no channel of this login to send it as.
        assertNull(ownerChannel(channels, listOf("Someone Else"), activePageId = null))
        assertNull(ownerChannel(channels, emptyList(), activePageId = null))
    }

    @Test
    fun youTubesRefusalIsToldFromOtherFailures() {
        assertTrue(
            Exception("POST https://music.youtube.com/youtubei/v1/browse/edit_playlist 403, status \"PERMISSION_DENIED\"")
                .isPermissionDenied(),
        )
        assertTrue(Exception("HTTP 403").isPermissionDenied())
        assertFalse(Exception("HTTP 500 after 4030 ms").isPermissionDenied())
        assertFalse(Exception("timeout").isPermissionDenied())
    }
}
