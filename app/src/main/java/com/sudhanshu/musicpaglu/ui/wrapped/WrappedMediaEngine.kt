package com.sudhanshu.musicpaglu.ui.wrapped

import android.content.Context
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import android.view.TextureView
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.Http
import com.sudhanshu.musicpaglu.data.VideoCanvases
import com.sudhanshu.musicpaglu.data.canvas.CanvasCache
import com.sudhanshu.musicpaglu.data.canvas.CanvasDownloads
import com.sudhanshu.musicpaglu.data.canvas.CanvasRepository
import com.sudhanshu.musicpaglu.data.innertube.InnerTubeXResolver
import com.sudhanshu.musicpaglu.data.model.CARD_ART_PX
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.data.model.durationMillis
import com.sudhanshu.musicpaglu.data.stats.ReplaySummary
import com.sudhanshu.musicpaglu.data.stats.StoredBucket
import com.sudhanshu.musicpaglu.data.stats.WrappedTelemetrySnapshot
import com.sudhanshu.musicpaglu.playback.ChunkedDataSource
import com.sudhanshu.musicpaglu.ui.player.MeshGradientBackground
import com.sudhanshu.musicpaglu.ui.player.MeshPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

private const val TAG = "DialWrappedMedia"
private const val VIDEO_CHUNK_BYTES = 1L * 1024L * 1024L
private const val AUDIO_CHUNK_BYTES = 512L * 1024L
private const val MAX_PRELOAD_VIDEOS = 5
private const val MAX_PRELOAD_AUDIO = 5
private const val HOOK_TARGET_MS = 35_000L

/** Resolved background media for a slide. */
sealed interface WrappedSlideBackdrop {
    /** Looping Spotify / Apple / Tidal / Community Canvas clip. */
    data class CanvasVideo(
        val url: String,
        val fallbackUrl: String? = null,
    ) : WrappedSlideBackdrop

    /** Looping silent YouTube Music Video stream (or downloaded offline video canvas). */
    data class MusicVideo(
        val url: String,
        val headers: Map<String, String> = emptyMap(),
        val isLocal: Boolean = false,
        val startMs: Long = 20_000L,
    ) : WrappedSlideBackdrop

    /** Fallback: animated artwork-sampled mesh gradient. */
    data object MeshOnly : WrappedSlideBackdrop
}

/** Pre-resolved audio stream ready for instant playback during Dial Wrapped. */
data class WrappedAudioTrack(
    val song: Song,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val isLocal: Boolean = false,
    /** Seek target near the track's chorus/hook so each slide drops straight into the energy. */
    val startMs: Long = 0L,
)

/** Everything preloaded before Dial Wrapped slide 1 begins playing. */
data class WrappedPreloadedDeck(
    val deck: WrappedDeck,
    /** Song videoId -> resolved looping video/canvas backdrop. */
    val backdropsBySongId: Map<String, WrappedSlideBackdrop>,
    /** Song videoId -> resolved audio stream ready for instant playback. */
    val audioBySongId: Map<String, WrappedAudioTrack>,
) {
    fun backdropFor(slide: WrappedSlide): WrappedSlideBackdrop =
        slide.soundtrackSong?.videoId?.let { backdropsBySongId[it] } ?: WrappedSlideBackdrop.MeshOnly

    fun audioFor(slide: WrappedSlide): WrappedAudioTrack? =
        slide.soundtrackSong?.videoId?.let { audioBySongId[it] }
}

data class WrappedPreloadProgress(
    val fraction: Float,
    val stageRes: Int,
)

/**
 * Concurrently preloads all Dial Wrapped assets BEFORE playback starts:
 * 1. Computes insights & slide deck
 * 2. Warms Coil cache for every album cover & artist portrait in the deck
 * 3. Resolves Canvas clips (preferring portrait 9:16) and Music Video streams
 * 4. Resolves soundtrack audio streams for instant slide transitions
 *
 * Uses strict per-item timeouts so a flaky source never stalls entry.
 */
object WrappedMediaPreloader {

