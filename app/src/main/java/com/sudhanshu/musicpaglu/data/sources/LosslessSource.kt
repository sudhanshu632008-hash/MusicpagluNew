package com.sudhanshu.musicpaglu.data.sources

import com.sudhanshu.musicpaglu.data.TrackLog
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.AudioQuality
import com.sudhanshu.musicpaglu.data.sources.lossless.LosslessProvider
import com.sudhanshu.musicpaglu.data.sources.lossless.VerificationRequired
import com.sudhanshu.musicpaglu.playback.StreamContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch

class LosslessSource(
    override val config: SourceConfig,
) : MusicSource, SourceRegistry.ConfigBacked {

    val provider: LosslessProvider = providerFor(config.kind)

    override val configId: String get() = config.id
    override val kind: SourceKind get() = config.kind
    override val displayName: String get() = config.label.ifBlank { kind.label }

    override suspend fun health(): SourceHealth =
        if (provider.session.verified.value) SourceHealth.Ok("Verified") else SourceHealth.Rejected("Verifies when turned on")

    override suspend fun search(query: String, limit: Int, waitForAll: Boolean, request: StreamRequest?): List<Song> {
        if (!provider.session.verified.value) return emptyList()
        return provider.search(query, limit).map { track ->
            Song(
                videoId = SourceRegistry.trackKey(config.id, track.id),
                title = track.title,
                artist = track.artist.ifBlank { "Unknown Artist" },
                albumName = track.album,
                thumbnailUrl = track.coverUrl,
                durationText = track.durationSec?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" },
                sourceQuality = "LOSSLESS",
                isExplicit = track.explicit,
            )
        }
    }

    override suspend fun stream(trackId: String, request: StreamRequest): SourceStream? {
        if (!provider.session.verified.value) return null
        val stream = try {
            provider.stream(trackId)
        } catch (e: VerificationRequired) {
            TrackLog.w(TAG, "${provider.label}: verification expired; verify again on the Sources screen")
            return null
        } ?: return null
        if (stream.transport != null) {
            StreamContainer.declare(stream.url, stream.transport)
        }
        TrackLog.d(TAG, "  ✓ ${provider.label} ${stream.format.summary} ${stream.url.take(96)}")
        return SourceStream(url = stream.url, format = stream.format)
    }

    companion object {
        private const val TAG = "MusicPaglu"

        fun providerFor(kind: SourceKind): LosslessProvider = when (kind) {
            SourceKind.QOBUZ -> LosslessProvider.Qobuz
            else -> LosslessProvider.Tidal
        }

        fun toggled(on: Boolean, provider: LosslessProvider): LosslessProvider? {
            provider.session.forget()
            return provider.takeIf { on }
        }

        fun lossesOf(provider: LosslessProvider): Flow<Unit> =
            provider.session.lost.onSubscription { if (provider.session.expired.value) emit(Unit) }

        fun kindOf(provider: LosslessProvider): SourceKind =
            if (provider == LosslessProvider.Qobuz) SourceKind.QOBUZ else SourceKind.TIDAL

        val losslessInUse: Flow<Boolean> = combine(
            AppSettings.audioQualityWifi,
            AppSettings.audioQualityCellular,
            AppSettings.meteredConnection,
        ) { _, _, _ -> AppSettings.effectiveAudioQuality == AudioQuality.LOSSLESS }

        private fun switchOffInRegistry(provider: LosslessProvider): Boolean {
            val on = SourceRegistry.configs.value.filter { it.kind == kindOf(provider) && it.enabled }
            on.forEach { SourceRegistry.setEnabled(it.id, false) }
            return on.isNotEmpty()
        }

        const val CHECK_EVERY_MS = 5 * 60_000L

        fun watchExpiry(
            scope: CoroutineScope,
            inUse: Flow<Boolean> = losslessInUse,
            switchOff: (LosslessProvider) -> Boolean = ::switchOffInRegistry,
            notify: suspend (LosslessProvider) -> Unit,
        ) {
            LosslessProvider.all.forEach { provider ->
                val owed = MutableStateFlow(false)
                scope.launch { lossesOf(provider).collect { if (switchOff(provider)) owed.value = true } }
                scope.launch {
                    provider.session.verified.collect { if (!it && !provider.session.expired.value) switchOff(provider) }
                }
                scope.launch {
                    while (true) {
                        provider.session.renewOrCheck()
                        delay(CHECK_EVERY_MS)
                    }
                }
                scope.launch {
                    combine(owed, inUse) { due, wanted -> due && wanted }.distinctUntilChanged().collect { due ->
                        if (!due) return@collect
                        owed.value = false
                        if (provider.session.expired.value) notify(provider)
                    }
                }
            }
        }
    }
}
