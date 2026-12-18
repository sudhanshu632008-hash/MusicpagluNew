package com.sudhanshu.musicpaglu.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import com.sudhanshu.musicpaglu.data.settings.AlloFontSettings
import com.sudhanshu.musicpaglu.data.settings.AppFont
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sudhanshu.musicpaglu.R

// Apple Music's signature red. No longer the primary accent, but kept for the
// spots (Replay's rank badge) that want that specific red regardless of theme.
val AccentRed = Color(0xFFFA2D48)

private val DarkColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0D0D0F),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF8E8E93),
    outline = Color(0xFF2C2C2E),
)

/**
 * The Light theme's page: a soft grey rather than pure white, which glared.
 * Its cards, rows and sheets ([surface], [surfaceVariant]) stay lighter than
 * it, so they still stand off the page.
 */
val LightBackground = Color(0xFFEDEDED)

private val LightColors = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    background = LightBackground,
    onBackground = Color.Black,
    surface = Color(0xFFF7F7F9),
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFF6E6E73),
    outline = Color(0xFFE5E5EA),
)

/** The Vibrant theme's background where the app is in it; null otherwise. */
val LocalVibrantBackground = androidx.compose.runtime.staticCompositionLocalOf<Color?> { null }

/**
 * The Vibrant theme's colours: Dark's, on [background] in place of black,
 * with the surfaces and the grey text lifted off it by the same steps.
 */
private fun vibrantColors(background: Color) = DarkColors.copy(
    background = background,
    surface = lerp(background, Color.White, 0.05f),
    surfaceVariant = lerp(background, Color.White, 0.12f),
    onSurfaceVariant = lerp(background, Color.White, 0.70f),
    outline = lerp(background, Color.White, 0.18f),
)

/** The Vibrant theme's colours for an [accent]: its page, surfaces and text, as the theme draws them. */
fun vibrantScheme(accent: Color): androidx.compose.material3.ColorScheme = vibrantColors(vibrantBackground(accent))

/**
 * The Vibrant theme's background for an [accent]: the accent's own hue, a
 * little darker, so the page is plainly that colour and white text still
 * reads on it. A grey accent gives a dark grey.
 */
