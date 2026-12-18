package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.UiState
import com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The account's podcasts and podcast channels, as YouTube Music's library
 * keeps them: what the Subscriptions page lists. Read once a launch (or on a
 * retry); read-only, nothing here subscribes or unsubscribes.
 */
object PodcastSubscriptions {
    private val _podcasts = MutableStateFlow<UiState<List<ShelfItem>>>(UiState.Loading)
    val podcasts: StateFlow<UiState<List<ShelfItem>>> = _podcasts.asStateFlow()
    private val _channels = MutableStateFlow<UiState<List<ShelfItem>>>(UiState.Loading)
    val channels: StateFlow<UiState<List<ShelfItem>>> = _channels.asStateFlow()
    private var loaded = false

    suspend fun load(force: Boolean = false) {
        if (loaded && !force) return
        loaded = true
        if (force) {
            _podcasts.value = UiState.Loading
            _channels.value = UiState.Loading
        }
        _podcasts.value = YtMusicRepository.libraryPodcasts().fold({ UiState.Success(it) }, { UiState.Error(it.message.orEmpty()) })
        _channels.value = YtMusicRepository.libraryPodcastChannels().fold({ UiState.Success(it) }, { UiState.Error(it.message.orEmpty()) })
    }
}

/** The page's two tabs, in the selector's order. */
private const val TAB_PODCASTS = 0
private const val TAB_CHANNELS = 1

/**
 * Subscriptions: the Podcasts tab's own Library page, laid out as the
 * Library's Artists and Albums are. A selector of Podcasts and Channels over
 * a grid of the cards; a tap opens the show or the channel, a hold its menu.
 */
@Composable
fun PodcastSubscriptionsScreen(
    hazeState: dev.chrisbanes.haze.HazeState,
    signedIn: Boolean,
    contentPadding: PaddingValues,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onSignIn: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(TAB_PODCASTS) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(signedIn) { if (signedIn) PodcastSubscriptions.load() }
    val podcasts by PodcastSubscriptions.podcasts.collectAsStateWithLifecycle()
    val channels by PodcastSubscriptions.channels.collectAsStateWithLifecycle()
    // Podcasts added by their RSS feed, first in the Podcasts tab, read in the background.
    val feeds by com.sudhanshu.musicpaglu.data.podcasts.RssFeeds.feeds.collectAsStateWithLifecycle()
    val shows by com.sudhanshu.musicpaglu.data.podcasts.RssFeeds.shows.collectAsStateWithLifecycle()
    LaunchedEffect(feeds) { com.sudhanshu.musicpaglu.data.podcasts.RssFeeds.loadAll() }
    val rssLabel = stringResource(R.string.rss_label)
    val top = contentPadding.calculateTopPadding()
    Column(Modifier.fillMaxSize()) {
        // The page's name, large, as the Library's pages head themselves.
        Text(
            stringResource(R.string.subscriptions),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = top + 4.dp),
        )
        SegmentedControl(
            options = listOf(stringResource(R.string.podcasts), stringResource(R.string.podcast_channels)),
            selectedIndex = tab,
            onSelect = { tab = it },
            glass = true,
            modifier = Modifier.padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 12.dp, bottom = 8.dp),
        )
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
            label = "subscriptionsTab",
            modifier = Modifier.weight(1f),
        ) { shown ->
            val state = if (shown == TAB_PODCASTS) podcasts else channels
            val grid = rememberLazyGridState()
            when {
                // The Podcasts tab: Add RSS Feed first, the feeds, then the library's own.
                shown == TAB_PODCASTS && (!signedIn || state !is UiState.Loading) -> {
                    val library = (state as? UiState.Success)?.data.orEmpty().takeIf { signedIn }.orEmpty()
                    val cards = com.sudhanshu.musicpaglu.data.podcasts.RssFeeds.cards(feeds, shows, library, rssLabel)
                    com.sudhanshu.musicpaglu.ui.screens.LibraryGridPage(
                        shelf = HomeShelf("Podcasts", cards),
                        gridState = grid,
                        onItemClick = onItemClick,
                        onItemLongPress = { item ->
                            val feed = com.sudhanshu.musicpaglu.data.podcasts.RssFeeds.feedOf(item.browseId.orEmpty())
                            if (feed != null) com.sudhanshu.musicpaglu.ui.components.RssAlerts.held = item.title to feed
                            else onItemLongPress(item)
                        },
                        contentPadding = PaddingValues(top = 4.dp, bottom = contentPadding.calculateBottomPadding()),
                        onNewPlaylist = { com.sudhanshu.musicpaglu.ui.components.RssAlerts.adding = true },
                        newLabel = stringResource(R.string.rss_add_feed),
                        newSubtitle = stringResource(R.string.rss_label),
                    )
                }
                !signedIn -> Centered {
                    TextButton(onClick = onSignIn) { Text(stringResource(R.string.sign_in)) }
                }
                state is UiState.Loading -> Centered { CircularProgressIndicator() }
                state is UiState.Error -> Centered {
                    TextButton(onClick = { scope.launch { PodcastSubscriptions.load(force = true) } }) { Text(stringResource(R.string.retry)) }
                }
                (state as UiState.Success).data.isEmpty() -> Centered {
                    Text(
                        stringResource(R.string.subscriptions_no_channels),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> com.sudhanshu.musicpaglu.ui.screens.LibraryGridPage(
                    shelf = HomeShelf("Channels", state.data),
                    gridState = grid,
                    onItemClick = onItemClick,
                    onItemLongPress = onItemLongPress,
                    contentPadding = PaddingValues(top = 4.dp, bottom = contentPadding.calculateBottomPadding()),
                )
            }
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}
