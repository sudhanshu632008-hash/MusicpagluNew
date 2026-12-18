package com.sudhanshu.musicpaglu.data.settings

import com.sudhanshu.musicpaglu.ui.components.DialTileStyle

/**
 * Settings › Appearance's Quick Themes: one tap sets the look of the whole
 * app to a preset. A preset only writes the settings it names; everything
 * else (accent colours, Reduce animation, the language...) stays as it is.
 */
enum class QuickTheme { DEFAULT, APPLE, GOOGLE }

/** Every setting a Quick Theme writes. */
data class QuickThemeValues(
    val themeMode: ThemeMode,
    val appFont: AppFont,
    /** The Allo font's axes; only applied with [AppFont.ALLO]. */
    val alloFont: AlloFontSettings,
    val appStyle: AppStyle,
    val ambientBackground: Boolean,
    /** "Dynamic Theme" (once "Match playing song"), under the ambient background. */
    val ambientFollowsArtwork: Boolean,
    val playerStyle: PlayerStyle,
    val progressBar: ProgressBarStyle,
    val miniPlayerShape: MiniPlayerShape,
    val dialTileStyle: DialTileStyle,
    val playerLayout: PlayerLayout,
    /**
     * The Player Blur Style a preset holds, or null where it leaves it free
     * (Default and Apple); for the settings as they are, the one picked.
     */
    val playerTheme: PlayerTheme? = null,
)

object QuickThemes {
    fun values(theme: QuickTheme): QuickThemeValues = when (theme) {
        QuickTheme.DEFAULT -> QuickThemeValues(
            themeMode = ThemeMode.SYSTEM,
            appFont = AppFont.ALLO,
            alloFont = AlloFontSettings.DEFAULT,
            appStyle = AppStyle.FROST,
            ambientBackground = true,
            ambientFollowsArtwork = true,
            playerStyle = PlayerStyle.FOLLOW_APP,
            progressBar = ProgressBarStyle.GLOW,
            miniPlayerShape = MiniPlayerShape.SQUARED,
            dialTileStyle = DialTileStyle.EDGE,
            playerLayout = PlayerLayout.YT_MUSIC,
        )
        QuickTheme.APPLE -> QuickThemeValues(
            themeMode = ThemeMode.SYSTEM,
            appFont = AppFont.CLASSIC,
            alloFont = AlloFontSettings.DEFAULT,
            appStyle = AppStyle.GLASS,
            // Off when the theme is picked, but free: see [freeAmbient].
            ambientBackground = false,
            ambientFollowsArtwork = true,
            playerStyle = PlayerStyle.FOLLOW_APP,
            // "Solid" progress bar: the Plain style, a solid line.
            progressBar = ProgressBarStyle.PLAIN,
            miniPlayerShape = MiniPlayerShape.CIRCULAR,
            dialTileStyle = DialTileStyle.GLASS,
            playerLayout = PlayerLayout.APPLE_MUSIC,
        )
        QuickTheme.GOOGLE -> QuickThemeValues(
            themeMode = ThemeMode.VIBRANT,
            appFont = AppFont.ALLO,
            alloFont = AlloFontSettings.DEFAULT.copy(roundness = GOOGLE_ROUNDNESS),
            appStyle = AppStyle.SOLID,
            // Off: the Google look is the flat page, not the coloured blobs.
            ambientBackground = false,
            ambientFollowsArtwork = true,
            playerStyle = PlayerStyle.FOLLOW_APP,
            progressBar = ProgressBarStyle.SQUIGGLE,
            // A default the theme sets, not one it holds: see [heldMiniShape].
            miniPlayerShape = MiniPlayerShape.CIRCULAR,
            dialTileStyle = DialTileStyle.NONE,
            playerLayout = PlayerLayout.MATERIAL_YOU,
            // The flat colour behind the Material You player: its only background that works.
            playerTheme = PlayerTheme.COLOR,
        )
    }

    /** The settings as they are now, in a preset's terms. */
    fun current(): QuickThemeValues = QuickThemeValues(
        themeMode = AppSettings.themeMode.value,
        appFont = CustomizationSettings.appFont.value,
        alloFont = CustomizationSettings.alloFont.value,
        appStyle = AppStyle.of(AppSettings.liquidGlass.value, AppSettings.reduceDynamicBlur.value),
        ambientBackground = CustomizationSettings.ambientBackground.value,
        ambientFollowsArtwork = CustomizationSettings.ambientFollowsArtwork.value,
        playerStyle = AppSettings.playerStyle.value,
        progressBar = CustomizationSettings.progressBarStyle.value,
        miniPlayerShape = CustomizationSettings.miniPlayerShape.value,
        dialTileStyle = CustomizationSettings.dialTileStyle.value,
        playerLayout = AppSettings.playerLayout.value,
        playerTheme = AppSettings.playerTheme.value,
    )

