package com.sudhanshu.musicpaglu.data.jellyfin

import coil3.ImageLoader
import coil3.fetch.FetchResult
import coil3.request.Options
import com.sudhanshu.musicpaglu.data.plex.ServerArtFetcher
import okhttp3.Request
import java.io.IOException

/**
 * Covers off the Jellyfin server: `jellyfinart://<server>/<item>[/<tag>]`
 * is fetched from the server's picture scaler at the address in use.
 * Neither the address nor the token is in the address Dial keeps, or in the
 * key Coil's caches use ([cacheKey]). The tag changes when the picture
 * does, so a new picture is a new key.
 */
object JellyfinArt {
    /** For the media session (notification, lock screen), and a cover drawn at a size not known. */
    private const val SESSION_SIZE = 720

    /**
     * The sizes asked for: rows, cards, the player, and a page's header or a large player drawn wider than
     * 720 pixels (a tablet's), which came out soft at 720.
     */
    private val SIZES = intArrayOf(160, 360, 720, 1200, 1600)

    /** The smallest of [SIZES] that covers [px] (the drawn size); [SESSION_SIZE] when unknown. */
    fun sizeFor(px: Int?): Int = if (px == null || px <= 0) SESSION_SIZE else SIZES.firstOrNull { it >= px } ?: SIZES.last()

    /** What a cover of [url] at [size] is cached under: no token, no address. */
    fun cacheKey(url: String, size: Int): String = "$url#$size"

    /** The picture's bytes, [size] pixels on its long side at most. Blocking. */
    fun bytes(url: String, size: Int = SESSION_SIZE): ByteArray {
        val art = JellyfinConfig.parseArtUrl(url) ?: throw IOException("Not a Jellyfin cover")
        val account = JellyfinStore.account ?: throw IOException("Not signed in to Jellyfin")
        if (art.serverId != account.serverId) throw IOException("A cover from another Jellyfin server")
        val request = Request.Builder().url(account.base + JellyfinConfig.imagePath(art, size)).get().build()
        return JellyfinHttp.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw JellyfinHttpException(response.code)
            response.body.bytes()
        }
    }

    /** For Coil, registered with the app's image loader, as Plex's is. */
    class Fetcher private constructor(
        private val url: String,
        private val options: Options,
        private val imageLoader: ImageLoader,
    ) : coil3.fetch.Fetcher {
        override suspend fun fetch(): FetchResult =
            ServerArtFetcher.fetch(url, options, imageLoader, { sizeFor(it) }, { u, s -> cacheKey(u, s) }, { u, s -> bytes(u, s) })

        /** Coil turns a string model into a [coil3.Uri] before it asks the fetchers. */
        class UriFactory : coil3.fetch.Fetcher.Factory<coil3.Uri> {
            override fun create(data: coil3.Uri, options: Options, imageLoader: ImageLoader): coil3.fetch.Fetcher? =
                data.toString().takeIf(JellyfinConfig::isArtUrl)?.let { Fetcher(it, options, imageLoader) }
        }

        class Factory : coil3.fetch.Fetcher.Factory<String> {
            override fun create(data: String, options: Options, imageLoader: ImageLoader): coil3.fetch.Fetcher? =
                if (JellyfinConfig.isArtUrl(data)) Fetcher(data, options, imageLoader) else null
        }
    }
}
