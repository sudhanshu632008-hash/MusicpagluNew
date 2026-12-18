package com.sudhanshu.musicpaglu.data

/**
 * A map of at most [capacity] entries, safe from any thread. When it is full,
 * the entry used least recently goes out.
 *
 * For the caches that are kept for the life of the process and that grew
 * with each track, row or page seen: a long session filled them without end.
 */
class BoundedMap<K : Any, V : Any>(private val capacity: Int) {
    init {
        require(capacity > 0) { "capacity must be positive" }
    }

    private val entries = object : LinkedHashMap<K, V>(minOf(capacity, 64), 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>) = size > capacity
    }

    @Synchronized
    operator fun get(key: K): V? = entries[key]

    @Synchronized
    operator fun set(key: K, value: V) {
        entries[key] = value
    }

    /** Puts [value] for [key] and gives the value it replaced. */
    @Synchronized
    fun put(key: K, value: V): V? = entries.put(key, value)

    /** Puts [value] only when [key] has none; gives the value already there. */
    @Synchronized
    fun putIfAbsent(key: K, value: V): V? = entries.putIfAbsent(key, value)

    @Synchronized
    fun remove(key: K): V? = entries.remove(key)

    @Synchronized
    operator fun contains(key: K): Boolean = entries.containsKey(key)

    @Synchronized
    fun clear() = entries.clear()

    val size: Int
        @Synchronized get() = entries.size
}
