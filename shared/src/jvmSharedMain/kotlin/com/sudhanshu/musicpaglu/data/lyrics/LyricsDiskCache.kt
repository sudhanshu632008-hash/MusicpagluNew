package com.sudhanshu.musicpaglu.data.lyrics

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import java.io.File
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * The lyrics found for each song, kept on the device, so a song played again
 * has them at once, with no request and with no network.
 *
 * One small gzip JSON file a song, in [dir]. Only what was found is kept: a
 * miss is asked again, as it always was. Reading and writing belong on a
 * background thread.
 */
object LyricsDiskCache {

    /** Where the files go; null (a platform that has not set it) keeps nothing. */
    @Volatile
    var dir: File? = null

    /** What is held for a song. [rules] says which settings picked it. */
    data class Kept(val result: LyricsRepository.Result, val rules: String, val savedAtMs: Long)

    const val MAX_FILES = 500
    const val MAX_BYTES = 20L * 1024 * 1024

    /** How old an answer gets before it is looked up again behind the one shown. */
    const val REFRESH_AFTER_MS = 30L * 24 * 60 * 60 * 1000

    /** Lengths this far apart are two different cuts of a song, with their own timing. */
    private const val SAME_LENGTH_MS = 2_000L

    private const val VERSION = 1
    private const val SUFFIX = ".json.gz"

    /**
     * Marks a YouTube Music answer saved since its times could be read. One
     * without the mark and without times is the old plain page, and is dropped.
     */
    private const val ASKED_FOR_TIMES = "timesAsked"

    private fun fileFor(dir: File, videoId: String): File {
        val hash = MessageDigest.getInstance("SHA-1").digest(videoId.toByteArray(Charsets.UTF_8))
        return File(dir, hash.joinToString("") { "%02x".format(it) } + SUFFIX)
    }

    /** What is held for [videoId], if it was found for a song this long. */
    fun kept(videoId: String, durationMs: Long): Kept? {
        val folder = dir ?: return null
        val file = fileFor(folder, videoId)
        if (!file.exists()) return null
        val read = runCatching { decode(file.readBytes()) }.getOrNull()
        if (read == null) {
            // Damaged, or of another version: gone rather than tried every time.
            file.delete()
            return null
        }
        val (id, length, kept) = read
        if (id != videoId || kotlin.math.abs(length - durationMs) > SAME_LENGTH_MS) return null
        // Read lately is the last to be pruned.
        file.setLastModified(System.currentTimeMillis())
        return kept
    }

    fun keep(
        videoId: String,
        durationMs: Long,
        rules: String,
        result: LyricsRepository.Result,
        savedAtMs: Long = System.currentTimeMillis(),
    ) {
        val folder = dir ?: return
        if (videoId.isBlank() || durationMs <= 0 || result.lines.isEmpty()) return
        runCatching {
            folder.mkdirs()
            val target = fileFor(folder, videoId)
            val temp = File(folder, target.name + ".tmp")
            val root = buildJsonObject {
                put("v", VERSION)
                put("id", videoId)
                put("duration", durationMs)
                put("source", result.source.name)
                if (result.source == LyricsSource.YOUTUBE_MUSIC) put(ASKED_FOR_TIMES, true)
                put("rules", rules)
                put("at", savedAtMs)
                put("lines", buildJsonArray { result.lines.forEach { add(lineJson(it)) } })
            }
            GZIPOutputStream(temp.outputStream()).use { it.write(root.toString().toByteArray(Charsets.UTF_8)) }
            if (!temp.renameTo(target)) {
                target.delete()
                if (!temp.renameTo(target)) temp.delete()
            }
        }
    }

    /** Drops what is held for [videoId]: it was marked as having no words. */
    fun remove(videoId: String) {
        val folder = dir ?: return
        fileFor(folder, videoId).delete()
    }

    /** Deletes every file: at sign-out, as they show what was played. */
    fun clear() {
        dir?.listFiles()?.forEach { it.delete() }
    }

