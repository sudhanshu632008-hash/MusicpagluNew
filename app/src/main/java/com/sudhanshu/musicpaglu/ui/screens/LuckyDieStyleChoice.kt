package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.DialSettings
import com.sudhanshu.musicpaglu.data.settings.LuckyDieStyle

/**
 * How the I'm Feeling Lucky die looks: Classic (the dark die with washes of
 * colour and glowing squares) or Accent (a solid ground in the second accent,
 * the lit squares in the first, no glow). In Settings and the dial menu.
 */
@Composable
internal fun LuckyDieStyleChoice(modifier: Modifier = Modifier, glass: Boolean = false) {
    val style by DialSettings.luckyDieStyle.collectAsStateWithLifecycle()
    SegmentedControl(
        options = listOf(stringResource(R.string.app_font_classic), stringResource(R.string.lucky_die_accent)),
        selectedIndex = LuckyDieStyle.entries.indexOf(style),
        onSelect = { DialSettings.setLuckyDieStyle(LuckyDieStyle.entries[it]) },
        glass = glass,
        modifier = modifier,
    )
}
