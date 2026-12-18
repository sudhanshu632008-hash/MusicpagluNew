package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.components.OwnerMask
import kotlin.test.Test
import kotlin.test.assertEquals

class OwnerMaskTest {
    @Test
    fun ownNamesAreReplacedWhole() {
        OwnerMask.set(listOf("Sam Lee", "@sam", "shteeeb"), "Listener")
        assertEquals("Listener • 63 tracks", OwnerMask.hide("Sam Lee • 63 tracks"))
        assertEquals("Listener, 2.3K views", OwnerMask.hide("shteeeb, 2.3K views"))
        assertEquals("Playlist • Listener", OwnerMask.hide("Playlist • @sam"))
        // Part of a longer word, and someone else's name, are left alone.
        assertEquals("Samantha • 3 tracks", OwnerMask.hide("Samantha • 3 tracks"))
        OwnerMask.set(emptyList(), "Listener")
        assertEquals("shteeeb", OwnerMask.hide("shteeeb"))
    }
}
