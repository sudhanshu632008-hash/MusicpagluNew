package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.sharedui.resources.Res
import com.sudhanshu.musicpaglu.sharedui.resources.spotify_logo
import com.sudhanshu.musicpaglu.data.model.PlaylistPrivacy
import com.sudhanshu.musicpaglu.data.model.ROW_ART_PX
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.UserPlaylist
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.ui.components.thumbnailBorder
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import java.util.Locale

/**
 * Where a track goes: one of the account's playlists, or a new one.
 *
 * Two panels in one sheet rather than a sheet that opens a dialog. Creating a
 * playlist here is nearly always in service of adding the track that opened
 * this — so the form comes back to the same place, and the create request
 * carries the track with it instead of leaving a new empty playlist behind
 * for the user to add to a second time.
 *
 * [songs] is empty when the flow started from the Library tab rather than
 * from a track, which is the one case where the header has no track to draw
 * and "New playlist" is the whole point of the sheet. More than one is a
 * multi-selection: the header counts them instead of drawing one.
 *
 * Playlists are ticked rather than picked: one track often belongs in more
 * than one list, and a sheet that closed on the first tap meant opening it
 * again for each. [onAdd] gets every ticked playlist at once.
 *
 * [offline] is the same sheet over the device's own playlists, for a track
 * that is a file on it: nothing is saved to the account, so the new-playlist
 * form says where it goes instead and has no visibility to pick.
 */
