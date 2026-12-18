package com.sudhanshu.musicpaglu.playback

import com.sudhanshu.musicpaglu.data.model.PlaybackSourceType
import com.sudhanshu.musicpaglu.data.model.QueueTier
import com.sudhanshu.musicpaglu.data.model.Song
import java.util.UUID

/**
 * Information about where a queue or track was started from in the UI.
 */
data class QueueSource(
    val title: String,
    val type: PlaybackSourceType,
    val id: String? = null,
)

/**
 * Result of constructing a context queue, containing the reconstructed timeline
 * and the 0-based start index representing the user's tapped track.
 */
data class ContextQueueResult(
    val timeline: List<Song>,
    val startIndex: Int,
)

/**
 * The three-tier queue's rules, as plain list edits.
 *
 * Shared because the phone and the desktop used to run two queues that only
 * looked alike: the desktop gave "Add to queue" no tier at all, so a track
 * queued by hand landed in the album's section, was invisible to a party, and
 * a jump or a clear treated it like any other row. Android's `QueueCoordinator`
 * applies these to an ExoPlayer; the desktop applies them to its own list. Same
 * input, same queue.
 */
object QueueTimeline {

    /**
     * Converts a [Song] into a queue entry belonging to [tier].
     *
     * Invariant: [Song.queueEntryId] is assigned ONCE when entering the queue and is strictly
     * immutable across all transformations, upgrades, and round-trips.
     */
    fun Song.asQueueEntry(tier: QueueTier): Song = copy(
        queueTier = tier,
        queueEntryId = queueEntryId ?: UUID.randomUUID().toString(),
    )

    private fun upcomingUserQueue(timeline: List<Song>, currentIndex: Int): List<Song> =
        if (currentIndex in timeline.indices) {
            timeline.subList(currentIndex + 1, timeline.size)
                .filter { it.queueTier == QueueTier.USER_QUEUE }
        } else {
            emptyList()
        }

    private fun Song.from(source: QueueSource): Song = copy(
        playbackSource = source.title,
        playbackSourceType = source.type,
        playbackSourceId = source.id,
    )

    /**
     * Constructs an interleaved queue for starting a Context (Album, Playlist, Artist):
     *
     * Invariant: [Preceding Context] + [Selected Track] + [Preserved USER_QUEUE] + [Following Context Tracks].
     * Playback starts at [ContextQueueResult.startIndex] (= precedingContext.size). Preceding tracks
     * remain in history for backward navigation and loop around under repeat-all.
     */
    fun buildContextQueue(
        currentTimeline: List<Song>,
        currentIndex: Int,
        newContextSongs: List<Song>,
        selectedIndex: Int,
        contextSource: QueueSource,
    ): ContextQueueResult {
        if (newContextSongs.isEmpty()) return ContextQueueResult(emptyList(), 0)

        val upcomingUserQueue = upcomingUserQueue(currentTimeline, currentIndex)
        val contextEntries = newContextSongs.map { it.from(contextSource).asQueueEntry(QueueTier.CONTEXT) }

        val safeIndex = selectedIndex.coerceIn(contextEntries.indices)
        val precedingContext = contextEntries.subList(0, safeIndex)
        val selected = contextEntries[safeIndex]
        val followingContext = contextEntries.subList(safeIndex + 1, contextEntries.size)

        return ContextQueueResult(
            timeline = precedingContext + listOf(selected) + upcomingUserQueue + followingContext,
            startIndex = precedingContext.size,
        )
    }

    /**
     * Constructs a queue for playing a one-off song (from Search, Home, Explore):
     *
     * Invariant: [Tapped Track] + [Preserved USER_QUEUE].
     */
    fun buildOneOffQueue(
        currentTimeline: List<Song>,
        currentIndex: Int,
        tappedSong: Song,
        source: QueueSource,
    ): List<Song> =
        listOf(tappedSong.from(source).asQueueEntry(QueueTier.CONTEXT)) +
            upcomingUserQueue(currentTimeline, currentIndex)

    /**
     * Constructs a single-song playback timeline for Listen Together mode:
     *
     * Invariant: [Tapped Track (CONTEXT)] + [Upcoming manual party tracks (USER_QUEUE)].
     * Preceding and following context tracks from the album/playlist are excluded from the shared
     * queue, and the previous track's AutoPlay suggestions are dropped. [upcomingPartySongs] is the
     * party's own queue after its current track, in order.
     */
    fun buildPartyPlaybackQueue(
        tappedSong: Song,
        source: QueueSource,
        upcomingPartySongs: List<Song>,
    ): List<Song> =
        listOf(tappedSong.from(source).asQueueEntry(QueueTier.CONTEXT)) +
            upcomingPartySongs
                .filterNot { it.fromAutoplay }
                .map { it.asQueueEntry(QueueTier.USER_QUEUE) }

