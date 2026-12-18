package com.sudhanshu.musicpaglu.data.stats

import android.util.Log
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.durationMillis
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs

/** Audio fidelity tier bucketed for Dial Wrapped's Audio Quality Breakdown slide. */
enum class WrappedQualityTier(val key: String) {
    LOSSLESS("LOSSLESS"),
    DOLBY("DOLBY"),
    HIGH("HIGH"),
    STANDARD("STANDARD"),
}

/** High-level playback origin bucketed for Dial Wrapped's Source Split slide. */
enum class WrappedPlaySource(val key: String) {
    LIBRARY("LIBRARY"),
    RADIO("RADIO"),
    SEARCH("SEARCH"),
    HOME("HOME"),
    EXPLORE("EXPLORE"),
    LOCAL("LOCAL"),
}

/** Snapshot of active playback context passed from PlaybackService/ListeningRecorder. */
data class WrappedSampleContext(
    val quality: WrappedQualityTier = WrappedQualityTier.STANDARD,
    val source: WrappedPlaySource = WrappedPlaySource.HOME,
    val playbackSpeed: Float = 1f,
    val pitch: Float = 1f,
    val eqActive: Boolean = false,
    val eqLabel: String? = null,
    val spatialActive: Boolean = false,
)

@Serializable
data class WrappedTrackMeta(
    val id: String,
    var title: String = "",
    var artist: String = "",
    var art: String? = null,
    var durationMs: Long = 0L,
    /** Epoch ms of the very first time this track was recorded. */
    var firstPlayedAt: Long = 0L,
    /** Highest single-day play count for this track (`YYYY-MM-DD`). */
    var bestDayDate: String? = null,
    var bestDayPlays: Int = 0,
    /** Scratch tracker for the current calendar day's repeats. */
    var currentDayDate: String? = null,
    var currentDayPlays: Int = 0,
    /** Number of listens that crossed >= 85% completion. */
    var completedPlays: Int = 0,
    /** Number of listens abandoned before 50% (and at least 5s into track). */
    var skippedPlays: Int = 0,
    /** Sum of completion ratios (0.0..1.0) across recorded track finishes. */
    var completionRatioSum: Double = 0.0,
    var completionSamples: Int = 0,
)

@Serializable
data class WrappedMonthTelemetry(
    /** `YYYY-MM`. */
    val month: String,
    val qualityMs: MutableMap<String, Long> = LinkedHashMap(),
    val sourceMs: MutableMap<String, Long> = LinkedHashMap(),
    var customSpeedMs: Long = 0L,
    var customPitchMs: Long = 0L,
    var eqActiveMs: Long = 0L,
    var spatialMs: Long = 0L,
    val eqLabelsMs: MutableMap<String, Long> = LinkedHashMap(),
    var longestSessionMs: Long = 0L,
    var longestSessionDate: String? = null,
    var completionRatioSum: Double = 0.0,
    var completionSamples: Int = 0,
)

@Serializable
data class WrappedTelemetryFile(
    val version: Int = 1,
    val months: List<WrappedMonthTelemetry> = emptyList(),
    val tracks: List<WrappedTrackMeta> = emptyList(),
)

/** Merged telemetry view for a [ReplayPeriod], ready for [com.sudhanshu.musicpaglu.ui.wrapped.WrappedInsightsBuilder]. */
data class WrappedTelemetrySnapshot(
    val qualityMs: Map<WrappedQualityTier, Long> = emptyMap(),
    val sourceMs: Map<WrappedPlaySource, Long> = emptyMap(),
    val customSpeedMs: Long = 0L,
    val customPitchMs: Long = 0L,
    val eqActiveMs: Long = 0L,
    val spatialMs: Long = 0L,
    val topEqLabel: String? = null,
    val longestSessionMs: Long = 0L,
    val longestSessionDate: String? = null,
    val averageCompletionRatio: Float? = null,
    val completionSamples: Int = 0,
    val trackMetaById: Map<String, WrappedTrackMeta> = emptyMap(),
) {
    val totalQualityMs: Long get() = qualityMs.values.sum()
    val totalSourceMs: Long get() = sourceMs.values.sum()
    val hasAudioStats: Boolean
        get() = totalQualityMs > 0L || totalSourceMs > 0L || customSpeedMs > 0L || eqActiveMs > 0L || completionSamples > 0
}

