package com.sudhanshu.musicpaglu.data.sponsorblock

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * SponsorBlock's shapes and its one read Dial makes: pure, so it is tested
 * off the device. A read-only client of the SponsorBlock community's data
 * (https://sponsor.ajay.app, https://github.com/ajayyy/SponsorBlock): Dial
 * never submits, votes or sends a user id, and asks by a short hash of the
 * video id only, never the id itself.
 */
object SponsorBlock {
    const val API = "https://sponsor.ajay.app/api"
    const val SITE = "https://sponsor.ajay.app"
    const val REPO = "https://github.com/ajayyy/SponsorBlock"

    /** The data's licence (the API and database): CC BY-NC-SA 4.0, with attribution. */
    const val LICENSE_URL = "https://creativecommons.org/licenses/by-nc-sa/4.0/"

    /**
     * How many characters of the id's SHA-256 are sent. The API docs ask for
     * 5 to 32 (5 recommended): the answer then lists every video whose hash
     * starts so, and the server cannot tell which one was wanted.
     */
    const val HASH_PREFIX_LENGTH = 5

    /** A part shorter than this is not skipped: a jump for nothing. */
    const val MIN_SEGMENT_MS = 1_000L

    /** Parts closer than this are one part (no half-second of song between two skips). */
    const val MERGE_GAP_MS = 500L

    /** The categories Dial offers, in its list's order, with whether each is on at first. */
    enum class Category(val key: String, val onByDefault: Boolean) {
        MUSIC_OFFTOPIC("music_offtopic", true),
        SPONSOR("sponsor", true),
        SELFPROMO("selfpromo", true),
        INTERACTION("interaction", true),
        INTRO("intro", false),
        OUTRO("outro", false),
        PREVIEW("preview", false),
        FILLER("filler", false),
        ;

        companion object {
            fun of(key: String): Category? = entries.firstOrNull { it.key == key }

            val defaultKeys: Set<String> = entries.filter { it.onByDefault }.map { it.key }.toSet()
        }
    }

    /** One part to skip, in milliseconds of the video. */
    @Serializable
    data class Segment(
        val startMs: Long,
        val endMs: Long,
        val category: String,
        val uuid: String,
        /** How long the video was when the part was marked; 0 when not said. */
        val videoMs: Long = 0L,
    ) {
        val lengthMs: Long get() = endMs - startMs
    }

    val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    /** The first [HASH_PREFIX_LENGTH] hex characters of SHA-256 of [videoId]. */
    fun hashPrefix(videoId: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(videoId.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(HASH_PREFIX_LENGTH)
    }

    /** The lookup's address: the hash prefix, the categories wanted, skips only. */
    fun lookupUrl(videoId: String, categories: Collection<String>): String {
        val cats = categories.sorted().joinToString(",", "[", "]") { "\"$it\"" }
        return "$API/skipSegments/${hashPrefix(videoId)}?categories=${enc(cats)}&actionTypes=${enc("[\"skip\"]")}"
    }

    /**
     * The segments the answer [text] lists for [videoId] (it lists every video
     * whose hash shares the prefix), of [categories] only, as skips. Lenient:
     * anything unreadable is left out, never a crash.
     */
    fun parse(text: String, videoId: String, categories: Collection<String>): List<Segment> {
        val root = runCatching { json.parseToJsonElement(text) as? JsonArray }.getOrNull() ?: return emptyList()
        val entry = root.firstNotNullOfOrNull { element ->
            (element as? JsonObject)?.takeIf { it.str("videoID") == videoId }
        } ?: return emptyList()
        val list = entry["segments"] as? JsonArray ?: return emptyList()
        return list.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val category = obj.str("category") ?: return@mapNotNull null
            if (category !in categories) return@mapNotNull null
            val action = obj.str("actionType")
            if (action != null && action != "skip") return@mapNotNull null
            val times = obj["segment"] as? JsonArray ?: return@mapNotNull null
            val start = (times.getOrNull(0) as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
            val end = (times.getOrNull(1) as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
            if (start < 0 || end <= start) return@mapNotNull null
            Segment(
                startMs = (start * 1000).toLong(),
                endMs = (end * 1000).toLong(),
                category = category,
                uuid = obj.str("UUID") ?: "$category@$start",
                videoMs = ((obj["videoDuration"] as? JsonPrimitive)?.doubleOrNull ?: 0.0).let { (it * 1000).toLong() },
            )
        }
    }

    /**
     * What is skipped: [segments] of [enabled] categories, overlapping or
     * nearly touching ones merged into one (the first's category and id
     * kept), and the ones shorter than [MIN_SEGMENT_MS] left out.
     */
    fun plan(segments: List<Segment>, enabled: Collection<String>): List<Segment> {
        val sorted = segments.filter { it.category in enabled }.sortedBy { it.startMs }
        val merged = ArrayList<Segment>()
        for (s in sorted) {
            val last = merged.lastOrNull()
            if (last != null && s.startMs <= last.endMs + MERGE_GAP_MS) {
                if (s.endMs > last.endMs) merged[merged.lastIndex] = last.copy(endMs = s.endMs)
            } else {
                merged += s
            }
        }
        return merged.filter { it.lengthMs >= MIN_SEGMENT_MS }
    }

    /** How far the playing audio's length may be from the video's before its parts are not trusted. */
    const val LENGTH_SLACK_MS = 3_000L

    /**
     * Whether [parts] were marked on audio as long as what plays ([playingMs]):
     * a music video playing as its song version, or a re-upload, has other
     * timings, and is not skipped in. Parts that do not say their video's
     * length are taken as they are; an unknown length playing is not trusted.
     */
    fun timingsMatch(parts: List<Segment>, playingMs: Long): Boolean {
        val lengths = parts.map { it.videoMs }.filter { it > 0 }
        if (lengths.isEmpty()) return true
        if (playingMs <= 0) return false
        return lengths.any { kotlin.math.abs(it - playingMs) <= LENGTH_SLACK_MS }
    }

    private fun JsonObject.str(name: String): String? =
        (this[name] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
