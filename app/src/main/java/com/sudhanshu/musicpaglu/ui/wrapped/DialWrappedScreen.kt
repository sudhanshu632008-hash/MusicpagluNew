package com.sudhanshu.musicpaglu.ui.wrapped

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.model.ROW_ART_PX
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.spotify.LocalPlaylistStore
import com.sudhanshu.musicpaglu.data.stats.ListeningStats
import com.sudhanshu.musicpaglu.data.stats.ReplaySummary
import com.sudhanshu.musicpaglu.data.stats.WrappedTelemetryStore
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.player.MeshPalette
import com.sudhanshu.musicpaglu.ui.player.rememberArtworkColors
import com.sudhanshu.musicpaglu.ui.replay.localizedLabel
import com.sudhanshu.musicpaglu.ui.theme.AccentRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full-screen **Dial Wrapped** experience.
 *
 * 1. **Preload phase**: Shows an animated vinyl/soundwave loading stage while
 *    computing the full 10–12 slide narrative, warming Coil artwork caches,
 *    resolving Canvas & Music Video backdrops, and buffering the opening
 *    soundtrack audio BEFORE Slide 1 starts playing.
 * 2. **Story playback phase**: Plays pre-buffered soundtrack clips synced with
 *    looping Canvas/Music Video backdrops, kinetic graphics, album covers, and
 *    artist portraits — with tap-to-step, swipe, hold-to-pause, mute/unmute,
 *    9:16 & 1:1 Bento card export, and one-tap Top 50 playlist creation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialWrappedScreen(
    summary: ReplaySummary,
    holder: String,
    onClose: () -> Unit,
    /** Called once when the Top 50 playlist is created, so the host can show a toast or refresh Library. */
    onPlaylistCreated: (String) -> Unit = {},
    /** Externally pauses timers/video/audio (e.g. while an external dialog is up). */
    paused: Boolean = false,
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    val audioController = remember { WrappedAudioController(context.applicationContext) }
    DisposableEffect(audioController) {
        onDispose { audioController.release() }
    }

    var preloadProgress by remember { mutableStateOf(WrappedPreloadProgress(0.05f, R.string.wrapped_loading_stats)) }
    var preloaded by remember(summary) { mutableStateOf<WrappedPreloadedDeck?>(null) }

    // Preload all slides, artwork, Canvas/MV backdrops, and opening audio before starting Slide 1!
    LaunchedEffect(summary, reduceAnimation) {
        preloaded = null
        val (periodBuckets, priorBuckets) = withContext(Dispatchers.IO) {
            ListeningStats.bucketsForWrapped(summary.period)
        }
        val telemetry = withContext(Dispatchers.IO) {
            WrappedTelemetryStore.snapshot(summary.period)
        }
        val ready = WrappedMediaPreloader.prepare(
            context = context.applicationContext,
            summary = summary,
            periodBuckets = periodBuckets,
            priorBuckets = priorBuckets,
            telemetry = telemetry,
            includeVideoBackdrops = !reduceAnimation,
            onProgress = { preloadProgress = it },
        )
        // Warm the first slide's soundtrack into Media3 before lifting the curtain.
        val firstTrack = ready.deck.slides.firstOrNull()?.let { ready.audioFor(it) }
        audioController.warmUp(firstTrack)
        preloadProgress = WrappedPreloadProgress(1f, R.string.wrapped_loading_finishing)
        preloaded = ready
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = preloaded,
            transitionSpec = { fadeIn(tween(340)) togetherWith fadeOut(tween(240)) },
            label = "wrappedPreloadStage",
        ) { readyDeck ->
            if (readyDeck == null) {
                WrappedPreloadCurtain(
                    summary = summary,
                    progress = preloadProgress,
                    reduceAnimation = reduceAnimation,
                    onCancel = onClose,
                )
            } else {
                WrappedStoryPlayer(
                    preloaded = readyDeck,
                    holder = holder,
                    audioController = audioController,
                    reduceAnimation = reduceAnimation,
                    externallyPaused = paused,
                    onClose = onClose,
                    onPlaylistCreated = { title ->
                        haptics.play(Haptic.ToggleOn)
                        onPlaylistCreated(title)
                    },
                )
            }
        }
    }
}

// ── Phase 1: Animated Preloading Curtain ────────────────────────────────────