    suspend fun prepare(
        context: Context,
        summary: ReplaySummary,
        periodBuckets: List<StoredBucket>,
        priorBuckets: List<StoredBucket>,
        telemetry: WrappedTelemetrySnapshot,
        includeVideoBackdrops: Boolean,
        onProgress: (WrappedPreloadProgress) -> Unit,
    ): WrappedPreloadedDeck = coroutineScope {
        onProgress(WrappedPreloadProgress(0.08f, R.string.wrapped_loading_stats))
        val deck = withContext(Dispatchers.Default) {
            WrappedInsightsBuilder.build(
                summary = summary,
                periodBuckets = periodBuckets,
                priorBuckets = priorBuckets,
                telemetry = telemetry,
            )
        }
        onProgress(WrappedPreloadProgress(0.20f, R.string.wrapped_loading_artwork))

        // 1. Preload every cover & artist portrait into Coil cache concurrently.
        val imageGate = Semaphore(6)
        val imageLoader = SingletonImageLoader.get(context)
        val imageUrls = deck.allImageUrls
        var loadedImages = 0
        imageUrls.map { rawUrl ->
            async(Dispatchers.IO) {
                imageGate.withPermit {
                    withTimeoutOrNull(2_400L) {
                        runCatching {
                            imageLoader.execute(
                                ImageRequest.Builder(context)
                                    .data(rawUrl.artworkAt(CARD_ART_PX))
                                    .build(),
                            )
                        }
                    }
                    loadedImages += 1
                    val pct = 0.20f + 0.25f * (loadedImages.toFloat() / imageUrls.size.coerceAtLeast(1))
                    onProgress(WrappedPreloadProgress(pct.coerceAtMost(0.45f), R.string.wrapped_loading_artwork))
                }
            }
        }.awaitAll()

        // 2. Concurrently resolve Canvas / Music Videos + Audio soundtrack streams.
        val targetSongs = deck.soundtrackSongs
        val videoCandidates = if (includeVideoBackdrops) targetSongs.take(MAX_PRELOAD_VIDEOS) else emptyList()
        val audioCandidates = targetSongs.take(MAX_PRELOAD_AUDIO)

        onProgress(WrappedPreloadProgress(0.48f, R.string.wrapped_loading_videos))

        val videoGate = Semaphore(2)
        val audioGate = Semaphore(3)

        val videoDeferreds = videoCandidates.mapIndexed { idx, song ->
            async(Dispatchers.IO) {
                videoGate.withPermit {
                    val resolved = resolveBackdropForSong(song, allowMusicVideoSearch = idx < 3)
                    song.videoId to resolved
                }
            }
        }

        val audioDeferreds = audioCandidates.map { song ->
            async(Dispatchers.IO) {
                audioGate.withPermit {
                    val resolved = resolveAudioForSong(song)
                    song.videoId to resolved
                }
            }
        }

        val backdrops = LinkedHashMap<String, WrappedSlideBackdrop>()
        videoDeferreds.awaitAll().forEach { (id, backdrop) ->
            if (backdrop != null) backdrops[id] = backdrop
        }
        onProgress(WrappedPreloadProgress(0.76f, R.string.wrapped_loading_music))

        val audioTracks = LinkedHashMap<String, WrappedAudioTrack>()
        audioDeferreds.awaitAll().forEach { (id, track) ->
            if (track != null) audioTracks[id] = track
        }
        onProgress(WrappedPreloadProgress(0.94f, R.string.wrapped_loading_finishing))

        WrappedPreloadedDeck(
            deck = deck,
            backdropsBySongId = backdrops,
            audioBySongId = audioTracks,
        )
    }

