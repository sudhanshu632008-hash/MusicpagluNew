package com.sudhanshu.musicpaglu

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.ui.components.PLAYER_SHEET_GLASS_TINT
import com.sudhanshu.musicpaglu.ui.components.PLAYER_SHEET_SUBTEXT
import com.sudhanshu.musicpaglu.ui.components.PlayerSheetTone
import androidx.compose.ui.graphics.compositeOver
import com.sudhanshu.musicpaglu.ui.components.playerSheetAccentScheme
import com.sudhanshu.musicpaglu.ui.components.playerSheetTone
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A sheet opened over the player (the music video picker, Fix this song, Save
 * to playlist and the rest) is in the player's colours, never the app's: with
 * a light app theme over the dark player its words were dark on dark glass.
 */
class PlayerSheetToneTest {
    @Test
    fun overThePlayerTheSheetIsThePlayersNotTheLightApps() {
        assertEquals(PlayerSheetTone.DARK, playerSheetTone(overPlayer = true, materialYouFill = null))
        assertEquals(PlayerSheetTone.APP, playerSheetTone(overPlayer = false, materialYouFill = null))
        assertEquals(PlayerSheetTone.APP, playerSheetTone(overPlayer = false, materialYouFill = Color(0xFF7A2E4F)))
    }

    @Test
    fun theMaterialYouPlayerGivesItsAccentWithReadableWords() {
        val light = lightColorScheme(background = Color(0xFFEDEDED), onBackground = Color.Black)
        listOf(Color(0xFF2B1F4A), Color(0xFFD7E3FF), Color(0xFF6B8E5A), Color(0xFF7A2E4F)).forEach { fill ->
            assertEquals(PlayerSheetTone.ACCENT, playerSheetTone(overPlayer = true, materialYouFill = fill))
            val s = playerSheetAccentScheme(light, fill)
            assertEquals(fill, s.background)
            assertTrue("title on $fill", inkContrast(s.onBackground, fill) >= 4.5f)
            assertTrue("second line on $fill", inkContrast(s.onSurfaceVariant, fill) >= 4.5f)
        }
    }

    @Test
    fun onThePlayersDarkGlassEveryWordReadsEvenOverABrightPlayer() {
        // The glass's tint over the sheet's scrim over the brightest player there is.
        val scrim = Color.Black.copy(alpha = 0.32f)
        listOf(Color.White, Color(0xFFE04F5F), Color(0xFF2B1F4A)).forEach { player ->
            val ground = PLAYER_SHEET_GLASS_TINT.compositeOver(scrim.compositeOver(player))
            assertTrue("title over $player", inkContrast(Color.White, ground) >= 4.5f)
            assertTrue("second line over $player", inkContrast(PLAYER_SHEET_SUBTEXT, ground) >= 4.5f)
        }
    }
}
