package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/*
 * A change of song as one move, in the layouts that lead it (YouTube Music and
 * Material You). Nothing of the new song shows until its cover and its colours
 * are both in, or [SONG_CHANGE_HOLD_MS] has passed; then the cover fades over,
 * the colours turn, the words change and the chips go to their plain state,
 * all on the same frame, for [SONG_CHANGE_MS] on one easing.
 *
 * On the slow path (the cover later than the hold) the words change at the
 * hold and the old cover stays; when the new cover lands, the cover's fade and
 * the colours' turn still start together, for the same time. The colours
 * never turn on their own, before or after the cover.
 */
object SongChange {
    /** How many layouts that lead the change are composed: while one is, the colours wait for its cover. */
    var leaders by mutableIntStateOf(0)
        internal set

    /** The song whose colours are known (the target of [SongPalette]); null until they are. */
    var paletteReadyFor by mutableStateOf<String?>(null)
        internal set

    /** The song whose cover has started to come in, in a layout that leads the change. */
    var artInFor by mutableStateOf<String?>(null)
        internal set
}

/** The song, in a layout that leads the change: see [SongChange]. Null elsewhere. */
internal val LocalSongChangeId = compositionLocalOf<String?> { null }

/** How long the whole change takes: the cover's fade, the colours' turn, the words. */
const val SONG_CHANGE_MS = 500

/** The change's one easing. */
val SongChangeEasing = FastOutSlowInEasing

/** The longest the last song stays up waiting for the next one's cover and colours. */
const val SONG_CHANGE_HOLD_MS = 350L

/** The longest a cover that is in waits for the song's colours, the old cover staying, before it fades over alone. */
const val SONG_CHANGE_ART_WAITS_COLOURS_MS = 700L

/** The longest the colours wait for a leading layout's cover before turning anyway. */
const val SONG_CHANGE_COLOURS_WAIT_MS = 2_500L

/**
 * Whether the change goes now: the cover and the colours are both in, or the
 * hold is over. Pure, for the tests.
 */
fun songChangeGoes(artReady: Boolean, coloursReady: Boolean, waitedMs: Long, holdMs: Long = SONG_CHANGE_HOLD_MS): Boolean =
    (artReady && coloursReady) || waitedMs >= holdMs

/**
 * Whether the cover's fade starts: the cover is in and so are the colours (so
 * the two start together), or the colours are later than the cover's own
 * wait, in which case the cover goes on without them. Pure, for the tests.
 */
fun songChangeArtGoes(artReady: Boolean, coloursReady: Boolean, waitedForColoursMs: Long, coloursWaitMs: Long = SONG_CHANGE_HOLD_MS): Boolean =
    artReady && (coloursReady || waitedForColoursMs >= coloursWaitMs)

/**
 * Whether the player has landed (fully open, or there is no dock): the last
 * reading kept through frames where the sheet cannot say. See
 * [PlayerDock.fullyOpenOrNull].
 */
internal fun playerLandedState(dock: PlayerDock?): androidx.compose.runtime.State<Boolean> {
    var last = false
    return androidx.compose.runtime.derivedStateOf {
        if (dock == null) {
            true
        } else {
            (dock.fullyOpenOrNull() ?: last).also { last = it }
        }
    }
}
