package com.sudhanshu.musicpaglu.data

import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.LIBRARY_PART_LIKED
import com.sudhanshu.musicpaglu.data.model.LIBRARY_PART_SONGS
import com.sudhanshu.musicpaglu.data.model.LibraryPage
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.Song

/**
 * How a fresh read of the account's library meets the copy already on screen
 * (read from [LibraryDiskCache] at launch, or from the last read).
 *
 * Two jobs. First, a part of the read that failed ([LibraryPage.failedParts])
 * is not a part the account lost: the old copy of it stays. Second, an item
 * that did not change keeps its old instance, and a list that did not change
 * is the old list, so the screen sees only what really differs: lists keyed
 * with [uniqueKeys] then move the items that stay, and add or remove the rest.
 *
 * Pure, so every rule here is tested without a device.
 */
object LibraryMerge {

    /** The page after [fresh] landed on [old]; [old] itself when nothing changed. */
    fun merge(old: LibraryPage?, fresh: LibraryPage): LibraryPage {
        val failed = fresh.failedParts
        if (old == null) return fresh.copy(failedParts = emptySet())
        val liked = if (LIBRARY_PART_LIKED in failed) old.likedSongs else reuseSongs(old.likedSongs, fresh.likedSongs)
        val added = if (LIBRARY_PART_SONGS in failed) old.librarySongs else reuseSongs(old.librarySongs, fresh.librarySongs)
        val merged = LibraryPage(
            likedSongs = liked,
            librarySongs = added,
            shelves = mergeShelves(old.shelves, fresh.shelves, failed),
            likedContinuation = fresh.likedContinuation,
        )
        return if (merged == old) old else merged
    }

    /** The whole-library song list after [fresh] landed on [old]; [old] itself when nothing changed. */
    fun mergeSongs(old: List<Song>?, fresh: List<Song>): List<Song> =
        if (old == null) fresh else reuseSongs(old, fresh)

    /**
     * [songs] with one song added to or taken out of the library: out when
     * [inLibrary] is false, in at the head when it is true and [song] is known
     * (the library lists its newest first). The same list when nothing changes.
     */
    fun withSong(songs: List<Song>, videoId: String, inLibrary: Boolean, song: Song?): List<Song> =
        if (inLibrary) {
            if (song == null || songs.any { it.videoId == videoId }) songs else listOf(song) + songs
        } else {
            if (songs.none { it.videoId == videoId }) songs else songs.filterNot { it.videoId == videoId }
        }

    /** [fresh] in its own order, an item equal to one of [old] (same key) being that one. [old] itself when all are the same. */
    fun <T> reuse(old: List<T>, fresh: List<T>, key: (T) -> String): List<T> {
        if (old.isEmpty()) return fresh
        if (fresh.isEmpty()) return fresh
        val byKey = HashMap<String, T>(old.size * 2)
        uniqueKeys(old, key).forEachIndexed { index, k -> byKey[k] = old[index] }
        val freshKeys = uniqueKeys(fresh, key)
        val out = ArrayList<T>(fresh.size)
        var same = fresh.size == old.size
        fresh.forEachIndexed { index, item ->
            val before = byKey[freshKeys[index]]
            val use = if (before != null && before == item) before else item
            out += use
            if (same && old[index] != use) same = false
        }
        return if (same) old else out
    }

    private fun reuseSongs(old: List<Song>, fresh: List<Song>): List<Song> = reuse(old, fresh, ::songKey)

    private fun mergeShelves(old: List<HomeShelf>, fresh: List<HomeShelf>, failed: Set<String>): List<HomeShelf> {
        val oldByTitle = old.associateBy { it.title }
        val out = fresh.mapTo(ArrayList()) { shelf ->
            val before = oldByTitle[shelf.title] ?: return@mapTo shelf
            val merged = shelf.copy(items = reuse(before.items, shelf.items, ::shelfItemKey))
            if (merged == before) before else merged
        }
        // A shelf whose read failed is kept where it was, not dropped.
        old.forEachIndexed { index, shelf ->
            if (shelf.title in failed && out.none { it.title == shelf.title }) {
                out.add(index.coerceAtMost(out.size), shelf)
            }
        }
        return if (out == old) old else out
    }

    /**
     * One key per item, in order, that no other item of the list shares: the
     * first with a key keeps it, a repeat gets "#2", "#3" and so on. A lazy
     * list refuses two items with one key, and a key that is the item's
     * place in the list (as the song rows had) cannot follow the item when
     * the list changes around it.
     */
    fun <T> uniqueKeys(items: List<T>, key: (T) -> String): List<String> {
        val seen = HashMap<String, Int>(items.size * 2)
        return items.map { item ->
            val base = key(item)
            val count = (seen[base] ?: 0) + 1
            seen[base] = count
            if (count == 1) base else "$base#$count"
        }
    }

    /** The stable key of a song row. */
    fun songKey(song: Song): String = song.videoId.ifBlank { "${song.title}|${song.artist}" }

    /** The stable key of a card. */
    fun shelfItemKey(item: ShelfItem): String =
        item.browseId ?: item.videoId ?: "${item.title}|${item.subtitle}"
}