    /** Brings the folder back inside its limits, the longest unread going first. */
    fun prune(maxFiles: Int = MAX_FILES, maxBytes: Long = MAX_BYTES) {
        val files = dir?.listFiles() ?: return
        var count = 0
        var bytes = 0L
        files.sortedByDescending { it.lastModified() }.forEach { file ->
            // A write that never finished.
            if (!file.name.endsWith(SUFFIX)) {
                file.delete()
                return@forEach
            }
            count += 1
            bytes += file.length()
            if (count > maxFiles || bytes > maxBytes) file.delete()
        }
    }

    private fun decode(bytes: ByteArray): Triple<String, Long, Kept>? {
        val text = GZIPInputStream(bytes.inputStream()).use { it.readBytes() }.toString(Charsets.UTF_8)
        val root = Json.parseToJsonElement(text).jsonObject
        if (root.getValue("v").jsonPrimitive.int != VERSION) return null
        val name = root.getValue("source").jsonPrimitive.content
        val source = LyricsSource.entries.firstOrNull { it.name == name } ?: return null
        val lines = root.getValue("lines").jsonArray.map { lineFrom(it.jsonObject) }
        if (lines.isEmpty()) return null
        val result = LyricsRepository.Result(source, lines)
        if (source == LyricsSource.YOUTUBE_MUSIC && !result.isTimed && ASKED_FOR_TIMES !in root) return null
        return Triple(
            root.getValue("id").jsonPrimitive.content,
            root.getValue("duration").jsonPrimitive.long,
            Kept(
                result,
                root.getValue("rules").jsonPrimitive.content,
                root.getValue("at").jsonPrimitive.long,
            ),
        )
    }

    private fun lineJson(line: LyricLine): JsonObject = buildJsonObject {
        put("t", line.timeMs)
        put("x", line.text)
        if (line.words.isNotEmpty()) put("w", buildJsonArray { line.words.forEach { add(wordJson(it)) } })
        line.sungUntilMs?.let { put("u", it) }
        line.background?.let { put("b", lineJson(it)) }
        if (line.alignment != LyricAlignment.Start) put("a", line.alignment.name)
        line.timingSource?.let { put("s", lineJson(it)) }
    }

    private fun lineFrom(o: JsonObject): LyricLine = LyricLine(
        timeMs = o.getValue("t").jsonPrimitive.long,
        text = o.getValue("x").jsonPrimitive.content,
        words = o["w"]?.jsonArray?.map { wordFrom(it.jsonObject) }.orEmpty(),
        sungUntilMs = o["u"]?.jsonPrimitive?.long,
        background = o["b"]?.let { lineFrom(it.jsonObject) },
        alignment = o["a"]?.jsonPrimitive?.content
            ?.let { name -> LyricAlignment.entries.firstOrNull { it.name == name } }
            ?: LyricAlignment.Start,
        timingSource = o["s"]?.let { lineFrom(it.jsonObject) },
    )

    private fun wordJson(word: LyricWord): JsonObject = buildJsonObject {
        put("s", word.startMs)
        put("e", word.endMs)
        put("x", word.text)
        if (word.syllables.isNotEmpty()) {
            put(
                "y",
                buildJsonArray {
                    word.syllables.forEach { part ->
                        add(
                            buildJsonObject {
                                put("s", part.startMs)
                                put("e", part.endMs)
                                put("from", part.startChar)
                                put("to", part.endChar)
                            },
                        )
                    }
                },
            )
        }
    }

    private fun wordFrom(o: JsonObject): LyricWord = LyricWord(
        startMs = o.getValue("s").jsonPrimitive.long,
        endMs = o.getValue("e").jsonPrimitive.long,
        text = o.getValue("x").jsonPrimitive.content,
        syllables = o["y"]?.jsonArray?.map {
            val part = it.jsonObject
            LyricSyllable(
                startMs = part.getValue("s").jsonPrimitive.long,
                endMs = part.getValue("e").jsonPrimitive.long,
                startChar = part.getValue("from").jsonPrimitive.int,
                endChar = part.getValue("to").jsonPrimitive.int,
            )
        }.orEmpty(),
    )
}
