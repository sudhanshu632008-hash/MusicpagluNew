package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.sharedui.resources.*
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import dev.chrisbanes.haze.HazeState
import java.util.Locale
import kotlin.math.roundToInt

private val ControlShape = RoundedCornerShape(16.dp)
private const val StepMs = 100

/**
 * A player drawer for shifting all synced lyrics against the playback clock.
 *
 * Put up in [PlayerDrawer], as the player's other drawers are, so it is made of
 * the app style's material (Glass, Frost or Solid) rather than a grey slab of
 * its own, and a predictive back swipe shrinks it before it goes.
 */
@Composable
internal fun LyricsOffsetSheet(
    hazeState: HazeState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The Material You player: solid in its menu's accent (see [playerDrawerLook]).
    val look = playerDrawerLook()

    PlayerDrawer(
        hazeState = hazeState,
        title = stringResource(Res.string.lyrics_offset),
        onDismiss = onDismiss,
        modifier = modifier,
        titleGap = 0.dp,
        handlesBack = true,
        glassTint = if (look.fill != null) null else PlayerDrawerDefaults.GlassTint,
        surfaceColor = look.fill ?: PlayerDrawerDefaults.Surface,
        contentColor = look.colors.ink,
        solid = look.fill != null,
    ) {
        if (look.fill != null) LyricsOffsetBody(look.colors.ink, look.colors) else LyricsOffsetBody(Color.White)
    }
}


/**
 * The lyrics offset's description, value, slider and reset: the body of the
 * player drawer, and the song menu's page of the same name. [contentColor] is
 * the ink they are drawn in.
 */
@Composable
fun LyricsOffsetBody(contentColor: Color) = LyricsOffsetBody(contentColor, null)

/** [LyricsOffsetBody] in a drawer's own [colors] (the Material You player's accent); null for [contentColor] alone. */
@Composable
internal fun LyricsOffsetBody(contentColor: Color, colors: DrawerColors?) {
    val offsetMs by PlayerSettings.lyricsOffsetMs.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    Column(Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.lyrics_offset_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors?.sub ?: contentColor.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, top = 3.dp, bottom = 14.dp),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ControlShape)
                        .background(colors?.row ?: contentColor.copy(alpha = 0.05f))
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = formatOffset(offsetMs),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = contentColor,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OffsetButton(
                            contentColor = contentColor,
                            label = "−",
                            contentDescription = stringResource(Res.string.decrease_lyrics_offset),
                            enabled = offsetMs > MIN_LYRICS_OFFSET_MS,
                        ) {
                            haptics.play(Haptic.Select)
                            PlayerSettings.setLyricsOffsetMs(offsetMs - StepMs)
                        }
                        ThinSlider(
                            value = offsetToFraction(offsetMs),
                            onValueChange = { PlayerSettings.setLyricsOffsetMs(fractionToOffset(it)) },
                            idleHeight = 6.dp,
                            activeHeight = 10.dp,
                            activeColor = colors?.sliderActive ?: Color.White.copy(alpha = 0.92f),
                            inactiveColor = colors?.sliderInactive ?: Color.White.copy(alpha = 0.26f),
                            modifier = Modifier.weight(1f),
                        )
                        OffsetButton(
                            contentColor = contentColor,
                            label = "+",
                            contentDescription = stringResource(Res.string.increase_lyrics_offset),
                            enabled = offsetMs < MAX_LYRICS_OFFSET_MS,
                        ) {
                            haptics.play(Haptic.Select)
                            PlayerSettings.setLyricsOffsetMs(offsetMs + StepMs)
                        }
                    }
                }

                Text(
                    text = stringResource(Res.string.lyrics_offset_reset),
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor.copy(alpha = if (offsetMs == 0) 0.35f else 0.8f),
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .clip(CircleShape)
                        .clickable(enabled = offsetMs != 0) {
                            haptics.play(Haptic.Tap)
                            PlayerSettings.setLyricsOffsetMs(0)
                        }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                )
    }
}

@Composable
private fun OffsetButton(
    contentColor: Color,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { this.contentDescription = contentDescription },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = contentColor.copy(alpha = if (enabled) 0.85f else 0.25f),
        )
    }
}

private fun offsetToFraction(offsetMs: Int): Float =
    (offsetMs - MIN_LYRICS_OFFSET_MS).toFloat() /
        (MAX_LYRICS_OFFSET_MS - MIN_LYRICS_OFFSET_MS)

private fun fractionToOffset(fraction: Float): Int {
    val raw = MIN_LYRICS_OFFSET_MS +
        fraction.coerceIn(0f, 1f) *
        (MAX_LYRICS_OFFSET_MS - MIN_LYRICS_OFFSET_MS)
    return (raw / StepMs).roundToInt() * StepMs
}

private fun formatOffset(offsetMs: Int): String = String.format(
    Locale.getDefault(),
    "%+.1f s",
    offsetMs / 1_000f,
)
