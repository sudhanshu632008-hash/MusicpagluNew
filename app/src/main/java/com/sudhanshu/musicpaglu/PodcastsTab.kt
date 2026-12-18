@file:OptIn(ExperimentalMaterial3Api::class)

package com.sudhanshu.musicpaglu

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.TopPick
import com.sudhanshu.musicpaglu.data.model.TopPickKind
import com.sudhanshu.musicpaglu.data.model.UiState
import com.sudhanshu.musicpaglu.data.podcasts.EpisodeProgress
import com.sudhanshu.musicpaglu.data.podcasts.PodcastSources
import com.sudhanshu.musicpaglu.data.podcasts.PodcastsDial
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.speedDialId
import com.sudhanshu.musicpaglu.ui.MainViewModel
import com.sudhanshu.musicpaglu.ui.components.HomeStickyLogo
import com.sudhanshu.musicpaglu.ui.components.PodcastsDialMenu
import com.sudhanshu.musicpaglu.ui.screens.HomeScreen
import com.sudhanshu.musicpaglu.ui.screens.SPEED_DIAL_PAGE_KEYS
import com.sudhanshu.musicpaglu.ui.screens.SpeedDialLucky
import com.sudhanshu.musicpaglu.ui.theme.Metropolis
import dev.chrisbanes.haze.HazeState

/** YouTube Music's "Episodes for later" playlist, as a page. */
internal const val EPISODES_FOR_LATER_ID = "VLSE"

/**
 * What the Podcasts page shares with what is drawn round it (the top bar's
 * "…" button, the mark over the pages, the tab bar), kept here and not as
 * locals of the app's main composable: every local one of that composable's
 * lambdas reads is one more argument to it, and those are counted (see
 * MainActivityClassSizeTest).
 */
internal object PodcastsTab {
    /** The page's list. Kept between visits, so the page comes back where it was left. */
    val listState = LazyListState()

    /** The page's pull to refresh while the page is up, for its mark to fill with. */
    var pull: PullToRefreshState? by mutableStateOf(null)

    /** Whether the page's "…" menu is up. */
    var menuOpen by mutableStateOf(false)

    private val onDial = derivedStateOf {
        val layout = listState.layoutInfo
        val middle = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
        val dial = layout.visibleItemsInfo.firstOrNull { it.key in SPEED_DIAL_PAGE_KEYS }
        if (dial != null) dial.offset + dial.size > middle else listState.firstVisibleItemIndex <= 1
    }

    /**
     * Whether the dial holds the middle of the screen. While it does the tab
     * bar stays in full view, as it does over Home's dials.
     */
    val dialShowing: Boolean get() = onDial.value
}

/**
 * The Podcasts page: a dial of shows (the ones pinned to it, then the ones
 * YouTube Music recommends), under it those shows again as a row of large
 * cards, then shelves of episodes by category, each with its length in the
 * corner of its picture. It is Home's page drawn from another feed, so the
 * dial, its pins, the cards and the shelves look and act as Home's do.
 *
 * The feed is asked for when the page is first opened, not at launch. Until
 * it is in, the page shows the dial and the cards it showed last time, or
 * placeholders the first time, and the tiles change once at most. The
 * shelves of episodes are read a page at a time, as the list nears its end.
 */
