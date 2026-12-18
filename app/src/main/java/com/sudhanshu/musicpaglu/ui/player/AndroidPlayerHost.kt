package com.sudhanshu.musicpaglu.ui.player

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.CanvasAudioFixes
import com.sudhanshu.musicpaglu.data.canvas.AnimatedArtKind
import com.sudhanshu.musicpaglu.data.canvas.CanvasArtwork
import com.sudhanshu.musicpaglu.data.canvas.kind
import com.sudhanshu.musicpaglu.data.canvas.CanvasDownloads
import com.sudhanshu.musicpaglu.data.canvas.CanvasRepository
import com.sudhanshu.musicpaglu.download.Downloads
import com.sudhanshu.musicpaglu.data.listentogether.ListenTogether
import com.sudhanshu.musicpaglu.data.lyrics.LyricLine
import com.sudhanshu.musicpaglu.data.lyrics.LyricsTranslation
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.appThemeDarkOf
import com.sudhanshu.musicpaglu.data.settings.LastPlayerScreen
import com.sudhanshu.musicpaglu.data.settings.VideoQuality
import com.sudhanshu.musicpaglu.playback.AudioOutputStatus
import com.sudhanshu.musicpaglu.playback.AudioRouting
import com.sudhanshu.musicpaglu.playback.audio.bitperfect.BitPerfectOutput
import com.sudhanshu.musicpaglu.playback.audio.bitperfect.DacVolume
import com.sudhanshu.musicpaglu.playback.cast.CastController
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.stateIn
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The phone's answers to [PlayerHost]: AppSettings, the Media3 Canvas decoder,
 * AudioRouting and the music stream's volume, the party, and the lyric
 * translation endpoint — each exactly what the player read directly before it
 * moved into the shared module.
 */
class AndroidPlayerHost(context: Context) : PlayerHost {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val main = Handler(Looper.getMainLooper())

