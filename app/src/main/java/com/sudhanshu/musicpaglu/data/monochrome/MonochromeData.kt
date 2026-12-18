package com.sudhanshu.musicpaglu.data.monochrome

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * The network-free half of the Monochrome sync: reading the data server's
 * `/api/sync` answer, building the items Monochrome's own web app stores, and
 * merging into a fresh copy before a write.
 *
 * The data server's `PATCH /api/sync` replaces a whole field (`library` or
 * `userPlaylists`). A merge that drops a key here deletes it from the
 * listener's account. So every merge works on the fresh answer as it came,
 * keeps every key it does not touch, and [lostKeys] checks the result before
 * anything is sent.
 *
 * The item shapes copy `_minifyItem('track', …)` and `syncUserPlaylist` in
 * Monochrome's js/accounts/pocketbase.js, and `normalizeTracksTrack` in
 * js/tracks-api.js for the fields a search row carries.
 */
internal object MonochromeData {

    val json = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = true }

    /** The parts of one `GET /api/sync` answer that the sync reads and writes. */
    data class Snapshot(
        val raw: String,
        val library: JsonObject,
        val userPlaylists: JsonObject,
    ) {
        val trackIds: Set<String> get() = trackIdsOf(library)
    }

    /**
     * One row of `tracks.monochrome.st/search/tracks`: what the sync needs
     * to match it and to store it.
     */
    data class SearchRow(
        val id: String,
        val title: String,
        val artistIds: List<String>,
        val artistNames: List<String>,
        val releaseId: String?,
        val artwork: String?,
        val explicit: Boolean,
        val durationSec: Int?,
        val isrc: String?,
        val albumTitle: String?,
    ) {
        val artist: String get() = artistNames.joinToString(", ")
    }

    /** Thrown when an answer cannot be read safely; nothing is written after one. */
    class UnreadableAnswer(message: String) : Exception(message)

    // ---- Reading ---------------------------------------------------------

    /**
     * Reads a `GET /api/sync` answer. A field that is missing is empty; a
     * field that is there but does not read as an object is an error, because
     * writing back an empty object in its place would delete it.
     */
    fun parseSnapshot(raw: String): Snapshot {
        val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
            ?: throw UnreadableAnswer("Monochrome sent an answer that is not JSON")
        return Snapshot(
            raw = raw,
            library = objectField(root, "library"),
            userPlaylists = objectField(root, "userPlaylists"),
        )
    }

    private fun objectField(root: JsonObject, name: String): JsonObject {
        val value = root[name] ?: return JsonObject(emptyMap())
        return when (value) {
            is JsonNull -> JsonObject(emptyMap())
            is JsonObject -> value
            // Older records keep the field as a JSON string (see safeParseInternal).
            is JsonPrimitive -> {
                val text = value.contentOrNull.orEmpty()
                if (text.isBlank()) {
                    JsonObject(emptyMap())
                } else {
                    runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
                        ?: throw UnreadableAnswer("Monochrome's $name field cannot be read")
                }
            }
            else -> throw UnreadableAnswer("Monochrome's $name field cannot be read")
        }
    }

    /** The keys of `library.tracks`: the liked songs' track ids. */
    fun trackIdsOf(library: JsonObject): Set<String> =
        (library["tracks"] as? JsonObject)?.keys.orEmpty()

    /** The stored track [id] in [library], or null. */
    fun trackOf(library: JsonObject, id: String): JsonObject? =
        (library["tracks"] as? JsonObject)?.get(id) as? JsonObject

    /** The playlist [id] in [userPlaylists], or null. */
    fun playlistOf(userPlaylists: JsonObject, id: String): JsonObject? =
        userPlaylists[id] as? JsonObject

    /** The rows of a `/search/tracks` answer that can be stored. */
    fun searchRows(text: String): List<SearchRow> {
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return emptyList()
        val tracks = root["tracks"] as? JsonArray ?: return emptyList()
        return tracks.mapNotNull { element ->
            val row = element as? JsonObject ?: return@mapNotNull null
            if ((row["playable"] as? JsonPrimitive)?.booleanOrNull == false) return@mapNotNull null
            val id = row.text("trackId") ?: row.text("id") ?: return@mapNotNull null
            val title = row.text("title")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val duration = (row["duration"] as? JsonPrimitive)?.longOrNull
                ?.takeIf { it > 0 }
                // Milliseconds now; older answers gave seconds (as normalizeTracksTrack reads it).
                ?.let { if (it > 1000) Math.round(it / 1000.0) else it }
                ?.toInt()
            SearchRow(
                id = id,
                title = title,
                artistIds = row.texts("artistIds"),
                artistNames = row.texts("artistNames"),
                releaseId = row.text("releaseId")?.takeIf { it.isNotBlank() },
                artwork = (row.text("artwork") ?: row.text("cover"))?.takeIf { it.startsWith("https://") },
                explicit = (row["explicit"] as? JsonPrimitive)?.booleanOrNull == true,
                durationSec = duration,
                isrc = row.text("isrc")?.takeIf { it.isNotBlank() },
                albumTitle = (row.text("albumTitle") ?: row.text("releaseTitle"))?.takeIf { it.isNotBlank() },
            )
        }
    }

    // ---- Building items ----------------------------------------------------

    /**
     * A liked track as Monochrome's web app stores it: `_minifyItem('track',
     * normalizeTracksTrack(row))`, with [addedAt] in milliseconds.
     */
    fun minifiedTrack(row: SearchRow, addedAt: Long): JsonObject {
        val leadId = row.artistIds.firstOrNull().orEmpty()
        val leadName = row.artistNames.firstOrNull() ?: "Unknown Artist"
        val names = row.artistNames.ifEmpty { listOf(leadName) }
        return buildJsonObject {
            put("id", row.id)
            put("addedAt", addedAt)
            put("title", row.title)
            put("duration", row.durationSec?.let { JsonPrimitive(it) } ?: JsonNull)
            put("explicit", row.explicit)
            put("artist", buildJsonObject {
                put("id", leadId)
                put("artistId", leadId)
                put("tracksArtistId", leadId)
                put("name", leadName)
                put("avatar", JsonNull)
                put("picture", JsonNull)
                put("provider", "tracks")
                put("_href", if (leadId.isNotEmpty()) "/artist/$leadId" else "")
            })
            put("artists", buildJsonArray {
                names.forEachIndexed { index, name ->
                    add(buildJsonObject {
                        put("id", row.artistIds.getOrNull(index).orEmpty())
                        put("name", name)
                    })
                }
            })
            put("album", buildJsonObject {
                put("id", row.releaseId.orEmpty())
                put("title", row.albumTitle?.let { JsonPrimitive(it) } ?: JsonNull)
                put("cover", row.artwork?.let { JsonPrimitive(it) } ?: JsonNull)
                put("releaseDate", JsonNull)
                put("vibrantColor", JsonNull)
                put("artist", JsonNull)
                put("numberOfTracks", JsonNull)
            })
            put("copyright", JsonNull)
            put("isrc", row.isrc?.let { JsonPrimitive(it) } ?: JsonNull)
            put("trackNumber", 1)
            put("streamStartDate", JsonNull)
            put("version", JsonNull)
            put("mixes", JsonNull)
            put("isPodcast", JsonNull)
            put("enclosureUrl", JsonNull)
            put("enclosureType", JsonNull)
            put("enclosureLength", JsonNull)
        }
    }

    /** A user playlist as `syncUserPlaylist` stores it, holding [tracks] (each from [minifiedTrack]). */
    fun userPlaylist(id: String, name: String, tracks: List<JsonObject>, now: Long): JsonObject =
        buildJsonObject {
            put("id", id)
            put("name", name)
            put("cover", JsonNull)
            put("tracks", JsonArray(tracks))
            put("createdAt", now)
            put("updatedAt", now)
            put("numberOfTracks", tracks.size)
            put("images", coversOf(tracks))
            put("isPublic", false)
        }

    /** Up to four distinct album covers, as the web app shows on a playlist with no cover. */
    private fun coversOf(tracks: List<JsonObject>): JsonArray = buildJsonArray {
        tracks.asSequence()
            .mapNotNull { ((it["album"] as? JsonObject)?.get("cover") as? JsonPrimitive)?.contentOrNull }
            .filter { it.isNotBlank() }
            .distinct()
            .take(4)
            .forEach { add(JsonPrimitive(it)) }
    }

    /** The title and artist a stored track names, for finding it elsewhere. */
    data class StoredTrack(val id: String, val title: String, val artist: String, val durationSec: Int?, val album: String?)

    fun storedTrack(id: String, item: JsonObject): StoredTrack? {
        val title = item.text("title")?.takeIf { it.isNotBlank() } ?: return null
        val artists = (item["artists"] as? JsonArray)
            ?.mapNotNull { (it as? JsonObject)?.text("name")?.takeIf(String::isNotBlank) }
            .orEmpty()
        val lead = (item["artist"] as? JsonObject)?.text("name")
            ?: (item["artist"] as? JsonPrimitive)?.contentOrNull
        val artist = artists.ifEmpty { listOfNotNull(lead?.takeIf(String::isNotBlank)) }.joinToString(", ")
        val duration = (item["duration"] as? JsonPrimitive)?.longOrNull?.takeIf { it > 0 }
            ?.let { if (it > 10_000) it / 1000 else it }?.toInt()
        val album = ((item["album"] as? JsonObject)?.get("title") as? JsonPrimitive)?.contentOrNull
        return StoredTrack(id, title, artist, duration, album?.takeIf { it.isNotBlank() })
    }

    // ---- Merging -----------------------------------------------------------

    /**
     * [library] with each of [tracks] added to `library.tracks` under its id.
     * A track already there is kept as it is (its own `addedAt` and all).
     * Every other key of [library] and of `library.tracks` is kept.
     */
    fun addTracks(library: JsonObject, tracks: List<JsonObject>): JsonObject {
        val current = library["tracks"] as? JsonObject ?: JsonObject(emptyMap())
        val next = LinkedHashMap<String, JsonElement>(current)
        for (track in tracks) {
            val id = track.text("id") ?: continue
            if (id !in next) next[id] = track
        }
        if (next.size == current.size && library["tracks"] is JsonObject) return library
        return JsonObject(LinkedHashMap<String, JsonElement>(library).apply { put("tracks", JsonObject(next)) })
    }

    /** [library] without the one track [id]. Nothing else changes. */
    fun removeTrack(library: JsonObject, id: String): JsonObject {
        val current = library["tracks"] as? JsonObject ?: return library
        if (id !in current) return library
        val next = LinkedHashMap<String, JsonElement>(current).apply { remove(id) }
        return JsonObject(LinkedHashMap<String, JsonElement>(library).apply { put("tracks", JsonObject(next)) })
    }

    /**
     * [userPlaylists] with [playlist] added under its own `id`. A playlist
     * already there under that id is not replaced.
     */
    fun addPlaylist(userPlaylists: JsonObject, playlist: JsonObject): JsonObject {
        val id = playlist.text("id") ?: return userPlaylists
        if (id in userPlaylists) return userPlaylists
        return JsonObject(LinkedHashMap<String, JsonElement>(userPlaylists).apply { put(id, playlist) })
    }

    /**
     * [userPlaylists] with each of [tracks] that playlist [id] does not hold
     * yet put at its end. Tracks already in it, and every other playlist, stay
     * as they are. Unchanged when [id] is not there.
     */
    fun addTracksToPlaylist(userPlaylists: JsonObject, id: String, tracks: List<JsonObject>, now: Long): JsonObject {
        val playlist = userPlaylists[id] as? JsonObject ?: return userPlaylists
        val existing = (playlist["tracks"] as? JsonArray).orEmpty()
        val held = existing.mapNotNullTo(HashSet()) { (it as? JsonObject)?.text("id") }
        val added = tracks.filter { track -> track.text("id")?.let { held.add(it) } == true }
        if (added.isEmpty()) return userPlaylists
        val all = existing + added
        val next = LinkedHashMap<String, JsonElement>(playlist).apply {
            put("tracks", JsonArray(all))
            put("numberOfTracks", JsonPrimitive(all.size))
            put("updatedAt", JsonPrimitive(now))
        }
        return JsonObject(LinkedHashMap<String, JsonElement>(userPlaylists).apply { put(id, JsonObject(next)) })
    }

    /**
     * Keys that [before] had and [after] does not, other than [allowed]:
     * top-level keys, and the keys inside each object-valued key one level
     * down (`library.tracks`, `library.albums`, …). Must be empty before a
     * write is sent.
     */
    fun lostKeys(before: JsonObject, after: JsonObject, allowed: Set<String> = emptySet()): List<String> {
        val lost = mutableListOf<String>()
        for ((key, value) in before) {
            val now = after[key]
            if (now == null) {
                lost += key
                continue
            }
            if (value is JsonObject) {
                val inner = now as? JsonObject
                if (inner == null) {
                    lost += key
                    continue
                }
                for (child in value.keys) {
                    if (child !in inner && "$key.$child" !in allowed) lost += "$key.$child"
                }
            }
        }
        return lost
    }

    /**
     * Whether a fresh answer may be written over. A library with no liked
     * tracks while the last good answer had some is taken as a server fault
     * rather than as the listener having removed everything.
     */
    fun looksSafe(snapshot: Snapshot, lastGoodTrackCount: Int): Boolean =
        !(lastGoodTrackCount > 0 && snapshot.trackIds.isEmpty())

    /** The body of a `PATCH /api/sync` that sets [field] to [value]. */
    fun patchBody(field: String, value: JsonObject): String =
        JsonObject(mapOf(field to value)).toString()

    // ---- Inbound changes ---------------------------------------------------

    /** What changed on Monochrome since [lastSeen]. */
    data class Diff(val added: List<String>, val removed: List<String>)

    fun diff(lastSeen: Set<String>, now: Set<String>): Diff =
        Diff(added = (now - lastSeen).toList(), removed = (lastSeen - now).toList())

    private fun JsonObject.text(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.contentOrNull

    private fun JsonObject.texts(key: String): List<String> =
        (this[key] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank) }
            .orEmpty()
}
