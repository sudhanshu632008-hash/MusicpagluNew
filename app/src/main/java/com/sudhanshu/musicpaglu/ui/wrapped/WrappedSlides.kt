package com.sudhanshu.musicpaglu.ui.wrapped

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.model.CARD_ART_PX
import com.sudhanshu.musicpaglu.data.model.ROW_ART_PX
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.data.stats.WrappedPlaySource
import com.sudhanshu.musicpaglu.data.stats.WrappedQualityTier
import com.sudhanshu.musicpaglu.ui.replay.InitialTile
import com.sudhanshu.musicpaglu.ui.replay.formatDay
import com.sudhanshu.musicpaglu.ui.replay.formatHour
import com.sudhanshu.musicpaglu.ui.replay.formatListening
import com.sudhanshu.musicpaglu.ui.replay.grouped
import com.sudhanshu.musicpaglu.ui.replay.localizedLabel
import com.sudhanshu.musicpaglu.ui.replay.replayCount
import com.sudhanshu.musicpaglu.ui.screens.pressShade
import com.sudhanshu.musicpaglu.ui.screens.pressSink
import com.sudhanshu.musicpaglu.ui.screens.rememberPressDent
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Renders the body of one [WrappedSlide] inside the 9:16 Dial Wrapped stage.
 * Leaves top clearance for the segmented chrome bar and bottom clearance for
 * the soundtrack ticker.
 */
@Composable
internal fun WrappedSlideContent(
    slide: WrappedSlide,
    deck: WrappedDeck,
    holder: String,
    accent: Color,
    active: Boolean,
    audioPlaying: Boolean,
    reduceAnimation: Boolean,
    playlistSaved: Boolean,
    onShareBento: () -> Unit,
    onCreateTop50Playlist: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 86.dp, bottom = 68.dp, start = 20.dp, end = 20.dp),
    ) {
        when (slide.type) {
            WrappedSlideType.INTRO -> IntroSlide(deck, holder, accent, active, reduceAnimation)
            WrappedSlideType.TOTAL_TIME -> TotalTimeSlide(deck, accent, active, reduceAnimation)
            WrappedSlideType.TOP_SONG_SPOTLIGHT -> TopSongSpotlightSlide(deck, accent, active, audioPlaying, reduceAnimation)
            WrappedSlideType.TOP_SONGS -> TopSongsListSlide(deck, accent, active, reduceAnimation)
            WrappedSlideType.TOP_ARTIST_SPOTLIGHT -> TopArtistSpotlightSlide(deck, accent, active, reduceAnimation)
            WrappedSlideType.TOP_ARTISTS -> TopArtistsPodiumSlide(deck, accent, active, reduceAnimation)
            WrappedSlideType.TOP_ALBUMS -> TopAlbumsSlide(deck, accent, active, reduceAnimation)
            WrappedSlideType.LISTENING_CLOCK -> ListeningClockSlide(deck, accent, active, reduceAnimation)
            WrappedSlideType.MONTHLY_SOUNDTRACK -> MonthlySoundtrackSlide(deck, accent, active, reduceAnimation)
            WrappedSlideType.REPEAT_AND_DISCOVERY -> RepeatAndDiscoverySlide(deck, accent, active, reduceAnimation)
            WrappedSlideType.AUDIO_AND_MILESTONES -> AudioAndMilestonesSlide(deck, accent, active, reduceAnimation)
            WrappedSlideType.FINALE_BENTO -> FinaleBentoSlide(
                deck = deck,
                holder = holder,
                accent = accent,
                active = active,
                reduceAnimation = reduceAnimation,
                playlistSaved = playlistSaved,
                onShareBento = onShareBento,
                onCreateTop50Playlist = onCreateTop50Playlist,
            )
        }
    }
}

// ── 1. Intro Slide ──────────────────────────────────────────────────────────

@Composable
private fun IntroSlide(
    deck: WrappedDeck,
    holder: String,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
) {
    val context = LocalContext.current
    val albumUrls = remember(deck) {
        (deck.summary.albums.mapNotNull { it.artworkUrl } + deck.summary.songs.mapNotNull { it.song.thumbnailUrl })
            .distinct()
    }
    val artistUrls = remember(deck) {
        deck.summary.artists.mapNotNull { it.artworkUrl }.distinct()
    }

    Box(Modifier.fillMaxSize()) {
        WrappedKineticRings(accent = accent, reduceAnimation = reduceAnimation)
        WrappedConfettiOverlay(active = active, reduceAnimation = reduceAnimation)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            WrappedPopIn(active = active, delayMs = 40L, reduceAnimation = reduceAnimation) {
                WrappedBadgePill(
                    icon = Icons.Rounded.AutoAwesome,
                    text = deck.summary.localizedLabel(context).uppercase(Locale.getDefault()),
                    accent = accent,
                )
            }
            Spacer(Modifier.height(14.dp))
            WrappedPopIn(active = active, delayMs = 140L, reduceAnimation = reduceAnimation) {
                Text(
                    text = stringResource(R.string.dial_wrapped_mark),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 44.sp,
                        lineHeight = 46.sp,
                    ),
                    fontWeight = FontWeight.W900,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(6.dp))
            WrappedPopIn(active = active, delayMs = 220L, reduceAnimation = reduceAnimation) {
                Text(
                    text = if (holder.isNotBlank()) {
                        stringResource(R.string.wrapped_intro_for_holder, holder)
                    } else {
                        stringResource(R.string.wrapped_intro_subtitle)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.80f),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(26.dp))
            WrappedPopIn(active = active, delayMs = 300L, reduceAnimation = reduceAnimation) {
                WrappedArtworkOrbit(
                    albumUrls = albumUrls,
                    artistUrls = artistUrls,
                    reduceAnimation = reduceAnimation,
                )
            }
        }
    }
}

