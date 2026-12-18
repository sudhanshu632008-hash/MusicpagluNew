package com.sudhanshu.musicpaglu.ui.components

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.CanvasAudioFixes
import com.sudhanshu.musicpaglu.data.LocalLinks
import com.sudhanshu.musicpaglu.data.LocalMatchScan
import com.sudhanshu.musicpaglu.data.SongDetailChoices
import com.sudhanshu.musicpaglu.data.SongFixSearch
import com.sudhanshu.musicpaglu.data.SongMetadataFixes
import com.sudhanshu.musicpaglu.data.VideoCanvases
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.canvas.CanvasRepository
import com.sudhanshu.musicpaglu.data.model.BrowseItem
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.sources.MusicSource
import com.sudhanshu.musicpaglu.data.sources.SourceKind
import com.sudhanshu.musicpaglu.data.sources.SourceRegistry
import com.sudhanshu.musicpaglu.data.sources.SourceResolver
import com.sudhanshu.musicpaglu.data.sources.SourceStream
import com.sudhanshu.musicpaglu.data.sources.TrackMatcher
import com.sudhanshu.musicpaglu.download.FileRetagger
import com.sudhanshu.musicpaglu.playback.OriginalVersion
import com.sudhanshu.musicpaglu.playback.SOURCE_YOUTUBE
import com.sudhanshu.musicpaglu.playback.SourcePins
import com.sudhanshu.musicpaglu.playback.StreamChoice
import com.sudhanshu.musicpaglu.playback.swapToVersion
import com.sudhanshu.musicpaglu.playback.toSong
import com.sudhanshu.musicpaglu.playback.retagCurrent
import com.sudhanshu.musicpaglu.playback.useSource
import com.sudhanshu.musicpaglu.ui.screens.BrowseRow
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * The searches behind the player's "Song fixes" rows: pick the
 * right music video for the Canvas, the right song for the audio, or which
 * addon plays the track. Kept out of MainActivity, which is at the JVM's
 * limits — it only places [SongFixHost] and adds [rememberSongFixChoices].
 */
object SongFixRequests {
    /** [DETAILS] searches for a song's title, artist, album and cover; [RESTORE_DETAILS] undoes that, without a sheet. */
    enum class Kind { VIDEO, SONG, SOURCE, DETAILS, RESTORE_DETAILS }

    data class Request(val kind: Kind, val song: Song)

    val request = MutableStateFlow<Request?>(null)

    fun open(kind: Kind, song: Song) {
        request.value = Request(kind, song)
    }
}

/**
 * The Controls brightness rows on the Song fixes page: light or dark lyrics (and the
 * player's text with them) for the playing [song], one pick for while its
 * album art is behind them and one for while a Canvas plays. Each tap steps
 * Auto, Light, Dark and round again; Auto leaves it to the sleeve.
 */
@Composable
fun rememberLyricsTextChoices(song: Song): List<SongMenuChoice> {
    val context = LocalContext.current
    val fixes by CanvasAudioFixes.state.collectAsStateWithLifecycle()
    fun row(overCanvas: Boolean): SongMenuChoice {
        val ink = CanvasAudioFixes.lyricInkOf(fixes, song.videoId, overCanvas)
        return SongMenuChoice(
            icon = if (overCanvas) Icons.Rounded.Movie else Icons.Rounded.Image,
            label = context.getString(if (overCanvas) R.string.lyrics_text_over_canvas else R.string.lyrics_text_over_art),
            value = context.getString(
                when (ink) {
                    null -> R.string.lyrics_text_auto
                    CanvasAudioFixes.LyricInk.LIGHT -> R.string.lyrics_text_light
                    CanvasAudioFixes.LyricInk.DARK -> R.string.lyrics_text_dark
                },
            ),
        ) {
            val next = when (ink) {
                null -> CanvasAudioFixes.LyricInk.LIGHT
                CanvasAudioFixes.LyricInk.LIGHT -> CanvasAudioFixes.LyricInk.DARK
                CanvasAudioFixes.LyricInk.DARK -> null
            }
            CanvasAudioFixes.setLyricInk(song.videoId, overCanvas, next)
        }
    }
    return listOf(row(overCanvas = false), row(overCanvas = true))
}

