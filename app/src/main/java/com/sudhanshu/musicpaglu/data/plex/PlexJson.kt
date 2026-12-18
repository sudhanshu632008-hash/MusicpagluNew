package com.sudhanshu.musicpaglu.data.plex

import com.sudhanshu.musicpaglu.data.model.PlaybackSourceType
import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/** A PIN asked of plex.tv: the listener signs in against [code]; [authToken] is set once they have. */
data class PlexPin(val id: Long, val code: String, val authToken: String?, val expiresInSeconds: Long?)

data class PlexConnection(
    val uri: String,
    val protocol: String,
    val local: Boolean,
    val relay: Boolean,
)

/** A Plex Media Server the account can reach, with its own token for calls to it. */
data class PlexServer(
    val id: String,
    val name: String,
    val accessToken: String,
    val owned: Boolean,
    val connections: List<PlexConnection>,
) {
    // A token never goes into a log line by way of a data class's toString.
    override fun toString(): String = "PlexServer(id=$id, name=$name, connections=${connections.size})"
}

/** A music library on the server (`type` "artist" in Plex's words). */
data class PlexSection(val key: String, val title: String)

data class PlexPlaylist(val ratingKey: String, val title: String, val count: Int, val thumb: String?)

/** One page of a listing: its rows and how many the whole listing has. */
data class PlexPage<T>(val items: List<T>, val totalSize: Int)

/**
 * A track as Dial keeps it: what the Library shows and what playing it
 * needs. Short names: a 20,000-track library is kept on disk like this.
 */
@Serializable
data class PlexTrack(
    @SerialName("k") val ratingKey: String,
    @SerialName("t") val title: String,
    @SerialName("a") val artist: String,
    @SerialName("al") val album: String? = null,
    @SerialName("aa") val albumArtist: String? = null,
    @SerialName("d") val durationMs: Long? = null,
    @SerialName("th") val thumb: String? = null,
    @SerialName("n") val index: Int? = null,
    @SerialName("ad") val addedAt: Long? = null,
    @SerialName("p") val partKey: String? = null,
    /** The listener's stars, 0 to 10 (Plexamp's like is 10). Only read for "Sync likes to library". */
    @SerialName("r") val userRating: Double? = null,
)

/**
 * Plex's JSON answers, read into the shapes above. Pure: no network, no
 * Android, so every shape is tested with small samples.
 *
 * Plex writes numbers as strings in some fields and as numbers in others
 * (a rating key is either, depending on the server's version), so every
 * read takes both.
 */
object PlexJson {
    val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    fun parsePin(text: String): PlexPin {
        val obj = json.parseToJsonElement(text).asObject() ?: error("Not a PIN")
        return PlexPin(
            id = obj.long("id") ?: error("PIN without an id"),
            code = obj.str("code") ?: error("PIN without a code"),
            authToken = obj.str("authToken")?.takeIf { it.isNotBlank() },
            expiresInSeconds = obj.long("expiresIn"),
        )
    }

    /** The servers among an account's resources; players and other devices are left out. */
    fun parseResources(text: String): List<PlexServer> {
        val array = json.parseToJsonElement(text) as? JsonArray ?: return emptyList()
        return array.mapNotNull { element ->
            val obj = element.asObject() ?: return@mapNotNull null
            val provides = obj.str("provides").orEmpty().split(',').map { it.trim() }
            if ("server" !in provides) return@mapNotNull null
            val id = obj.str("clientIdentifier") ?: return@mapNotNull null
            val token = obj.str("accessToken") ?: return@mapNotNull null
            PlexServer(
                id = id,
                name = obj.str("name") ?: id,
                accessToken = token,
                owned = obj.bool("owned") ?: false,
                connections = (obj["connections"] as? JsonArray).orEmpty().mapNotNull { c ->
                    val conn = c.asObject() ?: return@mapNotNull null
                    PlexConnection(
                        uri = conn.str("uri")?.trimEnd('/') ?: return@mapNotNull null,
                        protocol = conn.str("protocol").orEmpty(),
                        local = conn.bool("local") ?: false,
                        relay = conn.bool("relay") ?: false,
                    )
                },
            )
        }
    }

    /**
     * The order a server's addresses are tried in: on the same network first,
     * then over the internet, the relay last (it is slow and capped). Only
     * HTTPS, which Plex gives every server as a `plex.direct` name, so the app
     * never needs to speak plain http.
     */
    fun connectionOrder(connections: List<PlexConnection>): List<PlexConnection> =
        connections
            .filter { it.uri.startsWith("https://", ignoreCase = true) }
            .sortedBy { c ->
                when {
                    c.relay -> 2
                    c.local -> 0
                    else -> 1
                }
            }

    fun parseIdentity(text: String): String? =
        container(text)?.str("machineIdentifier")

