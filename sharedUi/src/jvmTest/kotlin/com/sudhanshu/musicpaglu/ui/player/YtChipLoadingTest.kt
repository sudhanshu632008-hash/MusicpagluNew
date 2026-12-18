package com.sudhanshu.musicpaglu.ui.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A chip that is waiting has a light running round its edge. Only one with nothing else to
 * show for the wait is also lit whole; a download shows how much of the file is in.
 */
class YtChipLoadingTest {

    @Test
    fun radioIsLitWholeWhileItsSongsCome() {
        assertTrue(ytChipLitWhole(loading = true, progress = null))
    }

    @Test
    fun aDownloadIsNotLitWholeFromTheTapToTheEnd() {
        // Waiting its turn, under way, and with the whole file in.
        assertFalse(ytChipLitWhole(loading = true, progress = 0f))
        assertFalse(ytChipLitWhole(loading = true, progress = 0.4f))
        assertFalse(ytChipLitWhole(loading = true, progress = 1f))
    }

    @Test
    fun aChipThatIsNotWaitingIsNotLit() {
        assertFalse(ytChipLitWhole(loading = false, progress = null))
        assertFalse(ytChipLitWhole(loading = false, progress = 0.4f))
    }
}
