package com.sudhanshu.musicpaglu.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * The pages that lie over the page stack (History, Settings and its pages,
 * Discord, Stats, Replay, the equalizer) and win over it: an album or artist
 * page opened from the player or a song's menu while one of them is up would
 * open under it, out of sight. So they are put away while that page is up
 * ([hold], with how to put them back) and put back when the stack is down to
 * where it was again ([onDepth]): back from the artist page is back to History.
 *
 * Forgotten when the way out goes elsewhere (a tab tapped, the playing
 * source opened), and put back at once if no page comes within
 * [NO_PAGE_MILLIS] (a look-up that found nothing).
 */
class OverlayReturn {
    private var restore: (() -> Unit)? = null
    private var depth = 0
    private var sawPage = false

    /** Goes up on each [hold], for the wait for its page to start again. */
    var holds by mutableIntStateOf(0)
        private set

    /** Whether something is put away, waiting to come back. */
    val holding: Boolean get() = restore != null

    /** Puts the overlays away over a stack of [depth] pages; [restore] puts them back. */
    fun hold(depth: Int, restore: () -> Unit) {
        // Already holding: the first set put away is the one to come back to.
        if (this.restore != null) return
        this.depth = depth
        this.restore = restore
        sawPage = false
        holds++
    }

    /** The stack is now [size] pages: puts the overlays back once the page opened over them has gone. */
    fun onDepth(size: Int) {
        val back = restore ?: return
        if (size > depth) {
            sawPage = true
        } else if (sawPage) {
            forget()
            back()
        }
    }

    /** No page came after all: puts the overlays straight back. */
    fun noPageCame() {
        val back = restore ?: return
        if (!sawPage) {
            forget()
            back()
        }
    }

    /** Lets them go: the way out went somewhere else. */
    fun forget() {
        restore = null
        sawPage = false
    }

    companion object {
        const val NO_PAGE_MILLIS = 5_000L
    }
}
