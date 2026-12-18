package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.ui.components.backdrop.backdrops.LayerBackdrop
import dev.chrisbanes.haze.HazeState

/** One bulk action a page adds to the selection menu, on top of the shared ones. */
class SelectionAction(
    val icon: ImageVector,
    val label: String,
    /** Drawn in the error colour: it deletes something. */
    val destructive: Boolean = false,
    val run: (List<Song>) -> Unit,
)

/**
 * The rows held into a multi-selection on whichever list is showing.
 *
 * A single slot, like [LongPressOrigin]: only one list can be selecting at a
 * time, and the two things that act on it, the top bar's ⋯ (which stands in
 * for the account photo while anything is selected) and the bulk actions
 * menu the app hosts, sit far from the list that owns it. The list
 * publishes through [PublishListSelection] and takes its selection back when
 * it leaves.
 */
object ListSelection {
    private var owner: Any? = null
    private var clearOwner: (() -> Unit)? = null

    /** What is selected, in list order. Empty when nothing is. */
    var songs by mutableStateOf<List<Song>>(emptyList())
        private set

    /** The publishing page's own actions: Delete on Downloads, and so on. */
    var extras by mutableStateOf<List<SelectionAction>>(emptyList())
        private set

    /** Selects every row the page is showing. Null hides the action. */
    var selectAll by mutableStateOf<(() -> Unit)?>(null)
        private set

    /** False where the page offers its own download (or everything is already one). */
    var offersDownload by mutableStateOf(true)
        private set

    var menuOpen by mutableStateOf(false)

    /** The pill the menu was opened from, for it to pop out of. */
    var menuAnchor: Rect? = null
        private set

    val active: Boolean get() = songs.isNotEmpty()

    private var startOwner: Any? = null

    /**
     * Starts a selection on the page on top, with nothing ticked yet: what
     * the page's ⋯ menu's Multi-select does. Null where the page has none.
     */
    var startHandler by mutableStateOf<(() -> Unit)?>(null)
        private set

    /** Offers [start] as the page's way into a selection, for its ⋯ menu. */
    fun offerStart(key: Any, start: () -> Unit) {
        startOwner = key
        startHandler = start
    }

    fun withdrawStart(key: Any) {
        if (startOwner !== key) return
        startOwner = null
        startHandler = null
    }

    fun openMenu() {
        if (!active) return
        menuAnchor = MenuAnchor.consume()
        menuOpen = true
    }

    /** Ends the selection: the page unticks everything and the bar gets its photo back. */
    fun clear() {
        menuOpen = false
        clearOwner?.invoke()
    }

    internal fun publish(
        key: Any,
        selected: List<Song>,
        pageActions: List<SelectionAction>,
        onSelectAll: (() -> Unit)?,
        download: Boolean,
        onClear: () -> Unit,
    ) {
        owner = key
        clearOwner = onClear
        songs = selected
        extras = pageActions
        selectAll = onSelectAll
        offersDownload = download
    }

    internal fun withdraw(key: Any) {
        if (owner !== key) return
        owner = null
        clearOwner = null
        songs = emptyList()
        extras = emptyList()
        selectAll = null
        menuOpen = false
    }
}

/**
 * Hands a list's selection to [ListSelection] while it has one. A list with
 * nothing selected publishes nothing, so a page further down the stack can't
 * wipe out the selection of the one on top.
 */
@Composable
fun PublishListSelection(
    selected: List<Song>,
    onClear: () -> Unit,
    onSelectAll: (() -> Unit)? = null,
    extras: List<SelectionAction> = emptyList(),
    offersDownload: Boolean = true,
) {
    val key = remember { Any() }
    val clear by rememberUpdatedState(onClear)
    SideEffect {
        if (selected.isEmpty()) {
            ListSelection.withdraw(key)
        } else {
            ListSelection.publish(key, selected, extras, onSelectAll, offersDownload) { clear() }
        }
    }
    DisposableEffect(key) { onDispose { ListSelection.withdraw(key) } }
}

/** What the bulk actions menu was opened on, kept whole while it folds away. */
private data class SelectionMenu(
    val songs: List<Song>,
    val extras: List<SelectionAction>,
    val selectAll: (() -> Unit)?,
    val offersDownload: Boolean,
)

/**
 * The bulk actions menu: what the ⋯ opens while rows are selected. Every
 * action ends the selection, the same way the Downloads bar always did.
 *
 * The same panel a page's ⋯ opens, popping out of the top bar's pill — see
 * [IosMenuPopover].
 */
@Composable
fun ListSelectionMenuHost(
    backdrop: LayerBackdrop?,
    hazeState: HazeState,
    onPlay: (List<Song>) -> Unit,
    onPlayNext: (List<Song>) -> Unit,
    onAddToQueue: (List<Song>) -> Unit,
    onAddToPlaylist: (List<Song>) -> Unit,
    onDownload: (List<Song>) -> Unit,
) {
    val selected = ListSelection.songs
    LaunchedEffect(selected.isEmpty()) { if (selected.isEmpty()) ListSelection.menuOpen = false }
    IosMenuPopover(
        item = if (ListSelection.menuOpen && selected.isNotEmpty()) {
            SelectionMenu(selected, ListSelection.extras, ListSelection.selectAll, ListSelection.offersDownload)
        } else {
            null
        },
        anchor = ListSelection.menuAnchor,
        onDismiss = { ListSelection.menuOpen = false },
        backdrop = backdrop,
        hazeState = hazeState,
    ) { menu ->
        val finish: ((List<Song>) -> Unit) -> () -> Unit = { action ->
            {
                ListSelection.clear()
                action(menu.songs)
            }
        }
        CompositionLocalProvider(LocalActionRowStyle provides ActionRowStyle.Menu) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).menuScrollPadding()) {
                Text(
                    text = "${menu.songs.size} ${stringResource(R.string.selected)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = iosMenuColors().secondaryLabel,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                IosMenuSeparator()
                ActionRow(Icons.Rounded.PlayArrow, stringResource(R.string.play), onClick = finish(onPlay))
                ActionRow(
                    Icons.AutoMirrored.Rounded.PlaylistPlay,
                    stringResource(R.string.play_next),
                    onClick = finish(onPlayNext),
                )
                ActionRow(
                    Icons.AutoMirrored.Rounded.QueueMusic,
                    stringResource(R.string.add_to_queue),
                    onClick = finish(onAddToQueue),
                )
                ActionRow(
                    Icons.AutoMirrored.Rounded.PlaylistAdd,
                    stringResource(R.string.add_to_playlist),
                    onClick = finish(onAddToPlaylist),
                )
                if (menu.offersDownload) {
                    ActionRow(Icons.Rounded.Download, stringResource(R.string.download), onClick = finish(onDownload))
                }
                menu.extras.forEach { extra ->
                    ActionRow(
                        extra.icon,
                        extra.label,
                        tint = if (extra.destructive) MaterialTheme.colorScheme.error else null,
                        onClick = finish(extra.run),
                    )
                }
                IosMenuSeparator()
                menu.selectAll?.let { all ->
                    // Stays open: picking everything is a step towards an action, not one.
                    ActionRow(Icons.Rounded.DoneAll, stringResource(R.string.select_all), onClick = all)
                }
                ActionRow(Icons.Rounded.Close, stringResource(R.string.cancel), onClick = { ListSelection.clear() })
            }
        }
    }
}