@Composable
internal fun PodcastsTabPage(
    viewModel: MainViewModel,
    currentSong: Song?,
    isPlaying: Boolean,
    contentPadding: PaddingValues,
    onItemLongPress: (ShelfItem) -> Unit,
    onDialItemLongPress: (ShelfItem, Boolean) -> Unit,
    /** Plays an episode, with the title of the shelf it is on. */
    onPlayEpisode: (ShelfItem, String) -> Unit,
    /**
     * A tablet's split window: the dial fills the height the page has, as
     * Home's does, and finishes its last page with more shows (see
     * [PodcastsDial.spares]).
     */
    dialFill: Boolean = false,
) {
    val feed by viewModel.podcasts.collectAsStateWithLifecycle()
    val refreshing by viewModel.podcastsRefreshing.collectAsStateWithLifecycle()
    val loadingMore by viewModel.podcastsLoadingMore.collectAsStateWithLifecycle()
    // Another account's recommendations are another feed.
    val account by viewModel.account.collectAsStateWithLifecycle()
    val signedIn by viewModel.signedIn.collectAsStateWithLifecycle()
    LaunchedEffect(account, signedIn) { viewModel.openPodcasts() }

    val savedPins by CustomizationSettings.podcastDialPins.collectAsStateWithLifecycle()
    val hidden by CustomizationSettings.hiddenFromDial.collectAsStateWithLifecycle()
    val savedDial by CustomizationSettings.lastPodcastDial.collectAsStateWithLifecycle()
    // A YouTube show's picture is a signed address that stops working after a
    // few hours, and the pins and the saved dial kept the one they were saved
    // with: those tiles came up empty. Each takes the newest picture there is
    // for its show, from the feed or from the show's own page.
    val spotifyShowsNow by viewModel.podcastSpotify.collectAsStateWithLifecycle()
    val lookedUpArt by viewModel.showArt.collectAsStateWithLifecycle()
    val art = remember(feed, spotifyShowsNow, lookedUpArt) {
        val data = (feed as? UiState.Success)?.data
        val known = data?.let { d ->
            d.picks + d.fresh.map { it.show } + d.forYou?.items.orEmpty() +
                (d.shelves + d.landing).flatMap { it.items }
        }.orEmpty() + spotifyShowsNow.orEmpty()
        PodcastsDial.artOf(known) + lookedUpArt
    }
    val pins = remember(savedPins, art) { PodcastsDial.withArt(savedPins, art) }
    val lastDial = remember(savedDial, art) { PodcastsDial.withArt(savedDial, art) }
    LaunchedEffect(pins) { if (pins !== savedPins) CustomizationSettings.setPodcastDialPins(pins) }
    LaunchedEffect(savedPins, savedDial, feed, art) {
        val feedTiles = (feed as? UiState.Success)?.data?.let { d ->
            d.picks + d.fresh.map { it.show } + d.forYou?.items.orEmpty()
        }.orEmpty()
        val expired = (savedPins + savedDial + feedTiles)
            .filter { PodcastsDial.artExpired(it.thumbnailUrl) && it.speedDialId !in art }
            .mapNotNull { it.browseId }
        if (expired.isNotEmpty()) viewModel.lookUpShowArt(expired)
    }
    val rows by CustomizationSettings.speedDialRows.collectAsStateWithLifecycle()
    val labels by CustomizationSettings.dialLabels.collectAsStateWithLifecycle()
    val labelOverrides by CustomizationSettings.dialHiddenLabels.collectAsStateWithLifecycle()
    val pinIcon by CustomizationSettings.dialPinIcon.collectAsStateWithLifecycle()
    val pinnedIds = remember(pins) { pins.mapNotNullTo(HashSet()) { it.speedDialId } }

    // The followed shows whose new episode is still to start: after the pins, each with its tag.
    val playedInApp by EpisodeProgress.played.collectAsStateWithLifecycle()
    val fresh = remember(feed, playedInApp) {
        (feed as? UiState.Success)?.data?.let { PodcastsDial.freshShows(it.fresh, playedInApp) }.orEmpty()
    }
    val freshIds = remember(fresh) { fresh.mapNotNullTo(HashSet()) { it.speedDialId } }
    // What was started in this app since the feed was read is only known once its file is.
    LaunchedEffect(fresh.isNotEmpty()) { if (fresh.isNotEmpty()) EpisodeProgress.load() }

    // Whose recommended shows follow them: YouTube Music's, Spotify's, or the two in turn.
    val source by CustomizationSettings.podcastSource.collectAsStateWithLifecycle()
    val spotifySession by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    val effectiveSource = source.effective(spotifySession.isNotBlank())
    val spotifyShows by viewModel.podcastSpotify.collectAsStateWithLifecycle()
    LaunchedEffect(effectiveSource.usesSpotify, spotifySession) {
        if (effectiveSource.usesSpotify) viewModel.loadPodcastSpotify()
    }
    // Spotify's shows are looked for one at a time, so they come after the feed.
    val spotifyPending = effectiveSource.usesSpotify && spotifyShows == null

    val state: UiState<List<HomeShelf>> = remember(feed, pins, hidden, lastDial, fresh, effectiveSource, spotifyShows, art) {
        // Nothing from the network (yet): the dial as it last was, when there is one.
        val saved = PodcastsDial.tiles(pins, lastDial, hidden, shown = lastDial)
            .takeIf { it.isNotEmpty() }
            ?.let { UiState.Success(PodcastsDial.page(it, emptyList())) }
        when (val current = feed) {
            is UiState.Success -> UiState.Success(
                PodcastsDial.page(
                    // The feed's own tiles can carry an expired picture as well.
                    PodcastsDial.withArt(PodcastsDial.tiles(
                        pins = pins,
                        // Until Spotify's shows are in, the dial as it last was: it then changes once, not twice.
                        picks = if (spotifyPending && lastDial.isNotEmpty()) {
                            lastDial
                        } else {
                            PodcastSources.picks(current.data.picks, spotifyShows.orEmpty(), effectiveSource)
                        },
                        hidden = hidden,
                        fresh = fresh,
                        // The shows already on the dial stay where they are.
                        shown = lastDial,
                    ), art),
                    PodcastsDial.shelvesUnder(current.data),
                ),
            )
            is UiState.Loading -> saved ?: UiState.Loading
            is UiState.Error -> saved ?: current
        }
    }
    // Saved once the fresh dial is what is showing, for the next time the page opens.
    LaunchedEffect(feed, pins, hidden, fresh, effectiveSource, spotifyShows, art) {
        val latest = (feed as? UiState.Success)?.data ?: return@LaunchedEffect
        if (spotifyPending) return@LaunchedEffect
        val picks = PodcastSources.picks(latest.picks, spotifyShows.orEmpty(), effectiveSource)
        // In the places the dial shows them, so that the next opening starts with the same dial.
        CustomizationSettings.setLastPodcastDial(
            PodcastsDial.withArt(PodcastsDial.tiles(pins, picks, hidden, fresh, shown = lastDial), art),
        )
    }

    // "Episodes for later", in the die's place: YouTube Music's own list, which only an account has.
    val episodesForLater by CustomizationSettings.podcastEpisodesForLater.collectAsStateWithLifecycle()
    val laterLabel = stringResource(R.string.episodes_for_later)
    val laterTile = remember(episodesForLater, signedIn, laterLabel) {
        if (episodesForLater && signedIn) {
            SpeedDialLucky(
                label = laterLabel,
                onRoll = {
                    viewModel.openDetail(
                        browseId = EPISODES_FOR_LATER_ID,
                        title = laterLabel,
                        subtitle = "",
                        thumbnailUrl = null,
                    )
                },
                episodesForLater = true,
                // The list grows out of its tile, as a show's page does.
                opens = EPISODES_FOR_LATER_ID,
            )
        } else {
            null
        }
    }

    // The row of large cards under the dial: this feed's, or until it is in, the row as it last was.
    val savedShows by CustomizationSettings.podcastShowsForYou.collectAsStateWithLifecycle()
    val forYou = when (val current = feed) {
        is UiState.Success -> current.data.forYou
        else -> savedShows
    }
    val showCards = remember(forYou, art) {
        forYou?.items?.map { show ->
            TopPick(
                kind = TopPickKind.PODCAST_SHOW,
                title = show.title,
                subtitle = show.subtitle,
                images = listOfNotNull(show.speedDialId?.let(art::get) ?: show.thumbnailUrl),
                browseId = show.browseId,
            )
        }
    }

    val pullState = rememberPullToRefreshState()
    DisposableEffect(pullState) {
        PodcastsTab.pull = pullState
        onDispose { if (PodcastsTab.pull === pullState) PodcastsTab.pull = null }
    }

    // The shows to finish a filling dial's last page with.
    val spares = remember(state, feed, spotifyShows, effectiveSource, hidden, dialFill) {
        if (!dialFill) return@remember emptyList()
        val tiles = (state as? UiState.Success)?.data
            ?.firstOrNull { it.title == CustomizationSettings.SPEED_DIAL_TITLE }?.items.orEmpty()
        val data = (feed as? UiState.Success)?.data ?: return@remember emptyList()
        val candidates = PodcastSources.picks(data.picks, spotifyShows.orEmpty(), effectiveSource) +
            data.forYou?.items.orEmpty() +
            PodcastsDial.shelvesUnder(data).flatMap { it.items }
        PodcastsDial.spares(tiles, candidates, hidden)
    }

    androidx.compose.runtime.CompositionLocalProvider(
        com.sudhanshu.musicpaglu.ui.screens.LocalDialFill provides dialFill,
        com.sudhanshu.musicpaglu.ui.screens.LocalSpeedDialSpares provides spares,
    ) {
    HomeScreen(
        state = state,
        listState = PodcastsTab.listState,
        onItemClick = { item, shelfTitle ->
            // Hoisted because ShelfItem lives in :shared, and Kotlin will not
            // smart-cast a public nullable property declared in another module.
            val browseId = item.browseId
            if (browseId != null) {
                viewModel.openDetail(
                    browseId = browseId,
                    title = item.title,
                    subtitle = item.subtitle,
                    thumbnailUrl = item.thumbnailUrl,
                )
            } else {
                val videoId = item.videoId
                if (videoId != null) {
                    // What is played of it is counted, for its row on its show's page.
                    EpisodeProgress.know(listOf(videoId))
                    onPlayEpisode(item, shelfTitle)
                }
            }
        },
        onRetry = viewModel::loadPodcasts,
        refreshing = refreshing,
        onRefresh = viewModel::refreshPodcasts,
        pullState = pullState,
        contentPadding = contentPadding,
        // Not drawn by the page: it says that the page has a mark over it, to leave room for.
        title = stringResource(R.string.podcasts),
        onItemLongPress = onItemLongPress,
        onDialItemLongPress = onDialItemLongPress,
        onLoadMore = viewModel::loadMorePodcasts,
        loadingMore = loadingMore,
        // An episode shelf that leads the page (no dial, no cards) is still a row of episodes.
        leadHero = false,
        currentSong = currentSong,
        isPlaying = isPlaying,
        speedDialPinned = pinnedIds,
        speedDialRows = rows,
        onSpeedDialReorder = CustomizationSettings::setPodcastDialPins,
        speedDialLucky = laterTile,
        speedDialNewReleases = freshIds,
        newReleaseLabel = stringResource(R.string.new_episode),
        dialLabels = labels,
        dialLabelOverrides = labelOverrides,
        dialPinIcon = pinIcon,
        skeletonSpeedDialFirst = true,
        skeletonShowRecents = false,
        topPicks = showCards,
        topPicksTitle = forYou?.title,
        onTopPickClick = { pick, _ ->
            val browseId = pick.browseId
            if (browseId != null) {
                viewModel.openDetail(
                    browseId = browseId,
                    title = pick.title,
                    subtitle = pick.subtitle,
                    thumbnailUrl = pick.images.firstOrNull(),
                )
            }
        },
        onTopPickLongPress = { pick ->
            val browseId = pick.browseId
            if (browseId != null) {
                onItemLongPress(ShelfItem(pick.title, pick.subtitle, pick.images.firstOrNull(), null, browseId))
            }
        },
    )
    }
}

