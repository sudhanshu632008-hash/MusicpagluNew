package com.sudhanshu.musicpaglu.playback

import android.net.Uri
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.sudhanshu.musicpaglu.data.NerdStats
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinHttp
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinStore
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import java.io.IOException

/**
 * Plays `jellyfin://<server>/<itemId>` tracks: the stream's address is
 * worked out only now, at open time, from the address in use and Dial's
 * streaming quality, and read with the Jellyfin client ([JellyfinHttp]),
 * which adds the token in a header. Neither the disk cache's key (the
 * `jellyfin://` uri, above this) nor any error carries the token or the
 * server's address.
 */
class JellyfinDataSource : DataSource {
    private val http: DataSource = OkHttpDataSource.Factory(JellyfinHttp.client).createDataSource()
    private var openedUri: Uri? = null

    override fun addTransferListener(transferListener: TransferListener) {
        http.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val uri = dataSpec.uri.toString()
        val (server, itemId) = JellyfinConfig.parseUri(uri) ?: throw IOException("Not a Jellyfin track")
        val account = JellyfinStore.account?.takeIf { it.token.isNotBlank() }
            ?: throw IOException("Sign in to Jellyfin to play this song")
        if (server != account.serverId) throw IOException("This song is on another Jellyfin server")
        val rate = JellyfinConfig.bitrateFor(AppSettings.effectiveAudioQuality.maxKbps)
        val target = account.base + JellyfinConfig.streamPath(itemId, account.userId, JellyfinStore.deviceId, rate)
        val spec = dataSpec.buildUpon()
            .setUri(Uri.parse(target))
            .setKey(dataSpec.key ?: uri)
            .build()
        try {
            val length = http.open(spec)
            openedUri = dataSpec.uri
            NerdStats.recordSource(dataSpec.key, "Jellyfin")
            return length
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            runCatching { http.close() }
            throw IOException(
                if (e.responseCode == 401) "Signed out of Jellyfin. Sign in again." else "Jellyfin answered ${e.responseCode}",
            )
        } catch (e: IOException) {
            runCatching { http.close() }
            throw IOException("Could not reach the Jellyfin server")
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int = http.read(buffer, offset, length)

    override fun getUri(): Uri? = openedUri

    override fun getResponseHeaders(): Map<String, List<String>> = http.responseHeaders

    override fun close() {
        openedUri = null
        http.close()
    }
}