/**
 * The fix rows that open a search or a choice, for the playing [song]. Added
 * under the Canvas/audio fixes in the player's ⋯ menu.
 */
@Composable
fun rememberSongFixChoices(song: Song, onClose: () -> Unit): List<SongMenuChoice> {
    val context = LocalContext.current
    val fixes by CanvasAudioFixes.state.collectAsStateWithLifecycle()
    // Offered only when the album has an animated cover to use.
    val albumCanvas by produceState(false, song.videoId, song.albumName) {
        value = song.albumName != null && runCatching { CanvasRepository.albumCanvasFor(song) }.getOrNull() != null
    }
    val youTubeTrack = song.localUri == null && SourceRegistry.parseTrackKey(song.videoId) == null
    val otherSources = remember(song.videoId) {
        SourceRegistry.activeForPlayback().any { it.kind != SourceKind.YOUTUBE }
    }
    val close by rememberUpdatedState(onClose)
    // Only the listener's own files and uploads: a catalogue track's details are YouTube Music's already.
    val metadataFixes by SongMetadataFixes.fixes.collectAsStateWithLifecycle()
    val ownSong = SongMetadataFixes.canFix(song)
    val detailsFix = remember(metadataFixes, song.videoId, song.localUri) { SongMetadataFixes.fixOf(song) }
    return buildList {
        add(
            SongMenuChoice(
                icon = Icons.Rounded.VideoLibrary,
                label = context.getString(R.string.song_fix_find_video),
            ) {
                close()
                SongFixRequests.open(SongFixRequests.Kind.VIDEO, song)
            },
        )
        if (youTubeTrack) {
            add(
                SongMenuChoice(
                    icon = Icons.Rounded.LibraryMusic,
                    label = context.getString(R.string.song_fix_find_song),
                ) {
                    close()
                    SongFixRequests.open(SongFixRequests.Kind.SONG, song)
                },
            )
        }
        if (ownSong) {
            add(
                SongMenuChoice(
                    icon = Icons.Rounded.EditNote,
                    label = context.getString(R.string.song_fix_find_details),
                ) {
                    close()
                    SongFixRequests.open(SongFixRequests.Kind.DETAILS, song)
                },
            )
        }
        if (detailsFix != null) {
            add(
                SongMenuChoice(
                    icon = Icons.Rounded.Restore,
                    label = context.getString(R.string.song_fix_restore_details),
                    description = context.getString(R.string.song_fix_restore_details_detail, detailsFix.original.title),
                ) {
                    close()
                    SongFixRequests.open(SongFixRequests.Kind.RESTORE_DETAILS, song)
                },
            )
        }
        if (albumCanvas && song.videoId !in fixes.albumArtCanvas) {
            add(
                SongMenuChoice(
                    icon = Icons.Rounded.AutoAwesome,
                    label = context.getString(R.string.song_fix_album_art),
                ) {
                    close()
                    CanvasRepository.forget(song)
                    CanvasAudioFixes.useAlbumArt(song.videoId)
                },
            )
        }
    }
}