@Composable
fun PlaylistPickerSheet(
    playlists: List<UserPlaylist>,
    loading: Boolean,
    onAdd: (List<UserPlaylist>) -> Unit,
    onCreate: (String, PlaylistPrivacy) -> Unit,
    modifier: Modifier = Modifier,
    songs: List<Song> = emptyList(),
    startCreating: Boolean = false,
    /** Offered under Create on the new-playlist form: a playlist brought over from Spotify instead. */
    onImportSpotify: (() -> Unit)? = null,
    offline: Boolean = false,
    /**
     * The playlists that already hold the track: shown ticked, and tapping one
     * unticks it, which [onRemove] then takes the track out of.
     */
    members: Set<String> = emptySet(),
    onRemove: ((List<UserPlaylist>) -> Unit)? = null,
    /** Room under the button; less where the picker is a page of a menu that has its own. */
    bottomPadding: androidx.compose.ui.unit.Dp = 24.dp,
) {
    var creating by remember { mutableStateOf(startCreating) }
    // By id rather than by value: the list is re-fetched under an open sheet,
    // and a refreshed row must stay ticked. The playlists changed from how
    // they are now: a tick added to one without the track, or taken from one
    // with it.
    var selected by remember { mutableStateOf(emptySet<String>()) }

    if (creating) {
        NewPlaylistForm(
            // Nowhere to go back to when the sheet opened straight onto the
            // form; the sheet's own dismiss is the way out.
            onBack = if (startCreating) null else ({ creating = false }),
            onCreate = onCreate,
            onImportSpotify = onImportSpotify,
            offline = offline,
            modifier = modifier,
        )
        return
    }

    Column(modifier.fillMaxWidth()) {
        when (songs.size) {
            0 -> Unit
            1 -> SheetTrackHeader(songs.single())
            else -> Text(
                text = "${songs.size} ${stringResource(R.string.selected)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            )
        }
        if (songs.isNotEmpty()) {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        }
        SheetHeading(
            stringResource(if (songs.isNotEmpty()) R.string.add_to_playlist else R.string.your_playlists)
                .uppercase(Locale.getDefault()),
        )

        ActionRow(
            icon = BitChordIcons.Plus,
            label = stringResource(R.string.new_playlist),
            onClick = { creating = true },
        )

        when {
            // Only while there is nothing to show: re-fetching under a list
            // that is already up would replace it with a spinner for no gain.
            loading && playlists.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(26.dp),
                )
            }

            playlists.isEmpty() -> Text(
                text = stringResource(R.string.no_playlists_yet),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
            )

            else -> {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 6.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline,
                )
                // Capped so a long list can't push the sheet past the screen;
                // it scrolls inside the sheet instead.
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(playlists, key = { it.playlistId }) { playlist ->
                        val ticked = (playlist.playlistId in members) != (playlist.playlistId in selected)
                        PlaylistRow(
                            playlist = playlist,
                            selected = ticked,
                            onClick = {
                                val id = playlist.playlistId
                                selected = if (id in selected) selected - id else selected + id
                            },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                val adds = playlists.filter { it.playlistId in selected && it.playlistId !in members }
                val removes = playlists.filter { it.playlistId in selected && it.playlistId in members }
                Button(
                    onClick = {
                        if (adds.isNotEmpty()) onAdd(adds)
                        if (removes.isNotEmpty()) onRemove?.invoke(removes)
                    },
                    enabled = adds.isNotEmpty() || (removes.isNotEmpty() && onRemove != null),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                ) {
                    Text(
                        when {
                            // Taking the track out of a playlist is saved, not added.
                            removes.isNotEmpty() -> stringResource(R.string.save)
                            adds.isEmpty() -> stringResource(R.string.add_to_playlist)
                            else -> pluralStringResource(R.plurals.add_to_playlists_count, adds.size, adds.size)
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(bottomPadding))
    }
}

@Composable
private fun PlaylistRow(playlist: UserPlaylist, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = playlist.thumbnailUrl.artworkAt(ROW_ART_PX),
            contentDescription = null,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(7.dp))
                .thumbnailBorder(RoundedCornerShape(7.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
                contentScale = com.sudhanshu.musicpaglu.ui.components.thumbnailContentScale(),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = playlist.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (playlist.subtitle.isNotBlank()) {
                Text(
                    text = com.sudhanshu.musicpaglu.ui.components.OwnerMask.hide(playlist.subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * Name and visibility, and nothing else. YouTube also takes a description,
 * which nobody fills in from a phone at the moment of saving a song.
 */
@Composable
private fun NewPlaylistForm(
    onBack: (() -> Unit)?,
    onCreate: (String, PlaylistPrivacy) -> Unit,
    onImportSpotify: (() -> Unit)? = null,
    offline: Boolean,
    modifier: Modifier = Modifier,
) {
    var name by remember { mutableStateOf("") }
    var privacy by remember { mutableStateOf(PlaylistPrivacy.PRIVATE) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // The form exists to be typed into; opening it with the keyboard already
    // up saves the tap that would otherwise always follow.
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val submit: () -> Unit = {
        if (name.isNotBlank()) {
            focusManager.clearFocus()
            onCreate(name, privacy)
        }
    }

    // As above: the keyboard is up from the moment this opens, and "Create
    // playlist" is below the fold without this.
    Column(
        modifier
            .fillMaxWidth()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // As much room above the heading as under it, to the line.
                .padding(start = if (onBack != null) 8.dp else 22.dp, end = 22.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            onBack?.let {
                IconButton(onClick = it) {
                    Icon(
                        BitChordIcons.ChevronBack,
                        contentDescription = stringResource(R.string.back),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.new_playlist),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(
                        if (offline) R.string.saved_on_this_device else R.string.saved_to_youtube_music_account,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 16.dp)
                .background(com.sudhanshu.musicpaglu.ui.components.fieldFill(MaterialTheme.colorScheme.surfaceVariant), RoundedCornerShape(11.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (name.isEmpty()) {
                    Text(
                        text = stringResource(R.string.playlist_name),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
            if (name.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { name = "" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.clear_name),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // A playlist on the device is seen by whoever holds the device.
        if (!offline) {
            SheetHeading(stringResource(R.string.who_can_see_it).uppercase(Locale.getDefault()))
            // One connected group, as Material 3's split buttons: the picked
            // one with its word, the others their glyph alone, so no word wraps.
            // Across the form's width. Every segment carries its word where all
            // three fit on one line; else the picked one alone, the others
            // their glyph, so no word ever wraps.
            androidx.compose.foundation.layout.BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 4.dp),
            ) {
                val options = PlaylistPrivacy.entries
                val measurer = androidx.compose.ui.text.rememberTextMeasurer()
                val style = MaterialTheme.typography.titleMedium
                val density = androidx.compose.ui.platform.LocalDensity.current
                val labels = options.map { it.label }
                val allWords = remember(labels, maxWidth, style, density) {
                    with(density) {
                        val each = (maxWidth - SPLIT_GAP * (options.size - 1)) / options.size
                        val room = (each - PRIVACY_SEGMENT_CHROME).toPx()
                        labels.all { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width <= room }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SPLIT_GAP),
                ) {
                    options.forEachIndexed { index, option ->
                        val selected = option == privacy
                        PrivacySegment(
                            icon = option.icon,
                            label = option.label,
                            selected = selected,
                            showLabel = allWords || selected,
                            first = index == 0,
                            last = index == options.lastIndex,
                            onClick = { privacy = option },
                            modifier = if (allWords || selected) Modifier.weight(1f) else Modifier,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = submit,
            enabled = name.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
        ) {
            Text(stringResource(R.string.create_playlist))
        }
        if (onImportSpotify != null) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    focusManager.clearFocus()
                    onImportSpotify()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
            ) {
                Icon(
                    painter = org.jetbrains.compose.resources.painterResource(Res.drawable.spotify_logo),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.import_from_spotify))
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

/**
 * The rename panel of [BrowseActionsSheet], which swaps itself out for this
 * rather than opening a dialog over itself — same reason the create form lives
 * inside [PlaylistPickerSheet].
 */
@Composable
internal fun RenamePlaylistForm(
    playlist: UserPlaylist,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by remember { mutableStateOf(playlist.title) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val submit: () -> Unit = {
        if (name.isNotBlank()) {
            focusManager.clearFocus()
            onRename(name)
        }
    }

    // The form opens with the keyboard already up, which on a bottom sheet
    // would otherwise sit over the button the form exists to reach.
    Column(
        modifier
            .fillMaxWidth()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 22.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    BitChordIcons.ChevronBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = stringResource(R.string.rename_playlist),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 16.dp)
                .background(com.sudhanshu.musicpaglu.ui.components.fieldFill(MaterialTheme.colorScheme.surfaceVariant), RoundedCornerShape(11.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
            )
        }
        Button(
            onClick = submit,
            enabled = name.isNotBlank() && name != playlist.title,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
        ) {
            Text(stringResource(R.string.save_name))
        }
        Spacer(Modifier.height(28.dp))
    }
}

/**
 * The glyph that says what a visibility actually means — a padlock, a shared
 * link, a globe. Three words that all sound like degrees of the same thing
 * read much faster as three different shapes.
 */
private val PlaylistPrivacy.icon: ImageVector
    get() = when (this) {
        PlaylistPrivacy.PRIVATE -> Icons.Rounded.Lock
        PlaylistPrivacy.UNLISTED -> Icons.Rounded.Link
        PlaylistPrivacy.PUBLIC -> Icons.Rounded.Public
    }

/**
 * One segment of the visibility group: its outer end round where it is the
 * group's first or last, its inner corners small ([splitSegmentShape]). The
 * picked one carries its word beside its glyph and grows to fit it; the
 * others are their glyph alone, named for a screen reader.
 */
@Composable
private fun PrivacySegment(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
    /** Its word beside its glyph: where all three fit, or for the picked one. */
    showLabel: Boolean = selected,
    modifier: Modifier = Modifier,
) {
    val fill by androidx.compose.animation.animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        androidx.compose.animation.core.tween(PRIVACY_SEGMENT_MS),
        label = "privacyFill",
    )
    val content by androidx.compose.animation.animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        androidx.compose.animation.core.tween(PRIVACY_SEGMENT_MS),
        label = "privacyInk",
    )
    Row(
        modifier = modifier
            .height(PRIVACY_SEGMENT_HEIGHT)
            .clip(splitSegmentShape(first, last))
            .background(fill)
            .clickable(role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .animateContentSize(
                androidx.compose.animation.core.spring(
                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
                ),
            )
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = if (showLabel) null else label,
            tint = content,
            modifier = Modifier.size(18.dp),
        )
        androidx.compose.animation.AnimatedVisibility(
            visible = showLabel,
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(PRIVACY_SEGMENT_MS)) +
                androidx.compose.animation.expandHorizontally(androidx.compose.animation.core.tween(PRIVACY_SEGMENT_MS)),
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(PRIVACY_SEGMENT_MS / 2)) +
                androidx.compose.animation.shrinkHorizontally(androidx.compose.animation.core.tween(PRIVACY_SEGMENT_MS)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = content,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

private val PRIVACY_SEGMENT_HEIGHT = 40.dp

/** What a segment takes beside its word: its padding, glyph and the space between. */
private val PRIVACY_SEGMENT_CHROME = 16.dp * 2 + 18.dp + 8.dp
private const val PRIVACY_SEGMENT_MS = 220
