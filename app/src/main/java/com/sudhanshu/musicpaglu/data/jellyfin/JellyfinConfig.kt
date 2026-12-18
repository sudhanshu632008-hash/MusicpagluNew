package com.sudhanshu.musicpaglu.data.jellyfin

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URLEncoder

/**
 * How a Jellyfin track is named inside Dial, and the server's addresses and
 * paths: pure string work, so it is tested off the device.
 *
 * - Song id `jellyfin:<serverId>:<itemId>`. It has colons and is never
 *   eleven characters, so nothing takes it for a YouTube video id.
 * - Play address `jellyfin://<serverId>/<itemId>`: no token and no server
 *   address. [com.sudhanshu.musicpaglu.playback.JellyfinDataSource] turns it into
 *   the real stream at play time. It is also the key the song's YouTube Music
 *   match is kept under (see [com.sudhanshu.musicpaglu.data.LocalLinks]), so a
 *   Jellyfin song and a Plex song never share one.
 * - Cover `jellyfinart://<serverId>/<itemId>[/<tag>]`, loaded by [JellyfinArt].
 */
object JellyfinConfig {
    const val SCHEME = "jellyfin"
    const val ART_SCHEME = "jellyfinart"
    const val ID_PREFIX = "jellyfin:"

    /** The Jellyfin library's tabbed page (Songs / Artists / Albums). */
    const val BROWSE_ID = "local:jellyfin"

    /** A Jellyfin playlist's page: `local:jellyfinlist:<itemId>`. */
    const val PLAYLIST_PREFIX = "local:jellyfinlist:"

    const val CLIENT = "Music Paglu"

    /** Jellyfin's own port for plain http, used when an address has no port and no scheme. */
    const val DEFAULT_HTTP_PORT = 8096

    /** One page of a listing. Jellyfin answers 500 rows quickly, even on a small server. */
    const val PAGE_SIZE = 500

    /** Run times are in ticks of 100 ns. */
    private const val TICKS_PER_MS = 10_000L

    /** Where the listener reports a problem with the beta. */
    const val ISSUES_URL = "https://github.com/sudhanshu632008-hash/MusicpagluNew/issues"

    fun idFor(serverId: String, itemId: String): String = "$ID_PREFIX$serverId:$itemId"

    fun isJellyfinId(videoId: String): Boolean = videoId.startsWith(ID_PREFIX)

    fun uriFor(serverId: String, itemId: String): String = "$SCHEME://$serverId/$itemId"

    fun isJellyfinUri(uri: String?): Boolean = uri != null && uri.startsWith("$SCHEME://")

    /** `jellyfin://server/item` back to (server, item); null for anything else. */
    fun parseUri(uri: String): Pair<String, String>? {
        if (!isJellyfinUri(uri)) return null
        val rest = uri.removePrefix("$SCHEME://").substringBefore('?').substringBefore('#')
        val server = rest.substringBefore('/')
        val item = rest.substringAfter('/', "").trim('/')
        if (server.isBlank() || item.isBlank() || '/' in item) return null
        return server to item
    }

    /** The item id of a Jellyfin song id, or null. */
    fun itemIdOf(videoId: String): String? =
        videoId.takeIf(::isJellyfinId)?.substringAfterLast(':')?.takeIf { it.isNotBlank() }

    fun playlistPageId(itemId: String): String = PLAYLIST_PREFIX + itemId

    fun playlistIdOf(browseId: String): String? =
        browseId.takeIf { it.startsWith(PLAYLIST_PREFIX) }?.removePrefix(PLAYLIST_PREFIX)?.takeIf { it.isNotBlank() }

    /** A cover's address in Dial; null when the item has no picture to ask for. */
    fun artUrl(serverId: String, itemId: String?, tag: String?): String? {
        val item = itemId?.trim()?.takeIf { it.isNotEmpty() && '/' !in it } ?: return null
        val cleanTag = tag?.trim()?.takeIf { it.isNotEmpty() && '/' !in it }
        return "$ART_SCHEME://$serverId/$item" + (cleanTag?.let { "/$it" } ?: "")
    }

    fun isArtUrl(url: String?): Boolean = url != null && url.startsWith("$ART_SCHEME://")

    /** A cover's (server, item, tag). */
    data class Art(val serverId: String, val itemId: String, val tag: String?)

    fun parseArtUrl(url: String): Art? {
        if (!isArtUrl(url)) return null
        val parts = url.removePrefix("$ART_SCHEME://").split('/')
        if (parts.size !in 2..3 || parts.any { it.isBlank() }) return null
        return Art(parts[0], parts[1], parts.getOrNull(2))
    }

    /** The server's picture of [art], [size] pixels on its long side at most. */
    fun imagePath(art: Art, size: Int): String =
        "/Items/${enc(art.itemId)}/Images/Primary?maxWidth=$size&maxHeight=$size&quality=90" +
            (art.tag?.let { "&tag=" + enc(it) } ?: "")

