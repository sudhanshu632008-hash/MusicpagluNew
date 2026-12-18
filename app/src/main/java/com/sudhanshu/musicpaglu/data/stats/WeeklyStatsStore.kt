package com.sudhanshu.musicpaglu.data.stats

import android.util.Log
import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

/**
 * One calendar day's total listening time, used by the Stats screen's
 * 7-day activity pulse graphic.
 */
data class DailyListening(
    /** `YYYY-MM-DD` in the device's time zone. */
    val date: String,
    /** Total milliseconds listened on this day. */
    val ms: Long,
)

/**
 * Per-day aggregate bucket stored inside [DailyLedger] so the "Past 7 days"
 * filter can report exact tracks, artists, albums, and hours across month
 * boundaries without bloating disk storage.
 *
 * Pruned automatically to the most recent [KEEP_DAYS] days (~5-15 KB total).
 */
@Serializable
data class DailyBucket(
    /** `YYYY-MM-DD`. */
    val date: String,
    val totalMs: Long = 0L,
    val totalPlays: Int = 0,
    val tracks: List<TrackEntry> = emptyList(),
    val artists: List<NameEntry> = emptyList(),
    val albums: List<NameEntry> = emptyList(),
    val hours: List<Long> = List(24) { 0L },
)

@Serializable
data class DailyLedger(
    val version: Int = 1,
    val days: List<DailyBucket> = emptyList(),
)

/**
 * Rolling 14-day per-day listening ledger stored alongside [ListeningStats]'s
 * monthly buckets (`listening/<deviceId>/daily.json`).
 *
 * ## Why a small rolling ledger beside the monthly files
 *
 * Monthly buckets keep disk usage bounded for years, and already carry exact
 * per-day totals (`days: Map<Int, Long>`), so a 7-day bar chart can always be
 * drawn accurately — even on historical data recorded before this ledger existed.
 * Keeping the last 14 days' per-day track/artist/album/hour aggregates lets the
 * "Past 7 days" filter return exact charts across month boundaries while adding
 * only a few kilobytes on disk.
 *
 * ## Day-0 backwards compatibility
 *
 * Immediately after upgrading an existing install, [DailyLedger] starts empty.
 * [buildWeeklySummary] seamlessly combines any recorded [DailyBucket]s with a
 * graceful fallback from the monthly buckets (`days` map for exact daily totals
 * plus tracks whose `last` timestamp falls inside the 7-day window), so the
 * Past 7 days view is immediately populated rather than blank.
 */
