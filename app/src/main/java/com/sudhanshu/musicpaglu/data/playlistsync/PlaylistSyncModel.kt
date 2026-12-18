package com.sudhanshu.musicpaglu.data.playlistsync

import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.plex.PlexConfig
import com.sudhanshu.musicpaglu.data.spotify.SPOTIFY_PAGE_PREFIX
import com.sudhanshu.musicpaglu.data.spotify.SpotifyLibrary
import kotlinx.serialization.Serializable

/** A service a playlist can be copied to and kept the same on. [label] is its own name, in every language. */
@Serializable
enum class SyncService(val label: String) {
    YOUTUBE_MUSIC("YouTube Music"),
    SPOTIFY("Spotify"),
    PLEX("Plex"),
    JELLYFIN("Jellyfin"),
}

/** A song as the sync names it: enough to find it on another service. */
@Serializable
data class SyncSong(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationSec: Int? = null,
)

/** One copy of a YouTube Music playlist on another service. */
@Serializable
data class PlaylistCopy(
    val service: SyncService,
    val playlistId: String,
    /** Which server the copy is on, for Plex and Jellyfin; blank for a service with one place. */
    val server: String = "",
    /**
     * The YouTube Music video id of each song the sync matched, to that song's
     * id on the service. Only these are ever taken out or moved there.
     */
    val tracks: Map<String, String> = emptyMap(),
)

/** A YouTube Music playlist and the copies kept the same as it. */
@Serializable
data class PlaylistLink(
    /** The playlist's id, without the "VL" a page id starts with. */
    val youTubeId: String,
    val name: String,
    val copies: List<PlaylistCopy>,
)

/** Something done to a synced playlist in Dial that is still to be done to one of its copies. */
@Serializable
data class PlaylistChange(
    val youTubeId: String,
    val service: SyncService,
    val added: List<SyncSong> = emptyList(),
    /** Video ids that are no longer in the playlist. */
    val removed: List<String> = emptyList(),
    /** Every video id of the playlist in its new order; empty where the order did not change. */
    val order: List<String> = emptyList(),
    val tries: Int = 0,
)

/** A row of a playlist on a service: [entryId] names its place, [trackId] its song. */
data class RemoteEntry(val entryId: String, val trackId: String)

/** [entry] moved to just after [after], or to the top where that is null. */
data class EntryMove(val entry: RemoteEntry, val after: RemoteEntry?)

fun youTubeKey(browseId: String): String = browseId.removePrefix("VL")

fun List<PlaylistLink>.linkOf(youTubeBrowseId: String): PlaylistLink? =
    youTubeKey(youTubeBrowseId).let { key -> firstOrNull { it.youTubeId == key } }

/** The link the playlist page [browseId] is part of, as the original or as a copy. */
fun List<PlaylistLink>.linkTouching(browseId: String): PlaylistLink? {
    fun copyOn(service: SyncService, id: String) =
        firstOrNull { link -> link.copies.any { it.service == service && it.playlistId == id } }
    if (browseId.startsWith(SPOTIFY_PAGE_PREFIX)) {
        return copyOn(SyncService.SPOTIFY, browseId.removePrefix(SPOTIFY_PAGE_PREFIX))
    }
    PlexConfig.playlistKeyOf(browseId)?.let { return copyOn(SyncService.PLEX, it) }
    JellyfinConfig.playlistIdOf(browseId)?.let { return copyOn(SyncService.JELLYFIN, it) }
    return if (browseId.startsWith("VL")) linkOf(browseId) else null
}

/** These links with [copy] added to the playlist [youTubeId], in place of any copy on the same service. */
fun List<PlaylistLink>.withCopy(youTubeId: String, name: String, copy: PlaylistCopy): List<PlaylistLink> {
    val key = youTubeKey(youTubeId)
    val old = linkOf(key)
    val copies = old?.copies.orEmpty().filterNot { it.service == copy.service } + copy
    return filterNot { it.youTubeId == key } + PlaylistLink(key, name, copies)
}

