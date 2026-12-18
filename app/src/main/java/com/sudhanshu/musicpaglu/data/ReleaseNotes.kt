package com.sudhanshu.musicpaglu.data

private val OLD_BRAND_TITLE = Regex("""^(\s*#*\s*)(?:BitChord(?:\s+Dial)?|Dial)\b""", RegexOption.IGNORE_CASE)
private val OLD_BRAND_INLINE = Regex("""(?<!speed\s)(?<!mixes\s)(?<!artist\s)\b(?:BitChord(?:\s+Dial)?|Dial)\b""", RegexOption.IGNORE_CASE)

internal fun dialReleaseNotes(notes: String): String {
    val end = notes.indexOf('\n').let { if (it < 0) notes.length else it }
    val first = notes.substring(0, end).replaceFirst(OLD_BRAND_TITLE, "$1Music Paglu")
    val rest = notes.substring(end).replace(OLD_BRAND_INLINE, "Music Paglu")
    return first + rest
}

private val VERSION_TITLE = Regex("""^\s*#*\s*(?:BitChord(?:\s+Dial)?|Dial|Music\s+Paglu)?\s*v?\d+(?:\.\d+)+(?:-[\w.]+)?\s*$""", RegexOption.IGNORE_CASE)

internal fun withoutVersionTitle(notes: String): String {
    val body = notes.trimStart('\n', '\r')
    val end = body.indexOf('\n').let { if (it < 0) body.length else it }
    if (!VERSION_TITLE.matches(body.substring(0, end).trimEnd('\r'))) return notes
    return body.substring(end).trimStart('\n', '\r', ' ')
}
