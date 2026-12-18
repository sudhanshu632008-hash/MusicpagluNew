package com.sudhanshu.musicpaglu.data

import android.content.Context
import android.content.Intent

/**
 * Controls on screen that the animated onboarding tour spotlights or anchors
 * gesture demonstrations to.
 */
enum class TourTarget {
    ACCOUNT,
    DIAL_GRID,
    DIAL_MENU,
    LIBRARY_MENU,
    MOOD_CHIPS,
    NAV_BAR,
    MINI_PLAYER,
    PLAY_BUTTON,
}

/**
 * Dial's 8-step animated onboarding tour (Steps 0 through 7):
 *
 *  - Step 0 ([SIGN_IN]): YouTube Music sign-in with "Skip for now".
 *  - Step 1 ([QUICK_THEME]): Pick a Quick Theme (Default / Apple / Google) live.
 *  - Step 2 ([DIAL]): Introduces the Speed Dial, nudging toward Mixes Dial and
 *    demonstrating how to pin & reorder tiles.
 *  - Step 3 ([DIAL_MENU]): Opens the `⋯` menu live to reveal page settings.
 *  - Step 4 ([FOR_YOU]): Scrolls below the dials to For You and demonstrates
 *    tapping mood badges to filter the feed.
 *  - Step 5 ([NAV_BAR]): Highlights the nav bar and opens the hold-to-press FAB
 *    menu, explaining how top options swap straight onto the bar.
 *  - Step 6 ([PLAYER]): Live mini-player horizontal swipe, swipe-up to expand the
 *    player screen, and holding Play for Audio Settings (using Rick Astley as
 *    the fallback track if nothing is loaded yet).
 *  - Step 7 ([COMPLETE]): Confetti bursting out of the 3×4 Dial logo.
 */
enum class OnboardingStep(val target: TourTarget? = null) {
    SIGN_IN,
    QUICK_THEME,
    DIAL(target = TourTarget.DIAL_GRID),
    DIAL_MENU(target = TourTarget.DIAL_MENU),
    FOR_YOU(target = TourTarget.MOOD_CHIPS),
    NAV_BAR(target = TourTarget.NAV_BAR),
    PLAYER(target = TourTarget.MINI_PLAYER),
    COMPLETE,
    ;

    /** Zero-based step index matching the 0..7 tutorial specification. */
    val stepIndex: Int get() = ordinal

    /** The step after this one, or null after [COMPLETE]. */
    fun next(): OnboardingStep? = entries.getOrNull(ordinal + 1)

    /** The step before this one, or null on [SIGN_IN]. */
    fun previous(): OnboardingStep? = entries.getOrNull(ordinal - 1)

    /** Whether the Back button / system back can navigate to an earlier step. */
    val canGoBack: Boolean get() = ordinal > 0

    /** Whether the fallback demo track should be hydrated when no song is playing yet. */
    val usesDemoSong: Boolean get() = this == QUICK_THEME || this == PLAYER

    companion object {
        val totalSteps: Int get() = entries.size
    }
}

/**
 * Whether the first-launch tour has been seen. Stored in a dedicated preferences
 * file so neither a backup import nor the stock settings test resurfaces it.
 */
object Onboarding {

    private const val PREFS = "dial_onboarding"
    private const val KEY_SEEN = "seen"

    fun shouldShow(context: Context): Boolean =
        !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SEEN, false)

    fun markSeen(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_SEEN, true).apply()
    }

    /**
     * Clears the seen flag and restarts the app so the full onboarding tour
     * plays from the splash screen just like a fresh install.
     */
    fun replay(context: Context) {
        val app = context.applicationContext
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_SEEN).commit()
        val launch = app.packageManager.getLaunchIntentForPackage(app.packageName)?.component ?: return
        app.startActivity(Intent.makeRestartActivityTask(launch))
        Runtime.getRuntime().exit(0)
    }
}
