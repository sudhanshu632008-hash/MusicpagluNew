package com.sudhanshu.musicpaglu.data.jellyfin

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
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset

/** Who signed in, as `/Users/AuthenticateByName` answers. */
data class JellyfinAuthResult(val token: String, val userId: String, val userName: String, val serverId: String?) {
    // The token never goes into a log line by way of a data class's toString.
    override fun toString(): String = "JellyfinAuthResult(userId=$userId, serverId=$serverId)"
}

/** `/System/Info/Public`: enough to know a Jellyfin server answered, and its name. */
data class JellyfinServerInfo(val id: String, val name: String, val version: String?)

/** A Quick Connect request: the [code] the listener types, the [secret] Dial asks with. */
data class JellyfinQuickConnect(val secret: String, val code: String, val authenticated: Boolean) {
    override fun toString(): String = "JellyfinQuickConnect(code=$code, authenticated=$authenticated)"
}

/** A library (a "view") on the server. Only music ones are offered. */
data class JellyfinView(val id: String, val name: String)

/** A playlist; [artTag] is its own picture's tag, null when it has none. */
data class JellyfinPlaylist(val id: String, val name: String, val count: Int, val artTag: String?)

/**
 * One page of a listing: the rows Dial keeps, how many the whole listing
 * has, and how many rows the page had before any were left out ([rows]),
 * which is what tells a short page (the last) from a filtered one.
 */
data class JellyfinPage<T>(val items: List<T>, val total: Int, val rows: Int = items.size)

/**
 * A track as Dial keeps it: what the Library shows and what playing it
 * needs. Short names: a big library is kept on disk like this.
 */
@Serializable
data class JellyfinTrack(
    @SerialName("i") val id: String,
    @SerialName("t") val title: String,
    @SerialName("a") val artist: String,
    @SerialName("al") val album: String? = null,
    @SerialName("aa") val albumArtist: String? = null,
    @SerialName("d") val ticks: Long? = null,
    /** The item whose picture is the cover (the album, when it has one), and its tag. */
    @SerialName("ai") val artItem: String? = null,
    @SerialName("at") val artTag: String? = null,
    @SerialName("n") val index: Int? = null,
    @SerialName("ad") val addedAt: Long? = null,
)

/**
 * Jellyfin's JSON answers, read into the shapes above. Pure: no network, no
 * Android, so every shape is tested with small samples.
 *
 * Lenient on purpose: a field that is missing, null or of another type is
 * left out, never a crash. Servers differ by version and by what their
 * files are tagged with.
 */
object JellyfinJson {
    val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    fun parseAuth(text: String): JellyfinAuthResult {
        val obj = parse(text) ?: error("Not a sign-in answer")
        val user = obj.obj("User")
        val token = obj.str("AccessToken")?.takeIf { it.isNotBlank() } ?: error("No access token")
        val userId = user?.str("Id") ?: error("No user")
        return JellyfinAuthResult(
            token = token,
            userId = userId,
            userName = user.str("Name").orEmpty(),
            serverId = obj.str("ServerId") ?: user.str("ServerId"),
        )
    }

    fun parseServerInfo(text: String): JellyfinServerInfo? {
        val obj = parse(text) ?: return null
        val id = obj.str("Id")?.takeIf { it.isNotBlank() } ?: return null
        return JellyfinServerInfo(id = id, name = obj.str("ServerName")?.takeIf { it.isNotBlank() } ?: "Jellyfin", version = obj.str("Version"))
    }

    fun parseQuickConnect(text: String): JellyfinQuickConnect? {
        val obj = parse(text) ?: return null
        return JellyfinQuickConnect(
            secret = obj.str("Secret") ?: return null,
            code = obj.str("Code").orEmpty(),
            authenticated = obj.bool("Authenticated") ?: false,
        )
    }

    /** `true` or `false` as a bare JSON value. */
    fun parseBool(text: String): Boolean = runCatching {
        (json.parseToJsonElement(text) as? JsonPrimitive)?.booleanOrNull
    }.getOrNull() ?: false

    /** The music libraries among a user's views. */
    fun parseMusicViews(text: String): List<JellyfinView> =
        items(parse(text)).mapNotNull { obj ->
            if (obj.str("CollectionType")?.equals("music", ignoreCase = true) != true) return@mapNotNull null
            JellyfinView(id = obj.str("Id") ?: return@mapNotNull null, name = obj.str("Name").orEmpty())
        }

    fun parseTracks(text: String): JellyfinPage<JellyfinTrack> {
        val root = parse(text)
        val rows = items(root)
        val tracks = rows.mapNotNull(::trackOf)
        return JellyfinPage(tracks, root?.long("TotalRecordCount")?.toInt() ?: rows.size, rows.size)
    }