// ── 2. Total Listening Time & Volume ────────────────────────────────────────

@Composable
private fun TotalTimeSlide(
    deck: WrappedDeck,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
) {
    val context = LocalContext.current
    val summary = deck.summary
    val daysFormatted = remember(deck.daysEquivalent) {
        String.format(Locale.getDefault(), "%.1f", deck.daysEquivalent)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        WrappedPopIn(active = active, delayMs = 40L, reduceAnimation = reduceAnimation) {
            Text(
                text = stringResource(R.string.wrapped_total_time_kicker),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.W700,
                color = Color.White.copy(alpha = 0.78f),
            )
        }
        Spacer(Modifier.height(6.dp))
        WrappedPopIn(active = active, delayMs = 120L, reduceAnimation = reduceAnimation) {
            WrappedRollingCounter(
                target = summary.minutes,
                active = active,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 58.sp,
                    lineHeight = 62.sp,
                    fontWeight = FontWeight.W900,
                ),
                color = Color.White,
                reduceAnimation = reduceAnimation,
            )
        }
        WrappedPopIn(active = active, delayMs = 180L, reduceAnimation = reduceAnimation) {
            Text(
                text = stringResource(R.string.wrapped_minutes_nonstop, summary.hours, daysFormatted),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.W700,
                color = accent,
            )
        }

        Spacer(Modifier.height(22.dp))

        // Quick 3-up pill counters
        WrappedPopIn(active = active, delayMs = 260L, reduceAnimation = reduceAnimation) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WrappedMiniStatCard(
                    value = grouped(summary.totalPlays.toLong()),
                    label = stringResource(R.string.stats_plays),
                    modifier = Modifier.weight(1f),
                )
                WrappedMiniStatCard(
                    value = grouped(summary.activeDays.toLong()),
                    label = stringResource(R.string.stats_days_listened),
                    modifier = Modifier.weight(1f),
                )
                WrappedMiniStatCard(
                    value = "${summary.longestStreak}d",
                    label = stringResource(R.string.wrapped_streak_short),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Biggest listening day card
        summary.busiestDay?.let { iso ->
            WrappedPopIn(active = active, delayMs = 340L, reduceAnimation = reduceAnimation) {
                WrappedGlassPanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.stats_biggest_day),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.68f),
                            )
                            Text(
                                text = formatDay(context, iso),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.W800,
                                color = Color.White,
                            )
                        }
                        Text(
                            text = formatListening(context, summary.busiestDayMs),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.W900,
                            color = accent,
                        )
                    }
                }
            }
        }

        // Longest uninterrupted session (when telemetry has recorded one >= 15 min)
        val sessionMs = deck.telemetry.longestSessionMs
        if (sessionMs >= 15L * 60L * 1000L) {
            Spacer(Modifier.height(10.dp))
            WrappedPopIn(active = active, delayMs = 420L, reduceAnimation = reduceAnimation) {
                WrappedGlassPanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFB74D).copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = Color(0xFFFFB74D), modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.wrapped_longest_session),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.68f),
                            )
                            Text(
                                text = deck.telemetry.longestSessionDate?.let { formatDay(context, it) }
                                    ?: stringResource(R.string.wrapped_nonstop_session),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.W800,
                                color = Color.White,
                            )
                        }
                        Text(
                            text = formatListening(context, sessionMs),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.W900,
                            color = Color(0xFFFFB74D),
                        )
                    }
                }
            }
        }
    }
}

// ── 3. Top Song Spotlight ───────────────────────────────────────────────────