    private suspend fun resolveBackdropForSong(
        song: Song,
        allowMusicVideoSearch: Boolean,
    ): WrappedSlideBackdrop? {
        // Priority 1: Spotify / Apple / Tidal / Community Canvas (prefer portrait 9:16 for stories!)
        val canvas = CanvasRepository.cached(song) ?: withTimeoutOrNull(3_200L) {
            runCatching { CanvasRepository.canvasFor(song) }.getOrNull()
        }
        if (canvas != null && canvas.url.isNotBlank() && canvas.musicVideoId == null) {
            val bestUrl = canvas.portraitUrl?.takeIf { it.isNotBlank() } ?: canvas.url
            val fallback = canvas.fallbackUrl?.takeIf { it.isNotBlank() }
                ?: canvas.url.takeIf { it != bestUrl }
            return WrappedSlideBackdrop.CanvasVideo(url = bestUrl, fallbackUrl = fallback)
        }

        // Priority 2: Paired or discovered Music Video (offline download first, then InnerTubeX stream)
        val videoId = canvas?.musicVideoId
            ?: VideoCanvases.pictureFor(song.videoId)
            ?: if (allowMusicVideoSearch) {
                withTimeoutOrNull(2_600L) {
                    runCatching { VideoCanvases.findFor(song) }
                    VideoCanvases.pictureFor(song.videoId)
                }
            } else {
                null
            }
            ?: song.videoId.takeIf { song.isVideo }
            ?: return null

        // Offline downloaded canvas video?
        CanvasDownloads.storedVideo(videoId)?.let { (item, _) ->
            val localUri = item.localConfiguration?.uri?.toString()
            if (!localUri.isNullOrBlank()) {
                return WrappedSlideBackdrop.MusicVideo(url = localUri, isLocal = true, startMs = 20_000L)
            }
        }

        val stream = withTimeoutOrNull(3_200L) {
            runCatching { InnerTubeXResolver.extractVideo(videoId, maxHeight = 720) }.getOrNull()
        } ?: return null

        // Skip still-image cover uploads masquerading as 1:1 videos.
        if (stream.aspect in 0.01f..1.18f) return null

        val seekTarget = hookPositionMs(song).coerceAtMost(25_000L)
        return WrappedSlideBackdrop.MusicVideo(
            url = stream.url,
            headers = stream.headers,
            isLocal = false,
            startMs = seekTarget,
        )
    }

    private suspend fun resolveAudioForSong(song: Song): WrappedAudioTrack? {
        val startMs = hookPositionMs(song)
        song.localPath?.takeIf { it.isNotBlank() && File(it).exists() }?.let { path ->
            return WrappedAudioTrack(
                song = song,
                url = Uri.fromFile(File(path)).toString(),
                isLocal = true,
                startMs = startMs,
            )
        }
        song.localUri?.takeIf { it.isNotBlank() }?.let { uri ->
            return WrappedAudioTrack(
                song = song,
                url = uri,
                isLocal = true,
                startMs = startMs,
            )
        }
        if (song.videoId.isBlank()) return null
        val extracted = withTimeoutOrNull(3_400L) {
            runCatching {
                InnerTubeXResolver.extract(
                    videoId = song.videoId,
                    maxKbps = 128,
                )
            }.getOrNull()
        } ?: return null

        return WrappedAudioTrack(
            song = song,
            url = extracted.url,
            headers = extracted.headers,
            isLocal = false,
            startMs = startMs,
        )
    }

    private fun hookPositionMs(song: Song): Long {
        val duration = song.durationMillis()
        return when {
            duration <= 0L -> HOOK_TARGET_MS
            duration < 55_000L -> (duration * 0.20).toLong().coerceAtLeast(0L)
            else -> HOOK_TARGET_MS.coerceAtMost((duration * 0.35).toLong())
        }
    }
}

// ── Self-Contained Soundtrack Audio Controller ──────────────────────────────

/**
 * Dedicated Media3 ExoPlayer that plays pre-resolved soundtrack clips while
 * Dial Wrapped runs, fading cleanly between songs on slide changes, obeying
 * mute & hold-to-pause, and warming the first clip before Slide 1 starts.
 */