/**
 * Shows whichever fix search was asked for, and plays a song the listener
 * picked earlier wherever its original turns up again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongFixHost(
    controller: MediaController?,
    currentSong: Song?,
    onNotice: (ToastGlyph, String) -> Unit,
    /** The player's recording, for the sheet's glass when it opens over the player. */
    backdrop: com.sudhanshu.musicpaglu.ui.components.backdrop.Backdrop? = null,
    /** The player's style, when it opens over the player. */
    style: com.sudhanshu.musicpaglu.data.settings.AppStyle? = null,
) {
    val context = LocalContext.current
    // A song (not a video: those go through the audio switch, which reads the
    // same picks) the listener replaced by hand plays its pick from now on.
    LaunchedEffect(currentSong?.videoId) {
        val song = currentSong ?: return@LaunchedEffect
        if (song.isVideo) return@LaunchedEffect
        val pick = CanvasAudioFixes.songPick(song.videoId) ?: return@LaunchedEffect
        val c = controller ?: return@LaunchedEffect
        if (c.currentMediaItem?.mediaId != song.videoId) return@LaunchedEffect
        c.swapToVersion(pick.withQueueOf(song), fromStart = c.currentPosition < FRESH_START_MS)
    }

    val request by SongFixRequests.request.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    // The playing item, when it is [song]: what a rename or restore is applied to.
    fun playing(song: Song) = controller?.takeIf { it.currentMediaItem?.mediaId == song.videoId }
    LaunchedEffect(request) {
        val restoring = request?.takeIf { it.kind == SongFixRequests.Kind.RESTORE_DETAILS } ?: return@LaunchedEffect
        SongFixRequests.request.value = null
        val c = playing(restoring.song)
        val base = c?.currentMediaItem?.toSong() ?: restoring.song
        val original = SongMetadataFixes.restore(base) ?: return@LaunchedEffect
        c?.retagCurrent(original)
        onNotice(ToastGlyph.DONE, context.getString(R.string.song_fix_details_restored))
    }
    // Saving the details into the file itself, for a listener who asked for
    // that in Settings. [song] is the song as it now reads.
    fun report(outcome: FileRetagger.Outcome, song: Song) {
        if (outcome == FileRetagger.Outcome.Saved) {
            // The player still has the old file open, and the audio has moved
            // inside it. Reopened at the same spot, the same way another
            // version of a song is swapped in.
            playing(song)?.swapToVersion(song, fromStart = false)
        }
        onNotice(
            if (outcome == FileRetagger.Outcome.Saved) ToastGlyph.DONE else ToastGlyph.WARNING,
            context.getString(
                when (outcome) {
                    FileRetagger.Outcome.Saved -> R.string.song_fix_details_saved
                    FileRetagger.Outcome.Unsupported -> R.string.song_fix_details_unsupported
                    FileRetagger.Outcome.Failed -> R.string.song_fix_details_failed
                    FileRetagger.Outcome.Denied, is FileRetagger.Outcome.NeedsAccess -> R.string.song_fix_details_denied
                },
            ),
        )
    }
    // A rewrite Android wants the listener's leave for, held while it asks.
    var awaitingAccess by remember { mutableStateOf<Pair<FileRetagger.Pending, Song>?>(null) }
    val askAccess = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val (pending, song) = awaitingAccess ?: return@rememberLauncherForActivityResult
        awaitingAccess = null
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch { report(FileRetagger.finish(context, pending), song) }
        } else {
            FileRetagger.discard(pending)
            report(FileRetagger.Outcome.Denied, song)
        }
    }
    val open = request?.takeUnless { it.kind == SongFixRequests.Kind.RESTORE_DETAILS } ?: return
    val dismiss = { SongFixRequests.request.value = null }
    SlideDownBottomSheet(
        onDismissRequest = dismiss,
        // Straight to its full height: with a half-open stop the sheet opened
        // small, and fell back to it when a pick changed what it held.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // The searches and the compare page take the screen; the short list of
        // sources stays as tall as it is.
        fullScreen = open.kind != SongFixRequests.Kind.SOURCE,
        containerColor = MaterialTheme.colorScheme.background,
        // Opened from the player's menu as often as from a page: over the
        // player it bends the player's own recording, in the player's style,
        // and over a page the page. It was a solid fill, black in the dark theme.
        glass = true,
        backdrop = backdrop,
        style = style,
    ) {
        when (open.kind) {
            SongFixRequests.Kind.VIDEO -> SearchPicker(
                title = stringResource(R.string.song_fix_find_video),
                about = stringResource(R.string.song_fix_find_video_about),
                song = open.song,
                current = CanvasAudioFixes.pairedVideo(open.song.videoId) ?: VideoCanvases.pictureFor(open.song.videoId),
                search = YtMusicRepository::searchVideos,
            ) { video ->
                CanvasRepository.forget(open.song)
                CanvasAudioFixes.pairVideo(open.song.videoId, video.videoId)
                dismiss()
                onNotice(ToastGlyph.DONE, context.getString(R.string.song_fix_video_paired))
            }
            SongFixRequests.Kind.SONG -> SearchPicker(
                title = stringResource(R.string.song_fix_find_song),
                about = stringResource(R.string.song_fix_find_song_about),
                song = open.song,
                current = open.song.videoId,
                search = YtMusicRepository::searchSongsForFix,
                albums = true,
            ) { picked ->
                dismiss()
                if (picked.videoId == open.song.videoId) return@SearchPicker
                // A song standing in for a music video: the pick answers for
                // the video, and keeps that video's picture as its Canvas.
                val source = VideoCanvases.sourceOf(open.song.videoId)
                    ?: open.song.videoId.takeIf { open.song.isVideo }
                CanvasAudioFixes.pickSong(source ?: open.song.videoId, picked)
                if (source != null) VideoCanvases.link(picked.videoId, source)
                val c = controller
                if (c != null && c.currentMediaItem?.mediaId == open.song.videoId) {
                    val playing = c.currentMediaItem?.toSong() ?: open.song
                    c.swapToVersion(
                        picked.copy(isVideoOrigin = source != null).withQueueOf(playing),
                        fromStart = c.currentPosition < FRESH_START_MS,
                    )
                }
                onNotice(ToastGlyph.DONE, context.getString(R.string.song_fix_song_picked))
            }
            SongFixRequests.Kind.DETAILS -> {
                // The song picked from the search, while its details are
                // compared with the file's own.
                var comparing by remember(open) { mutableStateOf<Song?>(null) }
                // Kept while the compare page is up, so Back returns to the same list or album.
                val picker = remember(open) { SongFixPickerState(open.song) }
                val found = comparing
                if (found == null) {
                    SearchPicker(
                        title = stringResource(R.string.song_fix_find_details),
                        about = stringResource(R.string.song_fix_find_details_about),
                        song = open.song,
                        current = SongMetadataFixes.fixOf(open.song)?.details?.matchedVideoId,
                        search = YtMusicRepository::searchSongsForFix,
                        albums = true,
                        state = picker,
                    ) { picked -> comparing = picked }
                } else {
                    val base = playing(open.song)?.currentMediaItem?.toSong() ?: open.song
                    SongDetailCompare(
                        // A song fixed before is compared as it read before that.
                        initial = remember(found) {
                            val before = SongMetadataFixes.fixOf(base)
                            SongDetailChoices.of(
                                before?.original ?: SongMetadataFixes.Details.of(base),
                                found,
                            ).copy(
                                // As it was left: a song fixed unlinked opens with the switch off.
                                linkToFound = SongDetailChoices.linkedBefore(
                                    fixed = before != null,
                                    fixLinked = before?.details?.linkedVideoId != null,
                                    linkedNow = LocalLinks.linkFor(open.song) != null,
                                ),
                            )
                        },
                        fromFile = FileRetagger.fileOf(base) != null,
                        canSaveToFile = FileRetagger.fileOf(base) != null,
                        canLink = LocalLinks.linkKeyOf(open.song) != null,
                        onBack = { comparing = null },
                    ) { choices ->
                        dismiss()
                        scope.launch {
                            // A search row can leave off the album and artist ids that
                            // Open album and Open artist need.
                            val match = runCatching { LocalLinks.withIds(found) }.getOrDefault(found)
                            val c = playing(open.song)
                            val playingNow = c?.currentMediaItem?.toSong() ?: open.song
                            // The song it is used as is kept with the fix, whichever
                            // details were kept: see SongMetadataFixes.Details.linkedVideoId.
                            val linked = choices.linkToFound && LocalLinks.linkKeyOf(open.song) != null
                            val renamed = SongMetadataFixes.fix(playingNow, choices.resolve(match), linked) ?: return@launch
                            // A file is tied to the track too, which is what its menu's
                            // Open artist and Open album follow.
                            // Or not, when the listener turned that off: a match made before is let go.
                            val linkKey = LocalLinks.linkKeyOf(open.song)
                            if (linkKey != null) {
                                if (choices.linkToFound) {
                                    LocalLinks.link(open.song, match)
                                    LocalMatchScan.settled(linkKey)
                                } else if (LocalLinks.linkFor(open.song)?.videoId == match.videoId) {
                                    LocalLinks.unlink(open.song)
                                }
                            }
                            c?.retagCurrent(renamed)
                            val file = FileRetagger.fileOf(playingNow).takeIf { AppSettings.writeSongFixToFile.value }
                            if (file == null) {
                                onNotice(ToastGlyph.DONE, context.getString(R.string.song_fix_details_picked))
                                return@launch
                            }
                            // Only the found cover is fetched and written: keeping the
                            // file's own leaves the picture in it alone.
                            val cover = match.thumbnailUrl.takeIf { choices.useFoundCover }
                            val outcome = FileRetagger.write(context, file, renamed, cover)
                            if (outcome is FileRetagger.Outcome.NeedsAccess) {
                                awaitingAccess?.let { FileRetagger.discard(it.first) }
                                awaitingAccess = outcome.pending to renamed
                                runCatching {
                                    askAccess.launch(IntentSenderRequest.Builder(outcome.sender).build())
                                }.onFailure {
                                    awaitingAccess = null
                                    FileRetagger.discard(outcome.pending)
                                    report(FileRetagger.Outcome.Denied, renamed)
                                }
                            } else {
                                report(outcome, renamed)
                            }
                        }
                    }
                }
            }
            SongFixRequests.Kind.RESTORE_DETAILS -> Unit
            SongFixRequests.Kind.SOURCE -> SourcePicker(song = open.song) { configId ->
                dismiss()
                controller?.takeIf { it.currentMediaItem?.mediaId == open.song.videoId }?.useSource(configId)
                onNotice(ToastGlyph.DONE, context.getString(R.string.song_fix_source_picked))
            }
        }
    }
}

