package com.sudhanshu.musicpaglu.data.settings

import com.sudhanshu.musicpaglu.data.canvas.AnimatedArtKind
import com.sudhanshu.musicpaglu.ui.components.DialTileStyle

/**
 * The settings that decide how much each frame has to draw, as they stand.
 *
 * Performance mode is a preset over these: turned on, it keeps what they were
 * and sets [LOW_COST]; turned off, it puts back what it kept. Each setting
 * keeps its own row in Settings, so what the mode did can be seen and any one
 * of them changed while it is on.
 *
 * The display's refresh rate ("High performance mode" in Settings) is not one
 * of them. It was, while that switch could only be on with full effects, and
 * so Performance mode turned it off: the person who wanted both the lightest
 * drawing and the fastest display could not have them.
 *
 * [disableHaptics] draws nothing, but it is here for the same person: the
 * mode is the one switch for a phone that has little to spare, and a
 * vibration is work that phone can go without.
 */
data class EffectSettings(
    val appStyle: AppStyle,
    val reduceAnimation: Boolean,
    val ambientBackground: Boolean,
    val dialTileStyle: DialTileStyle,
    val lyricsBlur: Boolean,
    val animatedCanvas: Boolean,
    val disableHaptics: Boolean,
    /** The blur under the top bar. */
    val topBarBlur: Boolean = LOW_COST_TOP_BAR_BLUR,
    /** The full player's style. Its theme (the colours) is not the mode's to change. */
    val playerStyle: PlayerStyle = LOW_COST_PLAYER_STYLE,
    /** How hard Automix analysis works. */
    val automixMode: AutomixPerformanceMode = LOW_COST_AUTOMIX_MODE,
    /** The kinds of moving artwork switched on in Appearance (their order is not changed). */
    val animatedArt: Set<AnimatedArtKind> = emptySet(),
) {
    /**
     * One line for the prefs: [FORMAT], then the fields in order, with `;`
     * between. [animatedArt] is its kinds' names with `,` between.
     */
    fun encode(): String = listOf(
        FORMAT,
        appStyle.name,
        reduceAnimation,
        ambientBackground,
        dialTileStyle.name,
        lyricsBlur,
        animatedCanvas,
        disableHaptics,
        topBarBlur,
        playerStyle.name,
        automixMode.name,
        AnimatedArtKind.entries.filter { it in animatedArt }.joinToString(",") { it.name },
    ).joinToString(SEPARATOR)

    companion object {
        private const val SEPARATOR = ";"
        private const val FIELDS = 11

        /** The fields a build from before the top bar, player style, Automix and artwork joined wrote. */
        private const val FIELDS_V2 = 7

        /** The fields a build from before the haptics joined the list wrote. */
        private const val FIELDS_BEFORE_HAPTICS = 6

        /**
         * First on the line since the haptics joined the list. Without it a
         * line of seven could be this one or the old one with the refresh
         * rate, and the two do not read the same.
         */
        private const val FORMAT = "v3"
        private const val FORMAT_V2 = "v2"

        private const val LOW_COST_TOP_BAR_BLUR = false
        private val LOW_COST_PLAYER_STYLE = PlayerStyle.SOLID
        private val LOW_COST_AUTOMIX_MODE = AutomixPerformanceMode.EFFICIENT

        /** What Performance mode sets: nothing sampled, blurred or kept moving. */
        val LOW_COST = EffectSettings(
            appStyle = AppStyle.SOLID,
            reduceAnimation = true,
            ambientBackground = false,
            dialTileStyle = DialTileStyle.NONE,
            lyricsBlur = false,
            animatedCanvas = false,
            disableHaptics = true,
            topBarBlur = LOW_COST_TOP_BAR_BLUR,
            playerStyle = LOW_COST_PLAYER_STYLE,
            automixMode = LOW_COST_AUTOMIX_MODE,
            animatedArt = emptySet(),
        )

        /**
         * What [encode] wrote, or null for anything else.
         *
         * Older lines are still read. A v2 line has no top bar, player style,
         * Automix or artwork; a build from before the haptics joined the list
         * wrote six fields and no [FORMAT]; one from before the refresh rate
         * left it wrote that third of seven, and it is passed over. A field
         * that the older build's mode did not touch reads as [LOW_COST]'s
         * value, which [restored] leaves as the person has it now.
         */
        fun decode(text: String?): EffectSettings? {
            val all = text?.split(SEPARATOR) ?: return null
            val low = LOW_COST
            val lowTail = listOf(
                low.topBarBlur.toString(),
                low.playerStyle.name,
                low.automixMode.name,
                "",
            )
            val parts = when {
                all.size == FIELDS + 1 && all[0] == FORMAT -> all.drop(1)
                all.size == FIELDS_V2 + 1 && all[0] == FORMAT_V2 -> all.drop(1) + lowTail
                all.size == FIELDS_BEFORE_HAPTICS -> all + low.disableHaptics.toString() + lowTail
                all.size == FIELDS_BEFORE_HAPTICS + 1 ->
                    all.take(2) + all.drop(3) + low.disableHaptics.toString() + lowTail
                else -> return null
            }
            return runCatching {
                if (all.size == FIELDS_BEFORE_HAPTICS + 1) all[2].toBooleanStrict()
                EffectSettings(
                    appStyle = AppStyle.valueOf(parts[0]),
                    reduceAnimation = parts[1].toBooleanStrict(),
                    ambientBackground = parts[2].toBooleanStrict(),
                    dialTileStyle = DialTileStyle.valueOf(parts[3]),
                    lyricsBlur = parts[4].toBooleanStrict(),
                    animatedCanvas = parts[5].toBooleanStrict(),
                    disableHaptics = parts[6].toBooleanStrict(),
                    topBarBlur = parts[7].toBooleanStrict(),
                    playerStyle = PlayerStyle.valueOf(parts[8]),
                    automixMode = AutomixPerformanceMode.valueOf(parts[9]),
                    animatedArt = if (parts[10].isEmpty()) {
                        emptySet()
                    } else {
                        parts[10].split(",").map { AnimatedArtKind.valueOf(it) }.toSet()
                    },
                )
            }.getOrNull()
        }

        /**
         * What to set when the mode ends, having been turned on over [saved]
         * with the settings standing at [now]. A setting still at its
         * [LOW_COST] value goes back to what it was; one that was changed
         * while the mode was on was changed on purpose, and stays.
         */
        fun restored(saved: EffectSettings, now: EffectSettings): EffectSettings {
            fun <T> pick(field: (EffectSettings) -> T): T =
                if (field(now) == field(LOW_COST)) field(saved) else field(now)
            return EffectSettings(
                appStyle = pick { it.appStyle },
                reduceAnimation = pick { it.reduceAnimation },
                ambientBackground = pick { it.ambientBackground },
                dialTileStyle = pick { it.dialTileStyle },
                lyricsBlur = pick { it.lyricsBlur },
                animatedCanvas = pick { it.animatedCanvas },
                disableHaptics = pick { it.disableHaptics },
                topBarBlur = pick { it.topBarBlur },
                playerStyle = pick { it.playerStyle },
                automixMode = pick { it.automixMode },
                animatedArt = pick { it.animatedArt },
            )
        }
    }
}
