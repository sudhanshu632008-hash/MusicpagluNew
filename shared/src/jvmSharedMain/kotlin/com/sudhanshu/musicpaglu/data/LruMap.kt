package com.sudhanshu.musicpaglu.data

import java.util.Collections

/**
 * A map that holds the [max] entries used last. When one more is put in, the
 * entry that was read or written longest ago is dropped, and only that one.
 *
 * For the small lookups that used to be emptied whole when they were full:
 * that dropped the entry of the track that is playing with the rest.
 *
 * Safe from any thread for single calls. A walk over [MutableMap.entries],
 * keys or values must hold the map's own lock (`synchronized(map) { … }`),
 * because a read moves an entry and so counts as a change.
 */
internal fun <K, V> lruMap(max: Int): MutableMap<K, V> =
    Collections.synchronizedMap(
        object : LinkedHashMap<K, V>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > max
        },
    )
