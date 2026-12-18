package com.sudhanshu.musicpaglu.data

import android.content.Context
import com.sudhanshu.musicpaglu.data.canvas.CanvasRepository
import com.sudhanshu.musicpaglu.data.canvas.VideoLookupStore
import com.sudhanshu.musicpaglu.data.lyrics.LyricsDiskCache
import com.sudhanshu.musicpaglu.data.mixes.MixesDialStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.io.File

/**
 * The one place that deletes what an account left on this device.
 *
 * Each cache on disk that is one account's own is deleted in [clearFor], when
 * that account is signed out or removed. A cache that is not per account, but
 * shows what was played, is deleted in [clearDeviceWide], at a full sign-out.
 * A new cache adds its delete to one of the two.
 */
object AccountCaches {
    /**
     * One thread for every write and delete of these caches, in the order they
     * were asked for: a write that was on its way when the account signed out
     * cannot land after the delete.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val disk: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1)

    private const val TOP_PICKS_FILE_NAME = "top_picks_v4.json"

    /** Where the Top Picks row is kept. One file, which says whose it is. */
    fun topPicksFile(filesDir: File): File = File(filesDir, TOP_PICKS_FILE_NAME)

    /** Deletes everything kept for [listener] (an "account:profile" key; null is a guest). */
    fun clearFor(context: Context, listener: String?) = clearFor(context.cacheDir, context.filesDir, listener) {
        // The artists' stars are one file for every account: it is rebuilt as the dial asks.
        ArtistStarCache.clear(context)
    }

    internal fun clearFor(cacheDir: File, filesDir: File, listener: String?, more: () -> Unit = {}) {
        LibraryDiskCache.clear(cacheDir, listener)
        HomeDiskCache.clear(cacheDir, listener)
        clearTopPicks(filesDir, listener)
        MixesDialStore.clear(cacheDir, listener)
        PinnedPagesStore.clear(cacheDir, listener)
        more()
    }

    private fun clearTopPicks(filesDir: File, listener: String?) {
        val file = topPicksFile(filesDir)
        if (!file.exists()) return
        val owner = runCatching { TopPicks.decode(file.readText()) }.getOrNull()
        // A file that cannot be read is nobody's: it goes too.
        if (owner == null || owner.listener == listener) runCatching { file.delete() }
    }

    /** Deletes the caches that are not one account's own but show what was played. */
    fun clearDeviceWide(context: Context) {
        CanvasRepository.forgetAll(context.cacheDir)
        VideoLookupStore.forgetAll(context.cacheDir)
        LyricsDiskCache.clear()
    }
}
