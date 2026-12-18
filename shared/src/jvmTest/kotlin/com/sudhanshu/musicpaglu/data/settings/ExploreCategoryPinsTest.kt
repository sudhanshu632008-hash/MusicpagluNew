package com.sudhanshu.musicpaglu.data.settings

import com.sudhanshu.musicpaglu.data.model.MoodGenre
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploreCategoryPinsTest {

    private fun category(title: String, params: String?, browseId: String = "FEmusic_moods_and_genres_category") =
        MoodGenre(title = title, browseId = browseId, params = params)

    @Test
    fun encodeDecodeRoundTripDropsBlanksAndDuplicates() {
        val encoded = ExploreCategoryPins.encode(listOf("a|1", "b|2", "a|1", "", "c|"))
        assertEquals(listOf("a|1", "b|2", "c|"), ExploreCategoryPins.decode(encoded))
        assertTrue(ExploreCategoryPins.decode(null).isEmpty())
        assertTrue(ExploreCategoryPins.decode("not-json").isEmpty())
    }

    @Test
    fun partitionPlacesPinnedInSavedOrderAndPreservesUnpinnedOrder() {
        val chill = category("Chill", "p_chill")
        val workout = category("Workout", "p_workout")
        val focus = category("Focus", "p_focus")
        val jazz = category("Jazz", "p_jazz")

        val pins = listOf(
            focus.exploreCategoryKey(),
            "stale|missing",
            chill.exploreCategoryKey(),
        )

        val (pinned, unpinned) = ExploreCategoryPins.partition(
            items = listOf(chill, workout, focus, jazz, chill),
            pinnedKeys = pins,
        )

        assertEquals(listOf(focus, chill), pinned)
        assertEquals(listOf(workout, jazz), unpinned)
    }

    @Test
    fun toggleAddsAndRemovesKeys() {
        val k1 = "id|1"
        val k2 = "id|2"

        val afterFirst = ExploreCategoryPins.toggle(emptyList(), k1)
        assertEquals(listOf(k1), afterFirst)

        val afterSecond = ExploreCategoryPins.toggle(afterFirst, k2)
        assertEquals(listOf(k1, k2), afterSecond)

        val afterUnpin = ExploreCategoryPins.toggle(afterSecond, k1)
        assertEquals(listOf(k2), afterUnpin)
    }

    @Test
    fun reorderUpdatesVisibleOrderWhilePreservingAbsentKeys() {
        val stored = listOf("a|1", "missing|9", "b|2", "c|3")
        val reordered = ExploreCategoryPins.reorder(
            pinnedKeys = stored,
            reorderedVisibleKeys = listOf("c|3", "a|1", "b|2"),
        )
        assertEquals(listOf("c|3", "a|1", "b|2", "missing|9"), reordered)
    }
}
