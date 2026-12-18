package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * "Hide user info" over the credit lines: a playlist names its owner, which
 * for the user's own is their name. The app puts the signed-in names and
 * handles here while the setting is on (empty while it is off), and every
 * place that draws a page's or a card's credit line passes it through [hide].
 * Display only: nothing stored or sent is changed.
 */
object OwnerMask {
    private var pattern by mutableStateOf<Regex?>(null)
    private var standIn = ""

    /** [names] to hide, each shown as [placeholder]. */
    fun set(names: Collection<String>, placeholder: String) {
        standIn = placeholder
        val words = names.map { it.trim().removePrefix("@") }.filter { it.length > 1 }.distinct()
            // Longest first, so a name holding a shorter one goes whole.
            .sortedByDescending { it.length }
        val next = if (words.isEmpty()) {
            null
        } else {
            Regex(
                "(?<![\\p{L}\\p{N}])@?(?:" + words.joinToString("|") { Regex.escape(it) } + ")(?![\\p{L}\\p{N}])",
                RegexOption.IGNORE_CASE,
            )
        }
        if (next?.pattern != pattern?.pattern) pattern = next
    }

    /** [line] with the hidden names replaced. */
    fun hide(line: String): String = pattern?.replace(line) { standIn } ?: line
}
