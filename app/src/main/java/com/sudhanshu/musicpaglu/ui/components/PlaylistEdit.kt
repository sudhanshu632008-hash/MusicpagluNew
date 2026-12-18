package com.sudhanshu.musicpaglu.ui.components

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.PlaylistDraft
import com.sudhanshu.musicpaglu.data.PlaylistEntry
import com.sudhanshu.musicpaglu.data.model.ROW_ART_PX
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.data.playlistEntriesOf
import com.sudhanshu.musicpaglu.ui.MainViewModel

/**
 * Edit Playlist: the playlist page's rows with a tick and a drag handle each,
 * held here until Save. One slot, like [ListSelection]: the list is drawn over
 * the page ([PlaylistEditLayer]) and its Cancel or Save sits far from it, in
 * the top bar's pill ([PlaylistEditActions]).
 */
object PlaylistEdit {
    var session by mutableStateOf<PlaylistEditSession?>(null)
        private set

    fun isOn(browseId: String?): Boolean = browseId != null && session?.browseId == browseId

    fun begin(browseId: String, title: String): PlaylistEditSession =
        PlaylistEditSession(browseId, title).also { session = it }

    /** Leaves the edit; whatever was not saved is dropped. */
    fun end() {
        session = null
    }
}

@Stable
class PlaylistEditSession(val browseId: String, val title: String) {
    /** Null while the playlist is being read. */
    var draft by mutableStateOf<PlaylistDraft?>(null)

    /** The ticked rows, by [PlaylistEntry.key]. */
    var selected by mutableStateOf<Set<String>>(emptySet())
    var saving by mutableStateOf(false)
}

/** Opens Edit Playlist on [browseId] and reads its rows. */
fun startPlaylistEdit(context: Context, viewModel: MainViewModel, browseId: String, title: String) {
    val session = PlaylistEdit.begin(browseId, title)
    viewModel.loadPlaylistForEdit(browseId) { result ->
        if (PlaylistEdit.session !== session) return@loadPlaylistForEdit
        result.fold(
            onSuccess = { session.draft = PlaylistDraft(playlistEntriesOf(it)) },
            onFailure = {
                PlaylistEdit.end()
                notice(context, R.string.playlist_edit_load_failed, ToastGlyph.ERROR)
            },
        )
    }
}

private fun save(context: Context, viewModel: MainViewModel, session: PlaylistEditSession) {
    val draft = session.draft ?: return
    if (session.saving) return
    session.saving = true
    session.selected = emptySet()
    viewModel.savePlaylistEdit(session.browseId, draft) { left ->
        session.saving = false
        if (left == null) {
            if (PlaylistEdit.session === session) PlaylistEdit.end()
            notice(context, R.string.playlist_edit_saved, ToastGlyph.DONE)
        } else {
            // The edit stays on screen, to be saved again or cancelled.
            session.draft = left
            notice(context, R.string.playlist_edit_failed, ToastGlyph.ERROR)
        }
    }
}

private fun notice(context: Context, text: Int, glyph: ToastGlyph) {
    DialToast.makeText(context, context.getString(text), Toast.LENGTH_SHORT, glyph).show()
}

