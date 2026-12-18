package com.sudhanshu.musicpaglu.playback

import androidx.media3.common.Player
import com.sudhanshu.musicpaglu.data.listentogether.PartyTrack
import com.sudhanshu.musicpaglu.data.model.QueueTier
import com.sudhanshu.musicpaglu.data.model.Song

/**
 * The tier of the queue row at [index]. The functions below take this as a
 * parameter so unit tests can supply tiers directly — on the JVM the metadata
 * bundle a MediaItem carries its tier in is a stub that stores nothing.
 */
private fun Player.queueTierAt(index: Int): QueueTier = getMediaItemAt(index).queueTier

/**
 * Headless orchestrator for two-tier Spotify-style queue operations.
 *
 * Owns timeline construction, tier assignment and deterministic queue identity
 * assignment. The list rules themselves live in [QueueTimeline],
 * which the desktop runs too, so both build the same queue from the same tap; this
 * applies them to a [Player].
 */
object QueueCoordinator {

    /** @see QueueTimeline.asQueueEntry */
    fun Song.asQueueEntry(tier: QueueTier): Song = with(QueueTimeline) { asQueueEntry(tier) }

    /** @see QueueTimeline.buildContextQueue */
    fun buildContextQueue(
        currentTimeline: List<Song>,
        currentIndex: Int,
        newContextSongs: List<Song>,
        selectedIndex: Int,
        contextSource: QueueSource,
    ): ContextQueueResult = QueueTimeline.buildContextQueue(
        currentTimeline, currentIndex, newContextSongs, selectedIndex, contextSource,
    )

    /** @see QueueTimeline.buildOneOffQueue */
    fun buildOneOffQueue(
        currentTimeline: List<Song>,
        currentIndex: Int,
        tappedSong: Song,
        source: QueueSource,
    ): List<Song> = QueueTimeline.buildOneOffQueue(currentTimeline, currentIndex, tappedSong, source)

    /** @see QueueTimeline.buildPartyPlaybackQueue */
    fun buildPartyPlaybackQueue(
        tappedSong: Song,
        source: QueueSource,
        upcomingPartyTracks: List<PartyTrack>,
    ): List<Song> = QueueTimeline.buildPartyPlaybackQueue(
        tappedSong,
        source,
        upcomingPartyTracks.map { it.toSong() },
    )

    /** @see QueueTimeline.findUserQueueInsertionIndex */
    fun findUserQueueInsertionIndex(
        timeline: List<Song>,
        currentIndex: Int,
        isNext: Boolean,
    ): Int = QueueTimeline.findUserQueueInsertionIndex(timeline, currentIndex, isNext)

    /**
     * Clears "Next in queue": the hand-queued rows directly under the playing one.
     *
     * Invariant: CONTEXT and AUTOPLAY tracks are completely untouched, and so is a hand-queued
     * row that stands further down, among them.
     */
    fun clearUserQueue(player: Player, tierAt: (Int) -> QueueTier = player::queueTierAt) {
        val currentIndex = player.currentMediaItemIndex
        val count = player.mediaItemCount
        if (count == 0) return

        val from = currentIndex + 1
        var to = from
        while (to < count && tierAt(to) == QueueTier.USER_QUEUE) to++

        // Remove in reverse order to preserve preceding indices during removal
        for (i in to - 1 downTo from) {
            player.removeMediaItem(i)
        }
    }

    /**
     * Plays the row at [targetIndex] where it stands. A tap on a queue row only moves the
     * playhead: no row moves and none is removed, so a song that was added by hand keeps its
     * place whether the tap is on it, above it or below it.
     */
    fun jumpToQueueItem(
        player: Player,
        targetIndex: Int,
        positionMs: Long = 0L,
        play: Boolean = true,
    ) {
        if (targetIndex !in 0 until player.mediaItemCount) return
        player.seekTo(targetIndex, positionMs)
        if (play) player.play()
    }
}