    override val settings: PlayerSettingsSource = object : PlayerSettingsSource {
        override val animatedCanvas get() = AppSettings.animatedCanvas
        override val audioQualityCellular get() = AppSettings.audioQualityCellular
        override val audioQualityWifi get() = AppSettings.audioQualityWifi
        override val canvasOverCellular get() = AppSettings.canvasOverCellular
        override val fullBleedArtwork get() = AppSettings.fullBleedArtwork
        override val cropThumbnails get() = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.cropThumbnails
        override val hideSongStatus get() = AppSettings.hideSongStatus
        override val hidePlayerStatusBar get() = AppSettings.hidePlayerStatusBar
        override val showQueueHistory get() = AppSettings.showQueueHistory
        override val hideVolumeBar get() = AppSettings.hideVolumeBar
        override val compactCanvasControls
            get() = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.compactCanvasControls
        override val wavyProgressBar
            get() = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.wavyProgressBar
        override val glowProgressBar
            get() = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.glowProgressBar
        override val squiggleProgressBar
            get() = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.squiggleProgressBar
        override val lastPlayerScreen get() = AppSettings.lastPlayerScreen
        override val outputIcons
            get() = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.outputIcons
        override val playerTheme get() = AppSettings.playerTheme
        override val playerLayout get() = AppSettings.playerLayout
        override val materialYouScheme get() = AppSettings.materialYouScheme
        override val appThemeDark = AppSettings.themeMode
            .map { appThemeDarkOf(it) }
            .stateIn(scope, SharingStarted.Eagerly, appThemeDarkOf(AppSettings.themeMode.value))
        override val lyricsBlur get() = AppSettings.lyricsBlur
        override val lyricWordPop get() = AppSettings.lyricWordPop
        override val canvasCoverThumbnail get() = AppSettings.canvasCoverThumbnail
        override val uiFlip get() = AppSettings.uiFlip
        override val lyricsLine get() = AppSettings.lyricsLine
        override val canvasControls get() = AppSettings.canvasControls
        override val lyricsOffsetMs get() = AppSettings.lyricsOffsetMs
        override val lyricsSourceOrder get() = AppSettings.lyricsSourceOrder
        override val preferredLyricsSource get() = AppSettings.preferredLyricsSource
        override val meteredConnection get() = AppSettings.meteredConnection
        override val videoOff: StateFlow<Boolean> =
            combine(AppSettings.videoQualityMobile, AppSettings.meteredConnection) { mobile, metered ->
                VideoQuality.videoOff(mobile, metered)
            }
                .stateIn(scope, SharingStarted.Eagerly, AppSettings.videoOffNow)
        override val preferUsbDac get() = AppSettings.preferUsbDac
        override val prioritizeSpotifyCanvas get() = AppSettings.prioritizeSpotifyCanvas
        override val animatedArt get() = AppSettings.animatedArt
        override val reduceAnimation get() = AppSettings.reduceAnimation
        // The player's own style where one is chosen for it, else the app's.
        // The Material You layout is always the Solid style.
        override val reduceDynamicBlur = combine(
            AppSettings.liquidGlass,
            AppSettings.reduceDynamicBlur,
            AppSettings.playerStyle,
            AppSettings.playerLayout,
        ) { glass, reduce, style, layout ->
            layout == com.sudhanshu.musicpaglu.data.settings.PlayerLayout.MATERIAL_YOU ||
                playerReducesBlur(glass, reduce, style)
        }
            .stateIn(
                scope,
                SharingStarted.Eagerly,
                AppSettings.playerLayout.value == com.sudhanshu.musicpaglu.data.settings.PlayerLayout.MATERIAL_YOU ||
                    playerReducesBlur(
                        AppSettings.liquidGlass.value,
                        AppSettings.reduceDynamicBlur.value,
                        AppSettings.playerStyle.value,
                    ),
            )
        override val showNerdStats get() = AppSettings.showNerdStats
        override val showListenTogetherButton get() = AppSettings.showListenTogetherButton
        override val smartAnalysis get() = AppSettings.smartAnalysis
        override val automixDetail get() = AppSettings.automixDetail
        override val smartFadeEnabled get() = AppSettings.smartFadeEnabled
        override val smartMixInProgress get() = AppSettings.smartMixInProgress
        override val smartMixBlend get() = AppSettings.smartMixBlend
        override val smartMixView get() = AppSettings.smartMixView
        override val smartMixProgress get() = AppSettings.smartMixProgress
        override val smartTransitionWindow get() = AppSettings.smartTransitionWindow
        override val spotifyCanvasAutoHide get() = AppSettings.spotifyCanvasAutoHide
        override val syncedLyrics get() = AppSettings.syncedLyrics
        override val translationLanguage get() = AppSettings.translationLanguage
        override val versionAlignmentInProgress get() = AppSettings.versionAlignmentInProgress

        override fun setLastPlayerScreen(value: LastPlayerScreen) = AppSettings.setLastPlayerScreen(value)
        override fun setLyricsOffsetMs(value: Int) = AppSettings.setLyricsOffsetMs(value)
        override fun setLyricsOffsetSong(videoId: String?) = AppSettings.setLyricsOffsetSong(videoId)
        override fun setSmartFadeEnabled(value: Boolean) = AppSettings.setSmartFadeEnabled(value)
        override fun setOutputIcon(key: String, icon: String?) =
            com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.setOutputIcon(key, icon)
        override fun setLyricsSourceOrder(value: List<com.sudhanshu.musicpaglu.data.lyrics.LyricsSource>) = AppSettings.setLyricsSourceOrder(value)
    }

    // A track the listener set to its album's animated cover (from the ⋯
    // menu's fixes) asks for the album's clip instead of its own.
    //
    // A clip saved with the song's download answers first, online or not:
    // it is the one the listener had when they downloaded it, and it costs
    // nothing to show. A saved music video answers "no clip" without a lookup,
    // which is what lets its picture stand in — see [CanvasDownloads].
    //
    // Unless the saved one is of a kind ranked below one found now: a clip is
    // saved as the lookup answered at the time, and that answer can be a
    // lower kind (Spotify's Canvas, or the music video) when the source of
    // the kind ranked above it was down. Saved, it then stood for good in
    // front of the listener's first choice. Offline, or with nothing better
    // found, the saved one still plays.
    override fun cachedCanvas(song: Song): CanvasArtwork? {
        val lookedUp = if (CanvasAudioFixes.showsAlbumArt(song.videoId)) {
            CanvasRepository.cachedAlbum(song)
        } else {
            CanvasRepository.cached(song)
        }
        if (!CanvasDownloads.has(song.videoId)) return lookedUp
        val saved = CanvasDownloads.storedCanvas(song.videoId)
        return if (outranksSaved(lookedUp, saved)) lookedUp else saved
    }