    /**
     * Finds the insertion index for user-queued tracks.
     *
     * Invariant:
     * - "Play Next" (isNext = true) inserts at the head of USER_QUEUE (immediately after currentIndex).
     * - "Add to Queue" (isNext = false) inserts at the tail of USER_QUEUE (ahead of CONTEXT and AUTOPLAY).
     */
    fun findUserQueueInsertionIndex(
        timeline: List<Song>,
        currentIndex: Int,
        isNext: Boolean,
    ): Int {
        if (timeline.isEmpty()) return 0
        val start = (currentIndex + 1).coerceIn(0, timeline.size)
        if (isNext) return start
        for (i in start until timeline.size) {
            if (timeline[i].queueTier != QueueTier.USER_QUEUE) return i
        }
        return timeline.size
    }

    /**
     * How many rows are "Next in queue": the hand-queued rows that stand directly under the
     * playing one.
     *
     * A tap on a queue row plays that row where it stands. No row moves and none is removed,
     * whatever the tier of the target or of the rows between, so there is no jump plan here and
     * the callers only seek. A hand-queued row that the playhead has passed stays above it as any
     * played row does; if the listener then steps back above it, it is ahead again, in its place
     * among the other rows, and is no longer part of this section.
     */
    fun nextInQueueCount(tiers: List<QueueTier>, currentIndex: Int): Int {
        var count = 0
        var at = (currentIndex + 1).coerceAtLeast(0)
        while (at < tiers.size && tiers[at] == QueueTier.USER_QUEUE) {
            count++
            at++
        }
        return count
    }

    /** Indices of the "Next in queue" rows — what "Clear" removes. Every other row stays. */
    fun upcomingUserQueueIndices(tiers: List<QueueTier>, currentIndex: Int): List<Int> {
        val from = (currentIndex + 1).coerceAtLeast(0)
        return (from until from + nextInQueueCount(tiers, currentIndex)).toList()
    }

    /**
     * The order a queue goes in when it is started while shuffle is on: the picked track leads, the
     * listener's own queue stays pinned in order behind it, and the context and AutoPlay sections are
     * each shuffled among themselves.
     */
    fun shuffledStartingOrder(songs: List<Song>, startIndex: Int): List<Song> {
        if (songs.isEmpty()) return songs
        val at = startIndex.coerceIn(songs.indices)
        val rest = songs.filterIndexed { i, _ -> i != at }
        return listOf(songs[at]) +
            rest.filter { it.queueTier == QueueTier.USER_QUEUE } +
            rest.filter { it.queueTier == QueueTier.CONTEXT }.shuffled() +
            rest.filter { it.queueTier == QueueTier.AUTOPLAY }.shuffled()
    }

    /**
     * Shuffle applied to what is still to come: USER_QUEUE is never shuffled, CONTEXT and AUTOPLAY
     * are shuffled within their own sections. Returned as a permutation of indices into [upcoming].
     */
    fun shuffledUpcomingOrder(upcoming: List<QueueTier>): List<Int> {
        val user = upcoming.indices.filter { upcoming[it] == QueueTier.USER_QUEUE }
        val context = upcoming.indices.filter { upcoming[it] == QueueTier.CONTEXT }
        val autoplay = upcoming.indices.filter { upcoming[it] == QueueTier.AUTOPLAY }
        return user + avoidIdentityShuffle(context, context.shuffled()) +
            avoidIdentityShuffle(autoplay, autoplay.shuffled())
    }

    /**
     * A permutation that puts restored upcoming rows back in their sections — user queue, then
     * context, then AutoPlay — keeping the order [restored] gave them within each.
     */
    fun sectionedOrder(restored: List<Int>, upcoming: List<QueueTier>): List<Int> =
        restored.filter { upcoming[it] == QueueTier.USER_QUEUE } +
            restored.filter { upcoming[it] == QueueTier.CONTEXT } +
            restored.filter { upcoming[it] == QueueTier.AUTOPLAY }

    /**
     * Never returns a section's unchanged order when at least two tracks can move: an identity
     * shuffle is common in short queues and reads exactly like the tap was ignored.
     */
    fun avoidIdentityShuffle(original: List<Int>, shuffled: List<Int>): List<Int> {
        if (original.size <= 1 || shuffled != original) return shuffled
        return shuffled.drop(1) + shuffled.first()
    }
}
