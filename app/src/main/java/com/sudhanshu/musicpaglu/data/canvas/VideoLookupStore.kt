package com.sudhanshu.musicpaglu.data.canvas

import android.content.Context
import com.sudhanshu.musicpaglu.data.AccountCaches
import com.sudhanshu.musicpaglu.data.VideoCanvases
import com.sudhanshu.musicpaglu.data.readGzipJson
import com.sudhanshu.musicpaglu.data.writeGzipJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import java.io.File

/**
 * [VideoCanvases]' answers on disk: which music video stands in for a song,
 * and which songs have none, so a start does not search for them again.
 *
 * One file for the device. It shows what was played, so a sign-out deletes it.
 */
object VideoLookupStore {

    /** How many answers are kept: the oldest go first. */
    const val CAP = 500

    /** How long a video found for a song stands. */
    const val FOUND_MS = 30L * 24 * 60 * 60 * 1000

    /** How long "no video" stands. */
    const val MISS_MS = 7L * 24 * 60 * 60 * 1000

    private const val VERSION = 1
    private const val KIND = "video"
    private const val SAVE_AFTER_MS = 2_000L

    fun file(dir: File): File = File(dir, "video_lookup.json.gz")

    /** Reads what an earlier run kept, then writes each change a little after it. Returns at once. */
    fun start(context: Context) {
        val dir = context.applicationContext.cacheDir
        VideoCanvases.mayKeepMiss = CanvasRepository::online
        CoroutineScope(SupervisorJob() + AccountCaches.disk).launch {
            VideoCanvases.restoreKept(read(dir, System.currentTimeMillis()))
            VideoCanvases.changes.collectLatest { change ->
                if (change == 0) return@collectLatest
                delay(SAVE_AFTER_MS)
                write(dir, VideoCanvases.snapshot())
            }
        }
    }

    /** Forgets every answer, in memory and on disk: at sign-out. */
    fun forgetAll(dir: File) {
        VideoCanvases.forgetAll()
        runCatching { file(dir).delete() }
    }

    fun write(dir: File, snapshot: VideoCanvases.Snapshot) {
        // One line each, newest last, so the cap takes the oldest of either sort.
        val lines = (
            snapshot.found.map { Triple(it.songVideoId, it.musicVideoId as String?, it.atMs) } +
                snapshot.missed.map { Triple(it.songVideoId, null, it.atMs) }
            ).sortedBy { it.third }.takeLast(CAP)
        writeGzipJson(
            file(dir),
            buildJsonObject {
                put("v", VERSION)
                put("kind", KIND)
                put(
                    "entries",
                    buildJsonArray {
                        lines.forEach { (song, video, at) ->
                            add(
                                buildJsonObject {
                                    put("s", song)
                                    video?.let { put("m", it) }
                                    put("at", at)
                                },
                            )
                        }
                    },
                )
            },
        )
    }

    /** What is kept and still stands at [now]; empty when there is nothing usable. */
    fun read(dir: File, now: Long): VideoCanvases.Snapshot {
        val lines = readGzipJson(file(dir), VERSION, KIND) { root ->
            root["entries"]!!.jsonArray.map {
                val o = it.jsonObject
                Triple(o["s"]!!.jsonPrimitive.content, o["m"]?.jsonPrimitive?.content, o["at"]!!.jsonPrimitive.long)
            }
        }.orEmpty()
        val standing = lines.filter { (_, video, at) -> now - at in 0 until if (video != null) FOUND_MS else MISS_MS }
        return VideoCanvases.Snapshot(
            found = standing.mapNotNull { (song, video, at) -> video?.let { VideoCanvases.Found(song, it, at) } },
            missed = standing.filter { it.second == null }.map { (song, _, at) -> VideoCanvases.Missed(song, at) },
        )
    }
}
