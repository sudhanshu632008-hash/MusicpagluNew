package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.player.squiggleSecondary
import com.sudhanshu.musicpaglu.ui.player.tonalInk
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint

/**
 * The Google quick theme's tab bar, as Material 3 lays a navigation bar out:
 * full width and flat along the foot of the screen in the surface colour
 * (no glass, no floating pill), 80 dp tall over the gesture area, every tab
 * an icon over its label, the picked one in a 64 × 32 dp pill of the
 * secondary container colour (a tone of the app's second accent) with its
 * label bold, the rest in the quieter on-surface colour, a ripple under the
 * finger. Search is one of its tabs, as the other tabs are.
 */
@Composable
fun M3NavigationBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Scrolled down (with Animated navigation bar on): the labels shrink and
     * fade away and the bar comes down to its icons; back as the page scrolls up.
     */
    compact: () -> Boolean = { false },
) {
    val scheme = MaterialTheme.colorScheme
    val reduceAnimation by com.sudhanshu.musicpaglu.data.settings.AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val small by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (compact()) 1f else 0f,
        animationSpec = if (reduceAnimation) androidx.compose.animation.core.snap() else tween(M3_SHRINK_MS),
        label = "m3BarSmall",
    )
    val accent = LocalNowPlayingTint.current ?: scheme.primary
    val dark = tonalInk(scheme.surface).let { it.red + it.green + it.blue > 1.5f }
    // The picked tab's pill: a darker cut into the bar, the page's own colour
    // behind the dials on a main tab, a darker tone of the page's colour on a
    // page in its own colours; its glyph colour flipped onto it.
    val pageFill = LocalPageChromeFill.current
    val container = pageFill?.let { androidx.compose.ui.graphics.lerp(it, Color.Black, M3_PILL_DARKER) } ?: scheme.background
    val onContainer = remember(container) { tonalInk(container) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            // Its top corners rounded (Material 3's extra large shape); the
            // foot is square, at the screen's edge.
            .clip(RoundedCornerShape(topStart = M3_BAR_CORNER, topEnd = M3_BAR_CORNER))
            // The same fill as the top bar's buttons and the mood chips; over a
            // page in its own colours, that colour (eased, see [PageChromeTheme]).
            .background(LocalPageChromeFill.current ?: googleSurfaceTone(scheme.background))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(androidx.compose.ui.unit.lerp(M3_BAR_HEIGHT, M3_BAR_HEIGHT_SMALL, small)),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, tab ->
            M3NavItem(
                tab = tab,
                selected = index == selectedIndex,
                indicator = container,
                onIndicator = onContainer,
                onClick = { onTabSelected(index) },
                labelShown = 1f - small,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun M3NavItem(
    tab: BottomTab,
    selected: Boolean,
    indicator: Color,
    onIndicator: Color,
    onClick: () -> Unit,
    /** How much of the label is there, 1 to 0, as the bar shrinks: it fades and closes up. */
    labelShown: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val shown by animateFloatAsState(if (selected) 1f else 0f, tween(M3_INDICATOR_MS), label = "m3Indicator")
    // Eased with the pick alone: the colours themselves follow the theme on
    // the frame it moves (the song's, in the Google theme), so the glyphs turn
    // with the bar under them, not after it.
    val iconTint = androidx.compose.ui.graphics.lerp(quiet, onIndicator, shown)
    val labelTint = androidx.compose.ui.graphics.lerp(quiet, MaterialTheme.colorScheme.onSurface, shown)
    val press = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .navTabClickable(tab, press, indication = null, role = Role.Tab) {
                if (!selected) haptics.play(Haptic.Select)
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = M3_INDICATOR_WIDTH, height = M3_INDICATOR_HEIGHT)
                .clip(RoundedCornerShape(50))
                // The state layer under the finger, inside the pill.
                .indication(press, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            // The pill grows out from the middle as a tab is picked.
            Box(
                Modifier
                    .size(width = M3_INDICATOR_WIDTH, height = M3_INDICATOR_HEIGHT)
                    .graphicsLayer {
                        scaleX = 0.5f + 0.5f * shown
                        alpha = shown
                    }
                    .clip(RoundedCornerShape(50))
                    .background(indicator),
            )
            Icon(tab.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
        }
        if (labelShown > 0f) {
            Spacer(Modifier.height(4.dp * labelShown))
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = labelTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    // Shrinks with its room, so the icons settle in the middle of the smaller bar.
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val h = (placeable.height * labelShown).toInt()
                        layout(placeable.width, h) { placeable.place(0, h - placeable.height) }
                    }
                    .graphicsLayer {
                        alpha = labelShown
                        scaleX = 0.8f + 0.2f * labelShown
                        scaleY = 0.8f + 0.2f * labelShown
                    },
            )
        }
    }
}

/**
 * Material 3's secondary container for the app's [secondary] accent: a deep
 * tone of it on a [dark] bar, a pale one on a light bar, its saturation held
 * so it is plainly that colour.
 */
fun m3SecondaryContainer(secondary: Color, dark: Boolean): Color {
    val r = secondary.red
    val g = secondary.green
    val b = secondary.blue
    val mx = maxOf(r, g, b)
    val mn = minOf(r, g, b)
    val l = (mx + mn) / 2f
    val d = mx - mn
    val s = if (d == 0f) 0f else (d / (1f - kotlin.math.abs(2f * l - 1f))).coerceIn(0f, 1f)
    val h = when {
        d == 0f -> 0f
        mx == r -> 60f * (((g - b) / d) % 6f)
        mx == g -> 60f * ((b - r) / d + 2f)
        else -> 60f * ((r - g) / d + 4f)
    }.let { (it + 360f) % 360f }
    return Color.hsl(h, s.coerceIn(0f, 0.7f), if (dark) 0.30f else 0.86f)
}

/** Material 3's navigation bar figures. */
val M3_BAR_HEIGHT = 80.dp

/** The bar's top corners: Material 3's extra large shape. */
val M3_BAR_CORNER = 28.dp

/** The bar with its labels away (scrolled down), and how long it takes to get there. */
val M3_BAR_HEIGHT_SMALL = 56.dp
private const val M3_SHRINK_MS = 220
private val M3_INDICATOR_WIDTH = 64.dp
private val M3_INDICATOR_HEIGHT = 32.dp
private const val M3_INDICATOR_MS = 200

/** How much darker than a page-coloured bar its picked tab's pill is. */
private const val M3_PILL_DARKER = 0.32f
