package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The previous track's cover, left on top of [art] and faded out once [art]
 * has something to show — so a skip dissolves from one sleeve into the next
 * rather than cutting to an empty tile and fading the new cover in over it.
 *
 * Drawn over the sleeve's own image, inside its clip, so it takes the sleeve's
 * shape, shrink and banner fade for free. The new cover underneath is drawn
 * exactly as it always was; this only decides how long the old one lingers.
 *
 * Two tracks off one album share a [PlayerArtwork] (it is keyed on the cover),
 * so skipping between them has nothing to fade and doesn't.
 *
 * [lastCoverHidden] is asked once, in the pass the cover changes, and not
 * observed: true when the last track's cover was not on screen at all,
 * because its Canvas was playing over it. That cover is then not brought
 * back, and not remembered as the one to fade from next time either. Brought
 * back, it showed for a moment between the last song's Canvas and the next
 * song's cover, which read as a flash of the old album art on every skip
 * from a Canvas.
 */
@Composable
internal fun OutgoingArtwork(
    art: PlayerArtwork,
    modifier: Modifier = Modifier,
    lastCoverHidden: () -> Boolean = { false },
    /**
     * Read while the old cover waits: true while the new song's Canvas is on
     * its way. The old cover stays up, whole, until the clip is up over it
     * ([clipOver]) and then simply goes, under the clip; so the Canvas song's
     * own still cover is never on screen between the two. A clip that is not
     * up within [CLIP_HOLD_MS] is waited for no longer: the old cover then
     * fades into the new one as for any song.
     */
    holdForClip: () -> Boolean = { false },
    clipOver: () -> Boolean = { false },
) {
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val history = remember { ArtworkHistory() }
    // In a layout leading the change (see [SongChange]): the song, so the
    // colours can start on the cover's frame.
    val songId = LocalSongChangeId.current
    val currentSongId by androidx.compose.runtime.rememberUpdatedState(songId)
    // Decided in composition, in the very pass that hands the sleeve its new
    // cover. A new cover that is already in memory draws in that same frame,
    // so an overlay that waited for an effect to start arrived one frame late
    // and the new cover flashed up whole before the old one came back over it.
    val fade = remember(art) {
        // A skip arriving mid-fade fades from whichever of the two is most
        // on screen, rather than snapping back to the older one.
        val previous = history.fade
        // Read without observing: asked only at the change, it must not
        // recompose this on every frame of the clip's fade it may look at.
        val hidden = Snapshot.withoutReadObservation { lastCoverHidden() }
        // A cover nobody saw is not one to fade from on the change after this.
        if (hidden) history.settled = null
        // Back to the cover that was fading out (a skip and straight back):
        // fade from the one that was coming in, not from nothing.
        val from = previous?.from?.takeIf {
            !hidden && !previous.done && previous.alpha.value > 0.5f && it !== art
        } ?: history.settled
        ArtworkFade(from?.takeIf { it !== art && !reduceAnimation && !hidden }).also { history.fade = it }
    }

    LaunchedEffect(fade) {
        if (fade.from == null) {
            // Nothing to fade from: the cover is simply there once it is in.
            if (currentSongId != null) {
                snapshotFlow { art.loaded || art.previewLoaded }.first { it }
                currentSongId?.let { SongChange.artInFor = it }
            }
            return@LaunchedEffect
        }
        // Hold the old cover until the new full-size one is in, or failing
        // that its small copy, so the fade reveals a picture and not a tile.
        // Bounded, so a cover that never arrives doesn't pin the old one.
        withTimeoutOrNull(FULL_COVER_WAIT_MS) { snapshotFlow { art.loaded }.first { it } }
            ?: withTimeoutOrNull(ANY_COVER_WAIT_MS) {
                snapshotFlow { art.loaded || art.previewLoaded }.first { it }
            }
        // The new song's Canvas coming: the old cover holds until it is over
        // it, and then goes at once, out of sight.
        if (holdForClip()) {
            withTimeoutOrNull(CLIP_HOLD_MS) { snapshotFlow { !holdForClip() }.first { it } }
            if (clipOver()) {
                currentSongId?.let { SongChange.artInFor = it }
                fade.alpha.snapTo(0f)
                fade.done = true
                return@LaunchedEffect
            }
        }
        val led = currentSongId
        if (led != null) {
            // And for the song's colours, so the two start on the same frame;
            // not for long, as the cover is in (the old one stays meanwhile).
            withTimeoutOrNull(SONG_CHANGE_ART_WAITS_COLOURS_MS) {
                snapshotFlow { SongChange.paletteReadyFor == currentSongId }.first { it }
            }
            currentSongId?.let { SongChange.artInFor = it }
            fade.alpha.animateTo(0f, tween(SONG_CHANGE_MS, easing = SongChangeEasing))
        } else {
            fade.alpha.animateTo(0f, tween(ARTWORK_FADE_MS, easing = FastOutSlowInEasing))
        }
        fade.done = true
    }
    LaunchedEffect(art) {
        snapshotFlow { art.loaded || art.previewLoaded }.first { it }
        history.settled = art
    }

    val leaving = fade.from?.takeIf { !fade.done } ?: return
    val painter = leaving.painter ?: leaving.previewPainter ?: return
    Image(
        painter = painter,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.graphicsLayer { alpha = fade.alpha.value },
    )
}

/** One cover's fade out: [from] is null when there is nothing to fade. */
@Stable
private class ArtworkFade(val from: PlayerArtwork?) {
    val alpha = Animatable(1f)
    var done by mutableStateOf(false)
}

/** What [OutgoingArtwork] remembers across covers. Not state: nothing draws from it. */
private class ArtworkHistory {
    /** The last cover that actually reached the screen. */
    var settled: PlayerArtwork? = null
    var fade: ArtworkFade? = null
}

private const val FULL_COVER_WAIT_MS = 400L

/** The longest the old cover waits, whole, for the new song's Canvas to come up over it. */
private const val CLIP_HOLD_MS = 2_000L
private const val ANY_COVER_WAIT_MS = 1600L
private const val ARTWORK_FADE_MS = 700
