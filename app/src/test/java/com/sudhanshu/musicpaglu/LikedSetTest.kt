package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.LikeState
import com.sudhanshu.musicpaglu.data.likedSet
import com.sudhanshu.musicpaglu.data.model.LikeStatus
import com.sudhanshu.musicpaglu.data.ratingsOf
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which songs a row marks as liked. */
class LikedSetTest {
    @Test
    fun everySourcesSongsAreLiked() {
        assertEquals(setOf("a", "b", "c"), likedSet(listOf(setOf("a", "b"), setOf("b", "c")), emptyMap()))
    }

    @Test
    fun thisSessionsRatingsWin() {
        val overrides = mapOf(
            "a" to LikeStatus.INDIFFERENT,
            "b" to LikeStatus.DISLIKE,
            "d" to LikeStatus.LIKE,
        )
        // Un-liked and disliked songs lose the mark; a song liked now gets it.
        assertEquals(setOf("c", "d"), likedSet(listOf(setOf("a", "b", "c")), overrides))
    }

    @Test
    fun withNothingKnownNothingIsLiked() {
        assertEquals(emptySet<String>(), likedSet(emptyList(), emptyMap()))
    }

    @Test
    fun thisSessionsRatingsAreOverTheKnownLikes() {
        val overrides = mapOf("a" to LikeStatus.INDIFFERENT, "b" to LikeStatus.DISLIKE)
        assertEquals(
            mapOf("a" to LikeStatus.INDIFFERENT, "b" to LikeStatus.DISLIKE, "c" to LikeStatus.LIKE),
            ratingsOf(listOf(setOf("a", "b", "c")), overrides),
        )
    }

    /**
     * A like past Liked Music's first page comes only from the disk copy when
     * the list was not read again. The player's thumb must show it too.
     */
    @Test
    fun aLikeFromTheDiskCopyRatesItsSong() {
        LikeState.clear()
        try {
            LikeState.setKnownLiked("disk", setOf("old"))
            assertEquals(LikeStatus.LIKE, LikeState.statuses.value["old"])
            LikeState.set("old", LikeStatus.INDIFFERENT)
            assertEquals(LikeStatus.INDIFFERENT, LikeState.statuses.value["old"])
        } finally {
            LikeState.clear()
        }
    }
}
