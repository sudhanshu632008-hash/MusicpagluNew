package com.sudhanshu.musicpaglu.ui.replay

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.model.CARD_ART_PX
import com.sudhanshu.musicpaglu.data.model.ROW_ART_PX
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.stats.RankedEntry
import com.sudhanshu.musicpaglu.data.stats.RankedSong
import com.sudhanshu.musicpaglu.data.stats.ReplayPeriod
import com.sudhanshu.musicpaglu.data.stats.ReplaySummary
import com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import com.sudhanshu.musicpaglu.ui.player.MeshGradientBackground
import com.sudhanshu.musicpaglu.ui.player.MeshPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Full-list drill-down sub-pages inside [StatsScreen].
 *
 * Opening one slides smoothly in over the Stats overview, and a system back
 * swipe live-tracks the finger via [SeekableTransitionState] +
 * [PredictiveBackHandler].
 */
private enum class StatsSubPage {
    ARTISTS,
    ALBUMS,
    SONGS,
    GENRES,
}

/**
 * The redesigned, lively Stats page: artwork-tinted spotlight banner, rolling
 * 7-day filter & interactive pulse chart, artist portrait podium, vinyl-peek
 * album showcase, animated song share bars, interactive 24-hour rhythm chart,
 * genre spectrum, Replay credit cards, and live predictive-back chart
 * drill-downs.
 *
 * Reads the exact same [ReplayState] as [ReplayScreen] so the two always agree,
 * and respects [AppSettings.reduceAnimation].
 */
