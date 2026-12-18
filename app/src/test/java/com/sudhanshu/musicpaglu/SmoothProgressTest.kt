package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.components.PROGRESS_GLIDE_MS
import com.sudhanshu.musicpaglu.ui.components.progressSnaps
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The drawn value of a download's progress: forward it glides, back it is taken at once. */
class SmoothProgressTest {

    @Test
    fun aReadingAheadOfWhatIsDrawnIsGlidedTo() {
        assertFalse(progressSnaps(shown = 0.10f, reading = 0.11f))
        assertFalse(progressSnaps(shown = 0.99f, reading = 1f))
    }

    @Test
    fun aReadingBehindWhatIsDrawnIsTakenAtOnce() {
        // A retry, or the next download starting from nothing.
        assertTrue(progressSnaps(shown = 0.80f, reading = 0f))
        assertTrue(progressSnaps(shown = 0.50f, reading = 0.49f))
        assertTrue(progressSnaps(shown = 0.50f, reading = 0.50f))
    }

    @Test
    fun theGlideOutlastsTheTenthOfASecondBetweenTwoReadings() {
        assertTrue(PROGRESS_GLIDE_MS > 100)
    }
}
