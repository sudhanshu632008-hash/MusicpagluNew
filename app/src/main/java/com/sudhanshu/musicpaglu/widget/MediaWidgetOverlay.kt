package com.sudhanshu.musicpaglu.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.palette.graphics.Palette
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Visual overlay options baked into a widget bitmap by [MediaWidgetArt].
 *
 * Bundled into a single value so [MediaWidgetArt.peek] and [MediaWidgetArt.render]
 * always hash the exact same [cacheToken], ensuring any setting or accent-color
 * change immediately invalidates cached widget bitmaps.
 */
internal data class WidgetOverlayConfig(
    val showLogo: Boolean = false,
    val logoCorner: WidgetSettings.LogoCorner = WidgetSettings.LogoCorner.TOP_LEFT,
    /** Effective flag: true only when both playback controls AND the controls gradient setting are enabled. */
    val controlsAccentGradient: Boolean = false,
    val wide: Boolean = false,
    val pxPerDp: Float = 1f,
    /**
     * Explicit ARGB app accent when the listener disabled artwork-following colors
     * (`custom_ambient_follows_artwork == false`), or null to sample from the album cover.
     */
    val accentOverrideArgb: Int? = null,
    /** Fallback ARGB if artwork is missing/failed (the user's primary color, or Dial's signature red). */
    val fallbackAccentArgb: Int = MediaWidgetOverlay.DEFAULT_ACCENT_ARGB,
) {
    val needsAccent: Boolean
        get() = showLogo || controlsAccentGradient

    /** Stable fragment appended to [MediaWidgetArt] LRU cache keys. */
    val cacheToken: String
        get() = buildString {
            append(if (showLogo) logoCorner.name else "NOLOGO")
            append('|')
            append(if (controlsAccentGradient) '1' else '0')
            append('|')
            append(if (wide) 'W' else 'C')
            append('|')
            append(accentOverrideArgb ?: "ART")
            append('|')
            append(fallbackAccentArgb)
        }

    companion object {
        private const val APP_SETTINGS_PREFS = "bitchord_settings"
        private const val KEY_AMBIENT_FOLLOWS_ARTWORK = "custom_ambient_follows_artwork"
        private const val KEY_APP_COLOR_PRIMARY = "custom_app_color_primary"

        /**
         * Reads widget and app-accent preferences from disk so background widget
         * broadcasts always reflect the listener's current settings even in a fresh process.
         */
        fun from(
            context: Context,
            values: WidgetSettings.Values,
            wide: Boolean,
            pxPerDp: Float,
        ): WidgetOverlayConfig {
            val appPrefs = context.getSharedPreferences(APP_SETTINGS_PREFS, Context.MODE_PRIVATE)
            val followsArtwork = appPrefs.getBoolean(KEY_AMBIENT_FOLLOWS_ARTWORK, true)
            val customPrimary = if (appPrefs.contains(KEY_APP_COLOR_PRIMARY)) {
                appPrefs.getInt(KEY_APP_COLOR_PRIMARY, 0)
            } else {
                null
            }
            return WidgetOverlayConfig(
                showLogo = values.showLogoOverArt,
                logoCorner = values.logoCorner,
                controlsAccentGradient = values.showControls && values.controlsAccentGradient,
                wide = wide,
                pxPerDp = pxPerDp,
                accentOverrideArgb = customPrimary.takeIf { !followsArtwork },
                fallbackAccentArgb = customPrimary ?: MediaWidgetOverlay.DEFAULT_ACCENT_ARGB,
            )
        }
    }
}

/**
 * Pure geometric placement for the overlaid 3×4 Dial mark and its backing radial
 * corner gradient. Computed without Android framework types so it is directly
 * unit-testable on the JVM.
 */