    /**
     * The preset [now] is, or null when it is none of them exactly. The Allo
     * axes count only while Allo is the font: with Classic they are unused.
     */
    fun matching(now: QuickThemeValues): QuickTheme? =
        QuickTheme.entries.firstOrNull { theme -> matchesTheme(theme, now) }

    /**
     * Whether [theme] holds its Mini Player Shape: Apple does; Default and
     * Google only set theirs when picked, and the shape can be changed after
     * without leaving them (nor is it greyed with them).
     */
    fun heldMiniShape(theme: QuickTheme): Boolean = theme == QuickTheme.APPLE

    /**
     * Whether [theme] leaves the Player Style (glass, frost or solid in the
     * player) free: Default sets Follow App when picked, and another can be
     * chosen after without leaving it. Apple and Google hold theirs.
     */
    fun freePlayerStyle(theme: QuickTheme): Boolean = theme == QuickTheme.DEFAULT

    /**
     * Whether [theme] leaves the App Style (glass, frost or solid) free:
     * Default sets Frost when picked, and another can be chosen after without
     * leaving it (nor is it greyed with it). Apple and Google hold theirs.
     */
    fun freeAppStyle(theme: QuickTheme): Boolean = theme == QuickTheme.DEFAULT

    /** Whether the settings [now] are [theme]'s, its free defaults ([heldMiniShape]) aside. */
    fun matchesTheme(theme: QuickTheme, now: QuickThemeValues): Boolean {
        val preset = values(theme)
        var seen = if (heldMiniShape(theme)) now else now.copy(miniPlayerShape = preset.miniPlayerShape)
        if (freeAmbient(theme)) seen = seen.copy(ambientBackground = preset.ambientBackground)
        if (freeThemeMode(theme)) seen = seen.copy(themeMode = preset.themeMode)
        if (freeDynamicAccent(theme)) seen = seen.copy(ambientFollowsArtwork = preset.ambientFollowsArtwork)
        if (freePlayerLayout(theme)) seen = seen.copy(playerLayout = preset.playerLayout)
        if (freeProgressBar(theme)) seen = seen.copy(progressBar = preset.progressBar)
        if (freePlayerStyle(theme)) seen = seen.copy(playerStyle = preset.playerStyle)
        if (freeAppStyle(theme)) seen = seen.copy(appStyle = preset.appStyle)
        return matches(preset, seen)
    }

    /**
     * Whether [theme] leaves the Player Layout free: Apple sets Apple Music's
     * when picked, and any other (YouTube Music, Material You) can be chosen
     * after without leaving the theme. Default and Google hold theirs.
     */
    fun freePlayerLayout(theme: QuickTheme): Boolean = theme == QuickTheme.APPLE

    /**
     * Whether [theme] leaves the Progress Bar style free: Apple sets its plain
     * bar when picked, Google its Squiggle and Default its Glow, and another
     * can be chosen after (or set by a layout, as Material You's squiggle is)
     * without leaving the theme. All three now.
     */
    @Suppress("UNUSED_PARAMETER")
    fun freeProgressBar(theme: QuickTheme): Boolean = true

    /**
     * Whether [theme] leaves the Theme (System, Light, Dark, Vibrant) free:
     * Default and Apple set System when picked, and another can be chosen
     * after without leaving them. Google holds its Vibrant.
     */
    fun freeThemeMode(theme: QuickTheme): Boolean = theme != QuickTheme.GOOGLE

    /**
     * Whether [theme] leaves Dynamic Color Accent free: Apple turns it on when
     * picked, and it can be turned off (for colours of one's own) without
     * leaving the theme. Default and Google hold theirs.
     */
    fun freeDynamicAccent(theme: QuickTheme): Boolean = theme == QuickTheme.APPLE

    /**
     * Whether [theme] leaves the Ambient Background free: Apple sets it off
     * when picked, and it can be turned on after without leaving the theme
     * (nor is it greyed with it). Default and Google hold theirs.
     */
    fun freeAmbient(theme: QuickTheme): Boolean = theme == QuickTheme.APPLE

    internal fun matches(preset: QuickThemeValues, now: QuickThemeValues): Boolean {
        val fontsMatch = preset.appFont == now.appFont &&
            (preset.appFont != AppFont.ALLO || preset.alloFont == now.alloFont)
        // A preset that leaves the blur style free matches whichever is picked.
        return fontsMatch &&
            preset.copy(alloFont = now.alloFont, appFont = now.appFont, playerTheme = preset.playerTheme ?: now.playerTheme) == now
    }