internal class WeeklyStatsStore(
    private val directory: File,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    },
) {
    private val lock = Any()
    private val openDays = LinkedHashMap<String, MutableDay>()
    private var loaded = false
    private var dirty = false

    private class MutableDay(
        val date: String,
        val tracks: MutableMap<String, TrackEntry> = LinkedHashMap(),
        val artists: MutableMap<String, NameEntry> = LinkedHashMap(),
        val albums: MutableMap<String, NameEntry> = LinkedHashMap(),
        val hours: LongArray = LongArray(24),
        var totalMs: Long = 0L,
        var totalPlays: Int = 0,
    ) {
        fun snapshot(): DailyBucket = DailyBucket(
            date = date,
            totalMs = totalMs,
            totalPlays = totalPlays,
            tracks = tracks.values.map { it.copy() },
            artists = artists.values.map { it.copy() },
            albums = albums.values.map { it.copy() },
            hours = hours.toList(),
        )

        companion object {
            fun of(stored: DailyBucket): MutableDay = MutableDay(
                date = stored.date,
                tracks = stored.tracks.associateByTo(LinkedHashMap()) { it.id },
                artists = stored.artists.associateByTo(LinkedHashMap()) { it.name.lowercase(Locale.ROOT) },
                albums = stored.albums.associateByTo(LinkedHashMap()) { albumKey(it.id, it.name, it.sub.orEmpty()) },
                hours = LongArray(24) { stored.hours.getOrElse(it) { 0L } },
                totalMs = stored.totalMs,
                totalPlays = stored.totalPlays,
            )
        }
    }

    private fun ensureLoadedLocked() {
        if (loaded) return
        loaded = true
        val file = File(directory, FILE_NAME)
        if (!file.exists()) return
        runCatching {
            val ledger = json.decodeFromString(DailyLedger.serializer(), file.readText())
            ledger.days.forEach { bucket -> openDays[bucket.date] = MutableDay.of(bucket) }
        }.onFailure { Log.w(TAG, "Discarding unreadable daily ledger", it) }
    }

    /** Records one playback sample into today's daily bucket. */
    fun record(
        song: Song,
        playedMs: Long,
        countsAsPlay: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ) {
        if (playedMs <= 0 && !countsAsPlay) return
        if (song.videoId.isBlank()) return
        val at = Instant.ofEpochMilli(nowMs).atZone(zone)
        val dateKey = at.toLocalDate().toString()
        synchronized(lock) {
            ensureLoadedLocked()
            val day = openDays.getOrPut(dateKey) { MutableDay(dateKey) }
            val track = day.tracks.getOrPut(song.videoId) {
                TrackEntry(
                    id = song.videoId,
                    title = song.title,
                    artist = song.artist,
                    album = song.albumName,
                    albumId = song.albumId,
                    artistId = song.artistId,
                    art = song.thumbnailUrl,
                )
            }
            track.ms += playedMs
            track.last = nowMs
            if (track.album == null) track.album = song.albumName
            if (track.albumId == null) track.albumId = song.albumId
            if (track.artistId == null) track.artistId = song.artistId
            if (track.art == null) track.art = song.thumbnailUrl
            if (countsAsPlay) track.plays++

            ListeningStats.primaryArtist(song.artist)?.let { name ->
                val artist = day.artists.getOrPut(name.lowercase(Locale.ROOT)) {
                    NameEntry(name = name, art = song.thumbnailUrl)
                }
                artist.ms += playedMs
                if (countsAsPlay) artist.plays++
                if (artist.id == null) artist.id = song.artistId
            }

            song.albumName?.trim()?.takeIf { it.isNotEmpty() }?.let { name ->
                val key = albumKey(song.albumId, name, song.artist)
                val album = day.albums.getOrPut(key) {
                    NameEntry(name = name, sub = song.artist, art = song.thumbnailUrl)
                }
                album.ms += playedMs
                if (countsAsPlay) album.plays++
                if (album.id == null) album.id = song.albumId
            }

            day.hours[at.hour] += playedMs
            day.totalMs += playedMs
            if (countsAsPlay) day.totalPlays++

            pruneLocked(at.toLocalDate())
            dirty = true
        }
    }

    /** Returns a snapshot ready for disk write if dirty, clearing the dirty flag. */
    fun takePendingSnapshot(): DailyLedger? = synchronized(lock) {
        if (!dirty) return null
        dirty = false
        DailyLedger(
            version = 1,
            days = openDays.values.map { it.snapshot() }.sortedBy { it.date },
        )
    }

    /** Atomically writes [ledger] to `daily.json`. Call on `Dispatchers.IO`. */
    fun writeSnapshot(ledger: DailyLedger) {
        runCatching {
            directory.mkdirs()
            val file = File(directory, FILE_NAME)
            val tmp = File(directory, "$FILE_NAME.tmp")
            tmp.writeText(json.encodeToString(DailyLedger.serializer(), ledger))
            if (!tmp.renameTo(file)) {
                if (file.delete() && tmp.renameTo(file)) Unit else tmp.delete()
            }
        }.onFailure { Log.w(TAG, "Could not write daily ledger", it) }
    }

    /** Reads all daily buckets falling within the inclusive 7-day window `[today-6..today]`. */
    fun readWindow(today: LocalDate, days: Int = WINDOW_DAYS): List<DailyBucket> = synchronized(lock) {
        ensureLoadedLocked()
        val cutoff = today.minusDays((days - 1).toLong())
        openDays.values
            .filter { bucket ->
                val parsed = runCatching { LocalDate.parse(bucket.date) }.getOrNull() ?: return@filter false
                !parsed.isBefore(cutoff) && !parsed.isAfter(today)
            }
            .map { it.snapshot() }
            .sortedBy { it.date }
    }

    private fun pruneLocked(today: LocalDate) {
        val cutoff = today.minusDays((KEEP_DAYS - 1).toLong())
        val iter = openDays.entries.iterator()
        while (iter.hasNext()) {
            val parsed = runCatching { LocalDate.parse(iter.next().key) }.getOrNull()
            if (parsed == null || parsed.isBefore(cutoff)) iter.remove()
        }
    }

    companion object {
        internal const val FILE_NAME = "daily.json"
        internal const val WINDOW_DAYS = 7
        internal const val KEEP_DAYS = 14
        private const val TAG = "BitChordWeeklyStats"

        private fun albumKey(albumId: String?, name: String, artist: String): String =
            albumId ?: "${name.lowercase(Locale.ROOT)}\u001F${artist.lowercase(Locale.ROOT)}"

        /**
         * Returns the exact calendar months overlapped by the past 7 days
         * (`today.minusDays(6)..today`): either 1 month or 2 when straddling a
         * month boundary.
         */
        fun coveredMonths(today: LocalDate): Set<YearMonth> = setOf(
            YearMonth.from(today.minusDays((WINDOW_DAYS - 1).toLong())),
            YearMonth.from(today),
        )

        /**
         * Builds the 7-day daily listening series (`today - 6` .. `today`) from
         * the merged `YYYY-MM-DD -> ms` map and any exact [DailyBucket]s.
         */
        fun buildLast7DaysSeries(
            today: LocalDate,
            monthlyDays: Map<String, Long>,
            exactBuckets: List<DailyBucket>,
        ): List<DailyListening> {
            val exactByDate = exactBuckets.associateBy { it.date }
            return (WINDOW_DAYS - 1 downTo 0).map { offset ->
                val date = today.minusDays(offset.toLong()).toString()
                val exactMs = exactByDate[date]?.totalMs
                val fallbackMs = monthlyDays[date] ?: 0L
                DailyListening(
                    date = date,
                    ms = maxOf(exactMs ?: 0L, fallbackMs),
                )
            }
        }

        /**
         * Converts exact [DailyBucket]s in the 7-day window into a synthetic
         * [StoredBucket] list that [ListeningStats.MergedBucket] can merge, or
         * falls back to filtering [monthlyBuckets] by `last >= cutoffMs` and
         * exact `days` entries when no daily buckets have been recorded yet.
         */
        fun weeklyBucketsForMerge(
            today: LocalDate,
            exactBuckets: List<DailyBucket>,
            monthlyBuckets: List<StoredBucket>,
            zone: ZoneId = ZoneId.systemDefault(),
        ): List<StoredBucket> {
            val startDate = today.minusDays((WINDOW_DAYS - 1).toLong())
            val cutoffMs = startDate.atStartOfDay(zone).toInstant().toEpochMilli()

            // Collect exact day totals from monthly buckets for the 7-day window
            // (used to preserve historical day bars on days predating daily.json).
            val fallbackDayMs = LinkedHashMap<LocalDate, Long>()
            monthlyBuckets.forEach { bucket ->
                val ym = runCatching { YearMonth.parse(bucket.month) }.getOrNull() ?: return@forEach
                bucket.days.forEach { (dayNum, ms) ->
                    if (dayNum in 1..ym.lengthOfMonth() && ms > 0L) {
                        val d = ym.atDay(dayNum)
                        if (!d.isBefore(startDate) && !d.isAfter(today)) {
                            fallbackDayMs[d] = (fallbackDayMs[d] ?: 0L) + ms
                        }
                    }
                }
            }

            if (exactBuckets.isNotEmpty()) {
                val exactDates = exactBuckets.mapNotNull {
                    runCatching { LocalDate.parse(it.date) }.getOrNull()
                }.toSet()
                val out = ArrayList<StoredBucket>(exactBuckets.size + 2)
                exactBuckets.forEach { db ->
                    val parsed = runCatching { LocalDate.parse(db.date) }.getOrNull() ?: return@forEach
                    val monthKey = YearMonth.from(parsed).toString()
                    out += StoredBucket(
                        version = 2,
                        month = monthKey,
                        totalMs = db.totalMs,
                        totalPlays = db.totalPlays,
                        tracks = db.tracks,
                        artists = db.artists,
                        albums = db.albums,
                        hours = db.hours,
                        days = mapOf(parsed.dayOfMonth to db.totalMs),
                    )
                }
                // Preserve any pre-upgrade days inside the same 7-day window.
                val missingDaysByMonth = fallbackDayMs
                    .filterKeys { it !in exactDates }
                    .entries
                    .groupBy { YearMonth.from(it.key).toString() }
                missingDaysByMonth.forEach { (monthKey, entries) ->
                    val dayMap = entries.associate { it.key.dayOfMonth to it.value }
                    out += StoredBucket(
                        version = 2,
                        month = monthKey,
                        totalMs = entries.sumOf { it.value },
                        days = dayMap,
                    )
                }
                return out
            }

            // Day-0 fallback: no daily.json entries yet. Build a best-effort
            // 7-day view from tracks last heard in the past 7 days + exact daily ms.
            val recentTracks = LinkedHashMap<String, TrackEntry>()
            val recentArtists = LinkedHashMap<String, NameEntry>()
            val recentAlbums = LinkedHashMap<String, NameEntry>()
            val mergedHours = LongArray(24)
            monthlyBuckets.forEach { bucket ->
                val filteredTracks = bucket.tracks.filter { it.last >= cutoffMs }
                // A month's track carries the whole month's minutes. Only the
                // window's own days are known exactly, so those are shared out
                // over the tracks heard in it, by their month's minutes: a
                // song played all month does not count a month into a week.
                val ym = runCatching { YearMonth.parse(bucket.month) }.getOrNull()
                val windowMs = fallbackDayMs.entries.filter { ym != null && YearMonth.from(it.key) == ym }.sumOf { it.value }
                val heardMs = filteredTracks.sumOf { it.ms }
                val share = if (heardMs > 0L && windowMs > 0L) minOf(1.0, windowMs.toDouble() / heardMs) else 1.0
                fun scaledMs(ms: Long) = (ms * share).toLong()
                fun scaledPlays(plays: Int) = if (plays <= 0) 0 else maxOf(1, Math.round(plays * share).toInt())
                filteredTracks.map { it.copy(ms = scaledMs(it.ms), plays = scaledPlays(it.plays)) }.forEach { entry ->
                    recentTracks.merge(entry.id, entry.copy()) { a, b -> a.also { it.absorb(b) } }
                    ListeningStats.primaryArtist(entry.artist)?.let { name ->
                        val aKey = name.lowercase(Locale.ROOT)
                        val aEntry = NameEntry(
                            name = name,
                            art = entry.art,
                            id = entry.artistId,
                            ms = entry.ms,
                            plays = entry.plays,
                        )
                        recentArtists.merge(aKey, aEntry) { a, b -> a.also { it.absorb(b) } }
                    }
                    entry.album?.trim()?.takeIf { it.isNotEmpty() }?.let { albumName ->
                        val k = albumKey(entry.albumId, albumName, entry.artist)
                        val alEntry = NameEntry(
                            name = albumName,
                            sub = entry.artist,
                            art = entry.art,
                            id = entry.albumId,
                            ms = entry.ms,
                            plays = entry.plays,
                        )
                        recentAlbums.merge(k, alEntry) { a, b -> a.also { it.absorb(b) } }
                    }
                }
                if (filteredTracks.isNotEmpty()) {
                    // The month's hour-of-day shape, sized to the window's time.
                    val monthHours = bucket.hours.sum()
                    val hourShare = if (monthHours > 0L && windowMs > 0L) minOf(1.0, windowMs.toDouble() / monthHours) else 1.0
                    repeat(24) { mergedHours[it] += (bucket.hours.getOrElse(it) { 0L } * hourShare).toLong() }
                }
            }

            val dayTotalMs = fallbackDayMs.values.sum()
            if (recentTracks.isEmpty() && dayTotalMs <= 0L) return emptyList()

            val byMonth = fallbackDayMs.entries.groupBy { YearMonth.from(it.key).toString() }
            val currentMonth = YearMonth.from(today).toString()
            val primaryDays = byMonth[currentMonth]?.associate { it.key.dayOfMonth to it.value }.orEmpty()
            val out = mutableListOf(
                StoredBucket(
                    version = 2,
                    month = currentMonth,
                    totalMs = if (dayTotalMs > 0L) dayTotalMs else recentTracks.values.sumOf { it.ms },
                    totalPlays = recentTracks.values.sumOf { it.plays },
                    tracks = recentTracks.values.toList(),
                    artists = recentArtists.values.toList(),
                    albums = recentAlbums.values.toList(),
                    hours = mergedHours.toList(),
                    days = primaryDays,
                ),
            )
            byMonth.filterKeys { it != currentMonth }.forEach { (monthKey, entries) ->
                out += StoredBucket(
                    version = 2,
                    month = monthKey,
                    days = entries.associate { it.key.dayOfMonth to it.value },
                )
            }
            return out
        }
    }
}
