package com.sudhanshu.musicpaglu.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A read that several parts of a launch ask for at about the same time, asked
 * of the account once: whoever asks while it is on its way waits for it, and
 * its answer is good for [keepMs] after. A read that fails is not kept.
 */
class SharedRead<K : Any, V : Any>(
    private val keepMs: Long,
    private val maxEntries: Int = 1,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private class Slot<V : Any> {
        val lock = Mutex()
        var answer: Pair<Long, V>? = null
    }

    // Access-ordered: the key asked for longest ago is the one let go.
    private val slots = LinkedHashMap<K, Slot<V>>(16, 0.75f, true)

    private fun slot(key: K): Slot<V> = synchronized(slots) {
        val slot = slots.getOrPut(key) { Slot() }
        while (slots.size > maxEntries) slots.remove(slots.keys.first())
        slot
    }

    /** The answer for [key]: a recent one, the one on its way, or [read]'s. */
    suspend fun recent(key: K, read: suspend () -> V): V {
        val slot = slot(key)
        return slot.lock.withLock {
            slot.answer?.takeIf { clock() - it.first in 0 until keepMs }?.second
                ?: read().also { slot.answer = clock() to it }
        }
    }

    /** [read]'s answer, always asked for; [recent] then gives it. */
    suspend fun fresh(key: K, read: suspend () -> V): V {
        val slot = slot(key)
        return slot.lock.withLock { read().also { slot.answer = clock() to it } }
    }

    fun clear() = synchronized(slots) { slots.clear() }
}