@Composable
fun StatsScreen(
    state: ReplayState,
    onPeriodChange: (ReplayPeriod) -> Unit,
    /** Dial Wrapped, the story of the period picked (it replaces Replay). */
    onOpenWrapped: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onPlaySong: (Song) -> Unit = {},
    onOpenArtist: (String?, String) -> Unit = { _, _ -> },
    onOpenAlbum: (String?, String, String?, String?) -> Unit = { _, _, _, _ -> },
) {
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val summary = state.summary
    val leadArtwork = remember(summary) {
        summary?.songs?.firstOrNull()?.song?.thumbnailUrl
            ?: summary?.albums?.firstOrNull()?.artworkUrl
            ?: summary?.artists?.firstOrNull()?.artworkUrl
    }
    // The app's accent, as the bar and the mini player wear it: the playing
    // song's colour (or the one picked when Dynamic Color is off), gliding with
    // the app's palette change. Moved only as far as text on the page needs.
    val accent = readableOn(com.sudhanshu.musicpaglu.ui.components.pageAccent(), MaterialTheme.colorScheme.background)
    val second = if (com.sudhanshu.musicpaglu.ui.components.googleTheme()) {
        MaterialTheme.colorScheme.secondary
    } else {
        com.sudhanshu.musicpaglu.ui.components.ambientCompanion(accent)
    }
    val palette = remember(accent, second) { statsMeshPalette(accent, second) }

    // In-screen drill-down sub-page with live finger-tracking predictive back.
    var activeSubPage by rememberSaveable { mutableStateOf<StatsSubPage?>(null) }
    val subPageTransitionState = remember { SeekableTransitionState<StatsSubPage?>(activeSubPage) }
    LaunchedEffect(activeSubPage) {
        if (subPageTransitionState.targetState != activeSubPage ||
            subPageTransitionState.currentState != activeSubPage
        ) {
            if (reduceAnimation) {
                subPageTransitionState.snapTo(activeSubPage)
            } else {
                subPageTransitionState.animateTo(activeSubPage)
            }
        }
    }

    if (reduceAnimation) {
        BackHandler(enabled = activeSubPage != null) { activeSubPage = null }
    } else {
        PredictiveBackHandler(enabled = activeSubPage != null) { events ->
            val leaving = activeSubPage
            var committed = false
            try {
                events.collect { event ->
                    subPageTransitionState.seekTo(event.progress.coerceIn(0f, 1f), null)
                }
                committed = true
                activeSubPage = null
            } catch (cancelled: CancellationException) {
                if (committed) throw cancelled
                withContext(NonCancellable) {
                    val from = subPageTransitionState.fraction
                    if (from > 0f) {
                        val durationNanos = (from * SUBPAGE_SLIDE_MS * 1_000_000L).toLong().coerceAtLeast(1L)
                        val start = withFrameNanos { it }
                        while (true) {
                            val elapsed = withFrameNanos { it } - start
                            val t = (elapsed.toFloat() / durationNanos).coerceIn(0f, 1f)
                            subPageTransitionState.seekTo(from * (1f - FastOutSlowInEasing.transform(t)))
                            if (t >= 1f) break
                        }
                    }
                    subPageTransitionState.snapTo(leaving)
                }
                throw cancelled
            }
        }
    }

    val subPageTransition = rememberTransition(subPageTransitionState, label = "statsSubPage")

    Box(modifier.fillMaxSize()) {
        // Subtle ambient top wash colored by the user's #1 artwork
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = if (dark) 0.22f else 0.14f),
                            accent.copy(alpha = if (dark) 0.06f else 0.03f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        subPageTransition.AnimatedContent(
            transitionSpec = {
                val forward = targetState != null && initialState == null
                val slide = tween<IntOffset>(
                    durationMillis = if (reduceAnimation) 0 else SUBPAGE_SLIDE_MS,
                    easing = FastOutSlowInEasing,
                )
                val fade = tween<Float>(durationMillis = if (reduceAnimation) 0 else SUBPAGE_SLIDE_MS)
                if (forward) {
                    (slideInHorizontally(slide) { it } + fadeIn(fade)) togetherWith
                        (slideOutHorizontally(slide) { -(it / 3) } + scaleOut(fade, targetScale = 0.95f) + fadeOut(fade))
                } else {
                    (slideInHorizontally(slide) { -(it / 3) } + scaleIn(fade, initialScale = 0.95f) + fadeIn(fade)) togetherWith
                        (slideOutHorizontally(slide) { it } + fadeOut(fade))
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) { subPage ->
            if (subPage == null) {
                StatsOverviewBody(
                    state = state,
                    palette = palette,
                    leadArtwork = leadArtwork,
                    accent = accent,
                    dark = dark,
                    reduceAnimation = reduceAnimation,
                    contentPadding = contentPadding,
                    listState = listState,
                    onPeriodChange = onPeriodChange,
                    onOpenWrapped = onOpenWrapped,
                    onPlaySong = onPlaySong,
                    onOpenArtist = onOpenArtist,
                    onOpenAlbum = onOpenAlbum,
                    onOpenSubPage = { activeSubPage = it },
                )
            } else if (summary != null) {
                StatsSubPageScreen(
                    subPage = subPage,
                    summary = summary,
                    accent = accent,
                    dark = dark,
                    reduceAnimation = reduceAnimation,
                    contentPadding = contentPadding,
                    onBack = { activeSubPage = null },
                    onPlaySong = onPlaySong,
                    onOpenArtist = onOpenArtist,
                    onOpenAlbum = onOpenAlbum,
                )
            }
        }
    }
}

// ── Main Overview Scroll ────────────────────────────────────────────────────

@Composable
private fun StatsOverviewBody(
    state: ReplayState,
    palette: MeshPalette,
    leadArtwork: String?,
    accent: Color,
    dark: Boolean,
    reduceAnimation: Boolean,
    contentPadding: PaddingValues,
    listState: LazyListState,
    onPeriodChange: (ReplayPeriod) -> Unit,
    onOpenWrapped: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onOpenArtist: (String?, String) -> Unit,
    onOpenAlbum: (String?, String, String?, String?) -> Unit,
    onOpenSubPage: (StatsSubPage) -> Unit,
) {
    val summary = state.summary
    val title = stringResource(R.string.stats_your_stats)
    // Out here, not in the heading's row: the row leaves composition once it
    // scrolls off, and the docked name must stay in the bar after that.
    val titleDocking = com.sudhanshu.musicpaglu.ui.screens.pageTitleDocking(com.sudhanshu.musicpaglu.ui.screens.StatsTitleDock, listState, title)
    val periods = ReplayPeriod.entries
    val periodLabels = listOf(
        stringResource(R.string.stats_period_week),
        stringResource(R.string.stats_period_month),
        stringResource(R.string.stats_period_year),
        stringResource(R.string.stats_period_all),
    )

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        // "Your Stats", large, docking into the top bar beside the back button
        // as the page scrolls (as a Settings page's name and Explore's do).
        item("stats-title") {
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .padding(start = PAGE_GUTTER + 4.dp, end = PAGE_GUTTER + 4.dp, top = 8.dp, bottom = 10.dp)
                    .then(titleDocking),
            )
        }
        // Week / Month / Year / All: the app's own selector, four short words
        // that fit a phone without scrolling or cutting a label short.
        item("period-picker") {
            com.sudhanshu.musicpaglu.ui.screens.SegmentedControl(
                options = periodLabels,
                selectedIndex = periods.indexOf(state.period),
                onSelect = { onPeriodChange(periods[it]) },
                glass = true,
                modifier = Modifier.padding(start = PAGE_GUTTER + 4.dp, end = PAGE_GUTTER + 4.dp, bottom = 14.dp),
            )
        }

        // Smooth directional cross-transition when switching between periods
        item("period-body") {
            AnimatedContent(
                targetState = Triple(state.period, state.loading, summary),
                contentKey = { (period, loading, sum) -> "${period.name}-$loading-${sum?.isEmpty}" },
                transitionSpec = {
                    if (reduceAnimation) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val dir = if (targetState.first.ordinal >= initialState.first.ordinal) 1 else -1
                        (
                            fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { (it / 8) * dir } +
                                scaleIn(tween(260, easing = FastOutSlowInEasing), initialScale = 0.97f)
                            ) togetherWith (
                            fadeOut(tween(150)) +
                                slideOutHorizontally(tween(180)) { -(it / 10) * dir }
                            )
                    }
                },
                label = "statsPeriodContent",
            ) { (period, loading, activeSummary) ->
                when {
                    loading && activeSummary == null -> {
                        Box(Modifier.fillMaxWidth().padding(72.dp), Alignment.Center) {
                            CircularProgressIndicator(color = accent)
                        }
                    }
                    activeSummary == null || activeSummary.isEmpty -> {
                        EmptyReplay(period, dark)
                    }
                    else -> {
                        StatsPopulatedSections(
                            summary = activeSummary,
                            palette = palette,
                            leadArtwork = leadArtwork,
                            accent = accent,
                            dark = dark,
                            reduceAnimation = reduceAnimation,
                            onOpenWrapped = onOpenWrapped,
                            onPlaySong = onPlaySong,
                            onOpenArtist = onOpenArtist,
                            onOpenAlbum = onOpenAlbum,
                            onOpenSubPage = onOpenSubPage,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsPopulatedSections(
    summary: ReplaySummary,
    palette: MeshPalette,
    leadArtwork: String?,
    accent: Color,
    dark: Boolean,
    reduceAnimation: Boolean,
    onOpenWrapped: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onOpenArtist: (String?, String) -> Unit,
    onOpenAlbum: (String?, String, String?, String?) -> Unit,
    onOpenSubPage: (StatsSubPage) -> Unit,
) {
    val context = LocalContext.current
    val sectionKey = "${summary.period.name}-${summary.totalMs}"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // 1. Living Hero Spotlight Card with artwork mesh + floating mosaic
        StaggeredReveal(key = sectionKey, index = 0, reduceAnimation = reduceAnimation) {
            HeroSpotlightCard(
                summary = summary,
                palette = palette,
                leadArtwork = leadArtwork,
                accent = accent,
                reduceAnimation = reduceAnimation,
                onOpenWrapped = onOpenWrapped,
                modifier = Modifier.padding(horizontal = PAGE_GUTTER + 4.dp),
            )
        }

        // 2. Interactive 7-Day Activity Pulse Graphic
        if (summary.last7Days.any { it.ms > 0L }) {
            StaggeredReveal(key = sectionKey, index = 1, reduceAnimation = reduceAnimation) {
                WeeklyPulseChart(
                    days = summary.last7Days,
                    accent = accent,
                    dark = dark,
                    reduceAnimation = reduceAnimation,
                    modifier = Modifier.padding(horizontal = PAGE_GUTTER + 4.dp),
                )
            }
        }

        // 3. Top Artists — Circular Portraits & Podium Carousel
        if (summary.artists.isNotEmpty()) {
            StaggeredReveal(key = sectionKey, index = 2, reduceAnimation = reduceAnimation) {
                TopArtistsCarousel(
                    artists = summary.artists.take(10),
                    totalCount = summary.artists.size,
                    accent = accent,
                    dark = dark,
                    onOpenArtist = onOpenArtist,
                    onSeeAll = { onOpenSubPage(StatsSubPage.ARTISTS) },
                )
            }
        }

        // 4. Top Albums — Vinyl-Peek Album Art Showcase
        if (summary.albums.isNotEmpty()) {
            StaggeredReveal(key = sectionKey, index = 3, reduceAnimation = reduceAnimation) {
                TopAlbumsCarousel(
                    albums = summary.albums.take(10),
                    totalCount = summary.albums.size,
                    accent = accent,
                    dark = dark,
                    reduceAnimation = reduceAnimation,
                    onOpenAlbum = onOpenAlbum,
                    onSeeAll = { onOpenSubPage(StatsSubPage.ALBUMS) },
                )
            }
        }

        // 5. Top Songs — Album Art + Animated Listening Share Bars
        if (summary.songs.isNotEmpty()) {
            StaggeredReveal(key = sectionKey, index = 4, reduceAnimation = reduceAnimation) {
                TopSongsSection(
                    songs = summary.songs.take(5),
                    totalCount = summary.songs.size,
                    accent = accent,
                    dark = dark,
                    reduceAnimation = reduceAnimation,
                    onPlaySong = onPlaySong,
                    onSeeAll = { onOpenSubPage(StatsSubPage.SONGS) },
                    modifier = Modifier.padding(horizontal = PAGE_GUTTER + 4.dp),
                )
            }
        }

        // 6. Interactive 24-Hour Listening Rhythm
        if (summary.hourOfDay.any { it > 0L }) {
            StaggeredReveal(key = sectionKey, index = 5, reduceAnimation = reduceAnimation) {
                Column(Modifier.padding(horizontal = PAGE_GUTTER + 4.dp)) {
                    StatsSectionHeader(
                        title = stringResource(R.string.stats_by_hour),
                        subtitle = summary.peakHour?.let {
                            stringResource(R.string.stats_peak_hour) + " · " + formatHour(context, it)
                        },
                        dark = dark,
                    )
                    Spacer(Modifier.height(10.dp))
                    InteractiveHourChart(
                        hours = summary.hourOfDay,
                        peak = summary.peakHour,
                        accent = accent,
                        dark = dark,
                        reduceAnimation = reduceAnimation,
                    )
                }
            }
        }

        // 7. Interactive Genre Spectrum
        if (summary.genres.isNotEmpty()) {
            StaggeredReveal(key = sectionKey, index = 6, reduceAnimation = reduceAnimation) {
                Column(Modifier.padding(horizontal = PAGE_GUTTER + 4.dp)) {
                    StatsSectionHeader(
                        title = stringResource(R.string.top_genres),
                        dark = dark,
                        actionLabel = if (summary.genres.size > 5) stringResource(R.string.stats_see_all) else null,
                        onAction = { onOpenSubPage(StatsSubPage.GENRES) },
                    )
                    Spacer(Modifier.height(10.dp))
                    GenreSpectrumBar(
                        genres = summary.genres,
                        dark = dark,
                        reduceAnimation = reduceAnimation,
                    )
                }
            }
        }

        // 8. Highlights Bento Grid (animated counters + On Repeat + Biggest Day)
        HighlightsBentoSection(
            summary = summary,
            accent = accent,
            dark = dark,
            reduceAnimation = reduceAnimation,
            onPlaySong = onPlaySong,
            modifier = Modifier.padding(horizontal = PAGE_GUTTER + 4.dp),
        )

        Spacer(Modifier.height(10.dp))
    }
}

// ── 1. Hero Spotlight Card ──────────────────────────────────────────────────

@Composable
private fun HeroSpotlightCard(
    summary: ReplaySummary,
    palette: MeshPalette,
    leadArtwork: String?,
    accent: Color,
    reduceAnimation: Boolean,
    onOpenWrapped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val albumUrls = remember(summary) {
        (summary.albums.mapNotNull { it.artworkUrl } + summary.songs.mapNotNull { it.song.thumbnailUrl })
            .distinct()
    }
    val artistUrls = remember(summary) {
        summary.artists.mapNotNull { it.artworkUrl }.distinct()
    }
    val cardShape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(16.dp, cardShape, ambientColor = accent.copy(alpha = 0.45f), spotColor = accent.copy(alpha = 0.45f))
            .clip(cardShape),
    ) {
        // Living artwork mesh backdrop inside the compact hero card
        MeshGradientBackground(
            palette = palette,
            trackKey = "$leadArtwork-${summary.period.name}",
            animated = !reduceAnimation,
            modifier = Modifier.matchParentSize(),
        )
        // Contrast scrim so foreground typography pops cleanly over any album art
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.54f),
                            Color.Black.copy(alpha = 0.34f),
                            Color.Black.copy(alpha = 0.62f),
                        ),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.18f), cardShape),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Period pill tag
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = summary.localizedLabel(context),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.W700,
                            color = Color.White,
                            maxLines = 1,
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Big animated rolling minutes counter
                    AnimatedStatCounter(
                        target = summary.minutes,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 42.sp,
                            lineHeight = 46.sp,
                        ),
                        color = Color.White,
                        reduceAnimation = reduceAnimation,
                    )
                    Text(
                        text = stringResource(R.string.minutes_listened).lowercase(Locale.getDefault()),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.W600,
                        color = Color.White.copy(alpha = 0.80f),
                    )

                    Spacer(Modifier.height(10.dp))

                    // Quick telemetry pills (plays · streak)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeroMetaChip(
                            text = context.replayCount(summary.totalPlays, R.plurals.replay_play_count),
                        )
                        if (summary.longestStreak > 0) {
                            HeroMetaChip(
                                icon = Icons.Rounded.LocalFireDepartment,
                                text = context.replayCount(summary.longestStreak, R.plurals.stats_day_count),
                            )
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Floating layered album + artist artwork collage
                StatsArtworkMosaic(
                    albumUrls = albumUrls,
                    artistUrls = artistUrls,
                    reduceAnimation = reduceAnimation,
                )
            }

            Spacer(Modifier.height(16.dp))

            // Dial Wrapped: the story of this period (it replaces Replay).
            StatsPressable(
                onClick = onOpenWrapped,
                haptic = Haptic.Expand,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.94f))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.dial_wrapped),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.W800,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetaChip(text: String, icon: ImageVector? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.30f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFFFB74D),
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.W700,
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1,
        )
    }
}

