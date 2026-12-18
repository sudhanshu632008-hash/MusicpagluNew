package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import com.sudhanshu.musicpaglu.data.stats.ListeningStats
import com.sudhanshu.musicpaglu.data.stats.ReplayPeriod
import com.sudhanshu.musicpaglu.data.mixes.MixesDeal
import com.sudhanshu.musicpaglu.data.mixes.MixesDial
import com.sudhanshu.musicpaglu.data.mixes.MixesDialStore
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem

/**
 * The Mixes Dial's tiles: the last deal, which is kept across starts
 * ([MixesDialStore]), or null while there has never been one. A new one is
 * dealt once the round's feed is [ready] and the kept one is old, or Home was
 * pulled to refresh since it was dealt ([pulledAtMs]); the old tiles stay up
 * until it arrives, and a tile that is in both stays where it was. [hidden]
 * (tiles taken off the dials) is applied as it changes, without dealing again.
 *
 * Sleep mixes are on the page only at night ([MixesDial.isSleepTime]): the
 * clock is looked at once a minute, and the page is dealt again as the night
 * hours start and end, so they come in at 9:30pm and are gone after 4:00am.
 */
@Composable
fun rememberMixesDial(
    on: Boolean,
    round: Int,
    ready: Boolean,
    pulledAtMs: Long,
    spotify: Boolean,
    hidden: Set<String>,
    shelves: () -> List<HomeShelf>,
): List<ShelfItem>? {
    val context = LocalContext.current
    val latestShelves by rememberUpdatedState(shelves)
    val sleepTime by produceState(MixesDial.isSleepTime(), on) {
        while (on) {
            value = MixesDial.isSleepTime()
            delay(CLOCK_CHECK_MS)
        }
    }
    val deal by MixesDialStore.deal.collectAsStateWithLifecycle()
    LaunchedEffect(on, round, ready, pulledAtMs, spotify, sleepTime) {
        if (!on || !ready) return@LaunchedEffect
        val owner = MixesDialStore.owner
        val kept = MixesDialStore.deal.value
        val pulled = kept != null && pulledAtMs > kept.dealtAtMs
        val now = System.currentTimeMillis()
        if (!MixesDialStore.shouldDeal(kept, now, sleepTime, spotify, pulled)) return@LaunchedEffect
        val fresh = MixesDial.deal(latestShelves(), spotify, hidden = emptySet(), sleepTime = sleepTime, listened = listenedGenres())
        if (kept != null && !MixesDialStore.worthShowing(fresh, kept.tiles)) {
            MixesDial.named.value = kept.named
            return@LaunchedEffect
        }
        MixesDialStore.put(
            context,
            owner,
            MixesDeal(now, sleepTime, spotify, MixesDialStore.merge(kept?.tiles.orEmpty(), fresh), MixesDial.named.value),
        )
    }
    if (!on) return null
    return deal?.tiles?.filterNot { (it.videoId ?: it.browseId) in hidden }
}

/**
 * The time listened per genre, over all the listening this app has counted,
 * for the Mixes Dial to favour the listener's genres by. Empty when there is
 * no genre chart (it is turned off in settings, or nothing is counted yet).
 */
private suspend fun listenedGenres(): Map<String, Long> = try {
    ListeningStats.summary(ReplayPeriod.ALL_TIME).genres.associate { it.title to it.ms }
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    emptyMap()
}

/** How often the clock is checked for the sleep mixes' hours. */
private const val CLOCK_CHECK_MS = 60_000L
