package com.sudhanshu.musicpaglu.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** History (or Settings…) put away while a page opened over it is up, and back when that page closes. */
class OverlayReturnTest {
    @Test
    fun comesBackWhenThePageOpenedOverItCloses() {
        val r = OverlayReturn()
        var back = 0
        r.hold(depth = 0) { back++ }
        r.onDepth(1) // the artist page
        assertEquals(0, back)
        r.onDepth(2) // an album from it
        r.onDepth(1)
        assertEquals(0, back)
        r.onDepth(0) // back out of the artist page
        assertEquals(1, back)
        assertFalse(r.holding)
    }

    @Test
    fun notBackBeforeThePageHasCome() {
        val r = OverlayReturn()
        var back = 0
        r.hold(depth = 2) { back++ }
        r.onDepth(2)
        assertEquals(0, back)
        assertTrue(r.holding)
    }

    @Test
    fun backAtOnceWhenNoPageCame() {
        val r = OverlayReturn()
        var back = 0
        r.hold(depth = 0) { back++ }
        r.noPageCame()
        assertEquals(1, back)
        // A page that did come is not undone by the wait running out.
        r.hold(depth = 0) { back++ }
        r.onDepth(1)
        r.noPageCame()
        assertEquals(1, back)
    }

    @Test
    fun theFirstSetPutAwayIsTheOneThatComesBack() {
        val r = OverlayReturn()
        var which = ""
        r.hold(depth = 0) { which = "history" }
        r.onDepth(1)
        r.hold(depth = 1) { which = "other" }
        r.onDepth(0)
        assertEquals("history", which)
    }

    @Test
    fun forgottenWhenTheWayOutWentElsewhere() {
        val r = OverlayReturn()
        var back = 0
        r.hold(depth = 0) { back++ }
        r.onDepth(1)
        r.forget()
        r.onDepth(0)
        assertEquals(0, back)
    }
}
