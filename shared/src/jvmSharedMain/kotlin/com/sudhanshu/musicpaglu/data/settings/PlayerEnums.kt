package com.sudhanshu.musicpaglu.data.settings

/**
 * Stream bitrate ceiling on the YouTube fallback path — MEDIUM, HIGH and
 * LOSSLESS all mean "whatever the best available Opus format is" there; what
 * actually tells them apart is which other sources are allowed to answer
 * *before* YouTube gets asked. That part is [permits], and the rungs read:
 *
 * - [LOSSLESS] — the user's own addons and JioSaavn both asked.
 * - [HIGH] — the addons skipped, JioSaavn asked.
 * - [MEDIUM] and [LOW] — both skipped; YouTube's own Opus ladder is all there
 *   is, capped at [maxKbps].
 *
 * [hourly] is what the ceiling costs in data over an hour of listening, which
 * is the only part of this a user actually cares about on a metered plan.
 */
enum class AudioQuality(
    val maxKbps: Int,
    val label: String,
    val detail: String,
    val hourly: String,
) {
    LOW(64, "Low", "~64 kbps · smallest download", "29 MB/hr"),
    MEDIUM(Int.MAX_VALUE, "Medium", "Best available · ~171 kbps Opus", "77 MB/hr"),
    HIGH(Int.MAX_VALUE, "High", "JioSaavn up to 320kbps, YouTube fallback", "144 MB/hr"),
    LOSSLESS(Int.MAX_VALUE, "Lossless", "Your addons + JioSaavn, bit-exact where available", "300+ MB/hr"),
    ;
}

/** What the phone's main player stands on, below the artwork. */
enum class PlayerTheme {
    /** The artwork's own colours hung off its bottom edge, as a mesh. */
    DEFAULT,

    /** v1.5's four quantised blobs, drifting behind the whole screen. */
    LEGACY,

    /** The cover blurred across the whole screen, as the lyrics and queue are. */
    SIMPLE,

    /** One flat colour: the song's accent, darkened well below its controls. */
    COLOR,
}

/**
 * How the full player is laid out in an upright window. A landscape window
 * has one layout of its own, which does not change with this.
 */
enum class PlayerLayout {
    /**
     * The layout the player always had, after Apple Music: the cover, the
     * controls, and one row of buttons that opens the lyrics and the queue
     * in the place of the cover.
     */
    APPLE_MUSIC,

    /**
     * After YouTube Music: a row of option chips under the title, and the
     * queue in a sheet at the foot of the screen that opens in two steps.
     */
    YT_MUSIC,

    /**
     * The YT Music layout in Material You's dress: solid surfaces only, the
     * chips filled with the song's accent, a squircle play button that turns
     * into a slowly spinning cookie while the music plays, shaped controls in
     * the song's second accent, and an accent tab where the queue pulls up.
     */
    MATERIAL_YOU,
    ;

    /** Laid out as the YT Music layout is: [YT_MUSIC] and [MATERIAL_YOU]. */
    val ytBased: Boolean get() = this != APPLE_MUSIC
}

/** The surface that was last open inside the expanded player. */
enum class LastPlayerScreen {
    MAIN,
    LYRICS,
    QUEUE,
}

/**
 * The colours of the Material You layout: [DARK], a deep tone of the song's
 * accent with light words; [LIGHT], the bright accent with dark words; or
 * [MATCH_APP], whichever of the two the app's own theme is.
 */
enum class MaterialYouScheme { MATCH_APP, DARK, LIGHT }

/**
 * Whether [scheme] is the dark one, where the app's theme is dark when
 * [appDark] is (for the System theme, the phone's own dark or light).
 */
fun materialYouSchemeIsDark(scheme: MaterialYouScheme, appDark: Boolean): Boolean = when (scheme) {
    MaterialYouScheme.MATCH_APP -> appDark
    MaterialYouScheme.DARK -> true
    MaterialYouScheme.LIGHT -> false
}