/** These links without the copy of [youTubeId] on [service]; a link with no copy left goes. */
fun List<PlaylistLink>.withoutCopy(youTubeId: String, service: SyncService): List<PlaylistLink> {
    val key = youTubeKey(youTubeId)
    return mapNotNull { link ->
        if (link.youTubeId != key) {
            link
        } else {
            link.copy(copies = link.copies.filterNot { it.service == service }).takeIf { it.copies.isNotEmpty() }
        }
    }
}

/** A playlist on one service, as a delete names it. [server] is for Plex and Jellyfin. */
data class ServicePlaylist(
    val service: SyncService,
    /** Its id there; a YouTube Music one without the "VL". */
    val id: String,
    val name: String,
    val server: String = "",
)

/** A delete waiting for its yes: [playlist], and the playlists [synced] with it, which stay unless ticked. */
data class PlaylistDeletion(val playlist: ServicePlaylist, val synced: List<ServicePlaylist>) {
    /** What is deleted with [ticked] ticked, the playlist asked for first. */
    fun chosen(ticked: Set<ServicePlaylist>): List<ServicePlaylist> = listOf(playlist) + synced.filter { it in ticked }
}

/** The playlists synced with [playlist]: the YouTube Music one and its copies, [playlist] itself left out. */
fun List<PlaylistLink>.syncedWith(playlist: ServicePlaylist): List<ServicePlaylist> = flatMap { link ->
    val all = listOf(ServicePlaylist(SyncService.YOUTUBE_MUSIC, link.youTubeId, link.name)) +
        link.copies.map { ServicePlaylist(it.service, it.playlistId, link.name, it.server) }
    val others = all.filterNot { it.service == playlist.service && it.id == playlist.id }
    if (others.size < all.size) others else emptyList()
}.distinctBy { it.service to it.id }

/** These links once the playlists [gone] are deleted: a link whose original went, or with no copy left, goes. */
fun List<PlaylistLink>.withoutDeleted(gone: List<ServicePlaylist>): List<PlaylistLink> {
    val deleted = gone.mapTo(HashSet()) { it.service to it.id }
    return mapNotNull { link ->
        if ((SyncService.YOUTUBE_MUSIC to link.youTubeId) in deleted) return@mapNotNull null
        val copies = link.copies.filterNot { (it.service to it.playlistId) in deleted }
        link.copy(copies = copies).takeIf { copies.isNotEmpty() }
    }
}

/** What a delete did: the playlists that are [gone], and those a service would not delete. */
data class Deleted(val gone: List<ServicePlaylist>, val failed: List<ServicePlaylist>)

/**
 * Deletes [chosen] with [delete]. The first is the one asked for: where that
 * fails, nothing else is touched. Each of the others is tried whatever happens
 * to the rest, and what is already gone stays gone.
 */
suspend fun deleteInTurn(chosen: List<ServicePlaylist>, delete: suspend (ServicePlaylist) -> Boolean): Deleted {
    val gone = ArrayList<ServicePlaylist>()
    val failed = ArrayList<ServicePlaylist>()
    for (playlist in chosen) {
        if (delete(playlist)) gone += playlist else failed += playlist
        if (gone.isEmpty()) break
    }
    return Deleted(gone, failed)
}

/** Whether the Spotify playlist [id], made by [owner], is one the account [account] can delete. */
fun ownsSpotifyPlaylist(id: String, owner: String?, account: String?): Boolean =
    id != SpotifyLibrary.LIKED_ID && !owner.isNullOrBlank() && owner == account

/** What a copy and its YouTube Music playlist hold: the songs on both, and those on one side only. */
data class SyncSides(
    /** The songs the sync matched. */
    val synced: List<Song>,
    /** In the copy, with no match in the YouTube Music playlist. */
    val notOnYouTube: List<Song>,
    /** In the YouTube Music playlist, with no match in the copy. */
    val notOnCopy: List<Song>,
)

