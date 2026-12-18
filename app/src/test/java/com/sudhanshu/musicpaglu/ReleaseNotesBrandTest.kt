package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.dialReleaseNotes
import com.sudhanshu.musicpaglu.data.withoutVersionTitle
import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseNotesBrandTest {

    @Test
    fun `old title line reads Dial`() {
        assertEquals("Dial 1.4.1\n\n### Replay", dialReleaseNotes("BitChord Dial 1.4.1\n\n### Replay"))
        assertEquals("# Dial 1.2.0", dialReleaseNotes("# BitChord 1.2.0"))
    }

    @Test
    fun `only the title line is renamed`() {
        val notes = "Dial 1.5.0\n- instead of the BitChord logo"
        assertEquals(notes, dialReleaseNotes(notes))
        assertEquals(
            "Dial 1.4.1\n- BitChord Dial mark",
            dialReleaseNotes("BitChord Dial 1.4.1\n- BitChord Dial mark"),
        )
    }

    @Test
    fun `the version title line is dropped`() {
        assertEquals("### Player\n- one", withoutVersionTitle("Dial 1.8.7\n\n### Player\n- one"))
        assertEquals("- two", withoutVersionTitle("# v1.9.0\n- two"))
        assertEquals("- three", withoutVersionTitle("\nBitChord Dial 1.4.1\r\n- three"))
    }

    @Test
    fun `other first lines stay`() {
        val notes = "### Player\n- Dial 1.8.7 fixes"
        assertEquals(notes, withoutVersionTitle(notes))
        assertEquals("Dial is faster\n- x", withoutVersionTitle("Dial is faster\n- x"))
    }
}