package com.sudhanshu.musicpaglu.playback

import org.junit.Assert.assertEquals
import org.junit.Test

/** Switching AutoPlay on loads its songs at once, wherever the queue is. */
class AutoplaySwitchOnTest {

    private fun load(
        context: Boolean = true,
        eligible: Boolean = false,
        fullyQueued: Boolean = true,
        repeatAll: Boolean = false,
        inParty: Boolean = false,
    ) = autoplayLoadOnSwitchOn(context, eligible, fullyQueued, repeatAll, inParty)

    @Test
    fun midAlbumItLoadsAfterTheLastSongStraightAway() {
        // The bug: on in the middle of an album, nothing came until the last song played.
        assertEquals(AutoplaySwitchOnLoad.AFTER_CONTEXT, load())
    }

    @Test
    fun withNoAlbumOrAtItsLastSongItIsThePlayingSongsRadio() {
        assertEquals(AutoplaySwitchOnLoad.CURRENT, load(context = false))
        assertEquals(AutoplaySwitchOnLoad.CURRENT, load(eligible = true))
    }

    @Test
    fun moreOfTheAlbumToComeOrRepeatAllOrAPartyWaits() {
        assertEquals(AutoplaySwitchOnLoad.NONE, load(fullyQueued = false))
        assertEquals(AutoplaySwitchOnLoad.NONE, load(repeatAll = true))
        assertEquals(AutoplaySwitchOnLoad.NONE, load(inParty = true))
    }
}