/**
 * Sorts the songs of the YouTube Music playlist ([youTube]) and of its copy
 * ([remote], each row's videoId its id on the service; empty where the copy
 * was not read) by what [tracks], the sync's matches, ties together.
 */
fun syncSides(tracks: Map<String, String>, youTube: List<Song>, remote: List<Song>): SyncSides {
    val mine = youTube.distinctBy { it.videoId }
    val theirs = remote.distinctBy { it.videoId }
    val (matched, alone) = mine.partition { it.videoId in tracks }
    val shown = matched.mapTo(HashSet()) { tracks.getValue(it.videoId) }
    val held = tracks.values.toHashSet()
    // A match YouTube Music does not list yet is shown as the copy has it.
    val unlisted = theirs.filter { it.videoId in held && it.videoId !in shown }
    return SyncSides(matched + unlisted, theirs.filterNot { it.videoId in held }, alone)
}

/** [tracks] with the video [videoId] tied to [remoteId]; null where either is tied to another song already. */
fun withMatch(tracks: Map<String, String>, videoId: String, remoteId: String): Map<String, String>? = when {
    tracks[videoId] == remoteId -> tracks
    videoId in tracks || remoteId in tracks.values -> null
    else -> tracks + (videoId to remoteId)
}

/** The ids to add to a playlist that holds [held]: each once, in order, none it has already. */
fun idsToAdd(matched: List<String>, held: Collection<String>): List<String> {
    val there = held.toHashSet()
    return matched.distinct().filterNot { it in there }
}

/**
 * The rows to take out of a copy when the videos [removed] leave the playlist:
 * only songs the sync matched, and none that a video still in it is matched to.
 */
fun entriesToRemove(entries: List<RemoteEntry>, tracks: Map<String, String>, removed: Collection<String>): List<RemoteEntry> {
    val gone = removed.toHashSet()
    val kept = tracks.filterKeys { it !in gone }.values.toHashSet()
    val targets = gone.mapNotNull { tracks[it] }.toHashSet() - kept
    return entries.filter { it.trackId in targets }
}

/**
 * [entries] with the songs the sync matched put in the order of [order] (video
 * ids). Every other row keeps its place.
 */
fun reordered(entries: List<RemoteEntry>, tracks: Map<String, String>, order: List<String>): List<RemoteEntry> {
    val rank = HashMap<String, Int>()
    order.forEachIndexed { index, videoId -> tracks[videoId]?.let { rank.getOrPut(it) { index } } }
    val ranked = entries.filter { it.trackId in rank }.sortedBy { rank.getValue(it.trackId) }.iterator()
    return entries.map { if (it.trackId in rank) ranked.next() else it }
}

/**
 * The fewest single moves that turn [current] into [wanted], to be made one at
 * a time in this order. Both hold the same rows.
 */
fun movesBetween(current: List<RemoteEntry>, wanted: List<RemoteEntry>): List<EntryMove> {
    val place = wanted.withIndex().associate { (index, entry) -> entry to index }
    val stay = longestRising(current.mapNotNull { place[it] }).toHashSet()
    return wanted.mapIndexedNotNull { index, entry ->
        if (index in stay) null else EntryMove(entry, wanted.getOrNull(index - 1))
    }
}

/** The longest rising run (not necessarily unbroken) in [values], which are all different. */
private fun longestRising(values: List<Int>): List<Int> {
    // ends[n] is where the best run of length n + 1 ends: the lowest value it can end on.
    val ends = ArrayList<Int>()
    val before = IntArray(values.size) { -1 }
    values.forEachIndexed { i, value ->
        var low = 0
        var high = ends.size
        while (low < high) {
            val mid = (low + high) / 2
            if (values[ends[mid]] < value) low = mid + 1 else high = mid
        }
        if (low > 0) before[i] = ends[low - 1]
        if (low == ends.size) ends.add(i) else ends[low] = i
    }
    val run = ArrayList<Int>()
    var at = ends.lastOrNull() ?: -1
    while (at >= 0) {
        run.add(values[at])
        at = before[at]
    }
    return run.asReversed()
}
