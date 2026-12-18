package com.sudhanshu.musicpaglu

import androidx.compose.ui.graphics.Color
import com.sudhanshu.musicpaglu.data.settings.PlayerLayout
import com.sudhanshu.musicpaglu.ui.player.MIN_INK_CONTRAST
import com.sudhanshu.musicpaglu.ui.player.inkContrast
import com.sudhanshu.musicpaglu.ui.player.tonalInk
import com.sudhanshu.musicpaglu.ui.player.controlRowSpans
import com.sudhanshu.musicpaglu.ui.player.playButtonSizeDp
import com.sudhanshu.musicpaglu.ui.player.secondAccentSubtext
import com.sudhanshu.musicpaglu.ui.player.materialYouTabFill
import com.sudhanshu.musicpaglu.ui.player.materialYouChipOnQueue
import com.sudhanshu.musicpaglu.ui.player.materialYouFill
import com.sudhanshu.musicpaglu.ui.player.materialYouQueueHeaderFill
import com.sudhanshu.musicpaglu.ui.player.materialYouPlayingFill
import com.sudhanshu.musicpaglu.ui.player.materialYouPlayingSubtext
import com.sudhanshu.musicpaglu.ui.player.MIN_HEADER_STEP
import com.sudhanshu.musicpaglu.ui.player.MIN_PLAYING_STEP
import com.sudhanshu.musicpaglu.ui.player.materialYouSecondFill
import com.sudhanshu.musicpaglu.ui.player.materialYouGround
import com.sudhanshu.musicpaglu.ui.player.controlsGround
import com.sudhanshu.musicpaglu.ui.player.playerColorBackground
import com.sudhanshu.musicpaglu.data.settings.MaterialYouScheme
import com.sudhanshu.musicpaglu.data.settings.materialYouSchemeIsDark
import com.sudhanshu.musicpaglu.ui.player.MIN_FILL_STEP
import androidx.compose.ui.graphics.luminance
import com.sudhanshu.musicpaglu.ui.player.squiggleSecondary
import com.sudhanshu.musicpaglu.ui.player.accentSubtext
import com.sudhanshu.musicpaglu.ui.player.readableOn
import com.sudhanshu.musicpaglu.ui.player.MIN_MARK_CONTRAST
import com.sudhanshu.musicpaglu.ui.player.MaterialYouControl
import com.sudhanshu.musicpaglu.ui.player.SPIN_DEGREES_PER_SECOND
import com.sudhanshu.musicpaglu.ui.player.cookieRadius
import com.sudhanshu.musicpaglu.ui.player.materialYouCorners
import com.sudhanshu.musicpaglu.ui.player.playShapeRadius
import com.sudhanshu.musicpaglu.ui.player.squircleRadius
import com.sudhanshu.musicpaglu.ui.player.uprightAfter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sqrt

/** The Material You player's shapes, spin and layout flag. */
class MaterialYouPlayerTest {
    private val quarter = (PI / 4).toFloat()

    @Test
    fun theSquircleIsFlatSidedWithSoftCorners() {
        assertEquals(1f, squircleRadius(0f), 0.0001f)
        assertEquals(1f, squircleRadius((PI / 2).toFloat()), 0.0001f)
        // Its corner reaches further than a circle's but not a square's.
        val corner = squircleRadius(quarter)
        assertTrue(corner > 1f)
        assertTrue(corner < sqrt(2f))
    }

    @Test
    fun theCookieHasTwelveLobes() {
        // A lobe every 30 degrees, a valley half-way between.
        val lobe = (2 * PI / 12).toFloat()
        assertEquals(1f, cookieRadius(0f), 0.0001f)
        assertEquals(1f, cookieRadius(lobe), 0.0001f)
        assertTrue(cookieRadius(lobe / 2f) < 0.9f)
    }

    @Test
    fun theMorphRunsFromSquircleToCookie() {
        val at = 0.3f
        assertEquals(squircleRadius(at), playShapeRadius(at, 0f), 0.0001f)
        assertEquals(cookieRadius(at), playShapeRadius(at, 1f), 0.0001f)
        // Halfway is between the two.
        val mid = playShapeRadius(at, 0.5f)
        val a = playShapeRadius(at, 0f)
        val b = playShapeRadius(at, 1f)
        assertTrue(mid in minOf(a, b)..maxOf(a, b))
    }