/**
 * Compact, append-friendly local telemetry store (`listening/<deviceId>/wrapped_telemetry.json`)
 * powering Dial Wrapped's extended habit & power-user slides:
 * - First-heard date & highest single-day repeat count per track
 * - Longest uninterrupted listening session
 * - Skip & completion rates + "Never Skipped" badge
 * - Audio quality breakdown (Lossless / Dolby / HQ / Standard)
 * - Custom speed / pitch / EQ / spatial audio tweaks
 * - Listening context source split (Library / Radio / Search / Home / Explore / Local)
 *
 * Bounded in size (~10–35 KB on disk) and written atomically off the main thread.
 */
object WrappedTelemetryStore {
    private const val TAG = "WrappedTelemetry"
    private const val FILE_NAME = "wrapped_telemetry.json"
    private const val KEEP_MONTHS = 36
    private const val MAX_TRACKS = 1_200
    private const val SESSION_GAP_MS = 15L * 60L * 1000L

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val lock = Any()
    private var directory: File? = null
    private var loaded = false
    private var dirty = false

    private val months = LinkedHashMap<String, WrappedMonthTelemetry>()
    private val tracks = LinkedHashMap<String, WrappedTrackMeta>()

    // Live uninterrupted session tracker (resets when gap > 15 minutes).
    private var lastSampleWallMs = 0L
    private var currentSessionMs = 0L
    private var currentSessionDate: String? = null

    fun init(deviceDirectory: File) {
        synchronized(lock) {
            directory = deviceDirectory
            loaded = false
            dirty = false
            months.clear()
            tracks.clear()
            lastSampleWallMs = 0L
            currentSessionMs = 0L
            currentSessionDate = null
        }
    }

    private fun ensureLoadedLocked() {
        if (loaded) return
        loaded = true
        val dir = directory ?: return
        val file = File(dir, FILE_NAME)
        if (!file.exists()) return
        runCatching {
            val decoded = json.decodeFromString(WrappedTelemetryFile.serializer(), file.readText())
            decoded.months.forEach { months[it.month] = it }
            decoded.tracks.forEach { tracks[it.id] = it }
        }.onFailure { Log.w(TAG, "Could not read $FILE_NAME", it) }
    }

    /**
     * Records one listening tick (called alongside [ListeningStats.record]).
     */
    fun recordSample(
        song: Song,
        playedMs: Long,
        countsAsPlay: Boolean,
        context: WrappedSampleContext,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ) {
        if (song.videoId.isBlank() || (playedMs <= 0L && !countsAsPlay)) return
        val zoned = Instant.ofEpochMilli(nowMs).atZone(zone)
        val monthKey = YearMonth.from(zoned).toString()
        val dayKey = zoned.toLocalDate().toString()

        synchronized(lock) {
            ensureLoadedLocked()
            val m = months.getOrPut(monthKey) { WrappedMonthTelemetry(month = monthKey) }

            if (playedMs > 0L) {
                m.qualityMs[context.quality.key] = (m.qualityMs[context.quality.key] ?: 0L) + playedMs
                m.sourceMs[context.source.key] = (m.sourceMs[context.source.key] ?: 0L) + playedMs
                if (abs(context.playbackSpeed - 1f) >= 0.03f) {
                    m.customSpeedMs += playedMs
                }
                if (abs(context.pitch - 1f) >= 0.03f) {
                    m.customPitchMs += playedMs
                }
                if (context.eqActive) {
                    m.eqActiveMs += playedMs
                    context.eqLabel?.trim()?.takeIf { it.isNotEmpty() }?.let { label ->
                        m.eqLabelsMs[label] = (m.eqLabelsMs[label] ?: 0L) + playedMs
                    }
                }
                if (context.spatialActive) {
                    m.spatialMs += playedMs
                }

                // Track uninterrupted listening session (gap <= 15 min keeps session alive).
                if (lastSampleWallMs > 0L && nowMs - lastSampleWallMs in 0L..SESSION_GAP_MS) {
                    currentSessionMs += playedMs
                } else {
                    currentSessionMs = playedMs
                    currentSessionDate = dayKey
                }
                lastSampleWallMs = nowMs
                if (currentSessionMs > m.longestSessionMs) {
                    m.longestSessionMs = currentSessionMs
                    m.longestSessionDate = currentSessionDate ?: dayKey
                }
            }

            val meta = tracks.getOrPut(song.videoId) {
                WrappedTrackMeta(
                    id = song.videoId,
                    title = song.title,
                    artist = song.artist,
                    art = song.thumbnailUrl,
                    durationMs = song.durationMillis(),
                    firstPlayedAt = nowMs,
                )
            }
            if (meta.firstPlayedAt == 0L) meta.firstPlayedAt = nowMs
            if (song.title.isNotBlank()) meta.title = song.title
            if (song.artist.isNotBlank()) meta.artist = song.artist
            if (meta.art == null && song.thumbnailUrl != null) meta.art = song.thumbnailUrl
            val statedDuration = song.durationMillis()
            if (statedDuration > 0L && meta.durationMs <= 0L) meta.durationMs = statedDuration

            if (countsAsPlay) {
                if (meta.currentDayDate == dayKey) {
                    meta.currentDayPlays += 1
                } else {
                    meta.currentDayDate = dayKey
                    meta.currentDayPlays = 1
                }
                if (meta.currentDayPlays > meta.bestDayPlays) {
                    meta.bestDayPlays = meta.currentDayPlays
                    meta.bestDayDate = dayKey
                }
            }

            dirty = true
        }
    }

