package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.components.thumbDownDropFraction
import com.sudhanshu.musicpaglu.ui.components.thumbDownFill
import com.sudhanshu.musicpaglu.ui.components.thumbDownRotation
import com.sudhanshu.musicpaglu.ui.components.thumbDownScale
import com.sudhanshu.musicpaglu.ui.components.thumbDownShakeFraction
import com.sudhanshu.musicpaglu.ui.components.thumbUnfillAmount
import com.sudhanshu.musicpaglu.ui.components.thumbUnfillScale
import com.sudhanshu.musicpaglu.ui.components.thumbUnfillTilt
import com.sudhanshu.musicpaglu.ui.components.thumbUpFill
import com.sudhanshu.musicpaglu.ui.components.thumbUpLiftFraction
import com.sudhanshu.musicpaglu.ui.components.thumbUpRotation
import com.sudhanshu.musicpaglu.ui.components.thumbUpScale
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Motion curves and icons for the animated thumbs-up and thumbs-down controls. */
class RatingThumbTest {

    @Test fun thumbsUpRocksBackwardsPopsAndSettlesToRest() {
        assertEquals(0f, thumbUpRotation(0f), 1e-4f)
        assertEquals(0f, thumbUpRotation(1f), 1e-4f)
        // Brief forward wind-up before rocking backwards.
        assertTrue(thumbUpRotation(0.14f) > 10f)
        // Snappy backward rock (negative = counter-clockwise around the left wrist).
        assertTrue(thumbUpRotation(0.38f) < -20f)
        // Gentle rebound past neutral before settling.
        assertTrue(thumbUpRotation(0.56f) > 0f)

        // Scale squashes on wind-up, pops above 1.2, and returns to 1.0.
        assertEquals(1f, thumbUpScale(0f), 1e-4f)
        assertTrue(thumbUpScale(0.14f) < 0.9f)
        assertTrue(thumbUpScale(0.36f) > 1.2f)
        assertEquals(1f, thumbUpScale(1f), 1e-4f)

        // Lifts upward during the backward rock and lands cleanly.
        assertEquals(0f, thumbUpLiftFraction(0f), 1e-4f)
        assertTrue(thumbUpLiftFraction(0.38f) < -0.1f)
        assertEquals(0f, thumbUpLiftFraction(1f), 1e-4f)
    }

    @Test fun thumbsUpFillIsMonotonicFromZeroToOne() {
        assertEquals(0f, thumbUpFill(0f), 1e-4f)
        assertEquals(1f, thumbUpFill(1f), 1e-4f)
        var prev = 0f
        for (i in 0..100) {
            val v = thumbUpFill(i / 100f)
            assertTrue("Expected monotonic fill at step $i: $prev -> $v", v >= prev - 1e-6f)
            assertTrue(v in 0f..1f)
            prev = v
        }
        assertTrue(thumbUpFill(0.22f) in 0.1f..0.9f)
        assertEquals(1f, thumbUpFill(0.40f), 1e-4f)
    }

    @Test fun thumbsDownDipsDownwardsShakesAndSettlesToRest() {
        assertEquals(0f, thumbDownRotation(0f), 1e-4f)
        assertEquals(0f, thumbDownRotation(1f), 1e-4f)
        // Brief upward cock (+clockwise around right cuff), then downward plunge (-ccw).
        assertTrue(thumbDownRotation(0.14f) > 8f)
        assertTrue(thumbDownRotation(0.38f) < -18f)

        // Drops vertically downward on impact and returns to baseline.
        assertEquals(0f, thumbDownDropFraction(0f), 1e-4f)
        assertTrue(thumbDownDropFraction(0.14f) < -0.05f)
        assertTrue(thumbDownDropFraction(0.38f) > 0.10f)
        assertEquals(0f, thumbDownDropFraction(1f), 1e-4f)

        // Subtle horizontal disapproving shake occurs after impact and returns to 0.
        assertEquals(0f, thumbDownShakeFraction(0f), 1e-4f)
        assertEquals(0f, thumbDownShakeFraction(0.30f), 1e-4f)
        assertTrue(kotlin.math.abs(thumbDownShakeFraction(0.45f)) > 0.01f)
        assertEquals(0f, thumbDownShakeFraction(1f), 1e-4f)

        assertEquals(1f, thumbDownScale(0f), 1e-4f)
        assertEquals(1f, thumbDownScale(1f), 1e-4f)
    }

    @Test fun thumbsDownFillIsMonotonicFromZeroToOne() {
        assertEquals(0f, thumbDownFill(0f), 1e-4f)
        assertEquals(1f, thumbDownFill(1f), 1e-4f)
        var prev = 0f
        for (i in 0..100) {
            val v = thumbDownFill(i / 100f)
            assertTrue("Expected monotonic fill at step $i: $prev -> $v", v >= prev - 1e-6f)
            assertTrue(v in 0f..1f)
            prev = v
        }
    }

    @Test fun unfillSmoothlyDrainsAndReturnsToNeutral() {
        assertEquals(1f, thumbUnfillAmount(0f), 1e-4f)
        assertEquals(0f, thumbUnfillAmount(1f), 1e-4f)
        assertTrue(thumbUnfillAmount(0.5f) in 0.1f..0.9f)
        assertEquals(0f, thumbUnfillTilt(0f, 6f), 1e-4f)
        assertEquals(6f, thumbUnfillTilt(0.5f, 6f), 1e-4f)
        assertEquals(0f, thumbUnfillTilt(1f, 6f), 1e-4f)
        assertEquals(1f, thumbUnfillScale(0f), 1e-4f)
        assertTrue(thumbUnfillScale(0.5f) < 1f)
        assertEquals(1f, thumbUnfillScale(1f), 1e-4f)
    }

    @Test fun bitChordThumbVectorsBuildCleanly() {
        assertEquals(24f, BitChordIcons.ThumbUp.viewportWidth, 1e-4f)
        assertEquals(24f, BitChordIcons.ThumbUpFilled.viewportWidth, 1e-4f)
        assertEquals(24f, BitChordIcons.ThumbDown.viewportWidth, 1e-4f)
        assertEquals(24f, BitChordIcons.ThumbDownFilled.viewportWidth, 1e-4f)
    }
}
