package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.luminance
import com.sudhanshu.musicpaglu.ui.components.frostedGlassFill
import com.sudhanshu.musicpaglu.ui.components.frostedTrackTint
import com.sudhanshu.musicpaglu.ui.components.rememberFrostedGlassDensity
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.ProgressBarStyle
import com.sudhanshu.musicpaglu.ui.player.ThinSlider
import com.sudhanshu.musicpaglu.ui.player.WaveAccents

/**
 * The player's seek bar styles side by side, each a live preview of the real bar on a small
 * card, laid out like the app icon picker. Tapping a card picks that style. The card is the
 * see-through film the switches and selectors of Settings are made of, and the bar on it is
 * in the theme's ink: it was a solid dark card, the one opaque thing on the page.
 */
@Composable
internal fun ProgressBarStylePicker(
    selected: ProgressBarStyle,
    onSelect: (ProgressBarStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // Every preview in the playing song's accent, as the real bar wears it,
    // moving with it when the song changes; the app's accent with nothing playing.
    val accents = com.sudhanshu.musicpaglu.ui.player.rememberWaveAccents(null)
    val song = com.sudhanshu.musicpaglu.ui.player.SongPalette.shown
    val primary = song?.primary ?: accents.accent
    val squiggle = remember(primary, song?.secondary) {
        com.sudhanshu.musicpaglu.ui.player.SquiggleColors(
            played = song?.secondary ?: com.sudhanshu.musicpaglu.ui.player.squiggleSecondary(primary, emptyList()),
            scrubber = primary,
        )
    }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassDensity = rememberFrostedGlassDensity()
    val ink = MaterialTheme.colorScheme.onSurface
    val cardShape = RoundedCornerShape(14.dp)
    // Two to a row: four or more in one row left each preview too narrow to read.
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    ProgressBarStyle.entries.chunked(CARDS_PER_ROW).forEach { rowStyles ->
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rowStyles.forEach { style ->
            val isSelected = style == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { if (!isSelected) onSelect(style) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .frostedGlassFill(
                            frostedTrackTint(dark, glassDensity),
                            cardShape,
                            dark,
                            solid = com.sudhanshu.musicpaglu.ui.components.appStyle() ==
                                com.sudhanshu.musicpaglu.data.settings.AppStyle.SOLID,
                        )
                        .then(
                            if (isSelected) {
                                Modifier.border(2.dp, MaterialTheme.colorScheme.primary, cardShape)
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ThinSlider(
                        value = PREVIEW_PROGRESS,
                        onValueChange = {},
                        // The plain styles in the accent too, so every card shows the song's colour.
                        activeColor = accents.accent,
                        inactiveColor = ink.copy(alpha = 0.26f),
                        markerColor = accents.accent.copy(alpha = 0.6f),
                        waves = accents.takeIf { style == ProgressBarStyle.WAVE },
                        glow = accents.takeIf { style == ProgressBarStyle.GLOW },
                        squiggle = squiggle.takeIf { style == ProgressBarStyle.SQUIGGLE },
                        wavesPlaying = true,
                        animateWaves = !reduceAnimation,
                    )
                    // Over the bar, so a tap picks the style instead of scrubbing the preview.
                    Box(
                        Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { if (!isSelected) onSelect(style) },
                    )
                }
                Text(
                    text = stringResource(
                        when (style) {
                            ProgressBarStyle.GLOW -> R.string.progress_bar_glow
                            ProgressBarStyle.WAVE -> R.string.progress_bar_wave
                            ProgressBarStyle.PLAIN -> R.string.progress_bar_plain
                            ProgressBarStyle.SQUIGGLE -> R.string.progress_bar_squiggle
                        },
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
    }
    }
}

private const val PREVIEW_PROGRESS = 0.62f
private const val CARDS_PER_ROW = 2