    /**
     * Records how much of [song] was heard when playback moved off it, powering
     * average completion %, skip detection, and the "Never Skipped" badge.
     */
    fun recordTrackOutcome(
        song: Song,
        playedMs: Long,
        durationMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ) {
        if (song.videoId.isBlank() || playedMs < 5_000L) return
        val length = durationMs.takeIf { it > 0L } ?: song.durationMillis()
        if (length <= 0L) return
        val ratio = (playedMs.toDouble() / length.toDouble()).coerceIn(0.0, 1.0)
        val monthKey = YearMonth.from(Instant.ofEpochMilli(nowMs).atZone(zone)).toString()

        synchronized(lock) {
            ensureLoadedLocked()
            val m = months.getOrPut(monthKey) { WrappedMonthTelemetry(month = monthKey) }
            m.completionRatioSum += ratio
            m.completionSamples += 1

            val meta = tracks.getOrPut(song.videoId) {
                WrappedTrackMeta(
                    id = song.videoId,
                    title = song.title,
                    artist = song.artist,
                    art = song.thumbnailUrl,
                    durationMs = length,
                    firstPlayedAt = nowMs,
                )
            }
            if (length > 0L) meta.durationMs = length
            meta.completionRatioSum += ratio
            meta.completionSamples += 1
            if (ratio >= 0.85) {
                meta.completedPlays += 1
            } else if (ratio < 0.50) {
                meta.skippedPlays += 1
            }
            dirty = true
        }
    }

    fun pendingSnapshot(): WrappedTelemetryFile? = synchronized(lock) {
        if (!dirty) return null
        dirty = false
        pruneLocked()
        WrappedTelemetryFile(
            version = 1,
            months = months.values.map {
                it.copy(
                    qualityMs = LinkedHashMap(it.qualityMs),
                    sourceMs = LinkedHashMap(it.sourceMs),
                    eqLabelsMs = LinkedHashMap(it.eqLabelsMs),
                )
            },
            tracks = tracks.values.map { it.copy() },
        )
    }

    fun writeSnapshot(snapshot: WrappedTelemetryFile) {
        val dir = synchronized(lock) { directory } ?: return
        runCatching {
            dir.mkdirs()
            val file = File(dir, FILE_NAME)
            val tmp = File(dir, "$FILE_NAME.tmp")
            tmp.writeText(json.encodeToString(WrappedTelemetryFile.serializer(), snapshot))
            if (!tmp.renameTo(file)) {
                if (file.delete() && tmp.renameTo(file)) Unit else tmp.delete()
            }
        }.onFailure { Log.w(TAG, "Could not write $FILE_NAME", it) }
    }

