package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.ui.PlaylistAddNotice
import com.sudhanshu.musicpaglu.ui.playlistAddGlyph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The marks toasts lead with: green for done, red for stopped, removed and failed, orange to warn. */
class ToastGlyphTest {
    @Test
    fun greenAndRedEachInTheShadeForTheirGround() {
        assertEquals(Color(0xFF34C759), toastGlyphColor(ToastGlyph.DONE, lightContainer = true))
        assertEquals(Color(0xFF30D158), toastGlyphColor(ToastGlyph.DONE, lightContainer = false))
        for (red in listOf(ToastGlyph.REMOVED, ToastGlyph.STOPPED, ToastGlyph.ERROR, ToastGlyph.BLOCKED)) {
            assertEquals(Color(0xFFFF3B30), toastGlyphColor(red, lightContainer = true))
            assertEquals(Color(0xFFFF453A), toastGlyphColor(red, lightContainer = false))
        }
    }

    @Test
    fun theWarningMarksAreOrange() {
        for (orange in listOf(ToastGlyph.WARNING, ToastGlyph.WIFI_OFF)) {
            assertEquals(Color(0xFFFF9500), toastGlyphColor(orange, lightContainer = true))
            assertEquals(Color(0xFFFF9F0A), toastGlyphColor(orange, lightContainer = false))
        }
    }

    @Test
    fun theOtherMarksTakeTheColourOfTheWords() {
        val plains = listOf(
            ToastGlyph.DOWNLOAD, ToastGlyph.SYNC, ToastGlyph.SHUFFLE, ToastGlyph.SKIPPED,
            ToastGlyph.INFO, ToastGlyph.LOCK, ToastGlyph.PEOPLE, ToastGlyph.DICE,
        )
        for (plain in plains) {
            assertEquals(Color.Unspecified, toastGlyphColor(plain, lightContainer = true))
            assertEquals(Color.Unspecified, toastGlyphColor(plain, lightContainer = false))
        }
    }

    @Test
    fun theCheckOnlyWhereSomethingWentIn() {
        assertEquals(ToastGlyph.DONE, playlistAddGlyph(PlaylistAddNotice.ADDED_ONE))
        assertEquals(ToastGlyph.DONE, playlistAddGlyph(PlaylistAddNotice.ADDED_MANY))
        assertEquals(ToastGlyph.INFO, playlistAddGlyph(PlaylistAddNotice.ALREADY_THERE))
        assertEquals(ToastGlyph.NONE, playlistAddGlyph(PlaylistAddNotice.FAILED))
    }

    @Test
    fun aToastHasNoMarkUnlessGivenOne() {
        assertEquals(ToastGlyph.NONE, replaceToast(null, 1, "Added to queue", ToastKind.CONFIRMATION, null, null, false).glyph)
    }

    @Test
    fun aLongFailureMessageGivesWayToTheShortOne() {
        val fallback = "Could not load these tracks"
        assertEquals("This playlist has no tracks", shortToastText("This playlist has no tracks", fallback))
        assertEquals(fallback, shortToastText("Unable to resolve host \"music.youtube.com\": No address", fallback))
        assertEquals(fallback, shortToastText(null, fallback))
        assertEquals(fallback, shortToastText(" ", fallback))
    }

    @Test
    fun theErrorMarkMakesAnErrorToast() {
        val toast = replaceToast(null, 1, "Failed", ToastKind.CONFIRMATION, null, null, false, glyph = ToastGlyph.ERROR)
        assertTrue(toast.error)
        assertEquals(ToastGlyph.ERROR, toast.glyph)
    }
}
