package com.sudhanshu.musicpaglu.ui

import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.ui.components.DialToastMessage
import com.sudhanshu.musicpaglu.ui.components.TOAST_ACTION_MS
import com.sudhanshu.musicpaglu.ui.components.TOAST_CONFIRMATION_MS
import com.sudhanshu.musicpaglu.ui.components.TOAST_STATUS_MS
import com.sudhanshu.musicpaglu.ui.components.ToastKind
import com.sudhanshu.musicpaglu.ui.components.replaceToast
import com.sudhanshu.musicpaglu.ui.components.toastColors
import com.sudhanshu.musicpaglu.ui.components.toastMillis
import com.sudhanshu.musicpaglu.ui.components.toastTimeLeft
import com.sudhanshu.musicpaglu.ui.components.glassToastFill
import com.sudhanshu.musicpaglu.ui.components.glassToastColors
import androidx.compose.ui.graphics.compositeOver
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The app's one toast: what replaces what, how long each stays, and its colours. */
class DialToastTest {
    @Test
    fun aNewToastTakesThePlaceOfTheOneUpWithANewIdSoTheOldWaitEnds() {
        val up = DialToastMessage(id = 1, text = "Added to Up Next")
        val next = replaceToast(up, id = 2, text = "Sleep timer set", kind = ToastKind.STATUS, actionLabel = null, onAction = null, error = false)
        assertEquals("Sleep timer set", next.text)
        // The host's wait is keyed on the id: a new id is a new wait, the old one cancelled.
        assertNotEquals(up.id, next.id)
    }

    @Test
    fun aToastWithAnActionIsTheSnackbarAndStaysLongest() {
        val undo = replaceToast(null, 3, "Removed from playlist", ToastKind.CONFIRMATION, "Undo", {}, false)
        assertEquals(ToastKind.ACTION, undo.kind)
        assertTrue(toastMillis(ToastKind.ACTION) in 4_200L..4_500L)
        assertEquals(TOAST_CONFIRMATION_MS, toastMillis(ToastKind.CONFIRMATION))
        assertEquals(TOAST_STATUS_MS, toastMillis(ToastKind.STATUS))
        assertEquals(TOAST_ACTION_MS, toastMillis(ToastKind.ACTION))
    }

    @Test
    fun theAccessibilityTimeoutWinsWhereItIsLonger() {
        // TalkBack and the like ask for longer: their time is kept.
        assertEquals(10_000L, toastMillis(ToastKind.CONFIRMATION) { 10_000L })
        // Never shorter than the toast's own.
        assertEquals(TOAST_CONFIRMATION_MS, toastMillis(ToastKind.CONFIRMATION) { 1_000L })
    }

    @Test
    fun itsWordsAndAccentReadOnItsContainerInLightAndDarkThemes() {
        for (dark in listOf(true, false)) {
            for (accent in listOf(Color(0xFF6750A4), Color(0xFF2E7D32), Color(0xFFFFC107), Color(0xFF8D6E63))) {
                val c = toastColors(dark, accent)
                assertTrue("$dark $accent ink", inkContrast(c.ink, c.container) >= 4.5f)
                assertTrue("$dark $accent accent", inkContrast(c.accent, c.container) >= 4.5f)
            }
        }
    }

    @Test
    fun aToastKeepsThePlaceItCameUpIn() {
        // Came up over the open player: at the top, and it stays the top's
        // whatever the player does after (the holder never changes it).
        val top = replaceToast(null, 5, "Added to playlist", ToastKind.CONFIRMATION, null, null, false, atTop = true)
        assertTrue(top.atTop)
        // The next one comes up where the app is then: at the foot.
        val foot = replaceToast(top, 6, "Added to queue", ToastKind.CONFIRMATION, null, null, false, atTop = false)
        assertTrue(!foot.atTop)
    }

    @Test
    fun heldUnderAFingerItsTimeStandsStillAndGoesOnWhenLetGo() {
        var left = 2_500L
        left = toastTimeLeft(left, 100, held = false)
        assertEquals(2_400L, left)
        repeat(30) { left = toastTimeLeft(left, 100, held = true) }
        assertEquals(2_400L, left)
        left = toastTimeLeft(left, 100, held = false)
        assertEquals(2_300L, left)
        assertEquals(0L, toastTimeLeft(50L, 100, held = false))
    }

    @Test
    fun theGlassToastsWordsReadWhereNothingIsBlurredUnderIt() {
        // No blur: over the brightest and the darkest page, the firmer fill keeps 4.5:1.
        for (dark in listOf(true, false)) {
            val ink = glassToastColors(dark, Color(0xFFFA243C)).ink
            for (page in listOf(Color.White, Color.Black, Color(0xFF808080))) {
                val ground = glassToastFill(dark, blurred = false).compositeOver(page)
                assertTrue("$dark over $page", inkContrast(ink, ground) >= 4.5f)
            }
        }
    }
}