    /** Writes every setting [theme] names, and nothing else. */
    fun apply(theme: QuickTheme) {
        val v = values(theme)
        AppSettings.setThemeMode(v.themeMode)
        CustomizationSettings.setAppFont(v.appFont)
        if (v.appFont == AppFont.ALLO) CustomizationSettings.setAlloFont(v.alloFont)
        AppSettings.setAppStyle(v.appStyle)
        CustomizationSettings.setAmbientBackground(v.ambientBackground)
        CustomizationSettings.setAmbientFollowsArtwork(v.ambientFollowsArtwork)
        AppSettings.setPlayerStyle(v.playerStyle)
        // The layout first: a switch into Material You would set its own seek bar.
        AppSettings.setPlayerLayout(v.playerLayout)
        CustomizationSettings.setProgressBarStyle(v.progressBar)
        CustomizationSettings.setMiniPlayerShape(v.miniPlayerShape)
        CustomizationSettings.setDialTileStyle(v.dialTileStyle)
        v.playerTheme?.let(AppSettings::setPlayerTheme)
        startingPlayerThemeFor(theme)?.let(AppSettings::setPlayerTheme)
        dieStyleFor(theme)?.let(DialSettings::setLuckyDieStyle)
    }

    /**
     * The player blur style [theme] starts with, where it leaves the style
     * free afterwards: Default (the artwork's own colours hung off its foot)
     * for Default and Apple. Set once, when the theme is picked, like
     * [dieStyleFor]: another blur style picked afterwards keeps the theme.
     */
    fun startingPlayerThemeFor(theme: QuickTheme): PlayerTheme? = when (theme) {
        QuickTheme.DEFAULT, QuickTheme.APPLE -> PlayerTheme.DEFAULT
        QuickTheme.GOOGLE -> null
    }

    /**
     * The die style [theme] starts with: the Classic die for Default and Apple;
     * the Google theme's own die is drawn on its cookie tile whatever is set.
     * Set once, when the theme is picked, and not part of what the theme holds
     * ([matchesTheme]): picking another die afterwards keeps the theme.
     */
    fun dieStyleFor(theme: QuickTheme): LuckyDieStyle? = when (theme) {
        QuickTheme.DEFAULT, QuickTheme.APPLE -> LuckyDieStyle.CLASSIC
        QuickTheme.GOOGLE -> null
    }

    private const val GOOGLE_ROUNDNESS = 100

    /** The stored pick that means Custom. */
    const val CUSTOM = "CUSTOM"

    /**
     * The preset the app is in, or null for Custom: the preset last picked
     * ([stored]) while its settings still all hold in [now]; Custom once
     * picked, or once one of them is changed. Never picked (an older install),
     * the preset the settings match, if any.
     */
    fun active(stored: String?, now: QuickThemeValues): QuickTheme? = when (stored) {
        null -> matching(now)
        CUSTOM -> null
        else -> QuickTheme.entries.firstOrNull { it.name == stored }?.takeIf { matchesTheme(it, now) }
    }

    /** Picks [theme]: applies it and remembers the pick. The saved Custom theme is left as it is. */
    fun select(theme: QuickTheme) {
        apply(theme)
        CustomizationSettings.setQuickThemeSelected(theme.name)
    }

    /** Picks Custom: back to the saved Custom theme where there is one; else the settings stay, now free to change. */
    fun selectCustom() {
        CustomizationSettings.setQuickThemeSelected(CUSTOM)
        CustomizationSettings.customTheme.value?.let { decodeCustom(it) }?.let { applyCustom(it) }
    }

    /** Saves the settings as they are as the Custom theme. */
    fun saveCustom() {
        CustomizationSettings.setCustomTheme(encodeCustom(currentCustom()))
    }

    /**
     * Quick Themes' Save, from any theme: everything in effect now (a
     * preset's held settings included) kept as the Custom theme, and Custom
     * picked, so picking it later brings back exactly this.
     */
    fun saveAsCustom() {
        saveCustom()
        CustomizationSettings.setQuickThemeSelected(CUSTOM)
    }

    /** The settings as they are now, everything a Custom theme keeps. */
    fun currentCustom(): CustomThemeValues = CustomThemeValues(
        values = current(),
        materialYouScheme = AppSettings.materialYouScheme.value,
        miniPlayerColor = CustomizationSettings.miniPlayerColor.value,
    )