// ── 3. Top Artists Carousel ─────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopArtistsCarousel(
    artists: List<RankedEntry>,
    totalCount: Int,
    accent: Color,
    dark: Boolean,
    onOpenArtist: (String?, String) -> Unit,
    onSeeAll: () -> Unit,
) {
    val context = LocalContext.current
    val textColor = if (dark) Color.White else Color.Black
    val rowState = rememberLazyListState()

    Column {
        StatsSectionHeader(
            title = stringResource(R.string.top_artists),
            dark = dark,
            actionLabel = if (totalCount > 3) stringResource(R.string.stats_see_all) else null,
            onAction = onSeeAll,
            modifier = Modifier.padding(horizontal = PAGE_GUTTER + 4.dp),
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER + 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            flingBehavior = rememberSnapFlingBehavior(rowState),
        ) {
            itemsIndexed(artists, key = { _, artist -> "artist-${artist.title}" }) { index, artist ->
                val rank = index + 1
                val isLead = rank == 1
                val avatarSize = if (isLead) 100.dp else 88.dp

                StatsPressable(
                    onClick = { onOpenArtist(artist.browseId, artist.title) },
                    haptic = Haptic.Expand,
                    shape = RoundedCornerShape(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .width(if (isLead) 118.dp else 104.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isLead) accent.copy(alpha = if (dark) 0.14f else 0.10f)
                                else textColor.copy(alpha = if (dark) 0.06f else 0.045f),
                            )
                            .border(
                                width = 1.dp,
                                color = if (isLead) accent.copy(alpha = 0.35f) else textColor.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(20.dp),
                            )
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            Box(
                                modifier = Modifier
                                    .size(avatarSize)
                                    .then(
                                        if (isLead) {
                                            Modifier
                                                .border(2.5.dp, accent, CircleShape)
                                                .padding(3.dp)
                                        } else {
                                            Modifier.border(1.dp, textColor.copy(alpha = 0.14f), CircleShape)
                                        },
                                    )
                                    .clip(CircleShape),
                            ) {
                                if (artist.artworkUrl != null) {
                                    AsyncImage(
                                        model = artist.artworkUrl.artworkAt(CARD_ART_PX),
                                        contentDescription = artist.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    InitialTile(artist.title, avatarSize, CircleShape)
                                }
                            }

                            // Floating rank pill on the portrait rim
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .shadow(4.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(if (isLead) accent else if (dark) Color(0xFF242428) else Color.White)
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "#$rank",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.W800,
                                    color = if (isLead) Color.White else textColor,
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = artist.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.W700,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = formatListening(context, artist.ms),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLead) accent else textColor.copy(alpha = 0.55f),
                            fontWeight = if (isLead) FontWeight.W700 else FontWeight.W500,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

// ── 4. Top Albums Vinyl-Peek Showcase ───────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopAlbumsCarousel(
    albums: List<RankedEntry>,
    totalCount: Int,
    accent: Color,
    dark: Boolean,
    reduceAnimation: Boolean,
    onOpenAlbum: (String?, String, String?, String?) -> Unit,
    onSeeAll: () -> Unit,
) {
    val context = LocalContext.current
    val textColor = if (dark) Color.White else Color.Black
    val rowState = rememberLazyListState()

    Column {
        StatsSectionHeader(
            title = stringResource(R.string.top_albums),
            dark = dark,
            actionLabel = if (totalCount > 3) stringResource(R.string.stats_see_all) else null,
            onAction = onSeeAll,
            modifier = Modifier.padding(horizontal = PAGE_GUTTER + 4.dp),
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER + 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            flingBehavior = rememberSnapFlingBehavior(rowState),
        ) {
            itemsIndexed(
                items = albums,
                key = { _, album -> "album-${album.title}|${album.subtitle.orEmpty()}" },
            ) { index, album ->
                val rank = index + 1
                val isLead = rank == 1

                StatsPressable(
                    onClick = { onOpenAlbum(album.browseId, album.title, album.subtitle, album.artworkUrl) },
                    haptic = Haptic.Expand,
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .width(if (isLead) 174.dp else 142.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isLead) accent.copy(alpha = if (dark) 0.14f else 0.09f)
                                else textColor.copy(alpha = if (dark) 0.06f else 0.045f),
                            )
                            .border(
                                width = 1.dp,
                                color = if (isLead) accent.copy(alpha = 0.30f) else textColor.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(20.dp),
                            )
                            .padding(12.dp),
                    ) {
                        if (isLead) {
                            VinylPeekCover(
                                artworkUrl = album.artworkUrl,
                                fallbackTitle = album.title,
                                accent = accent,
                                size = 118.dp,
                                spinning = true,
                                reduceAnimation = reduceAnimation,
                            )
                        } else {
                            Box {
                                val coverShape = RoundedCornerShape(14.dp)
                                if (album.artworkUrl != null) {
                                    AsyncImage(
                                        model = album.artworkUrl.artworkAt(CARD_ART_PX),
                                        contentDescription = album.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(118.dp)
                                            .shadow(8.dp, coverShape)
                                            .clip(coverShape),
                                    )
                                } else {
                                    InitialTile(album.title, 118.dp, coverShape)
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.62f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "#$rank",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.W800,
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.W700,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = listOfNotNull(album.subtitle, formatListening(context, album.ms))
                                .joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.58f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// ── 5. Top Songs List with Animated Share Bars ──────────────────────────────

@Composable
private fun TopSongsSection(
    songs: List<RankedSong>,
    totalCount: Int,
    accent: Color,
    dark: Boolean,
    reduceAnimation: Boolean,
    onPlaySong: (Song) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textColor = if (dark) Color.White else Color.Black
    val leadMs = remember(songs) { songs.firstOrNull()?.ms?.coerceAtLeast(1L) ?: 1L }

    Column(modifier = modifier) {
        StatsSectionHeader(
            title = stringResource(R.string.top_songs),
            dark = dark,
            actionLabel = if (totalCount > 5) stringResource(R.string.stats_see_all) else null,
            onAction = onSeeAll,
        )
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(textColor.copy(alpha = if (dark) 0.07f else 0.05f))
                .border(1.dp, textColor.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
                .padding(vertical = 6.dp),
        ) {
            songs.forEachIndexed { index, ranked ->
                StatsSongRow(
                    rank = index + 1,
                    ranked = ranked,
                    share = (ranked.ms.toFloat() / leadMs).coerceIn(0.08f, 1f),
                    accent = accent,
                    dark = dark,
                    reduceAnimation = reduceAnimation,
                    onClick = { onPlaySong(ranked.song) },
                )
            }
        }
    }
}

@Composable
private fun StatsSongRow(
    rank: Int,
    ranked: RankedSong,
    share: Float,
    accent: Color,
    dark: Boolean,
    reduceAnimation: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val textColor = if (dark) Color.White else Color.Black
    val barProgress = remember(ranked.song.videoId, share) { Animatable(if (reduceAnimation) share else 0f) }

    LaunchedEffect(ranked.song.videoId, share, reduceAnimation) {
        if (reduceAnimation) {
            barProgress.snapTo(share)
        } else {
            barProgress.animateTo(
                targetValue = share,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
    }

    StatsPressable(
        onClick = onClick,
        haptic = Haptic.Resume,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = rank.toString(),
                style = if (rank == 1) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.W800,
                color = if (rank == 1) accent else textColor.copy(alpha = 0.42f),
                modifier = Modifier.width(24.dp),
            )

            val coverShape = RoundedCornerShape(10.dp)
            if (ranked.song.thumbnailUrl != null) {
                AsyncImage(
                    model = ranked.song.thumbnailUrl.artworkAt(ROW_ART_PX),
                    contentDescription = ranked.song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(48.dp).clip(coverShape),
                )
            } else {
                InitialTile(ranked.song.title, 48.dp, coverShape)
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = ranked.song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.W700,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        ranked.song.artist.takeIf { it.isNotBlank() },
                        formatListening(context, ranked.ms),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.58f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                // Relative listening share progress track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(textColor.copy(alpha = 0.09f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barProgress.value.coerceIn(0.02f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        accent,
                                        accent.copy(alpha = if (rank == 1) 0.80f else 0.45f),
                                    ),
                                ),
                            ),
                    )
                }
            }

            if (ranked.plays > 0) {
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (rank == 1) accent.copy(alpha = if (dark) 0.22f else 0.14f)
                            else textColor.copy(alpha = 0.08f),
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${ranked.plays}×",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.W800,
                        color = if (rank == 1) (if (dark) Color.White else accent) else textColor.copy(alpha = 0.65f),
                    )
                }
            }
        }
    }
}

// ── 8. Highlights Bento Grid ────────────────────────────────────────────────

@Composable
private fun HighlightsBentoSection(
    summary: ReplaySummary,
    accent: Color,
    dark: Boolean,
    reduceAnimation: Boolean,
    onPlaySong: (Song) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val textColor = if (dark) Color.White else Color.Black
    val cardBg = textColor.copy(alpha = if (dark) 0.08f else 0.06f)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StatsSectionHeader(
            title = stringResource(R.string.stats_more),
            dark = dark,
        )

        // Row 1: Distinct songs / artists / albums with rolling counters
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AnimatedCounterTile(
                label = stringResource(R.string.songs),
                count = summary.distinctSongs.toLong(),
                dark = dark,
                reduceAnimation = reduceAnimation,
                modifier = Modifier.weight(1f),
            )
            AnimatedCounterTile(
                label = stringResource(R.string.artists),
                count = summary.distinctArtists.toLong(),
                dark = dark,
                reduceAnimation = reduceAnimation,
                modifier = Modifier.weight(1f),
            )
            AnimatedCounterTile(
                label = stringResource(R.string.albums),
                count = summary.distinctAlbums.toLong(),
                dark = dark,
                reduceAnimation = reduceAnimation,
                modifier = Modifier.weight(1f),
            )
        }

        // Row 2: Total plays & Active days
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AnimatedCounterTile(
                label = stringResource(R.string.stats_plays),
                count = summary.totalPlays.toLong(),
                dark = dark,
                reduceAnimation = reduceAnimation,
                modifier = Modifier.weight(1f),
            )
            AnimatedCounterTile(
                label = stringResource(R.string.stats_days_listened),
                count = summary.activeDays.toLong(),
                dark = dark,
                reduceAnimation = reduceAnimation,
                modifier = Modifier.weight(1f),
            )
        }

        // Featured "On Repeat" interactive card with album artwork
        summary.mostReplayed?.let { repeatSong ->
            StatsPressable(
                onClick = { onPlaySong(repeatSong.song) },
                haptic = Haptic.Resume,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cardBg)
                        .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val artShape = RoundedCornerShape(12.dp)
                    if (repeatSong.song.thumbnailUrl != null) {
                        AsyncImage(
                            model = repeatSong.song.thumbnailUrl.artworkAt(ROW_ART_PX),
                            contentDescription = repeatSong.song.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp).clip(artShape),
                        )
                    } else {
                        InitialTile(repeatSong.song.title, 56.dp, artShape)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.stats_on_repeat),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.W700,
                                color = accent,
                            )
                        }
                        Text(
                            text = repeatSong.song.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.W800,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${repeatSong.song.artist} · ${
                                context.replayCount(repeatSong.plays, R.plurals.replay_play_count)
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = textColor.copy(alpha = 0.60f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = textColor.copy(alpha = 0.65f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Row 3: Daily Average & Longest Streak
        if (summary.activeDays > 0 || summary.longestStreak > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (summary.activeDays > 0) {
                    HighlightBentoCard(
                        icon = Icons.Rounded.Schedule,
                        label = stringResource(R.string.stats_daily_average),
                        value = formatListening(context, summary.averageActiveDayMs),
                        detail = stringResource(R.string.stats_daily_average_detail),
                        accent = accent,
                        dark = dark,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (summary.longestStreak > 0) {
                    HighlightBentoCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = stringResource(R.string.stats_longest_streak),
                        value = context.replayCount(summary.longestStreak, R.plurals.stats_day_count),
                        detail = stringResource(R.string.stats_streak_detail),
                        accent = accent,
                        dark = dark,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Row 4: Biggest Day & Listening Since (All time)
        val sinceText = firstMonth(summary.since)?.takeIf { summary.period == ReplayPeriod.ALL_TIME }
        if (summary.busiestDay != null || sinceText != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                summary.busiestDay?.let { iso ->
                    HighlightBentoCard(
                        icon = Icons.Rounded.CalendarMonth,
                        label = stringResource(R.string.stats_biggest_day),
                        value = formatDay(context, iso),
                        detail = formatListening(context, summary.busiestDayMs),
                        accent = accent,
                        dark = dark,
                        modifier = Modifier.weight(1f),
                    )
                }
                sinceText?.let { since ->
                    HighlightBentoCard(
                        icon = Icons.Rounded.AutoAwesome,
                        label = stringResource(R.string.stats_listening_since),
                        value = since,
                        detail = null,
                        accent = accent,
                        dark = dark,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedCounterTile(
    label: String,
    count: Long,
    dark: Boolean,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
) {
    val textColor = if (dark) Color.White else Color.Black
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(textColor.copy(alpha = if (dark) 0.08f else 0.06f))
            .border(1.dp, textColor.copy(alpha = 0.07f), RoundedCornerShape(18.dp))
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedStatCounter(
            target = count,
            style = MaterialTheme.typography.headlineSmall,
            color = textColor,
            reduceAnimation = reduceAnimation,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = 0.55f),
            letterSpacing = 0.6.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HighlightBentoCard(
    icon: ImageVector,
    label: String,
    value: String,
    detail: String?,
    accent: Color,
    dark: Boolean,
    modifier: Modifier = Modifier,
) {
    val textColor = if (dark) Color.White else Color.Black
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(textColor.copy(alpha = if (dark) 0.08f else 0.06f))
            .border(1.dp, textColor.copy(alpha = 0.07f), RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor.copy(alpha = 0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.W800,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = textColor.copy(alpha = 0.58f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ── Section Header ──────────────────────────────────────────────────────────

@Composable
private fun StatsSectionHeader(
    title: String,
    dark: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val textColor = if (dark) Color.White else Color.Black
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.W800,
                color = textColor,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.55f),
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            StatsPressable(
                onClick = onAction,
                haptic = Haptic.Tap,
                shape = RoundedCornerShape(999.dp),
            ) {
                Row(
                    modifier = Modifier
                        .background(textColor.copy(alpha = if (dark) 0.10f else 0.07f))
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.W700,
                        color = textColor.copy(alpha = 0.82f),
                    )
                    Icon(
                        imageVector = BitChordIcons.ChevronRight,
                        contentDescription = null,
                        tint = textColor.copy(alpha = 0.65f),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

// ── In-Screen Predictive-Back Chart Sub-Page ────────────────────────────────

@Composable
private fun StatsSubPageScreen(
    subPage: StatsSubPage,
    summary: ReplaySummary,
    accent: Color,
    dark: Boolean,
    reduceAnimation: Boolean,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onOpenArtist: (String?, String) -> Unit,
    onOpenAlbum: (String?, String, String?, String?) -> Unit,
) {
    val context = LocalContext.current
    val textColor = if (dark) Color.White else Color.Black
    val title = when (subPage) {
        StatsSubPage.ARTISTS -> stringResource(R.string.top_artists)
        StatsSubPage.ALBUMS -> stringResource(R.string.top_albums)
        StatsSubPage.SONGS -> stringResource(R.string.top_songs)
        StatsSubPage.GENRES -> stringResource(R.string.top_genres)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item("sub-header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PAGE_GUTTER + 4.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatsPressable(
                    onClick = onBack,
                    haptic = Haptic.Tap,
                    shape = CircleShape,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(textColor.copy(alpha = if (dark) 0.11f else 0.08f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.W800,
                        color = textColor,
                    )
                    Text(
                        text = summary.localizedLabel(context),
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor.copy(alpha = 0.58f),
                    )
                }
            }
        }

        when (subPage) {
            StatsSubPage.SONGS -> {
                val list = summary.songs.take(SUBPAGE_LIMIT)
                val leadMs = list.firstOrNull()?.ms?.coerceAtLeast(1L) ?: 1L
                itemsIndexed(list, key = { _, it -> "sub-song-${it.song.videoId}" }) { index, ranked ->
                    Box(Modifier.padding(horizontal = PAGE_GUTTER)) {
                        StatsSongRow(
                            rank = index + 1,
                            ranked = ranked,
                            share = (ranked.ms.toFloat() / leadMs).coerceIn(0.06f, 1f),
                            accent = accent,
                            dark = dark,
                            reduceAnimation = reduceAnimation,
                            onClick = { onPlaySong(ranked.song) },
                        )
                    }
                }
            }
            StatsSubPage.ARTISTS -> {
                val list = summary.artists.take(SUBPAGE_LIMIT)
                val leadMs = list.firstOrNull()?.ms?.coerceAtLeast(1L) ?: 1L
                itemsIndexed(list, key = { _, it -> "sub-artist-${it.title}" }) { index, artist ->
                    SubPageRankedRow(
                        rank = index + 1,
                        title = artist.title,
                        subtitle = formatListening(context, artist.ms),
                        plays = artist.plays,
                        artworkUrl = artist.artworkUrl,
                        share = (artist.ms.toFloat() / leadMs).coerceIn(0.06f, 1f),
                        circular = true,
                        accent = accent,
                        dark = dark,
                        onClick = { onOpenArtist(artist.browseId, artist.title) },
                    )
                }
            }
            StatsSubPage.ALBUMS -> {
                val list = summary.albums.take(SUBPAGE_LIMIT)
                val leadMs = list.firstOrNull()?.ms?.coerceAtLeast(1L) ?: 1L
                itemsIndexed(list, key = { _, it -> "sub-album-${it.title}|${it.subtitle.orEmpty()}" }) { index, album ->
                    SubPageRankedRow(
                        rank = index + 1,
                        title = album.title,
                        subtitle = listOfNotNull(album.subtitle, formatListening(context, album.ms))
                            .joinToString(" · "),
                        plays = album.plays,
                        artworkUrl = album.artworkUrl,
                        share = (album.ms.toFloat() / leadMs).coerceIn(0.06f, 1f),
                        circular = false,
                        accent = accent,
                        dark = dark,
                        onClick = { onOpenAlbum(album.browseId, album.title, album.subtitle, album.artworkUrl) },
                    )
                }
            }
            StatsSubPage.GENRES -> {
                val list = summary.genres.take(SUBPAGE_LIMIT)
                val leadMs = list.firstOrNull()?.ms?.coerceAtLeast(1L) ?: 1L
                itemsIndexed(list, key = { _, it -> "sub-genre-${it.title}" }) { index, genre ->
                    SubPageRankedRow(
                        rank = index + 1,
                        title = genre.title,
                        subtitle = formatListening(context, genre.ms),
                        plays = genre.plays,
                        artworkUrl = null,
                        share = (genre.ms.toFloat() / leadMs).coerceIn(0.06f, 1f),
                        circular = false,
                        accent = genreSpectrumColor(genre.title, dark),
                        dark = dark,
                        clickable = false,
                        onClick = {},
                    )
                }
            }
        }
    }
}

@Composable
private fun SubPageRankedRow(
    rank: Int,
    title: String,
    subtitle: String,
    plays: Int,
    artworkUrl: String?,
    share: Float,
    circular: Boolean,
    accent: Color,
    dark: Boolean,
    clickable: Boolean = true,
    onClick: () -> Unit,
) {
    val textColor = if (dark) Color.White else Color.Black
    val artShape = if (circular) CircleShape else RoundedCornerShape(10.dp)

    StatsPressable(
        onClick = onClick,
        enabled = clickable,
        haptic = Haptic.Expand,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER, vertical = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = rank.toString(),
                style = if (rank == 1) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.W800,
                color = if (rank == 1) accent else textColor.copy(alpha = 0.42f),
                modifier = Modifier.width(28.dp),
            )
            if (artworkUrl != null) {
                AsyncImage(
                    model = artworkUrl.artworkAt(ROW_ART_PX),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(50.dp).clip(artShape),
                )
            } else {
                InitialTile(title, 50.dp, artShape)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.W700,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.58f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(textColor.copy(alpha = 0.08f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(share)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent.copy(alpha = if (rank == 1) 0.92f else 0.55f)),
                    )
                }
            }
            if (plays > 0) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${plays}×",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.W700,
                    color = textColor.copy(alpha = 0.50f),
                )
            }
        }
    }
}

/** `2025-03` as "March 2025". */
private fun firstMonth(since: String?): String? = since?.let {
    runCatching {
        YearMonth.parse(it).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
            .replaceFirstChar { c -> c.titlecase(Locale.getDefault()) }
    }.getOrNull()
}

private const val SUBPAGE_SLIDE_MS = 280
private const val SUBPAGE_LIMIT = 25

/** Nothing listened to in the period picked yet. */
@Composable
private fun EmptyReplay(period: ReplayPeriod, dark: Boolean) {
    val emptyColor = if (dark) Color.White else Color.Black
    val emptyVariant = if (dark) Color.White.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.4f)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 36.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = BitChordIcons.Clock,
            contentDescription = null,
            tint = emptyVariant,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.not_enough_listening),
            style = MaterialTheme.typography.titleLarge,
            color = emptyColor,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when (period) {
                ReplayPeriod.THIS_WEEK -> stringResource(R.string.not_enough_this_week)
                ReplayPeriod.THIS_MONTH -> stringResource(R.string.not_enough_this_month)
                else -> stringResource(R.string.replay_empty_description)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = emptyColor.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
        )
    }
}
