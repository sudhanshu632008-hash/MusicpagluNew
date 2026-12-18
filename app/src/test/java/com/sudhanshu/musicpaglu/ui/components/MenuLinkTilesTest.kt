package com.sudhanshu.musicpaglu.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The Artist and Album tiles of a song's menu: drawn the same while the lookup
 * is out as once it has found the page (no colour change when it lands), and
 * faded, never taken away, when there is no page; with a string for the toast
 * a tap on a faded one shows, in every language.
 */
class MenuLinkTilesTest {
    @Test
    fun aKnownPageIsReadyAtOnce() {
        assertEquals(LinkRowState.Ready, linkRowState("UC123", resolving = true))
        assertEquals(LinkRowState.Ready, linkRowState("MPREb_1", resolving = false))
    }

    @Test
    fun aLookupStillOutIsLoadingNotAbsent() {
        assertEquals(LinkRowState.Loading, linkRowState(null, resolving = true))
    }

    @Test
    fun noPageOnceTheLookupIsInIsAbsent() {
        assertEquals(LinkRowState.Absent, linkRowState(null, resolving = false))
    }

    @Test
    fun theFadeIsTheMenusDisabledLookOverAThirdOfASecond() {
        assertEquals(0.4f, MENU_DISABLED_ALPHA, 0f)
        assertEquals(300, MENU_TILE_DIM_MS)
    }

    @Test
    fun theToastStringsAreInEveryLanguage() {
        val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }
        val files = res.listFiles()!!.filter { it.name.startsWith("values") }
            .map { File(it, "strings.xml") }.filter { it.isFile && it.readText().contains("name=\"could_not_undo\"") }
        assertTrue(files.size >= 20)
        files.forEach { f ->
            val text = f.readText()
            assertTrue(f.path, text.contains("name=\"artist_cannot_be_found\""))
            assertTrue(f.path, text.contains("name=\"album_cannot_be_found\""))
        }
    }
}
