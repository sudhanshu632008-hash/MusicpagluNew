package com.sudhanshu.musicpaglu.playback

import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import com.sudhanshu.musicpaglu.data.settings.AppSettings

/**
 * [speed] as the player's rate, its pitch as the Play button's hold control
 * says: kept (1.0) normally, or, with the pitch shift on, moved with the
 * listener's own speed, as a record played fast or slow. A crossfade's
 * beatmatch stretch on top of that speed changes the tempo alone.
 */
fun Player.setDialSpeed(speed: Float) {
    playbackParameters = PlaybackParameters(speed, dialPitch(AppSettings.playbackPitchShift.value, AppSettings.playbackSpeed.value))
}

/** The pitch for the listener's [speed], shifted with it or kept. Pure, for the tests. */
fun dialPitch(pitchShift: Boolean, speed: Float): Float = if (pitchShift) speed.coerceIn(0.1f, 8f) else 1f
