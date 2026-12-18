package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.DetailStandIn
import com.sudhanshu.musicpaglu.ui.detailStandIn
import com.sudhanshu.musicpaglu.ui.likedCopyBehind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What a page shows while its listing is read, and Liked Music's kept copy. */
class DetailStandInTest {
    private val downloaded = listOf("c", "d", "e")
    private val library = listOf("a", "b", "c", "d", "e")

    @Test
    fun likedMusicGoesUpAsTheLibraryHasItNotAsItWasDownloaded() {
        assertEquals(
            DetailStandIn.Now(library),
            detailStandIn(liked = true, refresh = false, libraryLiked = library, downloaded = downloaded, offline = false),
        )
        // Offline as well: the Library's copy is the newer one.
        assertEquals(
            DetailStandIn.Now(library),
            detailStandIn(liked = true, refresh = false, libraryLiked = library, downloaded = downloaded, offline = true),
        )
    }

    @Test
    fun likedMusicsDownloadedCopyWaitsForTheListingUnlessOffline() {
        assertEquals(
            DetailStandIn.Later(downloaded),
            detailStandIn(liked = true, refresh = false, libraryLiked = null, downloaded = downloaded, offline = false),
        )
        assertEquals(
            DetailStandIn.Later(downloaded),
            detailStandIn(liked = true, refresh = false, libraryLiked = emptyList(), downloaded = downloaded, offline = false),
        )
        assertEquals(
            DetailStandIn.Now(downloaded),
            detailStandIn(liked = true, refresh = false, libraryLiked = null, downloaded = downloaded, offline = true),
        )
    }

    @Test
    fun anyOtherDownloadedReleaseGoesUpAtOnce() {
        assertEquals(
            DetailStandIn.Now(downloaded),
            detailStandIn(liked = false, refresh = false, libraryLiked = null, downloaded = downloaded, offline = false),
        )
        assertEquals(
            DetailStandIn.None,
            detailStandIn<String>(liked = false, refresh = false, libraryLiked = null, downloaded = emptyList(), offline = false),
        )
        assertEquals(
            DetailStandIn.None,
            detailStandIn<String>(liked = true, refresh = false, libraryLiked = null, downloaded = emptyList(), offline = true),
        )
    }

    @Test
    fun aPullKeepsWhatIsShowing() {
        assertEquals(
            DetailStandIn.None,
            detailStandIn(liked = true, refresh = true, libraryLiked = library, downloaded = downloaded, offline = false),
        )
        assertEquals(
            DetailStandIn.None,
            detailStandIn(liked = false, refresh = true, libraryLiked = null, downloaded = downloaded, offline = false),
        )
    }

    @Test
    fun aKeptLikedMusicBehindTheLibraryIsReadAgain() {
        // Two songs liked since it was kept.
        assertTrue(likedCopyBehind(cached = downloaded, library = library))
        assertFalse(likedCopyBehind(cached = library, library = library))
        // Only the top of the list counts: the rest is filled in as it is read.
        assertFalse(likedCopyBehind(cached = library + "f", library = library))
        // With no Library copy to go by, the kept one stands.
        assertFalse(likedCopyBehind(cached = downloaded, library = null))
        assertFalse(likedCopyBehind(cached = downloaded, library = emptyList()))
    }
}