    fun parsePlaylists(text: String): JellyfinPage<JellyfinPlaylist> {
        val root = parse(text)
        val rows = items(root)
        val lists = rows.mapNotNull { obj ->
            if (obj.str("Type")?.let { it != "Playlist" } == true) return@mapNotNull null
            // A playlist of videos or photos is not offered.
            val media = obj.str("MediaType")
            if (media != null && media != "Audio" && media != "Unknown") return@mapNotNull null
            val id = obj.str("Id") ?: return@mapNotNull null
            JellyfinPlaylist(
                id = id,
                name = obj.str("Name").orEmpty(),
                count = obj.long("ChildCount")?.toInt() ?: 0,
                artTag = obj.obj("ImageTags")?.str("Primary")?.takeIf { it.isNotBlank() },
            )
        }
        return JellyfinPage(lists, root?.long("TotalRecordCount")?.toInt() ?: rows.size, rows.size)
    }

    private fun trackOf(obj: JsonObject): JellyfinTrack? {
        if (obj.str("Type")?.let { it != "Audio" } == true) return null
        val id = obj.str("Id")?.takeIf { it.isNotBlank() } ?: return null
        val artists = obj.strings("Artists").ifEmpty { obj.names("ArtistItems") }
        val albumArtist = obj.str("AlbumArtist")?.takeIf { it.isNotBlank() }
            ?: obj.names("AlbumArtists").firstOrNull()
        val albumId = obj.str("AlbumId")?.takeIf { it.isNotBlank() }
        val albumTag = obj.str("AlbumPrimaryImageTag")?.takeIf { it.isNotBlank() }
        val ownTag = obj.obj("ImageTags")?.str("Primary")?.takeIf { it.isNotBlank() }
        // The album's picture first: one cover per album, loaded once.
        val (artItem, artTag) = when {
            albumId != null && albumTag != null -> albumId to albumTag
            ownTag != null -> id to ownTag
            else -> null to null
        }
        return JellyfinTrack(
            id = id,
            title = obj.str("Name")?.takeIf { it.isNotBlank() } ?: "Unknown",
            artist = artists.joinToString(", ").ifBlank { albumArtist ?: "Unknown Artist" },
            album = obj.str("Album")?.takeIf { it.isNotBlank() },
            albumArtist = albumArtist,
            ticks = obj.long("RunTimeTicks")?.takeIf { it > 0 },
            artItem = artItem,
            artTag = artTag,
            index = obj.long("IndexNumber")?.toInt(),
            addedAt = obj.str("DateCreated")?.let(::epochSeconds),
        )
    }

    /** The row Dial's lists and player use for [track] on [serverId]. */
    fun songOf(track: JellyfinTrack, serverId: String, browseId: String = JellyfinConfig.BROWSE_ID): Song = Song(
        videoId = JellyfinConfig.idFor(serverId, track.id),
        title = track.title,
        artist = track.artist,
        thumbnailUrl = JellyfinConfig.artUrl(serverId, track.artItem, track.artTag),
        durationText = JellyfinConfig.durationText(track.ticks),
        albumName = track.album,
        localUri = JellyfinConfig.uriFor(serverId, track.id),
        localDateAddedSeconds = track.addedAt,
        trackNumber = track.index,
        playbackSource = "Jellyfin",
        playbackSourceType = PlaybackSourceType.BROWSE,
        playbackSourceId = browseId,
    )

    /** Jellyfin's dates ("2023-01-05T12:34:56.1234567Z", with or without a zone) as epoch seconds. */
    fun epochSeconds(text: String): Long? {
        val value = text.trim().takeIf { it.isNotEmpty() } ?: return null
        return runCatching { Instant.parse(value).epochSecond }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(value).toEpochSecond() }.getOrNull()
            ?: runCatching { LocalDateTime.parse(value).toEpochSecond(ZoneOffset.UTC) }.getOrNull()
    }

    private fun parse(text: String): JsonObject? =
        runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()

    private fun items(root: JsonObject?): List<JsonObject> =
        (root?.get("Items") as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }

    private fun JsonObject.obj(name: String): JsonObject? = this[name] as? JsonObject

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
        return value.booleanOrNull
    }

    private fun JsonObject.strings(name: String): List<String> =
        (this[name] as? JsonArray).orEmpty().mapNotNull { element ->
            (element as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content?.takeIf { it.isNotBlank() }
        }

    /** The names of a list of `{ "Name": …, "Id": … }`. */
    private fun JsonObject.names(name: String): List<String> =
        (this[name] as? JsonArray).orEmpty().mapNotNull { element: JsonElement ->
            (element as? JsonObject)?.str("Name")?.takeIf { it.isNotBlank() }
        }
}
