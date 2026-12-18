package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * Tapping Home while already on Home: the list goes back to the top, and each
 * dial turns back to its first page. The list is the app's to scroll; the
 * dials' pagers live inside their shelves, so they hear it from here.
 */
object HomeReset {
    /** How many times Home has been asked back to its start. Only changes matter. */
    var requests by mutableIntStateOf(0)
        private set

    fun request() {
        requests++
    }
}

/** Where a Home shortcut (the nav bar's More menu) goes: the mixes, the artists' dial, or For You below the dials. */
enum class HomeJumpTarget { MIXES, ARTISTS, FOR_YOU }

/** A request for Home to go to one of its places, read by Home itself. Only changes of [requests] matter. */
object HomeJump {
    var target by androidx.compose.runtime.mutableStateOf<HomeJumpTarget?>(null)
        private set
    var requests by mutableIntStateOf(0)
        private set

    /** The last request Home's list, and the dial's pager, acted on (so one comes back to Home later is not acted on again). */
    var listHandled = 0
    var pagerHandled = 0

    fun request(to: HomeJumpTarget) {
        target = to
        requests++
    }
}
