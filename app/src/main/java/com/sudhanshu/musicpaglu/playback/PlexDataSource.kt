package com.sudhanshu.musicpaglu.playback

import android.net.Uri
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.sudhanshu.musicpaglu.data.Http
import com.sudhanshu.musicpaglu.data.NerdStats
import com.sudhanshu.musicpaglu.data.plex.PlexApi
import com.sudhanshu.musicpaglu.data.plex.PlexConfig
import com.sudhanshu.musicpaglu.data.plex.PlexLibrary
import com.sudhanshu.musicpaglu.data.plex.PlexLink
import com.sudhanshu.musicpaglu.data.plex.PlexStore
import java.io.IOException

/**
 * Plays `plex://<server>/<ratingKey>` tracks: the file's address on the
 * server is worked out only now, at open time, from the connection in use
 * and the track's part key, and read over HTTPS with OkHttp.
 *
 * The token rides in a header, never in the address, so neither the disk
 * cache's key (the `plex://` uri, above this) nor any error carries it.
 * A failure to connect drops the connection in use and tries once more on
 * the next address; a 404 asks the server for the track's file again (it
 * was replaced or moved since the library was read).
 */
class PlexDataSource : DataSource {
    private val http: DataSource = OkHttpDataSource.Factory(Http.client).createDataSource()
    private var openedUri: Uri? = null

    override fun addTransferListener(transferListener: TransferListener) {
        http.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val uri = dataSpec.uri.toString()
        val (server, ratingKey) = PlexConfig.parseUri(uri) ?: throw IOException("Not a Plex track")
        val token = PlexStore.serverToken ?: throw IOException("Sign in to Plex to play this song")
        if (server != PlexStore.serverId) throw IOException("This song is on another Plex server")
        var part = PlexLibrary.partKey(ratingKey) ?: freshPart(ratingKey)
        var lastError: IOException? = null
        for (attempt in 0 until 3) {
            val target = streamUrl(PlexLink.base(), part)
            val spec = dataSpec.buildUpon()
                .setUri(Uri.parse(target))
                .setHttpRequestHeaders(dataSpec.httpRequestHeaders + PlexApi.streamHeaders(token))
                .setKey(dataSpec.key ?: uri)
                .build()
            try {
                val length = http.open(spec)
                openedUri = dataSpec.uri
                NerdStats.recordSource(dataSpec.key, "Plex")
                return length
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                runCatching { http.close() }
                lastError = IOException("Plex answered ${e.responseCode}")
                if (e.responseCode != 404 || attempt > 0) throw lastError
                part = freshPart(ratingKey)
            } catch (e: IOException) {
                runCatching { http.close() }
                lastError = IOException("Could not reach the Plex server")
                PlexLink.invalidate()
            }
        }
        throw lastError ?: IOException("Could not reach the Plex server")
    }

    private fun freshPart(ratingKey: String): String =
        (PlexApi.partKeyOf(ratingKey) ?: throw IOException("Plex has no file for this song"))
            .also { PlexLibrary.rememberPartKey(ratingKey, it) }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int = http.read(buffer, offset, length)

    override fun getUri(): Uri? = openedUri

    override fun getResponseHeaders(): Map<String, List<String>> = http.responseHeaders

    override fun close() {
        openedUri = null
        http.close()
    }

    companion object {
        /** The stream's address: [base] (the connection in use) and the file's part key. */
        fun streamUrl(base: String, partKey: String): String =
            base.trimEnd('/') + "/" + partKey.trimStart('/')
    }
}
