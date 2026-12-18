package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.components.PLAY_COUNT_MARK
import com.sudhanshu.musicpaglu.ui.components.playCountAfterWords
import com.sudhanshu.musicpaglu.ui.components.playCountNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A row's second line that is a play count is told from one that is not, for its drawn icon. */
class PlayCountMarkTest {
    @Test
    fun aMarkedLineIsACount() {
        assertEquals("4.1M", playCountNumber("${PLAY_COUNT_MARK}4.1M"))
    }

    @Test
    fun anyOtherLineIsNot() {
        assertNull(playCountNumber("Andrew Prahlow"))
        assertNull(playCountNumber(" · ${PLAY_COUNT_MARK}4.1M"))
    }

    @Test
    fun aCountAfterWordsIsSplitFromThem() {
        assertEquals(" · " to "4.1M", playCountAfterWords(" · ${PLAY_COUNT_MARK}4.1M"))
        assertEquals("Porter Robinson · " to "4.1M", playCountAfterWords("Porter Robinson · ${PLAY_COUNT_MARK}4.1M"))
        assertNull(playCountAfterWords("${PLAY_COUNT_MARK}4.1M"))
        assertNull(playCountAfterWords("Andrew Prahlow"))
    }
}