    @Test
    fun aStoppedSpinComesToRestUprightGoingOnClockwise() {
        assertEquals(90f, uprightAfter(10f), 0f)
        assertEquals(90f, uprightAfter(90f), 0f)
        assertEquals(360f, uprightAfter(300f), 0f)
        assertEquals(0f, uprightAfter(0f), 0f)
        // A turn in about fourteen seconds.
        assertEquals(14f, 360f / SPIN_DEGREES_PER_SECOND, 0.01f)
    }

    @Test
    fun seekButtonsAreRoundedSquaresAndTheTogglesPillAtTheirOuterSide() {
        val previous = materialYouCorners(MaterialYouControl.PREVIOUS)
        assertEquals(setOf(28), setOf(previous.topStart, previous.topEnd, previous.bottomEnd, previous.bottomStart))
        assertEquals(previous, materialYouCorners(MaterialYouControl.NEXT))
        val shuffle = materialYouCorners(MaterialYouControl.SHUFFLE)
        assertEquals(50, shuffle.topStart)
        assertEquals(50, shuffle.bottomStart)
        assertEquals(28, shuffle.topEnd)
        val repeat = materialYouCorners(MaterialYouControl.REPEAT)
        assertEquals(50, repeat.topEnd)
        assertEquals(50, repeat.bottomEnd)
        assertEquals(28, repeat.topStart)
    }

    @Test
    fun materialYouIsLaidOutAsTheYtMusicLayout() {
        assertTrue(PlayerLayout.MATERIAL_YOU.ytBased)
        assertTrue(PlayerLayout.YT_MUSIC.ytBased)
        assertFalse(PlayerLayout.APPLE_MUSIC.ytBased)
    }

    @Test
    fun inkIsColourFlippedAndAlwaysReadable() {
        val fills = listOf(
            Color(0xFFC5CAF3), Color(0xFFFFD8B0), Color(0xFFFFF59D), Color(0xFFB2F5EA), // bright
            Color(0xFF8A9BE8), Color(0xFFE07A5F), Color(0xFF4CAF50), Color(0xFF9E9E9E), // mid
            Color(0xFF1A237E), Color(0xFF3E2723), Color(0xFF263238), Color(0xFF101010), // dark
        )
        fills.forEach { fill ->
            val ink = tonalInk(fill)
            assertTrue("ink on $fill: ${inkContrast(ink, fill)}", inkContrast(ink, fill) >= MIN_INK_CONTRAST)
        }
        // A bright lavender, as the Pause button: a dark ink of its own hue, not white.
        val lavender = Color(0xFFC5CAF3)
        val ink = tonalInk(lavender)
        assertTrue(ink.red + ink.green + ink.blue < 1f)
        assertTrue(ink.blue > ink.red)
        // A dark fill gets a light ink.
        val onDark = tonalInk(Color(0xFF1A237E))
        assertTrue(onDark.red + onDark.green + onDark.blue > 2f)
    }

    @Test
    fun theButtonsMoveOutAsThePlayButtonGrowsAndNeverOverlap() {
        assertTrue(playButtonSizeDp(1f) > playButtonSizeDp(0f))
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { morph ->
            val spans = controlRowSpans(morph)
            spans.zipWithNext().forEach { (a, b) -> assertTrue("overlap at $morph", a.endInclusive <= b.start) }
            // Every button is at least 48 dp to tap.
            spans.forEach { assertTrue(it.endInclusive - it.start >= 48f) }
        }
        // Playing, previous and next stand further out than paused.
        assertTrue(controlRowSpans(1f)[1].start < controlRowSpans(0f)[1].start)
        assertTrue(controlRowSpans(1f)[3].endInclusive > controlRowSpans(0f)[3].endInclusive)
    }

