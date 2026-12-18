package com.sudhanshu.musicpaglu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.AlloFontSettings
import com.sudhanshu.musicpaglu.data.settings.AppFont
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.ui.theme.appTypography
import kotlin.math.roundToInt

/**
 * Where Allo is tuned: sliders for its weight, roundness and optical size,
 * over three sample pages of the app (home, an album, the player) set in the
 * face as it is being tuned. Nothing is kept until Save; Revert goes back to
 * what was saved and Defaults to Allo's own.
 *
 * The eye fades the sliders away so the pages behind can be seen whole.
 */
@Composable
fun FontCustomizerScreen(onClose: () -> Unit) {
    val saved by CustomizationSettings.alloFont.collectAsState()
    var weight by rememberSaveable { mutableIntStateOf(saved.weight) }
    var roundness by rememberSaveable { mutableIntStateOf(saved.roundness) }
    var opticalSize by rememberSaveable { mutableIntStateOf(saved.opticalSize) }
    var slidersShown by rememberSaveable { mutableStateOf(true) }
    val draft = AlloFontSettings(weight, roundness, opticalSize)
    // The pages are set in the draft; the sliders and buttons stay in the app's own face.
    val previewTypography = remember(draft) { appTypography(AppFont.ALLO, draft) }
    val pager = rememberPagerState { 3 }
    BackHandler(onBack = onClose)

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = previewTypography,
            shapes = MaterialTheme.shapes,
        ) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = 64.dp, start = 20.dp, end = 20.dp),
                ) {
                    when (page) {
                        0 -> HomeSample()
                        1 -> AlbumSample()
                        else -> PlayerSample()
                    }
                }
            }
        }

        // Back, the title, and the eye.
        Row(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background.copy(alpha = 0f)),
                    ),
                )
                .statusBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), onClose)
            Text(
                text = stringResource(R.string.customize_font),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            )
            RoundButton(
                icon = if (slidersShown) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                description = stringResource(if (slidersShown) R.string.font_hide_sliders else R.string.font_show_sliders),
                onClick = { slidersShown = !slidersShown },
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        ) {
            PageDots(count = 3, selected = pager.currentPage)
            AnimatedVisibility(visible = slidersShown, enter = fadeIn(), exit = fadeOut()) {
                Column(
                    Modifier
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f))
                        .padding(bottom = 8.dp),
                ) {
                    SliderRow(
                        icon = Icons.Rounded.FormatBold,
                        title = stringResource(R.string.font_weight),
                        value = if (weight > 0) "+$weight" else "$weight",
                        sliderValue = weight.toFloat(),
                        onSliderValue = { weight = ((it / 50f).roundToInt() * 50) },
                        valueRange = AlloFontSettings.MIN_WEIGHT.toFloat()..AlloFontSettings.MAX_WEIGHT.toFloat(),
                        steps = 11,
                    )
                    SliderRow(
                        icon = Icons.Rounded.RoundedCorner,
                        title = stringResource(R.string.font_roundness),
                        value = "$roundness",
                        sliderValue = roundness.toFloat(),
                        onSliderValue = { roundness = it.roundToInt() },
                        valueRange = 0f..100f,
                        steps = 19,
                    )
                    SliderRow(
                        icon = Icons.Rounded.FormatSize,
                        title = stringResource(R.string.font_optical_size),
                        value = "$opticalSize",
                        sliderValue = opticalSize.toFloat(),
                        onSliderValue = { opticalSize = it.roundToInt() },
                        valueRange = 9f..32f,
                        steps = 22,
                    )
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val atDefaults = draft == AlloFontSettings.DEFAULT
                val unchanged = draft == saved
                OutlinedButton(
                    onClick = {
                        weight = AlloFontSettings.DEFAULT_WEIGHT
                        roundness = AlloFontSettings.DEFAULT_ROUNDNESS
                        opticalSize = AlloFontSettings.DEFAULT_OPTICAL_SIZE
                    },
                    enabled = !atDefaults,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.font_defaults), maxLines = 1) }
                OutlinedButton(
                    onClick = {
                        weight = saved.weight
                        roundness = saved.roundness
                        opticalSize = saved.opticalSize
                    },
                    enabled = !unchanged,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.font_revert), maxLines = 1) }
                Button(
                    onClick = {
                        CustomizationSettings.setAlloFont(draft)
                        onClose()
                    },
                    enabled = !unchanged,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.save), maxLines = 1) }
            }
        }
    }
}

