package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

/**
 * A player drawer's colours (Audio output, the lyrics provider picker, the
 * lyrics timing): white on the dark glass ([Glass]), or on the Material You
 * player's accent fill the "…" menu's own scheme ([accent]): rows a step
 * darker than the fill, the picked choice in the second accent with its own
 * ink, icons, switches and sliders in the second accent, every word at 4.5:1.
 */
internal data class DrawerColors(
    val ink: Color,
    val inkActive: Color,
    val sub: Color,
    val subActive: Color,
    val row: Color,
    val rowActive: Color,
    val bubble: Color,
    val bubbleActive: Color,
    val icon: Color,
    val iconActive: Color,
    val chevron: Color,
    val sliderActive: Color,
    val sliderInactive: Color,
    val switchThumbOn: Color,
    val switchTrackOn: Color,
    val switchThumbOff: Color,
    val switchTrackOff: Color,
    val switchBorderOff: Color,
) {
    companion object {
        val Glass = DrawerColors(
            ink = Color.White.copy(alpha = 0.85f),
            inkActive = Color.White,
            sub = Color.White.copy(alpha = 0.55f),
            subActive = Color.White.copy(alpha = 0.55f),
            row = Color.White.copy(alpha = 0.05f),
            rowActive = Color.White.copy(alpha = 0.10f),
            bubble = Color.White.copy(alpha = 0.08f),
            bubbleActive = Color.White.copy(alpha = 0.16f),
            icon = Color.White.copy(alpha = 0.7f),
            iconActive = Color.White,
            chevron = Color.White.copy(alpha = 0.35f),
            sliderActive = Color.White.copy(alpha = 0.92f),
            sliderInactive = Color.White.copy(alpha = 0.26f),
            switchThumbOn = Color.Black,
            switchTrackOn = Color.White,
            switchThumbOff = Color.White.copy(alpha = 0.7f),
            switchTrackOff = Color.White.copy(alpha = 0.12f),
            switchBorderOff = Color.White.copy(alpha = 0.3f),
        )

        /** On the accent [fill], with its [secondary] accent and second-line colour [sub]. Pure. */
        fun accent(fill: Color, secondary: Color, sub: Color): DrawerColors {
            val row = com.sudhanshu.musicpaglu.ui.components.segmentContainerTone(fill)
            val ink = readableOn(tonalInk(fill), row, MIN_INK_CONTRAST)
            val onSecondary = tonalInk(secondary)
            val mark = readableOn(secondary, row, MIN_MARK_CONTRAST)
            return DrawerColors(
                ink = ink,
                inkActive = onSecondary,
                sub = readableOn(sub, row, MIN_INK_CONTRAST),
                subActive = onSecondary,
                row = row,
                rowActive = secondary,
                bubble = ink.copy(alpha = 0.10f),
                bubbleActive = onSecondary.copy(alpha = 0.16f),
                icon = mark,
                iconActive = onSecondary,
                chevron = ink.copy(alpha = 0.6f),
                sliderActive = mark,
                sliderInactive = ink.copy(alpha = 0.22f),
                switchThumbOn = tonalInk(mark),
                switchTrackOn = mark,
                switchThumbOff = ink.copy(alpha = 0.7f),
                switchTrackOff = ink.copy(alpha = 0.12f),
                switchBorderOff = ink.copy(alpha = 0.35f),
            )
        }
    }
}

/** A player drawer's look: the Material You player's accent [fill] (null elsewhere) and its [colors]. */
internal class PlayerDrawerLook(val fill: Color?, val colors: DrawerColors)

/** The look a player drawer takes here; see [DrawerColors]. Changes with the song, as the player's colours do. */
@Composable
internal fun playerDrawerLook(): PlayerDrawerLook {
    val myFill = materialYouMenuFill()?.copy(alpha = 1f)
    if (myFill == null) return PlayerDrawerLook(null, DrawerColors.Glass)
    val secondary = materialYouSecondaryFor(myFill)
    val sub = materialYouSubtextFor(myFill)
    val colors = remember(myFill, secondary, sub) { DrawerColors.accent(myFill, secondary, sub) }
    return PlayerDrawerLook(myFill, colors)
}
