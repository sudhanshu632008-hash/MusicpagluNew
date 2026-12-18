package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.stats.Backup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the backup files are called: under "MusicPaglu", with legacy Dial/BitChord files still recognized. */
class BackupNamesTest {

    @Test
    fun aBackupMadeByHandIsNamedForMusicPaglu() {
        assertEquals("MusicPaglu-backup-2026-12-02.json", Backup.manualName("2026-12-02"))
        assertTrue(Backup.suggestedName().startsWith("MusicPaglu-backup-"))
        assertTrue(Backup.suggestedName().endsWith(".json"))
    }

    @Test
    fun anAutomaticBackupIsNamedForMusicPaglu() {
        assertEquals("MusicPaglu-auto-backup-", Backup.AUTO_PREFIX)
        assertEquals("2026-12-02-0930", Backup.autoStamp("MusicPaglu-auto-backup-2026-12-02-0930.json"))
    }

    @Test
    fun anAutomaticBackupOfTheOldNameIsStillOneOfTheApps() {
        assertEquals("2026-12-01-1200", Backup.autoStamp("Dial-auto-backup-2026-12-01-1200.json"))
        assertEquals("2026-11-30-2215", Backup.autoStamp("bitchord-auto-backup-2026-11-30-2215.json"))
    }

    @Test
    fun otherFilesInTheFolderAreNotAutomaticBackups() {
        assertNull(Backup.autoStamp("MusicPaglu-backup-2026-12-02.json"))
        assertNull(Backup.autoStamp("Dial-backup-2026-12-02.json"))
        assertNull(Backup.autoStamp("bitchord-backup-2026-12-02.json"))
        assertNull(Backup.autoStamp("MusicPaglu-auto-backup-2026-12-02-0930.txt"))
        assertNull(Backup.autoStamp("notes.json"))
    }

    @Test
    fun oldAndNewNamesSortTogetherByWhenTheyWereMade() {
        val names = listOf(
            "bitchord-auto-backup-2026-12-01-0800.json",
            "Dial-auto-backup-2026-12-02-0800.json",
            "bitchord-auto-backup-2026-11-30-0800.json",
            "MusicPaglu-auto-backup-2026-12-03-0800.json",
        )
        val newestFirst = names.sortedByDescending { Backup.autoStamp(it) }
        assertEquals(
            listOf(
                "MusicPaglu-auto-backup-2026-12-03-0800.json",
                "Dial-auto-backup-2026-12-02-0800.json",
                "bitchord-auto-backup-2026-12-01-0800.json",
                "bitchord-auto-backup-2026-11-30-0800.json",
            ),
            newestFirst,
        )
    }
}
