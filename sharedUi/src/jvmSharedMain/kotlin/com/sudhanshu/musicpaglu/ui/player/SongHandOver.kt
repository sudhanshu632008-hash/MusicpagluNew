package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/*
 * A change of song as one move: the song's name, artist and chips stay the
 * last song's until the new song's cover is in (or a moment has passed), and
 * then change as the cover fades over and the colours turn, rather than the
 * words changing at once and the picture and colours catching up after.
 */

/**
 * Whether the words of the song on screen ([shownId]) give way to [newId]'s:
 * at once for the same song (its details filled in), else once its cover is
 * [artReady] or [waitedMs] reaches [timeoutMs].
 */
internal fun songHandsOver(shownId: String, newId: String, artReady: Boolean, waitedMs: Long, timeoutMs: Long = SONG_HOLD_MS): Boolean =
    shownId == newId || artReady || waitedMs >= timeoutMs

/** The song whose words the player shows: see [songHandsOver]. */
@Composable
internal fun rememberSongHeldForArt(
    song: Song,
    art: PlayerArtwork,
    /** Whether the song's colours are known too, where the change waits for them as well: see [SongChange]. */
    coloursReady: () -> Boolean = { true },
): Song {
    var shown by remember { mutableStateOf(song) }
    val ready by androidx.compose.runtime.rememberUpdatedState(coloursReady)
    LaunchedEffect(song.videoId, art) {
        if (songHandsOver(shown.videoId, song.videoId, (art.loaded || art.previewLoaded) && ready(), 0L)) {
            shown = song
            return@LaunchedEffect
        }
        withTimeoutOrNull(SONG_HOLD_MS) { snapshotFlow { (art.loaded || art.previewLoaded) && ready() }.first { it } }
        shown = song
    }
    // The same song: always its newest details.
    return if (shown.videoId == song.videoId) song else shown
}

/** The longest the last song's words wait for the next song's cover. */
internal const val SONG_HOLD_MS = 350L