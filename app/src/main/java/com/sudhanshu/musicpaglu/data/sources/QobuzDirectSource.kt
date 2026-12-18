package com.sudhanshu.musicpaglu.data.sources

import com.sudhanshu.musicpaglu.data.Http
import com.sudhanshu.musicpaglu.data.TrackLog
import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

class QobuzDirectSource(
    override val config: SourceConfig,
) : MusicSource, SourceRegistry.ConfigBacked {

    override val configId: String get() = config.id
    override val kind: SourceKind get() = SourceKind.QOBUZ_DIRECT
    override val displayName: String get() = config.label.ifBlank { SourceKind.QOBUZ_DIRECT.label }

    override suspend fun health(): SourceHealth = SourceHealth.Ok()

    override suspend fun search(
        query: String,
        limit: Int,
        waitForAll: Boolean,
        request: StreamRequest?,
    ): List<Song> {
        if (query.isBlank() || resting()) return emptyList()
        val url = "$BASE_URL/api/get-music".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("limit", limit.coerceIn(1, 20).toString())
            .addQueryParameter("offset", "0")
            .build()
        val body = withContext(Dispatchers.IO) {
            runCatching {
                client.newCall(
                    Request.Builder().url(url).header("Accept", "application/json").build(),
                ).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    resp.body?.string().orEmpty()
                }
            }.onFailure {
                rest()
                TrackLog.w(TAG, "QobuzDirect search failed: ${it.message}")
            }.getOrNull()
        } ?: return emptyList()

        return runCatching {
            val root = json.parseToJsonElement(body) as? JsonObject ?: return emptyList()
            val data = root["data"] as? JsonObject ?: root
            val tracks = (data["tracks"] as? JsonObject)?.get("items") as? JsonArray
                ?: data["items"] as? JsonArray
                ?: return emptyList()
            tracks.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val id = obj.str("id") ?: return@mapNotNull null
                val title = obj.str("title") ?: return@mapNotNull null
                val artist = (obj["performer"] as? JsonObject)?.str("name")
                    ?: (obj["album"] as? JsonObject)?.let { (it["artist"] as? JsonObject)?.str("name") }
                    ?: "Unknown Artist"
                val album = (obj["album"] as? JsonObject)?.str("title")
                val cover = (obj["album"] as? JsonObject)?.let { (it["image"] as? JsonObject)?.str("large") }
                val dur = (obj["duration"] as? JsonPrimitive)?.intOrNull
                Song(
                    videoId = SourceRegistry.trackKey(config.id, id),
                    title = title,
                    artist = artist,
                    albumName = album,
                    thumbnailUrl = cover,
                    durationText = dur?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" },
                    sourceQuality = "LOSSLESS",
                )
            }.take(limit)
        }.getOrDefault(emptyList())
    }

    override suspend fun stream(trackId: String, request: StreamRequest): SourceStream? {
        if (resting()) return null
        val url = "$BASE_URL/api/download-music".toHttpUrl().newBuilder()
            .addQueryParameter("track_id", trackId)
            .addQueryParameter("quality", "27")
            .build()
        val body = withContext(Dispatchers.IO) {
            runCatching {
                client.newCall(
                    Request.Builder().url(url).header("Accept", "application/json").build(),
                ).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    resp.body?.string().orEmpty()
                }
            }.onFailure {
                rest()
                TrackLog.w(TAG, "QobuzDirect stream failed: ${it.message}")
            }.getOrNull()
        } ?: return null

        return runCatching {
            val root = json.parseToJsonElement(body) as? JsonObject ?: return null
            val data = root["data"] as? JsonObject ?: root
            val streamUrl = data.str("url") ?: root.str("url") ?: return null
            SourceStream(
                url = streamUrl,
                format = StreamFormat(codec = "flac", bitDepth = 24, sampleRateHz = 96000),
            )
        }.getOrNull()
    }

    private fun resting(): Boolean = System.currentTimeMillis() < restUntil.get()
    private fun rest() = restUntil.set(System.currentTimeMillis() + REST_MS)
    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    companion object {
        private const val TAG = "MusicPaglu"
        private const val BASE_URL = "https://qobuz-dll.foreyou.workers.dev"
        private const val REST_MS = 60_000L
        private val restUntil = AtomicLong(0L)
        private val json = Json { ignoreUnknownKeys = true }
        private val client = Http.client.newBuilder()
            .callTimeout(7_000L, TimeUnit.MILLISECONDS)
            .build()
    }
}