    /**
     * The stream of [itemId]. Jellyfin's "universal" address plays the file
     * as it is when Dial can play its format and it fits under
     * [maxBitrate]; otherwise the server converts it to MP3 at that rate.
     * No redirect, so the request stays on the address in use.
     */
    fun streamPath(itemId: String, userId: String, deviceId: String, maxBitrate: Int?): String {
        val rate = maxBitrate?.takeIf { it > 0 }
        return "/Audio/${enc(itemId)}/universal?userId=${enc(userId)}&deviceId=${enc(deviceId)}" +
            "&container=" + enc(DIRECT_CONTAINERS) +
            "&maxStreamingBitrate=" + (rate ?: MAX_BITRATE) +
            "&audioCodec=mp3&transcodingContainer=mp3&transcodingProtocol=http" +
            (rate?.let { "&audioBitRate=$it" } ?: "") +
            "&maxAudioChannels=2&enableRedirection=false"
    }

    /** The formats ExoPlayer plays as they are. */
    const val DIRECT_CONTAINERS = "mp3,aac,m4a|aac,m4a|alac,m4b|aac,flac,alac,ogg|vorbis,ogg|opus,opus,webma|opus,webm|opus,wav"

    /** "No limit" in a field Jellyfin reads as a 32-bit number. */
    const val MAX_BITRATE = 999_999_999

    /** Dial's streaming quality ([maxKbps]) as Jellyfin's limit, or null for none. */
    fun bitrateFor(maxKbps: Int): Int? = if (maxKbps in 1..10_000) maxKbps * 1000 else null

    /**
     * The `Authorization` header every call carries. Jellyfin's API names
     * this one header; the older `X-Emby-*` ones are off by default on new
     * servers, so they are not sent. Values are quoted, and a quote or a line
     * break in one (a phone model, say) is dropped.
     */
    fun authorization(device: String, deviceId: String, version: String, token: String?): String {
        fun q(value: String) = "\"" + value.filter { it != '"' && it != '\n' && it != '\r' }.ifBlank { "Android" } + "\""
        return "MediaBrowser Client=${q(CLIENT)}, Device=${q(device)}, DeviceId=${q(deviceId)}, Version=${q(version)}" +
            (token?.takeIf { it.isNotBlank() }?.let { ", Token=${q(it)}" } ?: "")
    }

    /**
     * The server addresses to try for what the listener typed, in order;
     * empty when it is not an address. Trimmed, without a trailing slash, a
     * base path kept. With a scheme, only that. Without one, https first and
     * then http on the same port (or Jellyfin's 8096 when no port was typed).
     */
    fun candidates(typed: String): List<String> {
        val text = typed.trim().trimEnd('/')
        if (text.isEmpty() || text.any { it.isWhitespace() }) return emptyList()
        val lower = text.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return listOfNotNull(normalise(text))
        }
        if ("://" in text) return emptyList()
        val https = normalise("https://$text") ?: return emptyList()
        val plain = "http://$text".toHttpUrlOrNull() ?: return listOf(https)
        if (!text.hasPort()) {
            return listOf(https, baseOf(plain.newBuilder().port(DEFAULT_HTTP_PORT).build()))
        }
        // A port that only ever speaks https: no plain try.
        return if (plain.port == 443 || plain.port == 8920) listOf(https) else listOf(https, baseOf(plain))
    }

    /** An address as Dial keeps it: scheme, host, port when not the default, base path; no slash at the end. */
    fun normalise(address: String): String? {
        val url = address.trim().toHttpUrlOrNull() ?: return null
        if (url.host.isBlank() || url.username.isNotEmpty() || url.password.isNotEmpty()) return null
        return baseOf(url)
    }

    private fun baseOf(url: HttpUrl): String {
        val defaultPort = HttpUrl.defaultPort(url.scheme)
        val host = if (':' in url.host) "[${url.host}]" else url.host
        val port = if (url.port == defaultPort) "" else ":${url.port}"
        val path = url.encodedPath.trimEnd('/')
        return "${url.scheme}://$host$port$path"
    }

    private fun String.hasPort(): Boolean {
        val hostPart = substringBefore('/')
        return if (hostPart.startsWith("[")) hostPart.substringAfter(']', "").startsWith(":") else ':' in hostPart
    }

    fun isPlainHttp(base: String): Boolean = base.startsWith("http://", ignoreCase = true)

    /** `m:ss`, or `h:mm:ss` past an hour, from Jellyfin's ticks. */
    fun durationText(ticks: Long?): String? {
        if (ticks == null || ticks <= 0) return null
        val total = ticks / TICKS_PER_MS / 1000
        if (total <= 0) return null
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) {
            String.format(java.util.Locale.ROOT, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(java.util.Locale.ROOT, "%d:%02d", m, s)
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