fun vibrantBackground(accent: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(accent.toArgb(), hsv)
    hsv[1] = if (hsv[1] < 0.08f) hsv[1] else hsv[1].coerceIn(0.45f, 0.88f)
    hsv[2] = (hsv[2] * VIBRANT_DARKEN).coerceIn(VIBRANT_MIN_VALUE, VIBRANT_MAX_VALUE)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/** The accent for the Vibrant theme's second colour: the same hue, a little brighter. */
fun vibrantBrighter(accent: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(accent.toArgb(), hsv)
    hsv[1] = (hsv[1] * 0.82f)
    hsv[2] = (hsv[2] * 1.18f + 0.08f).coerceAtMost(1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

// 40% darker than the first pass at these (0.62, 0.24, 0.46), then 30%, then 15% darker again.
private const val VIBRANT_DARKEN = 0.22134f
private const val VIBRANT_MIN_VALUE = 0.08568f
private const val VIBRANT_MAX_VALUE = 0.16422f

/**
 * One of the Vibrant theme's moving colours: [color] held to the brightness
 * the coloured background is drawn at, then made [brighter] (0.15 is 15%).
 */
fun vibrantBlob(color: Color, brighter: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    hsv[2] = (hsv[2].coerceIn(0.6f, 0.85f) * (1f + brighter)).coerceAtMost(1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/**
 * The accent the Vibrant theme's background is made from, told by the app
 * once it knows the playing song's (or the colour picked in Settings): the
 * theme is set up outside the place that knows it.
 */
object VibrantColors {
    var accent by androidx.compose.runtime.mutableStateOf<Color?>(null)
}

/**
 * The Vibrant theme's page colour, moving with the accent; null with the theme
 * off. Asked for at the root of the app, so with the theme off the accent is
 * not read and nothing is animated there: each song's new accent used to
 * recompose the root for the 900 ms of a fade nobody saw.
 */
@Composable
fun rememberVibrantFill(vibrantOn: Boolean, fallback: Color): Color? {
    if (!vibrantOn) return null
    // The Google theme: the page from the song's first colour as the player
    // shows it, already eased with everything else (see SongPalette): the
    // page of each end of the change, eased between, not the page of a
    // colour mid-way, which leapt into and out of a grey song's grey.
    com.sudhanshu.musicpaglu.ui.player.googleSongColors()?.let { return it.page ?: vibrantBackground(it.primary) }
    val fill by androidx.compose.animation.animateColorAsState(
        targetValue = vibrantBackground(VibrantColors.accent ?: fallback),
        animationSpec = tween(900),
        label = "vibrantBackground",
    )
    return fill
}

/**
 * SF Pro Display, the face Apple Music itself is set in. Only the weights the
 * type scale actually asks for are bundled; Compose synthesises nothing, so a
 * missing weight would silently fall back to the nearest one shipped.
 */
val SFProDisplay = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.W400),
    Font(R.font.sf_pro_display_medium, FontWeight.W500),
    Font(R.font.sf_pro_display_semibold, FontWeight.W600),
    Font(R.font.sf_pro_display_bold, FontWeight.W700),
    Font(R.font.sf_pro_display_heavy, FontWeight.W800),
)

/** Metropolis ExtraBold, the face of the "Dial" title beside the Home logo. */
val Metropolis = FontFamily(
    Font(R.font.metropolis_extrabold, FontWeight.W800),
)

/** Tiny5 LCD, the pixel face "DIAL" is set in within the Home title. */
val Tiny5Lcd = FontFamily(
    Font(R.font.tiny5_lcd_regular, FontWeight.W400),
)

// Heavy, tight typography — the backbone of the Apple Music look.
private val BitChordTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 34.sp, letterSpacing = (-0.8).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 30.sp, letterSpacing = (-0.7).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 22.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp, letterSpacing = (-0.2).sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 16.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp),
).withFamily(SFProDisplay)

/**
 * Allo as [settings] set it. One entry for each weight the scale can ask for;
 * each is the one variable file with its own weight (shifted by the listener's
 * setting), roundness and optical size. Only the weights in use are loaded.
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
fun alloFamily(settings: AlloFontSettings): FontFamily = FontFamily(
    (1..9).map { step ->
        val asked = step * 100
        Font(
            R.font.allo_variable,
            weight = FontWeight(asked),
            variationSettings = FontVariation.Settings(
                FontVariation.weight((asked + settings.weight).coerceIn(100, 900)),
                FontVariation.Setting("ROND", settings.roundness.toFloat()),
                FontVariation.Setting("opsz", settings.opticalSize.toFloat()),
            ),
        )
    },
)

/** The face of the large page titles ("For You", "Podcasts"): Metropolis, or Allo where that is chosen. */
@Composable
fun titleFontFamily(): FontFamily {
    val font by CustomizationSettings.appFont.collectAsStateWithLifecycle()
    val allo by CustomizationSettings.alloFont.collectAsStateWithLifecycle()
    return androidx.compose.runtime.remember(font, allo) {
        if (font == AppFont.ALLO) alloFamily(allo) else Metropolis
    }
}

/** The app's type scale in [font]; [allo] says how Allo is drawn, where it is the one. */
fun appTypography(font: AppFont, allo: AlloFontSettings): Typography =
    if (font == AppFont.ALLO) BitChordTypography.withFamily(alloFamily(allo)) else BitChordTypography

/** Applies [family] to every style in the scale, so nothing is left on Roboto. */
private fun Typography.withFamily(family: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

@Composable
fun BitChordTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    /** The Vibrant theme's background (see [vibrantBackground]); null for Dark or Light. */
    vibrant: Color? = null,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = when {
            vibrant != null -> vibrantColors(vibrant)
            darkTheme -> DarkColors
            else -> LightColors
        },
        typography = run {
            val font by CustomizationSettings.appFont.collectAsStateWithLifecycle()
            val allo by CustomizationSettings.alloFont.collectAsStateWithLifecycle()
            androidx.compose.runtime.remember(font, allo) { appTypography(font, allo) }
        },
    ) {
        // A plain wash under the finger in place of Android's ripple, which
        // from Android 12 sparkles: a scatter of grain across the row tapped.
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.foundation.LocalIndication provides PressHighlight(
                if (darkTheme || vibrant != null) Color.White else Color.Black,
            ),
            LocalVibrantBackground provides vibrant,
            content = content,
        )
    }
}

/**
 * What a tap shows on a row or a button: the whole of it washed a little
 * lighter (darker in the light theme) while pressed, faded in quickly and
 * out softly, so even a quick tap shows. No grain, no ring spreading out.
 */
class PressHighlight(private val color: Color) : androidx.compose.foundation.IndicationNodeFactory {
    override fun create(
        interactionSource: androidx.compose.foundation.interaction.InteractionSource,
    ): androidx.compose.ui.node.DelegatableNode = PressHighlightNode(interactionSource, color)

    override fun equals(other: Any?): Boolean = other is PressHighlight && other.color == color

