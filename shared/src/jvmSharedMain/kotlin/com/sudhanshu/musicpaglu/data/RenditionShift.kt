package com.sudhanshu.musicpaglu.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * How far the audio playing now is shifted against the track's own time, in ms.
 *
 * A better copy blended in mid-play (a quality upgrade) is lined up by ear: the
 * new copy's position is the old one's plus the difference between the two
 * files, so the same moment of sound reads [currentMs] further on. A podcast's
 * other copy can start most of a second apart from the video's own sound, and
 * the video and the lyrics, which are timed to the track's own copy, then ran
 * that far behind it. They take [currentMs] off the position.
 *
 * Kept per track while it plays from its upgraded copy, and only applied then:
 * reverted, or played again from its own copy, it is zero.
 */
object RenditionShift {
    private val byTrack = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val _currentMs = MutableStateFlow(0L)

    /** The shift of the audio playing now. */
    val currentMs: StateFlow<Long> = _currentMs.asStateFlow()

    /** The upgraded copy of [mediaId] is [shiftMs] on from its own copy. */
    fun record(mediaId: String, shiftMs: Long) {
        if (shiftMs == 0L) byTrack.remove(mediaId) else byTrack[mediaId] = shiftMs
    }

    fun forget(mediaId: String) {
        byTrack.remove(mediaId)
    }

    /** The track playing now is [mediaId], from its upgraded copy or not. */
    fun follow(mediaId: String?, upgraded: Boolean) {
        _currentMs.value = mediaId?.takeIf { upgraded }?.let { byTrack[it] } ?: 0L
    }

    /** The shift for [mediaId] from the copy it is playing: zero from its own. */
    fun forTrack(mediaId: String?, upgraded: Boolean): Long =
        mediaId?.takeIf { upgraded }?.let { byTrack[it] } ?: 0L
}
