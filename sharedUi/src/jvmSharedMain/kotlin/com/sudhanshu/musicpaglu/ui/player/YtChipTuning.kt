package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale

/**
 * A developer's tool: the YT Music layout's chips and round buttons, tuned
 * while the player is in view. Shown from Settings, Developer options, as
 * a panel over the cover. The values are not kept: once they look right,
 * they are written into the code. [ytSurface] reads them through [fill].
 */
object YtChipTuning {
    val shown = MutableStateFlow(false)

    /** The way the chips are drawn now, so the panel tunes that one. */
    enum class Style(val label: String) { GLASS("Glass"), FROST("Frost"), SOLID("Solid") }

    val style = MutableStateFlow(Style.FROST)

    /** One value the panel tunes, from 0 to 1, at [default] until moved. */
    class Value(val label: String, val default: Float) {
        val flow = MutableStateFlow(default)
    }

    /** How much of the fill shows, for each style. Glass has none of its own. */
    val opacity = mapOf(
        Style.GLASS to Value("Opacity", 0f),
        Style.FROST to Value("Opacity", 0.29f),
        Style.SOLID to Value("Opacity", 0.14f),
    )

    /**
     * The fill's colour, from black (0) to white (1), under light text, for
     * each style. Under dark text it is the same value from the other end.
     * Frost is dark under light text, as the mini player is; Solid is a
     * light wash of the text colour.
     */
    val lightness = mapOf(
        Style.GLASS to Value("Dark / light", 0.05f),
        Style.FROST to Value("Dark / light", 0.16f),
        Style.SOLID to Value("Dark / light", 1f),
    )

    /** How far the fill is drawn toward the song's accent colour. */
    val accent = Value("Accent colour", 0f)

    fun valuesOf(style: Style) = listOf(opacity.getValue(style), lightness.getValue(style), accent)

    fun reset() {
        (opacity.values + lightness.values + accent).forEach { it.flow.value = it.default }
    }

    /** The values as text, to send back for the code. */
    fun summary(): String = Style.entries.joinToString("\n") { s ->
        "${s.label}: opacity ${format(opacity.getValue(s).flow.value)}, dark / light ${format(lightness.getValue(s).flow.value)}"
    } + "\nAccent colour: ${format(accent.flow.value)}"

    internal fun format(value: Float): String = String.format(Locale.ROOT, "%.2f", value)

    /**
     * The fill for [style]: grey at [lightness], drawn toward [accentColour]
     * by [accent], at the style's opacity. [darkInk] mirrors the lightness.
     */
    fun fill(style: Style, accentColour: Color, darkInk: Boolean, opacity: Float, lightness: Float, accent: Float): Color {
        val level = if (darkInk) 1f - lightness else lightness
        val grey = Color(level, level, level)
        return lerp(grey, accentColour, accent).copy(alpha = opacity)
    }
}

/** The tuning panel, over the cover, while [YtChipTuning.shown]. */
@Composable
internal fun YtChipTuner(modifier: Modifier = Modifier) {
    val shown by YtChipTuning.shown.collectAsStateWithLifecycle()
    if (!shown) return
    val style by YtChipTuning.style.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    Column(
        modifier
            .padding(horizontal = 8.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
            // The panel's own touches are not the cover's (a skip, a tap).
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            "Chips: ${style.label} style",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        YtChipTuning.valuesOf(style).forEach { tuned ->
            val value by tuned.flow.collectAsStateWithLifecycle()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tuned.label, color = Color.White, fontSize = 12.sp, modifier = Modifier.width(96.dp))
                ThinSlider(
                    value = value.coerceIn(0f, 1f),
                    onValueChange = { tuned.flow.value = it },
                    modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    YtChipTuning.format(value),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(30.dp),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TunerButton("Reset") { YtChipTuning.reset() }
            TunerButton("Copy values") { clipboard.setText(AnnotatedString(YtChipTuning.summary())) }
            TunerButton("Close") { YtChipTuning.shown.value = false }
        }
    }
}

@Composable
private fun TunerButton(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 10.dp),
    )
}