/** The queue bookkeeping of [from], carried onto the song replacing it. */
private fun Song.withQueueOf(from: Song): Song = copy(
    queueTier = from.queueTier,
    queueEntryId = from.queueEntryId,
    radioName = from.radioName,
    playbackSource = from.playbackSource,
    playbackSourceType = from.playbackSourceType,
    playbackSourceId = from.playbackSourceId,
)

/** A swap this close to the start plays the pick from its own beginning. */
private const val FRESH_START_MS = 3_000L

/**
 * Where a [SearchPicker] is: its two searches, their answers, and the album
 * open from the Albums search. Held outside the picker by "Find this song's
 * details", so that going back from the compare page lands where the pick
 * was made, with nothing searched again.
 */
@Stable
internal class SongFixPickerState(song: Song) {
    /** The Albums search is shown, not the Songs search. */
    var showAlbums by mutableStateOf(false)
    var songQuery by mutableStateOf(SongFixSearch.songQuery(song))
    var songAsked by mutableStateOf(songQuery)
    /** Null while the search runs. */
    var songsFound by mutableStateOf<Result<List<Song>>?>(null)
    /** The query [songsFound] answers. */
    var songsFor: String? = null
    var albumQuery by mutableStateOf(SongFixSearch.albumQuery(song))
    var albumAsked by mutableStateOf(albumQuery)
    var albumsFound by mutableStateOf<Result<List<BrowseItem>>?>(null)
    var albumsFor: String? = null
    /** The album whose tracks are shown, from the Albums search. */
    var album by mutableStateOf<BrowseItem?>(null)
    var tracks by mutableStateOf<Result<List<Song>>?>(null)
    /** The album [tracks] are of. */
    var tracksFor: String? = null
}

