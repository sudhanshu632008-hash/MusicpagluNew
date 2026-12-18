package com.sudhanshu.musicpaglu.data.plex

import java.net.URLEncoder

/**
 * How a Plex track is named inside Dial: pure string work, so it is tested
 * off the device.
 *
 * - Song id `plex:<serverId>:<ratingKey>`. It has colons and is never eleven
 *   characters, so nothing takes it for a YouTube video id.
 * - Play address `plex://<serverId>/<ratingKey>`: no token and no server
 *   address. [com.sudhanshu.musicpaglu.playback.PlexDataSource] turns it into the
 *   real stream at play time. It is also the key the song's YouTube Music
 *   match is kept under (see [com.sudhanshu.musicpaglu.data.LocalLinks]).
 * - Cover `plexart://<serverId>/<thumb path>`, loaded by [PlexArt].
 */
object PlexConfig {
    const val SCHEME = "plex"
    const val ART_SCHEME = "plexart"
    const val ID_PREFIX = "plex:"

    /** The Plex library's tabbed page (Songs / Artists / Albums). */
    const val BROWSE_ID = "local:plex"

    /** A Plex playlist's page: `local:plexlist:<ratingKey>`. */
    const val PLAYLIST_PREFIX = "local:plexlist:"

    const val PRODUCT = "Dial"
    const val PLATFORM = "Android"

    fun idFor(serverId: String, ratingKey: String): String = "$ID_PREFIX$serverId:$ratingKey"

    fun isPlexId(videoId: String): Boolean = videoId.startsWith(ID_PREFIX)

    fun uriFor(serverId: String, ratingKey: String): String = "$SCHEME://$serverId/$ratingKey"

    fun isPlexUri(uri: String?): Boolean = uri != null && uri.startsWith("$SCHEME://")

    /** `plex://server/key` back to (server, key); null for anything else. */
    fun parseUri(uri: String): Pair<String, String>? {
        if (!isPlexUri(uri)) return null
        val rest = uri.removePrefix("$SCHEME://").substringBefore('?').substringBefore('#')
        val server = rest.substringBefore('/')
        val key = rest.substringAfter('/', "").trim('/')
        if (server.isBlank() || key.isBlank() || '/' in key) return null
        return server to key
    }

    /** The rating key of a Plex song id, or null. */
    fun ratingKeyOf(videoId: String): String? =
        videoId.takeIf(::isPlexId)?.substringAfterLast(':')?.takeIf { it.isNotBlank() }

    fun playlistPageId(ratingKey: String): String = PLAYLIST_PREFIX + ratingKey

    fun playlistKeyOf(browseId: String): String? =
        browseId.takeIf { it.startsWith(PLAYLIST_PREFIX) }?.removePrefix(PLAYLIST_PREFIX)?.takeIf { it.isNotBlank() }

    /** A cover's address in Dial; null when Plex gave none. */
    fun artUrl(serverId: String, thumb: String?): String? {
        val path = thumb?.trim()?.takeIf { it.startsWith("/") } ?: return null
        return "$ART_SCHEME://$serverId$path"
    }

    fun isArtUrl(url: String?): Boolean = url != null && url.startsWith("$ART_SCHEME://")

    /** `plexart://server/path` back to (server, path). */
    fun parseArtUrl(url: String): Pair<String, String>? {
        if (!isArtUrl(url)) return null
        val rest = url.removePrefix("$ART_SCHEME://")
        val server = rest.substringBefore('/')
        val path = "/" + rest.substringAfter('/', "")
        if (server.isBlank() || path.length < 2) return null
        return server to path
    }

    /** The server's small picture of [thumbPath], [size] pixels square at most. */
    fun transcodePath(thumbPath: String, size: Int): String =
        "/photo/:/transcode?width=$size&height=$size&minSize=1&upscale=1&url=" +
            URLEncoder.encode(thumbPath, "UTF-8")

    /** Where the listener signs in: the PIN [code] for this install's [clientId]. */
    fun authUrl(clientId: String, code: String): String =
        "https://app.plex.tv/auth#?clientID=" + URLEncoder.encode(clientId, "UTF-8") +
            "&code=" + URLEncoder.encode(code, "UTF-8") +
            "&context%5Bdevice%5D%5Bproduct%5D=" + PRODUCT

    /** `m:ss`, or `h:mm:ss` past an hour, as the rest of the app writes a run time. */
    fun durationText(ms: Long?): String? {
        if (ms == null || ms <= 0) return null
        val total = ms / 1000
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) {
            String.format(java.util.Locale.ROOT, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(java.util.Locale.ROOT, "%d:%02d", m, s)
        }
    }
}
