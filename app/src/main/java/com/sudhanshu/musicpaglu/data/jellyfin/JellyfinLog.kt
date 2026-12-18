package com.sudhanshu.musicpaglu.data.jellyfin

import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

/**
 * What the Jellyfin client did, for "Copy log" in its Settings card: the
 * beta's way to hear what went wrong on servers nobody here can test.
 *
 * Every line goes through [redact] first, so no token, password, Quick
 * Connect secret or `api_key` reaches it, and a failed request is logged by
 * its path alone (the query is dropped). Also written to logcat under the
 * tag "Jellyfin". Kept in memory only, the last [MAX_LINES] lines.
 */
object JellyfinLog {
    const val TAG = "Jellyfin"
    private const val MAX_LINES = 300

    private val lines = ArrayDeque<String>()
    private val clock = SimpleDateFormat("HH:mm:ss.SSS", Locale.ROOT)

    /** Off in unit tests, where android.util.Log is not there. */
    @Volatile var toLogcat: Boolean = true

    fun i(message: String) = add("I", message)

    fun w(message: String) = add("W", message)

    /** A request that failed: its [status] (0 for no answer), its path and a short reason. */
    fun failed(method: String, path: String, status: Int, reason: String) {
        val code = if (status > 0) status.toString() else "no answer"
        w("$method ${pathOnly(path)} → $code: $reason")
    }

    /** The log, oldest line first, with the app and device lines above it. */
    fun text(header: String): String = synchronized(lines) {
        buildString {
            appendLine(header)
            lines.forEach { appendLine(it) }
        }
    }

    fun clear() = synchronized(lines) { lines.clear() }

    private fun add(level: String, message: String) {
        val line = redact(message).take(400)
        synchronized(lines) {
            lines.addLast("${clock.format(Date())} $level $line")
            while (lines.size > MAX_LINES) lines.removeFirst()
        }
        if (toLogcat) {
            runCatching {
                if (level == "W") android.util.Log.w(TAG, line) else android.util.Log.i(TAG, line)
            }
        }
    }

    /** [path] without its query: the query is where a secret would be. */
    fun pathOnly(path: String): String = path.substringBefore('?').substringBefore('#')

    private val secretPatterns = listOf(
        // Token="…" in a MediaBrowser header, and the other header forms.
        Regex("(?i)(token\\s*=\\s*\")[^\"]*(\")") to "$1***$2",
        Regex("(?i)(x-(emby|mediabrowser)-token\\s*[:=]\\s*)\\S+") to "$1***",
        Regex("(?i)(authorization\\s*[:=]\\s*)[^\\n]+") to "$1***",
        // Query values and JSON fields that are secrets.
        Regex("(?i)((api_key|apikey|access_token|accesstoken|token|secret|pw|password)=)[^&\\s\"]+") to "$1***",
        Regex("(?i)(\"(AccessToken|Pw|Password|Secret|Token)\"\\s*:\\s*\")[^\"]*(\")") to "$1***$3",
    )

    /** [text] with every token, password and secret in it replaced by `***`. */
    fun redact(text: String): String =
        secretPatterns.fold(text) { acc, (pattern, replacement) -> pattern.replace(acc, replacement) }
}
