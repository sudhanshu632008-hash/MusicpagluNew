package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.MaterialYouScheme

/**
 * Material You Colors, under Player Layout: Match App, Dark or Light. It
 * slides out below the layout picker while the Material You layout is
 * [shown], and slides away for another layout; with Reduce animation it just
 * appears and goes.
 */
@Composable
internal fun MaterialYouSchemeChoice(shown: Boolean, inset: Dp, modifier: Modifier = Modifier) {
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val enter = if (reduceAnimation) {
        EnterTransition.None
    } else {
        expandVertically(tween(SLIDE_MS, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) +
            fadeIn(tween(SLIDE_MS))
    }
    val exit = if (reduceAnimation) {
        ExitTransition.None
    } else {
        shrinkVertically(tween(SLIDE_MS, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) +
            fadeOut(tween(SLIDE_MS / 2))
    }
    AnimatedVisibility(visible = shown, enter = enter, exit = exit, modifier = modifier) {
        val scheme by AppSettings.materialYouScheme.collectAsStateWithLifecycle()
        Column {
            Text(
                text = stringResource(R.string.material_you_colors),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = inset, end = inset, bottom = 8.dp),
            )
            SegmentedControl(
                options = MaterialYouScheme.entries.map {
                    stringResource(
                        when (it) {
                            MaterialYouScheme.MATCH_APP -> R.string.player_style_follow
                            MaterialYouScheme.DARK -> R.string.dark
                            MaterialYouScheme.LIGHT -> R.string.light
                        },
                    )
                },
                selectedIndex = MaterialYouScheme.entries.indexOf(scheme),
                onSelect = { AppSettings.setMaterialYouScheme(MaterialYouScheme.entries[it]) },
                modifier = Modifier.padding(start = inset, end = inset, bottom = 14.dp),
            )
        }
    }
}

/** How long the choice takes to slide out or away. */
private const val SLIDE_MS = 280
