package com.sudhanshu.musicpaglu.data.sources

import com.sudhanshu.musicpaglu.data.Http
import com.sudhanshu.musicpaglu.data.TrackLog
import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.util.concurrent.TimeUnit

class SoundCloudSource(
    override val config: SourceConfig,
) : MusicSource, SourceRegistry.ConfigBacked {

    override val configId: String get() = config.id
    override val kind: SourceKind get() = SourceKind.SOUNDCLOUD
    override val displayName: String get() = config.label.ifBlank { SourceKind.SOUNDCLOUD.label }

    override suspend fun health(): SourceHealth = SourceHealth.Ok()

    private suspend fun resolveClientId(): String? = clientIdLock.withLock {
        cachedClientId?.let { return it }
        withContext(Dispatchers.IO) {
            runCatching {
                val html = client.newCall(
                    Request.Builder().url("https://soundcloud.com/").build(),
                ).execute().use { it.body?.string().orEmpty() }
                val scriptUrls = Regex("""https://a-v2\.sndcdn\.com/assets/[^"]+\.js""")
                    .findAll(html).map { it.value }.toList().takeLast(4)
                for (jsUrl in scriptUrls.reversed()) {
                    val js = client.newCall(Request.Builder().url(jsUrl).build())
                        .execute().use { it.body?.string().orEmpty() }
                    val match = Regex("""client_id["']?\s*[:=]\s*["']([a-zA-Z0-9]{20,40})["']""")
                        .find(js)?.groupValues?.getOrNull(1)
                    if (match != null) {
                        cachedClientId = match
                        return@runCatching match
                    }
                }
                null
            }.getOrNull()
        }
    }

    override suspend fun search(
        query: String,
        limit: Int,
        waitForAll: Boolean,
        request: StreamRequest?,
    ): List<Song> {
        if (query.isBlank()) return emptyList()
        val cid = resolveClientId() ?: return emptyList()
        val url = "https://api-v2.soundcloud.com/search/tracks".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("client_id", cid)
            .addQueryParameter("limit", limit.coerceIn(1, 20).toString())
            .build()
        val body = withContext(Dispatchers.IO) {
            runCatching {
                client.newCall(
                    Request.Builder().url(url).header("Accept", "application/json").build(),
                ).execute().use { resp ->
                    if (resp.code == 401) cachedClientId = null
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    resp.body?.string().orEmpty()
                }
            }.onFailure {
                TrackLog.w(TAG, "SoundCloud search failed: ${it.message}")
            }.getOrNull()
        } ?: return emptyList()

        return runCatching {
            val root = json.parseToJsonElement(body) as? JsonObject ?: return emptyList()
            val col = root["collection"] as? JsonArray ?: return emptyList()
            col.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val id = obj.str("id") ?: return@mapNotNull null
                val title = obj.str("title") ?: return@mapNotNull null
                val artist = (obj["user"] as? JsonObject)?.str("username") ?: "Unknown Artist"
                val durSec = (obj["duration"] as? JsonPrimitive)?.longOrNull?.let { (it / 1000).toInt() }
                Song(
                    videoId = SourceRegistry.trackKey(config.id, id),
                    title = title,
                    artist = artist,
                    thumbnailUrl = obj.str("artwork_url")?.replace("-large", "-t500x500"),
                    durationText = durSec?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" },
                    sourceQuality = "HIGH",
                )
            }.take(limit)
        }.getOrDefault(emptyList())
    }

    override suspend fun stream(trackId: String, request: StreamRequest): SourceStream? {
        val cid = resolveClientId() ?: return null
        val trackUrl = "https://api-v2.soundcloud.com/tracks/$trackId?client_id=$cid"
        return withContext(Dispatchers.IO) {
            runCatching {
                val trackBody = client.newCall(Request.Builder().url(trackUrl).build())
                    .execute().use { if (it.isSuccessful) it.body?.string().orEmpty() else "" }
                val root = json.parseToJsonElement(trackBody) as? JsonObject ?: return@withContext null
                val media = root["media"] as? JsonObject ?: return@withContext null
                val transcodings = media["transcodings"] as? JsonArray ?: return@withContext null
                val chosen = transcodings.mapNotNull { it as? JsonObject }.firstOrNull {
                    val fmt = it["format"] as? JsonObject
                    fmt?.str("protocol") == "progressive"
                } ?: return@withContext null
                val apiStream = chosen.str("url") ?: return@withContext null
                val resolvedBody = client.newCall(
                    Request.Builder().url("$apiStream?client_id=$cid").build(),
                ).execute().use { if (it.isSuccessful) it.body?.string().orEmpty() else "" }
                val resolvedUrl = (json.parseToJsonElement(resolvedBody) as? JsonObject)?.str("url")
                    ?: return@withContext null
                SourceStream(url = resolvedUrl, format = StreamFormat(codec = "mp3", kbps = 128))
            }.getOrNull()
        }
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    companion object {
        private const val TAG = "MusicPaglu"
        private val clientIdLock = Mutex()
        private var cachedClientId: String? = null
        private val json = Json { ignoreUnknownKeys = true }
        private val client = Http.client.newBuilder()
            .callTimeout(7_000L, TimeUnit.MILLISECONDS)
            .build()
    }
}