@OptIn(UnstableApi::class)
internal class WrappedAudioController(private val context: Context) {
    private val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            /* handleAudioFocus = */ false,
        )
        .build()
        .apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
        }

    private var currentSongId: String? = null
    private var released = false
    private var muted = false
    private var paused = false

    /** Pre-buffers [track] until `STATE_READY` (capped at [timeoutMs]) before Slide 1 appears. */
    suspend fun warmUp(track: WrappedAudioTrack?, timeoutMs: Long = 2_200L) {
        if (released || track == null) return
        val ready = CompletableDeferred<Unit>()
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY || state == Player.STATE_ENDED) ready.complete(Unit)
            }
            override fun onPlayerError(error: PlaybackException) {
                Log.w(TAG, "Audio warmUp error: ${error.errorCodeName}")
                ready.complete(Unit)
            }
        }
        withContext(Dispatchers.Main) {
            if (released) return@withContext
            player.addListener(listener)
            prepareTrackOnMain(track, playNow = false)
        }
        withTimeoutOrNull(timeoutMs) { ready.await() }
        withContext(Dispatchers.Main) {
            player.removeListener(listener)
        }
    }

    suspend fun playSlideTrack(track: WrappedAudioTrack?) {
        if (released) return
        if (track == null) {
            fadeVolumeTo(0f, 180)
            withContext(Dispatchers.Main) { if (!released) player.playWhenReady = false }
            currentSongId = null
            return
        }
        if (track.song.videoId == currentSongId) {
            withContext(Dispatchers.Main) {
                if (!released) {
                    player.playWhenReady = !paused
                    player.volume = if (muted) 0f else 1f
                }
            }
            return
        }
        // Smooth fade out old soundtrack, swap, fade in new soundtrack.
        if (currentSongId != null && !muted) {
            fadeVolumeTo(0f, 180)
        }
        withContext(Dispatchers.Main) {
            if (released) return@withContext
            prepareTrackOnMain(track, playNow = !paused)
        }
        if (!muted && !paused) {
            fadeVolumeTo(1f, 320)
        }
    }

    fun setPaused(isPaused: Boolean) {
        if (released) return
        paused = isPaused
        player.playWhenReady = !isPaused && currentSongId != null
    }

    fun setMuted(isMuted: Boolean) {
        if (released) return
        muted = isMuted
        player.volume = if (isMuted) 0f else 1f
    }

    fun release() {
        if (released) return
        released = true
        runCatching {
            player.stop()
            player.release()
        }
    }

    private fun prepareTrackOnMain(track: WrappedAudioTrack, playNow: Boolean) {
        currentSongId = track.song.videoId
        val source = if (track.isLocal) {
            ProgressiveMediaSource.Factory(DefaultDataSource.Factory(context))
                .createMediaSource(MediaItem.fromUri(track.url))
        } else {
            val upstream = OkHttpDataSource.Factory(Http.client)
                .setDefaultRequestProperties(track.headers)
            ProgressiveMediaSource.Factory(ChunkedDataSource.Factory(upstream, AUDIO_CHUNK_BYTES))
                .createMediaSource(MediaItem.fromUri(track.url))
        }
        player.volume = 0f
        player.setMediaSource(source, track.startMs.coerceAtLeast(0L))
        player.playWhenReady = playNow
        player.prepare()
    }

    private suspend fun fadeVolumeTo(target: Float, durationMs: Int) {
        val steps = 10
        val stepDelay = (durationMs / steps).toLong().coerceAtLeast(10L)
        val start = withContext(Dispatchers.Main) { if (released) 0f else player.volume }
        for (i in 1..steps) {
            if (released || !kotlinx.coroutines.currentCoroutineContext().isActive) return
            val frac = i / steps.toFloat()
            val v = start + (target - start) * frac
            withContext(Dispatchers.Main) {
                if (!released) player.volume = if (muted) 0f else v.coerceIn(0f, 1f)
            }
            delay(stepDelay)
        }
    }
}

// ── Full-Bleed Center-Cropped Canvas / Music Video Backdrop ─────────────────

/**
 * Renders the living backdrop behind a Dial Wrapped slide:
 * - Always draws the artwork-sampled [MeshGradientBackground] underneath so
 *   switching slides never flashes black.
 * - When [backdrop] is a [WrappedSlideBackdrop.CanvasVideo] or
 *   [WrappedSlideBackdrop.MusicVideo] and [reduceAnimation] is false, crossfades
 *   a silent, looping, center-cropped `TextureView` on top once its first frame
 *   lands, pausing in lockstep with [paused].
 */
