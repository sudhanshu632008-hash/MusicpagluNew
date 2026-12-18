package com.sudhanshu.musicpaglu.ui.wrapped

import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.durationMillis
import com.sudhanshu.musicpaglu.data.stats.ArtistFacts
import com.sudhanshu.musicpaglu.data.stats.ListeningStats
import com.sudhanshu.musicpaglu.data.stats.RankedEntry
import com.sudhanshu.musicpaglu.data.stats.RankedSong
import com.sudhanshu.musicpaglu.data.stats.ReplayPeriod
import com.sudhanshu.musicpaglu.data.stats.ReplaySummary
import com.sudhanshu.musicpaglu.data.stats.StoredBucket
import com.sudhanshu.musicpaglu.data.stats.WrappedPlaySource
import com.sudhanshu.musicpaglu.data.stats.WrappedQualityTier
import com.sudhanshu.musicpaglu.data.stats.WrappedTelemetrySnapshot
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

/**
 * The 10–12 slide narrative arc for **Dial Wrapped**.
 *
 * Starts with high-energy volume, moves into top songs/artists/albums with
 * real artwork & Canvas/MV backdrops, reveals habits, monthly shifts, repeat
 * obsessions, hidden gems, and power-user audio stats, and ends on a dynamic
 * shareable Bento summary card + one-tap Top 50 playlist action.
 */
enum class WrappedSlideType {
    INTRO,
    TOTAL_TIME,
    TOP_SONG_SPOTLIGHT,
    TOP_SONGS,
    TOP_ARTIST_SPOTLIGHT,
    TOP_ARTISTS,
    TOP_ALBUMS,
    LISTENING_CLOCK,
    MONTHLY_SOUNDTRACK,
    REPEAT_AND_DISCOVERY,
    AUDIO_AND_MILESTONES,
    FINALE_BENTO,
}

enum class ClockPersona {
    EARLY_BIRD,
    AFTERNOON_GROOVER,
    EVENING_LISTENER,
    NIGHT_OWL,
}

data class MonthSoundtrack(
    /** `YYYY-MM`. */
    val month: String,
    val totalMs: Long,
    val topSongTitle: String,
    val topArtist: String,
    val artworkUrl: String?,
)

data class WeekdayWeekendSplit(
    val weekdayMs: Long,
    val weekendMs: Long,
) {
    val totalMs: Long get() = weekdayMs + weekendMs
    val weekdayFraction: Float get() = if (totalMs <= 0L) 0.5f else (weekdayMs.toFloat() / totalMs).coerceIn(0f, 1f)
    val weekendFraction: Float get() = 1f - weekdayFraction
}

data class TopSongDetails(
    val song: RankedSong,
    /** `YYYY-MM-DD` when first heard, if known. */
    val firstHeardDate: String?,
    /** `YYYY-MM-DD` with most plays in a single day, if known. */
    val peakDayDate: String?,
    val peakDayPlays: Int,
)

data class TopArtistDetails(
    val artist: RankedEntry,
    /** Share of total listening time (`0f..1f`). */
    val shareOfListening: Float,
    /** User's #1 song credited to this artist. */
    val signatureSong: RankedSong?,
)

data class RepeatOffenderInsight(
    val song: RankedSong,
    /** Single-day peak date (`YYYY-MM-DD`), or null when falling back to period total plays. */
    val peakDayDate: String?,
    val peakDayPlays: Int,
)

data class HiddenGemInsight(
    val song: RankedSong,
    /** Earliest month (`YYYY-MM`) where this track stood out before fading away. */
    val peakMonth: String,
)

data class DiscoveryComfortSplit(
    val newTrackCount: Int,
    val returningTrackCount: Int,
) {
    val total: Int get() = newTrackCount + returningTrackCount
    val discoveryFraction: Float get() = if (total <= 0) 0.5f else (newTrackCount.toFloat() / total).coerceIn(0f, 1f)
}