/** The top bar's pill while editing: Cancel, or Save once something changed, and the ⋯ while rows are ticked. */
@Composable
fun PlaylistEditActions(viewModel: MainViewModel) {
    val session = PlaylistEdit.session ?: return
    val context = LocalContext.current
    val changed = session.draft?.changed == true
    if (session.selected.isNotEmpty()) {
        IconButton(onClick = { ListSelection.openMenu() }) {
            Icon(
                Icons.Rounded.MoreHoriz,
                contentDescription = stringResource(R.string.more),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
    TextButton(
        enabled = !session.saving,
        onClick = { if (changed) save(context, viewModel, session) else PlaylistEdit.end() },
    ) {
        if (session.saving) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        } else {
            AnimatedContent(targetState = changed, label = "playlistEditButton") { save ->
                Text(
                    text = stringResource(if (save) R.string.save else R.string.cancel),
                    color = if (save) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Drops an edit when the page it belongs to is no longer the one open. */
@Composable
fun EndPlaylistEditElsewhere(openPage: String?) {
    LaunchedEffect(openPage) {
        if (PlaylistEdit.session?.let { it.browseId != openPage } == true) PlaylistEdit.end()
    }
}

/** The editor, over the page of [browseId] while that playlist is being edited. */
@Composable
fun PlaylistEditLayer(browseId: String, contentPadding: PaddingValues) {
    val current = PlaylistEdit.session?.takeIf { it.browseId == browseId }
    // Kept for the way out, after the session has ended.
    var last by remember { mutableStateOf<PlaylistEditSession?>(null) }
    SideEffect { if (current != null) last = current }
    // Back unticks first, then leaves the edit.
    BackHandler(enabled = current != null) {
        val session = current ?: return@BackHandler
        if (session.selected.isNotEmpty()) {
            session.selected = emptySet()
        } else if (!session.saving) {
            PlaylistEdit.end()
        }
    }
    AnimatedVisibility(
        visible = current != null,
        enter = fadeIn() + slideInVertically { it / 12 },
        exit = fadeOut(),
    ) {
        val session = current ?: last ?: return@AnimatedVisibility
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                // Nothing reaches the page underneath.
                .pointerInput(Unit) {},
        ) {
            val draft = session.draft
            if (draft == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else {
                PlaylistEditList(session, draft, contentPadding)
            }
        }
    }
}

private const val HEADER_KEY = "playlist-edit-header"

/**
 * The drag works as the reorder sheet's does: the held row is drawn [offset]
 * away from its slot, and trades places with a neighbour each time its centre
 * crosses into it.
 */
@Composable
private fun PlaylistEditList(session: PlaylistEditSession, draft: PlaylistDraft, contentPadding: PaddingValues) {
    val listState = rememberLazyListState()
    var held by remember { mutableStateOf<String?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    var autoScroll by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val edgeZone = with(density) { 56.dp.toPx() }
    val edgeSpeed = with(density) { 900.dp.toPx() }

    fun settle() {
        val key = held ?: return
        val info = listState.layoutInfo
        val dragged = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        val top = dragged.offset + offset
        val center = top + dragged.size / 2f
        val target = info.visibleItemsInfo.firstOrNull { item ->
            item.key != key && item.key != HEADER_KEY && center >= item.offset && center <= item.offset + item.size
        }
        if (target != null) {
            val now = session.draft ?: return
            val from = now.entries.indexOfFirst { it.key == key }
            val to = now.entries.indexOfFirst { it.key == target.key }
            if (from < 0 || to < 0) return
            // The list holds its place by the first visible row's key; moving
            // that row would take the list with it.
            val first = listState.firstVisibleItemIndex
            val firstOffset = listState.firstVisibleItemScrollOffset
            session.draft = now.move(from, to)
            if (dragged.index == first || target.index == first) listState.requestScrollToItem(first, firstOffset)
            offset -= (target.offset - dragged.offset).toFloat()
        }
        // Near either edge the list scrolls under the held row.
        autoScroll = when {
            top < edgeZone && listState.canScrollBackward -> -edgeSpeed
            top + dragged.size > info.viewportEndOffset - info.afterContentPadding - edgeZone &&
                listState.canScrollForward -> edgeSpeed
            else -> 0f
        }
    }

    fun end() {
        held = null
        offset = 0f
        autoScroll = 0f
    }

    LaunchedEffect(autoScroll != 0f) {
        if (autoScroll == 0f) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (held != null && autoScroll != 0f) {
            val now = withFrameNanos { it }
            val seconds = ((now - previous) / 1_000_000_000f).coerceAtMost(1f / 30f)
            previous = now
            val scrolled = listState.scrollBy(autoScroll * seconds)
            if (scrolled == 0f) break
            offset += scrolled
            settle()
        }
    }

    val ticked = session.selected
    val removeLabel = stringResource(R.string.edit_remove_from_playlist)
    val extras = remember(ticked, removeLabel) {
        listOf(
            SelectionAction(Icons.Rounded.RemoveCircleOutline, removeLabel, destructive = true) {
                session.draft = session.draft?.remove(ticked)
            },
        )
    }
    PublishListSelection(
        selected = draft.entries.filter { it.key in ticked }.map { it.song },
        onClear = { session.selected = emptySet() },
        onSelectAll = { session.selected = session.draft?.entries.orEmpty().mapTo(HashSet()) { it.key } },
        extras = extras,
    )

    // Clear of the top bar even where the page runs under it.
    val barBottom = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 68.dp
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = maxOf(contentPadding.calculateTopPadding(), barBottom),
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
    ) {
        item(key = HEADER_KEY) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(
                    text = stringResource(R.string.edit_playlist),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = session.title + " • " +
                        pluralStringResource(R.plurals.track_count_plural, draft.entries.size, draft.entries.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        items(draft.entries, key = { it.key }) { entry ->
            val dragging = held == entry.key
            EditRow(
                entry = entry,
                selected = entry.key in ticked,
                lifted = dragging,
                enabled = !session.saving,
                onToggle = {
                    val now = session.selected
                    session.selected = if (entry.key in now) now - entry.key else now + entry.key
                },
                onDragStart = {
                    held = entry.key
                    offset = 0f
                },
                onDrag = { delta ->
                    offset += delta
                    settle()
                },
                onDragEnd = ::end,
                modifier = Modifier
                    .zIndex(if (dragging) 1f else 0f)
                    .graphicsLayer { translationY = if (dragging) offset else 0f }
                    .then(if (dragging) Modifier else Modifier.animateItem(fadeInSpec = null)),
            )
        }
    }
}

@Composable
private fun EditRow(
    entry: PlaylistEntry,
    selected: Boolean,
    lifted: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = entry.song
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                when {
                    lifted -> MaterialTheme.colorScheme.surfaceVariant
                    selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    else -> Color.Transparent
                },
            )
            .toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        AsyncImage(
            model = song.artworkAt(ROW_ART_PX),
            contentDescription = null,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(7.dp))
                .thumbnailBorder(RoundedCornerShape(7.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = thumbnailContentScale(),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            ExplicitSongTitle(
                song = song,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.DragHandle,
            contentDescription = stringResource(R.string.drag_to_reorder),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(48.dp)
                .padding(12.dp)
                .pointerInput(enabled, entry.key) {
                    if (!enabled) return@pointerInput
                    detectDragGestures(
                        onDragStart = { onDragStart() },
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragEnd,
                        onDrag = { change, amount ->
                            change.consume()
                            onDrag(amount.y)
                        },
                    )
                },
        )
    }
}
