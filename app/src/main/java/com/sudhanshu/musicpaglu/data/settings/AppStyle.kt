package com.sudhanshu.musicpaglu.data.settings

/**
 * What the app's bars, menus and cards are made of. One choice in Settings,
 * kept as the two switches it replaced: [AppSettings.liquidGlass] and
 * [AppSettings.reduceDynamicBlur].
 */
enum class AppStyle {
    /** Liquid glass: the page behind, bent and blurred. */
    GLASS,

    /** The frosted blur the app wears with liquid glass off. */
    FROST,

    /** Solid fills, nothing sampled or blurred. */
    SOLID,
    ;

    companion object {
        /** The style two switches amount to. Solid wins: it is what is drawn when both are on. */
        fun of(liquidGlass: Boolean, reduceDynamicBlur: Boolean): AppStyle = when {
            reduceDynamicBlur -> SOLID
            liquidGlass -> GLASS
            else -> FROST
        }

        /** The styles there are to choose from. Glass needs Android 12; older devices choose between the other two. */
        fun choices(glassSupported: Boolean): List<AppStyle> = if (glassSupported) entries else listOf(FROST, SOLID)
    }
}

/**
 * What the full player's buttons, chips and panels are made of, apart from
 * the rest of the app: the app's own style, or one of the three for the
 * player alone (glass in the app and frost in the player, say).
 */
enum class PlayerStyle {
    /** The same as the app's [AppStyle]. */
    FOLLOW_APP,
    GLASS,
    FROST,
    SOLID,
    ;

    /** The style the player wears, with the app in [app]. Glass falls back to frost where it is not supported. */
    fun resolve(app: AppStyle, glassSupported: Boolean): AppStyle = when (this) {
        FOLLOW_APP -> app
        GLASS -> if (glassSupported) AppStyle.GLASS else AppStyle.FROST
        FROST -> AppStyle.FROST
        SOLID -> AppStyle.SOLID
    }

    companion object {
        /** The choices there are. Glass needs Android 12. */
        fun choices(glassSupported: Boolean): List<PlayerStyle> =
            if (glassSupported) entries else listOf(FOLLOW_APP, FROST, SOLID)
    }
}
