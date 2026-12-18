package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.ui.player.MeshPalette
import com.sudhanshu.musicpaglu.ui.player.heldPalette
import com.sudhanshu.musicpaglu.ui.player.squiggleSecondary
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Skipping songs: the colours only ever move from the sleeve that was showing
 * to the next sleeve that was read, never through stock colours or a half-read
 * cover in between.
 */
class SongColorsTest {
    private val oldSleeve = MeshPalette(listOf(Color(0xFF2E5BFF)), listOf(Color(0xFF2E5BFF)))
    private val newSleeve = MeshPalette(listOf(Color(0xFFE8C46A)), listOf(Color(0xFFE8C46A), Color(0xFF8CE6A0)))

    @Test
    fun theOldSleeveHoldsUntilTheNewOneIsRead() {
        // A new URL, nothing read yet (or a URL that failed): the old colours stay.
        assertEquals(oldSleeve, heldPalette(oldSleeve, null))
        assertEquals(oldSleeve, heldPalette(heldPalette(oldSleeve, null), null))
        // Read: straight to the new one, and only that becomes the target.
        assertEquals(newSleeve, heldPalette(oldSleeve, newSleeve))
    }

    @Test
    fun theSecondAccentTargetIsTheSettledSleevesOnly() {
        val accent = Color(0xFFE8C46A)
        // While the new sleeve is unread the target is still the old sleeve's.
        val held = heldPalette(oldSleeve, null)
        assertEquals(squiggleSecondary(accent, oldSleeve.art + oldSleeve.colors), squiggleSecondary(accent, held.art + held.colors))
        val settled = heldPalette(held, newSleeve)
        assertEquals(squiggleSecondary(accent, newSleeve.art + newSleeve.colors), squiggleSecondary(accent, settled.art + settled.colors))
    }
}