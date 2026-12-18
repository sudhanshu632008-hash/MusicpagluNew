package com.sudhanshu.musicpaglu.ui.seasonal

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/*
 * The seasons the app dresses up for, with Settings › Appearance › Seasonal
 * Decorations on. One place says when each runs, so a touch for another
 * holiday is a new entry here and a check of [Seasons.now] where it draws.
 */

/** A stretch of the year with a touch of its own. */
enum class Season {
    /** 1 December to 5 January: snow behind the main tabs. */
    WINTER_HOLIDAYS,
}

object Seasons {
    /**
     * Set by the debug settings command (`season_forced`) to see the winter
     * touches outside their dates. Never persisted, never set in a release.
     */
    var forced by mutableStateOf(false)

    /** The season of a [month] (1 to 12) and [day] of the month, or null. Pure, for the tests. */
    fun seasonOn(month: Int, day: Int): Season? = when {
        month == 12 -> Season.WINTER_HOLIDAYS
        month == 1 && day <= WINTER_LAST_JANUARY_DAY -> Season.WINTER_HOLIDAYS
        else -> null
    }

    /** The season today, on the device's own calendar (or the forced one). */
    fun now(): Season? {
        if (forced) return Season.WINTER_HOLIDAYS
        val today = java.time.LocalDate.now()
        return seasonOn(today.monthValue, today.dayOfMonth)
    }

    /** The last day of January that is still the winter holidays (Twelfth Night). */
    private const val WINTER_LAST_JANUARY_DAY = 5
}
