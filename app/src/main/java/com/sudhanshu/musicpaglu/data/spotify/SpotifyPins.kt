package com.sudhanshu.musicpaglu.data.spotify

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.put

/*
 * The Spotify playlists pinned to the Playlists page are saved with their
 * name, owner and cover, so the page draws them without Spotify. Which are
 * pinned, and in what order, is the same setting as for the other playlists
 * (AppSettings.pinnedPlaylists); this is the text of the setting beside it.
 */

fun encodeSpotifyPins(playlists: List<SpotifyPlaylist>): String = buildJsonArray {
    playlists.forEach { playlist ->
        add(
            buildJsonObject {
                put("id", playlist.id)
                put("n", playlist.name)
                playlist.owner?.let { put("o", it) }
                playlist.imageUrl?.let { put("i", it) }
            },
        )
    }
}.toString()

/** The playlists in [text]; none when it is missing or damaged. */
fun decodeSpotifyPins(text: String?): List<SpotifyPlaylist> {
    if (text.isNullOrBlank()) return emptyList()
    return runCatching {
        Json.parseToJsonElement(text).jsonArray.mapNotNull { element ->
            val o = element as? JsonObject ?: return@mapNotNull null
            fun field(key: String) = (o[key] as? JsonPrimitive)?.contentOrNull
            SpotifyPlaylist(
                id = field("id")?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null,
                name = field("n").orEmpty(),
                owner = field("o"),
                imageUrl = field("i"),
            )
        }
    }.getOrDefault(emptyList())
}

/**
 * Whether [id] can join the [pinned] playlists, with [max] of each kind.
 * Spotify playlists are counted apart, so a page whose pins are all taken by
 * the others can still pin them.
 */
fun hasPinRoom(pinned: List<String>, id: String, max: Int): Boolean {
    val spotify = id.startsWith(SPOTIFY_PAGE_PREFIX)
    return pinned.count { it.startsWith(SPOTIFY_PAGE_PREFIX) == spotify } < max
}
