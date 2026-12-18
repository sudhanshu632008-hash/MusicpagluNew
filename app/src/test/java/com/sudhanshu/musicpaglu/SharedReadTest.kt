package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.SharedRead
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test

class SharedReadTest {
    private var now = 1_000L
    private var reads = 0
    private val shared = SharedRead<String, Int>(keepMs = 60_000, maxEntries = 2, clock = { now })

    private suspend fun ask(key: String) = shared.recent(key) { ++reads }

    @Test
    fun `a recent answer is given again and an old one is read again`() = runBlocking {
        assertEquals(1, ask("a"))
        now += 59_999
        assertEquals(1, ask("a"))
        now += 1
        assertEquals(2, ask("a"))
    }

    @Test
    fun `two who ask together share one read`() = runBlocking {
        val answer = CompletableDeferred<Int>()
        val first = async { shared.recent("a") { reads++; answer.await() } }
        val second = async { shared.recent("a") { reads++; -1 } }
        yield()
        answer.complete(7)
        assertEquals(7, first.await())
        assertEquals(7, second.await())
        assertEquals(1, reads)
    }

    @Test
    fun `a fresh read is always made and then serves the others`() = runBlocking {
        ask("a")
        assertEquals(2, shared.fresh("a") { ++reads })
        assertEquals(2, ask("a"))
    }

    @Test
    fun `a failed read is not kept`() = runBlocking {
        runCatching { shared.recent("a") { error("offline") } }
        assertEquals(1, ask("a"))
    }

    @Test
    fun `the oldest key is let go past the limit`() = runBlocking {
        ask("a")
        ask("b")
        ask("c")
        assertEquals(3, ask("c"))
        assertEquals(4, ask("a"))
    }
}
