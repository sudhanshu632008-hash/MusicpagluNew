package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.stats.DailyListening
import com.sudhanshu.musicpaglu.data.stats.StoredBucket
import com.sudhanshu.musicpaglu.data.stats.TrackEntry
import com.sudhanshu.musicpaglu.data.stats.WeeklyStatsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class WeeklyStatsStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun song(id: String, title: String, artist: String, album: String? = "Test Album") = Song(
        videoId = id,
        title = title,
        artist = artist,
        albumName = album,
        thumbnailUrl = "https://example.com/$id.jpg",
    )

    @Test
    fun recordsWindowAcrossMonthBoundaryAndPrunesOldDays() {
        val zone = ZoneId.of("UTC")
        val store = WeeklyStatsStore(tempFolder.newFolder("weekly"))
        val nov28 = LocalDate.of(2026, 11, 28)
        val dec02 = LocalDate.of(2026, 12, 2)
        val nov10 = LocalDate.of(2026, 11, 10) // > 14 days before Dec 2

        store.record(song("old", "Old Song", "Old Artist"), 60_000L, true, nov10.atTime(10, 0).atZone(zone).toInstant().toEpochMilli(), zone)
        store.record(song("a", "Midnight Run", "Artist A"), 180_000L, true, nov28.atTime(21, 0).atZone(zone).toInstant().toEpochMilli(), zone)
        store.record(song("b", "Morning Light", "Artist B"), 240_000L, true, dec02.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(), zone)

        val snapshot = store.takePendingSnapshot()!!
        store.writeSnapshot(snapshot)

        // Reload fresh store from disk to verify persistence & 14-day pruning
        val reloaded = WeeklyStatsStore(store.let { tempFolder.root.listFiles()!!.first { f -> f.name == "weekly" } })
        val window = reloaded.readWindow(dec02)
        assertEquals(listOf("2026-11-28", "2026-12-02"), window.map { it.date })
        assertEquals(180_000L, window[0].totalMs)
        assertEquals(240_000L, window[1].totalMs)

        // Covered months across Nov 26 .. Dec 2 must include both November and December
        assertEquals(
            setOf(YearMonth.of(2026, 11), YearMonth.of(2026, 12)),
            WeeklyStatsStore.coveredMonths(dec02),
        )
    }

    @Test
    fun buildsCompleteSevenDaySeriesWithZeroesForQuietDays() {
        val dec02 = LocalDate.of(2026, 12, 2)
        val series: List<DailyListening> = WeeklyStatsStore.buildLast7DaysSeries(
            today = dec02,
            monthlyDays = mapOf(
                "2026-11-27" to 120_000L,
                "2026-12-01" to 300_000L,
            ),
            exactBuckets = emptyList(),
        )
        assertEquals(7, series.size)
        assertEquals("2026-11-26", series.first().date)
        assertEquals("2026-12-02", series.last().date)
        assertEquals(0L, series[0].ms)
        assertEquals(120_000L, series[1].ms)
        assertEquals(300_000L, series[5].ms)
        assertEquals(0L, series[6].ms)
    }

    @Test
    fun fallsBackGracefullyToMonthlyBucketsBeforeDailyLedgerPopulates() {
        val zone = ZoneId.of("UTC")
        val dec02 = LocalDate.of(2026, 12, 2)
        val dec01Ms = LocalDate.of(2026, 12, 1).atTime(15, 0).atZone(zone).toInstant().toEpochMilli()
        val nov01Ms = LocalDate.of(2026, 11, 1).atTime(15, 0).atZone(zone).toInstant().toEpochMilli()

        val monthly = listOf(
            StoredBucket(
                version = 2,
                month = "2026-12",
                totalMs = 500_000L,
                totalPlays = 2,
                tracks = listOf(
                    TrackEntry(id = "recent", title = "Recent Hit", artist = "A", ms = 200_000L, plays = 1, last = dec01Ms),
                    TrackEntry(id = "stale", title = "Stale Hit", artist = "B", ms = 300_000L, plays = 1, last = nov01Ms),
                ),
                days = mapOf(1 to 200_000L),
            ),
        )
        val merged = WeeklyStatsStore.weeklyBucketsForMerge(dec02, emptyList(), monthly, zone)
        assertTrue(merged.isNotEmpty())
        val allTracks = merged.flatMap { it.tracks }
        assertEquals(listOf("recent"), allTracks.map { it.id })
    }
}