    fun parseSections(text: String): List<PlexSection> =
        (container(text)?.get("Directory") as? JsonArray).orEmpty().mapNotNull { element ->
            val obj = element.asObject() ?: return@mapNotNull null
            if (obj.str("type") != "artist") return@mapNotNull null
            PlexSection(key = obj.str("key") ?: return@mapNotNull null, title = obj.str("title").orEmpty())
        }

    fun parseTracks(text: String): PlexPage<PlexTrack> {
        val root = container(text) ?: return PlexPage(emptyList(), 0)
        val items = (root["Metadata"] as? JsonArray).orEmpty().mapNotNull { trackOf(it.asObject()) }
        return PlexPage(items, root.long("totalSize")?.toInt() ?: root.long("size")?.toInt() ?: items.size)
    }

    fun parsePlaylists(text: String): PlexPage<PlexPlaylist> {
        val root = container(text) ?: return PlexPage(emptyList(), 0)
        val items = (root["Metadata"] as? JsonArray).orEmpty().mapNotNull { element ->
            val obj = element.asObject() ?: return@mapNotNull null
            if (obj.str("playlistType")?.let { it != "audio" } == true) return@mapNotNull null
            PlexPlaylist(
                ratingKey = obj.str("ratingKey") ?: return@mapNotNull null,
                title = obj.str("title").orEmpty(),
                count = obj.long("leafCount")?.toInt() ?: 0,
                thumb = obj.str("composite") ?: obj.str("thumb"),
            )
        }
        return PlexPage(items, root.long("totalSize")?.toInt() ?: items.size)
    }

    private fun trackOf(obj: JsonObject?): PlexTrack? {
        obj ?: return null
        if (obj.str("type")?.let { it != "track" } == true) return null
        val key = obj.str("ratingKey") ?: return null
        val albumArtist = obj.str("grandparentTitle")?.takeIf { it.isNotBlank() }
        // A track whose own artist differs from the album's names it here.
        val artist = obj.str("originalTitle")?.takeIf { it.isNotBlank() } ?: albumArtist
        val media = (obj["Media"] as? JsonArray)?.firstOrNull()?.asObject()
        val part = (media?.get("Part") as? JsonArray)?.firstOrNull()?.asObject()
        return PlexTrack(
            ratingKey = key,
            title = obj.str("title")?.takeIf { it.isNotBlank() } ?: "Unknown",
            artist = artist ?: "Unknown Artist",
            album = obj.str("parentTitle")?.takeIf { it.isNotBlank() },
            albumArtist = albumArtist,
            durationMs = obj.long("duration") ?: media?.long("duration"),
            // The album's picture first: one cover per album, loaded once.
            thumb = obj.str("parentThumb") ?: obj.str("thumb") ?: obj.str("grandparentThumb"),
            index = obj.long("index")?.toInt(),
            addedAt = obj.long("addedAt"),
            partKey = part?.str("key"),
            userRating = obj.str("userRating")?.toDoubleOrNull(),
        )
    }

    /** Four stars or more: a Plexamp like is five. */
    const val LIKED_RATING = 8.0

    /** Whether the listener likes [track] in Plex. */
    fun liked(track: PlexTrack): Boolean = (track.userRating ?: 0.0) >= LIKED_RATING

    /** The row Dial's lists and player use for [track] on [serverId]. */
    fun songOf(track: PlexTrack, serverId: String, browseId: String = PlexConfig.BROWSE_ID): Song = Song(
        videoId = PlexConfig.idFor(serverId, track.ratingKey),
        title = track.title,
        artist = track.artist,
        thumbnailUrl = PlexConfig.artUrl(serverId, track.thumb),
        durationText = PlexConfig.durationText(track.durationMs),
        albumName = track.album,
        localUri = PlexConfig.uriFor(serverId, track.ratingKey),
        localDateAddedSeconds = track.addedAt,
        trackNumber = track.index,
        playbackSource = "Plex",
        playbackSourceType = PlaybackSourceType.BROWSE,
        playbackSourceId = browseId,
    )

    private fun container(text: String): JsonObject? =
        json.parseToJsonElement(text).asObject()?.get("MediaContainer")?.asObject()

    private fun JsonElement.asObject(): JsonObject? = this as? JsonObject

    private fun JsonObject.str(name: String): String? {
        val value = this[name] as? JsonPrimitive ?: return null
        if (value is JsonNull) return null
        return value.content
    }

    private fun JsonObject.long(name: String): Long? {
        val value = this[name] as? JsonPrimitive ?: return null
        if (value is JsonNull) return null
        return value.longOrNull ?: value.content.toDoubleOrNull()?.toLong()
    }

    private fun JsonObject.bool(name: String): Boolean? {
        val value = this[name] as? JsonPrimitive ?: return null
        if (value is JsonNull) return null
        return value.booleanOrNull ?: when (value.content) {
            "1" -> true
            "0" -> false
            else -> null
        }
    }
}
