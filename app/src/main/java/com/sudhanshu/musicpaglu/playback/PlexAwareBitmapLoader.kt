package com.sudhanshu.musicpaglu.playback

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.media3.common.util.BitmapLoader
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.session.CacheBitmapLoader
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.sudhanshu.musicpaglu.data.plex.PlexArt
import com.sudhanshu.musicpaglu.data.plex.PlexConfig
import java.util.concurrent.Executors

/**
 * The media session's cover loader (notification, lock screen, Android Auto)
 * with Plex and Jellyfin covers added: a `plexart://` address is fetched
 * through [PlexArt] and a `jellyfinart://` one through JellyfinArt; everything else goes to media3's
 * own loader, as before.
 */
class PlexAwareBitmapLoader private constructor(private val inner: BitmapLoader) : BitmapLoader {
    private val executor = MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())

    override fun supportsMimeType(mimeType: String): Boolean = inner.supportsMimeType(mimeType)

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = inner.decodeBitmap(data)

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        if (uri.scheme == PlexConfig.ART_SCHEME) {
            Futures.transformAsync(
                executor.submit<ByteArray> { PlexArt.bytes(uri.toString()) },
                { bytes -> inner.decodeBitmap(bytes) },
                MoreExecutors.directExecutor(),
            )
        } else if (uri.scheme == com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig.ART_SCHEME) {
            Futures.transformAsync(
                executor.submit<ByteArray> { com.sudhanshu.musicpaglu.data.jellyfin.JellyfinArt.bytes(uri.toString()) },
                { bytes -> inner.decodeBitmap(bytes) },
                MoreExecutors.directExecutor(),
            )
        } else {
            inner.loadBitmap(uri)
        }

    companion object {
        /** media3's default loader (cached, from any data source), with Plex covers. */
        fun create(context: Context): BitmapLoader =
            CacheBitmapLoader(PlexAwareBitmapLoader(DataSourceBitmapLoader(context)))
    }
}