@Composable
private fun WrappedPreloadCurtain(
    summary: ReplaySummary,
    progress: WrappedPreloadProgress,
    reduceAnimation: Boolean,
    onCancel: () -> Unit,
) {
    val leadArt = summary.songs.firstOrNull()?.song?.thumbnailUrl
    val palette = rememberArtworkColors(leadArt)
    val accent = remember(palette) { deriveWrappedAccent(palette) }
    val smoothProgress by animateFloatAsState(
        targetValue = progress.fraction.coerceIn(0.04f, 1f),
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "wrappedLoadBar",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.24f),
                        Color(0xFF0E0E12),
                        Color.Black,
                    ),
                ),
            ),
    ) {
        WrappedKineticRings(accent = accent, reduceAnimation = reduceAnimation)

        // Close button in top-right so user can always cancel loading
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WrappedVinylSpotlight(
                artworkUrl = leadArt,
                title = stringResource(R.string.dial_wrapped_mark),
                accent = accent,
                size = 132.dp,
                spinning = true,
                reduceAnimation = reduceAnimation,
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.dial_wrapped_mark),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.W900,
                color = Color.White,
            )
            Spacer(Modifier.height(8.dp))
            AnimatedContent(
                targetState = progress.stageRes,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "wrappedStageText",
            ) { res ->
                Text(
                    text = stringResource(res),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.16f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(smoothProgress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(accent, Color.White))),
                )
            }
        }
    }
}

// ── Phase 2: Interactive 9:16 Dial Wrapped Story Player ───────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WrappedStoryPlayer(
    preloaded: WrappedPreloadedDeck,
    holder: String,
    audioController: WrappedAudioController,
    reduceAnimation: Boolean,
    externallyPaused: Boolean,
    onClose: () -> Unit,
    onPlaylistCreated: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val deck = preloaded.deck
    val slides = deck.slides
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })
    val currentIndex by remember { derivedStateOf { pagerState.settledPage } }

    var held by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var playlistSaved by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    val effectivePaused = held || externallyPaused || showShareSheet

    fun goTo(target: Int, animate: Boolean) {
        val next = target.coerceIn(0, slides.lastIndex)
        scope.launch {
            progress.snapTo(0f)
            if (animate) pagerState.animateScrollToPage(next) else pagerState.scrollToPage(next)
        }
    }

    fun step(forward: Boolean) {
        val page = pagerState.settledPage
        if (forward && page == slides.lastIndex) {
            onClose()
            return
        }
        haptics.play(Haptic.Tick)
        goTo(page + if (forward) 1 else -1, animate = false)
    }

    // Sync soundtrack audio playback with current slide, mute, and pause state.
    LaunchedEffect(currentIndex, preloaded) {
        val slide = slides.getOrNull(currentIndex)
        audioController.playSlideTrack(slide?.let { preloaded.audioFor(it) })
    }
    LaunchedEffect(effectivePaused) { audioController.setPaused(effectivePaused) }
    LaunchedEffect(muted) { audioController.setMuted(muted) }

    // Story slide auto-advance timer (pauses cleanly while holding or sharing; holds on Finale).
    LaunchedEffect(currentIndex) { progress.snapTo(0f) }
    LaunchedEffect(currentIndex, effectivePaused) {
        if (effectivePaused) return@LaunchedEffect
        val slide = slides.getOrNull(currentIndex) ?: return@LaunchedEffect
        val remaining = ((1f - progress.value) * slide.durationMs).toInt().coerceAtLeast(0)
        progress.animateTo(1f, tween(remaining, easing = LinearEasing))
        if (currentIndex < slides.lastIndex) {
            goTo(currentIndex + 1, animate = true)
        }
    }

    val currentSlide = slides.getOrElse(currentIndex) { slides.first() }
    val currentBackdrop = preloaded.backdropFor(currentSlide)
    val basePalette = rememberArtworkColors(currentSlide.backdropArtworkUrl)
    val palette = remember(basePalette, currentSlide.meshHueShift) {
        basePalette.rotatedHue(currentSlide.meshHueShift)
    }
    val accent = remember(palette) { deriveWrappedAccent(palette) }

    WrappedStoryFrame {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF121216))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            held = true
                            tryAwaitRelease()
                            held = false
                        },
                        onLongPress = {},
                        onTap = { offset -> step(offset.x >= size.width * 0.30f) },
                    )
                },
        ) {
            // Full-bleed Canvas / Music Video / Animated Mesh backdrop
            WrappedBackdropView(
                backdrop = currentBackdrop,
                palette = palette,
                trackKey = "${currentSlide.type.name}-${currentSlide.backdropArtworkUrl}",
                paused = effectivePaused,
                reduceAnimation = reduceAnimation,
            )

            // Interactive swipe pager for the 12 slides
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { index ->
                val slide = slides[index]
                WrappedSlideContent(
                    slide = slide,
                    deck = deck,
                    holder = holder,
                    accent = accent,
                    active = index == currentIndex,
                    audioPlaying = !effectivePaused && !muted,
                    reduceAnimation = reduceAnimation,
                    playlistSaved = playlistSaved,
                    onShareBento = {
                        haptics.play(Haptic.Tap)
                        showShareSheet = true
                    },
                    onCreateTop50Playlist = {
                        if (!playlistSaved && deck.top50Songs.isNotEmpty()) {
                            val title = context.getString(
                                R.string.wrapped_top50_playlist_title,
                                deck.summary.localizedLabel(context),
                            )
                            LocalPlaylistStore.savePlaylist(title, deck.top50Songs)
                            playlistSaved = true
                            onPlaylistCreated(title)
                        }
                    },
                )
            }

            // Top Chrome: segmented progress bar + DIAL WRAPPED label + Mute + Close
            WrappedTopChrome(
                periodLabel = deck.summary.localizedLabel(context),
                count = slides.size,
                current = currentIndex,
                progress = progress.value,
                muted = muted,
                onToggleMute = {
                    haptics.play(Haptic.Select)
                    muted = !muted
                },
                onClose = onClose,
            )

            // Bottom soundtrack ticker showing which song is scoring the current slide
            currentSlide.soundtrackSong?.let { song ->
                WrappedSoundtrackTicker(
                    song = song,
                    playing = !effectivePaused && !muted && preloaded.audioFor(currentSlide) != null,
                    accent = accent,
                    reduceAnimation = reduceAnimation,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                )
            }
        }
    }

    if (showShareSheet) {
        ModalBottomSheet(
            onDismissRequest = { showShareSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            WrappedShareSheet(
                deck = deck,
                holder = holder,
                onDismiss = { showShareSheet = false },
            )
        }
    }
}