    override suspend fun canvasFor(song: Song): CanvasArtwork? {
        val saved = CanvasDownloads.storedCanvas(song.videoId)
        val hasSaved = CanvasDownloads.has(song.videoId)
        if (hasSaved && rank(saved?.kind ?: AnimatedArtKind.MUSIC_VIDEO) == 0) return saved
        if (!hasSaved && song.videoId in Downloads.saved.value) CanvasDownloads.onDownloadedSongShown(song)
        val lookedUp = runCatching {
            if (CanvasAudioFixes.showsAlbumArt(song.videoId)) {
                CanvasRepository.albumCanvasFor(song) ?: CanvasRepository.canvasFor(song)
            } else {
                CanvasRepository.canvasFor(song)
            }
        }.getOrNull()
        if (!hasSaved) return lookedUp
        return if (outranksSaved(lookedUp, saved)) lookedUp else saved
    }

    /**
     * Whether [found] ranks above what is saved with the download: [saved],
     * or the music video when the saved Canvas is the video's picture.
     */
    private fun outranksSaved(found: CanvasArtwork?, saved: CanvasArtwork?): Boolean =
        found != null && rank(found.kind) < rank(saved?.kind ?: AnimatedArtKind.MUSIC_VIDEO)

    /** Where [kind] stands in Appearance settings' order of the kinds turned on, 0 first. */
    private fun rank(kind: AnimatedArtKind): Int {
        val prefs = AppSettings.animatedArt.value
        val on = prefs.order.filter { prefs.allows(it) }
        return on.indexOf(kind).takeIf { it >= 0 } ?: on.size
    }

    override fun hasDownloadedCanvas(videoId: String): Boolean = CanvasDownloads.has(videoId)

    override fun rememberedCanvasAspect(url: String): Float? = rememberedCanvasFrameAspect(url)

    override fun hasRememberedMusicVideoFrame(videoId: String): Boolean = musicVideoFrameHeld(videoId)

    @Composable
    override fun CanvasVideo(spec: CanvasVideoSpec, modifier: Modifier) = AndroidCanvasVideo(spec, modifier)

    override val musicVideoSupported: Boolean get() = true

    @Composable
    override fun MusicVideo(videoId: String, fit: Boolean, onRenderedChanged: (Boolean) -> Unit, modifier: Modifier) =
        AndroidMusicVideo(videoId, fit, onRenderedChanged, modifier)

    override val musicVideoAspect: StateFlow<Float> get() = MusicVideoEngine.aspect

    override val musicVideoQuality: StateFlow<MusicVideoQualityUi> get() = MusicVideoEngine.quality

    override fun setMusicVideoQuality(height: Int?) = MusicVideoEngine.setQuality(height)

    @Composable
    override fun rememberRemoteArtworkUrl(song: Song?): String? =
        com.sudhanshu.musicpaglu.ui.components.rememberRemoteArtworkUrl(song)

    // Lazy, all three: the player is not the first thing the process does, and
    // none of these objects should be woken for a launch that never opens it.
    override val volume: SystemVolume by lazy { CastAwareVolume(MusicStreamVolume(app), scope) }

    @Composable
    override fun rememberAudioOutputs(): List<AudioOutputDevice> {
        val outputs = rememberAndroidAudioOutputs()
        val cast by CastController.state.collectAsStateWithLifecycle()
        // While a receiver is the speaker no output of this phone is the one
        // playing, so none of them is lit; the Cast row is.
        return if (cast.casting) outputs.map { it.copy(isActive = false) } else outputs
    }

    @Composable
    override fun rememberOutputPicker(onOpen: () -> Unit): () -> Unit = rememberAndroidOutputPicker(onOpen)

    override fun selectAudioOutput(id: Int?) {
        // Picking an output of this phone is picking this phone: the receiver
        // is let go of, and the music carries on here if it was playing.
        if (CastController.state.value.casting) CastController.disconnect(resumeHere = true)
        AudioRouting.select(id)
    }

    override val outputFormat: StateFlow<OutputFormatUi> by lazy {
        combine(AudioOutputStatus.current, BitPerfectOutput.status) { status, bitPerfect ->
            status.toOutputFormat(bitPerfect)
        }.stateIn(
            scope,
            SharingStarted.Eagerly,
            AudioOutputStatus.current.value.toOutputFormat(BitPerfectOutput.status.value),
        )
    }

