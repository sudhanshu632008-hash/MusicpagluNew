package com.sudhanshu.musicpaglu.data

import com.sudhanshu.musicpaglu.data.model.LikeStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Ratings changed during this app session, shared by the UI and playback service.
 *
 * The library remains the source for ratings that were already known at load time;
 * these overrides win over it so a notification tap and a player-screen tap paint
 * the same result immediately.
 */
object LikeState {
    private val _overrides = MutableStateFlow<Map<String, LikeStatus>>(emptyMap())
    val overrides: StateFlow<Map<String, LikeStatus>> = _overrides.asStateFlow()

    /** The songs known to be liked, by where they were read: see [setKnownLiked]. */
    private val known = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    private val _liked = MutableStateFlow<Set<String>>(emptySet())

    /**
     * The video ids of the songs known to be liked: those read from the
     * account (the Library's Liked Music, the Liked Music page), with this
     * session's ratings over them. For the mark on a liked song's row.
     */
    val liked: StateFlow<Set<String>> = _liked.asStateFlow()
    private val _statuses = MutableStateFlow<Map<String, LikeStatus>>(emptyMap())

    /**
     * How each song is rated, as far as this is known: [liked]'s songs, with
     * this session's ratings over them. Ask this for one song's thumb or heart.
     * [overrides] alone does not have the likes that came from the disk copy.
     */
    val statuses: StateFlow<Map<String, LikeStatus>> = _statuses.asStateFlow()

    fun set(videoId: String, status: LikeStatus) {
        _overrides.value += (videoId to status)
        relist()
    }

    /**
     * Records a rating read off a track's own menu, but only when the menu
     * actually states one. A missing like button or an absent rating (null)
     * must never overwrite what this session already knows — kept null
     * rather than INDIFFERENT so the two stay distinct — and an explicit
     * override already made this session always wins.
     */
    fun rememberStated(videoId: String, stated: LikeStatus?) {
        if (stated != null && stated != LikeStatus.INDIFFERENT && videoId !in _overrides.value) {
            set(videoId, stated)
        }
    }

    /** Seeds only ratings not already changed explicitly during this session. */
    fun seedLiked(videoIds: Set<String>) {
        if (videoIds.isEmpty()) return
        val next = _overrides.value.toMutableMap()
        videoIds.forEach { next.putIfAbsent(it, LikeStatus.LIKE) }
        if (next != _overrides.value) {
            _overrides.value = next
            relist()
        }
    }

    /**
     * The songs [source] (a name of the caller's own) has read as liked,
     * in place of what it said before. Each source is kept apart, so one
     * that reads only part of the list does not take songs off another's.
     */
    fun setKnownLiked(source: String, videoIds: Set<String>) {
        if (known.value[source] == videoIds) return
        known.value = known.value + (source to videoIds)
        relist()
    }

    fun clear() {
        _overrides.value = emptyMap()
        known.value = emptyMap()
        relist()
    }

    private fun relist() {
        _statuses.value = ratingsOf(known.value.values, _overrides.value)
        val next = likedSet(known.value.values, _overrides.value)
        if (next != _liked.value) _liked.value = next
    }
}

/** LIKE for every song that [known] lists, with [overrides] over them. */
fun ratingsOf(known: Collection<Set<String>>, overrides: Map<String, LikeStatus>): Map<String, LikeStatus> {
    val out = HashMap<String, LikeStatus>()
    known.forEach { ids -> ids.forEach { out[it] = LikeStatus.LIKE } }
    out.putAll(overrides)
    return out
}

/**
 * The songs liked: every one that [known] lists, and every one rated LIKE
 * in [overrides], less those [overrides] rates anything else.
 */
fun likedSet(known: Collection<Set<String>>, overrides: Map<String, LikeStatus>): Set<String> {
    val out = HashSet<String>()
    known.forEach { ids -> ids.forEach { if (overrides[it].let { s -> s == null || s == LikeStatus.LIKE }) out.add(it) } }
    overrides.forEach { (id, status) -> if (status == LikeStatus.LIKE) out.add(id) }
    return out
}
