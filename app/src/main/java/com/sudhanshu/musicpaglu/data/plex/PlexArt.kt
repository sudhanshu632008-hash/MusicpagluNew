package com.sudhanshu.musicpaglu.data.plex

import coil3.ImageLoader
import coil3.fetch.FetchResult
import coil3.request.Options
import com.sudhanshu.musicpaglu.data.Http
import okhttp3.Request
import java.io.IOException

/**
 * Covers off the Plex server: `plexart://<server>/<thumb path>` is fetched
 * from the server's picture scaler at the connection in use, with the token
 * in a header. Neither the token nor the connection's address is in the
 * address Dial keeps, or in the key Coil's caches use ([cacheKey]), so a
 * change of connection does not load every cover again.
 */
object PlexArt {
    /** For the media session (notification, lock screen), and a cover drawn at a size not known. */
    private const val SESSION_SIZE = 720

    /**
     * The scaler's sizes: rows, cards, the player, and a page's header or a large player drawn wider than
     * 720 pixels (a tablet's), which came out soft at 720.
     */
    private val SIZES = intArrayOf(160, 360, 720, 1200, 1600)

    /** The smallest of [SIZES] that covers [px] (the drawn size); [SESSION_SIZE] when unknown. */
    fun sizeFor(px: Int?): Int = if (px == null || px <= 0) SESSION_SIZE else SIZES.firstOrNull { it >= px } ?: SIZES.last()

    /** What a cover of [url] at [size] is cached under: no token, no connection. */
    fun cacheKey(url: String, size: Int): String = "$url#$size"

    /** The picture's bytes, [size] pixels square at most. Blocking. */
    fun bytes(url: String, size: Int = SESSION_SIZE): ByteArray {
        val (server, thumb) = PlexConfig.parseArtUrl(url) ?: throw IOException("Not a Plex cover")
        if (server != PlexStore.serverId) throw IOException("A cover from another Plex server")
        val token = PlexStore.serverToken ?: throw IOException("Not signed in to Plex")
        val request = Request.Builder()
            .url(PlexLink.base() + PlexConfig.transcodePath(thumb, size))
            .apply { PlexApi.streamHeaders(token).forEach { (k, v) -> header(k, v) } }
            .get()
            .build()
        return Http.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw PlexHttpException(response.code)
            response.body.bytes()
        }
    }

    /**
     * For Coil, registered with the app's image loader. Keeps what it
     * fetched in Coil's disk cache under [cacheKey], as a network image is,
     * so a list of a big library does not ask the server again next time.
     */
    class Fetcher private constructor(
        private val url: String,
        private val options: Options,
        private val imageLoader: ImageLoader,
    ) : coil3.fetch.Fetcher {
        override suspend fun fetch(): FetchResult =
            ServerArtFetcher.fetch(url, options, imageLoader, { sizeFor(it) }, { u, s -> cacheKey(u, s) }, { u, s -> bytes(u, s) })

        /**
         * Coil turns a string model into a [coil3.Uri] before it asks the
         * fetchers, so this is the one that is used. Only a string fetcher
         * was registered before, it was never reached, and every Plex cover in
         * the app stayed blank (the media session has a loader of its own).
         */
        class UriFactory : coil3.fetch.Fetcher.Factory<coil3.Uri> {
            override fun create(data: coil3.Uri, options: Options, imageLoader: ImageLoader): coil3.fetch.Fetcher? =
                data.toString().takeIf(PlexConfig::isArtUrl)?.let { Fetcher(it, options, imageLoader) }
        }

        /** In case a string model ever reaches the fetchers as it is. */
        class Factory : coil3.fetch.Fetcher.Factory<String> {
            override fun create(data: String, options: Options, imageLoader: ImageLoader): coil3.fetch.Fetcher? =
                if (PlexConfig.isArtUrl(data)) Fetcher(data, options, imageLoader) else null
        }
    }
}