    @Test
    fun theGapsBetweenTheDrawnButtonsAreAllEqualPausedAndPlaying() {
        // The paused squircle fills its own box (its flat sides touch the box's
        // edges), so a gap between boxes is the gap between the drawn shapes.
        assertEquals(1f, squircleRadius(0f), 0.0001f)
        listOf(0f, 1f).forEach { morph ->
            val gaps = controlRowSpans(morph).zipWithNext { a, b -> b.start - a.endInclusive }
            gaps.forEach { assertEquals(gaps.first(), it, 0.001f) }
        }
    }

    private fun saturation(c: Color): Float {
        val mx = maxOf(c.red, c.green, c.blue)
        val mn = minOf(c.red, c.green, c.blue)
        val l = (mx + mn) / 2f
        return if (mx == mn) 0f else (mx - mn) / (1f - kotlin.math.abs(2f * l - 1f))
    }

    private val accents = listOf(
        Color(0xFFE8C46A), Color(0xFFC5CAF3), Color(0xFF7FA8FF), Color(0xFFFF7FAA),
        Color(0xFF2E5BFF), Color(0xFF3E2723), Color(0xFF8CE6A0),
    )

    @Test
    fun theQueueIsTheControlsOwnAccentWithFlippedWords() {
        for (dark in listOf(true, false)) accents.forEach { accent ->
            // The queue, open or closed, has the controls' own fill.
            assertEquals(materialYouFill(accent, dark), materialYouTabFill(accent, dark))
            assertEquals(materialYouTabFill(accent, dark), materialYouTabFill(accent.copy(alpha = 0.6f), dark))
            val fill = materialYouTabFill(accent, dark)
            assertTrue("words on $accent ($dark)", inkContrast(tonalInk(fill), fill) >= MIN_INK_CONTRAST)
            // A chip on it stands apart, and its own words still read.
            val chip = materialYouChipOnQueue(accent, dark)
            assertTrue("chip edge on $accent ($dark)", inkContrast(chip, fill) > 1.1f)
            assertTrue("chip words on $accent ($dark)", inkContrast(tonalInk(chip), chip) >= MIN_INK_CONTRAST)
        }
    }

    @Test
    fun theOpenQueuesTopIsADarkerToneWithItsOwnWords() {
        for (dark in listOf(true, false)) songColours.forEach { accent ->
            val body = materialYouTabFill(accent, dark)
            val top = materialYouQueueHeaderFill(body)
            assertTrue("step on $accent ($dark): ${inkContrast(top, body)}", inkContrast(top, body) >= MIN_HEADER_STEP)
            assertTrue("words on top for $accent ($dark)", inkContrast(tonalInk(top), top) >= MIN_INK_CONTRAST)
            // Darker, but for a queue already next to black.
            if (body.luminance() > 0.01f) assertTrue("darker for $accent ($dark)", top.luminance() < body.luminance())
        }
    }

    @Test
    fun thePlayingRowIsLighterAndItsWordsRead() {
        for (dark in listOf(true, false)) songColours.forEach { accent ->
            val body = materialYouTabFill(accent, dark)
            val ink = tonalInk(body)
            val sub = secondAccentSubtext(body, emptyList())
            val row = materialYouPlayingFill(body, ink)
            assertTrue("seen on $accent ($dark): ${inkContrast(row, body)}", inkContrast(row, body) >= MIN_PLAYING_STEP)
            assertTrue("words on $accent ($dark)", inkContrast(tonalInk(row), row) >= MIN_INK_CONTRAST)
            // Words of the same kind as the queue's, dark or light.
            assertEquals("same words on $accent ($dark)", ink.luminance() > body.luminance(), tonalInk(row).luminance() > row.luminance())
            val lighter = row.luminance() > body.luminance()
            val rowSub = materialYouPlayingSubtext(sub, row)
            assertTrue("second lines on $accent ($dark)", inkContrast(rowSub, row) >= MIN_INK_CONTRAST)
            // Lighter in both schemes, no longer darkened (but for a queue all but white).
            if (body.luminance() < 0.85f) assertTrue("lighter on $accent ($dark)", lighter)
        }
    }

