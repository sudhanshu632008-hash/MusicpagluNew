package com.sudhanshu.musicpaglu

import androidx.compose.ui.geometry.Rect
import com.sudhanshu.musicpaglu.ui.player.DOCK_FADE_GONE
import com.sudhanshu.musicpaglu.ui.player.DOCK_FADE_WHOLE
import com.sudhanshu.musicpaglu.ui.player.dockFadeAt
import com.sudhanshu.musicpaglu.ui.player.dockRect
import com.sudhanshu.musicpaglu.ui.player.DOCK_TEXT_CROSS_FROM
import com.sudhanshu.musicpaglu.ui.player.DOCK_TEXT_CROSS_UNTIL
import com.sudhanshu.musicpaglu.ui.player.dockTextCrossAt
import com.sudhanshu.musicpaglu.ui.player.miniLineIn
import com.sudhanshu.musicpaglu.ui.player.landingWidth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The cover's flight between the mini player and the player, and the player's fade under it. */
class DockFlightTest {
    private val mini = Rect(40f, 2200f, 150f, 2310f)
    private val open = Rect(72f, 1500f, 228f, 1656f)

    @Test fun coverStartsOnTheMiniCoverAndEndsInItsPlace() {
        assertEquals(mini, dockRect(mini, open, 0f))
        assertEquals(open, dockRect(mini, open, 1f))
    }

    @Test fun coverIsStillTheMiniCoverSizeNearThePill() {
        // The last of the way home is slow: the cover is its landed size for it.
        val near = dockRect(mini, open, 0.1f)
        assertTrue(near.width - mini.width < (open.width - mini.width) * 0.05f)
        // Its place moves with the trip all the same.
        assertEquals(mini.top + (open.top - mini.top) * 0.1f, near.top, 0.01f)
    }

    @Test fun coverOnlyGrowsOnTheWayUp() {
        var last = mini.width
        for (i in 1..100) {
            val width = dockRect(mini, open, i / 100f).width
            assertTrue(width >= last)
            last = width
        }
    }

    @Test fun playerIsGoneBeforeTheCoverLandsAndWholeForTheTopOfTheTrip() {
        assertEquals(0f, dockFadeAt(0f), 0f)
        assertEquals(0f, dockFadeAt(DOCK_FADE_GONE), 0f)
        assertEquals(1f, dockFadeAt(DOCK_FADE_WHOLE), 0f)
        assertEquals(1f, dockFadeAt(1f), 0f)
    }

    @Test fun playerFadesWithoutAStep() {
        var last = 0f
        for (i in 0..200) {
            val alpha = dockFadeAt(i / 200f)
            assertTrue(alpha >= last)
            assertTrue(alpha - last < 0.03f)
            last = alpha
        }
    }

    @Test fun wordsCrossInTheMiddleOfTheTripNotAtEitherEnd() {
        // Near the pill only the pill's own words show; near the top only the player's.
        assertEquals(0f, dockTextCrossAt(0f), 0f)
        assertEquals(0f, dockTextCrossAt(DOCK_TEXT_CROSS_FROM), 0f)
        assertEquals(1f, dockTextCrossAt(DOCK_TEXT_CROSS_UNTIL), 0f)
        assertEquals(1f, dockTextCrossAt(1f), 0f)
        assertTrue(dockTextCrossAt((DOCK_TEXT_CROSS_FROM + DOCK_TEXT_CROSS_UNTIL) / 2f) in 0.4f..0.6f)
    }

    @Test fun thePlayersWordsAndThePillsCrossOnlyWhereTheyLieOnEachOther() {
        // The words change hands in the first and last few hundredths of the way,
        // at the pill, not half way up where they are two sets of words apart.
        assertTrue(DOCK_TEXT_CROSS_UNTIL <= 0.1f)
        assertEquals(1f, dockTextCrossAt(0.2f), 0f)
    }

    @Test fun thePillsBlockIsSplitIntoItsNameAndArtistLines() {
        val block = Rect(100f, 1000f, 600f, 1100f)
        // Lines of 60 and 40: the block's 100 px shared the same way.
        assertEquals(Rect(100f, 1000f, 600f, 1060f), miniLineIn(block, 60f, 40f, artist = false))
        assertEquals(Rect(100f, 1060f, 600f, 1100f), miniLineIn(block, 60f, 40f, artist = true))
        // The inline bar: the name alone, and no artist line to land on.
        val single = Rect(100f, 1000f, 600f, 1060f)
        assertEquals(single, miniLineIn(single, 60f, 0f, artist = false))
        assertEquals(null, miniLineIn(single, 60f, 0f, artist = true))
        // A block only one line tall has no room for the artist's either.
        assertEquals(null, miniLineIn(single, 60f, 40f, artist = true))
    }

    @Test fun theNameLandsAsWideAsThePillsNameWhereBothAreWhole() {
        // A bolder type at the same size runs 4% wider: it lands on the pill's width.
        assertEquals(400f, landingWidth(scaled = 416f, pillWords = 400f, room = 600f), 0f)
        // The pill's name is cut (wider than its line): the player's keeps its own width.
        assertEquals(416f, landingWidth(scaled = 416f, pillWords = 700f, room = 600f), 0f)
        // Too far apart to be the same words (a badge on one side): its own width.
        assertEquals(416f, landingWidth(scaled = 416f, pillWords = 300f, room = 600f), 0f)
        // Not known: its own width.
        assertEquals(416f, landingWidth(scaled = 416f, pillWords = 0f, room = 600f), 0f)
    }
}