    override val audioOutputDelayMs: StateFlow<Long> by lazy {
        val bluetooth = AudioOutputStatus.current
            .map { it.routeKind == AudioRouting.Kind.BLUETOOTH }
            .stateIn(scope, SharingStarted.Eagerly, false)
        // Measured while on Bluetooth whether or not a music video is up: the
        // video's own sync was the only thing that sampled it, so with no
        // video the lyrics had only the fallback guess.
        scope.launch {
            while (true) {
                // Off Bluetooth there is nothing to measure: wait for it, not
                // with a wake every second.
                if (!bluetooth.value) bluetooth.first { it }
                kotlinx.coroutines.delay(OUTPUT_DELAY_SAMPLE_MS)
                if (bluetooth.value) com.sudhanshu.musicpaglu.playback.audio.OutputLatency.sample()
            }
        }
        combine(
            bluetooth,
            com.sudhanshu.musicpaglu.playback.audio.OutputLatency.reading,
            com.sudhanshu.musicpaglu.data.settings.AppSettings.bluetoothDelayMs,
            // The clock fallen behind the sound: the lyrics come that much sooner.
            com.sudhanshu.musicpaglu.playback.audio.HeardClock.lagMs,
        ) { onBluetooth, reading, manual, lag ->
            com.sudhanshu.musicpaglu.playback.audio.OutputLatency.heldBackMs(onBluetooth, reading, manual) - lag
        }.stateIn(scope, SharingStarted.Eagerly, 0L)
    }

    override val party: StateFlow<PartyUi> by lazy {
        ListenTogether.state
            .map { it.toPartyUi() }
            .stateIn(scope, SharingStarted.Eagerly, ListenTogether.state.value.toPartyUi())
    }

    override suspend fun translateLyrics(
        trackId: String,
        lines: List<LyricLine>,
        targetLanguageTag: String,
    ): LyricsTranslationResult =
        when (val result = LyricsTranslation.translate(trackId, lines, targetLanguageTag)) {
            is LyricsTranslation.Result.Translated -> LyricsTranslationResult.Translated(result.lines)
            is LyricsTranslation.Result.SameLanguage -> LyricsTranslationResult.SameLanguage(result.language)
            LyricsTranslation.Result.Unavailable -> LyricsTranslationResult.Unavailable
        }

    override suspend fun romanizeLyrics(
        trackId: String,
        lines: List<LyricLine>,
        targetLanguageTag: String,
    ): LyricsRomanizationResult =
        when (val result = LyricsTranslation.romanize(trackId, lines, targetLanguageTag)) {
            is LyricsTranslation.RomanizationResult.Romanized -> LyricsRomanizationResult.Romanized(result.lines)
            LyricsTranslation.RomanizationResult.AlreadyRomanized -> LyricsRomanizationResult.AlreadyRomanized
            LyricsTranslation.RomanizationResult.Unavailable -> LyricsRomanizationResult.Unavailable
        }

    override fun showMessage(message: String, tone: PlayerMessageTone) {
        val glyph = when (tone) {
            PlayerMessageTone.PLAIN -> com.sudhanshu.musicpaglu.ui.components.ToastGlyph.NONE
            PlayerMessageTone.FAILED -> com.sudhanshu.musicpaglu.ui.components.ToastGlyph.ERROR
            PlayerMessageTone.WARNING -> com.sudhanshu.musicpaglu.ui.components.ToastGlyph.WARNING
            PlayerMessageTone.INFO -> com.sudhanshu.musicpaglu.ui.components.ToastGlyph.INFO
        }
        main.post { com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(app, message, Toast.LENGTH_SHORT, glyph).show() }
    }

    override val castState: StateFlow<CastUi> by lazy {
        CastController.ensureStarted(app)
        CastController.state
            .map { CastUi(supported = it.supported, connectedName = it.connectedName, connecting = it.connecting) }
            .stateIn(scope, SharingStarted.Eagerly, CastUi())
    }

    @Composable
    override fun CastDialog(hazeState: HazeState, onDismiss: () -> Unit) =
        com.sudhanshu.musicpaglu.ui.components.CastDialog(hazeState = hazeState, onDismiss = onDismiss)

    @Composable
    override fun AudioPipelineDialog(hazeState: HazeState, isPlaying: Boolean, onDismiss: () -> Unit) =
        com.sudhanshu.musicpaglu.ui.components.AudioPipelineDialog(
            hazeState = hazeState,
            onDismiss = onDismiss,
            isPlaying = isPlaying,
        )

