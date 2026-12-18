package com.sudhanshu.musicpaglu.data.innertube

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Telling a dubbed audio track's URL from the original's. */
class DubbedTrackUrlTest {
    private val base = "https://rr1---sn-abc.googlevideo.com/videoplayback?expire=1&itag=251&mime=audio%2Fwebm"

    @Test fun autoDubIsDubbed() {
        assertTrue(isDubbedTrackUrl("$base&xtags=acont%3Ddubbed-auto%3Alang%3Dml&sig=x"))
        assertTrue(isDubbedTrackUrl("$base&xtags=acont=dubbed:lang=hi"))
    }

    @Test fun originalOrNoTagsIsNot() {
        assertFalse(isDubbedTrackUrl("$base&xtags=acont%3Doriginal%3Alang%3Den-US"))
        assertFalse(isDubbedTrackUrl("$base&xtags=drc%3D1"))
        assertFalse(isDubbedTrackUrl(base))
        assertFalse(isDubbedTrackUrl("not a url"))
    }
}
