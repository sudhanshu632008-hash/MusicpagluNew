package com.sudhanshu.musicpaglu.data.playlistsync

/**
 * Does [change] to [copy] on [target], and gives the copy as it is after.
 *
 * Only what the change names is touched, and only songs the sync matched are
 * taken out or moved, so a copy is never emptied or rebuilt. Each step looks at
 * the copy first, so a change that failed half way can be made again.
 */
suspend fun applyChange(target: SyncTarget, copy: PlaylistCopy, change: PlaylistChange): PlaylistCopy {
    var tracks = copy.tracks
    if (change.removed.isNotEmpty()) {
        val out = entriesToRemove(target.entries(copy.playlistId), tracks, change.removed)
        if (out.isNotEmpty()) target.remove(copy.playlistId, out)
        tracks = tracks - change.removed.toSet()
    }
    if (change.added.isNotEmpty()) {
        val found = change.added.mapNotNull { song ->
            (tracks[song.videoId] ?: target.find(song))?.let { song.videoId to it }
        }
        if (found.isNotEmpty()) {
            val fresh = idsToAdd(found.map { it.second }, target.entries(copy.playlistId).map { it.trackId })
            if (fresh.isNotEmpty()) target.add(copy.playlistId, fresh)
            tracks = tracks + found
        }
    }
    if (change.order.isNotEmpty()) {
        val entries = target.entries(copy.playlistId)
        val wanted = reordered(entries, tracks, change.order)
        if (wanted != entries) target.reorder(copy.playlistId, entries, wanted)
    }
    return copy.copy(tracks = tracks)
}
