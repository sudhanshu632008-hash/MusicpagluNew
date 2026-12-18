package com.sudhanshu.musicpaglu.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.GlassQuality
import com.sudhanshu.musicpaglu.ui.components.IosSwitch
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons

/**
 * Performance's "Performance mode": one switch over the settings that cost
 * the most to draw. See [AppSettings.setPerformanceMode] for what it sets and
 * what it puts back.
 */
@Composable
internal fun PerformanceModeRow(title: String) {
    val on by AppSettings.performanceMode.collectAsStateWithLifecycle()
    SettingsRow(
        icon = Icons.Rounded.Speed,
        title = title,
        subtitle = stringResource(if (on) R.string.performance_mode_on else R.string.performance_mode_subtitle),
        trailing = { IosSwitch(checked = on, onCheckedChange = AppSettings::setPerformanceMode) },
        onClick = { AppSettings.setPerformanceMode(!on) },
    )
}

/** Performance's "Reduce animation": see [AppSettings.reduceAnimation]. */
@Composable
internal fun ReduceAnimationRow(title: String) {
    val on by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    SettingsRow(
        icon = Icons.Rounded.MotionPhotosOff,
        title = title,
        subtitle = stringResource(R.string.reduce_animation_subtitle),
        trailing = { IosSwitch(checked = on, onCheckedChange = AppSettings::setReduceAnimation) },
        onClick = { AppSettings.setReduceAnimation(!on) },
    )
}

/**
 * Performance's "Static background colours": the ambient background keeps its
 * colours and stops drifting. It does nothing while the ambient background is
 * off, so the row is dimmed and its switch is off-limits then.
 */
@Composable
internal fun StaticBackgroundRow(title: String) {
    val on by CustomizationSettings.ambientStatic.collectAsStateWithLifecycle()
    val ambient by CustomizationSettings.ambientBackground.collectAsStateWithLifecycle()
    SettingsRow(
        icon = Icons.Rounded.BubbleChart,
        title = title,
        subtitle = stringResource(R.string.static_background_subtitle),
        enabled = ambient,
        trailing = {
            IosSwitch(
                checked = on,
                onCheckedChange = CustomizationSettings::setAmbientStatic,
                enabled = ambient,
            )
        },
        onClick = { CustomizationSettings.setAmbientStatic(!on) },
    )
}

/**
 * Performance's "Keep Home loaded": Home stays built while another page is
 * up, for the memory its pictures take. See [KeptPage].
 */
/** Performance's "Blur under the top bar": see [AppSettings.topBarBlur]. */
@Composable
internal fun TopBarBlurRow(title: String) {
    val on by AppSettings.topBarBlur.collectAsStateWithLifecycle()
    SettingsRow(
        icon = Icons.Rounded.BlurOn,
        title = title,
        trailing = { IosSwitch(checked = on, onCheckedChange = AppSettings::setTopBarBlur) },
        onClick = { AppSettings.setTopBarBlur(!on) },
    )
}

@Composable
internal fun KeepHomeRow(title: String) {
    val on by AppSettings.keepHome.collectAsStateWithLifecycle()
    SettingsRow(
        icon = Icons.Rounded.Home,
        title = title,
        subtitle = stringResource(R.string.keep_home_subtitle),
        trailing = { IosSwitch(checked = on, onCheckedChange = AppSettings::setKeepHome) },
        onClick = { AppSettings.setKeepHome(!on) },
    )
}

/** Performance's "Glass quality": see [GlassQuality]. */
@Composable
internal fun GlassQualityRow(title: String) {
    val quality by AppSettings.glassQuality.collectAsStateWithLifecycle()
    val names = GlassQuality.entries.map {
        stringResource(
            when (it) {
                GlassQuality.LOW -> R.string.glass_quality_low
                GlassQuality.MEDIUM -> R.string.glass_quality_medium
                GlassQuality.HIGH -> R.string.glass_quality_high
            },
        )
    }
    SettingsRow(
        icon = Icons.Rounded.HighQuality,
        title = title,
        subtitle = stringResource(R.string.glass_quality_subtitle),
    )
    SegmentedControl(
        options = names,
        selectedIndex = GlassQuality.entries.indexOf(quality),
        onSelect = { AppSettings.setGlassQuality(GlassQuality.entries[it]) },
        modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
    )
}

/** Performance's "Extra glass layers": see [AppSettings.glassExtraLayers]. */
@Composable
internal fun GlassExtraLayersRow(title: String) {
    val on by AppSettings.glassExtraLayers.collectAsStateWithLifecycle()
    SettingsRow(
        icon = Icons.Rounded.Layers,
        title = title,
        subtitle = stringResource(R.string.glass_extra_layers_subtitle),
        trailing = { IosSwitch(checked = on, onCheckedChange = AppSettings::setGlassExtraLayers) },
        onClick = { AppSettings.setGlassExtraLayers(!on) },
    )
}

/**
 * Performance's "High performance mode": asks the display for a higher
 * refresh rate, [requestedHz] while it is on. The switch does that and no
 * more, whatever the app style is.
 *
 * Android can hold the display's rate down for an app whose battery use it
 * limits. A window used to say so before the switch would turn on, to every
 * person, each time. Now the app looks for itself: with the switch on and
 * battery use not set to Unrestricted, the description says what to set, and
 * a tap on it opens the app's page in Android's settings. The look is taken
 * again each time the app comes back to the front, which is when that page
 * has just been left.
 */
@Composable
internal fun HighPerformanceRow(title: String, requestedHz: Int) {
    val on by AppSettings.highPerformanceMode.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var unrestricted by remember { mutableStateOf(batteryUnrestricted(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { unrestricted = batteryUnrestricted(context) }
    val warn = on && !unrestricted
    SettingsRow(
        icon = BitChordIcons.Performance,
        title = title,
        subtitleContent = {
            // Said only while it is on: off, there is nothing to add to the title.
            if (on) Text(
                text = stringResource(R.string.high_performance_active, requestedHz),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 5,
            )
            if (warn) {
                Text(
                    text = stringResource(R.string.high_performance_battery_needed),
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 5,
                )
            }
        },
        trailing = { IosSwitch(checked = on, onCheckedChange = AppSettings::setHighPerformanceMode) },
        // The description is the row: with the warning in it, the row is the
        // way to the setting it names, and the switch is still the switch.
        onClick = { if (warn) openBatterySettings(context) else AppSettings.setHighPerformanceMode(!on) },
    )
}

/**
 * Whether Android leaves the app's battery use alone: "Unrestricted" on the
 * app's battery page. Where Android will not say, no warning is the answer.
 */
private fun batteryUnrestricted(context: Context): Boolean = runCatching {
    context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName)
}.getOrNull() ?: true

/**
 * Opens the app's own page in Android's settings, which has its battery use
 * on it. Android's settings as a whole where a phone has no such page.
 */
private fun openBatterySettings(context: Context) {
    val page = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
    runCatching { context.startActivity(page) }
        .recoverCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
}
