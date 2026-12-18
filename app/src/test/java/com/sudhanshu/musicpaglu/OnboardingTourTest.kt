package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.OnboardingStep
import com.sudhanshu.musicpaglu.ui.components.confettiFrameAt
import com.sudhanshu.musicpaglu.ui.components.generateConfettiParticles
import com.sudhanshu.musicpaglu.ui.screens.ONBOARDING_DEMO_SONG
import com.sudhanshu.musicpaglu.ui.screens.OnboardingCue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for the 8-step onboarding sequence, Rick Astley fallback
 * track, shared live-choreography cue reset, and Step 7 confetti physics.
 */
class OnboardingTourTest {

    @Test
    fun onboardingHasEightStepsInExactOrder() {
        assertEquals(8, OnboardingStep.totalSteps)
        val expected = listOf(
            OnboardingStep.SIGN_IN,     // 0
            OnboardingStep.QUICK_THEME, // 1
            OnboardingStep.DIAL,        // 2
            OnboardingStep.DIAL_MENU,   // 3
            OnboardingStep.FOR_YOU,     // 4
            OnboardingStep.NAV_BAR,     // 5
            OnboardingStep.PLAYER,      // 6
            OnboardingStep.COMPLETE,    // 7
        )
        assertEquals(expected, OnboardingStep.entries)
        expected.forEachIndexed { index, step ->
            assertEquals(index, step.stepIndex)
        }
    }

    @Test
    fun stepNavigationForwardAndBackward() {
        assertNull(OnboardingStep.SIGN_IN.previous())
        assertFalse(OnboardingStep.SIGN_IN.canGoBack)
        assertEquals(OnboardingStep.QUICK_THEME, OnboardingStep.SIGN_IN.next())

        assertTrue(OnboardingStep.QUICK_THEME.canGoBack)
        assertEquals(OnboardingStep.SIGN_IN, OnboardingStep.QUICK_THEME.previous())

        assertNull(OnboardingStep.COMPLETE.next())
        assertEquals(OnboardingStep.PLAYER, OnboardingStep.COMPLETE.previous())
    }

    @Test
    fun defaultDemoSongIsRickAstleyNeverGonnaGiveYouUp() {
        assertEquals("lYBUbBu4W08", ONBOARDING_DEMO_SONG.videoId)
        assertEquals("Never Gonna Give You Up", ONBOARDING_DEMO_SONG.title)
        assertEquals("Rick Astley", ONBOARDING_DEMO_SONG.artist)
        assertTrue(ONBOARDING_DEMO_SONG.thumbnailUrl?.startsWith("https://") == true)
    }

    @Test
    fun onboardingCueResetClearsAllLiveChoreographyFlags() {
        OnboardingCue.active = true
        OnboardingCue.nudgeMixesDial = true
        OnboardingCue.demoSongActive = true
        OnboardingCue.miniPlayerNudgeX = 42f
        OnboardingCue.miniPlayerNudgeY = -20f
        assertEquals(ONBOARDING_DEMO_SONG, OnboardingCue.demoSongOrNull())

        OnboardingCue.reset()

        assertFalse(OnboardingCue.active)
        assertFalse(OnboardingCue.nudgeMixesDial)
        assertFalse(OnboardingCue.demoSongActive)
        assertNull(OnboardingCue.demoSongOrNull())
        assertEquals(0f, OnboardingCue.miniPlayerNudgeX, 0.001f)
        assertEquals(0f, OnboardingCue.miniPlayerNudgeY, 0.001f)
    }

    @Test
    fun confettiBurstsOutwardFromLogoCenterAndFadesCleanly() {
        val particles = generateConfettiParticles(count = 64, seed = 7)
        assertEquals(64, particles.size)

        val originX = 540f
        val originY = 960f

        // Mid-burst: particles have moved away from the Dial logo center and are visible.
        val midFrames = particles.mapNotNull { confettiFrameAt(it, elapsedSec = 0.45f, originX = originX, originY = originY) }
        assertTrue("Expected most particles active mid-burst", midFrames.size > 40)
        val avgDist = midFrames.map { kotlin.math.hypot((it.x - originX).toDouble(), (it.y - originY).toDouble()) }.average()
        assertTrue("Confetti should radiate outward from logo center (avgDist=$avgDist)", avgDist > 40.0)

        // Late-flight: gravity pulls particles downward relative to mid-burst.
        val lateFrames = particles.mapNotNull { confettiFrameAt(it, elapsedSec = 1.6f, originX = originX, originY = originY) }
        assertNotNull(lateFrames.firstOrNull())
        assertTrue(lateFrames.map { it.y }.average() > midFrames.map { it.y }.average())

        // After max lifetime: every particle is gone.
        val afterAll = particles.mapNotNull { confettiFrameAt(it, elapsedSec = 4.0f, originX = originX, originY = originY) }
        assertTrue(afterAll.isEmpty())
    }
}
