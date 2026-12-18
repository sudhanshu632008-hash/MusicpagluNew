package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Skip this update: no notice for that version, or an older one, until a newer one is out. */
class UpdateSkipTest {
    @Test
    fun aSkippedVersionStaysQuietUntilANewerOne() {
        assertTrue(AppUpdateChecker.noticeWanted("1.8.7", null))
        assertFalse(AppUpdateChecker.noticeWanted("1.8.7", "1.8.7"))
        assertFalse(AppUpdateChecker.noticeWanted("1.8.6", "1.8.7"))
        assertTrue(AppUpdateChecker.noticeWanted("1.8.8", "1.8.7"))
        assertTrue(AppUpdateChecker.noticeWanted("1.9", "1.8.7"))
        assertTrue(AppUpdateChecker.noticeWanted("2.0.0", "1.8.7"))
    }

    @Test
    fun theNoticeTakesTheNotesFirstPicture() {
        val md = "# Dial 1.9\n![Hero](https://example.com/hero.png)\n- New dial"
        assertEquals("https://example.com/hero.png", AppUpdateChecker.releaseHeaderImage(md))
        val html = "<p>New</p><img width=\"600\" src=\"https://example.com/a.jpg\" alt=\"x\">"
        assertEquals("https://example.com/a.jpg", AppUpdateChecker.releaseHeaderImage(html))
        assertNull(AppUpdateChecker.releaseHeaderImage("- just text"))
        assertNull(AppUpdateChecker.releaseHeaderImage(null))
    }
}