@OptIn(UnstableApi::class)
@Composable
internal fun WrappedBackdropView(
    backdrop: WrappedSlideBackdrop,
    palette: MeshPalette,
    trackKey: Any?,
    paused: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val hasVideo = !reduceAnimation && backdrop !is WrappedSlideBackdrop.MeshOnly

    var firstFrameRendered by remember(backdrop) { mutableStateOf(false) }
    var videoWidth by remember(backdrop) { mutableFloatStateOf(0f) }
    var videoHeight by remember(backdrop) { mutableFloatStateOf(0f) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    val videoPlayer = remember {
        ExoPlayer.Builder(context, DefaultRenderersFactory(context).setEnableDecoderFallback(true))
            .build()
            .apply {
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                    .build()
            }
    }

    DisposableEffect(videoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrameRendered = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val w = videoSize.width * videoSize.pixelWidthHeightRatio
                val h = videoSize.height.toFloat()
                if (w > 0f && h > 0f) {
                    videoWidth = w
                    videoHeight = h
                    textureViewRef?.let { applyCenterCropMatrix(it, w, h) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w(TAG, "Backdrop video error (${error.errorCodeName})")
                firstFrameRendered = false
            }
        }
        videoPlayer.addListener(listener)
        onDispose {
            videoPlayer.removeListener(listener)
            videoPlayer.clearVideoTextureView(textureViewRef)
            videoPlayer.release()
        }
    }

    LaunchedEffect(backdrop, reduceAnimation) {
        firstFrameRendered = false
        if (!hasVideo) {
            videoPlayer.stop()
            videoPlayer.clearMediaItems()
            return@LaunchedEffect
        }
        runCatching {
            when (backdrop) {
                is WrappedSlideBackdrop.CanvasVideo -> {
                    val factory = DefaultMediaSourceFactory(
                        CanvasDownloads.dataSourceFactory(
                            CanvasCache.dataSourceFactory(OkHttpDataSource.Factory(Http.client)),
                        ),
                    )
                    videoPlayer.setMediaSource(factory.createMediaSource(MediaItem.fromUri(backdrop.url)))
                    videoPlayer.playWhenReady = !paused
                    videoPlayer.prepare()
                }
                is WrappedSlideBackdrop.MusicVideo -> {
                    val source = if (backdrop.isLocal) {
                        ProgressiveMediaSource.Factory(
                            CanvasDownloads.dataSourceFactory(OkHttpDataSource.Factory(Http.client)),
                        ).createMediaSource(MediaItem.fromUri(backdrop.url))
                    } else {
                        val upstream = OkHttpDataSource.Factory(Http.client)
                            .setDefaultRequestProperties(backdrop.headers)
                        ProgressiveMediaSource.Factory(ChunkedDataSource.Factory(upstream, VIDEO_CHUNK_BYTES))
                            .createMediaSource(MediaItem.fromUri(backdrop.url))
                    }
                    videoPlayer.setMediaSource(source, backdrop.startMs.coerceAtLeast(0L))
                    videoPlayer.playWhenReady = !paused
                    videoPlayer.prepare()
                }
                WrappedSlideBackdrop.MeshOnly -> Unit
            }
        }.onFailure {
            if (it is CancellationException) throw it
            firstFrameRendered = false
        }
    }

    LaunchedEffect(paused, hasVideo) {
        if (hasVideo) videoPlayer.playWhenReady = !paused
    }

    val videoAlpha by animateFloatAsState(
        targetValue = if (hasVideo && firstFrameRendered) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "wrappedVideoAlpha",
    )

    Box(modifier.fillMaxSize()) {
        MeshGradientBackground(
            palette = palette,
            trackKey = trackKey,
            animated = !reduceAnimation && !paused,
            modifier = Modifier.fillMaxSize(),
        )

        if (hasVideo) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        isOpaque = false
                        addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                            if (videoWidth > 0f && videoHeight > 0f) {
                                applyCenterCropMatrix(v as TextureView, videoWidth, videoHeight)
                            }
                        }
                        textureViewRef = this
                        videoPlayer.setVideoTextureView(this)
                    }
                },
                update = { view ->
                    if (videoWidth > 0f && videoHeight > 0f) {
                        applyCenterCropMatrix(view, videoWidth, videoHeight)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = videoAlpha },
            )
        }

        // Cinematic contrast scrim so bold typography & charts stay razor-sharp over any Canvas or MV.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = if (videoAlpha > 0.3f) 0.56f else 0.38f),
                        0.32f to Color.Black.copy(alpha = if (videoAlpha > 0.3f) 0.34f else 0.14f),
                        0.72f to Color.Black.copy(alpha = if (videoAlpha > 0.3f) 0.52f else 0.28f),
                        1.00f to Color.Black.copy(alpha = if (videoAlpha > 0.3f) 0.78f else 0.56f),
                    ),
                ),
        )
    }
}

private fun applyCenterCropMatrix(view: TextureView, videoW: Float, videoH: Float) {
    val viewW = view.width.toFloat()
    val viewH = view.height.toFloat()
    if (viewW <= 0f || viewH <= 0f || videoW <= 0f || videoH <= 0f) return
    val videoAspect = videoW / videoH
    val viewAspect = viewW / viewH
    val scaleX: Float
    val scaleY: Float
    if (videoAspect > viewAspect) {
        scaleX = videoAspect / viewAspect
        scaleY = 1f
    } else {
        scaleX = 1f
        scaleY = viewAspect / videoAspect
    }
    val matrix = Matrix()
    matrix.setScale(scaleX, scaleY, viewW * 0.5f, viewH * 0.5f)
    view.setTransform(matrix)
}