@Composable
private fun RoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PageDots(count: Int, selected: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.onBackground.copy(alpha = if (index == selected) 0.9f else 0.25f),
                    ),
            )
        }
    }
}

/** A stand-in for a cover: a soft gradient of one hue. */
@Composable
private fun SampleArt(hue: Float, modifier: Modifier = Modifier, corner: Int = 10) {
    Box(
        modifier
            .clip(RoundedCornerShape(corner.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color.hsv(hue, 0.55f, 0.9f), Color.hsv((hue + 40f) % 360f, 0.7f, 0.55f)),
                ),
            ),
    )
}

@Composable
private fun SampleRow(hue: Float, number: Int? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (number != null) {
            Text(
                "$number",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(28.dp),
            )
        } else {
            SampleArt(hue, Modifier.size(48.dp), corner = 8)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.font_sample_song),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
            )
            Text(
                stringResource(R.string.font_sample_artist),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Icon(Icons.Rounded.MoreHoriz, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HomeSample() {
    Text(
        stringResource(R.string.home),
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(18.dp))
    Text(
        stringResource(R.string.albums),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(8f, 200f, 300f).forEach { hue ->
            Column(Modifier.weight(1f)) {
                SampleArt(hue, Modifier.fillMaxWidth().aspectRatio(1f))
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.font_sample_album),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
                Text(
                    stringResource(R.string.font_sample_artist),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
    Spacer(Modifier.height(20.dp))
    Text(
        stringResource(R.string.songs),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(4.dp))
    listOf(30f, 120f, 260f, 340f).forEach { SampleRow(it) }
}

@Composable
private fun AlbumSample() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        SampleArt(210f, Modifier.fillMaxWidth(0.62f).aspectRatio(1f), corner = 14)
    }
    Spacer(Modifier.height(14.dp))
    Text(
        stringResource(R.string.font_sample_album),
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        stringResource(R.string.font_sample_artist),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(14.dp))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SampleCircle(Icons.Rounded.Shuffle, 44)
        Spacer(Modifier.width(14.dp))
        SampleCircle(Icons.Rounded.PlayArrow, 54, filled = true)
        Spacer(Modifier.width(14.dp))
        SampleCircle(Icons.Rounded.Add, 44)
    }
    Spacer(Modifier.height(10.dp))
    (1..5).forEach { SampleRow(0f, number = it) }
}

@Composable
private fun SampleCircle(icon: androidx.compose.ui.graphics.vector.ImageVector, size: Int, filled: Boolean = false) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(
                if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            null,
            tint = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size((size * 0.5f).dp),
        )
    }
}

@Composable
private fun PlayerSample() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        SampleArt(330f, Modifier.fillMaxWidth(0.82f).aspectRatio(1f), corner = 18)
    }
    Spacer(Modifier.height(18.dp))
    Text(
        stringResource(R.string.font_sample_song),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
    )
    Text(
        stringResource(R.string.font_sample_artist),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
    Spacer(Modifier.height(16.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.outline),
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.38f)
                .height(4.dp)
                .background(MaterialTheme.colorScheme.onBackground),
        )
    }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("1:24", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("-2:17", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.SkipPrevious, null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(40.dp))
        Icon(Icons.Rounded.Pause, null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(56.dp))
        Icon(Icons.Rounded.SkipNext, null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(40.dp))
    }
    Spacer(Modifier.height(14.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(R.string.queue, R.string.now_playing, R.string.library).forEach { label ->
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    stringResource(label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
            }
        }
    }
}
