package com.sudhanshu.musicpaglu.ui.screens

import com.sudhanshu.musicpaglu.ui.components.cardPress
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.sudhanshu.musicpaglu.ui.components.pageAccent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import com.sudhanshu.musicpaglu.data.OfflinePlaylists
import com.sudhanshu.musicpaglu.data.AppUpdateChecker
import com.sudhanshu.musicpaglu.ui.components.squareglass.rememberGlassPressState
import com.sudhanshu.musicpaglu.ui.components.squareglass.glassGlowColor
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.AlbumArtChoices
import com.sudhanshu.musicpaglu.data.LibraryArtists
import com.sudhanshu.musicpaglu.data.LibraryDuplicates
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.hasYouTubeId
import com.sudhanshu.musicpaglu.data.canvas.AppleArtistArtRepository
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.CARD_ART_PX
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.LibrarySource
import com.sudhanshu.musicpaglu.data.stats.ListeningStats
import com.sudhanshu.musicpaglu.data.stats.ReplayPeriod
import com.sudhanshu.musicpaglu.ui.components.LIBRARY_GRID_SPACING
import com.sudhanshu.musicpaglu.ui.components.MessageState
import com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER
import com.sudhanshu.musicpaglu.ui.components.PopupLayer
import com.sudhanshu.musicpaglu.ui.components.PullToRefresh
import com.sudhanshu.musicpaglu.ui.components.ShimmerBox
import com.sudhanshu.musicpaglu.ui.components.SQUARE_LOGO_ASPECT
import com.sudhanshu.musicpaglu.ui.components.LogoPullHaptics
import com.sudhanshu.musicpaglu.ui.components.SquareLogo
import com.sudhanshu.musicpaglu.ui.components.TopBarContentHeight
import com.sudhanshu.musicpaglu.ui.components.glassContentColor
import com.sudhanshu.musicpaglu.ui.components.isGlassSupported
import com.sudhanshu.musicpaglu.ui.components.glassMenu
import com.sudhanshu.musicpaglu.ui.components.longPressMenuClickable
import com.sudhanshu.musicpaglu.ui.components.popupSurface
import com.sudhanshu.musicpaglu.ui.components.thumbnailBorder
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.random.Random
import com.sudhanshu.musicpaglu.ui.components.groupedRow
import com.sudhanshu.musicpaglu.ui.components.menuSegmentBreak

/**
 * The Library tab, laid out after Apple Music's: "Library" with the picked
 * library's mark beside it, a 3×2 grid of things to go back to, the menu —
 * Playlists, Artists, Albums, Songs, and whichever extra folders
 * ([extraLinks]) are set up — then rows of songs and cards ([feed]'s rows).
 *
 * Which library everything here reads from is [source]: YouTube Music, the
 * device, or both, picked from the top bar's "…" menu ([LibraryMenu]).
 * [feed] is dealt by [dealLibraryFeed] and only dealt again on a pull.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryHomeScreen(
    source: LibrarySource,
    signedIn: Boolean,
    /** Null while it is being dealt. */
    feed: LibraryFeed?,
    accent: Color,
    listState: LazyListState,
    currentSong: Song?,
    onSuggestionClick: (LibrarySuggestion, String) -> Unit,
    onSuggestionLongPress: (LibrarySuggestion) -> Unit,
    onSongClick: (List<Song>, Int, String) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenArtists: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenSongs: () -> Unit,
    extraLinks: List<LibraryLink>,
    onLinkClick: (ShelfItem) -> Unit,
    onSignIn: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    // The heading sits level with the top bar's buttons, the way Apple Music's
    // does, rather than under them: the bar has nothing at its leading end on
    // this page, so the space is the heading's.
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    PullToRefresh(
        refreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = statusBar, bottom = contentPadding.calculateBottomPadding()),
        ) {
            // The heading's place. The heading itself is pinned over the
            // page, above the blur at the top of the screen: see TabHeading.
            item(key = "heading") {
                Spacer(Modifier.fillMaxWidth().height(TAB_HEADING_HEIGHT))
            }
            item(key = "suggestions") {
                SuggestionGrid(
                    suggestions = feed?.suggestions,
                    onClick = { onSuggestionClick(it, "") },
                    onLongPress = onSuggestionLongPress,
                )
            }
            item(key = "music_paglu_update_banner") {
                val updateInfo by AppUpdateChecker.available.collectAsStateWithLifecycle()
                val info = updateInfo
                if (info != null) {
                    val uShape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PAGE_GUTTER, vertical = 4.dp)
                            .clip(uShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.26f),
                                        Color(0xFF00E5FF).copy(alpha = 0.16f),
                                    ),
                                ),
                            )
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                shape = uShape,
                            )
                            .clickable { onLinkClick(ShelfItem(title = "Update v${info.version}", subtitle = info.releaseUrl, thumbnailUrl = null, videoId = null, browseId = "action:update")) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Update Available · v${info.version}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                            )
                            Text(
                                text = "Tap to view release on Music Paglu GitHub",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            item(key = "music_paglu_liked_card") {
                val offlinePlaylists by OfflinePlaylists.playlists.collectAsStateWithLifecycle()
                val likedCount = offlinePlaylists.firstOrNull { it.isLiked }?.songs?.size ?: 0
                val press = rememberGlassPressState()
                val isLight = MaterialTheme.colorScheme.surface.red * 0.299f + MaterialTheme.colorScheme.surface.green * 0.587f + MaterialTheme.colorScheme.surface.blue * 0.114f > 0.5f
                val glow = glassGlowColor(lightPage = isLight)
                val likedShape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
                val likedBrowseItem = remember(likedCount) {
                    ShelfItem(
                        title = "Liked Songs",
                        subtitle = if (likedCount == 1) "1 song" else "$likedCount songs",
                        thumbnailUrl = null,
                        videoId = null,
                        browseId = OfflinePlaylists.PREFIX + OfflinePlaylists.LIKED_ID,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PAGE_GUTTER, vertical = 8.dp)
                        .then(press.gestureModifier)
                        .graphicsLayer { press.applyTo(this) }
                        .clip(likedShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFFE91E63).copy(alpha = 0.24f),
                                    Color(0xFF7C4DFF).copy(alpha = 0.20f),
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                ),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFFFF6090).copy(alpha = 0.55f),
                                    Color(0xFFB388FF).copy(alpha = 0.35f),
                                ),
                            ),
                            shape = likedShape,
                        )
                        .then(press.glowModifier(glow))
                        .clickable { onLinkClick(likedBrowseItem) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFFFF2A7F), Color(0xFF7B2FF7)),
                                ),
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Liked Songs",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Liked Songs",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                        )
                        Text(
                            text = if (likedCount == 0) "Tap ♥ on any song to save here"
                                else if (likedCount == 1) "1 liked song"
                                else "$likedCount liked songs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            item(key = "menu") {
                val rows = buildList<MenuRow> {
                    add(MenuRow(stringResource(R.string.playlists), Icons.AutoMirrored.Rounded.QueueMusic, onClick = onOpenPlaylists))
                    add(MenuRow(stringResource(R.string.artists), Icons.Rounded.Mic, onClick = onOpenArtists))
                    add(MenuRow(stringResource(R.string.albums), Icons.Rounded.Album, onClick = onOpenAlbums))
                    add(MenuRow(stringResource(R.string.songs), Icons.Rounded.MusicNote, onClick = onOpenSongs))
                    extraLinks.forEach { link ->
                        add(MenuRow(link.item.title, link.icon, onClick = { onLinkClick(link.item) }))
                    }
                }
                LibraryMenuRows(rows = rows, accent = accent)
            }
            if (!signedIn && source == LibrarySource.YOUTUBE_MUSIC) {
                item(key = "sign_in") {
                    MessageState(
                        message = stringResource(R.string.library_sign_in_description),
                        actionLabel = stringResource(R.string.sign_in),
                        onAction = onSignIn,
                    )
                }
            }
            feed?.rows?.forEachIndexed { index, row ->
                item(key = "row:$index:${row.title}") {
                    FeedRow(
                        row = row,
                        currentSong = currentSong,
                        onSongClick = { songs, at -> onSongClick(songs, at, row.title) },
                        onSongLongPress = onSongLongPress,
                        onItemClick = { onSuggestionClick(it, row.title) },
                        onItemLongPress = onSuggestionLongPress,
                    )
                }
            }
        }
    }
}

