package com.sudhanshu.musicpaglu.data.lyrics

import com.sudhanshu.musicpaglu.data.innertube.Innertube
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Lyrics exposed by YouTube Music's Lyrics tab for the exact playing video:
 * line by line with times where YouTube Music has them, as plain text where
 * it does not.
 */
object YouTubeMusicLyrics {
    suspend fun lyrics(videoId: String): List<LyricLine>? = withContext(Dispatchers.IO) {
        if (!YOUTUBE_ID.matches(videoId)) return@withContext null
        val next = runCatching { Innertube.next(videoId) }.getOrNull() ?: return@withContext null
        val endpoint = next.objectsNamed("tabRenderer")
            .firstOrNull { it.youtubeStrings().any { text -> text.equals("Lyrics", ignoreCase = true) } }
            ?.objectsNamed("browseEndpoint")?.firstOrNull()
            ?: next.objectsNamed("tabRenderer").drop(1).firstNotNullOfOrNull {
                it.objectsNamed("browseEndpoint").firstOrNull()
            }
            ?: return@withContext null
        val browseId = (endpoint["browseId"] as? JsonPrimitive)?.contentOrNull
            ?: return@withContext null
        // The times are only in the answer to the Android app; see [Innertube.timedLyrics].
        // A song without them, or a failed request, still has the plain page below.
        val timed = try {
            parseTimed(Innertube.timedLyrics(browseId))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        if (timed != null) return@withContext timed
        val params = (endpoint["params"] as? JsonPrimitive)?.contentOrNull
        val page = runCatching { Innertube.browse(browseId, params) }.getOrNull() ?: return@withContext null
        val shelf = page.objectsNamed("musicDescriptionShelfRenderer").firstOrNull()
            ?: return@withContext null
        val text = shelf["description"]?.youtubeStrings()?.joinToString("").orEmpty().trim()
        text.lineSequence().map(String::trim).filter(String::isNotEmpty)
            .map { LyricLine(0L, it) }.toList().takeIf { it.isNotEmpty() }
    }

    /**
     * The lines of a Lyrics page that has times, or null when it has none.
     *
     * Each row of `timedLyricsData` is a `lyricLine` and a `cueRange` of two
     * strings of milliseconds. A row of only `♪` is an instrumental break.
     * There are no times for single words.
     */
    internal fun parseTimed(page: JsonElement): List<LyricLine>? {
        val rows = page.objectsNamed("lyricsData")
            .firstNotNullOfOrNull { it["timedLyricsData"] as? JsonArray }
            ?: return null
        val lines = rows.mapNotNull { element ->
            val row = element as? JsonObject ?: return@mapNotNull null
            val cue = row["cueRange"] as? JsonObject ?: return@mapNotNull null
            val start = (cue["startTimeMilliseconds"] as? JsonPrimitive)?.longOrNull
                ?: return@mapNotNull null
            val end = (cue["endTimeMilliseconds"] as? JsonPrimitive)?.longOrNull
            val text = (row["lyricLine"] as? JsonPrimitive)?.contentOrNull?.trim()
                ?: return@mapNotNull null
            // A break: drawn as the blank line every other source uses for one.
            if (text.all { it == '♪' || it.isWhitespace() }) {
                LyricLine(start, "")
            } else {
                LyricLine(start, text, sungUntilMs = end?.takeIf { it > start })
            }
        }.sortedBy { it.timeMs }
        // Words with every time at zero are not timed.
        if (lines.none { it.text.isNotEmpty() } || lines.none { it.timeMs > 0 }) return null
        // Nothing stands for the intro, so give the run-up its own break.
        return if (lines.first().timeMs >= MIN_GAP_MS && !lines.first().isGap) {
            listOf(LyricLine(0L, "")) + lines
        } else {
            lines
        }
    }
}

/** Timed YouTube transcript/captions for the exact playing video. */
object YouTubeTranscriptLyrics {
    suspend fun lyrics(videoId: String): List<LyricLine>? = withContext(Dispatchers.IO) {
        if (!YOUTUBE_ID.matches(videoId)) return@withContext null
        val response = runCatching { Innertube.transcript(videoId) }.getOrNull()
            ?: return@withContext null
        response.objectsNamed("transcriptCueRenderer").mapNotNull { cue ->
            val start = (cue["startOffsetMs"] as? JsonPrimitive)?.longOrNull
                ?: return@mapNotNull null
            val text = cue["cue"]?.youtubeStrings()?.joinToString("").orEmpty()
                .trim(' ', '\n', '♪')
            text.takeIf { it.isNotEmpty() }?.let { LyricLine(start, it) }
        }.sortedBy { it.timeMs }.toList().takeIf { it.isNotEmpty() }
    }
}

private val YOUTUBE_ID = Regex("""[A-Za-z0-9_-]{11}""")

private fun JsonElement.objectsNamed(name: String): Sequence<JsonObject> = sequence {
    when (this@objectsNamed) {
        is JsonObject -> for ((key, value) in this@objectsNamed) {
            if (key == name && value is JsonObject) yield(value)
            yieldAll(value.objectsNamed(name))
        }
        is JsonArray -> for (value in this@objectsNamed) yieldAll(value.objectsNamed(name))
        else -> Unit
    }
}

fun JsonElement.youtubeStrings(): List<String> = when (this) {
    is JsonPrimitive -> contentOrNull?.let(::listOf).orEmpty()
    is JsonArray -> flatMap { it.youtubeStrings() }
    is JsonObject -> {
        val direct = (this["text"] as? JsonPrimitive)?.contentOrNull
            ?: (this["simpleText"] as? JsonPrimitive)?.contentOrNull
        direct?.let(::listOf) ?: values.flatMap { it.youtubeStrings() }
    }
}
