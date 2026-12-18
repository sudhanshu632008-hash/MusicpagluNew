package com.sudhanshu.musicpaglu.data.sources

import com.sudhanshu.musicpaglu.data.Http
import com.sudhanshu.musicpaglu.data.TrackLog
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.sources.lossless.LosslessProvider
import com.sudhanshu.musicpaglu.data.sources.lossless.ZarzSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.util.concurrent.TimeUnit

class DeezerSource(
    override val config: SourceConfig,
) : MusicSource, SourceRegistry.ConfigBacked {

    override val configId: String get() = config.id
    override val kind: SourceKind get() = SourceKind.DEEZER
    override val displayName: String get() = config.label.ifBlank { SourceKind.DEEZER.label }

    override suspend fun health(): SourceHealth =
        if (session.verified.value) SourceHealth.Ok("Verified") else SourceHealth.Ok("Public search ready")

    override suspend fun search(
        query: String,
        limit: Int,
        waitForAll: Boolean,
        request: StreamRequest?,
    ): List<Song> {
        if (query.isBlank()) return emptyList()
        val url = "https://api.deezer.com/search/track".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("limit", limit.coerceIn(1, 20).toString())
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
                TrackLog.w(TAG, "Deezer search failed: ${it.message}")
            }.getOrNull()
        } ?: return emptyList()

        return runCatching {
            val root = json.parseToJsonElement(body) as? JsonObject ?: return emptyList()
            val data = root["data"] as? JsonArray ?: return emptyList()
            data.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val id = obj.str("id") ?: return@mapNotNull null
                val title = obj.str("title") ?: return@mapNotNull null
                val artist = (obj["artist"] as? JsonObject)?.str("name") ?: "Unknown Artist"
                val album = obj["album"] as? JsonObject
                val dur = (obj["duration"] as? JsonPrimitive)?.intOrNull
                Song(
                    videoId = SourceRegistry.trackKey(config.id, id),
                    title = title,
                    artist = artist,
                    albumName = album?.str("title"),
                    thumbnailUrl = album?.str("cover_big") ?: album?.str("cover_medium"),
                    durationText = dur?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" },
                    sourceQuality = "LOSSLESS",
                )
            }.take(limit)
        }.getOrDefault(emptyList())
    }

    override suspend fun stream(trackId: String, request: StreamRequest): SourceStream? {
        if (!session.verified.value) return null
        return runCatching {
            val payload = session.post(
                "/dl/dzr",
                buildJsonObject {
                    put("id", trackId)
                    put("quality", "FLAC")
                },
            )
            val data = payload["data"] as? JsonObject ?: payload
            val url = data.str("url") ?: data.str("download_url") ?: return null
            SourceStream(url = url, format = StreamFormat(codec = "flac"))
        }.getOrNull()
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    companion object {
        private const val TAG = "MusicPaglu"
        val session = ZarzSession("deezer-web@1.0.0") { LosslessProvider.userAgent }
        private val json = Json { ignoreUnknownKeys = true }
        private val client = Http.client.newBuilder()
            .callTimeout(7_000L, TimeUnit.MILLISECONDS)
            .build()
    }
}
