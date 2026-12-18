package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.QuickTheme

/**
 * Whether the bars at the bottom are the folding glass bar ([GlassNavBar],
 * the mini player docked into the tabs) rather than the mini player over a
 * flat bar: a glass-capable app style, the bar not kept expanded, and never
 * the Google quick theme, which has Material 3's flat bar and its mini player
 * in the second accent.
 *
 * Read here, where the bars are drawn, from the settings themselves. Passed
 * down as a value captured by MainActivity's very large layout lambda, it was
 * at times the value of the first frame (before the Quick Theme was read):
 * the Google theme then kept the glass bar, whose mini player has no accent.
 */
@Composable
fun foldingNavBarNow(): Boolean {
    val keepExpanded = CustomizationSettings.keepNavBarExpanded.collectAsStateWithLifecycle().value
    val glass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val google = com.sudhanshu.musicpaglu.ui.screens.activeQuickTheme() == QuickTheme.GOOGLE
    return foldingNavBarFor(glass, keepExpanded, google)
}

/** [foldingNavBarNow]'s rule. Pure, for the tests. */
fun foldingNavBarFor(glassActive: Boolean, keepExpanded: Boolean, googleTheme: Boolean): Boolean =
    glassActive && !keepExpanded && !googleTheme