    @Test
    fun theDarkSquiggleIsTheControlsOwnFills() {
        songColours.forEach { accent ->
            val second = squiggleSecondary(accent, emptyList())
            val squiggle = com.sudhanshu.musicpaglu.ui.player.materialYouDarkSquiggle(accent, second)
            val primary = materialYouFill(accent, dark = true)
            val play = materialYouSecondFill(primary, second, dark = true)
            val ground = materialYouGround(primary)
            // The controls' colours, or lightened only as far as the ground needs.
            assertTrue("wave on $accent", inkContrast(squiggle.played, ground) >= MIN_FILL_STEP)
            assertTrue("playhead on $accent", inkContrast(squiggle.scrubber, ground) >= MIN_FILL_STEP)
            if (inkContrast(play, ground) >= MIN_FILL_STEP) assertEquals(play, squiggle.played)
            if (inkContrast(primary, ground) >= MIN_FILL_STEP) assertEquals(primary, squiggle.scrubber)
            // The playhead far darker than the bright accents of before; the
            // wave, lifted where it must be, a colour of its own beside it.
            assertTrue("dark playhead on $accent", squiggle.scrubber.luminance() < 0.3f)
            assertTrue("wave apart on $accent", com.sudhanshu.musicpaglu.ui.player.fillsStandApart(play, primary))
        }
    }

    @Test
    fun theCommentsFollowTheAccentAndRead() {
        for (dark in listOf(true, false)) songColours.forEach { accent ->
            val fill = materialYouFill(accent, dark)
            val sub = secondAccentSubtext(fill, emptyList())
            val mark = readableOn(squiggleSecondary(fill, emptyList()), fill, MIN_MARK_CONTRAST)
            val colors = com.sudhanshu.musicpaglu.ui.player.materialYouCommentsColors(fill, sub, mark)
            assertTrue("words on $accent ($dark)", inkContrast(colors.ink, fill) >= MIN_INK_CONTRAST)
            assertTrue("names on $accent ($dark)", inkContrast(colors.subOr(1f), fill) >= MIN_INK_CONTRAST)
            assertTrue("button on $accent ($dark)", inkContrast(colors.onButton, colors.button) >= MIN_INK_CONTRAST)
        }
    }

    @Test
    fun theLightSchemeIsTheBrightAccentAsBefore() {
        accents.forEach { accent ->
            assertEquals(accent.copy(alpha = 1f), materialYouFill(accent, dark = false))
            val primary = materialYouFill(accent, dark = false)
            val second = squiggleSecondary(accent, emptyList())
            // The secondary itself, unless it is too near the accent to tell apart.
            val play = materialYouSecondFill(primary, second, dark = false)
            if (com.sudhanshu.musicpaglu.ui.player.fillsStandApart(second, primary)) assertEquals(second, play)
            else assertTrue("light play apart on $accent", com.sudhanshu.musicpaglu.ui.player.fillsStandApart(play, primary))
            // The Color ground is the Color style's own, as before.
            assertEquals(playerColorBackground(accent), controlsGround(accent, materialYou = true, dark = false))
        }
    }

    @Test
    fun matchAppFollowsTheAppAndDarkAndLightStand() {
        assertTrue(materialYouSchemeIsDark(MaterialYouScheme.MATCH_APP, appDark = true))
        assertFalse(materialYouSchemeIsDark(MaterialYouScheme.MATCH_APP, appDark = false))
        listOf(true, false).forEach { app ->
            assertTrue(materialYouSchemeIsDark(MaterialYouScheme.DARK, app))
            assertFalse(materialYouSchemeIsDark(MaterialYouScheme.LIGHT, app))
        }
        assertEquals(MaterialYouScheme.MATCH_APP, MaterialYouScheme.entries.first())
    }

    /** Song colours from very bright to very dark, and a grey. */
    private val songColours = listOf(
        Color(0xFFFFF59D), Color(0xFFFFFFF0), Color(0xFFE8C46A), Color(0xFF7FA8FF),
        Color(0xFF8CE6A0), Color(0xFF2E5BFF), Color(0xFF0A0A2A), Color(0xFF101010), Color(0xFF9E9E9E),
    )

