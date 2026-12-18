package com.sudhanshu.musicpaglu.data.sources

import com.sudhanshu.musicpaglu.data.TrackLog
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.sources.lossless.LosslessProvider
import com.sudhanshu.musicpaglu.data.sources.lossless.ZarzSession
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

class BeatportSource(
    override val config: SourceConfig,
) : MusicSource, SourceRegistry.ConfigBacked {

    override val configId: String get() = config.id
    override val kind: SourceKind get() = SourceKind.BEATPORT
    override val displayName: String get() = config.label.ifBlank { SourceKind.BEATPORT.label }

    override suspend fun health(): SourceHealth =
        if (session.verified.value) SourceHealth.Ok("Verified") else SourceHealth.Rejected("Verifies when turned on")

    override suspend fun search(
        query: String,
        limit: Int,
        waitForAll: Boolean,
        request: StreamRequest?,
    ): List<Song> {
        if (query.isBlank() || !session.verified.value) return emptyList()
        return runCatching {
            val encoded = ZarzSession.encodeQuery(query)
            val body = session.get("/bp/search?q=$encoded&limit=${limit.coerceIn(1, 20)}")
            val items = body["results"] as? JsonArray ?: body["tracks"] as? JsonArray ?: return emptyList()
            items.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val id = obj.str("id") ?: return@mapNotNull null
                val title = obj.str("name") ?: obj.str("title") ?: return@mapNotNull null
                val artist = obj.str("artist") ?: "Unknown Artist"
                Song(
                    videoId = SourceRegistry.trackKey(config.id, id),
                    title = title,
                    artist = artist,
                    albumName = obj.str("release"),
                    thumbnailUrl = obj.str("cover"),
                    sourceQuality = "LOSSLESS",
                )
            }.take(limit)
        }.onFailure {
            TrackLog.w(TAG, "Beatport search failed: ${it.message}")
        }.getOrDefault(emptyList())
    }

    override suspend fun stream(trackId: String, request: StreamRequest): SourceStream? {
        if (!session.verified.value) return null
        return runCatching {
            val payload = session.post(
                "/dl/bp",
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
        val session = ZarzSession("beatport@1.0.0") { LosslessProvider.userAgent }
    }
}
