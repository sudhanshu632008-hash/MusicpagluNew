package com.sudhanshu.musicpaglu.data.podcasts

import com.sudhanshu.musicpaglu.data.model.ShelfItem
import org.junit.Assert.assertEquals
import org.junit.Test

/** The shows a filling Podcasts dial finishes its last page with. */
class PodcastsDialSparesTest {
    private fun show(id: String) = ShelfItem(id, "", null, null, "MPSP$id")

    @Test
    fun showsNotOnTheDialNorTakenOffItEachOnce() {
        val onDial = listOf(show("a"), show("b"))
        val candidates = listOf(show("b"), show("c"), show("d"), show("c"), show("e"))
        val spares = PodcastsDial.spares(onDial, candidates, hidden = setOf("MPSPd"))
        assertEquals(listOf("c", "e"), spares.map { it.title })
    }

    @Test
    fun anEpisodeIsNoSpare() {
        val episode = ShelfItem("ep", "", null, "vid1", null)
        assertEquals(emptyList<ShelfItem>(), PodcastsDial.spares(emptyList(), listOf(episode), emptySet()))
    }
}
