package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.player.lyricLineWanted
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The player's lyric line: only for timed lyrics, and held while they are looked for. */
class LyricLineWantedTest {
    @Test fun timedLyricsHaveALine() {
        assertTrue(lyricLineWanted(timed = true, found = true, unavailable = false, plainSettled = true))
    }

    @Test fun plainLyricsHaveNoneOnceTheyHaveSettled() {
        assertTrue(lyricLineWanted(timed = false, found = true, unavailable = false, plainSettled = false))
        assertFalse(lyricLineWanted(timed = false, found = true, unavailable = false, plainSettled = true))
    }

    @Test fun noLyricsHaveNoneOnceTheSearchHasEnded() {
        assertTrue(lyricLineWanted(timed = false, found = false, unavailable = false, plainSettled = false))
        assertFalse(lyricLineWanted(timed = false, found = false, unavailable = true, plainSettled = false))
    }
}