@Composable
private fun TopSongSpotlightSlide(
    deck: WrappedDeck,
    accent: Color,
    active: Boolean,
    audioPlaying: Boolean,
    reduceAnimation: Boolean,
) {
    val top = deck.topSong ?: return
    val context = LocalContext.current
    val song = top.song.song

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        WrappedPopIn(active = active, delayMs = 40L, reduceAnimation = reduceAnimation) {
            WrappedBadgePill(
                icon = Icons.Rounded.GraphicEq,
                text = stringResource(R.string.wrapped_top_song_kicker),
                accent = accent,
            )
        }
        Spacer(Modifier.height(18.dp))
        WrappedPopIn(active = active, delayMs = 140L, reduceAnimation = reduceAnimation) {
            WrappedVinylSpotlight(
                artworkUrl = song.thumbnailUrl,
                title = song.title,
                accent = accent,
                size = 176.dp,
                spinning = active,
                reduceAnimation = reduceAnimation,
            )
        }
        Spacer(Modifier.height(20.dp))
        WrappedPopIn(active = active, delayMs = 240L, reduceAnimation = reduceAnimation) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.W900,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    WrappedSoundWaveBars(
                        playing = audioPlaying && active,
                        accent = accent,
                        reduceAnimation = reduceAnimation,
                        barCount = 4,
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        WrappedPopIn(active = active, delayMs = 340L, reduceAnimation = reduceAnimation) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WrappedMiniStatCard(
                    value = grouped(top.song.plays.toLong()),
                    label = stringResource(R.string.stats_plays),
                    modifier = Modifier.weight(1f),
                )
                WrappedMiniStatCard(
                    value = formatListening(context, top.song.ms),
                    label = stringResource(R.string.wrapped_time_spent),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (top.firstHeardDate != null || (top.peakDayDate != null && top.peakDayPlays >= 2)) {
            Spacer(Modifier.height(10.dp))
            WrappedPopIn(active = active, delayMs = 420L, reduceAnimation = reduceAnimation) {
                WrappedGlassPanel(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        top.firstHeardDate?.let { first ->
                            Text(
                                text = stringResource(R.string.wrapped_first_played, formatIsoOrMonth(context, first)),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.W600,
                                color = Color.White.copy(alpha = 0.86f),
                            )
                        }
                        if (top.peakDayDate != null && top.peakDayPlays >= 2) {
                            Text(
                                text = stringResource(
                                    R.string.wrapped_most_played_day,
                                    top.peakDayPlays,
                                    formatDay(context, top.peakDayDate),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.W700,
                                color = accent,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── 4. Top 5 Songs List ─────────────────────────────────────────────────────

@Composable
private fun TopSongsListSlide(
    deck: WrappedDeck,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
) {
    val context = LocalContext.current
    val songs = remember(deck) { deck.summary.songs.take(5) }
    val leadMs = songs.firstOrNull()?.ms?.coerceAtLeast(1L) ?: 1L

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        WrappedPopIn(active = active, delayMs = 40L, reduceAnimation = reduceAnimation) {
            Text(
                text = stringResource(R.string.top_songs),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.W900,
                color = Color.White,
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            songs.forEachIndexed { index, ranked ->
                val share = (ranked.ms.toFloat() / leadMs).coerceIn(0.10f, 1f)
                WrappedPopIn(
                    active = active,
                    delayMs = 100L + index * 80L,
                    reduceAnimation = reduceAnimation,
                ) {
                    WrappedArtworkListRow(
                        rank = index + 1,
                        title = ranked.song.title,
                        subtitle = "${ranked.song.artist} · ${formatListening(context, ranked.ms)}",
                        trailing = "${ranked.plays}×",
                        artworkUrl = ranked.song.thumbnailUrl,
                        circular = false,
                        share = share,
                        accent = accent,
                        active = active,
                        reduceAnimation = reduceAnimation,
                    )
                }
            }
        }
    }
}

// ── 5. Top Artist Spotlight ─────────────────────────────────────────────────

@Composable
private fun TopArtistSpotlightSlide(
    deck: WrappedDeck,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
) {
    val top = deck.topArtist ?: return
    val context = LocalContext.current
    val pct = (top.shareOfListening * 100f).roundToInt().coerceIn(1, 100)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        WrappedPopIn(active = active, delayMs = 40L, reduceAnimation = reduceAnimation) {
            WrappedBadgePill(
                icon = Icons.Rounded.AutoAwesome,
                text = stringResource(R.string.wrapped_top_artist_kicker),
                accent = accent,
            )
        }
        Spacer(Modifier.height(18.dp))
        WrappedPopIn(active = active, delayMs = 140L, reduceAnimation = reduceAnimation) {
            Box(
                modifier = Modifier
                    .size(168.dp)
                    .shadow(22.dp, CircleShape, ambientColor = accent, spotColor = accent)
                    .border(3.dp, accent, CircleShape)
                    .padding(4.dp)
                    .clip(CircleShape),
            ) {
                if (top.artist.artworkUrl != null) {
                    AsyncImage(
                        model = top.artist.artworkUrl.artworkAt(CARD_ART_PX),
                        contentDescription = top.artist.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    InitialTile(top.artist.title, 168.dp, CircleShape)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        WrappedPopIn(active = active, delayMs = 240L, reduceAnimation = reduceAnimation) {
            Text(
                text = top.artist.title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.W900,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(16.dp))
        WrappedPopIn(active = active, delayMs = 320L, reduceAnimation = reduceAnimation) {
            WrappedGlassPanel(Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    WrappedRingGauge(
                        fraction = top.shareOfListening,
                        label = "$pct%",
                        accent = accent,
                        active = active,
                        reduceAnimation = reduceAnimation,
                        size = 68.dp,
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = formatListening(context, top.artist.ms),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.W900,
                            color = Color.White,
                        )
                        Text(
                            text = stringResource(R.string.wrapped_artist_share_detail, pct),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.75f),
                        )
                    }
                }
            }
        }
        top.signatureSong?.let { sig ->
            Spacer(Modifier.height(10.dp))
            WrappedPopIn(active = active, delayMs = 400L, reduceAnimation = reduceAnimation) {
                WrappedGlassPanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val shape = RoundedCornerShape(10.dp)
                        if (sig.song.thumbnailUrl != null) {
                            AsyncImage(
                                model = sig.song.thumbnailUrl.artworkAt(ROW_ART_PX),
                                contentDescription = sig.song.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(44.dp).clip(shape),
                            )
                        } else {
                            InitialTile(sig.song.title, 44.dp, shape)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.wrapped_signature_song_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.W800,
                            )
                            Text(
                                text = sig.song.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.W800,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "${sig.plays}×",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.W800,
                            color = Color.White.copy(alpha = 0.80f),
                        )
                    }
                }
            }
        }
    }
}

// ── 6. Top 5 Artists Podium + Rows ──────────────────────────────────────────

@Composable
private fun TopArtistsPodiumSlide(
    deck: WrappedDeck,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
) {
    val context = LocalContext.current
    val artists = remember(deck) { deck.summary.artists.take(5) }
    val leadMs = artists.firstOrNull()?.ms?.coerceAtLeast(1L) ?: 1L

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        WrappedPopIn(active = active, delayMs = 40L, reduceAnimation = reduceAnimation) {
            Text(
                text = stringResource(R.string.top_artists),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.W900,
                color = Color.White,
            )
        }
        Spacer(Modifier.height(16.dp))
        WrappedArtistPodium(
            topThree = artists.take(3),
            accent = accent,
            active = active,
            reduceAnimation = reduceAnimation,
            formatTime = { formatListening(context, it) },
        )
        val rest = artists.drop(3)
        if (rest.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rest.forEachIndexed { idx, artist ->
                    val rank = idx + 4
                    WrappedPopIn(
                        active = active,
                        delayMs = 380L + idx * 80L,
                        reduceAnimation = reduceAnimation,
                    ) {
                        WrappedArtworkListRow(
                            rank = rank,
                            title = artist.title,
                            subtitle = formatListening(context, artist.ms),
                            trailing = if (artist.plays > 0) "${artist.plays}×" else "",
                            artworkUrl = artist.artworkUrl,
                            circular = true,
                            share = (artist.ms.toFloat() / leadMs).coerceIn(0.10f, 1f),
                            accent = accent,
                            active = active,
                            reduceAnimation = reduceAnimation,
                        )
                    }
                }
            }
        }
    }
}

// ── 7. Top 5 Albums Showcase ────────────────────────────────────────────────

@Composable
private fun TopAlbumsSlide(
    deck: WrappedDeck,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
) {
    val context = LocalContext.current
    val albums = remember(deck) { deck.summary.albums.take(5) }
    val lead = albums.firstOrNull() ?: return
    val leadMs = lead.ms.coerceAtLeast(1L)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        WrappedPopIn(active = active, delayMs = 40L, reduceAnimation = reduceAnimation) {
            Text(
                text = stringResource(R.string.top_albums),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.W900,
                color = Color.White,
            )
        }
        Spacer(Modifier.height(14.dp))

        // Featured #1 album with spinning vinyl peek
        WrappedPopIn(active = active, delayMs = 120L, reduceAnimation = reduceAnimation) {
            WrappedGlassPanel(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WrappedVinylSpotlight(
                        artworkUrl = lead.artworkUrl,
                        title = lead.title,
                        accent = accent,
                        size = 86.dp,
                        spinning = active,
                        reduceAnimation = reduceAnimation,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "#1 ${stringResource(R.string.top_album)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.W800,
                            color = accent,
                        )
                        Text(
                            text = lead.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.W900,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = listOfNotNull(lead.subtitle, formatListening(context, lead.ms)).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.74f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        val rest = albums.drop(1)
        if (rest.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rest.forEachIndexed { idx, album ->
                    WrappedPopIn(
                        active = active,
                        delayMs = 220L + idx * 75L,
                        reduceAnimation = reduceAnimation,
                    ) {
                        WrappedArtworkListRow(
                            rank = idx + 2,
                            title = album.title,
                            subtitle = listOfNotNull(album.subtitle, formatListening(context, album.ms)).joinToString(" · "),
                            trailing = "",
                            artworkUrl = album.artworkUrl,
                            circular = false,
                            share = (album.ms.toFloat() / leadMs).coerceIn(0.10f, 1f),
                            accent = accent,
                            active = active,
                            reduceAnimation = reduceAnimation,
                        )
                    }
                }
            }
        }
    }
}

// ── 8. Listening Clock (24h Radial + Weekday/Weekend) ───────────────────────

@Composable
private fun ListeningClockSlide(
    deck: WrappedDeck,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
) {
    val context = LocalContext.current
    val peak = deck.summary.peakHour
    val (personaRes, personaIcon) = when (deck.clockPersona) {
        ClockPersona.EARLY_BIRD -> R.string.stats_persona_morning to Icons.Rounded.WbTwilight
        ClockPersona.AFTERNOON_GROOVER -> R.string.stats_persona_afternoon to Icons.Rounded.WbSunny
        ClockPersona.EVENING_LISTENER -> R.string.stats_persona_evening to Icons.Rounded.WbTwilight
        ClockPersona.NIGHT_OWL -> R.string.stats_persona_night to Icons.Rounded.NightsStay
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        WrappedPopIn(active = active, delayMs = 40L, reduceAnimation = reduceAnimation) {
            WrappedBadgePill(icon = personaIcon, text = stringResource(personaRes), accent = accent)
        }
        Spacer(Modifier.height(10.dp))
        WrappedPopIn(active = active, delayMs = 120L, reduceAnimation = reduceAnimation) {
            Text(
                text = peak?.let { stringResource(R.string.wrapped_clock_headline, formatHour(context, it)) }
                    ?: stringResource(R.string.stats_by_hour),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.W900,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(14.dp))
        WrappedPopIn(active = active, delayMs = 200L, reduceAnimation = reduceAnimation) {
            WrappedRadialClockChart(
                hours = deck.summary.hourOfDay,
                peakHour = peak,
                accent = accent,
                active = active,
                reduceAnimation = reduceAnimation,
            )
        }
        deck.weekdayWeekend?.let { split ->
            val wdPct = (split.weekdayFraction * 100f).roundToInt()
            val wePct = 100 - wdPct
            Spacer(Modifier.height(16.dp))
            WrappedPopIn(active = active, delayMs = 340L, reduceAnimation = reduceAnimation) {
                WrappedGlassPanel(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "${stringResource(R.string.wrapped_weekdays)} · $wdPct%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.W800,
                                color = Color.White,
                            )
                            Text(
                                text = "${stringResource(R.string.wrapped_weekends)} · $wePct%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.W800,
                                color = accent,
                            )
                        }
                        WrappedSegmentedBar(
                            slices = listOf(
                                WrappedSlice("Weekdays", split.weekdayFraction, Color.White.copy(alpha = 0.85f)),
                                WrappedSlice("Weekends", split.weekendFraction, accent),
                            ),
                            active = active,
                            reduceAnimation = reduceAnimation,
                        )
                    }
                }
            }
        }
    }
}

// ── 9. Year in Seasons / Monthly Soundtrack ─────────────────────────────────

@Composable
private fun MonthlySoundtrackSlide(
    deck: WrappedDeck,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
) {
    val context = LocalContext.current
    // Show up to the most recent 12 months in a crisp 2-column grid so all fit on 9:16 cleanly.
    val months = remember(deck) { deck.monthlySoundtrack.takeLast(12) }
    val rows = remember(months) { months.chunked(2) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        WrappedPopIn(active = active, delayMs = 40L, reduceAnimation = reduceAnimation) {
            Text(
                text = stringResource(R.string.wrapped_monthly_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.W900,
                color = Color.White,
            )
        }
        WrappedPopIn(active = active, delayMs = 100L, reduceAnimation = reduceAnimation) {
            Text(
                text = stringResource(R.string.wrapped_monthly_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f),
            )
        }
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEachIndexed { rowIdx, pair ->
                WrappedPopIn(
                    active = active,
                    delayMs = 140L + rowIdx * 65L,
                    reduceAnimation = reduceAnimation,
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { month ->
                            MonthTileCard(
                                month = month,
                                accent = accent,
                                timeText = formatListening(context, month.totalMs),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthTileCard(
    month: MonthSoundtrack,
    accent: Color,
    timeText: String,
    modifier: Modifier = Modifier,
) {
    val shortMonth = remember(month.month) { shortMonthLabel(month.month) }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.34f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shape = RoundedCornerShape(8.dp)
        if (month.artworkUrl != null) {
            AsyncImage(
                model = month.artworkUrl.artworkAt(ROW_ART_PX),
                contentDescription = month.topSongTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(38.dp).clip(shape),
            )
        } else {
            InitialTile(month.topArtist, 38.dp, shape)
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = shortMonth,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.W900,
                    color = accent,
                )
                Text(
                    text = "· $timeText",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.60f),
                    maxLines = 1,
                )
            }
            Text(
                text = month.topSongTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.W800,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = month.topArtist,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ── 10. Repeat Offender, Discovery vs. Comfort & Hidden Gem ─────────────────

@Composable
private fun RepeatAndDiscoverySlide(
    deck: WrappedDeck,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        WrappedPopIn(active = active, delayMs = 40L, reduceAnimation = reduceAnimation) {
            Text(
                text = stringResource(R.string.wrapped_habits_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.W900,
                color = Color.White,
            )
        }
        Spacer(Modifier.height(16.dp))

        // Repeat Offender spotlight
        deck.repeatOffender?.let { repeat ->
            WrappedPopIn(active = active, delayMs = 120L, reduceAnimation = reduceAnimation) {
                WrappedGlassPanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val shape = RoundedCornerShape(14.dp)
                        if (repeat.song.song.thumbnailUrl != null) {
                            AsyncImage(
                                model = repeat.song.song.thumbnailUrl.artworkAt(CARD_ART_PX),
                                contentDescription = repeat.song.song.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(shape),
                            )
                        } else {
                            InitialTile(repeat.song.song.title, 64.dp, shape)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.Repeat, null, tint = accent, modifier = Modifier.size(15.dp))
                                Text(
                                    text = stringResource(R.string.wrapped_repeat_offender),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.W800,
                                    color = accent,
                                )
                            }
                            Text(
                                text = repeat.song.song.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.W900,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (repeat.peakDayDate != null) {
                                    stringResource(
                                        R.string.wrapped_repeat_day_callout,
                                        repeat.peakDayPlays,
                                        formatDay(context, repeat.peakDayDate),
                                    )
                                } else {
                                    "${repeat.song.song.artist} · ${
                                        context.replayCount(repeat.peakDayPlays, R.plurals.replay_play_count)
                                    }"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Discovery vs. Comfort ratio
        deck.discoverySplit?.let { split ->
            val newPct = (split.discoveryFraction * 100f).roundToInt()
            val comfortPct = 100 - newPct
            WrappedPopIn(active = active, delayMs = 240L, reduceAnimation = reduceAnimation) {
                WrappedGlassPanel(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.wrapped_discovery_vs_comfort),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.W800,
                            color = Color.White,
                        )
                        WrappedSegmentedBar(
                            slices = listOf(
                                WrappedSlice("New", split.discoveryFraction, Color(0xFF4D96FF)),
                                WrappedSlice("Favorites", 1f - split.discoveryFraction, accent),
                            ),
                            active = active,
                            reduceAnimation = reduceAnimation,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = stringResource(R.string.wrapped_discovery_pct, newPct),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.W700,
                                color = Color(0xFF8EC5FF),
                            )
                            Text(
                                text = stringResource(R.string.wrapped_comfort_pct, comfortPct),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.W700,
                                color = accent,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Hidden Gem throwback card
        deck.hiddenGem?.let { gem ->
            WrappedPopIn(active = active, delayMs = 340L, reduceAnimation = reduceAnimation) {
                WrappedGlassPanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val shape = RoundedCornerShape(14.dp)
                        if (gem.song.song.thumbnailUrl != null) {
                            AsyncImage(
                                model = gem.song.song.thumbnailUrl.artworkAt(CARD_ART_PX),
                                contentDescription = gem.song.song.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(58.dp).clip(shape),
                            )
                        } else {
                            InitialTile(gem.song.song.title, 58.dp, shape)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.wrapped_hidden_gem),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.W800,
                                color = Color(0xFFFFD93D),
                            )
                            Text(
                                text = gem.song.song.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.W800,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(
                                    R.string.wrapped_hidden_gem_detail,
                                    fullMonthLabel(gem.peakMonth),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.76f),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── 11. Power-User Audio Stats & Milestones ─────────────────────────────────

@Composable
private fun AudioAndMilestonesSlide(
    deck: WrappedDeck,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
) {
    val context = LocalContext.current
    val tel = deck.telemetry
    val milestones = deck.milestones

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        WrappedPopIn(active = active, delayMs = 40L, reduceAnimation = reduceAnimation) {
            Text(
                text = stringResource(R.string.wrapped_audio_dna_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.W900,
                color = Color.White,
            )
        }
        Spacer(Modifier.height(14.dp))

        // 1. Audio Quality Breakdown donut (when quality telemetry is present)
        if (tel.totalQualityMs > 0L) {
            val totalQ = tel.totalQualityMs.toFloat()
            val slices = listOf(
                WrappedQualityTier.LOSSLESS to Pair(stringResource(R.string.wrapped_quality_lossless), Color(0xFFFFD93D)),
                WrappedQualityTier.DOLBY to Pair(stringResource(R.string.wrapped_quality_dolby), Color(0xFFC77DFF)),
                WrappedQualityTier.HIGH to Pair(stringResource(R.string.wrapped_quality_hq), Color(0xFF4D96FF)),
                WrappedQualityTier.STANDARD to Pair(stringResource(R.string.wrapped_quality_standard), Color.White.copy(alpha = 0.55f)),
            ).mapNotNull { (tier, meta) ->
                val ms = tel.qualityMs[tier] ?: 0L
                if (ms > 0L) WrappedSlice(meta.first, ms / totalQ, meta.second) else null
            }
            val topSlice = slices.maxByOrNull { it.fraction }
            WrappedPopIn(active = active, delayMs = 120L, reduceAnimation = reduceAnimation) {
                WrappedGlassPanel(Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        WrappedMultiDonut(
                            slices = slices,
                            centerText = topSlice?.let { "${(it.fraction * 100).roundToInt()}%\n${it.label}" } ?: "Hi-Fi",
                            active = active,
                            reduceAnimation = reduceAnimation,
                            size = 86.dp,
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.HighQuality, null, tint = Color(0xFFFFD93D), modifier = Modifier.size(16.dp))
                                Text(
                                    text = stringResource(R.string.wrapped_audio_quality_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.W800,
                                    color = Color.White,
                                )
                            }
                            slices.forEach { s ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(s.color))
                                    Text(
                                        text = "${s.label} · ${(s.fraction * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.82f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // 2. Source split bar (Library vs Radio vs Search vs Home)
        if (tel.totalSourceMs > 0L) {
            val totalS = tel.totalSourceMs.toFloat()
            val sourceColors = mapOf(
                WrappedPlaySource.LIBRARY to Pair(stringResource(R.string.wrapped_source_library), Color(0xFF6BCB77)),
                WrappedPlaySource.RADIO to Pair(stringResource(R.string.wrapped_source_radio), Color(0xFFFF6B6B)),
                WrappedPlaySource.SEARCH to Pair(stringResource(R.string.wrapped_source_search), Color(0xFF4D96FF)),
                WrappedPlaySource.HOME to Pair(stringResource(R.string.wrapped_source_home), Color(0xFFFFD93D)),
                WrappedPlaySource.EXPLORE to Pair(stringResource(R.string.wrapped_source_explore), Color(0xFFC77DFF)),
                WrappedPlaySource.LOCAL to Pair(stringResource(R.string.wrapped_source_local), Color(0xFF00D2D3)),
            )
            val sourceSlices = tel.sourceMs.entries
                .filter { it.value > 0L }
                .sortedByDescending { it.value }
                .take(4)
                .map { (src, ms) ->
                    val (lbl, col) = sourceColors.getValue(src)
                    WrappedSlice(lbl, ms / totalS, col)
                }
            if (sourceSlices.isNotEmpty()) {
                WrappedPopIn(active = active, delayMs = 200L, reduceAnimation = reduceAnimation) {
                    WrappedGlassPanel(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.wrapped_how_you_listen),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.W800,
                                color = Color.White,
                            )
                            WrappedSegmentedBar(
                                slices = sourceSlices,
                                active = active,
                                reduceAnimation = reduceAnimation,
                                height = 11.dp,
                            )
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                sourceSlices.take(3).forEach { s ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(s.color))
                                        Text(
                                            text = "${s.label} ${(s.fraction * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.80f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        // 3. Completion rate / Never Skipped + Sound Tweaks (EQ / Custom Speed)
        if (tel.averageCompletionRatio != null || tel.eqActiveMs > 0L || tel.customSpeedMs > 0L) {
            WrappedPopIn(active = active, delayMs = 280L, reduceAnimation = reduceAnimation) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    tel.averageCompletionRatio?.let { ratio ->
                        WrappedGlassPanel(Modifier.weight(1f)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.Verified, null, tint = Color(0xFF6BCB77), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${(ratio * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.W900,
                                        color = Color.White,
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.wrapped_completion_rate),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                )
                                milestones.neverSkippedSong?.let { ns ->
                                    Text(
                                        text = stringResource(R.string.wrapped_never_skipped, ns.song.title),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.W700,
                                        color = Color(0xFF6BCB77),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    if (tel.eqActiveMs > 0L || tel.customSpeedMs > 0L) {
                        WrappedGlassPanel(Modifier.weight(1f)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(
                                        imageVector = if (tel.eqActiveMs >= tel.customSpeedMs) Icons.Rounded.Equalizer else Icons.Rounded.Speed,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = formatListening(context, maxOf(tel.eqActiveMs, tel.customSpeedMs)),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.W900,
                                        color = Color.White,
                                    )
                                }
                                Text(
                                    text = tel.topEqLabel?.let { stringResource(R.string.wrapped_top_eq_label, it) }
                                        ?: stringResource(R.string.wrapped_sound_tweaks_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.75f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // 4. Milestones row: Unique counts + Shortest vs. Longest Track
        WrappedPopIn(active = active, delayMs = 340L, reduceAnimation = reduceAnimation) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WrappedMiniStatCard(grouped(deck.summary.distinctSongs.toLong()), stringResource(R.string.songs), Modifier.weight(1f))
                    WrappedMiniStatCard(grouped(deck.summary.distinctArtists.toLong()), stringResource(R.string.artists), Modifier.weight(1f))
                    WrappedMiniStatCard(grouped(deck.summary.distinctAlbums.toLong()), stringResource(R.string.albums), Modifier.weight(1f))
                }
                if (milestones.shortestTrack != null && milestones.longestTrack != null) {
                    WrappedGlassPanel(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "${stringResource(R.string.wrapped_shortest_track)} · ${formatDurationClock(milestones.shortestDurationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.W800,
                                )
                                Text(
                                    text = milestones.shortestTrack.song.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.W700,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "${stringResource(R.string.wrapped_longest_track)} · ${formatDurationClock(milestones.longestDurationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFD93D),
                                    fontWeight = FontWeight.W800,
                                )
                                Text(
                                    text = milestones.longestTrack.song.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.W700,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── 12. Finale Bento Summary + Export + One-Tap Top 50 Playlist ─────────────

@Composable
private fun FinaleBentoSlide(
    deck: WrappedDeck,
    holder: String,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
    playlistSaved: Boolean,
    onShareBento: () -> Unit,
    onCreateTop50Playlist: () -> Unit,
) {
    val context = LocalContext.current
    val summary = deck.summary
    val personaRes = when (deck.clockPersona) {
        ClockPersona.EARLY_BIRD -> R.string.stats_persona_morning
        ClockPersona.AFTERNOON_GROOVER -> R.string.stats_persona_afternoon
        ClockPersona.EVENING_LISTENER -> R.string.stats_persona_evening
        ClockPersona.NIGHT_OWL -> R.string.stats_persona_night
    }

    Box(Modifier.fillMaxSize()) {
        WrappedConfettiOverlay(active = active, reduceAnimation = reduceAnimation)

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
        ) {
            // Bento Summary Card preview
            WrappedPopIn(active = active, delayMs = 60L, reduceAnimation = reduceAnimation) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.62f),
                                    Color.Black.copy(alpha = 0.44f),
                                ),
                            ),
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(24.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.dial_wrapped).uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.W900,
                                color = accent,
                                letterSpacing = 1.2.sp,
                            )
                            Text(
                                text = listOfNotNull(
                                    summary.localizedLabel(context),
                                    holder.takeIf { it.isNotBlank() },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = grouped(summary.minutes),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.W900,
                                color = Color.White,
                            )
                            Text(
                                text = stringResource(R.string.minutes_listened).lowercase(Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.68f),
                            )
                        }
                    }

                    // 2-column Top 5 Artists + Top 5 Songs with real avatars & covers
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = stringResource(R.string.top_artists),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.W800,
                                color = accent,
                            )
                            summary.artists.take(5).forEachIndexed { idx, artist ->
                                BentoTinyRow(
                                    rank = idx + 1,
                                    label = artist.title,
                                    artworkUrl = artist.artworkUrl,
                                    circular = true,
                                )
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = stringResource(R.string.top_songs),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.W800,
                                color = accent,
                            )
                            summary.songs.take(5).forEachIndexed { idx, song ->
                                BentoTinyRow(
                                    rank = idx + 1,
                                    label = song.song.title,
                                    artworkUrl = song.song.thumbnailUrl,
                                    circular = false,
                                )
                            }
                        }
                    }

                    // Standout personality badge footer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(personaRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.W800,
                            color = Color.White,
                        )
                        Text(
                            text = "${grouped(summary.totalPlays.toLong())} ${stringResource(R.string.stats_plays).lowercase(Locale.getDefault())}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.W700,
                            color = accent,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Interactive finale buttons (Share 9:16 / 1:1 + One-Tap Top 50 Playlist)
            WrappedPopIn(active = active, delayMs = 240L, reduceAnimation = reduceAnimation) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val shareDent = rememberPressDent()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressSink(shareDent)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .clickable(
                                interactionSource = shareDent.interactions,
                                indication = null,
                                onClick = onShareBento,
                            )
                            .pressShade(shareDent)
                            .padding(vertical = 13.dp, horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.IosShare, null, tint = Color.Black, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.wrapped_share_card),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.W900,
                            color = Color.Black,
                        )
                    }

                    if (deck.top50Songs.isNotEmpty()) {
                        val playlistDent = rememberPressDent()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressSink(playlistDent)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (playlistSaved) Color(0xFF2E7D32).copy(alpha = 0.85f)
                                    else accent.copy(alpha = 0.28f),
                                )
                                .border(
                                    1.dp,
                                    if (playlistSaved) Color(0xFF6BCB77) else Color.White.copy(alpha = 0.28f),
                                    RoundedCornerShape(16.dp),
                                )
                                .clickable(
                                    enabled = !playlistSaved,
                                    interactionSource = playlistDent.interactions,
                                    indication = null,
                                    onClick = onCreateTop50Playlist,
                                )
                                .pressShade(playlistDent)
                                .padding(vertical = 13.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            AnimatedContent(
                                targetState = playlistSaved,
                                transitionSpec = {
                                    (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.85f)) togetherWith
                                        fadeOut(tween(120))
                                },
                                label = "playlistBtn",
                            ) { saved ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (saved) Icons.Rounded.Check else Icons.Rounded.PlaylistAdd,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(
                                            if (saved) R.string.wrapped_playlist_created
                                            else R.string.wrapped_create_top50_playlist,
                                            deck.top50Songs.size,
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.W800,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Shared Slide Sub-Components ─────────────────────────────────────────────

@Composable
private fun BentoTinyRow(rank: Int, label: String, artworkUrl: String?, circular: Boolean) {
    val shape = if (circular) CircleShape else RoundedCornerShape(4.dp)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "$rank",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.W800,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.width(12.dp),
        )
        if (artworkUrl != null) {
            AsyncImage(
                model = artworkUrl.artworkAt(ROW_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(20.dp).clip(shape),
            )
        } else {
            InitialTile(label, 20.dp, shape)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.W700,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun WrappedArtworkListRow(
    rank: Int,
    title: String,
    subtitle: String,
    trailing: String,
    artworkUrl: String?,
    circular: Boolean,
    share: Float,
    accent: Color,
    active: Boolean,
    reduceAnimation: Boolean,
) {
    val shape = if (circular) CircleShape else RoundedCornerShape(10.dp)
    val bar = remember(title, share) { Animatable(if (reduceAnimation) share else 0f) }
    LaunchedEffect(active, share, reduceAnimation) {
        if (!active) return@LaunchedEffect
        if (reduceAnimation) {
            bar.snapTo(share)
        } else {
            bar.snapTo(0f)
            bar.animateTo(share, spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessLow))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.34f))
            .border(
                width = 1.dp,
                color = if (rank == 1) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp),
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$rank",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.W900,
            color = if (rank == 1) accent else Color.White.copy(alpha = 0.58f),
            modifier = Modifier.width(22.dp),
        )
        if (artworkUrl != null) {
            AsyncImage(
                model = artworkUrl.artworkAt(ROW_ART_PX),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(46.dp).clip(shape),
            )
        } else {
            InitialTile(title, 46.dp, shape)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.W800,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.14f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(bar.value.coerceIn(0.04f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (rank == 1) accent else Color.White.copy(alpha = 0.78f)),
                )
            }
        }
        if (trailing.isNotBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.W800,
                color = if (rank == 1) accent else Color.White.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun WrappedBadgePill(icon: ImageVector, text: String, accent: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.42f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(15.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.W800,
            color = Color.White,
            letterSpacing = 0.6.sp,
        )
    }
}

@Composable
private fun WrappedGlassPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.36f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        content()
    }
}

@Composable
private fun WrappedMiniStatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.36f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.W900,
            color = Color.White,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.70f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun formatIsoOrMonth(context: android.content.Context, raw: String): String =
    if (raw.length == 7) fullMonthLabel(raw) else formatDay(context, raw)

private fun shortMonthLabel(ym: String): String = runCatching {
    YearMonth.parse(ym).format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault()))
}.getOrDefault(ym)

private fun fullMonthLabel(ym: String): String = runCatching {
    YearMonth.parse(ym).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
        .replaceFirstChar { it.titlecase(Locale.getDefault()) }
}.getOrDefault(ym)

private fun formatDurationClock(ms: Long): String {
    val totalSec = (ms / 1_000L).coerceAtLeast(0L)
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%d:%02d", m, s)
}
