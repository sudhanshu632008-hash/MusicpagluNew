package com.sudhanshu.musicpaglu.data.mixes

import android.content.Context
import com.sudhanshu.musicpaglu.data.AccountCaches
import com.sudhanshu.musicpaglu.data.LibraryDiskCache
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/** One deal of the Mixes Dial, with what it was dealt for. */
data class MixesDeal(
    val dealtAtMs: Long,
    val sleepTime: Boolean,
    val spotify: Boolean,
    val tiles: List<ShelfItem>,
    /** The tiles that show their name: see [MixesDial.named]. */
    val named: Set<String>,
)

/**
 * The Mixes Dial's last deal, shown at once at the next start. A new one is
 * dealt only when this one is [FRESH_MS] old, when the listener pulls Home to
 * refresh, or when what it was dealt for has changed (see [shouldDeal]).
 *
 * It is one file for each listener (see [LibraryDiskCache]), deleted when the
 * account signs out.
 */
object MixesDialStore {
    /** How long a deal stays on the page. */
    const val FRESH_MS = 6 * 60 * 60 * 1000L

    /** Whose deal is held, and whether it may be written to disk. */
    data class Owner(val listener: String?, val keep: Boolean)

    private val _deal = MutableStateFlow<MixesDeal?>(null)

    /** The deal on the page; null until there is one. */
    val deal: StateFlow<MixesDeal?> = _deal.asStateFlow()

    @Volatile
    var owner: Owner? = null
        private set

    /**
     * Shows [listener]'s deal from now on: another listener's goes at once,
     * and this one's is read from disk, unless [keep] is false (an account
     * that has nothing on disk).
     */
    suspend fun load(context: Context, listener: String?, keep: Boolean) {
        val next = Owner(listener, keep)
        synchronized(this) {
            if (owner == next) return
            owner = next
            _deal.value = null
            MixesDial.named.value = emptySet()
        }
        if (!keep) return
        val dir = context.applicationContext.cacheDir
        val kept = withContext(AccountCaches.disk) { LibraryDiskCache.readMixes(dir, listener) } ?: return
        synchronized(this) {
            if (owner == next && _deal.value == null) {
                MixesDial.named.value = kept.named
                _deal.value = kept
            }
        }
    }

    /**
     * Puts [deal] on the page and keeps it, if the listener is still
     * [dealtFor]. A deal that found nothing is shown, as the empty page it is,
     * but not written.
     */
    suspend fun put(context: Context, dealtFor: Owner?, deal: MixesDeal) {
        synchronized(this) {
            if (owner != dealtFor) return
            MixesDial.named.value = deal.named
            _deal.value = deal
        }
        if (dealtFor == null || !dealtFor.keep || deal.tiles.isEmpty()) return
        val dir = context.applicationContext.cacheDir
        withContext(AccountCaches.disk) {
            // A sign-out that came in between has deleted the file: leave it so.
            if (owner == dealtFor) LibraryDiskCache.writeMixes(dir, dealtFor.listener, deal)
        }
    }

    /** Forgets what is held for [listener]: when the account signs out. */
    fun clear(dir: File, listener: String?) {
        synchronized(this) {
            if (owner?.listener == listener) {
                owner = null
                _deal.value = null
                MixesDial.named.value = emptySet()
            }
        }
        runCatching { LibraryDiskCache.mixesFile(dir, listener).delete() }
    }

    /**
     * Whether a new deal is due: there is none, the listener [pulled] to
     * refresh since it was dealt, the night hours or the Spotify account have
     * changed since, or it is [FRESH_MS] old.
     */
    fun shouldDeal(kept: MixesDeal?, now: Long, sleepTime: Boolean, spotify: Boolean, pulled: Boolean): Boolean {
        if (kept == null || pulled) return true
        if (kept.sleepTime != sleepTime || kept.spotify != spotify) return true
        // A negative age is a clock that was set back.
        return now - kept.dealtAtMs !in 0 until FRESH_MS
    }

    /**
     * [fresh] laid out over [shown]: a tile that is in both stays where it
     * was, and the other places take the new tiles in the order they were dealt.
     */
    fun merge(shown: List<ShelfItem>, fresh: List<ShelfItem>): List<ShelfItem> {
        val byId = LinkedHashMap<String, ShelfItem>()
        fresh.forEach { item -> byId.getOrPut(idOf(item)) { item } }
        val places = arrayOfNulls<ShelfItem>(byId.size)
        shown.take(places.size).forEachIndexed { index, old ->
            places[index] = byId.remove(idOf(old))
        }
        val rest = byId.values.iterator()
        return places.map { it ?: rest.next() }
    }

    /**
     * Whether [fresh] is a whole enough deal to take the place of [shown]. A
     * read that mostly failed (no network) deals only a few tiles: the kept
     * ones are better.
     */
    fun worthShowing(fresh: List<ShelfItem>, shown: List<ShelfItem>): Boolean =
        fresh.isNotEmpty() && fresh.size * 3 >= shown.size * 2

    private fun idOf(item: ShelfItem): String = item.videoId ?: item.browseId ?: item.title
}