internal data class WidgetLogoLayout(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val cornerAnchorX: Float,
    val cornerAnchorY: Float,
    val gradientRadius: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/**
 * Renders the optional widget accent gradients and corner 3×4 Dial mark directly
 * onto the widget's composited bitmap (before [MediaWidgetArt]'s rounded-corner clip).
 *
 * Drawing into the bitmap guarantees pixel-perfect anti-aliasing, smooth multi-stop
 * gradients, and identical appearance across every Android launcher and API level.
 */
internal object MediaWidgetOverlay {

    /** Dial's signature accent red (`AccentRed`), used when no artwork or custom accent is available. */
    const val DEFAULT_ACCENT_ARGB: Int = 0xFFFA2D48.toInt()

    // Exact proportions from `res/drawable/ic_dial_logo.xml` / `SquareLogo`:
    // 3 columns × 4 rows of 44-unit squares with 10-unit gaps and 3.6-unit corner radius
    // inside a 152 × 206 viewport.
    private const val LOGO_VIEWPORT_W = 152f
    private const val LOGO_VIEWPORT_H = 206f
    private const val LOGO_SQUARE_UNIT = 44f
    private const val LOGO_STEP_UNIT = 54f // 44 + 10 gap
    private const val LOGO_CORNER_UNIT = 3.6f

    private const val LOGO_HEIGHT_COMPACT_DP = 19f
    private const val LOGO_HEIGHT_WIDE_DP = 21f
    private const val LOGO_CORNER_INSET_DP = 11f
    private const val LOGO_MAX_SHORT_SIDE_FRACTION = 0.22f

    private const val SWATCH_COUNT = 24
    private const val ACCENT_DEEP_FULL_FROM = 0.25f
    private const val ACCENT_DEEP_KEPT = 0.50f
    private const val ACCENT_DEEP_MIN_LIGHTNESS = 0.07f
    private const val ACCENT_DEEP_MIN_SATURATION = 0.45f
    private const val ACCENT_MIN_LIGHTNESS = 0.16f
    private const val ACCENT_PALE_FROM = 0.80f
    private const val ACCENT_CHROMA_FLOOR = 0.01f

    /** How tall the accent gradient behind player controls rises relative to `bandPx`. */
    private const val CONTROLS_GRADIENT_SCALE = 1.45f

    /**
     * Exact 3×4 matrix of Dial's mark (`true` = lit at 100% white, `false` = unlit at 25% white):
     * ```
     *   .  #  #
     *   .  #  .
     *   #  #  .
     *   #  #  .
     * ```
     */
    internal val LOGO_GRID: Array<BooleanArray> = arrayOf(
        booleanArrayOf(true, true, true),
        booleanArrayOf(true, false, true),
        booleanArrayOf(true, true, true),
        booleanArrayOf(true, false, false),
    )

    /**
     * Resolves the contrast-tuned accent ARGB for this widget render.
     *
     * Respects an explicit user override (when artwork-following accent is disabled);
     * otherwise quantises [cover] with the same chroma-vs-population scoring used by
     * Dial's `ArtworkPalette` and tunes lightness/saturation so white glyphs and the
     * 3×4 mark maintain strong legibility over any sleeve.
     */
    fun resolveAccentArgb(cover: Bitmap?, config: WidgetOverlayConfig): Int {
        val raw = config.accentOverrideArgb
            ?: extractCoverAccentArgb(cover)
            ?: config.fallbackAccentArgb
        return tuneGradientAccent(raw)
    }

    /**
     * Extracts the raw accent RGB from [cover] via AndroidX [Palette], or null if
     * [cover] is absent or produces no swatches.
     */
    private fun extractCoverAccentArgb(cover: Bitmap?): Int? {
        if (cover == null || cover.isRecycled || cover.width <= 0 || cover.height <= 0) return null
        val swatches = runCatching {
            Palette.from(cover)
                .maximumColorCount(SWATCH_COUNT)
                .clearFilters()
                .generate()
                .swatches
                .map { it.rgb to it.population }
        }.getOrNull().orEmpty()
        if (swatches.isEmpty()) return null
        return pickAccentSwatch(swatches)
    }

    /**
     * Mirrors Dial's `ArtworkPalette.pickAccentSwatch` in pure Kotlin so widget
     * accent washes match the in-app player and home chrome.
     */
    internal fun pickAccentSwatch(swatches: List<Pair<Int, Int>>): Int {
        require(swatches.isNotEmpty())
        val hsl = FloatArray(3)
        fun lightnessOf(rgb: Int): Float {
            rgbToHsl(rgb, hsl)
            return hsl[2]
        }
        val candidates = swatches.filter { (rgb, _) ->
            rgbToHsl(rgb, hsl)
            hsl[2] >= ACCENT_MIN_LIGHTNESS ||
                (hsl[2] >= ACCENT_DEEP_MIN_LIGHTNESS && hsl[1] >= ACCENT_DEEP_MIN_SATURATION)
        }
        if (candidates.isEmpty()) {
            return swatches.maxBy { (rgb, _) -> lightnessOf(rgb) }.first
        }
        return candidates.maxBy { (rgb, population) ->
            rgbToHsl(rgb, hsl)
            val pale = if (hsl[2] > ACCENT_PALE_FROM) 0.5f else 1f
            (accentStrength(hsl[1], hsl[2]) * pale + ACCENT_CHROMA_FLOOR) *
                sqrt(population.coerceAtLeast(1).toFloat())
        }.first
    }

    private fun accentStrength(saturation: Float, lightness: Float): Float {
        val l = lightness.coerceIn(0f, 1f)
        val poles = 1f - abs(2f * l - 1f)
        val shape = if (l < ACCENT_DEEP_FULL_FROM) ACCENT_DEEP_KEPT else poles
        return saturation.coerceIn(0f, 1f) * shape
    }

    /**
     * Tunes [rawArgb] so it reads unmistakably as the song/app accent while staying dark
     * enough for crisp white controls and the white 3×4 logo to achieve ≥ 4.5:1 contrast.
     */
    internal fun tuneGradientAccent(rawArgb: Int): Int {
        val hsl = FloatArray(3)
        rgbToHsl(rawArgb, hsl)
        val chromatic = hsl[1] >= 0.08f
        if (chromatic) {
            hsl[1] = hsl[1].coerceIn(0.45f, 0.88f)
            hsl[2] = hsl[2].coerceIn(0.18f, 0.40f)
        } else {
            hsl[1] = hsl[1].coerceAtMost(0.08f)
            hsl[2] = hsl[2].coerceIn(0.14f, 0.26f)
        }
        // Extra safety pass: bright yellow/cyan hues have high perceived luminance even at L=0.40.
        // Step lightness down gently until contrast against solid white reaches at least 4.5:1.
        var candidate = hslToRgb(hsl[0], hsl[1], hsl[2])
        while (contrastWithWhite(candidate) < 4.5 && hsl[2] > 0.14f) {
            hsl[2] = (hsl[2] - 0.03f).coerceAtLeast(0.14f)
            candidate = hslToRgb(hsl[0], hsl[1], hsl[2])
        }
        return candidate
    }

    /**
     * Draws a translucent accent-color gradient rising smoothly from the bottom of the
     * widget behind the playback controls (replacing the flat black bottom scrim when
     * `controlsAccentGradient` is enabled and controls are shown).
     */
    fun drawControlsAccentGradient(
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        bandPx: Int,
        accentArgb: Int,
    ) {
        if (widthPx <= 0 || heightPx <= 0 || bandPx <= 0) return
        val top = (heightPx - bandPx * CONTROLS_GRADIENT_SCALE).coerceAtLeast(0f)
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()

        // Smooth 4-stop accent wash rising behind the transport bar.
        canvas.drawRect(
            0f,
            top,
            w,
            h,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    top,
                    0f,
                    h,
                    intArrayOf(
                        withAlpha(accentArgb, 0),
                        withAlpha(accentArgb, 84),
                        withAlpha(accentArgb, 178),
                        withAlpha(accentArgb, 228),
                    ),
                    floatArrayOf(0f, 0.35f, 0.72f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Subtle dark depth along the very foot so white transport glyphs pop even over vivid hues.
        val footTop = (h - bandPx * 0.75f).coerceAtLeast(top)
        canvas.drawRect(
            0f,
            footTop,
            w,
            h,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    footTop,
                    0f,
                    h,
                    intArrayOf(0x00000000, 0x2E000000),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )
    }

    /**
     * Draws a translucent accent-color gradient over the 4×1 pill widget's blurred body
     * behind the controls when both playback controls and the controls gradient are enabled.
     */
    fun drawPillControlsAccentGradient(
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        accentArgb: Int,
    ) {
        if (widthPx <= 0 || heightPx <= 0) return
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        canvas.drawRect(
            0f,
            0f,
            w,
            h,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    0f,
                    h,
                    intArrayOf(
                        withAlpha(accentArgb, 115),
                        withAlpha(accentArgb, 185),
                        withAlpha(accentArgb, 215),
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )
    }

    /**
     * Draws the corner-anchored transparent accent gradient and crisp white 3×4 Dial logo
     * in [config.logoCorner]. Should be called before rounding the widget's corners so the
     * gradient clips cleanly to the widget outline.
     */
    fun drawLogoCornerOverlay(
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        config: WidgetOverlayConfig,
        accentArgb: Int,
    ) {
        if (!config.showLogo || widthPx <= 0 || heightPx <= 0) return
        val layout = computeLogoLayout(
            widthPx = widthPx,
            heightPx = heightPx,
            corner = config.logoCorner,
            wide = config.wide,
            pxPerDp = config.pxPerDp,
        )

        // 1. Soft radial accent gradient anchored right at the chosen corner vertex.
        val gradientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                layout.cornerAnchorX,
                layout.cornerAnchorY,
                layout.gradientRadius,
                intArrayOf(
                    withAlpha(accentArgb, 224), // ~88% directly at corner for instant contrast
                    withAlpha(accentArgb, 152), // ~60% across the 3×4 logo footprint
                    withAlpha(accentArgb, 48),  // ~19% soft feather into album art
                    withAlpha(accentArgb, 0),   // 0% seamless dissolve
                ),
                floatArrayOf(0f, 0.42f, 0.74f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), gradientPaint)

        // 2. Crisp 3×4 square-grid Dial mark on top of the corner wash.
        drawSquareGridLogo(canvas, layout)
    }

    /**
     * Computes exact pixel bounds for the 3×4 logo and its backing radial gradient in [corner].
     */
    internal fun computeLogoLayout(
        widthPx: Int,
        heightPx: Int,
        corner: WidgetSettings.LogoCorner,
        wide: Boolean,
        pxPerDp: Float,
    ): WidgetLogoLayout {
        val safePxPerDp = pxPerDp.coerceAtLeast(0.5f)
        val shortSide = min(widthPx, heightPx).toFloat().coerceAtLeast(1f)
        val targetH = (if (wide) LOGO_HEIGHT_WIDE_DP else LOGO_HEIGHT_COMPACT_DP) * safePxPerDp
        val logoH = targetH.coerceIn(10f, shortSide * LOGO_MAX_SHORT_SIDE_FRACTION)
        val logoW = logoH * (LOGO_VIEWPORT_W / LOGO_VIEWPORT_H)
        val inset = (LOGO_CORNER_INSET_DP * safePxPerDp).coerceAtMost(shortSide * 0.14f)

        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val left: Float
        val top: Float
        val anchorX: Float
        val anchorY: Float

        when (corner) {
            WidgetSettings.LogoCorner.TOP_LEFT -> {
                left = inset
                top = inset
                anchorX = 0f
                anchorY = 0f
            }
            WidgetSettings.LogoCorner.TOP_RIGHT -> {
                left = w - inset - logoW
                top = inset
                anchorX = w
                anchorY = 0f
            }
            WidgetSettings.LogoCorner.BOTTOM_LEFT -> {
                left = inset
                top = h - inset - logoH
                anchorX = 0f
                anchorY = h
            }
            WidgetSettings.LogoCorner.BOTTOM_RIGHT -> {
                left = w - inset - logoW
                top = h - inset - logoH
                anchorX = w
                anchorY = h
            }
        }

        // Extend comfortably past the far diagonal corner of the logo so the fade is silky.
        val logoDiag = sqrt((inset + logoW).pow(2) + (inset + logoH).pow(2))
        val radius = (logoDiag * 2.15f).coerceIn(logoH * 2.5f, shortSide * 0.72f)

        return WidgetLogoLayout(
            left = left,
            top = top,
            right = left + logoW,
            bottom = top + logoH,
            cornerAnchorX = anchorX,
            cornerAnchorY = anchorY,
            gradientRadius = radius,
        )
    }

    /** Draws the 3×4 rounded-square mark matching `ic_dial_logo.xml` & `SquareLogo`. */
    private fun drawSquareGridLogo(canvas: Canvas, layout: WidgetLogoLayout) {
        val scale = layout.height / LOGO_VIEWPORT_H
        val sq = LOGO_SQUARE_UNIT * scale
        val step = LOGO_STEP_UNIT * scale
        val cornerRadius = LOGO_CORNER_UNIT * scale

        val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.FILL
        }
        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x40FFFFFF // 25% white for unlit cells — crisp against the accent wash
            style = Paint.Style.FILL
        }
        val rect = RectF()
        for (row in 0 until 4) {
            val y = layout.top + row * step
            for (col in 0 until 3) {
                val x = layout.left + col * step
                rect.set(x, y, x + sq, y + sq)
                canvas.drawRoundRect(
                    rect,
                    cornerRadius,
                    cornerRadius,
                    if (LOGO_GRID[row][col]) litPaint else dimPaint,
                )
            }
        }
    }

    // ---- Pure-Kotlin color math (JVM-testable without Android framework mocks) ----

    internal fun withAlpha(argb: Int, alpha: Int): Int =
        ((alpha.coerceIn(0, 255)) shl 24) or (argb and 0x00FFFFFF)

    internal fun contrastWithWhite(argb: Int): Double {
        val lum = relativeLuminance(argb)
        return (1.0 + 0.05) / (lum + 0.05)
    }

    internal fun relativeLuminance(argb: Int): Double {
        fun linear(channel: Int): Double {
            val c = channel / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        val r = linear((argb ushr 16) and 0xFF)
        val g = linear((argb ushr 8) and 0xFF)
        val b = linear(argb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    internal fun rgbToHsl(argb: Int, out: FloatArray) {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC
        val l = (maxC + minC) / 2f
        val s: Float
        val h: Float

        if (delta == 0f) {
            h = 0f
            s = 0f
        } else {
            s = delta / (1f - abs(2f * l - 1f)).coerceAtLeast(1e-6f)
            val rawH = when (maxC) {
                r -> ((g - b) / delta) % 6f
                g -> ((b - r) / delta) + 2f
                else -> ((r - g) / delta) + 4f
            }
            h = ((rawH * 60f) + 360f) % 360f
        }
        out[0] = h
        out[1] = s.coerceIn(0f, 1f)
        out[2] = l.coerceIn(0f, 1f)
    }

    internal fun hslToRgb(h: Float, s: Float, l: Float): Int {
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val m = l - c / 2f
        val (rf, gf, bf) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((rf + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((gf + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((bf + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