    @Test
    fun theSchemeIsDarkFillsWithLightWords() {
        songColours.forEach { accent ->
            val fill = materialYouFill(accent, dark = true)
            val ink = tonalInk(fill)
            assertTrue("light words on $accent", ink.luminance() > fill.luminance())
            assertTrue("words read on $accent: ${inkContrast(ink, fill)}", inkContrast(ink, fill) >= MIN_INK_CONTRAST)
            // Dark, but still clearly the song's colour.
            assertTrue("dark for $accent", fill.luminance() < 0.15f)
            if (saturation(accent) > 0.2f) assertTrue("coloured for $accent", saturation(fill) >= 0.45f)
        }
        // Clearly darker than the bright fill of before.
        accents.filter { it.luminance() > 0.2f }.forEach { accent ->
            assertTrue("darker than before for $accent", inkContrast(materialYouFill(accent, dark = true), accent) >= 2f)
        }
    }

    @Test
    fun thePlayButtonStandsApartFromTheOtherButtons() {
        songColours.forEach { accent ->
            val primary = materialYouFill(accent, dark = true)
            listOf(accent, squiggleSecondary(accent, emptyList()), Color(0xFFFF7FAA)).forEach { second ->
                val fill = materialYouSecondFill(primary, second, dark = true)
                assertTrue("step on $accent / $second: ${inkContrast(fill, primary)}", inkContrast(fill, primary) >= MIN_FILL_STEP)
                assertTrue("play glyph on $accent / $second", inkContrast(tonalInk(fill), fill) >= MIN_INK_CONTRAST)
            }
        }
    }

    @Test
    fun theColorGroundStandsApartFromTheDarkControls() {
        songColours.forEach { accent ->
            val fill = materialYouFill(accent, dark = true)
            val ground = materialYouGround(fill)
            assertTrue("ground on $accent: ${inkContrast(ground, fill)}", inkContrast(ground, fill) >= MIN_FILL_STEP)
            assertEquals(ground, controlsGround(accent, materialYou = true, dark = true))
            // Other layouts keep their own ground.
            assertEquals(playerColorBackground(accent), controlsGround(accent, materialYou = false, dark = true))
        }
    }

    @Test
    fun queueSubtextIsTheSecondAccentAndReads() {
        val covers = listOf(emptyList(), listOf(Color(0xFF2E5BFF), Color(0xFFFF7FAA)), listOf(Color(0xFF8CE6A0)))
        (accents + accents.map { materialYouFill(it, dark = true) }).forEach { fill ->
            covers.forEach { swatches ->
                val sub = secondAccentSubtext(fill, swatches)
                assertTrue("subtext on $fill: ${inkContrast(sub, fill)}", inkContrast(sub, fill) >= MIN_INK_CONTRAST)
                // The second accent's hue, moved only in lightness.
                val second = squiggleSecondary(fill, swatches)
                if (saturation(sub) > 0.1f) assertEquals(hue(second), hue(sub), 2f)
            }
        }
    }

    private fun hue(c: Color): Float {
        val mx = maxOf(c.red, c.green, c.blue)
        val mn = minOf(c.red, c.green, c.blue)
        val d = mx - mn
        if (d == 0f) return 0f
        val h = when (mx) {
            c.red -> 60f * (((c.green - c.blue) / d) % 6f)
            c.green -> 60f * ((c.blue - c.red) / d + 2f)
            else -> 60f * ((c.red - c.green) / d + 4f)
        }
        return (h + 360f) % 360f
    }

    @Test
    fun subtextIsAShadeOfTheAccentThatReads() {
        accents.forEach { fill ->
            val sub = accentSubtext(fill)
            assertTrue("subtext on $fill: ${inkContrast(sub, fill)}", inkContrast(sub, fill) >= MIN_INK_CONTRAST)
            // A shade of the accent, not a grey.
            if (saturation(fill) > 0.2f) assertTrue("coloured on $fill", saturation(sub) > 0.3f)
        }
    }

    @Test
    fun marksAreMovedUntilTheyStandOutFromTheMenu() {
        val fill = Color(0xFFE8C46A)
        val pale = Color(0xFFF2C6DA)
        val mark = readableOn(pale, fill, MIN_MARK_CONTRAST)
        assertTrue(inkContrast(mark, fill) >= MIN_MARK_CONTRAST)
        // Already far enough apart: left as it is.
        val dark = Color(0xFF2A1640)
        assertEquals(dark, readableOn(dark, fill, MIN_MARK_CONTRAST))
    }
}