    override fun hashCode(): Int = color.hashCode()
}

private class PressHighlightNode(
    private val source: androidx.compose.foundation.interaction.InteractionSource,
    private val color: Color,
) : androidx.compose.ui.Modifier.Node(), androidx.compose.ui.node.DrawModifierNode {
    private val shown = androidx.compose.animation.core.Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            var held = 0
            source.interactions.collect { interaction ->
                when (interaction) {
                    is androidx.compose.foundation.interaction.PressInteraction.Press -> {
                        held++
                        launch { shown.animateTo(1f, androidx.compose.animation.core.tween(PRESS_IN_MS)) }
                    }
                    is androidx.compose.foundation.interaction.PressInteraction.Release,
                    is androidx.compose.foundation.interaction.PressInteraction.Cancel -> {
                        held = (held - 1).coerceAtLeast(0)
                        if (held == 0) {
                            launch {
                                // A quick tap still shows before it goes.
                                if (shown.value < 1f) shown.animateTo(1f, androidx.compose.animation.core.tween(PRESS_IN_MS))
                                shown.animateTo(0f, androidx.compose.animation.core.tween(PRESS_OUT_MS))
                            }
                        }
                    }
                }
            }
        }
    }

    override fun androidx.compose.ui.graphics.drawscope.ContentDrawScope.draw() {
        drawContent()
        val alpha = shown.value * PRESS_ALPHA
        if (alpha > 0f) drawRect(color.copy(alpha = alpha))
    }
}

private const val PRESS_ALPHA = 0.10f
private const val PRESS_IN_MS = 80
private const val PRESS_OUT_MS = 280

/**
 * The app's theme for a strip of chrome that may sit on ground of the other
 * tone: [dark] picks the dark or the light colours whatever the app's theme
 * is, and a change crossfades through, so glyphs turn from black to white
 * rather than cutting.
 */
@Composable
fun ChromeTheme(dark: Boolean, content: @Composable () -> Unit) {
    // In the Vibrant theme the dark colours are Vibrant's, so the chrome's
    // frost and fills match the bars' (Dark's near-black surface made the top
    // bar's pill much darker than the frosted mini player and tab bar).
    val darkColors = LocalVibrantBackground.current?.let { vibrantColors(it) } ?: DarkColors
    val t by animateFloatAsState(
        targetValue = if (dark) 1f else 0f,
        animationSpec = tween(CHROME_TONE_MS),
        label = "chromeTone",
    )
    val scheme = when (t) {
        0f -> LightColors
        1f -> darkColors
        else -> LightColors.copy(
            primary = lerp(LightColors.primary, darkColors.primary, t),
            onPrimary = lerp(LightColors.onPrimary, darkColors.onPrimary, t),
            background = lerp(LightColors.background, darkColors.background, t),
            onBackground = lerp(LightColors.onBackground, darkColors.onBackground, t),
            surface = lerp(LightColors.surface, darkColors.surface, t),
            onSurface = lerp(LightColors.onSurface, darkColors.onSurface, t),
            surfaceVariant = lerp(LightColors.surfaceVariant, darkColors.surfaceVariant, t),
            onSurfaceVariant = lerp(LightColors.onSurfaceVariant, darkColors.onSurfaceVariant, t),
            outline = lerp(LightColors.outline, darkColors.outline, t),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography) {
        // No sparkling ripple here either: see [PressHighlight].
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.foundation.LocalIndication provides PressHighlight(if (dark) Color.White else Color.Black),
            content = content,
        )
    }
}

private const val CHROME_TONE_MS = 320

/**
 * Draws the status and navigation bar glyphs dark or light.
 *
 * `enableEdgeToEdge()` decides this from the *system* dark-mode setting, which
 * is the wrong input the moment the in-app theme disagrees with it: Light theme
 * on a phone in dark mode left white icons on a white bar, invisible. The bars
 * have to follow the content the app is actually painting. The player supplies
 * its own stable light-icon value and paints contrast behind it; every other
 * surface follows the theme. Hence a parameter rather than reading it here.
 */
@Composable
fun SystemBarIcons(
    dark: Boolean,
    /**
     * The status bar's glyphs alone, where what is under them is not the
     * theme's colour: the dark banner of an artist page in the light theme.
     */
    statusDark: Boolean = dark,
) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = findWindow(view) ?: return
    SideEffect {
        // Through the player's keeper of the bar: not changed while it is hidden.
        setStatusBarGlyphs(window, view, statusDark)
        com.sudhanshu.musicpaglu.ui.theme.setNavigationBarGlyphs(window, view, dark)
    }
}