    // The phone is the platform that can turn picked lyrics into a picture: a
    // bitmap, a canvas, the gallery and the chooser are all Android's here. The
    // desktop has no answer to it, so it never sees the pick mode at all.
    override val lyricsShareAvailable: Boolean get() = true

    @Composable
    override fun LyricsShareSheet(
        hazeState: HazeState,
        request: LyricsShareRequest,
        onDismiss: () -> Unit,
    ) = AndroidLyricsShareSheet(hazeState = hazeState, request = request, onDismiss = onDismiss)
}

/**
 * The output's format line, and whether the track is reaching the DAC
 * bit-perfect. On the exclusive output the format is the one written to
 * the DAC, not the ordinary AudioTrack's, which is idle meanwhile.
 */
private fun AudioOutputStatus.Snapshot.toOutputFormat(bitPerfect: BitPerfectOutput.Status): OutputFormatUi {
    val encoding = if (bitPerfect.active) "${bitPerfect.outputBits}-bit PCM" else AudioOutputStatus.encodingLabel(this)
    val rate = (if (bitPerfect.active) bitPerfect.sampleRateHz else actualSampleRateHz)?.takeIf { it > 0 }
    val format = if (rate == null) {
        encoding
    } else {
        "$encoding · ${"%.1f".format(Locale.ROOT, rate / 1000f).removeSuffix(".0")} kHz"
    }
    val dacLimited = bitPerfect.active && bitPerfect.dacLimited
    return OutputFormatUi(
        summary = if (dacLimited) "$format · DAC max" else format,
        bitPerfect = bitPerfect.active && bitPerfect.exact,
        dacLimited = dacLimited,
    )
}

private fun ListenTogether.State.toPartyUi() = PartyUi(
    inParty = inParty,
    controlsLocked = controlsLocked,
    members = members,
    you = you,
    code = code,
)

/**
 * The volume bar's level: the receiver's while the music is on one, the DAC's
 * own while direct USB output drives it, the music stream's otherwise. The two are different numbers on different devices, and
 * the bar must never show one while moving the other.
 */
private class CastAwareVolume(
    private val system: SystemVolume,
    scope: CoroutineScope,
) : SystemVolume {
    override val level: StateFlow<Float> = combine(
        system.level,
        CastController.volume,
        CastController.state.map { it.casting },
        DacVolume.level,
    ) { phone, receiver, casting, dac ->
        when {
            casting -> receiver
            // Direct USB: the music stream no longer reaches the DAC, so its
            // own hardware volume is the only one that means anything.
            dac != null -> dac
            else -> phone
        }
    }
        .stateIn(scope, SharingStarted.Eagerly, system.level.value)

    override fun set(level: Float) {
        when {
            CastController.state.value.casting -> CastController.setVolume(level)
            DacVolume.level.value != null -> DacVolume.set(level)
            else -> system.set(level)
        }
    }

    override fun refresh() = system.refresh()
}

/**
 * The music stream's volume. Hardware keys and the system panel change it
 * behind the app's back, so Settings is watched and the level follows.
 */
private class MusicStreamVolume(private val context: Context) : SystemVolume {
    private val manager = context.getSystemService(AudioManager::class.java)
    private val _level = MutableStateFlow(read())
    override val level: StateFlow<Float> = _level.asStateFlow()

    init {
        context.contentResolver.registerContentObserver(
            Settings.System.CONTENT_URI,
            true,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) = refresh()
            },
        )
    }

    private fun max(): Int = manager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15

    private fun read(): Float =
        (manager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0).toFloat() / max()

    override fun set(level: Float) {
        manager?.setStreamVolume(AudioManager.STREAM_MUSIC, (level * max()).roundToInt(), 0)
    }

    override fun refresh() {
        _level.value = read()
    }
}

/** Whether the player draws solid fills rather than blur, with the app's style and the player's own. */
private fun playerReducesBlur(
    liquidGlass: Boolean,
    reduceDynamicBlur: Boolean,
    style: com.sudhanshu.musicpaglu.data.settings.PlayerStyle,
): Boolean = style.resolve(
    com.sudhanshu.musicpaglu.data.settings.AppStyle.of(liquidGlass, reduceDynamicBlur),
    com.sudhanshu.musicpaglu.ui.components.isGlassSupported(),
) == com.sudhanshu.musicpaglu.data.settings.AppStyle.SOLID

/** How often the Bluetooth output delay is sampled while it is the output. */
private const val OUTPUT_DELAY_SAMPLE_MS = 1_000L