/**
 * "Library", larger than a section title, with the picked library's mark
 * before it. Pulled down, the mark gives way to the app's own square logo
 * lighting up row by row, and spinning while the refresh runs — the same
 * thing Home's mark does.
 */
@Composable
internal fun LibraryHeading(
    source: LibrarySource,
    accent: Color,
    refreshing: Boolean,
    pullFraction: () -> Float,
    /** The words beside the mark: "Library", or the Playlists page's own. */
    title: String = stringResource(R.string.library),
) {
    Box(Modifier.fillMaxWidth()) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .height(TopBarContentHeight)
            // Clear of the "…" button and account photo at the other end.
            .padding(start = PAGE_GUTTER, end = 120.dp),
    ) {
        // The Google theme: Material 3's indicator shows the pull (see [MarkPull]); the mark holds still.
        val handsOff = com.sudhanshu.musicpaglu.ui.components.MarkPull.handsOff
        if (!handsOff) LogoPullHaptics(refreshing = refreshing, pullFraction = pullFraction)
        val pulling = !handsOff && (refreshing || pullFraction() > 0.02f)
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp)) {
            AnimatedContent(
                targetState = pulling || source == LibrarySource.ALL,
                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(160)) },
                label = "libraryMark",
            ) { dial ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp)) {
                    if (dial) {
                        SquareLogo(
                            color = accent,
                            refreshing = refreshing,
                            pullFraction = pullFraction,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(SQUARE_LOGO_ASPECT),
                        )
                    } else {
                        LibrarySourceIcon(source = source, tint = accent, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            fontSize = (MaterialTheme.typography.headlineLarge.fontSize.value + 2f).sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    // The Google theme: Material 3's indicator for the pull, over the heading, below the bar.
    com.sudhanshu.musicpaglu.ui.components.MarkPull.indicator?.invoke(
        refreshing,
        pullFraction,
        TopBarContentHeight + 6.dp,
        Modifier.align(Alignment.TopCenter),
    )
    }
}

// ── The grid ────────────────────────────────────────────────────────────────

/**
 * One card the Library deals: an album, playlist or artist page, one of the
 * device's albums or artists ([songs] with [groupType]), or a station — a
 * YouTube Music radio off [seed], or a mix played from [songs].
 */
data class LibrarySuggestion(
    val item: ShelfItem,
    val round: Boolean = false,
    val radio: Boolean = false,
    val seed: Song? = null,
    val songs: List<Song>? = null,
    val groupType: BrowseType? = null,
) {
    val key: String get() = item.browseId ?: item.videoId ?: (item.title + "\u0000" + item.subtitle)
}

private const val GRID_COLUMNS = 3
private const val GRID_ROWS = 2
private const val GRID_SIZE = GRID_COLUMNS * GRID_ROWS

@Composable
private fun SuggestionGrid(
    suggestions: List<LibrarySuggestion>?,
    onClick: (LibrarySuggestion) -> Unit,
    onLongPress: (LibrarySuggestion) -> Unit,
) {
    val cards = rememberCardsWithPictures(suggestions)
    // Nothing played yet and nothing saved: no grid at all, rather than six
    // grey squares that never fill in.
    if (cards != null && cards.isEmpty()) return
    val still by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER)
            .padding(top = 4.dp, bottom = 10.dp),
    ) {
        val cell = (maxWidth - LIBRARY_GRID_SPACING * (GRID_COLUMNS - 1)) / GRID_COLUMNS
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            for (row in 0 until GRID_ROWS) {
                Row(horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING)) {
                    for (column in 0 until GRID_COLUMNS) {
                        val index = row * GRID_COLUMNS + column
                        SwappingSlot(
                            slot = GridSlot(loading = cards == null, card = cards?.getOrNull(index)),
                            index = index,
                            width = cell,
                            still = still,
                            onClick = onClick,
                            onLongPress = onLongPress,
                        )
                    }
                }
            }
        }
    }
}

