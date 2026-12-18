package com.sudhanshu.musicpaglu.data

import com.sudhanshu.musicpaglu.data.model.Song

/** One row of a playlist being edited: the same song twice is two rows, each with its own [key]. */
data class PlaylistEntry(val key: String, val song: Song)

/** [songs] as rows, keyed by what tells one entry of a playlist from another. */
fun playlistEntriesOf(songs: List<Song>): List<PlaylistEntry> {
    val seen = HashMap<String, Int>()
    return songs.map { song ->
        val id = song.setVideoId ?: song.localUri ?: song.videoId
        val copy = (seen[id] ?: 0) + 1
        seen[id] = copy
        PlaylistEntry(if (copy == 1) id else "$id#$copy", song)
    }
}

/**
 * The changes Edit Playlist holds until Save: the rows as the playlist has them
 * ([original]) and as the editor leaves them ([entries]). Only moves and
 * removals: nothing is added here.
 */
data class PlaylistDraft(
    val original: List<PlaylistEntry>,
    val entries: List<PlaylistEntry> = original,
) {
    /** Whether there is anything to save. */
    val changed: Boolean get() = entries.map { it.key } != original.map { it.key }

    val removed: List<PlaylistEntry>
        get() {
            val kept = entries.mapTo(HashSet()) { it.key }
            return original.filter { it.key !in kept }
        }

    /** The rows that stay, still in the order the playlist has them. */
    private val keptInOriginalOrder: List<PlaylistEntry>
        get() {
            val kept = entries.mapTo(HashSet()) { it.key }
            return original.filter { it.key in kept }
        }

    /** Whether the rows that stay are in another order than before. */
    val reordered: Boolean get() = entries.map { it.key } != keptInOriginalOrder.map { it.key }

    /** The row at [from] carried to [to]; unchanged where either is not a row. */
    fun move(from: Int, to: Int): PlaylistDraft {
        if (from !in entries.indices || to !in entries.indices || from == to) return this
        val moved = entries.toMutableList()
        moved.add(to, moved.removeAt(from))
        return copy(entries = moved)
    }

    fun remove(keys: Set<String>): PlaylistDraft = copy(entries = entries.filterNot { it.key in keys })

    /** After the removals are saved and the new order is not: only the order is left to save. */
    fun removalsSaved(): PlaylistDraft = copy(original = keptInOriginalOrder)

    /**
     * This edit made to [stored], a list that can hold more than the editor
     * showed (a device file that is missing now): a row it did not show keeps
     * its place, and the others fill the remaining places in their new order.
     */
    fun applyTo(stored: List<Song>): List<Song> {
        val shown = original.mapTo(HashSet()) { it.key }
        val held = playlistEntriesOf(stored)
        val byKey = held.associateBy { it.key }
        val next = entries.iterator()
        return held.mapNotNull { row ->
            when {
                row.key !in shown -> row.song
                next.hasNext() -> next.next().let { byKey[it.key]?.song ?: it.song }
                else -> null
            }
        }
    }
}
