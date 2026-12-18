package com.sudhanshu.musicpaglu.ui.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.sources.TrackMatcher
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.sources.MusicSource
import com.sudhanshu.musicpaglu.data.sources.SourceKind
import com.sudhanshu.musicpaglu.data.sources.SourceResolver
import com.sudhanshu.musicpaglu.data.sources.SourceStream
import com.sudhanshu.musicpaglu.download.DownloadStore
import com.sudhanshu.musicpaglu.download.Downloads
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import dev.chrisbanes.haze.HazeState
import kotlin.coroutines.cancellation.CancellationException

/**
 * The "Download from" window: a song not yet downloaded, held on its Download
 * button, asks every source and addon for it at once and lists what each has,
 * for the listener to pick where the file comes from. See [DownloadSourceHost].
 */
object DownloadSourcePicker {
    var song by mutableStateOf<Song?>(null)
        private set

    /** Opens the window for [song]; nothing for a song already downloading. */
    fun open(song: Song) {
        if (Downloads.active.value[song.videoId] != null) return
        this.song = song
    }

    fun close() {
        song = null
    }
}

/** Where one source's search for the song stands. */
internal sealed interface DownloadChoice {
    data object Searching : DownloadChoice
    data object NoMatch : DownloadChoice

    /** Found, as [summary] (codec, rate, depth); [keepable] false where this device can't file that codec. */
    data class Found(val summary: String, val keepable: Boolean) : DownloadChoice
}

/** A source's answer as a row shows it. Pure, for the tests. */
internal fun downloadChoiceOf(stream: SourceStream?, keepable: (String?) -> Boolean): DownloadChoice =
    if (stream == null) DownloadChoice.NoMatch else DownloadChoice.Found(stream.format.summary, keepable(stream.format.codec))

/**
 * Draws the "Download from" window while [DownloadSourcePicker] has a song:
 * the card springs in over a scrim, every source's row is there at once with
 * a loading wave until its answer lands (so nothing moves), and back follows
 * the finger, shrinking the card, as the other popups do. Back, a tap
 * outside or Done closes it and stops the searches still running. Placed
 * once, over the whole app.
 */
@Composable
fun DownloadSourceHost(hazeState: HazeState) {
    val asked = DownloadSourcePicker.song
    var shown by remember { mutableStateOf<Song?>(null) }
    val progress = remember { Animatable(0f) }
    var back by remember { mutableFloatStateOf(0f) }
    val reduce = menuReduceMotion()
    LaunchedEffect(asked) {
        if (asked != null) {
            shown = asked
            back = 0f
            progress.animateTo(1f, if (reduce) tween(150) else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
        } else if (shown != null) {
            progress.animateTo(0f, tween(if (reduce) 120 else 200))
            shown = null
        }
    }
    val song = shown ?: return
    PredictiveBackHandler(enabled = asked != null) { events ->
        try {
            events.collect { back = it.progress }
            DownloadSourcePicker.close()
        } catch (e: CancellationException) {
            back = 0f
            throw e
        }
    }

    val context = LocalContext.current
    val sources = remember(song.videoId) { SourceResolver.downloadSources() }
    val answers = remember(song.videoId) { mutableStateMapOf<String, DownloadChoice>() }
    // Every source at once, each row filled as its answer lands; stopped when the window closes.
    // YouTube's own best: what a pick of YouTube keeps, read as the others are.
    var youtube by remember(song.videoId) { mutableStateOf<DownloadChoice>(DownloadChoice.Searching) }
    LaunchedEffect(song.videoId, asked != null) {
        if (asked == null) return@LaunchedEffect
        kotlinx.coroutines.coroutineScope {
            launch {
                val requireM4a = com.sudhanshu.musicpaglu.data.settings.AppSettings.exportDownloads.value
                val stream = kotlinx.coroutines.withTimeoutOrNull(YOUTUBE_QUALITY_WAIT_MS) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        try {
                            com.sudhanshu.musicpaglu.data.innertube.StreamResolver.resolveForDownload(song.videoId, Int.MAX_VALUE, requireM4a)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            com.sudhanshu.musicpaglu.data.TrackLog.w("DownloadFrom", "YouTube's quality unknown: ${e.message}")
                            null
                        }
                    }
                }
                // Unknown (slow or refused): the row says it has the song, and a pick still downloads its best.
                youtube = DownloadChoice.Found(stream?.let { youtubeQuality(it.downloadExtension, it.kbps) }.orEmpty(), keepable = true)
            }
            SourceResolver.downloadChoices(TrackMatcher.targetOf(song)) { source, stream ->
                answers[source.configId] = downloadChoiceOf(stream) { DownloadStore.storable(it) != null }
            }
        }
    }
    val pick: (String, String) -> Unit = { configId, name ->
        Downloads.enqueueFrom(context, song, configId)
        DialToasts.show(context.getString(R.string.downloading_from, name), ToastGlyph.DOWNLOAD)
        DownloadSourcePicker.close()
    }

    val accentFill = menuFill()
    val segments = segmentedMenuGroups(solid = accentFill != null)
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) * (1f - 0.5f * back) }
            .background(menuScrimColor())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = asked != null,
                onClick = DownloadSourcePicker::close,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(24.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val p = progress.value
                    val grow = if (reduce) 1f else 0.88f + 0.12f * p
                    val shrink = 1f - 0.12f * back
                    scaleX = grow * shrink
                    scaleY = grow * shrink
                    alpha = p.coerceIn(0f, 1f)
                    translationY = if (reduce) 0f else (1f - p) * 24.dp.toPx()
                }
                .then(
                    if (accentFill != null) {
                        Modifier.clip(shape).background(accentFill)
                    } else {
                        Modifier.popupSurface(shape, hazeState)
                    },
                )
                // Touching the card itself never closes it.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .segmentPanel(segments),
        ) {
            CompositionLocalProvider(LocalSegmentGroups provides segments) {
                val body: @Composable () -> Unit = {
                    DownloadSourceBody(song, sources, answers, youtube, pick, onDone = DownloadSourcePicker::close)
                }
                if (accentFill != null) {
                    AccentMenuTheme(accentFill) { body() }
                } else {
                    CompositionLocalProvider(LocalContentColor provides popupContentColor()) { body() }
                }
            }
        }
    }
}

