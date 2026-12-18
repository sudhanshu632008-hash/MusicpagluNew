package com.sudhanshu.musicpaglu.data.stats

import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.YearMonth

class DeviceSlicesTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val phone = "11111111-aaaa-bbbb-cccc-000000000001"
    private val tablet = "22222222-aaaa-bbbb-cccc-000000000002"

    private fun bucket(month: String, ms: Long, updatedAt: Long = 1L, device: String? = null) = StoredBucket(
        month = month,
        device = device,
        updatedAt = updatedAt,
        tracks = listOf(TrackEntry(id = "v$month", title = "t", artist = "a", ms = ms, plays = 1)),
        totalMs = ms,
        totalPlays = 1,
    )

    private fun writeFlat(root: File, month: String, ms: Long) {
        root.mkdirs()
        File(root, "$month.json").writeText(
            // A version 1 file, as older builds wrote it: no device, no totals.
            """{"version":1,"month":"$month","tracks":[{"id":"x","title":"t","artist":"a","ms":$ms,"plays":2}]}""",
        )
    }

    @Test
    fun migrationMovesFlatMonthsIntoOwnFolderAndIsSafeTwice() {
        val root = temp.newFolder("listening")
        writeFlat(root, "2026-10", 1000)
        writeFlat(root, "2026-11", 2000)
        File(root, "2026-11.json.tmp").writeText("half")
        val slices = DeviceSlices(root)

        slices.migrateFlat(phone)
        slices.migrateFlat(phone)

        assertEquals(listOf(YearMonth.of(2026, 10), YearMonth.of(2026, 11)), slices.months(phone))
        assertFalse(File(root, "2026-10.json").exists())
        assertFalse(File(root, "2026-11.json.tmp").exists())
        assertEquals(2000L, slices.read(phone, "2026-11")!!.effectiveMs())
    }

    @Test
    fun migrationKilledHalfWayFinishesNextTime() {
        val root = temp.newFolder("listening")
        writeFlat(root, "2026-10", 1000)
        writeFlat(root, "2026-11", 2000)
        // As if the first run moved one month and was killed.
        File(root, phone).mkdirs()
        File(root, "2026-10.json").renameTo(File(File(root, phone), "2026-10.json"))

        DeviceSlices(root).migrateFlat(phone)

        assertEquals(2, DeviceSlices(root).months(phone).size)
        assertTrue(root.listFiles()!!.none { it.isFile && it.name.endsWith(".json") && it.name != DeviceSlices.INDEX })
    }

    @Test
    fun totalsAreTheSumOverDevices() = runBlocking {
        val root = temp.newFolder("listening")
        ListeningStats.initAt(root, phone)
        ListeningStats.record(song("a"), 60_000, countsAsPlay = true)
        ListeningStats.storeForeign(tablet, "Tablet", bucket(YearMonth.now().toString(), 30_000, 5L), KnownDevice.SOURCE_SYNC)

        val summary = ListeningStats.summary(ReplayPeriod.ALL_TIME)
        assertEquals(90_000L, summary.totalMs)
        assertEquals(2, summary.totalPlays)
        assertEquals(60_000L, ListeningStats.summary(ReplayPeriod.ALL_TIME, device = phone).totalMs)
        assertEquals(30_000L, ListeningStats.summary(ReplayPeriod.ALL_TIME, device = tablet).totalMs)
    }

    @Test
    fun aForeignMonthIsReplacedOnlyByANewerCopyAndNeverAdded() = runBlocking {
        val root = temp.newFolder("listening")
        ListeningStats.initAt(root, phone)
        val month = "2026-09"
        assertTrue(ListeningStats.storeForeign(tablet, "Tablet", bucket(month, 10_000, 5L), KnownDevice.SOURCE_SYNC))
        assertFalse(ListeningStats.storeForeign(tablet, "Tablet", bucket(month, 10_000, 5L), KnownDevice.SOURCE_SYNC))
        assertFalse(ListeningStats.storeForeign(tablet, "Tablet", bucket(month, 99_000, 4L), KnownDevice.SOURCE_SYNC))
        assertTrue(ListeningStats.storeForeign(tablet, "Tablet", bucket(month, 20_000, 6L), KnownDevice.SOURCE_SYNC))
        assertEquals(20_000L, ListeningStats.summary(ReplayPeriod.ALL_TIME).totalMs)
        // Never this device's own slice.
        assertFalse(ListeningStats.storeForeign(phone, "Me", bucket(month, 1, 99L), KnownDevice.SOURCE_SYNC))
    }

    @Test
    fun importingTheSameFileTwiceChangesNothing() = runBlocking {
        val root = temp.newFolder("listening")
        ListeningStats.initAt(root, phone)
        val others = listOf(DeviceSlice(tablet, "Tablet", listOf(bucket("2026-08", 7_000, 3L))))
        val own = listOf(bucket("2026-08", 5_000, 2L))

        ListeningStats.importBackup(phone, "Phone", own, others)
        val first = ListeningStats.summary(ReplayPeriod.ALL_TIME).totalMs
        ListeningStats.importBackup(phone, "Phone", own, others)
        assertEquals(12_000L, first)
        assertEquals(first, ListeningStats.summary(ReplayPeriod.ALL_TIME).totalMs)
    }

    @Test
    fun aBackupFromAnotherDeviceIsStoredAsThatDeviceAndLeavesOwnMonths() = runBlocking {
        val root = temp.newFolder("listening")
        ListeningStats.initAt(root, phone)
        ListeningStats.importBackup(null, null, listOf(bucket("2026-07", 1_000, 1L)), emptyList())
        // The tablet's backup, which also carries a copy of the phone's months.
        ListeningStats.importBackup(
            tablet,
            "Tablet",
            listOf(bucket("2026-07", 4_000, 2L)),
            listOf(DeviceSlice(phone, "Phone", listOf(bucket("2026-07", 999_000, 9L)))),
        )
        assertEquals(1_000L, ListeningStats.summary(ReplayPeriod.ALL_TIME, device = phone).totalMs)
        assertEquals(4_000L, ListeningStats.summary(ReplayPeriod.ALL_TIME, device = tablet).totalMs)
        assertEquals(ListeningStats.deviceId, phone)
    }

    @Test
    fun aVersionOneBackupStillImportsAsThisDevice() = runBlocking {
        val root = temp.newFolder("listening")
        ListeningStats.initAt(root, phone)
        val oldFile = """{"app":"bitchord","version":1,"versionName":"1.0","exportedAt":"x","settings":{},
            "listening":[{"version":1,"month":"2025-01","tracks":[{"id":"x","ms":3000,"plays":1}]}]}"""
        val parsed = Backup.parse(oldFile)
        assertNull(parsed.deviceId)
        ListeningStats.importBackup(parsed.deviceId, parsed.deviceName, parsed.listening, parsed.otherDevices)
        assertEquals(3_000L, ListeningStats.summary(ReplayPeriod.ALL_TIME, device = phone).totalMs)
    }

    @Test
    fun theTrimDoesNotLowerTheMonthTotal() = runBlocking {
        val root = temp.newFolder("listening")
        ListeningStats.initAt(root, phone)
        // More tracks than a month keeps.
        repeat(650) { ListeningStats.record(song("t$it"), 1_000, countsAsPlay = true) }
        // Reopen, which trims, then one more sample.
        ListeningStats.exportAll()
        ListeningStats.initAt(root, phone)
        ListeningStats.record(song("last"), 1_000, countsAsPlay = true)
        val own = ListeningStats.exportAll().single()
        assertTrue(own.tracks.size <= 601)
        assertEquals(651_000L, own.totalMs)
        assertEquals(651, own.totalPlays)
        assertEquals(651_000L, ListeningStats.summary(ReplayPeriod.ALL_TIME).totalMs)
    }

    @Test
    fun aReinstallGetsANewIdAndItsOldMonthsCountOnce() = runBlocking {
        val root = temp.newFolder("listening")
        ListeningStats.initAt(root, phone)
        ListeningStats.record(song("a"), 10_000, countsAsPlay = true)
        ListeningStats.exportAll()
        // The same folder restored under a new id: the old months are another device now.
        val reinstalled = "33333333-aaaa-bbbb-cccc-000000000003"
        ListeningStats.initAt(root, reinstalled)
        ListeningStats.record(song("b"), 5_000, countsAsPlay = true)
        assertEquals(15_000L, ListeningStats.summary(ReplayPeriod.ALL_TIME).totalMs)
        assertEquals(listOf(reinstalled, phone).sorted(), DeviceSlices(root).devices().sorted())
    }

    @Test
    fun versionTwoBucketRoundTrips() {
        val text = json.encodeToString(StoredBucket.serializer(), bucket("2026-01", 5, 7L, phone).copy(version = 2))
        val back = json.decodeFromString(StoredBucket.serializer(), text)
        assertEquals(phone, back.device)
        assertEquals(7L, back.updatedAt)
    }

    private fun song(id: String) = Song(videoId = id, title = "Title $id", artist = "Artist", thumbnailUrl = null)
}
