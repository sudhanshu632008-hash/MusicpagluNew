package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.DetailPage
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.UiState
import com.sudhanshu.musicpaglu.data.playcount.PlayCountSource
import com.sudhanshu.musicpaglu.data.playcount.SpotifyPlayCounts
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlayCountsApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * What a count's badge on an artist page shows: the number; a moving squiggle
 * in its place while it is looked for; "Failed to fetch." when the lookup is
 * over with no number (a tap looks again); or nothing, where the count is not
 * offered at all (monthly listeners with Play Counts off). A badge that is up
 * never goes: it only changes what it says.
 */
internal enum class StatBadgeState { NUMBER, LOADING, FAILED, GONE }

/** Pure, for the tests. A number wins whenever it is there, a late one after a failure included. */
internal fun statBadgeState(offered: Boolean, value: String?, looking: Boolean): StatBadgeState = when {
    !offered -> StatBadgeState.GONE
    value != null -> StatBadgeState.NUMBER
    looking -> StatBadgeState.LOADING
    else -> StatBadgeState.FAILED
}

/**
 * A badge's retries: a tap on a failed badge starts one, and taps while one
 * runs (or on a badge that has not failed) do nothing, so there is never more
 * than one lookup at a time.
 */
internal class StatRetry {
    var running by mutableStateOf(false)
        private set

    /** A tap on the badge as it is ([state]): true when it starts a retry, which ends with [done]. */
    fun tap(state: StatBadgeState): Boolean {
        if (state != StatBadgeState.FAILED || running) return false
        running = true
        return true
    }

    fun done() {
        running = false
    }
}

/** One artist count as its badge draws it. */
internal class ArtistStat(val value: String?, val state: StatBadgeState, val retry: () -> Unit)

/**
 * The subscribers (YouTube Music's, always) and monthly listeners (the Play
 * Counts source's: [monthlyFromSource], or none with it Off) of an artist
 * [page], each with its badge state. A lookup is given [STAT_LOOKUP_TIMEOUT_MS]
 * before its badge says it failed; one that answers after that still shows
 * its number. A retry asks YouTube Music for the artist's header again, or
 * Spotify for its monthly listeners, with the same time limit.
 */
@Composable
internal fun rememberArtistStats(
    page: DetailPage,
    source: PlayCountSource,
    monthlyFromSource: String?,
    spotifyLoading: Boolean,
    songs: List<Song>,
): Pair<ArtistStat, ArtistStat> {
    val online = page.type == BrowseType.ARTIST && !page.browseId.startsWith("local:")
    val scope = rememberCoroutineScope()
    val subscribersRetry = remember(page.browseId) { StatRetry() }
    val monthlyRetry = remember(page.browseId) { StatRetry() }
    // What a retry brought back from YouTube Music's artist header.
    var retriedSubscribers by remember(page.browseId) { mutableStateOf<String?>(null) }
    var retriedMonthly by remember(page.browseId) { mutableStateOf<String?>(null) }
    // The first lookup's time, from the page opening.
    var firstLookup by remember(page.browseId) { mutableStateOf(true) }
    LaunchedEffect(page.browseId) {
        delay(STAT_LOOKUP_TIMEOUT_MS)
        firstLookup = false
    }
    val pageLoading = page.songs is UiState.Loading

    val subscribers = statCount(page.subscriberCountText) ?: retriedSubscribers
    val subscribersLooking = settledLooking(
        subscribersRetry.running || (firstLookup && pageLoading),
        page.browseId,
    )
    val monthlyOffered = online && source != PlayCountSource.OFF
    val monthly = monthlyFromSource ?: retriedMonthly.takeIf { source == PlayCountSource.YOUTUBE }
    val monthlyLooking = settledLooking(
        monthlyRetry.running || (firstLookup && (pageLoading || (source == PlayCountSource.SPOTIFY && spotifyLoading))),
        page.browseId,
    )
    val subscribersState = statBadgeState(online, subscribers, subscribersLooking)
    val monthlyState = statBadgeState(monthlyOffered, monthly, monthlyLooking)

    // YouTube Music's header again: the subscribers, and its monthly listeners.
    fun askYouTube(retry: StatRetry) = scope.launch {
        val started = System.currentTimeMillis()
        try {
            withTimeoutOrNull(STAT_LOOKUP_TIMEOUT_MS) { YtMusicRepository.artistPage(page.browseId).getOrNull() }?.let { artist ->
                statCount(artist.subscriberCountText)?.let { retriedSubscribers = it }
                statCount(artist.monthlyListenerCount)?.let { retriedMonthly = it }
            }
            // The squiggle long enough to be seen, however quick the answer.
            delay((STAT_RETRY_MIN_MS - (System.currentTimeMillis() - started)).coerceAtLeast(0L))
        } finally {
            retry.done()
        }
    }

    // Spotify's monthly listeners again, its last failure forgotten.
    fun askSpotify(retry: StatRetry) = scope.launch {
        val started = System.currentTimeMillis()
        try {
            val rows = songs.filter { it.localUri == null }.map { it.playCountRow() }
            withTimeoutOrNull(STAT_LOOKUP_TIMEOUT_MS) {
                runCatching {
                    SpotifyPlayCountsApi.install()
                    SpotifyPlayCounts.forgetArtist(page.title)
                    SpotifyPlayCounts.loadArtist(page.title, rows)
                }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            }
            delay((STAT_RETRY_MIN_MS - (System.currentTimeMillis() - started)).coerceAtLeast(0L))
        } finally {
            retry.done()
        }
    }

    return ArtistStat(subscribers, subscribersState) {
        if (subscribersRetry.tap(subscribersState)) askYouTube(subscribersRetry)
    } to ArtistStat(monthly, monthlyState) {
        if (monthlyRetry.tap(monthlyState)) {
            if (source == PlayCountSource.SPOTIFY) askSpotify(monthlyRetry) else askYouTube(monthlyRetry)
        }
    }
}

/** "1.2M subscribers" as its badge's number, "1.2M". */
internal fun statCount(text: String?): String? = text?.substringBefore(' ')?.takeIf { it.isNotBlank() }

/**
 * [looking], held a moment after it turns false: a lookup handing over to the
 * next (the page's songs in, Spotify's lookup starting a frame later) does not
 * flash "Failed to fetch." between them.
 */
@Composable
private fun settledLooking(looking: Boolean, key: Any): Boolean {
    var held by remember(key) { mutableStateOf(looking) }
    LaunchedEffect(looking, key) {
        if (looking) {
            held = true
        } else {
            delay(STAT_SETTLE_MS)
            held = false
        }
    }
    return looking || held
}

/** How long a count's lookup, first or retried, is given before its badge says it failed. */
internal const val STAT_LOOKUP_TIMEOUT_MS = 10_000L

/** The least time a retry's squiggle shows. */
private const val STAT_RETRY_MIN_MS = 700L

/** How long the end of a lookup must hold before "Failed to fetch." shows. */
private const val STAT_SETTLE_MS = 400L