    fun applyCustom(custom: CustomThemeValues) {
        val v = custom.values
        AppSettings.setThemeMode(v.themeMode)
        CustomizationSettings.setAppFont(v.appFont)
        CustomizationSettings.setAlloFont(v.alloFont)
        AppSettings.setAppStyle(v.appStyle)
        CustomizationSettings.setAmbientBackground(v.ambientBackground)
        CustomizationSettings.setAmbientFollowsArtwork(v.ambientFollowsArtwork)
        AppSettings.setPlayerStyle(v.playerStyle)
        AppSettings.setPlayerLayout(v.playerLayout)
        CustomizationSettings.setProgressBarStyle(v.progressBar)
        CustomizationSettings.setMiniPlayerShape(v.miniPlayerShape)
        CustomizationSettings.setDialTileStyle(v.dialTileStyle)
        v.playerTheme?.let(AppSettings::setPlayerTheme)
        AppSettings.setMaterialYouScheme(custom.materialYouScheme)
        CustomizationSettings.setMiniPlayerColor(custom.miniPlayerColor)
    }

    /** One line of key=value pairs: names for the choices, numbers for the font's axes. */
    fun encodeCustom(c: CustomThemeValues): String = listOf(
        "theme" to c.values.themeMode.name,
        "font" to c.values.appFont.name,
        "weight" to c.values.alloFont.weight.toString(),
        "roundness" to c.values.alloFont.roundness.toString(),
        "optical" to c.values.alloFont.opticalSize.toString(),
        "style" to c.values.appStyle.name,
        "ambient" to c.values.ambientBackground.toString(),
        "dynamic" to c.values.ambientFollowsArtwork.toString(),
        "player" to c.values.playerStyle.name,
        "bar" to c.values.progressBar.name,
        "mini" to c.values.miniPlayerShape.name,
        "tile" to c.values.dialTileStyle.name,
        "layout" to c.values.playerLayout.name,
        "blur" to (c.values.playerTheme?.name ?: ""),
        "my" to c.materialYouScheme.name,
        "miniColor" to c.miniPlayerColor.name,
    ).joinToString(";") { (k, v) -> "$k=$v" }

    /** Reads [encodeCustom]'s line back; anything missing or unknown is taken from the settings as they are. */
    fun decodeCustom(line: String): CustomThemeValues? {
        val map = line.split(";").mapNotNull { part ->
            part.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] }
        }.toMap()
        if (map.isEmpty()) return null
        val now = runCatching { currentCustom() }.getOrNull() ?: return null
        val v = now.values
        fun <E : Enum<E>> pick(key: String, entries: List<E>, fallback: E): E =
            entries.firstOrNull { it.name == map[key] } ?: fallback
        return CustomThemeValues(
            values = QuickThemeValues(
                themeMode = pick("theme", ThemeMode.entries, v.themeMode),
                appFont = pick("font", AppFont.entries, v.appFont),
                alloFont = AlloFontSettings(
                    weight = map["weight"]?.toIntOrNull() ?: v.alloFont.weight,
                    roundness = map["roundness"]?.toIntOrNull() ?: v.alloFont.roundness,
                    opticalSize = map["optical"]?.toIntOrNull() ?: v.alloFont.opticalSize,
                ),
                appStyle = pick("style", AppStyle.entries, v.appStyle),
                ambientBackground = map["ambient"]?.toBooleanStrictOrNull() ?: v.ambientBackground,
                ambientFollowsArtwork = map["dynamic"]?.toBooleanStrictOrNull() ?: v.ambientFollowsArtwork,
                playerStyle = pick("player", PlayerStyle.entries, v.playerStyle),
                progressBar = pick("bar", ProgressBarStyle.entries, v.progressBar),
                miniPlayerShape = pick("mini", MiniPlayerShape.entries, v.miniPlayerShape),
                dialTileStyle = pick("tile", DialTileStyle.entries, v.dialTileStyle),
                playerLayout = pick("layout", PlayerLayout.entries, v.playerLayout),
                playerTheme = map["blur"]?.let { name -> PlayerTheme.entries.firstOrNull { it.name == name } } ?: v.playerTheme.takeIf { "blur" !in map },
            ),
            materialYouScheme = pick("my", MaterialYouScheme.entries, now.materialYouScheme),
            miniPlayerColor = pick("miniColor", MiniPlayerColor.entries, now.miniPlayerColor),
        )
    }
}

/**
 * A saved Custom theme: every setting a preset writes, and the few more the
 * listener tunes with them.
 *
 * Not the die style. It was kept here, and picking Custom (its tab, or Yes to
 * "swap to the custom theme?" on a locked setting) put back the die of the
 * moment Custom was saved: Accent, again and again, over a die set to Classic
 * since. The die is the Die Style setting's alone now; a line saved before
 * with `die=` in it has that part passed over.
 */
data class CustomThemeValues(
    val values: QuickThemeValues,
    val materialYouScheme: MaterialYouScheme,
    val miniPlayerColor: MiniPlayerColor,
)
