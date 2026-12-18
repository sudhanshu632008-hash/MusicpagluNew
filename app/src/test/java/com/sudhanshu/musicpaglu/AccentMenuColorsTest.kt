package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.ui.components.accentMenuColors
import com.sudhanshu.musicpaglu.ui.player.MIN_INK_CONTRAST
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Material You player's "…" menu: the controls' accent, its words colour flipped and readable. */
class AccentMenuColorsTest {

    @Test
    fun wordsReadOnEveryAccent() {
        listOf(
            Color(0xFFE8C46A), Color(0xFFC5CAF3), Color(0xFF7FA8FF), Color(0xFFFF7FAA),
            Color(0xFF2E5BFF), Color(0xFF3E2723), Color(0xFFB0B0B0),
        ).forEach { fill ->
            val colors = accentMenuColors(fill)
            assertTrue("label on $fill", inkContrast(colors.label, colors.fill) >= MIN_INK_CONTRAST)
            // The softer second line still reads.
            assertTrue("second line on $fill", inkContrast(colors.secondaryLabel.copy(alpha = 1f), colors.fill) >= MIN_INK_CONTRAST)
        }
    }

    @Test
    fun aGoldMenuHasDarkWords() {
        val colors = accentMenuColors(Color(0xFFE8C46A))
        assertTrue(colors.label.red + colors.label.green + colors.label.blue < 1f)
    }
}
