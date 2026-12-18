package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import com.sudhanshu.musicpaglu.data.model.Song

/**
 * Fallback song shown in the real MiniPlayer and Now Playing screen during onboarding
 * when the listener has not played a track yet (fresh first launch). Never starts
 * audio playback or writes to listening history/stats.
 */
val ONBOARDING_DEMO_SONG = Song(
    videoId = "lYBUbBu4W08",
    title = "Never Gonna Give You Up",
    artist = "Rick Astley",
    thumbnailUrl = "https://i.ytimg.com/vi/lYBUbBu4W08/hqdefault.jpg",
    durationText = "3:33",
    albumName = "Whenever You Need Somebody",
)

/**
 * Live choreography cues shared between the `app` module's `OnboardingHost` and
 * `sharedUi` components (`MixesDialPager`, `PlayFxButton`, and `MainActivity`).
 *
 * Kept in `sharedUi` alongside [HomeReset] and [HomeJump] so both modules can
 * coordinate real UI animations without circular dependencies.
 */
object OnboardingCue {
    /** True while any step of the onboarding tour is currently on screen. */
    var active by mutableStateOf(false)

    /**
     * A tour started to be looked at rather than for real (a debug build's
     * "onboarding_preview"): nothing it does is saved. Its theme picks are only
     * drawn, and finishing it does not mark the tour as seen.
     */
    var preview by mutableStateOf(false)

    /** Bumped to start the tour now, as a preview; see [preview]. */
    var previewRequests by androidx.compose.runtime.mutableIntStateOf(0)

    /**
     * When true, [MixesDialPager] plays a gentle repeating peek animation toward
     * the Mixes Dial page (swiping right from the Speed Dial) and settles back
     * once cleared.
     */
    var nudgeMixesDial by mutableStateOf(false)

    /**
     * When true and no real track is loaded (`player.song == null`), the app
     * populates the real MiniPlayer and Now Playing sheet with [ONBOARDING_DEMO_SONG]
     * so Quick Themes and Step 6's player gestures can demonstrate live controls.
     */
    var demoSongActive by mutableStateOf(false)

    /** Live horizontal translation (px) applied to the MiniPlayer during Step 6's swipe demo. */
    var miniPlayerNudgeX by mutableFloatStateOf(0f)

    /** Live vertical translation (px) applied to the MiniPlayer during Step 6's expand demo. */
    var miniPlayerNudgeY by mutableFloatStateOf(0f)

    /** Screen-root bounds of the Dial pager area, reported by [MixesDialPager]. */
    var dialGridBounds by mutableStateOf<Rect?>(null)

    /** Screen bounds of the full player's Play button, reported by `PlayFxButton`. */
    var playButtonBounds by mutableStateOf<Rect?>(null)

    /** Returns [ONBOARDING_DEMO_SONG] while [demoSongActive] is armed, otherwise null. */
    fun demoSongOrNull(): Song? = if (demoSongActive) ONBOARDING_DEMO_SONG else null

    /** Resets every live choreography cue cleanly when onboarding finishes or is skipped. */
    fun reset() {
        active = false
        nudgeMixesDial = false
        demoSongActive = false
        miniPlayerNudgeX = 0f
        miniPlayerNudgeY = 0f
    }
}
