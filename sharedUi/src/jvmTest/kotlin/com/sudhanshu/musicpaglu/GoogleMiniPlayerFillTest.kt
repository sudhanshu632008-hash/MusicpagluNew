package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.ui.player.MIN_FILL_STEP
import com.sudhanshu.musicpaglu.ui.player.SongColors
import com.sudhanshu.musicpaglu.ui.player.googleMiniPlayerFill
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import com.sudhanshu.musicpaglu.ui.player.materialYouFill
import com.sudhanshu.musicpaglu.ui.player.materialYouSecondFill
import com.sudhanshu.musicpaglu.ui.player.oklabDistance
import com.sudhanshu.musicpaglu.ui.player.secondaryToneForWhite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Google theme's mini player is in the song's SECOND colour (its tone for
 * white words), never the first. It once came out in the first: the play
 * button's fill was given a lift to a light salmon (to stand apart from the
 * primary), and darkening that back for white words landed on the primary's
 * own red. These hold it to its role.
 */
class GoogleMiniPlayerFillTest {
    private val cases = listOf(
        // One-hue covers: two reds, two blues, two greens a step apart.
        SongColors(Color(0xFFE06058), Color(0xFFB83A34)),
        SongColors(Color(0xFFE5675C), Color(0xFFD9584E)),
        SongColors(Color(0xFF5B8DEF), Color(0xFF3F6FD6)),
        SongColors(Color(0xFF6CC48A), Color(0xFF4FA66C)),
        // Two hues.
        SongColors(Color(0xFF4A7BEA), Color(0xFFE89A3C)),
        SongColors(Color(0xFFE8C46A), Color(0xFF2E5BFF)),
        SongColors(Color(0xFFD94A8C), Color(0xFF39B6A7)),
    )

    @Test
    fun itIsTheSecondColoursToneForWhiteWords() {
        cases.forEach { colors ->
            assertEquals(secondaryToneForWhite(colors), googleMiniPlayerFill(colors))
        }
    }

    @Test
    fun whiteWordsReadOnIt() {
        cases.forEach { colors ->
            val fill = googleMiniPlayerFill(colors)
            assertTrue("white on $fill for $colors", inkContrast(Color.White, fill) >= 4.5f)
        }
    }

    @Test
    fun itStandsApartFromThePrimaryAsTheBarsShowIt() {
        cases.forEach { colors ->
            val fill = googleMiniPlayerFill(colors)
            val primaryFill = materialYouFill(colors.primary, dark = true)
            assertTrue("a step from the primary's dark fill for $colors", inkContrast(fill, primaryFill) >= MIN_FILL_STEP - 0.01f)
            // And never the primary accent itself (the playhead's colour beside it).
            assertTrue("not the primary for $colors", oklabDistance(fill, colors.primary) > 0.12f)
        }
    }

    @Test
    fun itFollowsTheSecondColourNotTheFirst() {
        // Same second colour, another first: the fill keeps the second's hue
        // (an orange: red over green over blue), whatever the first is.
        val orange = Color(0xFFE89A3C)
        listOf(Color(0xFF4A7BEA), Color(0xFF6CC48A), Color(0xFF9C5BD9)).forEach { first ->
            val fill = googleMiniPlayerFill(SongColors(first, orange))
            assertTrue("orange, not $first's hue: $fill", fill.red > fill.green && fill.green > fill.blue)
        }
    }

    @Test
    fun aLiftedPlayButtonDoesNotLeakIntoIt() {
        // A one-hue red cover: the play button may be lifted to a light tone with
        // dark words; the mini player stays a dark tone with white words.
        val colors = cases.first()
        val play = materialYouSecondFill(materialYouFill(colors.primary, dark = true), colors.secondary, dark = true)
        val fill = googleMiniPlayerFill(colors)
        assertTrue(inkContrast(Color.White, fill) >= 4.5f)
        if (inkContrast(Color.White, play) < 4.5f) {
            assertTrue("not the lifted play button darkened back", oklabDistance(fill, colors.primary) > 0.12f)
        }
    }
}