/** [block]'s answer, with a cancel let through rather than kept as a failure. */
private suspend fun <T> answer(block: suspend () -> Result<T>): Result<T> =
    runCatching { block().getOrThrow() }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }

@Composable
private fun SearchPicker(
    title: String,
    about: String,
    song: Song,
    current: String?,
    search: suspend (String) -> Result<List<Song>>,
    /**
     * Offer an Albums search next to the Songs search, to find a song by its
     * album and pick it from the album's tracks. For a song that YouTube
     * Music's Songs search shows on another release only.
     */
    albums: Boolean = false,
    state: SongFixPickerState = remember(song.videoId) { SongFixPickerState(song) },
    onPick: (Song) -> Unit,
) {
    val accent = LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.primary
    LaunchedEffect(state.songAsked) {
        val asked = state.songAsked
        if (state.songsFor == asked && state.songsFound != null) return@LaunchedEffect
        state.songsFound = null
        state.songsFound = answer { search(asked) }
        state.songsFor = asked
    }
    val showAlbums = albums && state.showAlbums
    LaunchedEffect(state.albumAsked, showAlbums) {
        val asked = state.albumAsked
        if (!showAlbums || (state.albumsFor == asked && state.albumsFound != null)) return@LaunchedEffect
        state.albumsFound = null
        state.albumsFound = answer { YtMusicRepository.searchAlbums(asked) }
        state.albumsFor = asked
    }
    val album = state.album.takeIf { showAlbums }
    LaunchedEffect(album?.browseId) {
        val opened = album ?: return@LaunchedEffect
        if (state.tracksFor == opened.browseId && state.tracks != null) return@LaunchedEffect
        state.tracks = null
        state.tracks = answer { YtMusicRepository.albumTracksForFix(opened) }
        state.tracksFor = opened.browseId
    }
    // Back from an album's tracks goes to the albums, not out of the sheet.
    BackHandler(enabled = album != null) { state.album = null }
    @Composable
    fun songRows(rows: List<Song>) = rows.forEach { row ->
        SongRow(
            song = row,
            onClick = { onPick(row) },
            isCurrent = row.videoId == current,
            activeTint = accent,
            showMore = false,
            rowBackground = Color.Transparent,
        )
    }
    Column(Modifier.fillMaxSize().padding(bottom = 24.dp)) {
        Header(title, about)
        if (album != null) {
            AlbumBar(album) { state.album = null }
            Found(state.tracks, accent) { songRows(it) }
            return@Column
        }
        PillTextField(
            value = if (showAlbums) state.albumQuery else state.songQuery,
            onValueChange = { if (showAlbums) state.albumQuery = it else state.songQuery = it },
            placeholder = stringResource(R.string.song_fix_search_hint),
            modifier = Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER).padding(bottom = 8.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    if (showAlbums) {
                        if (state.albumQuery.isNotBlank()) state.albumAsked = state.albumQuery.trim()
                    } else if (state.songQuery.isNotBlank()) {
                        state.songAsked = state.songQuery.trim()
                    }
                },
            ),
        )
        if (albums) SearchKinds(showAlbums) { state.showAlbums = it }
        if (showAlbums) {
            Found(state.albumsFound, accent) { found ->
                found.forEach { item -> BrowseRow(item = item, onClick = { state.album = item }) }
            }
        } else {
            Found(state.songsFound, accent) { songRows(it) }
        }
    }
}

