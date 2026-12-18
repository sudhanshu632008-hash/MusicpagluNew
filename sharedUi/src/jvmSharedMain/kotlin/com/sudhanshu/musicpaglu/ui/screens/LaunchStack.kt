package com.sudhanshu.musicpaglu.ui.screens

/** A page opened from a tile: the page's key, and the key of the page the tile is on. */
interface Launched {
    val key: String
    val parent: String
}

/**
 * The launches with [next] added: on top of the one whose page it was opened
 * from, or alone when it was opened from anywhere else. Null lets go of all.
 */
fun <T : Launched> stackWith(stack: List<T>, next: T?): List<T> {
    if (next == null) return emptyList()
    val under = stack.indexOfLast { it.key == next.parent }
    return if (under >= 0) stack.take(under + 1) + next else listOf(next)
}

/** The launches without [gone], nor whatever was launched from its page. */
fun <T : Launched> stackWithout(stack: List<T>, gone: T): List<T> {
    val at = stack.indexOf(gone)
    return if (at >= 0) stack.take(at) else stack
}

/** The launches left once [page] is back on screen: those that close onto it are done with. */
fun <T : Launched> stackSettledOn(stack: List<T>, page: String): List<T> {
    val at = stack.indexOfFirst { it.parent == page }
    return if (at >= 0) stack.take(at) else stack
}

/** The launch in [stack] that going from page [from] to page [to] opens or closes. */
fun <T : Launched> launchBetween(stack: List<T>, from: String, to: String): T? =
    stack.lastOrNull { (from == it.parent && to == it.key) || (from == it.key && to == it.parent) }

/**
 * Whether what belongs to the page under [top] (that page's controls in the
 * top bar) is to be drawn for [top]'s page to cover, with the page [pageKey]
 * up and the pages going from [current] to [target]:
 * - only for [top]'s own page;
 * - while its window is in flight ([inFlight]), growing or shrinking;
 * - before the page is aimed at, while its tile has yet to give way to it ([launched] false);
 * - while the page grows out of its tile.
 * Not once the page is up and still, nor for a page that came up some other
 * way (no launch ran, so [launched] stayed false): drawn then, it sat on the page.
 */
fun coversParent(
    top: Launched?,
    pageKey: String,
    launched: Boolean,
    inFlight: Boolean,
    current: String,
    target: String,
): Boolean {
    if (top == null || top.key != pageKey) return false
    if (inFlight) return true
    if (target != pageKey) return !launched
    return current != pageKey && launchBetween(listOf(top), current, target) != null
}

/**
 * The page a card opens, by key, when its page can grow out of its artwork:
 * its browse id, unless the card plays ([videoId]) or is one of the device's
 * folders (Downloads, Local Music...), which have no artwork to grow out of.
 * What is kept on the device under a cover of its own (a downloaded or offline
 * playlist, an album or artist grouped off the files' tags) launches as any
 * other release does.
 */
fun cardLaunchKey(browseId: String?, videoId: String?): String? =
    browseId?.takeIf {
        videoId == null && (!it.startsWith("local:") || DEVICE_RELEASE_PREFIXES.any(it::startsWith))
    }

/** The ids under `local:` that are releases rather than folders. */
private val DEVICE_RELEASE_PREFIXES = listOf("local:playlist:", "local:offline:", "local:group:")
