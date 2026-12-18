package com.sudhanshu.musicpaglu.playback

import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.sudhanshu.musicpaglu.data.NerdStats
import com.sudhanshu.musicpaglu.data.TrackLog
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.sponsorblock.SkipState
import com.sudhanshu.musicpaglu.data.sponsorblock.SponsorBlock
import com.sudhanshu.musicpaglu.data.sponsorblock.SponsorBlockStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * Skips the parts SponsorBlock lists in what plays from YouTube, by watching
 * the player's position (every [TICK_MS]) and seeking past a part as it is
 * entered. Run by [PlaybackService], on whichever player is the one heard.
 *
 * Only a track whose audio is YouTube's own: a file, Plex or Jellyfin has no
 * YouTube id, and another source matched to one names itself in [NerdStats]
 * and is left alone. Parts marked on another length than what plays (a music
 * video playing as its song version) are not skipped either. A podcast episode only while "Use for
 * podcasts" is on. The listener wins: a part sought into by hand, or
 * undone, is heard (see [SkipState]).
 */
class SponsorBlockSkipper(
    private val scope: CoroutineScope,
    private val player: () -> ExoPlayer?,
    /** Shows the skip's message with Undo; the service hands the app's toast in. */
    private val onSkipped: (category: String, undo: () -> Unit) -> Unit,
) {
    /** The parts of this play of the current track; reset at each new play. */
    private var playKey: String? = null
    private var state: SkipState? = null
    private val asked = ConcurrentHashMap.newKeySet<String>()

    private val loggedSource = HashSet<String>()

    /** Until when a seek is this class's own, not the listener's. */
    private var ownSeekUntil = 0L

    /** Ends a rest early: a new track or a seek. */
    private val wake = Channel<Unit>(Channel.CONFLATED)

    fun start() {
        debugSeek = { ms -> player()?.seekTo(ms) }
        scope.launch {
            while (isActive) {
                // Each look says how long nothing can happen: off, paused, a
                // track with no parts, or a part still far ahead. The loop
                // rests that long, not 200 ms every time.
                val rest = runCatching { tick() }.getOrDefault(TICK_MS)
                if (rest <= TICK_MS) delay(TICK_MS) else withTimeoutOrNull(rest) { wake.receive() }
            }
        }
    }

    /** A new track (or the same one again) is playing: its parts start afresh; the next one's are asked for. */
    fun onTransition(item: MediaItem?) {
        playKey = null
        state = null
        wake.trySend(Unit)
        if (!AppSettings.sponsorBlockEnabled.value) return
        item?.mediaId?.let(::ensureAsked)
        val p = player() ?: return
        val next = p.nextMediaItemIndex
        if (next != C.INDEX_UNSET) ensureAsked(p.getMediaItemAt(next).mediaId)
    }

    /** A seek: the listener's, unless it is this class's own. */
    fun onSeek(positionMs: Long) {
        wake.trySend(Unit)
        if (SystemClock.elapsedRealtime() < ownSeekUntil) return
        state?.soughtTo(positionMs)
    }

    private fun ensureAsked(mediaId: String) {
        if (!isYouTubeId(mediaId) || !asked.add(mediaId)) return
        scope.launch(Dispatchers.IO) { SponsorBlockStore.parts(mediaId) }
    }

    /**
     * One look at the player: on the main thread, as the service's scope runs.
     * Gives how long the next look can wait, in ms.
     */
    private fun tick(): Long {
        if (!AppSettings.sponsorBlockEnabled.value) return OFF_REST_MS
        val p = player() ?: return PAUSED_REST_MS
        if (!p.playWhenReady) return PAUSED_REST_MS
        val item = p.currentMediaItem ?: return PAUSED_REST_MS
        val id = item.mediaId
        if (!eligible(item)) return OFF_REST_MS
        // One play's state: made once the parts are in hand, dropped at the
        // next transition (a new track, or this one again).
        if (playKey != id) {
            ensureAsked(id)
            val parts = SponsorBlockStore.cached(id) ?: run {
                lastEvent = "$id: waiting for SponsorBlock" + if (SponsorBlockStore.failedFor(id)) " (could not be reached)" else ""
                return WAITING_REST_MS
            }
            val length = p.duration.takeIf { it != C.TIME_UNSET } ?: return TICK_MS
            playKey = id
            // Marked on another length (the video playing as its song version,
            // say): its timings are not this audio's, and nothing is skipped.
            val matches = SponsorBlock.timingsMatch(parts, length)
            val plan = if (matches) SponsorBlock.plan(parts, AppSettings.sponsorBlockCategories.value) else emptyList()
            lastEvent = "$id: ${parts.size} parts, ${plan.size} to skip" + if (matches) "" else " (marked on another length than ${length}ms)"
            TrackLog.d("SponsorBlock", lastEvent, about = id)
            state = SkipState(plan)
        }
        val s = state ?: return TICK_MS
        val duration = p.duration.takeIf { it != C.TIME_UNSET } ?: 0L
        val position = p.currentPosition
        val action = s.at(position, duration) ?: return restUntilNextPart(s, position)
        ownSeekUntil = SystemClock.elapsedRealtime() + OWN_SEEK_MS
        lastEvent = "$id: skipping $action"
        TrackLog.d("SponsorBlock", lastEvent, about = id)
        val part = when (action) {
            is SkipState.Action.SeekTo -> {
                p.seekTo(action.toMs)
                action.segment
            }
            is SkipState.Action.EndTrack -> {
                // The rest of the track is the part: on to what comes next, by
                // the queue's own rules (repeat one plays it again).
                if (p.hasNextMediaItem()) p.seekToNextMediaItem() else p.seekTo(duration)
                action.segment
            }
        }
        if (AppSettings.sponsorBlockToast.value && action is SkipState.Action.SeekTo) {
            onSkipped(part.category) {
                // Undo: back to the part's start, and it is heard this time.
                if (player() === p && p.currentMediaItem?.mediaId == id && state === s) {
                    s.undo(part.uuid)
                    ownSeekUntil = SystemClock.elapsedRealtime() + OWN_SEEK_MS
                    p.seekTo(part.startMs)
                }
            }
        }
        return TICK_MS
    }

    /**
     * How long until the next part could start, halved so that a faster
     * speed still finds it in time; at most [MAX_REST_MS]. A part already
     * near, or under way, gets the plain [TICK_MS].
     */
    private fun restUntilNextPart(s: SkipState, positionMs: Long): Long {
        val next = s.parts.filter { it.endMs > positionMs }.minOfOrNull { it.startMs } ?: return MAX_REST_MS
        val gap = next - positionMs
        return if (gap <= NEAR_PART_MS) TICK_MS else minOf(gap / 2, MAX_REST_MS)
    }

    /** Whether [item]'s audio is YouTube's own, and the settings let it be skipped in. */
    private fun eligible(item: MediaItem): Boolean {
        val id = item.mediaId
        if (!isYouTubeId(id)) return false
        // Not said (a copy from the cache plays without a new pick): YouTube's,
        // as every other source names itself. The length check still guards it.
        val source = NerdStats.sourceFor(id)
        if (source != null && !source.startsWith("YouTube", ignoreCase = true)) {
            if (loggedSource.add(id)) {
                lastEvent = "$id: from $source, not YouTube: not skipped"
                TrackLog.d("SponsorBlock", lastEvent, about = id)
            }
            return false
        }
        val podcast = item.toSong().episode != null
        return !podcast || AppSettings.sponsorBlockPodcasts.value
    }

    companion object {
        const val TICK_MS = 200L

        /** Rests when nothing can be skipped now; any new track or seek ends one. */
        private const val OFF_REST_MS = 2_000L
        private const val PAUSED_REST_MS = 1_000L
        private const val WAITING_REST_MS = 500L
        private const val MAX_REST_MS = 2_000L

        /** A part this near is looked for on every [TICK_MS]. */
        private const val NEAR_PART_MS = 1_000L

        /** What the skipper last decided, for the debug receiver and Copy log. */
        @Volatile var lastEvent: String = "nothing yet"

        /** Debug builds' "player_seek": a seek on the player heard, as a listener's would be. */
        @Volatile var debugSeek: ((Long) -> Unit)? = null
        private const val OWN_SEEK_MS = 1_500L

        /** A YouTube video id: eleven characters, no path or scheme. */
        fun isYouTubeId(id: String): Boolean = id.length == 11 && id.none { it == ':' || it == '/' || it == '.' }
    }
}
