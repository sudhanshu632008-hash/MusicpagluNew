package com.sudhanshu.musicpaglu.data.plex

import com.sudhanshu.musicpaglu.data.LocalLinks
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.innertube.Innertube
import com.sudhanshu.musicpaglu.data.model.SearchFilter
import com.sudhanshu.musicpaglu.data.model.SearchResult
import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * The library match scan's work: albums first, each with one album search
 * and one read of its tracks ([PlexAlbumMatch]), then the songs left over,
 * one search each ([LocalLinks.lookUpWith]), by [workers] workers at once.
 *
 * Every request to YouTube Music goes through one [ScanPacer]: a shared
 * limit on the rate for all workers together, and a back-off that pauses
 * them all. The requests are signed out by default (see
 * [YtMusicRepository.searchSignedOut]): no cookie, and a visitor id of the
 * scan's own, so a slow-down lands on that, never on the account.
 */
class MatchEngine(
    private val pacer: ScanPacer = ScanPacer(),
    private val workers: Int = 3,
    private val search: suspend (String, SearchFilter) -> Result<List<SearchResult>> =
        { query, filter -> YtMusicRepository.searchSignedOut(query, filter) },
    private val albumTracks: suspend (String) -> Result<List<Song>> =
        { YtMusicRepository.albumTracksSignedOut(it) },
    private val trackLinks: suspend (String) -> Result<Song> =
        { YtMusicRepository.trackLinksSignedOut(it) },
    /** After a back-off for a block (403, captcha): a new visitor id for the scan. */
    private val onBlocked: suspend () -> Unit = { Innertube.scanVisitorId(refresh = true) },
) {
    enum class Outcome { MATCHED, NO_MATCH, FAILED }

    private sealed interface Work {
        data class Album(val batch: PlexAlbumMatch.AlbumBatch) : Work
        data class Single(val song: Song) : Work
    }

    /** Requests sent, for the speed measure. */
    private val sent = java.util.concurrent.atomic.AtomicInteger()
    val requests: Int get() = sent.get()

    /**
     * Matches [batches], telling [report] the outcome of each song as it is
     * known. Returns false when the pacer stopped the scan (too many
     * back-offs in a row); songs not reached are left for the next scan.
     */
    suspend fun run(batches: PlexAlbumMatch.Batches, report: suspend (Song, Outcome) -> Unit): Boolean {
        val queue = Channel<Work>(Channel.UNLIMITED)
        batches.albums.forEach { queue.trySend(Work.Album(it)) }
        batches.singles.forEach { queue.trySend(Work.Single(it)) }
        queue.close()
        coroutineScope {
            repeat(workers) {
                launch {
                    try {
                        for (work in queue) {
                            when (work) {
                                is Work.Album -> album(work.batch, report)
                                is Work.Single -> single(work.song, report)
                            }
                        }
                    } catch (_: ScanPacer.Stopped) {
                        // Left for the next scan.
                    }
                }
            }
        }
        return !pacer.stopped
    }

    private suspend fun album(batch: PlexAlbumMatch.AlbumBatch, report: suspend (Song, Outcome) -> Unit) {
        val item = paced { search(PlexAlbumMatch.query(batch), SearchFilter.ALBUMS) }
            .getOrNull()
            ?.let { PlexAlbumMatch.pick(it, batch) }
        val tracks = item?.let { paced { albumTracks(it.browseId) }.getOrNull() }.orEmpty()
        for (song in batch.songs) {
            val match = item?.let { PlexAlbumMatch.matchOnAlbum(song, tracks, it, batch.artist) }
            if (match != null && LocalLinks.linkFor(song) == null) {
                LocalLinks.link(song, match)
                report(song, Outcome.MATCHED)
            } else {
                single(song, report)
            }
        }
    }

    private suspend fun single(song: Song, report: suspend (Song, Outcome) -> Unit) {
        val result = LocalLinks.lookUpWith(
            song,
            search = { query -> paced { search(query, SearchFilter.SONGS) } },
            ids = { track -> LocalLinks.withIdsFrom(track) { id -> paced { trackLinks(id) } } },
        )
        report(
            song,
            when (result) {
                is LocalLinks.Lookup.Matched -> Outcome.MATCHED
                is LocalLinks.Lookup.Unsure, LocalLinks.Lookup.None -> Outcome.NO_MATCH
                LocalLinks.Lookup.Failed -> Outcome.FAILED
            },
        )
    }

    /**
     * One request at the pacer's pace. A back-off waits (every worker with
     * it) and asks again; a lone error answers as a failure; a stop ends the
     * scan by throwing [ScanPacer.Stopped].
     */
    private suspend fun <T> paced(call: suspend () -> Result<T>): Result<T> {
        var last: Result<T>? = null
        repeat(ATTEMPTS) {
            pacer.acquire()
            sent.incrementAndGet()
            val result = call()
            val error = result.exceptionOrNull() ?: run {
                pacer.succeeded()
                return result
            }
            last = result
            val kind = ScanPacer.kindOf(error)
            when (pacer.failed(kind)) {
                ScanPacer.Decision.Go -> return result
                is ScanPacer.Decision.BackOff -> if (kind == ScanPacer.Kind.BLOCKED) runCatching { onBlocked() }
                ScanPacer.Decision.Stop -> throw ScanPacer.Stopped()
            }
        }
        return last!!
    }

    private companion object {
        /** Asks of one request: the first, and once more after each of two back-offs. */
        const val ATTEMPTS = 3
    }
}
