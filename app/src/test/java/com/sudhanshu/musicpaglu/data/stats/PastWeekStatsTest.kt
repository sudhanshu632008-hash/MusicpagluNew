package com.sudhanshu.musicpaglu.data.stats

import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * The Past 7 days period over Cloud Sync's per-device folders: every device
 * added, as the other periods are, and this device's day ledger kept apart
 * from the month files sync and backups carry.
 */
class PastWeekStatsTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val phone = "11111111-aaaa-bbbb-cccc-000000000001"
    private val tablet = "22222222-aaaa-bbbb-cccc-000000000002"

    private fun song(id: String) = Song(videoId = id, title = "Song $id", artist = "Artist $id", thumbnailUrl = null, albumName = "Album $id")

    @Test
    fun pastWeekAddsUpEveryDevice() = runBlocking {
        val root = temp.newFolder("listening")
        ListeningStats.initAt(root, phone)
        ListeningStats.record(song("a"), 60_000, countsAsPlay = true)
        val today = LocalDate.now()
        val now = System.currentTimeMillis()
        ListeningStats.storeForeign(
            tablet,
            "Tablet",
            StoredBucket(
                month = YearMonth.from(today).toString(),
                updatedAt = 5L,
                totalMs = 30_000,
                totalPlays = 1,
                tracks = listOf(TrackEntry(id = "b", title = "Song b", artist = "Artist b", ms = 30_000, plays = 1, last = now)),
                days = mapOf(today.dayOfMonth to 30_000L),
            ),
            KnownDevice.SOURCE_SYNC,
        )

        val week = ListeningStats.summary(ReplayPeriod.THIS_WEEK)
        assertEquals(90_000L, week.totalMs)
        assertEquals(setOf("a", "b"), week.songs.map { it.song.videoId }.toSet())
        assertEquals(7, week.last7Days.size)
        assertEquals(today.toString(), week.last7Days.last().date)
        assertEquals(90_000L, week.last7Days.last().ms)
        // Each device on its own as well.
        assertEquals(60_000L, ListeningStats.summary(ReplayPeriod.THIS_WEEK, device = phone).totalMs)
        assertEquals(30_000L, ListeningStats.summary(ReplayPeriod.THIS_WEEK, device = tablet).totalMs)
        // The bars are there whatever period is open.
        assertEquals(90_000L, ListeningStats.summary(ReplayPeriod.ALL_TIME).last7Days.last().ms)
    }

    @Test
    fun theDayLedgerIsNoMonthFile() = runBlocking {
        val root = temp.newFolder("listening")
        ListeningStats.initAt(root, phone)
        ListeningStats.record(song("a"), 60_000, countsAsPlay = true)
        ListeningStats.summary(ReplayPeriod.THIS_WEEK)

        val folder = File(root, phone)
        assertTrue(File(folder, WeeklyStatsStore.FILE_NAME).exists())
        val slices = DeviceSlices(root)
        // Only the month: the ledger is neither listed, synced nor pruned as one.
        assertEquals(listOf(YearMonth.now()), slices.months(phone))
        assertEquals(listOf(phone), slices.devices())
    }

    @Test
    fun aMonthsTrackIsCutToTheWeeksOwnTime() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 20)
        val inWeek = today.minusDays(1).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val month = StoredBucket(
            month = "2026-12",
            totalMs = 600_000,
            totalPlays = 10,
            // Played all month; only 120 000 ms of it in the past week.
            tracks = listOf(TrackEntry(id = "x", title = "x", artist = "A", ms = 600_000, plays = 10, last = inWeek)),
            hours = List(24) { if (it == 12) 600_000L else 0L },
            days = mapOf(2 to 480_000L, 19 to 120_000L),
        )
        val week = WeeklyStatsStore.weeklyBucketsForMerge(today, emptyList(), listOf(month), zone)
        val track = week.flatMap { it.tracks }.single()
        assertEquals(120_000L, track.ms)
        assertEquals(2, track.plays)
        assertEquals(120_000L, week.sumOf { it.totalMs })
        assertEquals(120_000L, week.first().hours[12])
    }
}