data class TrackMilestones(
    val shortestTrack: RankedSong?,
    val shortestDurationMs: Long,
    val longestTrack: RankedSong?,
    val longestDurationMs: Long,
    val neverSkippedSong: RankedSong?,
    val neverSkippedCount: Int,
)

data class WrappedSlide(
    val type: WrappedSlideType,
    /** Track whose audio snippet & Canvas/MV backdrop score this slide. */
    val soundtrackSong: Song?,
    /** Artwork URL used for color palette extraction & fallback backdrop. */
    val backdropArtworkUrl: String?,
    /** Hue rotation (degrees) applied to the fallback mesh so neighboring slides stay distinct. */
    val meshHueShift: Float,
    /** Display duration in ms before auto-advancing. */
    val durationMs: Long = DEFAULT_SLIDE_MS,
) {
    companion object {
        const val DEFAULT_SLIDE_MS = 12_500L
        const val SPOTLIGHT_SLIDE_MS = 14_000L
        const val FINALE_SLIDE_MS = 18_000L
    }
}

/** Complete computed model driving all slides of a **Dial Wrapped** session. */
data class WrappedDeck(
    val summary: ReplaySummary,
    val slides: List<WrappedSlide>,
    val daysEquivalent: Float,
    val topSong: TopSongDetails?,
    val topArtist: TopArtistDetails?,
    val clockPersona: ClockPersona,
    val weekdayWeekend: WeekdayWeekendSplit?,
    val monthlySoundtrack: List<MonthSoundtrack>,
    val repeatOffender: RepeatOffenderInsight?,
    val hiddenGem: HiddenGemInsight?,
    val discoverySplit: DiscoveryComfortSplit?,
    val telemetry: WrappedTelemetrySnapshot,
    val milestones: TrackMilestones,
    /** Top 50 tracks ready for the One-Tap "Music Paglu Wrapped Top 50" playlist. */
    val top50Songs: List<Song>,
) {
    /** Distinct tracks that should have their audio & video/canvas preloaded. */
    val soundtrackSongs: List<Song>
        get() = slides.mapNotNull { it.soundtrackSong }.distinctBy { it.videoId }

    /** Every artwork & artist portrait URL displayed anywhere in the deck, for zero pop-in preloading. */
    val allImageUrls: List<String>
        get() = buildList {
            slides.mapNotNullTo(this) { it.backdropArtworkUrl }
            summary.songs.take(8).mapNotNullTo(this) { it.song.thumbnailUrl }
            summary.artists.take(8).mapNotNullTo(this) { it.artworkUrl }
            summary.albums.take(8).mapNotNullTo(this) { it.artworkUrl }
            monthlySoundtrack.mapNotNullTo(this) { it.artworkUrl }
            topArtist?.signatureSong?.song?.thumbnailUrl?.let(::add)
            hiddenGem?.song?.song?.thumbnailUrl?.let(::add)
            repeatOffender?.song?.song?.thumbnailUrl?.let(::add)
            milestones.neverSkippedSong?.song?.thumbnailUrl?.let(::add)
        }.distinct()
}

/**
 * Pure builder turning [ReplaySummary] + monthly [StoredBucket]s + [WrappedTelemetrySnapshot]
 * into a complete [WrappedDeck]. Safe to unit-test with zero Android dependencies.
 */
object WrappedInsightsBuilder {

