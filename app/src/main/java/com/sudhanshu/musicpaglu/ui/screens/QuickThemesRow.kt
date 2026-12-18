package com.sudhanshu.musicpaglu.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.QuickTheme
import com.sudhanshu.musicpaglu.data.settings.QuickThemes

/**
 * Quick Themes, at the top of Appearance: Default, Apple and Google in the
 * tabs, each setting the look of the whole app in one tap (see [QuickThemes]);
 * under them Custom, the listener's own, with Save to its right. Custom is
 * picked whenever no preset is (picked, or one of a preset's settings
 * changed), and the tabs then show none; Save keeps the settings as they are
 * as the Custom theme, which picking Custom again brings back.
 */
@Composable
internal fun QuickThemesRow(title: String) {
    val active = activeQuickTheme()
    val context = LocalContext.current
    val savedText = stringResource(R.string.saved_as_custom_theme)
    Column {
        SettingsRow(
            icon = Icons.Rounded.Palette,
            title = title,
            subtitle = stringResource(R.string.quick_themes_subtitle),
        )
        SegmentedControl(
            options = listOf(
                stringResource(R.string.player_theme_default),
                stringResource(R.string.quick_theme_apple),
                stringResource(R.string.quick_theme_google),
            ),
            selectedIndex = active?.let { QuickTheme.entries.indexOf(it) } ?: -1,
            onSelect = { QuickThemes.select(QuickTheme.entries[it]) },
            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 10.dp),
        )
        Row(
            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // The same control as the tabs above, with one option: its track,
            // its thumb when Custom is the theme, its words.
            SegmentedControl(
                options = listOf(stringResource(R.string.eq_preset_custom)),
                selectedIndex = if (active == null) 0 else -1,
                onSelect = { QuickThemes.selectCustom() },
                modifier = Modifier.weight(1f),
            )
            // Saves the look as it is now as Custom, from any theme (a preset's own settings
            // included), and picks Custom. In the Google theme, its second accent (as its mini
            // player wears it); in every other theme, monochrome: a neutral fill in the page's ink.
            val google = active == QuickTheme.GOOGLE
            val scheme = androidx.compose.material3.MaterialTheme.colorScheme
            val googleFill = if (google) com.sudhanshu.musicpaglu.ui.player.rememberSecondaryAccentTone().copy(alpha = 1f) else null
            val (fill, ink) = androidx.compose.runtime.remember(googleFill, scheme.onSurface) {
                quickThemeSaveColors(googleFill, scheme.onSurface)
            }
            FilledTonalButton(
                colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                    containerColor = fill,
                    contentColor = ink,
                    disabledContainerColor = fill.copy(alpha = 0.32f),
                    disabledContentColor = ink.copy(alpha = 0.6f),
                ),
                onClick = {
                    QuickThemes.saveAsCustom()
                    com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, savedText, Toast.LENGTH_SHORT, com.sudhanshu.musicpaglu.ui.components.ToastGlyph.DONE).show()
                },
                enabled = true,
                shape = RoundedCornerShape(50),
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }
}

/**
 * The Save button's fill and ink: in the Google theme its second accent
 * ([googleFill]) with the ink that reads on it; otherwise ([googleFill] null)
 * monochrome, a light wash of the page's ink ([onSurface], as a pure grey) with that ink on it,
 * so no accent shows in fill, words or ripple. Pure, for the tests.
 */
internal fun quickThemeSaveColors(
    googleFill: androidx.compose.ui.graphics.Color?,
    onSurface: androidx.compose.ui.graphics.Color,
): Pair<androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> =
    if (googleFill != null) {
        googleFill to com.sudhanshu.musicpaglu.ui.player.tonalInk(googleFill)
    } else {
        // The page's ink as a pure grey (a Vibrant theme's ink carries a tint of its accent).
        val grey = if (onSurface.luminance() > 0.5f) Color.White else MONO_DARK_INK
        grey.copy(alpha = SAVE_MONO_FILL_ALPHA) to grey
    }

/** The monochrome ink on a light page. */
private val MONO_DARK_INK = Color(0xFF1C1C1C)

/** How strong the monochrome Save's wash of the page's ink is. */
internal const val SAVE_MONO_FILL_ALPHA = 0.12f