/** A search's answer: a spinner while it runs, a line when it failed or found nothing, else its [rows], scrolling. */
@Composable
private fun <T> ColumnScope.Found(result: Result<List<T>>?, accent: Color, rows: @Composable (List<T>) -> Unit) {
    when {
        result == null -> Loading(accent)
        result.isFailure || result.getOrNull().isNullOrEmpty() -> Message(
            stringResource(if (result.isFailure) R.string.song_fix_search_failed else R.string.song_fix_search_none),
        )
        else -> Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            rows(result.getOrThrow())
        }
    }
}

/** Songs or Albums: which search the picker shows. The same pills as Search's filters. */
@Composable
private fun SearchKinds(showAlbums: Boolean, onPick: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER).padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(false to R.string.songs, true to R.string.albums).forEach { (albums, label) ->
            val selected = albums == showAlbums
            Box(
                Modifier
                    .clip(SEARCH_KIND_SHAPE)
                    .background(
                        if (selected) MaterialTheme.colorScheme.onBackground
                        else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
                    )
                    .selectable(selected = selected, role = Role.Tab) { onPick(albums) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
            }
        }
    }
}

private val SEARCH_KIND_SHAPE = RoundedCornerShape(12.dp)

/** Over an album's tracks: back to the albums, and which album this is. */
@Composable
private fun AlbumBar(album: BrowseItem, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = PAGE_GUTTER, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (album.subtitle.isNotBlank()) Text(
                text = album.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Every enabled source other than YouTube, each saying whether it has the
 * song, and YouTube's own upload last. A source without a match can't be
 * picked.
 */
@Composable
internal fun SourcePicker(song: Song, showHeader: Boolean = true, onPick: (String) -> Unit) {
    val accent = LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.primary
    val pins by SourcePins.pins.collectAsStateWithLifecycle()
    val revertedIds by OriginalVersion.pinned.collectAsStateWithLifecycle()
    val serving = remember(song.videoId) { StreamChoice.of(song.videoId)?.sourceConfigId }
    val matches by produceState<List<Pair<MusicSource, SourceStream?>>?>(null, song.videoId) {
        value = SourceResolver.matchesAcross(
            TrackMatcher.Target(
                title = song.title,
                artist = song.artist,
                durationSec = TrackMatcher.secondsOf(song.durationText),
                album = song.albumName,
                isExplicit = song.isExplicit,
                isVideo = false,
            ),
        ).also { found ->
            // Handed to the service, so a pick plays without searching again.
            found.forEach { (source, stream) -> if (stream != null) SourcePins.offer(song.videoId, source.configId, stream) }
        }
    }
    val chosen = pins[song.videoId] ?: SOURCE_YOUTUBE.takeIf { song.videoId in revertedIds } ?: serving
    Column(
        Modifier
            .fillMaxWidth()
            // Grows to the list as it comes in, rather than jumping to it.
            .animateContentSize(tween(SOURCE_LIST_GROW_MS, easing = FastOutSlowInEasing))
            .padding(bottom = 24.dp),
    ) {
        if (showHeader) Header(stringResource(R.string.song_fix_pick_source), stringResource(R.string.song_fix_pick_source_about))
        androidx.compose.animation.AnimatedContent(
            targetState = matches,
            transitionSpec = {
                androidx.compose.animation.fadeIn(tween(220, delayMillis = 60)) togetherWith
                    androidx.compose.animation.fadeOut(tween(140))
            },
            contentKey = { it == null },
            label = "sourcePickerList",
        ) { list ->
        if (list == null) {
            Column {
                Loading(accent)
                Message(stringResource(R.string.song_fix_source_searching))
            }
        } else {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                list.forEachIndexed { index, (source, stream) ->
                    SourceRowIn(index) {
                    SourceRow(
                        name = source.displayName,
                        detail = stream?.format?.summary?.takeIf { it.isNotBlank() }
                            ?.let { stringResource(R.string.song_fix_source_match, it) }
                            ?: stringResource(if (stream != null) R.string.song_fix_source_match_plain else R.string.song_fix_source_none),
                        enabled = stream != null,
                        current = chosen == source.configId,
                        accent = accent,
                    ) { onPick(source.configId) }
                    }
                }
                SourceRowIn(list.size) {
                SourceRow(
                    name = stringResource(R.string.song_fix_source_youtube),
                    detail = "",
                    enabled = true,
                    current = chosen == SOURCE_YOUTUBE,
                    accent = accent,
                ) { onPick(SOURCE_YOUTUBE) }
                }
            }
        }
        }
    }
}

/** How long the picker takes to grow to its list, and how far apart its rows come in. */
private const val SOURCE_LIST_GROW_MS = 280
private const val SOURCE_ROW_STAGGER_MS = 35

/**
 * One row of the source picker coming in: up a little from below and fading
 * in, [index] steps after the first, so the list arrives as a run, not at once.
 */
@Composable
private fun SourceRowIn(index: Int, content: @Composable () -> Unit) {
    val shown = remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } }
    androidx.compose.animation.AnimatedVisibility(
        visibleState = shown,
        enter = androidx.compose.animation.fadeIn(
            tween(220, delayMillis = (index * SOURCE_ROW_STAGGER_MS).coerceAtMost(300)),
        ) + androidx.compose.animation.slideInVertically(
            tween(260, delayMillis = (index * SOURCE_ROW_STAGGER_MS).coerceAtMost(300), easing = FastOutSlowInEasing),
        ) { it / 3 },
    ) {
        content()
    }
}

@Composable
private fun SourceRow(
    name: String,
    detail: String,
    enabled: Boolean,
    current: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            // The press inset from the page's sides and rounded: see [insetRowPress].
            .insetRowPress(
                press = Modifier.clickable(enabled = enabled, onClick = onClick),
                gutter = PAGE_GUTTER,
                top = 12.dp,
                bottom = 12.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = when {
                    current -> accent
                    enabled -> MaterialTheme.colorScheme.onBackground
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                },
            )
            if (detail.isNotBlank()) Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.6f),
            )
        }
        if (current) {
            Box(Modifier.width(8.dp))
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun Header(title: String, about: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = PAGE_GUTTER),
    )
    Text(
        text = about,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 4.dp, bottom = 12.dp),
    )
}

@Composable
private fun Loading(accent: Color) {
    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun Message(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 16.dp),
    )
}
