package com.sudhanshu.musicpaglu.ui

/**
 * The tracks a page shows while its own listing is read, and when: see
 * `MainViewModel.loadDetail`.
 */
internal sealed interface DetailStandIn<out T> {
    /** Nothing: the page waits for its listing. */
    data object None : DetailStandIn<Nothing>

    /** These, at once. */
    data class Now<T>(val songs: List<T>) : DetailStandIn<T>

    /**
     * These, but only if the listing is slow to come, or does not come: a
     * copy that can be behind, which a quick listing would replace at once,
     * its newest tracks popping in over it.
     */
    data class Later<T>(val songs: List<T>) : DetailStandIn<T>
}

/**
 * What a page shows while its listing is read.
 *
 * A downloaded copy ([downloaded]) goes up at once, so a release kept on the
 * device opens with no wait, also with no connection. Liked Music ([liked])
 * is the exception: its downloaded copy is behind by every song liked since,
 * and those songs popped in over it a moment later, every time. It takes the
 * Library's own first page of it ([libraryLiked]) at once instead, which is
 * as new as the account. With no such page, its downloaded copy goes up at
 * once only [offline], else only if the listing is slow or fails.
 *
 * A pull on the page ([refresh]) keeps what is showing.
 */
internal fun <T> detailStandIn(
    liked: Boolean,
    refresh: Boolean,
    libraryLiked: List<T>?,
    downloaded: List<T>,
    offline: Boolean,
): DetailStandIn<T> = when {
    refresh -> DetailStandIn.None
    liked && !libraryLiked.isNullOrEmpty() -> DetailStandIn.Now(libraryLiked)
    downloaded.isEmpty() -> DetailStandIn.None
    liked && !offline -> DetailStandIn.Later(downloaded)
    else -> DetailStandIn.Now(downloaded)
}

/**
 * Whether Liked Music, kept from an earlier visit with [cached] first, is
 * behind the Library's own copy of it, with [library] first: a song liked
 * since, here or on another device. Then the page is read again, not
 * reopened from the kept copy. Only the first [LIKED_HEAD] songs are
 * compared: what changes is the top of the list.
 */
internal fun likedCopyBehind(cached: List<String>, library: List<String>?): Boolean {
    if (library.isNullOrEmpty()) return false
    return cached.take(LIKED_HEAD) != library.take(LIKED_HEAD)
}

private const val LIKED_HEAD = 5