/**
 * The Podcasts page's mark, drawn over the pages as Home's is: the logo with
 * "Podcasts" beside it, which fills with the page's pull and spins while the
 * page reads its feed again. [visible] while the page is up with nothing
 * opened over it.
 */
@Composable
internal fun BoxScope.PodcastsMarkLayer(
    visible: Boolean,
    viewModel: MainViewModel,
    topPadding: Dp,
) {
    Box(
        Modifier
            .matchParentSize()
            .graphicsLayer {
                alpha = PodcastsMark.alpha
                scaleX = PodcastsMark.scale
                scaleY = PodcastsMark.scale
            },
    ) {
        AnimatedVisibility(
            visible = visible || PodcastsMark.leaving,
            // No fade either way, as for Home's mark: between tabs the layer
            // above fades it with the page.
            enter = EnterTransition.None,
            exit = ExitTransition.None,
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            val refreshing by viewModel.podcastsRefreshing.collectAsStateWithLifecycle()
            HomeStickyLogo(
                listState = PodcastsTab.listState,
                topPadding = topPadding,
                refreshing = refreshing,
                pullFraction = { PodcastsTab.pull?.distanceFraction ?: 0f },
                trailing = {
                    Text(
                        text = stringResource(R.string.podcasts),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontFamily = com.sudhanshu.musicpaglu.ui.theme.titleFontFamily(),
                        fontWeight = FontWeight.W800,
                        fontSize = 30.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(start = 14.dp)
                            .weight(1f, fill = false),
                    )
                },
            )
        }
    }
}

/** The Podcasts page's "…" menu, and the back button closing it. */
@Composable
internal fun PodcastsDialMenuHost(hazeState: HazeState) {
    BackHandler(enabled = PodcastsTab.menuOpen) { PodcastsTab.menuOpen = false }
    PodcastsDialMenu(
        visible = PodcastsTab.menuOpen,
        hazeState = hazeState,
        onDismiss = { PodcastsTab.menuOpen = false },
    )
}