@Composable
private fun WrappedStoryFrame(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val ratio = 9f / 16f
        val fitsByWidth = maxWidth / maxHeight < ratio
        Box(
            Modifier
                .then(if (fitsByWidth) Modifier.fillMaxWidth() else Modifier.fillMaxHeight())
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(if (fitsByWidth) 0.dp else 22.dp)),
        ) {
            content()
        }
    }
}

@Composable
private fun WrappedTopChrome(
    periodLabel: String,
    count: Int,
    current: Int,
    progress: Float,
    muted: Boolean,
    onToggleMute: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (i in 0 until count) {
                val fill = when {
                    i < current -> 1f
                    i == current -> progress.coerceIn(0f, 1f)
                    else -> 0f
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.28f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fill)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dial_wrapped_mark),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.W900,
                    color = Color.White,
                )
                Text(
                    text = periodLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(onClick = onToggleMute),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun WrappedSoundtrackTicker(
    song: Song,
    playing: Boolean,
    accent: Color,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.44f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
            .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (song.thumbnailUrl != null) {
            AsyncImage(
                model = song.thumbnailUrl.artworkAt(ROW_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(24.dp).clip(CircleShape),
            )
        }
        WrappedSoundWaveBars(
            playing = playing,
            accent = accent,
            reduceAnimation = reduceAnimation,
            barCount = 3,
        )
        Text(
            text = "${song.title} · ${song.artist}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.W700,
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun deriveWrappedAccent(palette: MeshPalette): Color {
    val raw = palette.art.firstOrNull() ?: palette.colors.firstOrNull() ?: return AccentRed
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(raw.toArgb(), hsl)
    if (hsl[1] < 0.14f) return AccentRed
    hsl[1] = hsl[1].coerceIn(0.62f, 0.90f)
    hsl[2] = hsl[2].coerceIn(0.58f, 0.72f)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun MeshPalette.rotatedHue(degrees: Float): MeshPalette {
    if (degrees == 0f) return this
    fun shift(list: List<Color>) = list.map { color ->
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color.toArgb(), hsl)
        hsl[0] = (hsl[0] + degrees) % 360f
        Color(ColorUtils.HSLToColor(hsl))
    }
    return MeshPalette(colors = shift(colors), art = shift(art))
}