/**
 * [cards], held back a moment when they replace cards already up, until the
 * new ones' pictures are read: the swap then brings in pictures, not grey
 * squares.
 */
@Composable
private fun rememberCardsWithPictures(cards: List<LibrarySuggestion>?): List<LibrarySuggestion>? {
    var shown by remember { mutableStateOf(cards) }
    val context = LocalContext.current
    LaunchedEffect(cards) {
        val old = shown
        if (!old.isNullOrEmpty() && !cards.isNullOrEmpty()) {
            val held = old.mapTo(HashSet()) { it.item.thumbnailUrl }
            withTimeoutOrNull(PICTURE_WAIT_MS) {
                coroutineScope {
                    cards.filter { it.item.thumbnailUrl !in held }.forEach { card ->
                        launch {
                            SingletonImageLoader.get(context).execute(
                                ImageRequest.Builder(context)
                                    .data(card.item.thumbnailUrl.artworkAt(CARD_ART_PX))
                                    .build(),
                            )
                        }
                    }
                }
            }
        }
        shown = cards
    }
    return shown
}

private const val PICTURE_WAIT_MS = 1_200L

/** What one of the grid's six places holds: a card, a grey square while the cards are dealt, or nothing. */
private data class GridSlot(val loading: Boolean, val card: LibrarySuggestion?)

private const val SWAP_OUT_MS = 180
private const val SWAP_IN_MS = 360

/** How long after the one before it each place starts its swap. */
private const val SWAP_STAGGER_MS = 60

/**
 * One place in the grid. A new card there fades and grows in as the old one
 * shrinks away, each place a moment after the one before it. The same card
 * dealt again stays as it is.
 */
@Composable
private fun SwappingSlot(
    slot: GridSlot,
    index: Int,
    width: Dp,
    still: Boolean,
    onClick: (LibrarySuggestion) -> Unit,
    onLongPress: (LibrarySuggestion) -> Unit,
) {
    AnimatedContent(
        targetState = slot,
        contentKey = { it.card?.key ?: it.loading },
        transitionSpec = {
            if (still) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val wait = index * SWAP_STAGGER_MS
                val arrive = wait + SWAP_OUT_MS / 2
                (
                    fadeIn(tween(SWAP_IN_MS, delayMillis = arrive)) +
                        scaleIn(tween(SWAP_IN_MS, delayMillis = arrive, easing = FastOutSlowInEasing), initialScale = .8f)
                    ).togetherWith(
                    fadeOut(tween(SWAP_OUT_MS, delayMillis = wait)) +
                        scaleOut(tween(SWAP_OUT_MS, delayMillis = wait), targetScale = .88f),
                ).using(SizeTransform(clip = false))
            }
        },
        modifier = Modifier.width(width),
        label = "librarySlot",
    ) { shown ->
        val card = shown.card
        when {
            card != null -> SuggestionCard(card, width, centered = true, onClick, onLongPress)
            shown.loading -> CardPlaceholder(width)
            else -> Spacer(Modifier.width(width))
        }
    }
}

