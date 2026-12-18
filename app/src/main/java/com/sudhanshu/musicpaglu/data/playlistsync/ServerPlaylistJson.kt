package com.sudhanshu.musicpaglu.data.playlistsync

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.net.URLEncoder

/*
 * What Plex and Jellyfin are sent to change a playlist, and what is read back.
 * Pure, so each shape is tested with a small sample.
 */

private fun parsed(text: String): JsonObject? = runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull()

private fun JsonObject.text(key: String): String? =
    (this[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.contentOrNull?.takeIf { it.isNotBlank() }

private fun JsonObject.rows(key: String): List<JsonObject> = (this[key] as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

private fun plexRows(text: String): List<JsonObject> =
    (parsed(text)?.get("MediaContainer") as? JsonObject)?.rows("Metadata").orEmpty()

private fun plexUri(server: String, ratingKeys: List<String>): String = URLEncoder.encode(
    "server://$server/com.plexapp.plugins.library/library/metadata/${ratingKeys.joinToString(",")}",
    "UTF-8",
)

fun plexCreatePath(server: String, name: String, ratingKeys: List<String>): String =
    "/playlists?type=audio&smart=0&title=${URLEncoder.encode(name, "UTF-8")}&uri=${plexUri(server, ratingKeys)}"

fun plexAddPath(server: String, playlistId: String, ratingKeys: List<String>): String =
    "/playlists/$playlistId/items?uri=${plexUri(server, ratingKeys)}"

fun plexCreatedKey(text: String): String? = plexRows(text).firstOrNull()?.text("ratingKey")

/** A Plex playlist's rows: `playlistItemID` is the row, `ratingKey` the song. */
fun parsePlexEntries(text: String): List<RemoteEntry> {
    // An answer that is not Plex's is a failure, not an empty playlist.
    require(parsed(text)?.get("MediaContainer") is JsonObject) { "Not a Plex answer" }
    return plexRows(text).mapNotNull { row ->
        RemoteEntry(row.text("playlistItemID") ?: return@mapNotNull null, row.text("ratingKey") ?: return@mapNotNull null)
    }
}

fun jellyfinCreateBody(name: String, itemIds: List<String>, userId: String): String = buildJsonObject {
    put("Name", name)
    putJsonArray("Ids") { itemIds.forEach { add(it) } }
    put("UserId", userId)
    put("MediaType", "Audio")
}.toString()

fun jellyfinCreatedId(text: String): String? = parsed(text)?.text("Id")

/** A Jellyfin playlist's rows: `PlaylistItemId` is the row, `Id` the song. */
fun parseJellyfinEntries(text: String): List<RemoteEntry> {
    val root = requireNotNull(parsed(text)?.takeIf { it["Items"] is JsonArray }) { "Not a Jellyfin answer" }
    return root.rows("Items").mapNotNull { row ->
        RemoteEntry(row.text("PlaylistItemId") ?: return@mapNotNull null, row.text("Id") ?: return@mapNotNull null)
    }
}
