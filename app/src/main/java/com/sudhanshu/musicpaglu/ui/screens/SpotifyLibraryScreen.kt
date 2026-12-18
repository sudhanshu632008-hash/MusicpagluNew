package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import org.jetbrains.compose.resources.painterResource
import com.sudhanshu.musicpaglu.sharedui.resources.spotify_logo
import com.sudhanshu.musicpaglu.sharedui.resources.Res
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.spotify.SPOTIFY_PAGE_PREFIX
import com.sudhanshu.musicpaglu.data.spotify.SpotifyLibrary
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylist
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylistsState
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylistsStore
import com.sudhanshu.musicpaglu.ui.components.PlaylistsSource
import com.sudhanshu.musicpaglu.ui.components.PullToRefresh
import com.sudhanshu.musicpaglu.ui.components.menuAnchor
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import androidx.compose.ui.platform.LocalContext
import com.sudhanshu.musicpaglu.data.spotify.SpotifyTrack

/**
 * The signed-in Spotify account's playlists. A tap opens one as an ordinary
 * playlist page ([onOpenPlaylist]) — this screen is only the way in. Holding
 * a row, or its overflow, opens the app's usual card menu ([onMenu]);
 * [isInSpeedDial] marks the rows already on the speed dial.
 */
@Composable
fun SpotifyLibraryScreen(
    onOpenPlaylist: (SpotifyPlaylist) -> Unit,
    onMenu: (ShelfItem) -> Unit,
    isInSpeedDial: (SpotifyPlaylist) -> Boolean,
    onOpenLogin: () -> Unit,
    onOpenTokenSetup: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    /** Kept by whoever shows this page, so it is where it was left when a playlist's page closes back onto its row. */
    listState: LazyListState = rememberLazyListState(),
) {
    val cookie by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    val read = rememberSpotifyPlaylists(cookie)
    val playlists = read.playlists
    val loading = read.loading
    val error = read.error
    val spotify = stringResource(R.string.spotify)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.spotify_logo),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(38.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.spotify),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        if (cookie.isBlank()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = stringResource(R.string.spotify_connect_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onOpenLogin) {
                        Text(stringResource(R.string.spotify_sign_in))
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onOpenTokenSetup) {
                        Text(stringResource(R.string.spotify_use_spdc_token))
                    }
                }
            }
        } else {
            if (loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            error?.let { message ->
                item {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
            items(playlists, key = { it.id }) { item ->
                LibraryRow(
                    title = item.name,
                    subtitle = item.owner.orEmpty(),
                    imageUrl = item.imageUrl,
                    onClick = { onOpenPlaylist(item) },
                    launchKey = SPOTIFY_PAGE_PREFIX + item.id,
                    inSpeedDial = isInSpeedDial(item),
                    onMenu = { onMenu(item.toShelfItem(spotify)) },
                )
            }
        }
    }
}

/** The account's Spotify playlists from [SpotifyPlaylistsStore], read again each time a view of them opens. */
@Composable
private fun rememberSpotifyPlaylists(cookie: String): SpotifyPlaylistsState {
    val kept by SpotifyPlaylistsStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(cookie) { SpotifyPlaylistsStore.refresh() }
    // For the moment between a new sign-in and the store's own change to it.
    return kept.takeIf { it.account == cookie } ?: SpotifyPlaylistsState(account = cookie, loading = true)
}

/**
 * The Spotify account's playlists in the Playlists page's own grid, with its
 * column choice: what the page's Spotify filter shows. Holding a card opens
 * the app's usual card menu ([onItemLongPress]). The kept list is up at once; a playlist added or removed
 * since then fades in or out when the fresh read lands. A pull down reads
 * again.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SpotifyPlaylistsGrid(
    gridState: LazyGridState,
    columns: Int,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val cookie by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    val read = rememberSpotifyPlaylists(cookie)
    val spotify = stringResource(R.string.spotify)
    val items = remember(read.playlists, spotify) { read.playlists.map { it.toShelfItem(spotify) } }
    if (items.isEmpty()) {
        Box(modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            val error = read.error
            if (read.loading || error == null) {
                CircularProgressIndicator()
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 20.dp),
                ) {
                    Text(text = error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { SpotifyPlaylistsStore.refresh() }) { Text(stringResource(R.string.retry)) }
                }
            }
        }
        return
    }
    PullToRefresh(
        refreshing = read.pulled,
        onRefresh = { SpotifyPlaylistsStore.refresh(byPull = true) },
        state = PlaylistsSource.pull,
        modifier = modifier,
    ) {
        LibraryGridPage(
            shelf = HomeShelf(spotify, items),
            gridState = gridState,
            onItemClick = onItemClick,
            onItemLongPress = onItemLongPress,
            contentPadding = contentPadding,
            columns = columns,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryRow(
    title: String,
    subtitle: String,
    imageUrl: String?,
    onClick: () -> Unit,
    inSpeedDial: Boolean,
    onMenu: () -> Unit,
    /** The page a tap opens, by key, for it to grow out of the row's picture. */
    launchKey: String? = null,
) {
    val launch = rememberCardLaunch(launchKey, imageUrl, 8.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = launching(launch, onClick),
                onLongClick = onMenu,
            )
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onState = { launch?.shows(it) },
            modifier = Modifier.size(52.dp).launchArt(launch).clip(RoundedCornerShape(8.dp)),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (inSpeedDial) {
            Icon(
                imageVector = BitChordIcons.Pin,
                contentDescription = stringResource(R.string.remove_from_speed_dial),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(onClick = onMenu, modifier = Modifier.menuAnchor()) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