    /** Builds a merged [WrappedTelemetrySnapshot] covering [period] as of [today]. */
    fun snapshot(period: ReplayPeriod, today: LocalDate = LocalDate.now()): WrappedTelemetrySnapshot =
        synchronized(lock) {
            ensureLoadedLocked()
            val qualityTotals = LinkedHashMap<WrappedQualityTier, Long>()
            val sourceTotals = LinkedHashMap<WrappedPlaySource, Long>()
            val eqLabels = LinkedHashMap<String, Long>()
            var customSpeed = 0L
            var customPitch = 0L
            var eqActive = 0L
            var spatial = 0L
            var bestSessionMs = 0L
            var bestSessionDate: String? = null
            var ratioSum = 0.0
            var ratioSamples = 0

            months.values.forEach { m ->
                val ym = runCatching { YearMonth.parse(m.month) }.getOrNull() ?: return@forEach
                if (!period.covers(ym, today)) return@forEach
                m.qualityMs.forEach { (k, ms) ->
                    if (ms > 0L) {
                        val tier = WrappedQualityTier.entries.firstOrNull { it.key == k } ?: WrappedQualityTier.STANDARD
                        qualityTotals[tier] = (qualityTotals[tier] ?: 0L) + ms
                    }
                }
                m.sourceMs.forEach { (k, ms) ->
                    if (ms > 0L) {
                        val src = WrappedPlaySource.entries.firstOrNull { it.key == k } ?: WrappedPlaySource.HOME
                        sourceTotals[src] = (sourceTotals[src] ?: 0L) + ms
                    }
                }
                m.eqLabelsMs.forEach { (label, ms) ->
                    if (ms > 0L) eqLabels[label] = (eqLabels[label] ?: 0L) + ms
                }
                customSpeed += m.customSpeedMs
                customPitch += m.customPitchMs
                eqActive += m.eqActiveMs
                spatial += m.spatialMs
                if (m.longestSessionMs > bestSessionMs) {
                    bestSessionMs = m.longestSessionMs
                    bestSessionDate = m.longestSessionDate
                }
                ratioSum += m.completionRatioSum
                ratioSamples += m.completionSamples
            }

            WrappedTelemetrySnapshot(
                qualityMs = qualityTotals,
                sourceMs = sourceTotals,
                customSpeedMs = customSpeed,
                customPitchMs = customPitch,
                eqActiveMs = eqActive,
                spatialMs = spatial,
                topEqLabel = eqLabels.maxByOrNull { it.value }?.key,
                longestSessionMs = bestSessionMs,
                longestSessionDate = bestSessionDate,
                averageCompletionRatio = if (ratioSamples > 0) {
                    (ratioSum / ratioSamples).toFloat().coerceIn(0f, 1f)
                } else {
                    null
                },
                completionSamples = ratioSamples,
                trackMetaById = tracks.mapValues { it.value.copy() },
            )
        }

    private fun pruneLocked() {
        if (months.size > KEEP_MONTHS) {
            months.keys.sorted().take(months.size - KEEP_MONTHS).forEach { months.remove(it) }
        }
        if (tracks.size > MAX_TRACKS) {
            tracks.entries
                .sortedWith(compareBy<Map.Entry<String, WrappedTrackMeta>> { it.value.bestDayPlays }.thenBy { it.value.firstPlayedAt })
                .take(tracks.size - MAX_TRACKS)
                .forEach { tracks.remove(it.key) }
        }
    }
}

/**
 * What Dial Wrapped notes about the sound as a tick is heard: the quality
 * actually decoding (from [com.sudhanshu.musicpaglu.data.NerdStats], so a "Lossless"
 * setting that fell back to a lossy stream counts as what it was), where the
 * queue came from, the speed and pitch, and the equalizer. Called by the
 * playback service's sampler.
 */
fun wrappedSampleContext(
    song: Song,
    source: com.sudhanshu.musicpaglu.data.model.PlaybackSourceType?,
    speed: Float,
    pitch: Float,
): WrappedSampleContext {
    val heard = com.sudhanshu.musicpaglu.data.NerdStats.current.value
    val quality = when {
        heard?.isDolbyAtmos == true -> WrappedQualityTier.DOLBY
        heard?.isLossless == true -> WrappedQualityTier.LOSSLESS
        heard?.isHiQuality == true -> WrappedQualityTier.HIGH
        else -> WrappedQualityTier.STANDARD
    }
    val from = when {
        song.localUri != null || song.localPath != null -> WrappedPlaySource.LOCAL
        source == com.sudhanshu.musicpaglu.data.model.PlaybackSourceType.SEARCH -> WrappedPlaySource.SEARCH
        source == com.sudhanshu.musicpaglu.data.model.PlaybackSourceType.EXPLORE -> WrappedPlaySource.EXPLORE
        // A track started from Stats or Replay starts a station off itself.
        source == com.sudhanshu.musicpaglu.data.model.PlaybackSourceType.REPLAY -> WrappedPlaySource.RADIO
        source == null || source == com.sudhanshu.musicpaglu.data.model.PlaybackSourceType.HOME -> WrappedPlaySource.HOME
        // An album, playlist, the history or the queue: what the listener picked out.
        else -> WrappedPlaySource.LIBRARY
    }
    val eqOn = com.sudhanshu.musicpaglu.data.settings.AppSettings.equalizerEnabled.value
    return WrappedSampleContext(
        quality = quality,
        source = from,
        playbackSpeed = speed,
        pitch = pitch,
        eqActive = eqOn,
        eqLabel = if (eqOn) {
            com.sudhanshu.musicpaglu.data.settings.AppSettings.equalizerMode.value.name.lowercase()
                .replaceFirstChar { it.uppercase() }
        } else {
            null
        },
        spatialActive = com.sudhanshu.musicpaglu.data.settings.AppSettings.spatialAudio.value,
    )
}