@Composable
private fun DownloadSourceBody(
    song: Song,
    sources: List<MusicSource>,
    answers: Map<String, DownloadChoice>,
    youtube: DownloadChoice,
    pick: (String, String) -> Unit,
    onDone: () -> Unit,
) {
    val ink = LocalContentColor.current
    Column(Modifier.padding(top = 20.dp, bottom = 10.dp)) {
        Text(
            text = stringResource(R.string.download_from),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        Text(
            text = listOf(song.title, song.artist).filter { it.isNotBlank() }.joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = ink.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        )
        Spacer(Modifier.size(10.dp))
        Column(
            Modifier
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val youtubeName = stringResource(R.string.song_fix_source_youtube)
            sources.forEach { source ->
                val choice = answers[source.configId] ?: DownloadChoice.Searching
                SourceChoiceRow(
                    icon = sourceIcon(source.kind),
                    name = source.displayName,
                    choice = choice,
                    onClick = { pick(source.configId, source.displayName) },
                )
            }
            // YouTube's own copy, always there: what a plain tap downloads when nothing else has it.
            SourceChoiceRow(
                icon = Icons.Rounded.PlayCircle,
                name = youtubeName,
                choice = youtube,
                onClick = { pick(Downloads.FROM_YOUTUBE, youtubeName) },
                alwaysUsable = true,
            )
        }
        Spacer(Modifier.size(6.dp))
        Text(
            text = stringResource(R.string.done),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = ink,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onDone)
                .padding(vertical = 14.dp),
        )
    }
}

@Composable
private fun SourceChoiceRow(
    icon: ImageVector,
    name: String,
    choice: DownloadChoice,
    onClick: () -> Unit,
    /** YouTube's row: a pick while its quality is still being read is fine. */
    alwaysUsable: Boolean = false,
) {
    val ink = LocalContentColor.current
    val usable = alwaysUsable || (choice is DownloadChoice.Found && choice.keepable)
    Row(
        Modifier
            .fillMaxWidth()
            .groupedRow()
            .clickable(enabled = usable, role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .graphicsLayer { alpha = if (choice is DownloadChoice.NoMatch || (choice is DownloadChoice.Found && !choice.keepable)) 0.45f else 1f },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // The line under it changes in place as the answer lands: no row moves.
            AnimatedContent(
                targetState = choice,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                label = "downloadChoice",
            ) { state ->
                when (state) {
                    DownloadChoice.Searching -> Box(Modifier.padding(top = 4.dp).width(72.dp)) {
                        com.sudhanshu.musicpaglu.ui.player.CountLoadingSquiggle(ink = ink.copy(alpha = 0.7f), height = 14.dp)
                    }
                    DownloadChoice.NoMatch -> DetailLine(stringResource(R.string.song_fix_source_none))
                    // The quality it will download: the most the source has.
                    is DownloadChoice.Found -> when {
                        !state.keepable -> DetailLine(stringResource(R.string.download_source_not_keepable, state.summary))
                        state.summary.isNotBlank() -> DetailLine(state.summary, strong = true)
                        else -> DetailLine(stringResource(R.string.song_fix_source_match_plain))
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailLine(text: String, strong: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (strong) FontWeight.Medium else FontWeight.Normal),
        color = LocalContentColor.current.copy(alpha = if (strong) 0.85f else 0.7f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun sourceIcon(kind: SourceKind): ImageVector = when (kind) {
    SourceKind.TIDAL -> Icons.Rounded.GraphicEq
    SourceKind.QOBUZ -> Icons.Rounded.GraphicEq
    SourceKind.MONOCHROME -> BitChordIcons.Monochrome
    SourceKind.JIOSAAVN -> Icons.Rounded.GraphicEq
    SourceKind.YOUTUBE -> Icons.Rounded.PlayCircle
    else -> Icons.Rounded.Extension
}

/** YouTube's download as the row says it: the codec in its container, and its rate ("OPUS · 160 kbps"). Pure. */
internal fun youtubeQuality(extension: String, kbps: Int): String {
    val codec = if (extension == "m4a") "AAC" else "OPUS"
    return if (kbps > 0) "$codec · $kbps kbps" else codec
}

/** How long YouTube's best rendition is waited for before its row says only that it has the song. */
private const val YOUTUBE_QUALITY_WAIT_MS = 10_000L
