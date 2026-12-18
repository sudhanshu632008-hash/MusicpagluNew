package com.sudhanshu.musicpaglu.data.canvas

import com.sudhanshu.musicpaglu.data.writeGzipJson
import com.sudhanshu.musicpaglu.data.readGzipJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File

/**
 * Which clip belongs to which song, kept on disk, so a start does not ask
 * every source again about the song it restores. The clips themselves are
 * [CanvasCache]'s; this is only [CanvasRepository]'s answers.
 *
 * One file for the device (an answer is a fact about a song, not about an
 * account), but it shows what was played, so a sign-out deletes it.
 */
object CanvasLookupStore {

    /** One kept answer. [artwork] null is "this one has no clip". */
    data class Lookup(
        val key: String,
        val artwork: CanvasArtwork?,
        val withAlbum: Boolean,
        val best: Boolean,
        val atMs: Long,
    )

    /** How many answers are kept: the ones asked for longest ago go first. */
    const val CAP = 400

    /** How long a clip of the first kind stands before it is asked for again. */
    const val HIT_MS = 30L * 24 * 60 * 60 * 1000

    /** How long "no clip" stands: a record can get one after its release. */
    const val MISS_MS = 24L * 60 * 60 * 1000

    private const val VERSION = 1
    private const val KIND = "canvas"

    fun file(dir: File): File = File(dir, "canvas_lookup.json.gz")

    /**
     * Whether an answer can be written down. A music video standing in as the
     * clip, and a clip that is a file on this device, are not looked up from
     * the sources and are not worth keeping.
     */
    fun worthKeeping(artwork: CanvasArtwork?): Boolean {
        if (artwork == null) return true
        if (artwork.musicVideoId != null) return false
        return listOfNotNull(artwork.url, artwork.fallbackUrl, artwork.portraitUrl)
            .none { it.startsWith("file:") || it.startsWith("content:") }
    }

    /** [lookups] in the order given; the first is the one to let go first. */
    fun write(dir: File, lookups: List<Lookup>) {
        writeGzipJson(
            file(dir),
            buildJsonObject {
                put("v", VERSION)
                put("kind", KIND)
                put(
                    "entries",
                    buildJsonArray {
                        lookups.filter { worthKeeping(it.artwork) }.takeLast(CAP).forEach { add(json(it)) }
                    },
                )
            },
        )
    }

    /** What is kept, in the order it was written; empty when there is nothing usable. */
    fun read(dir: File): List<Lookup> =
        readGzipJson(file(dir), VERSION, KIND) { root ->
            root["entries"]!!.jsonArray.map { lookup(it.jsonObject) }
        }.orEmpty()

    private fun json(lookup: Lookup): JsonObject = buildJsonObject {
        put("k", lookup.key)
        if (lookup.withAlbum) put("al", true)
        if (lookup.best) put("b", true)
        put("at", lookup.atMs)
        lookup.artwork?.let { art ->
            put("u", art.url)
            art.fallbackUrl?.let { put("f", it) }
            art.portraitUrl?.let { put("p", it) }
            art.title?.let { put("t", it) }
            art.artist?.let { put("a", it) }
            art.album?.let { put("an", it) }
            put("s", art.source.name)
        }
    }

    private fun lookup(o: JsonObject): Lookup {
        fun str(name: String) = o[name]?.jsonPrimitive?.contentOrNull
        return Lookup(
            key = str("k") ?: error("entry without key"),
            artwork = str("u")?.let { url ->
                CanvasArtwork(
                    url = url,
                    fallbackUrl = str("f"),
                    portraitUrl = str("p"),
                    title = str("t"),
                    artist = str("a"),
                    album = str("an"),
                    source = CanvasSource.entries.firstOrNull { it.name == str("s") } ?: CanvasSource.OTHER,
                )
            },
            withAlbum = o["al"]?.jsonPrimitive?.booleanOrNull ?: false,
            best = o["b"]?.jsonPrimitive?.booleanOrNull ?: false,
            atMs = o["at"]?.jsonPrimitive?.longOrNull ?: 0,
        )
    }
}
