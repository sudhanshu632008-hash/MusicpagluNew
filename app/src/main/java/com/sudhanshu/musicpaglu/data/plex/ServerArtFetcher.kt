package com.sudhanshu.musicpaglu.data.plex

import coil3.ImageLoader
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.size.Dimension
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Buffer
import okio.FileSystem

/**
 * The Coil fetch shared by the covers of a music server (Plex, Jellyfin):
 * the size picked from the drawn size, Coil's disk cache read and written
 * under a key with no token and no server address, and the bytes asked of
 * the server only when the cache has none.
 */
object ServerArtFetcher {
    suspend fun fetch(
        url: String,
        options: Options,
        imageLoader: ImageLoader,
        sizeFor: (Int?) -> Int,
        cacheKey: (String, Int) -> String,
        bytes: (String, Int) -> ByteArray,
    ): FetchResult = withContext(Dispatchers.IO) {
        val width = (options.size.width as? Dimension.Pixels)?.px
        val height = (options.size.height as? Dimension.Pixels)?.px
        val size = sizeFor(listOfNotNull(width, height).maxOrNull())
        val key = cacheKey(url, size)
        val disk = imageLoader.diskCache
        disk?.openSnapshot(key)?.let { snapshot ->
            return@withContext SourceFetchResult(
                source = ImageSource(snapshot.data, disk.fileSystem, diskCacheKey = key, closeable = snapshot),
                mimeType = "image/jpeg",
                dataSource = coil3.decode.DataSource.DISK,
            )
        }
        val data = bytes(url, size)
        disk?.openEditor(key)?.let { editor ->
            runCatching {
                disk.fileSystem.write(editor.data) { write(data) }
                editor.commit()
            }.onFailure { runCatching { editor.abort() } }
        }
        SourceFetchResult(
            source = ImageSource(Buffer().write(data), FileSystem.SYSTEM),
            mimeType = "image/jpeg",
            dataSource = coil3.decode.DataSource.NETWORK,
        )
    }
}
