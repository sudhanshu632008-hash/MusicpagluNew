package com.sudhanshu.musicpaglu.data

import com.sudhanshu.musicpaglu.data.LikesToLibrary.Count
import com.sudhanshu.musicpaglu.data.LikesToLibrary.End
import com.sudhanshu.musicpaglu.data.LikesToLibrary.Liked
import com.sudhanshu.musicpaglu.data.LikesToLibrary.Outcome
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One liked song that "Sync likes to library" could not add: no match on
 * YouTube Music ([failed] false), or a match or an add that failed
 * ([failed] true). Shown on the results page, picked by hand there, and
 * tried again by its Re-scan.
 */
@Serializable
data class LikesMissed(
    val source: LikeSource,
    val key: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationSec: Int? = null,
    val durationText: String? = null,
    val thumb: String? = null,
    /** The source's own song id (a Plex or Jellyfin row's), to link the song by hand. */
    val songId: String? = null,
    /** The YouTube Music song, when one was found: a song whose add failed. */
    val videoId: String? = null,
    val failed: Boolean = false,
) {
    /** Unique over every source: two sources can use the same key. */
    val id: String get() = "${source.name}|$key"

    /** Whether a tap picks its song by hand: a song from Spotify, Plex or Jellyfin. YouTube's are its own songs. */
    val pickable: Boolean get() = source != LikeSource.YOUTUBE

    /** As the engine reads it again, for a Re-scan. */
    fun liked(videoId: String? = this.videoId): Liked = Liked(
        key = key,
        videoId = videoId,
        title = title,
        artist = artist,
        album = album,
        durationSec = durationSec,
        durationText = durationText,
        thumb = thumb,
        songId = songId,
    )
}

/** What the last sync (or Re-scan) left: counts per source and the songs it could not add. Kept on the device. */
@Serializable
data class LikesSyncResults(
    val at: Long = 0,
    val end: End? = null,
    val counts: Map<LikeSource, Count> = emptyMap(),
    val missed: List<LikesMissed> = emptyList(),
) {
    val totals: Count get() = counts.values.fold(Count()) { sum, count -> sum + count }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

        fun encode(results: LikesSyncResults): String = json.encodeToString(serializer(), results)

        /** Null for no text or text that does not read. */
        fun decode(text: String?): LikesSyncResults? =
            text?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() }

        /**
         * The list entry for one song's [outcome], or null when it has none:
         * added, already there, the same song twice, and a YouTube song with
         * no add token (a video or an episode: nothing to match, nothing to add).
         */
        fun missedOf(source: LikeSource, item: Liked, videoId: String?, outcome: Outcome): LikesMissed? {
            val failed = when (outcome) {
                Outcome.NOT_FOUND -> if (source == LikeSource.YOUTUBE) return null else false
                Outcome.FAILED -> true
                else -> return null
            }
            return LikesMissed(
                source = source,
                key = item.key,
                title = item.title.ifBlank { item.key },
                artist = item.artist,
                album = item.album,
                durationSec = item.durationSec,
                durationText = item.durationText,
                thumb = item.thumb,
                songId = item.songId,
                videoId = videoId ?: item.videoId,
                failed = failed,
            )
        }

        /** [count] with one song moved from where [entry] counts it to [outcome]. */
        fun moved(count: Count, entry: LikesMissed, outcome: Outcome): Count {
            val from = if (entry.failed) count.copy(failed = (count.failed - 1).coerceAtLeast(0))
            else count.copy(notFound = (count.notFound - 1).coerceAtLeast(0))
            return when (outcome) {
                Outcome.ADDED -> from.copy(added = from.added + 1)
                Outcome.ALREADY, Outcome.DUPLICATE -> from.copy(already = from.already + 1)
                Outcome.NOT_FOUND -> from.copy(notFound = from.notFound + 1)
                Outcome.FAILED -> from.copy(failed = from.failed + 1)
            }
        }

        /** What a song's new [outcome] makes of [before]: off the list when it is now in the library, else updated. */
        fun applied(before: LikesSyncResults, entry: LikesMissed, outcome: Outcome, videoId: String?): LikesSyncResults {
            val count = before.counts[entry.source]?.let { moved(it, entry, outcome) }
            val counts = if (count != null) before.counts + (entry.source to count) else before.counts
            // A YouTube song with no add token can never be added: off the list too.
            val gone = outcome == Outcome.ADDED || outcome == Outcome.ALREADY || outcome == Outcome.DUPLICATE ||
                (outcome == Outcome.NOT_FOUND && entry.source == LikeSource.YOUTUBE)
            val missed = when {
                gone -> before.missed.filterNot { it.id == entry.id }
                else -> before.missed.map {
                    if (it.id == entry.id) it.copy(failed = outcome == Outcome.FAILED, videoId = videoId ?: it.videoId) else it
                }
            }
            return before.copy(counts = counts, missed = missed)
        }

        /**
         * After a song was picked by hand: [outcome] is what adding the pick did.
         * A pick that cannot be added (no add token) still leaves the list: the
         * song is linked, and nothing more can be done for it.
         */
        fun afterPick(before: LikesSyncResults, entry: LikesMissed, videoId: String, outcome: Outcome): LikesSyncResults =
            if (outcome == Outcome.NOT_FOUND) {
                before.copy(missed = before.missed.filterNot { it.id == entry.id })
            } else {
                applied(before, entry, outcome, videoId)
            }

        /**
         * What a Re-scan reads, per source in the sync's order: only the
         * list's songs. A YouTube song (its add failed) keeps its video id
         * and is tried again as it is; the others are matched again.
         */
        fun rescanItems(missed: List<LikesMissed>): Map<LikeSource, List<Liked>> =
            LikeSource.entries.associateWith { source ->
                missed.filter { it.source == source }
                    .map { if (source == LikeSource.YOUTUBE) it.liked() else it.liked(videoId = null) }
            }.filterValues { it.isNotEmpty() }

        /**
         * After a Re-scan of [before]'s list: [tried] has the outcome of each
         * song it reached, by [LikesMissed.id]. A song it did not reach (it was
         * cancelled, or its source is no longer connected) stays as it was.
         */
        fun afterRescan(
            before: LikesSyncResults,
            tried: Map<String, Pair<Outcome, String?>>,
            end: End?,
            at: Long,
        ): LikesSyncResults {
            var out = before
            before.missed.forEach { entry ->
                val (outcome, videoId) = tried[entry.id] ?: return@forEach
                out = applied(out, entry, outcome, videoId)
            }
            // A Rescan covers the list only: when it completes, the sync's own end
            // stays (a sync that stopped early still says so). A Rescan that
            // stops early says that instead.
            return out.copy(end = if (end == End.DONE) before.end ?: End.DONE else end, at = at)
        }
    }
}
