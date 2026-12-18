package com.sudhanshu.musicpaglu.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The short number on the player's Like and Comments chips. */
class CountLabelTest {

    @Test
    fun `a count that is short already stays as it is`() {
        assertEquals("5.7K", countLabel("5.7K"))
        assertEquals("1.2M", countLabel("1.2m likes"))
    }

    @Test
    fun `the number is taken out of the words around it`() {
        assertEquals("21", countLabel("21 Comments"))
        assertEquals("21", countLabel("21"))
    }

    @Test
    fun `a long number is made short`() {
        assertEquals("5K", countLabel("5,000 likes"))
        assertEquals("123K", countLabel("123456"))
    }

    @Test
    fun `text with no number has no count`() {
        assertNull(countLabel("Comments"))
        assertNull(countLabel(null))
        assertNull(countLabel(""))
    }
}
