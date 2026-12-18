package com.sudhanshu.musicpaglu.data.lyrics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LyricsResultCacheTest {
    private var clock = 0L
    private val lines = listOf(LyricLine(timeMs = 1_000, text = "hello"))

    @Test
    fun foundAnswersStayAndMissesGoStale() {
        val cache = LyricsResultCache(capacity = 4, missTtlMs = 1_000) { clock }
        cache.put("hit", lines)
        cache.put("miss", null)
        clock = 999
        assertNotNull(cache.get("miss"))
        assertNull(cache.get("miss")!!.lines)
        clock = 1_000
        assertNull(cache.get("miss"))
        clock = 1_000_000
        assertEquals(lines, cache.get("hit")?.lines)
    }

    @Test
    fun theLeastRecentlyUsedAnswerGoesFirst() {
        val cache = LyricsResultCache(capacity = 2, missTtlMs = 1_000) { clock }
        cache.put("a", lines)
        cache.put("b", lines)
        cache.get("a")
        cache.put("c", lines)
        assertNotNull(cache.get("a"))
        assertNull(cache.get("b"))
        assertNotNull(cache.get("c"))
    }

    @Test
    fun theKeyNamesTheSourceAndTheTrack() {
        val a = LyricsResultCache.keyOf(LyricsSource.LRCLIB, "v1", "T", "A", 200_400, null)
        val b = LyricsResultCache.keyOf(LyricsSource.LRCLIB, "v1", "T", "A", 200_900, null)
        val c = LyricsResultCache.keyOf(LyricsSource.KUGOU, "v1", "T", "A", 200_400, null)
        assertEquals(a, b)
        assert(a != c)
    }
}