@Composable
private fun SuggestionCard(
    suggestion: LibrarySuggestion,
    width: Dp,
    centered: Boolean,
    onClick: (LibrarySuggestion) -> Unit,
    onLongPress: (LibrarySuggestion) -> Unit,
) {
    val shape = if (suggestion.round) CircleShape else RoundedCornerShape(10.dp)
    // Its page grows out of its picture, as a dial tile's does: not a
    // station's, which plays where it is.
    val launch = rememberCardLaunch(
        opens = cardLaunchKey(suggestion.item.browseId, suggestion.item.videoId).takeUnless { suggestion.radio },
        thumbnailUrl = suggestion.item.thumbnailUrl,
        corner = if (suggestion.round) ROUND_CARD_CORNER else 10.dp,
    )
    Column(
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        modifier = Modifier
            .width(width)
            // The press rounded, with a margin all round: see [cardPress].
            .cardPress(
                Modifier.longPressMenuClickable(
                    onClick = launching(launch) { onClick(suggestion) },
                    onLongClick = { onLongPress(suggestion) },
                ),
            ),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .launchArt(launch)
                    .clip(shape)
                    .thumbnailBorder(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AsyncImage(
                    model = suggestion.item.thumbnailUrl.artworkAt(CARD_ART_PX),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onState = { launch?.shows(it) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (suggestion.radio) RadioBadge(Modifier.align(Alignment.BottomEnd))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = suggestion.item.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!centered && suggestion.item.subtitle.isNotBlank()) {
            Text(
                text = com.sudhanshu.musicpaglu.ui.components.OwnerMask.hide(suggestion.item.subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The mark on a station's card, in its bottom corner: it plays, it doesn't open. */
@Composable
private fun RadioBadge(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .padding(5.dp)
            .size(22.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = .55f)),
    ) {
        Icon(
            Icons.Rounded.Radio,
            contentDescription = stringResource(R.string.library_radio),
            tint = Color.White,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun CardPlaceholder(width: Dp) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(width),
    ) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            shape = RoundedCornerShape(10.dp),
        )
        Spacer(Modifier.height(6.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Invisible single-line Text guarantees the exact same pixel height
            // as SuggestionCard's title across all fonts and font scales.
            Text(
                text = " ",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                color = Color.Transparent,
            )
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(14.dp),
                shape = RoundedCornerShape(4.dp),
            )
        }
    }
}

// ── The menu ────────────────────────────────────────────────────────────────

private class MenuRow(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

private val MENU_ICON_SIZE = 26.dp
private val MENU_ICON_GAP = 16.dp

/** Icon, name, chevron, hairlines between — the rows under the grid. */
@Composable
private fun LibraryMenuRows(rows: List<MenuRow>, accent: Color) {
    val haptics = com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics()
    Column(Modifier.padding(top = 4.dp, bottom = 18.dp)) {
        rows.forEachIndexed { index, row ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clickable {
                        haptics.play(com.sudhanshu.musicpaglu.ui.haptics.Haptic.Tap)
                        row.onClick()
                    }
                    .padding(horizontal = PAGE_GUTTER),
            ) {
                Icon(
                    imageVector = row.icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(MENU_ICON_SIZE),
                )
                Spacer(Modifier.width(MENU_ICON_GAP))
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = BitChordIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .6f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

// ── The rows ────────────────────────────────────────────────────────────────

/** One row under the menu: songs to play ([songs]), or cards to open or play ([items]). */
class LibraryFeedRow(
    val title: String,
    val songs: List<Song> = emptyList(),
    val items: List<LibrarySuggestion> = emptyList(),
)

/** Everything [LibraryHomeScreen] deals: the grid's six, and the rows under the menu. */
class LibraryFeed(
    val source: LibrarySource,
    val suggestions: List<LibrarySuggestion>,
    val rows: List<LibraryFeedRow>,
) {
    /**
     * Returns a copy of this feed with the "Recently added" row built from
     * [songs] (replacing any existing one at the head of [rows]) without
     * disturbing the header [suggestions] already on screen.
     */
    fun withRecentlyAdded(songs: List<Song>, recentlyAddedLabel: String): LibraryFeed {
        val recent = recentlyAddedSongs(source, songs)
        if (recent.isEmpty()) return this
        val rest = rows.filterNot { it.title == recentlyAddedLabel }
        return LibraryFeed(source, suggestions, listOf(LibraryFeedRow(recentlyAddedLabel, songs = recent)) + rest)
    }
}

private val FEED_CARD_WIDTH = 140.dp

@Composable
private fun FeedRow(
    row: LibraryFeedRow,
    currentSong: Song?,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onItemClick: (LibrarySuggestion) -> Unit,
    onItemLongPress: (LibrarySuggestion) -> Unit,
) {
    Column(Modifier.padding(bottom = 22.dp)) {
        Text(
            text = row.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = PAGE_GUTTER).padding(bottom = 10.dp),
        )
        // Back where it was scrolled to when one of its cards' pages closes,
        // for the page to land on the card.
        val rowState = rememberLaunchRowState(row.title)
        val launchRow = remember(row.title, rowState) { LaunchRow(row.title, rowState) }
        CompositionLocalProvider(LocalLaunchRow provides launchRow) {
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
        ) {
            if (row.songs.isNotEmpty()) {
                itemsIndexed(row.songs, key = { index, song -> "${song.videoId}:$index" }) { index, song ->
                    SongCard(
                        song = song,
                        current = currentSong?.videoId == song.videoId,
                        onClick = { onSongClick(row.songs, index) },
                        onLongPress = { onSongLongPress(song) },
                    )
                }
            } else {
                itemsIndexed(row.items, key = { index, item -> "${item.key}:$index" }) { _, item ->
                    SuggestionCard(item, FEED_CARD_WIDTH, centered = false, onItemClick, onItemLongPress)
                }
            }
        }
        }
    }
}

@Composable
private fun SongCard(song: Song, current: Boolean, onClick: () -> Unit, onLongPress: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        Modifier
            .width(FEED_CARD_WIDTH)
            // The press rounded, with a margin all round: see [cardPress].
            .cardPress(Modifier.longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .thumbnailBorder(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AsyncImage(
                model = song.thumbnailUrl.artworkAt(CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ── The "…" menu ────────────────────────────────────────────────────────────

/**
 * What the Library's "…" button opens, on a liquid-glass panel that grows out
 * of it: which library the page reads — YouTube Music, Local (the device's
 * files and the downloads) or All — and the listening history. The pick is
 * remembered for next time.
 */
@Composable
fun LibraryMenu(
    visible: Boolean,
    selected: LibrarySource,
    signedIn: Boolean,
    hazeState: HazeState,
    accent: Color,
    onSelect: (LibrarySource) -> Unit,
    onOpenHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Plex is offered once a server and its music library are chosen, in Accounts.
    val plex by com.sudhanshu.musicpaglu.data.plex.PlexStore.choice.collectAsStateWithLifecycle()
    // Jellyfin likewise, once signed in.
    val jellyfin by com.sudhanshu.musicpaglu.data.jellyfin.JellyfinStore.choice.collectAsStateWithLifecycle()
    GlassMenuPanel(visible = visible, hazeState = hazeState, onDismiss = onDismiss) {
        MenuHeading(stringResource(R.string.choose_library))
        LibrarySource.entries.filter {
            it == selected ||
                when (it) {
                    LibrarySource.PLEX -> plex != null
                    LibrarySource.JELLYFIN -> jellyfin != null
                    else -> true
                }
        }.forEach { source ->
            SourceMenuRow(
                icon = {
                    LibrarySourceIcon(
                        source = source,
                        tint = if (source == selected) accent else LocalContentColor.current,
                        modifier = Modifier.size(26.dp),
                    )
                },
                label = source.label(),
                subtitle = if (source == LibrarySource.PLEX) {
                    plex?.serverName ?: stringResource(R.string.plex_library_subtitle)
                } else if (source == LibrarySource.JELLYFIN) {
                    jellyfin?.serverName ?: stringResource(R.string.jellyfin_library_subtitle)
                } else {
                    stringResource(
                        when (source) {
                            LibrarySource.YOUTUBE_MUSIC -> if (signedIn) {
                                R.string.library_source_youtube_music_subtitle
                            } else {
                                R.string.library_source_youtube_music_signed_out
                            }
                            LibrarySource.LOCAL -> R.string.library_source_local_subtitle
                            LibrarySource.ALL, LibrarySource.PLEX, LibrarySource.JELLYFIN -> R.string.library_source_all_subtitle
                        },
                    )
                },
                selected = source == selected,
                accent = accent,
                onClick = { onSelect(source) },
            )
        }
        // Grouped (the Google theme), the gap between groups is the break.
        if (com.sudhanshu.musicpaglu.ui.components.LocalSegmentGroups.current != null) {
            com.sudhanshu.musicpaglu.ui.components.IosMenuSeparator()
        } else {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = LocalContentColor.current.copy(alpha = .2f),
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .groupedRow()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onOpenHistory)
                .padding(start = 18.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(14.dp))
            Text(stringResource(R.string.view_song_history), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** A library to pick in a filter menu: its mark, name and a line about it, with a check on the one picked. */
@Composable
internal fun SourceMenuRow(
    icon: @Composable () -> Unit,
    label: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .groupedRow()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f, fill = false).padding(end = 16.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LocalContentColor.current.copy(alpha = .7f),
            )
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(22.dp)) {
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent)
            }
        }
    }
}

/**
 * A short list to pick one of — a sort order — on the same glass as
 * [LibraryMenu], the pick marked in the playing song's colour.
 */
@Composable
fun LibraryChoiceMenu(
    visible: Boolean,
    title: String?,
    options: List<String>,
    selected: Int,
    hazeState: HazeState,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = pageAccent()
    GlassMenuPanel(visible = visible, hazeState = hazeState, onDismiss = onDismiss) {
        if (title != null) MenuHeading(title)
        options.forEachIndexed { index, label ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .groupedRow()
                    .heightIn(min = 46.dp)
                    .clickable(role = Role.Button) { onSelect(index) }
                    .padding(start = 20.dp, end = 18.dp, top = 8.dp, bottom = 8.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (index == selected) accent else LocalContentColor.current,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 20.dp),
                )
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(22.dp)) {
                    if (index == selected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.selected),
                            tint = accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MenuHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = LocalContentColor.current.copy(alpha = .6f),
        // A heading starts a group of its own in a grouped panel.
        modifier = Modifier
            .menuSegmentBreak()
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 4.dp),
    )
}

/**
 * The card the Library's menus open on: liquid glass where the device draws
 * it, the app's frosted popup otherwise, grown out of the top bar's right end
 * where the buttons that open them sit.
 */
@Composable
internal fun GlassMenuPanel(
    visible: Boolean,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.extraLarge
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val glass = isGlassSupported() && !reduceDynamicBlur
    // The bar's pill of buttons turns into the card; see [PopupLayer].
    PopupLayer(
        visible = visible,
        onDismiss = onDismiss,
        shape = shape,
        contentColor = if (glass) glassContentColor() else MaterialTheme.colorScheme.onSurface,
        surface = {
            if (isGlassSupported()) {
                Modifier.clip(shape).glassMenu(shape)
            } else {
                Modifier.popupSurface(shape, hazeState)
            }
        },
    ) {
        Column(Modifier.padding(vertical = 8.dp), content = content)
    }
}

// ── Dealing ─────────────────────────────────────────────────────────────────

/** The row and card names [dealLibraryFeed] writes, resolved where strings are. */
class LibraryFeedLabels(
    val recentlyAdded: String,
    val recentlyPlayed: String,
    val mostPlayed: String,
    val albums: String,
    val artists: String,
    val rediscover: String,
    /** "%s Radio" */
    val radio: String,
    /** "%s Mix" */
    val mix: String,
)

@Composable
fun rememberLibraryFeedLabels(): LibraryFeedLabels {
    val recentlyAdded = stringResource(R.string.library_recently_added)
    val recentlyPlayed = stringResource(R.string.library_recently_played)
    val mostPlayed = stringResource(R.string.library_most_played)
    val albums = stringResource(R.string.library_albums_for_you)
    val artists = stringResource(R.string.artists)
    val rediscover = stringResource(R.string.library_rediscover)
    val radio = stringResource(R.string.library_radio_named)
    val mix = stringResource(R.string.library_mix_named)
    return remember(recentlyAdded, recentlyPlayed, mostPlayed, albums, artists, rediscover, radio, mix) {
        LibraryFeedLabels(recentlyAdded, recentlyPlayed, mostPlayed, albums, artists, rediscover, radio, mix)
    }
}

/** A YouTube Music page id, rather than a device grouping or nothing. */
private fun String?.isRemoteBrowseId(): Boolean =
    !isNullOrBlank() && !startsWith("local:") && !contains("://")

/** A YouTube video id, which a station can be started off. */
private fun String.isVideoId(): Boolean = length == 11 && none { it == ':' || it == '/' }

/** A track that is a file on this device, rather than a stream. */
private fun Song.onDevice(): Boolean =
    localUri != null || localPath != null || localDateAddedSeconds != null

private fun String.folded(): String = lowercase(Locale.ROOT).trim()

private fun Song.matchKey(): String = LibraryDuplicates.titleKey(title) + "\u0000" + LibraryDuplicates.artistKey(artist)

private const val RECENT_TRACKS = 120
private const val TOP_ENTRIES = 12
private const val ROW_LENGTH = 15
private const val MIX_LENGTH = 40
private const val MAX_ROWS = 5

/** The page id a device album or artist opens under; see [LIBRARY_GROUP_PREFIX]. */
fun libraryGroupId(type: BrowseType, title: String, artist: String = ""): String =
    LIBRARY_GROUP_PREFIX + type.name.lowercase(Locale.ROOT) + ":" + title + "|" + artist

/**
 * The page a Library grouping of files opens, by key: the album or artist on
 * YouTube Music that most of its files are matched to, whole, or else the
 * grouping itself ([libraryGroupId]). What a card's launch has to be keyed
 * on: keyed on the grouping while its page came up under the matched id,
 * the page found no launch of its own and slid in from the side instead of
 * growing out of the card, and closed the same way.
 */
fun libraryPageKey(type: BrowseType, title: String, artist: String, songs: List<Song>): String =
    matchedLibraryPage(songs, type, title) ?: libraryGroupId(type, title, artist)

/**
 * The YouTube Music album or artist page a Library grouping opens, or null for
 * the grouping's own page (see [libraryPageKey]):
 *
 * - Files matched to their songs on YouTube Music ([com.sudhanshu.musicpaglu.data.LocalLinks]):
 *   the album or artist most of them are matched to, when that is at least half.
 * - Songs from YouTube Music itself (the account's library, downloads): their
 *   own album id, for an album most of them share; for an artist, the id of
 *   the artist named [name] on any of them, the one most of them name. A
 *   Library artist from YouTube Music had none of this: it opened the page of
 *   its few songs, whose star stood as a skeleton waiting for a channel that
 *   page never has, in place of the artist's own page.
 */
fun matchedLibraryPage(songs: List<Song>, type: BrowseType, name: String = ""): String? {
    if (songs.isEmpty() || (type != BrowseType.ALBUM && type != BrowseType.ARTIST)) return null
    val linked = songs.mapNotNull { song ->
        val link = com.sudhanshu.musicpaglu.data.LocalLinks.linkFor(song) ?: return@mapNotNull null
        if (type == BrowseType.ALBUM) link.albumId else link.artistId
    }
    val own = songs.mapNotNull { song ->
        if (!song.hasYouTubeId()) return@mapNotNull null
        if (type == BrowseType.ALBUM) song.albumId?.takeIf(::isYouTubeAlbumId) else ownArtistIdOf(song, name)
    }
    val (id, count) = (linked + own).groupingBy { it }.eachCount().maxByOrNull { it.value } ?: return null
    // An artist is one artist whatever else is on the device under the name;
    // an album has to be mostly the one release.
    return id.takeIf { type == BrowseType.ARTIST || count * 2 >= songs.size }
}

/** The YouTube Music id [song] gives the artist called [name], or null. */
internal fun ownArtistIdOf(song: Song, name: String): String? {
    val wanted = name.trim()
    if (wanted.isEmpty()) return null
    song.artists.firstOrNull { it.name.trim().equals(wanted, ignoreCase = true) }
        ?.browseId?.takeIf(::isYouTubeArtistId)?.let { return it }
    // A song naming one artist only, with its id beside the name.
    return song.artistId?.takeIf { isYouTubeArtistId(it) && song.artist.trim().equals(wanted, ignoreCase = true) }
}

internal fun isYouTubeArtistId(id: String): Boolean = id.startsWith("UC") && id.length > 10

internal fun isYouTubeAlbumId(id: String): Boolean = id.startsWith("MPREb_") || id.startsWith("OLAK5uy_")

/**
 * Deals the Library page for [source]: six cards for the grid and the rows
 * under the menu.
 *
 * The grid mixes what was played lately, what is played most, a playlist and
 * a station, from YouTube Music's side (listening history, [ytShelves] — the
 * account's library) and the device's ([songs] that are files, [deviceItems] —
 * the releases downloaded whole and the app's own playlists) as [source]
 * allows. The rows start with Recently added, then up to five more: rows off
 * YouTube Music's home feed ([homeShelves]) for a library with YouTube Music
 * in it, rows made from the device's songs for Local.
 *
 * Random, off [random]: the caller deals once and keeps the result until a
 * pull asks for a new hand.
 */
suspend fun dealLibraryFeed(
    source: LibrarySource,
    songs: List<Song>,
    ytShelves: List<HomeShelf>,
    deviceItems: List<ShelfItem>,
    homeShelves: List<HomeShelf>,
    labels: LibraryFeedLabels,
    random: Random,
): LibraryFeed = withContext(Dispatchers.Default) {
    val youTube = source.hasYouTube
    // Plex's and Jellyfin's songs are the library's own rows, dealt as the device's are.
    val device = source != LibrarySource.YOUTUBE_MUSIC
    val summary = runCatching { ListeningStats.summary(ReplayPeriod.ALL_TIME) }.getOrNull()
    val recent = runCatching { ListeningStats.recentTracks(RECENT_TRACKS) }.getOrDefault(emptyList())

    // ── YouTube Music's side ──
    val artistsById = summary?.artists.orEmpty()
        .filter { it.browseId.isRemoteBrowseId() }
        .associateBy { it.browseId!! }
    val ytRecent = mutableListOf<LibrarySuggestion>()
    val ytOften = mutableListOf<LibrarySuggestion>()
    val ytRadios = mutableListOf<LibrarySuggestion>()
    if (youTube) {
        recent.filter { it.albumId.isRemoteBrowseId() && !it.album.isNullOrBlank() }
            .distinctBy { it.albumId }
            .take(TOP_ENTRIES)
            .forEach { ytRecent += LibrarySuggestion(ShelfItem(it.album!!, it.artist, it.art, null, it.albumId)) }
        // Only artists with a picture of their own: a round crop of a track's
        // sleeve would pass for the artist and not be them.
        recent.mapNotNull { track -> track.artistId?.let { artistsById[it] } }
            .distinctBy { it.browseId }
            .filter { !it.artworkUrl.isNullOrBlank() }
            .take(TOP_ENTRIES / 2)
            .forEach {
                ytRecent += LibrarySuggestion(
                    ShelfItem(it.title, it.subtitle.orEmpty(), it.artworkUrl, null, it.browseId),
                    round = true,
                )
            }
        summary?.albums.orEmpty().filter { it.browseId.isRemoteBrowseId() }.take(TOP_ENTRIES).forEach {
            ytOften += LibrarySuggestion(ShelfItem(it.title, it.subtitle.orEmpty(), it.artworkUrl, null, it.browseId))
        }
        artistsById.values.filter { !it.artworkUrl.isNullOrBlank() }
            .sortedByDescending { it.ms }
            .take(TOP_ENTRIES)
            .forEach {
                ytOften += LibrarySuggestion(
                    ShelfItem(it.title, it.subtitle.orEmpty(), it.artworkUrl, null, it.browseId),
                    round = true,
                )
            }
        // Stations: off a song played lately or often, and off a favourite
        // artist's most played song.
        val streamed = recent.filter { it.id.isVideoId() }
        streamed.take(TOP_ENTRIES).forEach { track ->
            val seed = Song(videoId = track.id, title = track.title, artist = track.artist, thumbnailUrl = track.art)
            ytRadios += LibrarySuggestion(
                ShelfItem(labels.radio.format(track.title), track.artist, track.art, track.id, null),
                radio = true,
                seed = seed,
            )
        }
        artistsById.values.filter { !it.artworkUrl.isNullOrBlank() }
            .sortedByDescending { it.ms }
            .take(TOP_ENTRIES / 2)
            .forEach { artist ->
                val lead = streamed.firstOrNull { it.artistId == artist.browseId } ?: return@forEach
                ytRadios += LibrarySuggestion(
                    ShelfItem(labels.radio.format(artist.title), "", artist.artworkUrl, lead.id, null),
                    round = true,
                    radio = true,
                    seed = Song(videoId = lead.id, title = lead.title, artist = lead.artist, thumbnailUrl = lead.art),
                )
            }
    }
    fun shelf(title: String) = ytShelves.firstOrNull { it.title == title }?.items.orEmpty()
    val ytPlaylists = if (youTube) shelf(YtMusicRepository.PLAYLISTS_SHELF).map { LibrarySuggestion(it) } else emptyList()
    val ytSaved = if (youTube) {
        shelf("Albums").map { LibrarySuggestion(it) } +
            (shelf("Artists") + shelf("Subscriptions")).map { LibrarySuggestion(it, round = true) }
    } else {
        emptyList()
    }

    // ── The device's side ──
    val local = if (device) songs.filter { it.onDevice() } else emptyList()
    val knownArtists = LibraryArtists.knownArtists(local.map { it.artist })
    val albumArt = AlbumArtChoices.choices.value
    val localAlbums = local
        .filter { !it.albumName.isNullOrBlank() }
        .groupBy { it.albumName!!.folded() }
        .values
        .filter { it.size >= 2 }
        .map { tracks ->
            val first = tracks.first()
            val artist = LibraryArtists.albumArtist(tracks, knownArtists)
            LibrarySuggestion(
                ShelfItem(
                    title = first.albumName!!,
                    subtitle = artist,
                    thumbnailUrl = AlbumArtChoices.chosen(null, first.albumName!!, albumArt)
                        ?: tracks.firstNotNullOfOrNull { it.thumbnailUrl },
                    videoId = null,
                    browseId = libraryGroupId(BrowseType.ALBUM, first.albumName!!, artist),
                ),
                songs = tracks,
                groupType = BrowseType.ALBUM,
            )
        }
    // A collaboration counts toward each of its artists — see LibraryArtists.
    val localArtists = LibraryArtists.group(local)
        .filter { (_, tracks) -> tracks.size >= 2 }
        .map { (name, tracks) ->
            LibrarySuggestion(
                ShelfItem(
                    title = name,
                    subtitle = "",
                    thumbnailUrl = AppleArtistArtRepository.cached(name)?.heroUrl
                        ?: tracks.firstNotNullOfOrNull { it.thumbnailUrl },
                    videoId = null,
                    browseId = libraryGroupId(BrowseType.ARTIST, name),
                ),
                round = true,
                songs = tracks,
                groupType = BrowseType.ARTIST,
            )
        }
    val recentNames = recent.mapNotNull { it.album?.folded() }.toSet()
    val topNames = summary?.albums.orEmpty().take(TOP_ENTRIES * 2).map { it.title.folded() }.toSet()
    val recentArtistKeys = recent.map { LibraryDuplicates.artistKey(it.artist) }.toSet()
    val topArtistKeys = summary?.artists.orEmpty().take(TOP_ENTRIES * 2).map { LibraryDuplicates.artistKey(it.title) }.toSet()
    val localByKey = local.associateBy { it.matchKey() }
    val localById = local.associateBy { it.videoId }
    fun localMatch(id: String, title: String, artist: String): Song? =
        localById[id] ?: localByKey[LibraryDuplicates.titleKey(title) + "\u0000" + LibraryDuplicates.artistKey(artist)]
    val recentlyPlayedLocal = recent.mapNotNull { localMatch(it.id, it.title, it.artist) }.distinctBy { it.videoId }
    val mostPlayedLocal = summary?.songs.orEmpty()
        .mapNotNull { ranked -> localMatch(ranked.song.videoId, ranked.song.title, ranked.song.artist) }
        .distinctBy { it.videoId }
    val deviceCards = if (source.hasDevice) deviceItems.map { LibrarySuggestion(it) } else emptyList()

    // Mixes: the device's answer to a station, played from what is on it.
    val localMixes = buildList<LibrarySuggestion> {
        localArtists.forEach { artist ->
            val tracks = artist.songs.orEmpty()
            if (tracks.size >= 3) {
                add(
                    artist.copy(
                        item = artist.item.copy(title = labels.mix.format(artist.item.title), browseId = null),
                        radio = true,
                        songs = tracks.shuffled(random).take(MIX_LENGTH),
                        groupType = null,
                    ),
                )
            }
        }
        (recentlyPlayedLocal.take(TOP_ENTRIES) + mostPlayedLocal.take(TOP_ENTRIES)).distinctBy { it.videoId }.forEach { seed ->
            val kin = local.filter {
                it.videoId != seed.videoId &&
                    (LibraryDuplicates.artistKey(it.artist) == LibraryDuplicates.artistKey(seed.artist) ||
                        (it.albumName != null && it.albumName == seed.albumName))
            }.shuffled(random)
            val kinIds = kin.mapTo(HashSet()) { it.videoId }
            val rest = local.filter { it.videoId != seed.videoId && it.videoId !in kinIds }.shuffled(random)
            add(
                LibrarySuggestion(
                    ShelfItem(labels.mix.format(seed.title), seed.artist, seed.thumbnailUrl, seed.videoId, null),
                    radio = true,
                    songs = (listOf(seed) + kin + rest).take(MIX_LENGTH),
                ),
            )
        }
    }

    val recentPool = ytRecent +
        localAlbums.filter { it.item.title.folded() in recentNames } +
        localArtists.filter { LibraryDuplicates.artistKey(it.item.title) in recentArtistKeys } +
        deviceCards.filter { it.item.title.folded() in recentNames }
    val oftenPool = ytOften +
        localAlbums.filter { it.item.title.folded() in topNames } +
        localArtists.filter { LibraryDuplicates.artistKey(it.item.title) in topArtistKeys } +
        deviceCards.filter { it.item.title.folded() in topNames }
    val playlistPool = ytPlaylists + deviceCards
    val radioPool = ytRadios + localMixes
    val restPool = ytSaved + localAlbums + localArtists

    val picked = LinkedHashMap<String, LibrarySuggestion>()
    fun take(pool: List<LibrarySuggestion>, count: Int) {
        var added = 0
        for (candidate in pool.shuffled(random)) {
            if (added >= count || picked.size >= GRID_SIZE) return
            if (candidate.key in picked) continue
            picked[candidate.key] = candidate
            added++
        }
    }
    take(recentPool, 2)
    take(oftenPool, 2)
    take(playlistPool, 1)
    take(radioPool, 1)
    take(recentPool + oftenPool + playlistPool + radioPool + restPool, GRID_SIZE)
    val suggestions = picked.values.toList().shuffled(random)

    // ── Rows ──
    val rows = mutableListOf<LibraryFeedRow>()
    val recentlyAdded = recentlyAddedSongs(source, songs)
    if (recentlyAdded.isNotEmpty()) rows += LibraryFeedRow(labels.recentlyAdded, songs = recentlyAdded)

    if (youTube) {
        homeShelves
            .filter { shelf -> shelf.items.size >= 3 && shelf.title.isNotBlank() }
            .shuffled(random)
            .take(MAX_ROWS)
            .forEach { shelf ->
                rows += LibraryFeedRow(
                    title = shelf.title,
                    items = shelf.items.take(ROW_LENGTH).map { item ->
                        LibrarySuggestion(item, round = item.browseId?.startsWith("UC") == true)
                    },
                )
            }
    } else {
        val localRows = buildList<LibraryFeedRow> {
            if (recentlyPlayedLocal.isNotEmpty()) {
                add(LibraryFeedRow(labels.recentlyPlayed, songs = recentlyPlayedLocal.take(ROW_LENGTH)))
            }
            if (mostPlayedLocal.isNotEmpty()) {
                add(LibraryFeedRow(labels.mostPlayed, songs = mostPlayedLocal.take(ROW_LENGTH)))
            }
            if (localAlbums.isNotEmpty()) {
                add(LibraryFeedRow(labels.albums, items = localAlbums.shuffled(random).take(ROW_LENGTH)))
            }
            if (localArtists.isNotEmpty()) {
                add(LibraryFeedRow(labels.artists, items = localArtists.shuffled(random).take(ROW_LENGTH)))
            }
            // What hasn't been played in a while, or ever.
            val heard = recentlyPlayedLocal.map { it.videoId }.toSet()
            val forgotten = local.filter { it.videoId !in heard }.shuffled(random).take(ROW_LENGTH)
            if (forgotten.isNotEmpty()) add(LibraryFeedRow(labels.rediscover, songs = forgotten))
        }
        rows += localRows.take(MAX_ROWS)
    }
    LibraryFeed(source, suggestions, rows)
}

private fun recentlyAddedSongs(source: LibrarySource, songs: List<Song>): List<Song> = when (source) {
    LibrarySource.YOUTUBE_MUSIC -> songs.take(ROW_LENGTH)
    LibrarySource.LOCAL, LibrarySource.PLEX, LibrarySource.JELLYFIN ->
        songs.filter { it.onDevice() }
            .sortedByDescending { it.localDateAddedSeconds ?: Long.MIN_VALUE }
            .take(ROW_LENGTH)
    LibrarySource.ALL -> {
        // Nothing dates both sides alike, so the newest of each take turns.
        val newestLocal = songs.filter { it.onDevice() }
            .sortedByDescending { it.localDateAddedSeconds ?: Long.MIN_VALUE }
        val newestStreamed = songs.filterNot { it.onDevice() }
        buildList<Song> {
            var i = 0
            while (size < ROW_LENGTH && (i < newestLocal.size || i < newestStreamed.size)) {
                newestStreamed.getOrNull(i)?.let { add(it) }
                newestLocal.getOrNull(i)?.let { add(it) }
                i++
            }
        }.take(ROW_LENGTH)
    }
}

/** The Library's and the Playlists page's heading row, as tall as the top bar's content and the gap under it. */
internal val TAB_HEADING_HEIGHT = com.sudhanshu.musicpaglu.ui.components.TopBarContentHeight + 6.dp
