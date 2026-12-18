package com.sudhanshu.musicpaglu.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The full-bleed cover's end of the trip to the mini player: where it lands, and its fading foot. */
class YtBannerFlightTest {
    @Test
    fun aTallBannerHasTheCoverAsTallAsItCentredAcross() {
        val square = ytBannerCoverSquare(width = 1080f, height = 1400f)
        assertEquals(1400f, square.width, 0.01f)
        assertEquals(-160f, square.left, 0.01f)
        assertEquals(0f, square.top, 0.01f)
    }

    @Test
    fun theFootFadesWhereTheBannersDoes() {
        val tall = ytBannerFootInSquare(height = 1400f, side = 1400f)
        assertEquals(1400f * (1f - 0.42f), tall.first, 0.5f)
        assertEquals(1400f, tall.second, 0.01f)
    }

    @Test
    fun theCoverLeavesThePillWholeAndLandsFaded() {
        assertEquals(1f, ytBannerFlightFoot(0f), 0f)
        assertEquals(0.5f, ytBannerFlightFoot(0.5f), 0f)
        assertEquals(0f, ytBannerFlightFoot(1f), 0f)
        assertEquals(0f, ytBannerFlightFoot(1.3f), 0f)
    }

    @Test
    fun theBannersOwnPictureStandsAsideOnlyWhileItsCoverFlies() {
        // In flight: one picture, the flying one.
        assertEquals(true, ytBannerStandsAside(flies = true, flying = true, open = 0.4f))
        // Landed, at rest, or not a trip of this cover: the banner is the picture.
        assertEquals(false, ytBannerStandsAside(flies = true, flying = true, open = 1f))
        assertEquals(false, ytBannerStandsAside(flies = true, flying = false, open = 0.4f))
        assertEquals(false, ytBannerStandsAside(flies = false, flying = true, open = 0.4f))
    }

    @Test
    fun theTopShadeGoesWithThePlayerAndTheStatusBar() {
        // None at the mini player, all of it open, by degrees between.
        assertEquals(0f, ytBannerTopShadeShown(open = 0f, statusBarShown = 1f), 0f)
        assertEquals(0.5f, ytBannerTopShadeShown(open = 0.5f, statusBarShown = 1f), 0f)
        assertEquals(1f, ytBannerTopShadeShown(open = 1f, statusBarShown = 1f), 0f)
        // None with the status bar hidden, eased as it goes and comes.
        assertEquals(0f, ytBannerTopShadeShown(open = 1f, statusBarShown = 0f), 0f)
        assertEquals(0.25f, ytBannerTopShadeShown(open = 0.5f, statusBarShown = 0.5f), 0f)
        // Slight.
        assertTrue(YT_BANNER_TOP_SHADE <= 0.25f)
    }

    @Test
    fun anAnimatedCoverLeavingTheBannerFadesOutOverTheNextPicture() {
        val a = com.sudhanshu.musicpaglu.data.canvas.CanvasArtwork(url = "https://clips/a.mp4")
        val b = com.sudhanshu.musicpaglu.data.canvas.CanvasArtwork(url = "https://clips/b.mp4")
        // On to a song with no animated cover, or another one: the last one leaves (and fades).
        assertEquals(a, ytBannerLeavingClip(last = a, now = null))
        assertEquals(a, ytBannerLeavingClip(last = a, now = b))
        // The same clip going on (the album's, from track to track), or none up: nothing leaves.
        assertEquals(null, ytBannerLeavingClip(last = a, now = a.copy()))
        assertEquals(null, ytBannerLeavingClip(last = null, now = b))
    }

    @Test
    fun theStillCoverIsSizedByTheFootWithTheControlsUp() {
        // Controls up: the foot as it is.
        assertEquals(1500f, ytBannerRestFoot(kept = 1400f, foot = 1500f, compact = 0f), 0f)
        // Standing down over a clip, or coming back after it: the one kept.
        assertEquals(1400f, ytBannerRestFoot(kept = 1400f, foot = 1650f, compact = 1f), 0f)
        assertEquals(1400f, ytBannerRestFoot(kept = 1400f, foot = 1560f, compact = 0.4f), 0f)
        // Nothing kept yet: the foot as it is.
        assertEquals(1650f, ytBannerRestFoot(kept = 0f, foot = 1650f, compact = 1f), 0f)
    }