    fun build(
        summary: ReplaySummary,
        periodBuckets: List<StoredBucket>,
        priorBuckets: List<StoredBucket> = emptyList(),
        telemetry: WrappedTelemetrySnapshot = WrappedTelemetrySnapshot(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): WrappedDeck {
        val daysEquivalent = (summary.totalMs.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toFloat()

        // Top Song details (enriched with first-heard date & peak single-day repeats)
        val topSong = summary.songs.firstOrNull()?.let { lead ->
            val meta = telemetry.trackMetaById[lead.song.videoId]
            val firstDate = meta?.firstPlayedAt?.takeIf { it > 0L }?.let { epoch ->
                runCatching { Instant.ofEpochMilli(epoch).atZone(zone).toLocalDate().toString() }.getOrNull()
            } ?: earliestMonthForTrack(lead.song.videoId, periodBuckets)
            TopSongDetails(
                song = lead,
                firstHeardDate = firstDate,
                peakDayDate = meta?.bestDayDate,
                peakDayPlays = meta?.bestDayPlays ?: 0,
            )
        }

        // Top Artist details (% share + signature top track by that artist)
        val topArtist = summary.artists.firstOrNull()?.let { lead ->
            val share = if (summary.totalMs > 0L) {
                (lead.ms.toFloat() / summary.totalMs.toFloat()).coerceIn(0.01f, 1f)
            } else {
                0f
            }
            val signature = summary.songs.firstOrNull { ranked ->
                val primary = ListeningStats.primaryArtist(ranked.song.artist) ?: ranked.song.artist
                primary.equals(lead.title, ignoreCase = true) ||
                    ranked.song.artist.contains(lead.title, ignoreCase = true)
            }
            TopArtistDetails(
                artist = lead,
                shareOfListening = share,
                signatureSong = signature,
            )
        }

        val clockPersona = personaForHour(summary.peakHour ?: 14)
        val weekdayWeekend = computeWeekdayWeekend(periodBuckets)
        val monthlySoundtrack = computeMonthlySoundtrack(periodBuckets)
        val repeatOffender = computeRepeatOffender(summary, telemetry)
        val hiddenGem = computeHiddenGem(summary, periodBuckets)
        val discoverySplit = computeDiscoverySplit(summary, priorBuckets)
        val milestones = computeMilestones(summary, telemetry)

        // Pick distinct top songs to score each chapter so the music evolves across slides.
        val topPool = summary.songs.map { it.song }
        fun songAt(index: Int): Song? = topPool.getOrNull(index) ?: topPool.firstOrNull()

        val slides = buildList {
            // 1. Intro
            add(
                WrappedSlide(
                    type = WrappedSlideType.INTRO,
                    soundtrackSong = songAt(0),
                    backdropArtworkUrl = songAt(0)?.thumbnailUrl,
                    meshHueShift = 0f,
                    durationMs = 9_500L,
                ),
            )
            // 2. Total Listening Time & Volume
            add(
                WrappedSlide(
                    type = WrappedSlideType.TOTAL_TIME,
                    soundtrackSong = songAt(0),
                    backdropArtworkUrl = songAt(1)?.thumbnailUrl ?: songAt(0)?.thumbnailUrl,
                    meshHueShift = 38f,
                ),
            )
            // 3. Top Song Spotlight
            if (topSong != null) {
                add(
                    WrappedSlide(
                        type = WrappedSlideType.TOP_SONG_SPOTLIGHT,
                        soundtrackSong = topSong.song.song,
                        backdropArtworkUrl = topSong.song.song.thumbnailUrl,
                        meshHueShift = 82f,
                        durationMs = WrappedSlide.SPOTLIGHT_SLIDE_MS,
                    ),
                )
            }
            // 4. Top 5 Songs
            if (summary.songs.size >= 2) {
                add(
                    WrappedSlide(
                        type = WrappedSlideType.TOP_SONGS,
                        soundtrackSong = songAt(1),
                        backdropArtworkUrl = songAt(1)?.thumbnailUrl,
                        meshHueShift = 118f,
                    ),
                )
            }
            // 5. Top Artist Spotlight
            if (topArtist != null) {
                val artistTrack = topArtist.signatureSong?.song ?: songAt(0)
                add(
                    WrappedSlide(
                        type = WrappedSlideType.TOP_ARTIST_SPOTLIGHT,
                        soundtrackSong = artistTrack,
                        backdropArtworkUrl = topArtist.artist.artworkUrl ?: artistTrack?.thumbnailUrl,
                        meshHueShift = 158f,
                        durationMs = WrappedSlide.SPOTLIGHT_SLIDE_MS,
                    ),
                )
            }
            // 6. Top 5 Artists
            if (summary.artists.size >= 2) {
                add(
                    WrappedSlide(
                        type = WrappedSlideType.TOP_ARTISTS,
                        soundtrackSong = songAt(2),
                        backdropArtworkUrl = summary.artists.firstOrNull()?.artworkUrl ?: songAt(2)?.thumbnailUrl,
                        meshHueShift = 196f,
                    ),
                )
            }
            // 7. Top 5 Albums
            if (summary.albums.isNotEmpty()) {
                val albumTrack = summary.songs.firstOrNull {
                    it.song.albumName.equals(summary.albums.first().title, ignoreCase = true)
                }?.song ?: songAt(3)
                add(
                    WrappedSlide(
                        type = WrappedSlideType.TOP_ALBUMS,
                        soundtrackSong = albumTrack,
                        backdropArtworkUrl = summary.albums.first().artworkUrl ?: albumTrack?.thumbnailUrl,
                        meshHueShift = 228f,
                    ),
                )
            }
            // 8. Listening Clock (24h radial + Weekday/Weekend)
            if (summary.hourOfDay.any { it > 0L }) {
                add(
                    WrappedSlide(
                        type = WrappedSlideType.LISTENING_CLOCK,
                        soundtrackSong = songAt(3),
                        backdropArtworkUrl = songAt(3)?.thumbnailUrl,
                        meshHueShift = 262f,
                    ),
                )
            }
            // 9. Year in Seasons / Monthly Soundtrack
            if (monthlySoundtrack.size >= 2) {
                add(
                    WrappedSlide(
                        type = WrappedSlideType.MONTHLY_SOUNDTRACK,
                        soundtrackSong = songAt(4),
                        backdropArtworkUrl = monthlySoundtrack.lastOrNull()?.artworkUrl ?: songAt(4)?.thumbnailUrl,
                        meshHueShift = 294f,
                        durationMs = WrappedSlide.SPOTLIGHT_SLIDE_MS,
                    ),
                )
            }
            // 10. Repeat Offender + Discovery vs Comfort + Hidden Gem
            if (repeatOffender != null || hiddenGem != null || discoverySplit != null) {
                val scoreTrack = hiddenGem?.song?.song ?: repeatOffender?.song?.song ?: songAt(4)
                add(
                    WrappedSlide(
                        type = WrappedSlideType.REPEAT_AND_DISCOVERY,
                        soundtrackSong = scoreTrack,
                        backdropArtworkUrl = scoreTrack?.thumbnailUrl,
                        meshHueShift = 324f,
                    ),
                )
            }
            // 11. Power-User Audio Stats & Milestones
            val hasMilestones = milestones.shortestTrack != null || milestones.longestTrack != null ||
                summary.distinctSongs >= 3
            if (telemetry.hasAudioStats || hasMilestones) {
                add(
                    WrappedSlide(
                        type = WrappedSlideType.AUDIO_AND_MILESTONES,
                        soundtrackSong = milestones.neverSkippedSong?.song ?: songAt(2),
                        backdropArtworkUrl = songAt(2)?.thumbnailUrl,
                        meshHueShift = 18f,
                    ),
                )
            }
            // 12. Finale Bento Summary + Share + One-Tap Top 50 Playlist
            add(
                WrappedSlide(
                    type = WrappedSlideType.FINALE_BENTO,
                    soundtrackSong = songAt(0),
                    backdropArtworkUrl = songAt(0)?.thumbnailUrl ?: summary.artists.firstOrNull()?.artworkUrl,
                    meshHueShift = 0f,
                    durationMs = WrappedSlide.FINALE_SLIDE_MS,
                ),
            )
        }

        return WrappedDeck(
            summary = summary,
            slides = slides,
            daysEquivalent = daysEquivalent,
            topSong = topSong,
            topArtist = topArtist,
            clockPersona = clockPersona,
            weekdayWeekend = weekdayWeekend,
            monthlySoundtrack = monthlySoundtrack,
            repeatOffender = repeatOffender,
            hiddenGem = hiddenGem,
            discoverySplit = discoverySplit,
            telemetry = telemetry,
            milestones = milestones,
            top50Songs = summary.songs.take(50).map { it.song },
        )
    }

    private fun personaForHour(hour: Int): ClockPersona = when (hour) {
        in 5..10 -> ClockPersona.EARLY_BIRD
        in 11..16 -> ClockPersona.AFTERNOON_GROOVER
        in 17..21 -> ClockPersona.EVENING_LISTENER
        else -> ClockPersona.NIGHT_OWL
    }

    private fun earliestMonthForTrack(videoId: String, buckets: List<StoredBucket>): String? =
        buckets
            .filter { b -> b.tracks.any { it.id == videoId && (it.ms > 0L || it.plays > 0) } }
            .minOfOrNull { it.month }

    private fun computeWeekdayWeekend(buckets: List<StoredBucket>): WeekdayWeekendSplit? {
        var weekdayMs = 0L
        var weekendMs = 0L
        buckets.forEach { bucket ->
            val ym = runCatching { YearMonth.parse(bucket.month) }.getOrNull() ?: return@forEach
            bucket.days.forEach { (dayNum, ms) ->
                if (ms > 0L && dayNum in 1..ym.lengthOfMonth()) {
                    val dow = ym.atDay(dayNum).dayOfWeek
                    if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
                        weekendMs += ms
                    } else {
                        weekdayMs += ms
                    }
                }
            }
        }
        return if (weekdayMs + weekendMs > 0L) WeekdayWeekendSplit(weekdayMs, weekendMs) else null
    }

    private fun computeMonthlySoundtrack(buckets: List<StoredBucket>): List<MonthSoundtrack> {
        if (buckets.isEmpty()) return emptyList()
        // Merge across devices for each YYYY-MM month.
        val byMonth = buckets.groupBy { it.month }
        return byMonth.entries
            .sortedBy { it.key }
            .mapNotNull { (month, list) ->
                val trackTotals = LinkedHashMap<String, Triple<Long, Int, com.sudhanshu.musicpaglu.data.stats.TrackEntry>>()
                var totalMs = 0L
                list.forEach { b ->
                    totalMs += maxOf(b.totalMs, b.tracks.sumOf { it.ms })
                    b.tracks.forEach { t ->
                        val prev = trackTotals[t.id]
                        if (prev == null) {
                            trackTotals[t.id] = Triple(t.ms, t.plays, t)
                        } else {
                            trackTotals[t.id] = Triple(prev.first + t.ms, prev.second + t.plays, prev.third)
                        }
                    }
                }
                val top = trackTotals.values
                    .sortedWith(compareByDescending<Triple<Long, Int, *>> { it.first }.thenByDescending { it.second })
                    .firstOrNull()?.third ?: return@mapNotNull null
                if (totalMs <= 0L) return@mapNotNull null
                MonthSoundtrack(
                    month = month,
                    totalMs = totalMs,
                    topSongTitle = top.title,
                    topArtist = ListeningStats.primaryArtist(top.artist) ?: top.artist,
                    artworkUrl = top.art ?: ArtistFacts.imageFor(top.artist),
                )
            }
    }

    private fun computeRepeatOffender(
        summary: ReplaySummary,
        telemetry: WrappedTelemetrySnapshot,
    ): RepeatOffenderInsight? {
        val songById = summary.songs.associateBy { it.song.videoId }
        // Prefer highest single-day repeat count when telemetry has one (>= 2 repeats in a day).
        val bestSingleDay = telemetry.trackMetaById.values
            .filter { it.bestDayPlays >= 2 && it.bestDayDate != null && it.id in songById }
            .maxByOrNull { it.bestDayPlays }
        if (bestSingleDay != null) {
            return RepeatOffenderInsight(
                song = songById.getValue(bestSingleDay.id),
                peakDayDate = bestSingleDay.bestDayDate,
                peakDayPlays = bestSingleDay.bestDayPlays,
            )
        }
        // Day-0 fallback: most-replayed track in the period.
        val fallback = summary.mostReplayed ?: return null
        return RepeatOffenderInsight(
            song = fallback,
            peakDayDate = null,
            peakDayPlays = fallback.plays,
        )
    }

    /**
     * Finds a "Hidden Gem": a song heavily played in the earlier half of active
     * months that hasn't been played in the most recent month(s).
     */
    private fun computeHiddenGem(
        summary: ReplaySummary,
        buckets: List<StoredBucket>,
    ): HiddenGemInsight? {
        val distinctMonths = buckets.map { it.month }.distinct().sorted()
        if (distinctMonths.size < 3) return null
        val splitIndex = (distinctMonths.size / 2).coerceAtLeast(1)
        val earlyMonths = distinctMonths.take(splitIndex).toSet()
        val recentMonths = distinctMonths.takeLast(maxOf(1, distinctMonths.size - splitIndex)).toSet()

        val recentIds = buckets.filter { it.month in recentMonths }
            .flatMap { it.tracks }
            .filter { it.plays > 0 || it.ms > 30_000L }
            .mapTo(HashSet()) { it.id }

        val earlyScore = LinkedHashMap<String, Pair<Long, String>>()
        buckets.filter { it.month in earlyMonths }.forEach { b ->
            b.tracks.forEach { t ->
                if (t.id !in recentIds && (t.plays >= 2 || t.ms >= 120_000L)) {
                    val prev = earlyScore[t.id]
                    val newMs = (prev?.first ?: 0L) + t.ms
                    val peakM = if (prev == null || t.ms > prev.first) b.month else prev.second
                    earlyScore[t.id] = newMs to peakM
                }
            }
        }
        val winner = earlyScore.maxByOrNull { it.value.first } ?: return null
        val ranked = summary.songs.firstOrNull { it.song.videoId == winner.key } ?: return null
        return HiddenGemInsight(song = ranked, peakMonth = winner.value.second)
    }

    private fun computeDiscoverySplit(
        summary: ReplaySummary,
        priorBuckets: List<StoredBucket>,
    ): DiscoveryComfortSplit? {
        if (summary.songs.size < 4 || priorBuckets.isEmpty()) return null
        val priorIds = priorBuckets.flatMap { it.tracks }.mapTo(HashSet()) { it.id }
        if (priorIds.isEmpty()) return null
        var returning = 0
        var discovery = 0
        summary.songs.forEach { ranked ->
            if (ranked.song.videoId in priorIds) returning++ else discovery++
        }
        return if (returning + discovery > 0) DiscoveryComfortSplit(discovery, returning) else null
    }

    private fun computeMilestones(
        summary: ReplaySummary,
        telemetry: WrappedTelemetrySnapshot,
    ): TrackMilestones {
        val top50 = summary.songs.take(50)
        val withDuration = top50.mapNotNull { ranked ->
            val ms = telemetry.trackMetaById[ranked.song.videoId]?.durationMs?.takeIf { it > 0L }
                ?: ranked.song.durationMillis().takeIf { it > 0L }
            ms?.let { ranked to it }
        }
        val shortest = withDuration.minByOrNull { it.second }
        val longest = withDuration.maxByOrNull { it.second }?.takeIf { it.first.song.videoId != shortest?.first?.song?.videoId }

        // "Never Skipped": most-played track with >= 3 completed listens and 0 skips.
        val songById = summary.songs.associateBy { it.song.videoId }
        val neverSkippedMeta = telemetry.trackMetaById.values
            .filter { it.completedPlays >= 3 && it.skippedPlays == 0 && it.id in songById }
            .maxByOrNull { it.completedPlays }
        val neverSkipped = neverSkippedMeta?.let { songById[it.id] }

        return TrackMilestones(
            shortestTrack = shortest?.first,
            shortestDurationMs = shortest?.second ?: 0L,
            longestTrack = longest?.first,
            longestDurationMs = longest?.second ?: 0L,
            neverSkippedSong = neverSkipped,
            neverSkippedCount = neverSkippedMeta?.completedPlays ?: 0,
        )
    }
}
