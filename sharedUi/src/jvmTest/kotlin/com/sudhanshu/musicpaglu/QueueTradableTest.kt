package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.player.queueTradableKeys
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which rows a held queue row can trade places with. */
class QueueTradableTest {
    private val played = listOf("h1", "h2", "now")
    private val user = listOf("u1", "u2")
    private val context = listOf("c1", "c2")
    private val autoplay = listOf("a1")

    @Test
    fun `the playing song goes up into what has played and down into what is next`() {
        assertEquals(played + user, queueTradableKeys("now", played, listOf(user, context, autoplay)))
        // With no queue of the listener's own, the album or playlist is next.
        assertEquals(played + context, queueTradableKeys("now", played, listOf(emptyList(), context, autoplay)))
    }

    @Test
    fun `a played song goes down past the playing song`() {
        assertEquals(played + context, queueTradableKeys("h1", played, listOf(emptyList(), context, autoplay)))
    }

    @Test
    fun `a song that is next goes up past the playing song, and stays in its own group`() {
        assertEquals(played + context, queueTradableKeys("c2", played, listOf(user, context, autoplay)))
        assertEquals(played + user, queueTradableKeys("u1", played, listOf(user, context, autoplay)))
        assertEquals(played + autoplay, queueTradableKeys("a1", played, listOf(user, context, autoplay)))
    }

    @Test
    fun `a row the queue does not have trades with nothing`() {
        assertEquals(emptyList<String>(), queueTradableKeys("gone", played, listOf(user, context, autoplay)))
    }

    @Test
    fun `nothing is next - the playing song moves among what has played`() {
        assertEquals(played, queueTradableKeys("now", played, listOf(emptyList(), emptyList(), emptyList())))
    }
}
