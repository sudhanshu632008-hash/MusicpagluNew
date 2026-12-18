package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.stats.RankedEntry
import com.sudhanshu.musicpaglu.data.stats.RankedSong
import com.sudhanshu.musicpaglu.data.stats.ReplayPeriod
import com.sudhanshu.musicpaglu.data.stats.ReplaySummary
import com.sudhanshu.musicpaglu.data.stats.StoredBucket
import com.sudhanshu.musicpaglu.data.stats.TrackEntry
import com.sudhanshu.musicpaglu.data.stats.WrappedPlaySource
import com.sudhanshu.musicpaglu.data.stats.WrappedQualityTier
import com.sudhanshu.musicpaglu.data.stats.WrappedSampleContext
import com.sudhanshu.musicpaglu.data.stats.WrappedTelemetryStore
import com.sudhanshu.musicpaglu.ui.wrapped.ClockPersona
import com.sudhanshu.musicpaglu.ui.wrapped.WrappedInsightsBuilder
import com.sudhanshu.musicpaglu.ui.wrapped.WrappedSlideType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class WrappedInsightsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun song(id: String, title: String, artist: String, durationText: String = "3:30") = Song(
        videoId = id,
        title = title,
        artist = artist,
        thumbnailUrl = "https://example.com/$id.jpg",
        durationText = durationText,
        albumName = "$artist Album",
    )

    @Test
    fun telemetryTracksSessionsQualityRepeatsAndNeverSkipped() {
        val dir = tempFolder.newFolder("wrapped_tel")
        val zone = ZoneId.of("UTC")
        WrappedTelemetryStore.init(dir)

        val s1 = song("v1", "Midnight Run", "Nova", "3:00")
        val s2 = song("v2", "Quick Interlude", "Echo", "1:10")
        val base = ZonedDateTime.of(2026, 10, 14, 22, 0, 0, 0, zone).toInstant().toEpochMilli()

        val ctxHiFi = WrappedSampleContext(
            quality = WrappedQualityTier.LOSSLESS,
            source = WrappedPlaySource.LIBRARY,
            playbackSpeed = 1.25f,
            eqActive = true,
            eqLabel = "Warm Bass",
        )

        // Three continuous plays on Oct 14 (within 15m gap -> one 18-minute session)
        for (i in 0 until 3) {
            val t = base + i * 6L * 60L * 1000L
            WrappedTelemetryStore.recordSample(s1, 6L * 60L * 1000L, countsAsPlay = true, context = ctxHiFi, nowMs = t, zone = zone)
            WrappedTelemetryStore.recordTrackOutcome(s1, playedMs = 175_000L, durationMs = 180_000L, nowMs = t + 180_000L, zone = zone)
        }
        // Skipped track later
        val later = base + 3L * 60L * 60L * 1000L
        WrappedTelemetryStore.recordSample(
            s2,
            20_000L,
            countsAsPlay = false,
            context = WrappedSampleContext(quality = WrappedQualityTier.STANDARD, source = WrappedPlaySource.RADIO),
            nowMs = later,
            zone = zone,
        )
        WrappedTelemetryStore.recordTrackOutcome(s2, playedMs = 20_000L, durationMs = 70_000L, nowMs = later + 20_000L, zone = zone)

        val snapFile = WrappedTelemetryStore.pendingSnapshot()
        assertNotNull(snapFile)
        WrappedTelemetryStore.writeSnapshot(snapFile!!)

        // Reload from disk to verify persistence round-trip
        WrappedTelemetryStore.init(dir)
        val snap = WrappedTelemetryStore.snapshot(ReplayPeriod.THIS_YEAR, LocalDate.of(2026, 12, 1))

        assertEquals(18L * 60L * 1000L, snap.longestSessionMs)
        assertEquals("2026-10-14", snap.longestSessionDate)
        assertEquals("Warm Bass", snap.topEqLabel)
        assertEquals(18L * 60L * 1000L, snap.qualityMs[WrappedQualityTier.LOSSLESS])
        assertEquals(20_000L, snap.qualityMs[WrappedQualityTier.STANDARD])
        assertEquals(18L * 60L * 1000L, snap.customSpeedMs)
        assertEquals(3, snap.trackMetaById["v1"]?.bestDayPlays)
        assertEquals("2026-10-14", snap.trackMetaById["v1"]?.bestDayDate)
        assertEquals(3, snap.trackMetaById["v1"]?.completedPlays)
        assertEquals(0, snap.trackMetaById["v1"]?.skippedPlays)
        assertEquals(1, snap.trackMetaById["v2"]?.skippedPlays)
    }

    @Test
    fun insightsBuilderComputesMonthlySoundtrackWeekdaySplitHiddenGemAndSlides() {
        val s1 = song("s1", "Starlight", "Aurora", "4:10")
        val s2 = song("s2", "Early Gem", "Drift", "2:05")
        val s3 = song("s3", "Late Anthem", "Aurora", "6:00")

        val hours = MutableList(24) { 0L }.apply { this[2] = 900_000L } // 2 AM Night Owl

        val summary = ReplaySummary(
            period = ReplayPeriod.THIS_YEAR,
            label = "2026",
            totalMs = 1_800_000L,
            totalPlays = 18,
            songs = listOf(
                RankedSong(s1, 900_000L, 9),
                RankedSong(s2, 450_000L, 5),
                RankedSong(s3, 450_000L, 4),
            ),
            artists = listOf(
                RankedEntry("Aurora", null, "https://example.com/a1.jpg", "UC1", 1_350_000L, 13),
                RankedEntry("Drift", null, "https://example.com/a2.jpg", "UC2", 450_000L, 5),
            ),
            albums = listOf(
                RankedEntry("Aurora Album", "Aurora", "https://example.com/al1.jpg", "MP1", 1_350_000L, 13),
            ),
            genres = emptyList(),
            hourOfDay = hours,
            busiestDay = "2026-06-14",
            busiestDayMs = 600_000L,
            distinctSongs = 3,
            distinctArtists = 2,
            distinctAlbums = 1,
            since = "2026-01",
            activeDays = 10,
            longestStreak = 4,
        )

        // Jan (weekday), Mar (weekend), Jun (recent — s2 absent -> Hidden Gem!)
        val periodBuckets = listOf(
            StoredBucket(
                month = "2026-01",
                totalMs = 600_000L,
                tracks = listOf(TrackEntry("s2", "Early Gem", "Drift", art = s2.thumbnailUrl, ms = 450_000L, plays = 5)),
                days = mapOf(5 to 600_000L), // 2026-01-05 is Monday (weekday)
            ),
            StoredBucket(
                month = "2026-03",
                totalMs = 600_000L,
                tracks = listOf(TrackEntry("s1", "Starlight", "Aurora", art = s1.thumbnailUrl, ms = 500_000L, plays = 5)),
                days = mapOf(7 to 600_000L), // 2026-03-07 is Saturday (weekend)
            ),
            StoredBucket(
                month = "2026-06",
                totalMs = 600_000L,
                tracks = listOf(
                    TrackEntry("s1", "Starlight", "Aurora", art = s1.thumbnailUrl, ms = 400_000L, plays = 4),
                    TrackEntry("s3", "Late Anthem", "Aurora", art = s3.thumbnailUrl, ms = 450_000L, plays = 4),
                ),
                days = mapOf(14 to 600_000L), // 2026-06-14 is Sunday (weekend)
            ),
        )
        val priorBuckets = listOf(
            StoredBucket(
                month = "2025-11",
                totalMs = 300_000L,
                tracks = listOf(TrackEntry("s1", "Starlight", "Aurora", ms = 300_000L, plays = 3)),
            ),
        )

        val deck = WrappedInsightsBuilder.build(
            summary = summary,
            periodBuckets = periodBuckets,
            priorBuckets = priorBuckets,
        )

        assertEquals(ClockPersona.NIGHT_OWL, deck.clockPersona)
        assertEquals(3, deck.monthlySoundtrack.size)
        assertEquals("Early Gem", deck.monthlySoundtrack.first().topSongTitle)
        assertNotNull(deck.weekdayWeekend)
        assertEquals(600_000L, deck.weekdayWeekend!!.weekdayMs)
        assertEquals(1_200_000L, deck.weekdayWeekend!!.weekendMs)
        assertEquals("s2", deck.hiddenGem?.song?.song?.videoId)
        assertEquals("2026-01", deck.hiddenGem?.peakMonth)
        assertEquals("s2", deck.milestones.shortestTrack?.song?.videoId)
        assertEquals("s3", deck.milestones.longestTrack?.song?.videoId)

        val types = deck.slides.map { it.type }
        assertTrue(WrappedSlideType.INTRO in types)
        assertTrue(WrappedSlideType.TOP_SONG_SPOTLIGHT in types)
        assertTrue(WrappedSlideType.TOP_ARTIST_SPOTLIGHT in types)
        assertTrue(WrappedSlideType.TOP_ALBUMS in types)
        assertTrue(WrappedSlideType.LISTENING_CLOCK in types)
        assertTrue(WrappedSlideType.MONTHLY_SOUNDTRACK in types)
        assertTrue(WrappedSlideType.REPEAT_AND_DISCOVERY in types)
        assertTrue(WrappedSlideType.FINALE_BENTO in types)
        assertEquals(WrappedSlideType.FINALE_BENTO, types.last())
    }
}