    @Test
    fun aClipComingInOnASongChangeFadesInTheRestAreWhole() {
        assertEquals(0f, ytClipEnterFrom(songChanged = true, next = false, leaving = false), 0f)
        assertEquals(1f, ytClipEnterFrom(songChanged = false, next = false, leaving = false), 0f)
        assertEquals(1f, ytClipEnterFrom(songChanged = true, next = true, leaving = false), 0f)
        assertEquals(1f, ytClipEnterFrom(songChanged = true, next = false, leaving = true), 0f)
        // Under the last song's clip as it fades off: whole already, the other one fades.
        assertEquals(1f, ytClipEnterFrom(songChanged = true, next = false, leaving = false, overLeaving = true), 0f)
    }

    @Test
    fun theDimOnAClipGoesWithItWhenTheNextSongHasNone() {
        assertEquals(YT_CLIP_DIM_HOLD_MS, ytClipDimHoldMs(clipComing = true))
        assertEquals(0L, ytClipDimHoldMs(clipComing = false))
    }

    @Test
    fun aVideoPlayingAsAudioOnlyKeepsItsCoverAddressWhenThumbnailsAreCroppedAnyway() {
        val url = "https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg"
        // Crop thumbnails on: the same address before and after it is marked.
        assertEquals(url, audioOnlyArtUrl(url, audioOnly = false, cropThumbnails = true))
        assertEquals(url, audioOnlyArtUrl(url, audioOnly = true, cropThumbnails = true))
        // Off: marked, so the bars are cut for it alone.
        assertEquals("$url#audio-only", audioOnlyArtUrl(url, audioOnly = true, cropThumbnails = false))
        assertEquals(url, audioOnlyArtUrl(url, audioOnly = false, cropThumbnails = false))
    }

    @Test
    fun theCoverBesideTheNameGoesStraightWithItAsABlockOrAsLines() {
        assertEquals(true, coverFliesStraight(straight = true, textFlies = true, linesFly = false))
        assertEquals(true, coverFliesStraight(straight = true, textFlies = false, linesFly = true))
        // No name flying: with the panel's top, as the pill's words are.
        assertEquals(false, coverFliesStraight(straight = true, textFlies = false, linesFly = false))
        // The large cover never goes straight.
        assertEquals(false, coverFliesStraight(straight = false, textFlies = true, linesFly = true))
    }

    @Test
    fun theNameRowIsOneHeightWithTheSmallCoverAndWithout() {
        // Wherever the small cover can stand, the row is at least its height, cover or not.
        assertEquals(52f, ytCreditsRowMin(coverWanted = true, episode = false).value, 0f)
        // The setting off, or an episode (never a cover there): the words' own height.
        assertEquals(0f, ytCreditsRowMin(coverWanted = false, episode = false).value, 0f)
        assertEquals(0f, ytCreditsRowMin(coverWanted = true, episode = true).value, 0f)
    }

    @Test
    fun aClipsFirstFrameCountsForThisStayOnTheSongOnly() {
        val first = ytClipKey(visit = 3, clipUrl = "music-video:abc")
        assertEquals(first, ytClipKey(3, "music-video:abc"))
        // Back on the same song after another (a skip back): a new stay, not the frame of the last.
        assertTrue(first != ytClipKey(5, "music-video:abc"))
        assertTrue(first != ytClipKey(3, "music-video:xyz"))
    }

    @Test
    fun anAnimatedCoverOpensAndClosesAsACanvasDoes() {
        // An animated cover up in the full-bleed cover: the small cover beside the name, the Canvas flight.
        assertTrue(ytCreditsCoverShown(clipBehindUp = false, animatedCoverUp = true, awaited = false))
        // A Canvas or music video behind the whole player, or one expected back: as before.
        assertTrue(ytCreditsCoverShown(clipBehindUp = true, animatedCoverUp = false, awaited = false))
        assertTrue(ytCreditsCoverShown(clipBehindUp = false, animatedCoverUp = false, awaited = true))
        // A still cover: none, and the full-bleed cover flies.
        assertEquals(false, ytCreditsCoverShown(clipBehindUp = false, animatedCoverUp = false, awaited = false))
    }
}
