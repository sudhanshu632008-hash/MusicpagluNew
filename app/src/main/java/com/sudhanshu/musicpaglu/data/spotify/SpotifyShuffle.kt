package com.sudhanshu.musicpaglu.data.spotify

import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** The most songs a shuffle takes from a Spotify playlist: each one must be found on YouTube Music first. */
private const val SHUFFLE_SONGS = 50

/** Searches that run at the same time. */
private const val SEARCHES = 6

/**
 * Songs to shuffle from the Spotify playlist at [browseId]: a random pick of
 * its tracks, each as its YouTube Music song. A track with no match is left out.
 */
suspend fun spotifyShuffleSongs(browseId: String): List<Song> = coroutineScope {
    val gate = Semaphore(SEARCHES)
    SpotifyLibrary.tracks(browseId.removePrefix(SPOTIFY_PAGE_PREFIX))
        .shuffled()
        .take(SHUFFLE_SONGS)
        .map { track ->
            async {
                gate.withPermit {
                    runCatching { SpotifyImporter.matchTrack(track) }.getOrNull()
                        ?.let { it.copy(thumbnailUrl = it.thumbnailUrl ?: track.imageUrl) }
                }
            }
        }
        .awaitAll()
        .filterNotNull()
}
