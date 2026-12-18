package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Check
import com.sudhanshu.musicpaglu.data.playlistsync.linkTouching
import com.sudhanshu.musicpaglu.ui.components.cardPress
import com.sudhanshu.musicpaglu.ui.components.compactRowPress
import com.sudhanshu.musicpaglu.ui.components.insetRowPress
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.OfflinePlaylists
import com.sudhanshu.musicpaglu.data.MixPaging
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import com.sudhanshu.musicpaglu.data.canvas.kind
import com.sudhanshu.musicpaglu.ui.components.menuAnchor
import com.sudhanshu.musicpaglu.ui.components.trackArtSize
import android.os.Build
import com.sudhanshu.musicpaglu.R

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import com.sudhanshu.musicpaglu.ui.components.longPressMenuClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.ui.graphics.luminance
import com.sudhanshu.musicpaglu.data.model.LibraryState
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Radio
import com.sudhanshu.musicpaglu.ui.components.isGlassSupported
import com.sudhanshu.musicpaglu.ui.components.LocalLiquidGlassEnabled
import androidx.compose.material.icons.rounded.StarBorder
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.transformations
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import com.sudhanshu.musicpaglu.data.canvas.AppleArtistArt
import com.sudhanshu.musicpaglu.data.canvas.AppleArtistArtRepository
import com.sudhanshu.musicpaglu.data.canvas.keyColors
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import com.sudhanshu.musicpaglu.data.canvas.CanvasArtwork
import com.sudhanshu.musicpaglu.data.canvas.CanvasDownloads
import com.sudhanshu.musicpaglu.data.canvas.CanvasRepository
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.DetailPage
import com.sudhanshu.musicpaglu.data.model.PODCAST_SHOW_PREFIX
import com.sudhanshu.musicpaglu.data.playcount.PlayCounts
import com.sudhanshu.musicpaglu.data.podcasts.EpisodeProgress
import com.sudhanshu.musicpaglu.data.podcasts.EpisodeFilter
import com.sudhanshu.musicpaglu.ui.components.EpisodeFilterMenu
import com.sudhanshu.musicpaglu.ui.components.episodeFilterLabel
import com.sudhanshu.musicpaglu.data.model.CARD_ART_PX
import com.sudhanshu.musicpaglu.data.model.HEADER_ART_PX
import com.sudhanshu.musicpaglu.data.model.ROW_ART_PX
import com.sudhanshu.musicpaglu.data.ArtistOnDevice
import com.sudhanshu.musicpaglu.data.LibraryDuplicates
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.settings.SongSort
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.spotify.SPOTIFY_PAGE_PREFIX
import com.sudhanshu.musicpaglu.data.model.SubscriptionState
import com.sudhanshu.musicpaglu.data.model.UiState
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.data.model.durationMillis
import com.sudhanshu.musicpaglu.data.model.isSameTrackAs
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.VideoQuality
import com.sudhanshu.musicpaglu.data.canvas.ArtistSignature
import com.sudhanshu.musicpaglu.data.canvas.ArtistSignatureRepository
import com.sudhanshu.musicpaglu.data.canvas.SignatureInkTransformation
import com.sudhanshu.musicpaglu.ui.components.DownloadedBadge
import com.sudhanshu.musicpaglu.ui.components.ExplicitSongTitle
import com.sudhanshu.musicpaglu.ui.components.LIBRARY_GRID_SPACING
import com.sudhanshu.musicpaglu.ui.components.MessageState
import com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER
import com.sudhanshu.musicpaglu.ui.components.NUMBERED_ROW_DIVIDER_INSET
import com.sudhanshu.musicpaglu.ui.components.ROW_DIVIDER_INSET
import com.sudhanshu.musicpaglu.ui.components.SHELF_CARD_WIDTH
import com.sudhanshu.musicpaglu.ui.components.SongRow
import com.sudhanshu.musicpaglu.ui.components.SearchPlayingBars
import com.sudhanshu.musicpaglu.ui.components.libraryGrid
import com.sudhanshu.musicpaglu.ui.components.lightweightLiquidGlass
import com.sudhanshu.musicpaglu.ui.components.thumbnailBorder
import com.sudhanshu.musicpaglu.ui.components.detailSkeleton
import com.sudhanshu.musicpaglu.ui.components.ArtistShelfSkeleton
import com.sudhanshu.musicpaglu.ui.components.ArtistTopSongsSkeleton
import com.sudhanshu.musicpaglu.ui.components.SongRowSkeleton
import androidx.compose.runtime.State
import com.sudhanshu.musicpaglu.ui.components.ShimmerBox
import com.sudhanshu.musicpaglu.ui.components.topBarContentPadding
import com.sudhanshu.musicpaglu.ui.components.topBarHeight
import com.sudhanshu.musicpaglu.ui.components.TopBarContentHeight
import com.sudhanshu.musicpaglu.ui.components.TopBarActionsEdge
import com.sudhanshu.musicpaglu.ui.components.BAR_GUTTER
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.TextLayoutResult
import com.sudhanshu.musicpaglu.ui.components.TRACK_COLUMN_GAP
import com.sudhanshu.musicpaglu.ui.components.trackColumnPadding
import com.sudhanshu.musicpaglu.ui.components.trackColumnWidth
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.components.ListSelection
import com.sudhanshu.musicpaglu.ui.components.PublishListSelection
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import com.sudhanshu.musicpaglu.ui.player.CanvasArtworkPlayer
import com.sudhanshu.musicpaglu.ui.theme.ArtworkPalette
import com.sudhanshu.musicpaglu.ui.theme.rememberArtworkPalette
import com.sudhanshu.musicpaglu.ui.theme.rememberArtworkTopBandLuminance
import com.sudhanshu.musicpaglu.ui.theme.rememberArtworkLuminance
import com.sudhanshu.musicpaglu.ui.components.TopChromeTone
import com.sudhanshu.musicpaglu.ui.components.LocalAppThemeDark
import com.sudhanshu.musicpaglu.ui.components.topChromeOverDark
import com.sudhanshu.musicpaglu.ui.components.bannerArtLuminance
import com.sudhanshu.musicpaglu.ui.components.CLIP_TOP_BAND
import com.sudhanshu.musicpaglu.ui.components.CLIP_TONE_REFRESH_MS
import com.sudhanshu.musicpaglu.ui.theme.topBandLuminance
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Size
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.runtime.SideEffect
import com.sudhanshu.musicpaglu.ui.components.glassSheen
import kotlin.math.roundToInt
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.sudhanshu.musicpaglu.ui.components.LibraryCheck
import com.sudhanshu.musicpaglu.ui.components.liquidGlass
import com.sudhanshu.musicpaglu.ui.components.PublishReleaseChrome
import com.sudhanshu.musicpaglu.ui.components.PublishPageSearch
import com.sudhanshu.musicpaglu.ui.components.ReleaseChrome
import com.sudhanshu.musicpaglu.ui.components.PublishArtistChrome
import com.sudhanshu.musicpaglu.ui.components.ArtistChrome
import com.sudhanshu.musicpaglu.ui.components.LikeHeart
import com.sudhanshu.musicpaglu.ui.components.FavoriteYellow
import com.sudhanshu.musicpaglu.ui.components.FavoriteYellowBright
import com.sudhanshu.musicpaglu.ui.components.rememberLikeAnimation
import com.sudhanshu.musicpaglu.ui.components.backdrop.backdrops.LayerBackdrop
import com.sudhanshu.musicpaglu.ui.components.backdrop.backdrops.layerBackdrop
import com.sudhanshu.musicpaglu.ui.components.backdrop.backdrops.rememberLayerBackdrop
import java.util.Locale

private const val MAX_ARTIST_SONGS = 20
private const val SONGS_PER_COLUMN = 4
private const val ARTIST_ROW_MAX_ITEMS = 5

/** The artist photo, very slightly taller than it is wide. */
private const val ARTIST_PHOTO_RATIO = 0.95f

/** A release's sleeve, given a little more height than the artist photo. */
private const val SLEEVE_RATIO = 0.92f

/** The sleeve on a release page, as a fraction of the page width. */
private const val SLEEVE_FRACTION = 0.80f

private val SLEEVE_SHAPE = RoundedCornerShape(12.dp)
private val PILL_SHAPE = RoundedCornerShape(12.dp)

/**
 * The held header's sizes by page — controls offset, controls height, title
 * lead, artist header height — kept for the life of the process so a page
 * returned to while scrolled past its header holds it in the right place.
 */
private val heldHeaderSizes = HashMap<String, IntArray>()

/** The artist page's action row: the item after the header. */
private const val ARTIST_ACTIONS_INDEX = 1

/** The gap under a release's controls row, at the foot of its header. */
private val RELEASE_HEADER_FOOT = 14.dp

/**
 * The band over the held controls in which rows fade out on their way up.
 * Rows pass whole under the buttons (their glass bends them) and are gone by
 * the time they reach the lines above, so they read as going under the header.
 */
private val PIN_FADE_BAND = 14.dp

/**
 * How far the header picture rises for each pixel the page scrolls, until the
 * header holds: it stays nearly in place while the title climbs over it.
 */
private const val HEADER_ART_PARALLAX = 0.3f

/** How much of the header picture is left by the time the header holds. */
private const val HEADER_ART_HELD_ALPHA = 0.45f

/**
 * Where, down the header picture, rows that scroll up into it are gone
 * ([ROW_CUT_TOP]) and where they start to go ([ROW_CUT_BOTTOM]): over the
 * picture's soft foot, so they read as passing under it.
 */
private const val ROW_CUT_TOP = 0.62f
private const val ROW_CUT_BOTTOM = 0.88f

/** The list items that make up the header block: never cut by the rows' fade. */
private val HEADER_BLOCK_KEYS = setOf("header", "actions", "search")

/**
 * What the header's glass buttons bend: the page under them. Null where real
 * glass is off (or blur is reduced), and the buttons keep the lightweight look.
 */
private val LocalDetailGlass = staticCompositionLocalOf<LayerBackdrop?> { null }

/** The inset the header text and the action pills share. */
private val HEADER_GUTTER = PAGE_GUTTER + 8.dp

/** Extra breathing room for the editorial copy on album and artist pages. */
private val ABOUT_GUTTER = PAGE_GUTTER + 6.dp

/** The artist bio and everything below it: the page edge every page shares. */
private val ARTIST_CONTENT_GUTTER = PAGE_GUTTER

/**
 * How far past the foot of the artwork the title block is allowed to hang.
 *
 * Sat flush to the bottom of the picture it lands wherever the picture happens
 * to be busy, and on a sleeve with anything going on down there the title reads
 * as part of the artwork rather than as a caption to it. Dropped clear, it sits
 * on the blurred colour instead, which has nothing in it to compete.
 */
private val HEADER_DROP = 44.dp

/**
 * How long the header's buttons and their placeholders take to change places:
 * the placeholders fade out over the same stretch the buttons fade in.
 */
private const val HEADER_FADE_MS = 420

/** How strongly a page's placeholders are drawn while it loads. */
private const val PLACEHOLDER_ALPHA = 0.4f

/** How far below its place something starts when the page brings it in — see [PageEntrance]. */
private val ENTRANCE_RISE = 22.dp

/** Quick to set off and long to settle, with nothing abrupt at either end. */
private val EntranceEasing = CubicBezierEasing(0.22f, 0.61f, 0.36f, 1f)

/**
 * Brings this in as part of the page's entrance: after the slots above it,
 * easing up into place while it fades in. [run] is the entrance it
 * belongs to, null when this showing of the page has none.
 *
 * Decided once, when the item is first drawn. One drawn later — scrolled to,
 * or left standing by a filter — is past the entrance and is simply there.
 */
@Composable
private fun Modifier.pageEntrance(slot: Int, run: PageEntrance.Run?): Modifier {
    val progress = rememberEntrance(slot, run)
    val rise = with(LocalDensity.current) { ENTRANCE_RISE.toPx() }
    return graphicsLayer {
        val shown = progress.value
        if (shown < 1f) {
            // Opaque well before it has stopped moving, so the settling is seen.
            alpha = (shown * 1.6f).coerceAtMost(1f)
            translationY = (1f - shown) * rise
        }
    }
}

/**
 * How far along slot [slot] is in the entrance [run]: 0 until its turn, 1
 * once settled, and 1 from the start when it has no part in it (see
 * [PageEntrance.Run.startOf]).
 *
 * Read off the run's own clock rather than counted from when this was first
 * drawn, so a row that is swapped for another while it is coming in — a
 * Spotify track giving way to its match — carries on from where the first
 * had got to instead of coming in a second time.
 */
@Composable
private fun rememberEntrance(slot: Int, run: PageEntrance.Run?): State<Float> {
    val startAt = remember { run?.startOf(slot, System.currentTimeMillis()) }
    // Asked each frame: a scroll brings forward what was waiting for its turn.
    fun shown(): Float =
        entranceShown(startAt?.let { run?.setOff(it) ?: it }, System.currentTimeMillis())
    val progress = remember { mutableFloatStateOf(shown()) }
    LaunchedEffect(progress) {
        while (progress.floatValue < 1f) {
            withFrameNanos { }
            progress.floatValue = shown()
        }
    }
    return progress
}

/** How much of a slot that sets off at [startAt] is in at [now], eased. */
private fun entranceShown(startAt: Long?, now: Long): Float {
    val fraction = PageEntrance.fraction(startAt, now)
    return if (fraction >= 1f) 1f else EntranceEasing.transform(fraction)
}

/**
 * Brings [content] in as slot [slot] of the page's entrance. When the page
 * was showing a placeholder where it lands ([placeheld]), the [placeholder]
 * stays put under it and fades out while the real thing fades in in its
 * place; otherwise it eases up into place like the rest of the page.
 */
@Composable
private fun PlaceheldEntrance(
    slot: Int,
    run: PageEntrance.Run?,
    placeheld: Boolean,
    placeholder: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!placeheld) {
        Column(modifier.pageEntrance(slot, run)) { content() }
        return
    }
    val progress = rememberEntrance(slot, run)
    val fading by remember { derivedStateOf { progress.value < 1f } }
    Box(modifier) {
        if (fading) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = PLACEHOLDER_ALPHA * (1f - progress.value) },
            ) { placeholder() }
        }
        Column(
            Modifier.graphicsLayer {
                val shown = progress.value
                if (shown < 1f) alpha = shown
            },
        ) { content() }
    }
}

/**
 * The placeholder rows a page showed that no song landed on (it was shorter
 * than expected, or empty): they fade out in their turn rather than vanish.
 * Takes no room, so nothing under it moves when they are gone.
 */
@Composable
private fun LeftoverPlaceholders(firstRow: Int, count: Int, firstSlot: Int, run: PageEntrance.Run?) {
    val last = rememberEntrance(firstSlot + count - 1, run)
    val fading by remember { derivedStateOf { last.value < 1f } }
    if (!fading) return
    Column(
        Modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
            layout(placeable.width, 0) { placeable.place(0, 0) }
        },
    ) {
        repeat(count) { i ->
            val progress = rememberEntrance(firstSlot + i, run)
            SongRowSkeleton(
                index = firstRow + i,
                modifier = Modifier.graphicsLayer { alpha = PLACEHOLDER_ALPHA * (1f - progress.value) },
            )
        }
    }
}

/** How far the artist name/logo and everything under it sit above the usual [HEADER_DROP]. */
private val ARTIST_HEADER_LIFT = 64.dp

/** The title logo's widest share of the page, and tallest share of the photo. */
private const val ARTIST_LOGO_WIDTH = 0.82f
private const val ARTIST_LOGO_MAX_HEIGHT = 0.30f

/** The signature closing the About section. */
private val ABOUT_LOGO_HEIGHT = 56.dp

/** A signature is drawn at this share of a title logo's size. */
private const val SIGNATURE_SCALE = 0.7f

/** Vector signatures decode at this width so small files stay crisp laid out large. */
private const val SVG_DECODE_WIDTH = 1600

private const val LOGO_RETRIES = 2
private const val LOGO_RETRY_DELAY_MS = 800L

private val CREDIT_SEPARATOR = Regex(""",\s|\s&\s|\s(?:x|and|feat\.?|ft\.?|with)\s""", RegexOption.IGNORE_CASE)

/** Whether this reads as several artists credited together rather than one name. */
private fun String.looksLikeCredit() = CREDIT_SEPARATOR.containsMatchIn(this)

/**
 * Album / artist / playlist page. Rendered inside the main content area
 * rather than as a sheet, so the tab bar and mini player stay visible.
 *
 * The page paints itself in the artwork's own colours — one solid tint behind
 * everything, the artwork itself across the top of it, and an accent taken off
 * the sleeve for the credit line and the Play/Shuffle pair. See
 * [rememberArtworkPalette] for how those are derived and kept legible.
 *
 * Two layers: [PageBackground] — the artwork, dissolving into the tint, and
 * nothing you can read — and the list of titles, buttons and rows over it.
 * Nothing in either is re-blurred while the page scrolls.
 */
@Composable
fun DetailScreen(
    page: DetailPage,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onSongSwipe: (Song, Boolean) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onSectionItemClick: (ShelfItem) -> Unit,
    onArtistClick: (String, String) -> Unit,
    onAddSuggested: (Song) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    activeShelf: HomeShelf? = null,
    onActiveShelfChange: (HomeShelf?) -> Unit = {},
    /**
     * Holding one of the album cards on an artist page — the same menu the
     * shelves on every other tab open, so a release can be queued from
     * wherever it is seen rather than only from its own page.
     */
    onSectionItemLongPress: ((ShelfItem) -> Unit)? = null,
    /**
     * The header's overflow: everything this page can do to its whole track
     * list that isn't already one of the buttons beside it — downloading it
     * among them, see [com.sudhanshu.musicpaglu.ui.components.BrowseActionsSheet].
     * Null on the pages with no list to act on.
     */
    onMore: ((List<Song>) -> Unit)? = null,
    /**
     * Saves this release to the account's library, or takes it out —
     * [DetailPage.library] says which way round. Null hides the control
     * entirely, which is the answer for a guest and for the pages YouTube never
     * offers to save; there is nothing to show a signed-out user here that
     * wouldn't just be refused.
     */
    onToggleLibrary: (() -> Unit)? = null,
    /**
     * A playlist of the user's own (see [isOwnPlaylist]), which there is
     * nothing to save: its save circle is greyed out, and says so when tapped.
     */
    ownedByUser: Boolean = false,
    /**
     * Subscribes to this artist's channel, or unsubscribes —
     * [DetailPage.subscription] says which way round. The artist page's answer
     * to [onToggleLibrary], and null in the same circumstances: a guest, or a
     * page whose header never offered the button.
     */
    onToggleSubscription: (() -> Unit)? = null,
    /** Starts a radio off the artist's top song; null leaves the button off. */
    onStartRadio: ((Song) -> Unit)? = null,
    /**
     * Whether an artist page's Local toggle starts on, narrowing the page to
     * what is on this device. Read once, when the page opens; after that the
     * toggle is the listener's.
     */
    localOnlyByDefault: Boolean = false,
    /** Whether a track is on this device — a device file or a download. */
    isLocalSong: (Song) -> Boolean = { it.localUri != null || it.localPath != null },
    /** Whether a release card on an artist page is on this device. */
    isLocalRelease: (ShelfItem) -> Boolean = { false },
    /**
     * The artist's songs and albums among the device's files and downloads,
     * which the Local toggle lists beside what it keeps of the page: a file
     * is never one of the tracks YouTube Music's page lists. Null until
     * [onLoadDeviceArtist] has looked.
     */
    deviceArtist: ArtistOnDevice? = null,
    /** Looks the artist up on the device, by the page's browse id and the artist's name. */
    onLoadDeviceArtist: ((String, String) -> Unit)? = null,
    /** Library state of releases shown as cards on this page, by browse id. */
    releaseLibrary: Map<String, LibraryState> = emptyMap(),
    onLoadReleaseLibrary: ((String) -> Unit)? = null,
    /** Null where saving isn't offered — a guest. */
    onToggleReleaseLibrary: ((String) -> Unit)? = null,
    /**
     * How the track list is ordered — the release's own running order by
     * default, or alphabetical. Owned by the caller rather than this page
     * because the control for it lives in the top bar, alongside the account
     * photo, not in this header.
     */
    songSort: SongSort = SongSort.DEFAULT,
) {
    val rawSongs = (page.songs as? UiState.Success)?.data.orEmpty()
    // A podcast show's page: its rows are episodes, drawn by [EpisodeRow].
    val isShow = page.browseId.startsWith(PODCAST_SHOW_PREFIX)
    // A show's filter, where Shuffle is on a release: all, unplayed, in
    // progress or played. The app's own count is read only while a filter is
    // on, so the page is not composed again for each percent played.
    var episodeFilter by rememberSaveable(page.browseId) { mutableStateOf(EpisodeFilter.ALL) }
    val playedInAppState = EpisodeProgress.played.collectAsStateWithLifecycle()
    val playedForFilter = if (isShow && episodeFilter != EpisodeFilter.ALL) playedInAppState.value else null
    val songs = remember(rawSongs, songSort, episodeFilter, playedForFilter) {
        rawSongs.sortedForDetail(songSort).let { sorted ->
            if (playedForFilter != null) episodeFilter.apply(sorted, playedForFilter) else sorted
        }
    }
    val filterControl = if (isShow && rawSongs.isNotEmpty()) {
        EpisodeFilterControl(episodeFilter) { episodeFilter = it }
    } else null
    // A Spotify playlist swaps each row for its match as it is found. The row
    // stays the same row through that, artwork included (see [HeldRowArt]).
    val swapsInPlace = page.browseId.startsWith(SPOTIFY_PAGE_PREFIX)
    val heldRowArt = remember(page.browseId) { HeldRowArt() }
    val rowArt = remember(rawSongs, swapsInPlace) {
        if (swapsInPlace) heldRowArt.over(rawSongs) else emptyMap()
    }
    // What a numbered row shows regardless of [songSort] — an album's track
    // numbers are the sleeve's own and must not relabel themselves to match
    // wherever a sort put the row.
    val originalTrackNumbers = remember(rawSongs) {
        rawSongs.withIndex().associate { (i, s) -> s.videoId to i + 1 }
    }
    val isArtist = page.type == BrowseType.ARTIST
    // The play counts on the rows of an artist page and an album page, from
    // the source that Settings names. A count that arrives later (Spotify's)
    // changes the version, and the rows read it again.
    val playCountSource = rememberPlayCountSource()
    val playCountsVersion by PlayCounts.version.collectAsStateWithLifecycle()
    val playsFormat = stringResource(R.string.play_count_plays)
    val spotifyCountsLoading = SpotifyPlayCountLoader(page, rawSongs, playCountSource)
    // One wave clock for every row whose count is still on its way.
    val countWave = com.sudhanshu.musicpaglu.ui.player.rememberCountWaveClock(
        still = AppSettings.reduceAnimation.collectAsStateWithLifecycle().value,
        running = spotifyCountsLoading,
    )
    // An artist's monthly listeners, from the Play Counts source: YouTube
    // Music's own header count, or Spotify's for the artist matched there.
    // Off, or a source with no number for the artist: none, rather than the
    // other's. Shown as a badge under Play ("1.2M"), with the subscribers.
    val monthlyShown: String? = if (!isArtist) {
        null
    } else {
        when (playCountSource) {
            com.sudhanshu.musicpaglu.data.playcount.PlayCountSource.OFF -> null
            com.sudhanshu.musicpaglu.data.playcount.PlayCountSource.YOUTUBE ->
                page.monthlyListenerCount?.substringBefore(' ')?.takeIf { it.isNotBlank() }
            com.sudhanshu.musicpaglu.data.playcount.PlayCountSource.SPOTIFY -> remember(page.title, playCountsVersion) {
                com.sudhanshu.musicpaglu.data.playcount.SpotifyPlayCounts.monthlyListeners(page.title)
                    ?.let { com.sudhanshu.musicpaglu.data.compactCount(it.toString()) }
            }
        }
    }
    // With the subscribers (always YouTube Music's), each as its badge draws
    // it: the number, a squiggle while it is looked for, or "Failed to fetch."
    // with a tap to look again; never taken away once up (see [StatBadgeState]).
    val (subscriberStat, monthlyStat) = rememberArtistStats(page, playCountSource, monthlyShown, spotifyCountsLoading, rawSongs)
    // What is played of these from now on is counted, and what was counted
    // before is read, for the bar along the foot of each row.
    val episodeIds = remember(rawSongs) { rawSongs.filter { it.episode != null }.map { it.videoId } }
    LaunchedEffect(episodeIds) {
        if (episodeIds.isNotEmpty()) {
            EpisodeProgress.know(episodeIds)
            EpisodeProgress.load()
        }
    }
    // An artist page's Local toggle: only what is on this device, both the top
    // songs and the release shelves.
    var localOnly by rememberSaveable(page.browseId) { mutableStateOf(isArtist && localOnlyByDefault) }
    val albumsTitle = stringResource(R.string.albums)
    val shownSections = remember(page.sections, localOnly, isLocalRelease, deviceArtist, albumsTitle) {
        if (!localOnly) {
            page.sections
        } else {
            page.sections
                .map { shelf -> shelf.copy(items = shelf.items.filter(isLocalRelease)) }
                .filter { it.items.isNotEmpty() }
                .withDeviceAlbums(deviceArtist?.albums.orEmpty(), albumsTitle)
        }
    }
    // What the artist page plays and lists: everything, or with Local on, only
    // the tracks on this device, the page's own and the artist's other files.
    val artistSongs = remember(songs, localOnly, isLocalSong, deviceArtist) {
        if (localOnly) {
            val kept = songs.filter(isLocalSong)
            val ids = kept.mapTo(HashSet()) { it.videoId }
            kept + deviceArtist?.songs.orEmpty().filter { file ->
                file.videoId !in ids && kept.none { LibraryDuplicates.sameSong(it, file) }
            }
        } else {
            songs
        }
    }
    // Whether the top release card's album is already saved isn't on the shelf
    // item; it is read off the album once, as soon as the card is known.
    val topReleaseId = if (isArtist) shownSections.topRelease()?.browseId else null
    LaunchedEffect(topReleaseId) { topReleaseId?.let { onLoadReleaseLibrary?.invoke(it) } }
    // Apple Music's hero photo and title logo for this artist, found by name.
    // Null until (and unless) it arrives; the YouTube header stands in meanwhile.
    var appleArt by remember(page.browseId) {
        mutableStateOf(if (isArtist) AppleArtistArtRepository.cached(page.title) else null)
    }
    // Opened from a track, the title is the whole credit ("A, B & C") until the
    // page loads and swaps in the one artist's name. Searching a credit finds
    // nobody, so a title that reads as several artists waits for that swap; any
    // other name starts the moment the page opens.
    val nameSettled = !page.title.looksLikeCredit() || page.songs !is UiState.Loading
    // The device is looked up by the artist's name too, so it waits the same way.
    LaunchedEffect(localOnly, page.browseId, page.title, nameSettled) {
        if (isArtist && localOnly && nameSettled) onLoadDeviceArtist?.invoke(page.browseId, page.title)
    }
    LaunchedEffect(page.browseId, page.title, nameSettled) {
        if (isArtist && nameSettled) appleArt = AppleArtistArtRepository.artFor(page.title) ?: appleArt
    }
    // Secondary provider: a handwritten signature from the artist-signature
    // API in Settings. In the header when Apple has no title logo, otherwise
    // at the foot of the About section.
    val signatureEnabled by AppSettings.signatureApiEnabled.collectAsStateWithLifecycle()
    val signatureBaseUrl by AppSettings.signatureApiUrl.collectAsStateWithLifecycle()
    val signatureUpdates by ArtistSignatureRepository.updates.collectAsStateWithLifecycle()
    var signature by remember(page.browseId) { mutableStateOf<ArtistSignature?>(null) }
    LaunchedEffect(page.browseId, page.title, nameSettled, signatureEnabled, signatureBaseUrl, signatureUpdates) {
        if (!isArtist || !nameSettled) return@LaunchedEffect
        val base = ArtistSignatureRepository.effectiveBaseUrl(signatureEnabled, signatureBaseUrl)
        if (base == null) {
            signature = null
            return@LaunchedEffect
        }
        // Bounded retries with backoff: a sleeping self-hosted API can take
        // ~30-60s to wake, and a single miss would otherwise stand until the
        // page is reopened. Misses aren't cached, so retrying is cheap.
        val backoff = listOf(0L, 5_000L, 15_000L, 30_000L)
        for (wait in backoff) {
            if (wait > 0) delay(wait)
            signature = ArtistSignatureRepository.cached(page.title, base)
                ?: ArtistSignatureRepository.signatureFor(page.title, base)
                ?: signature
            if (signature != null) return@LaunchedEffect
        }
    }
    // A playlist gets a collage of its songs' covers, its own picture in
    // front when it has one. Its colours stay the ones the page opened with,
    // off the playlist's picture: read off the collage's front cover, they
    // changed under the reader's eyes as the collage came in.
    val collage = if (isArtist) null else rememberGeneratedCollage(page, rawSongs)
    val artPalette = rememberArtworkPalette(
        imageUrl = pageColourSource(appleArt?.heroUrl, page.thumbnailUrl, collage?.firstOrNull()),
        keyColors = appleArt?.keyColors(),
    )
    // Under a collage the page is the accent's own colour, top to bottom,
    // rather than whatever the picture's background happens to be. Eased in
    // when the collage turns up on an open page; there from the start on one
    // reopened with its collage already settled.
    val collageWash by animateFloatAsState(
        targetValue = if (collage != null) 1f else 0f,
        animationSpec = tween(ART_CROSSFADE_MS, easing = FastOutSlowInEasing),
        label = "collageWash",
    )
    val palette = artPalette.collageWashed(collageWash)
    // How bright the top of the banner is, where the top bar's controls and
    // the status bar sit: they turn white over a dark one. See [TopChromeTone].
    val washLuminance by rememberUpdatedState(palette.wash.luminance())
    val artTopLuminance =
        rememberArtworkTopBandLuminance(appleArt?.heroUrl ?: collage?.firstOrNull() ?: page.thumbnailUrl)
    // A collage's front cover is not what is up there: the page's colour and
    // the covers floating at the top are. See [collageTopLuminance].
    val floatingLuminance = List(COLLAGE_TOP_COVERS) { rememberArtworkLuminance(collage?.getOrNull(it + 1)) }
    val bannerTopLuminance by rememberUpdatedState(
        if (collage == null) artTopLuminance
        else collageTopLuminance(artTopLuminance, floatingLuminance, palette.wash.luminance()),
    )
    // A moving banner (an artist's clip) is read off its own frames as it
    // plays: the still picture under it can be nothing like it.
    val clipTone = remember(page.browseId) { BannerClipTone() }

    // Narrowing the running order in place — the release equivalent of the
    // filter box on the Local Music tab, and the one thing a long track list
    // needs that scrolling can't give it. Off by default and reset with the
    // page: a filter left on an album that was closed and reopened would be a
    // page that appears to have lost most of its tracks.
    var searching by rememberSaveable(page.browseId) { mutableStateOf(false) }
    var query by rememberSaveable(page.browseId) { mutableStateOf("") }
    // Whether the field still owes the keyboard an appearance. Held here rather
    // than in the field, which is a row in a lazy list: scrolled out of sight it
    // is disposed, and a field that asks for focus every time it is composed
    // would throw the keyboard back up each time it scrolled into view.
    var focusSearch by remember(page.browseId) { mutableStateOf(false) }
    // Play and Shuffle (and the title and details) folded away while the
    // search was open in their row. Its field is the top bar's pill now, and
    // they stay: this is never set.
    var playRowFolded by rememberSaveable(page.browseId) { mutableStateOf(false) }
    var searchFocused by remember(page.browseId) { mutableStateOf(false) }
    // Once the search has been used the list keeps room at its foot, so a
    // short list can still hold its controls under the bar and closing the
    // search never has the page snap back down to fit.
    var searchUsed by rememberSaveable(page.browseId) { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val closeSearch = {
        focusManager.clearFocus()
        searching = false
        query = ""
        playRowFolded = false
    }
    // Back closes the search first — this handler is registered after the one
    // that pops the page, so it is the one that answers while it's enabled.
    // With something typed, the first back only leaves the typing, keeping
    // the filter; the next one closes the search.
    BackHandler(enabled = searching) {
        if (searchFocused && query.isNotEmpty()) focusManager.clearFocus() else closeSearch()
    }
    val toggleSearch: () -> Unit = {
        if (searching) {
            closeSearch()
        } else {
            searchUsed = true
            searching = true
            focusSearch = true
        }
    }
    // The bottom bar's Search button opens this search while the page is up
    // (see [PageSearch]): the row of controls has no Search of its own.
    PublishPageSearch(
        pageId = page.browseId,
        searching = searching,
        offered = if (isArtist) artistSongs.isNotEmpty() else songs.isNotEmpty(),
        query = query,
        autoFocus = focusSearch,
        onOpen = toggleSearch,
        onClose = closeSearch,
        onQueryChange = { query = it },
        onFocused = { focusSearch = false },
        onFocusChanged = { searchFocused = it },
    )
    // Putting the keyboard away with nothing typed is leaving the search.
    val imeShown = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    var imeSeen by remember(page.browseId) { mutableStateOf(false) }
    LaunchedEffect(imeShown, searching) {
        when {
            !searching -> imeSeen = false
            imeShown -> imeSeen = true
            imeSeen && query.isEmpty() -> closeSearch()
        }
    }

    // Each surviving row still knows where it sat in the full running order, so
    // an album's track numbers stay the album's rather than becoming positions
    // in the filtered list.
    val matches = remember(songs, query) { songs.matching(query) }
    val rowKeys = remember(songs, swapsInPlace) { detailRowKeys(songs, swapsInPlace) }
    // An artist page's search reads its songs (only the local ones while the
    // page is narrowed to this device).
    val artistMatches = remember(artistSongs, query) { artistSongs.matching(query).map { it.value } }
    // What a tap plays: the filtered set of tracks currently standing in the
    // list. When no filter is active, matches contains the full running order
    // and plays the complete release/playlist from the tapped position.
    val queue = remember(matches) { matches.map { it.value } }
    val suggested = remember(page.suggestedSongs, query) {
        page.suggestedSongs.matching(query).map { it.value }
    }

    // Holding a track starts a multi-selection rather than opening its menu:
    // each tap after that ticks a row, and the header's ⋯ (and the top bar's,
    // in place of the account photo) opens what can be done to all of them.
    // Back, or unticking the last row, ends it.
    var selectedIds by remember(page.browseId) { mutableStateOf<Set<String>>(emptySet()) }
    // Started from the page's ⋯ menu (Multi-select), with nothing ticked yet;
    // a hold on a row opens its menu instead, as on Home.
    var selectMode by remember(page.browseId) { mutableStateOf(false) }
    val selecting = selectMode || selectedIds.isNotEmpty()
    BackHandler(enabled = selecting) {
        selectedIds = emptySet()
        selectMode = false
    }
    if (!isArtist) {
        val startKey = remember { Any() }
        DisposableEffect(startKey) {
            com.sudhanshu.musicpaglu.ui.components.ListSelection.offerStart(startKey) { selectMode = true }
            onDispose { com.sudhanshu.musicpaglu.ui.components.ListSelection.withdrawStart(startKey) }
        }
    }
    val selectionHaptics = rememberHaptics()
    val toggleSelected: (Song) -> Unit = { song ->
        selectedIds = if (song.videoId in selectedIds) selectedIds - song.videoId else selectedIds + song.videoId
    }
    val selectedSongs = remember(songs, selectedIds, page.thumbnailUrl) {
        songs.filter { it.videoId in selectedIds }
            .distinctBy { it.videoId }
            .map { it.copy(thumbnailUrl = it.thumbnailUrl ?: page.thumbnailUrl) }
    }
    PublishListSelection(
        selected = selectedSongs,
        onClear = {
            selectedIds = emptySet()
            selectMode = false
        },
        onSelectAll = { selectedIds = selectedIds + queue.map { it.videoId } },
    )
    val headerMore: ((List<Song>) -> Unit)? = onMore?.let { more ->
        { list: List<Song> -> if (selecting) ListSelection.openMenu() else more(list) }
    }
    // An album or playlist keeps its save "+" and its ⋯ up in the top bar's
    // pill, in place of the account photo — see [ReleaseChrome].
    if (!isArtist) {
        val currentSongs by rememberUpdatedState(songs)
        PublishReleaseChrome(
            browseId = page.browseId,
            saved = page.library?.takeIf { onToggleLibrary != null }?.saved,
            onToggleSave = onToggleLibrary,
            onMore = headerMore?.let { more -> { more(currentSongs) } },
        )
    }

    // What marks a row as already downloaded, tinted from the sleeve like the
    // rest of the page. Null on any page that is itself a reading of this
    // device — the Downloads folder, one downloaded playlist — where every row
    // qualifies and the badge would be decoration rather than information.
    val downloadedTint = palette.accent.takeUnless { page.browseId.startsWith("local:") }

    // Animated cover art on the header, the same feature the player has.
    // Albums only: a playlist's artwork is a collage and an artist page's is a
    // photograph, and neither is something a label publishes a canvas for.
    val canvasEnabled by AppSettings.animatedCanvas.collectAsStateWithLifecycle()
    val animatedArt by AppSettings.animatedArt.collectAsStateWithLifecycle()
    val metered by AppSettings.meteredConnection.collectAsStateWithLifecycle()
    // Video quality Off for mobile data: on mobile data the banner keeps its
    // still picture, for an album and for an artist.
    val videoQualityMobile by AppSettings.videoQualityMobile.collectAsStateWithLifecycle()
    val videoOff = VideoQuality.videoOff(videoQualityMobile, metered)
    // The credit line the header shows is the artist as far as the catalogue
    // services are concerned. A browse card's subtitle sometimes omits it, in
    // which case the tracks themselves know who it is.
    val credit = page.headerLines(songs.size).first.ifBlank { songs.firstOrNull()?.artist.orEmpty() }
    var canvas by remember(page.browseId) { mutableStateOf<CanvasArtwork?>(null) }
    LaunchedEffect(page.browseId, page.title, credit, canvasEnabled, animatedArt.clipOrder, videoOff) {
        // An artist's clip is set below, by the lookup that finds it.
        if (isArtist) return@LaunchedEffect
        if (!canvasEnabled || videoOff || page.type != BrowseType.ALBUM) {
            canvas = null
            return@LaunchedEffect
        }
        // As on the player: the credit fills in once the tracks load, so this
        // can run twice. Keep a clip that is already playing if the second
        // pass comes back empty.
        canvas = CanvasRepository.canvasForAlbum(page.title, credit)
            ?: canvas?.takeIf { it.kind in animatedArt.clipOrder }
    }
    // Opened from a dial tile or a card, the page grows out of it, and its own
    // picture is what the banner starts as: the same image, already in memory
    // (a card hands over the very picture it was showing), so there is no
    // blank frame while the full-size art loads. The banner stays that picture
    // until the launch is over and the Apple lookup has said whether there is
    // a moving one, then goes once, straight to what it settles on: the moving
    // banner on wifi, the still one otherwise.
    val launchedFrom = remember(page.browseId) { DialLaunch.origin?.takeIf { it.key == page.browseId } }
    val dialArt = launchedFrom?.thumbnailUrl
    val launchArt = launchedFrom?.art
    var launchSettled by remember(page.browseId) { mutableStateOf(dialArt == null && launchArt == null) }
    LaunchedEffect(page.browseId) {
        if (launchSettled) return@LaunchedEffect
        delay(DialLaunch.OPEN_MS.toLong())
        launchSettled = true
    }
    // An artist's clip comes with the same Apple lookup as its photograph.
    // Video is heavy, so on a metered connection only where the player's own
    // canvases are allowed over cellular too: the same rule as the player.
    // Worked out here rather than in an effect, so the banner knows in the same
    // frame as the photo whether a clip is coming and holds the photo for it.
    val canvasOverCellular by AppSettings.canvasOverCellular.collectAsStateWithLifecycle()
    val artistVideo = appleArt?.videoUrl?.takeIf {
        isArtist && canvasEnabled && !videoOff && (metered != true || canvasOverCellular)
    }
    val artistCanvas = remember(artistVideo) { artistVideo?.let { CanvasArtwork(url = it) } }
    val bannerCanvas = if (isArtist) artistCanvas else canvas

    // Opening the search carries the page up to it, so the field lands just
    // clear of the frosted bar with the tracks under it rather than at the foot
    // of a screen still filled with artwork. Done as an effect rather than in
    // the tap, so the row it scrolls to is already in the list by the time it
    // runs.
    val searchStop = with(LocalDensity.current) { topBarContentPadding().roundToPx() }
    val pinBandPx = with(LocalDensity.current) { PIN_FADE_BAND.toPx() }

    // The controls row — the release's circles, or the artist's Play row —
    // stops under the top bar once a scroll carries it up there, and the list
    // runs on beneath it. Where the row sits inside its list item and how tall
    // it is are reported by the row; the rest is read off the list.
    //
    // Seeded from the last time this page was laid out: coming back to a page
    // left scrolled past its header, the header isn't in the list to measure,
    // and a held header placed off guessed sizes lands in the wrong place.
    val measured = remember(page.browseId) { heldHeaderSizes[page.browseId] ?: IntArray(4) }
    var controlsOffset by remember(page.browseId) { mutableIntStateOf(measured[0]) }
    var controlsHeight by remember(page.browseId) { mutableIntStateOf(measured[1]) }
    // How far above the row the page's title starts. The row stops that far
    // below the top bar, so at the stop the title sits just under the bar with
    // the credit and meta lines between it and the row — and from there on the
    // title is what scrolls up and fades, not the row.
    var controlsLead by remember(page.browseId) { mutableIntStateOf(measured[2]) }
    // The artist page's header is an item of its own above the row.
    var artistHeaderHeight by remember(page.browseId) { mutableIntStateOf(measured[3]) }
    SideEffect {
        heldHeaderSizes[page.browseId] = intArrayOf(controlsOffset, controlsHeight, controlsLead, artistHeaderHeight)
    }
    val controlsIndex = if (isArtist) ARTIST_ACTIONS_INDEX else 0
    val hasControls = if (isArtist) songs.isNotEmpty() else songs.isNotEmpty() || page.songs is UiState.Loading
    val showsControls by rememberUpdatedState(hasControls)
    // The controls hold just under the top bar, with the title and details
    // above them up in the bar, between the back button and the pill.
    val pinGapPx = with(LocalDensity.current) { CONTROLS_PIN_GAP.roundToPx() }
    val pinTop by rememberUpdatedState(searchStop + pinGapPx)
    // How far past the stop the row would have scrolled, in px; negative while
    // it is still below it, null where there is no row to pin.
    val controlsOvershoot: () -> Float? = remember(listState, controlsIndex, page.browseId) {
        {
            // Nothing is held until every size it is placed by is known.
            if (!showsControls || controlsHeight <= 0 || controlsLead <= 0 || (isArtist && artistHeaderHeight <= 0)) {
                null
            } else {
                val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == controlsIndex }
                when {
                    item != null -> (pinTop - (item.offset + controlsOffset)).toFloat()
                    listState.firstVisibleItemIndex > controlsIndex -> Float.MAX_VALUE
                    else -> null
                }
            }
        }
    }
    // The row is no longer held under the top bar: it scrolls away with the
    // page, and the list runs on up under the bar's blur. (The title still
    // moves into the bar as the row passes where it would have stopped.)
    val controlsPinned = false
    // Where the top of the page — artwork, title and all — sits while the
    // controls are at their stop. The whole header holds there with them, and
    // only the list goes on scrolling, under it.
    val headerStopTop by rememberUpdatedState(
        pinTop - controlsOffset - if (isArtist) artistHeaderHeight else 0,
    )
    // How far the page scrolls before the header holds, in px — where the
    // picture behind it stops rising. Null until the sizes are known, or on a
    // page with no controls to hold.
    // Nothing holds now (see controlsPinned): the picture scrolls away with the page.
    val headerStopScroll: () -> Float? = { null }

    // The page's name docks in the top bar as the header comes up to its
    // stop: it leaves its place in the header and travels in beside the back
    // button, the details under it fading away, and holds there from then on.
    val titleDock = remember(page.browseId) { TitleDock() }
    val dockDensity = LocalDensity.current
    val dockRangePx = with(dockDensity) { DOCK_RANGE.toPx() }
    val dockLeftPx = with(dockDensity) { (BAR_GUTTER + DOCK_BACK_WIDTH + DOCK_TITLE_GAP).toPx() }
    val barCentrePx = with(dockDensity) { (topBarHeight() - TopBarContentHeight / 2).toPx() }
    titleDock.progress = {
        val overshoot = controlsOvershoot()
        if (overshoot == null || !titleDock.anchor.isSpecified) {
            0f
        } else {
            ((overshoot + dockRangePx) / dockRangePx).coerceIn(0f, 1f)
        }
    }
    titleDock.shift = {
        val p = titleDock.progress()
        if (p <= 0f) {
            Offset.Zero
        } else {
            Offset(
                (dockLeftPx - titleDock.anchor.x) * p,
                (barCentrePx - titleDock.dockedHeight / 2f - headerStopTop - titleDock.anchor.y) * p,
            )
        }
    }

    // Real liquid glass on the header's buttons: they bend the page under
    // them. Two recordings: the picture alone, for the buttons while they are
    // still in the list (which can't sample a layer they are drawn into), and
    // the picture with the list over it, for the held copy, which the rows
    // scroll on under.
    val liquidGlassOn = LocalLiquidGlassEnabled.current && isGlassSupported()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val realGlass = liquidGlassOn && !reduceDynamicBlur
    val artBackdrop = rememberLayerBackdrop()
    val pageBackdrop = rememberLayerBackdrop()

    // The artist logo, once it has been drawn: the held header's copy of the
    // name starts with it in place, rather than showing the plain name until
    // its own copy has faded the logo in.
    var shownLogoUrl by remember(page.browseId) { mutableStateOf<String?>(null) }

    // The artist page's controls, laid out as a release's — Shuffle and Play
    // with the round Search between them — in the list and again in the held
    // header. The star, the radio and the "only local files" switch are up in
    // the top bar's pill (see [ArtistChrome]).
    val artistActionsCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val artistActions: @Composable (Modifier, Dp, Boolean) -> Unit = { rowModifier, bottomSpace, inList ->
        Column(
            rowModifier.then(if (inList) Modifier.onPlaced { artistActionsCoords[0] = it } else Modifier),
        ) {
            ReleaseActions(
                palette = palette,
                songs = songs,
                onPlay = { if (artistSongs.isNotEmpty()) onSongClick(artistSongs, 0) },
                onShuffle = { if (artistSongs.isNotEmpty()) onShuffle(artistSongs) },
                // No star on a Library artist's page of its own songs: there
                // is no channel to subscribe to, and its place stood as a
                // skeleton that never filled.
                starPageId = artistStarPageId(page.browseId),
                searching = searching,
                playRowShown = !playRowFolded,
            )
            Spacer(Modifier.height(bottomSpace))
        }
    }
    // The artist's name fades away with Play and Shuffle while searching, and
    // comes back with them, as a release's title does.
    val artistInfoAlpha by animateFloatAsState(
        targetValue = if (playRowFolded) 0f else 1f,
        animationSpec = tween(PLAY_ROW_FOLD_MS, easing = FastOutSlowInEasing),
        label = "artistInfo",
    )
    if (isArtist) {
        // A library artist is already only what is on this device.
        val offersLocal = !page.browseId.startsWith("local:")
        PublishArtistChrome(
            browseId = page.browseId,
            subscribed = page.subscription?.takeIf { onToggleSubscription != null }?.subscribed,
            onToggleSubscription = onToggleSubscription,
            onStartRadio = onStartRadio?.let { radio -> artistSongs.firstOrNull()?.let { first -> { radio(first) } } },
            localOnly = localOnly.takeIf { offersLocal },
            onToggleLocal = if (offersLocal) ({ localOnly = !localOnly }) else null,
        )
    }

    // Only as much room as it takes for the controls to reach their stop
    // with the list's foot at the bottom of the screen: worked out once the
    // controls and the room are both in view, which is only on a short list.
    var searchRoomPx by remember(page.browseId) { mutableIntStateOf(-1) }
    LaunchedEffect(page.browseId) {
        snapshotFlow {
            val info = listState.layoutInfo
            val room = info.visibleItemsInfo.firstOrNull { it.key == "search-room" }
            val controls = info.visibleItemsInfo.firstOrNull { it.index == controlsIndex }
            if (room == null || controls == null) {
                null
            } else {
                val below = room.offset - (controls.offset + controlsOffset)
                (info.viewportEndOffset - info.afterContentPadding - pinTop - below).coerceAtLeast(0)
            }
        }.collect { needed -> if (needed != null) searchRoomPx = needed }
    }
    LaunchedEffect(searching) {
        if (!searching) return@LaunchedEffect
        // Carried up until the controls reach their stop under the bar, if
        // they aren't held there already, so the rows the search narrows are
        // in view over the keyboard.
        withFrameNanos { }
        val short = controlsOvershoot() ?: return@LaunchedEffect
        if (short < 0f) {
            listState.animateScrollBy(-short, tween(PLAY_ROW_FOLD_MS + 60, easing = FastOutSlowInEasing))
        }
    }

    // The moment what is under the header was first there to draw, whether
    // it was in hand when the page opened or landed while it was up. The
    // page's entrance runs from then, top to bottom — once per opening: not
    // again on coming back to the page, nor when a refresh reloads it.
    val songsLoaded = page.songs is UiState.Success
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // Once the list has been up a moment, a row that is new to it fades in.
    // Before that the page's own entrance brings the rows in.
    var rowsSettled by remember(page.browseId) { mutableStateOf(false) }
    LaunchedEffect(page.browseId, songsLoaded) {
        if (songsLoaded) {
            delay(DETAIL_ROWS_SETTLE_MS)
            rowsSettled = true
        }
    }
    val entrance = remember(page.browseId, songsLoaded) {
        if (songsLoaded && !reduceAnimation && PageEntrance.claim(listState)) {
            PageEntrance.Run(System.currentTimeMillis())
        } else {
            null
        }
    }
    // A scroll ends the entrance's waiting: the rows in view that were still
    // to come in set off at once, and the rows the scroll brings into view
    // are simply there. Left to their turns, they were an empty gap in the
    // list, with the rows past the entrance's last slot there under it.
    LaunchedEffect(entrance) {
        val run = entrance ?: return@LaunchedEffect
        // From the frame after the one the page's things were first drawn
        // in: those are given their turns before anything hurries them.
        withFrameNanos { }
        withTimeoutOrNull(PageEntrance.JOIN_WINDOW_MS + PageEntrance.totalMs) {
            snapshotFlow { listState.isScrollInProgress }.first { it }
            run.hurry(System.currentTimeMillis())
        }
    }
    // Whether this showing of the page began with placeholders up, and how
    // many song rows there were: both as they stood while it was loading.
    val hadPlaceholders = remember(page.browseId) { page.songs is UiState.Loading }
    val placeholderRows = remember(page.browseId) {
        PageEntrance.placeholderRows(page.expectedSongs ?: PageEntrance.trackCountIn(page.subtitle))
    }
    // The real things take their placeholders' places as part of the entrance.
    val placeheld = hadPlaceholders && entrance != null

    AnimatedContent(
        targetState = activeShelf,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
        },
        label = "artist_shelf_transition",
        modifier = modifier.fillMaxSize(),
    ) { targetShelf ->
        if (targetShelf == null) {
            BoxWithConstraints(Modifier.fillMaxSize().background(palette.wash)) {
                // The artwork is drawn behind the list rather than in it, so both need
                // to agree on its height without being able to ask each other. The
                // width is the page's, so the ratio decides it and both can work it out
                // alone.
                //
                // Measured rather than read off the window. The player runs
                // full-screen at every window size, so this page's own width in
                // landscape is the *whole* window. Straight off that width, the ratio hands back
                // a hero taller than the window itself — the artwork and track list
                // end up scrolled out of sight beneath what reads as a blank page.
                // Capping against the window's own height is what keeps the ratio's
                // math honest once the width it's fed is no longer guaranteed to be
                // the narrow one it was written for.
                val artHeight = (maxWidth / if (isArtist) ARTIST_PHOTO_RATIO else SLEEVE_RATIO)
                    .coerceAtMost(maxHeight * 0.6f)
                // An album or playlist opens zoomed in on its picture, as
                // Apple Music's does: the picture runs this much further down
                // the page, with the title and the buttons under it lower.
                // The first of the scroll takes the zoom back out, to the
                // picture at the page's own width; from there it is as it was.
                // An artist's page is the same: its photo zoomed in, and the name and the
                // buttons under it as low as an album's.
                val artRoom = (maxHeight * HEADER_ZOOM_REACH - artHeight).coerceIn(0.dp, artHeight * HEADER_ZOOM_MAX)
                val artRoomPx by rememberUpdatedState(with(LocalDensity.current) { artRoom.toPx() })

                // Tell the top bar and the status bar what they are over: the
                // top of the picture while it is up there, the page's own
                // colour once it has faded or scrolled away.
                val bannerPx by rememberUpdatedState(with(LocalDensity.current) { artHeight.toPx() })
                val toneOwner = remember { Any() }
                // The glyphs lean toward the app's theme: see [topChromeOverDark].
                val appThemeDark by rememberUpdatedState(
                    LocalAppThemeDark.current ?: (MaterialTheme.colorScheme.surface.luminance() <= 0.5f),
                )
                LaunchedEffect(toneOwner) {
                    var was: Boolean? = null
                    snapshotFlow {
                        topChromeOverDark(
                            artLuminance = bannerArtLuminance(bannerTopLuminance, clipTone.luminance, clipTone.showing),
                            washLuminance = washLuminance,
                            artShowing = listState.artUnderTopBar(bannerPx, headerStopScroll(), artRoomPx),
                            themeDark = appThemeDark,
                            was = was,
                        ).also { was = it }
                    }.collect { TopChromeTone.set(toneOwner, it) }
                }
                DisposableEffect(toneOwner) { onDispose { TopChromeTone.clear(toneOwner) } }
                // The Solid style's bars take on the page's accent while it is up.
                val pageAccent = com.sudhanshu.musicpaglu.ui.components.detailButtonFill(palette.accent, palette.wash)
                // Given back as the page starts to leave, not once it has gone:
                // the bars turn back to the tab's colour with the page's way
                // out, not after it.
                val pageLeaving = com.sudhanshu.musicpaglu.ui.screens.LocalPageLeaving.current
                LaunchedEffect(toneOwner, pageAccent, pageLeaving) {
                    if (pageLeaving) {
                        com.sudhanshu.musicpaglu.ui.components.PageChromeAccent.clear(toneOwner)
                    } else {
                        com.sudhanshu.musicpaglu.ui.components.PageChromeAccent.set(toneOwner, pageAccent)
                    }
                }
                DisposableEffect(toneOwner) { onDispose { com.sudhanshu.musicpaglu.ui.components.PageChromeAccent.clear(toneOwner) } }

                Box(
                    Modifier
                        .matchParentSize()
                        .then(if (realGlass) Modifier.layerBackdrop(pageBackdrop) else Modifier),
                ) {
                PageBackground(
                    page = page,
                    palette = palette,
                    canvas = bannerCanvas?.takeIf { launchSettled },
                    artHeight = artHeight,
                    zoomRoom = artRoom,
                    listState = listState,
                    heroUrl = appleArt?.heroUrl?.takeIf { launchSettled },
                    placeholderUrl = dialArt,
                    placeholderArt = launchArt,
                    stopScroll = headerStopScroll,
                    collage = collage,
                    clipTone = clipTone,
                    modifier = Modifier
                        .matchParentSize()
                        .then(if (realGlass) Modifier.layerBackdrop(artBackdrop) else Modifier),
                )

                // The placeholders on the page's own colour, not the theme's grey.
                val skeletonTones = com.sudhanshu.musicpaglu.ui.components.detailSkeletonColors(palette.accent, palette.wash, palette.onBackground)
                val listClose = com.sudhanshu.musicpaglu.ui.screens.LocalLaunchClose.current
                CompositionLocalProvider(
                    LocalDetailGlass provides artBackdrop.takeIf { realGlass },
                    com.sudhanshu.musicpaglu.ui.components.LocalSkeletonTones provides skeletonTones,
                ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        // Rows go under the header picture rather than over
                        // it: everything after the header block dissolves
                        // into the picture's foot on its way up, while the
                        // title and controls stay over it. Once the header is
                        // held, the list's own copy of it is cut away above
                        // the held one too, so only one is ever seen.
                        // Offscreen so the cut is out of the list alone and
                        // not the artwork painted behind it.
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            // Closing onto its tile, the title, buttons and rows go
                            // as the picture comes back to the tile's (see
                            // [closingArtHeight]): on a page wider than tall they lay
                            // over the picture where the tile lands.
                            alpha = listClose.placed
                        }
                        .drawWithContent {
                            drawContent()
                            val roomPx = artRoom.toPx()
                            val artTop = listState.artTop(artHeight.toPx(), headerStopScroll(), roomPx)
                            // The picture as tall as it is drawn now: zoomed, it runs further down.
                            val artPx = artHeight.toPx() + listState.artGrow(roomPx)
                            // The bottom of the header block (title, controls,
                            // and the search field while it is open), which
                            // is never cut by the rows' fade.
                            val headerItems = listState.layoutInfo.visibleItemsInfo
                                .filter { it.key in HEADER_BLOCK_KEYS }
                            val blockBottom = headerItems.maxOfOrNull { (it.offset + it.size).toFloat() }
                                ?: if (listState.firstVisibleItemIndex == 0) size.height else 0f
                            val fadeTop = artTop + artPx * ROW_CUT_TOP
                            val fadeBottom = artTop + artPx * ROW_CUT_BOTTOM
                            val clearTo = minOf(fadeTop, size.height)
                            if (clearTo > blockBottom) {
                                drawRect(
                                    color = Color.Transparent,
                                    topLeft = Offset(0f, blockBottom),
                                    size = Size(size.width, clearTo - blockBottom),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            val bandFrom = maxOf(fadeTop, blockBottom)
                            if (fadeBottom > bandFrom) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        1f to Color.Black,
                                        startY = fadeTop,
                                        endY = fadeBottom,
                                    ),
                                    topLeft = Offset(0f, bandFrom),
                                    size = Size(size.width, fadeBottom - bandFrom),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            if (!controlsPinned) return@drawWithContent
                            val cut = (pinTop - pinBandPx).coerceAtLeast(0f)
                            drawRect(
                                color = Color.Transparent,
                                topLeft = Offset.Zero,
                                size = Size(size.width, cut),
                                blendMode = BlendMode.DstIn,
                            )
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    1f to Color.Black,
                                    startY = cut,
                                    endY = cut + pinBandPx,
                                ),
                                topLeft = Offset(0f, cut),
                                size = Size(size.width, pinBandPx),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                    // Both artist photos and release artwork run edge-to-edge up under
                    // the glass bar — the image is the top of the page, not a card on it.
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                ) {
            item(key = "header") {
                if (isArtist) {
                    Box(
                        Modifier
                            .onSizeChanged { artistHeaderHeight = it.height }
                            .graphicsLayer { alpha = artistInfoAlpha },
                    ) {
                        ArtistHeader(
                            page = page,
                            palette = palette,
                            artHeight = artHeight + artRoom,
                            appleArt = appleArt,
                            signature = signature,
                            onNamePlaced = { controlsLead = it },
                            shownLogoUrl = shownLogoUrl,
                            onLogoShown = { shownLogoUrl = it },
                            dock = titleDock,
                        )
                    }
                } else {
                    ReleaseHeader(
                        page = page,
                        palette = palette,
                        artHeight = artHeight + artRoom,
                        trackCount = songs.size,
                        songs = songs,
                        onPlay = { onSongClick(songs, 0) },
                        onShuffle = { onShuffle(songs) },
                        episodeFilter = filterControl,
                        ownedByUser = ownedByUser,
                        searching = searching,
                        playRowShown = !playRowFolded,
                        onArtistClick = onArtistClick,
                        onControlsPlaced = { top, height, lead ->
                            controlsOffset = top
                            controlsHeight = height
                            controlsLead = lead
                        },
                        controlsPinned = { controlsPinned },
                        dock = titleDock,
                    )
                }
            }


            val description = page.description

            // Up while the page loads too: the controls hold their place with
            // placeholders and fade in over them.
            if (isArtist && (songs.isNotEmpty() || page.songs is UiState.Loading)) {
                item(key = "actions") {
                    artistActions(
                        Modifier
                            .onSizeChanged {
                                controlsOffset = 0
                                controlsHeight = it.height
                            }
                            .graphicsLayer { alpha = if (controlsPinned) 0f else 1f },
                        22.dp,
                        true,
                    )
                }
                // The artist's counts, under Play: an item of its own, so it
                // scrolls on with the page while the controls are held.
                item(key = "artist-stats") {
                    ArtistStatBadges(
                        subscribers = subscriberStat,
                        monthlyListeners = monthlyStat,
                        palette = palette,
                        modifier = Modifier.graphicsLayer { alpha = artistInfoAlpha },
                    )
                }
            }

            // The first release on the shelves below, pulled out as a card of its own.
            // While the artist page is being searched, its matching songs stand
            // in for everything under the controls.
            val artistSearch = isArtist && searching
            val topRelease = if (isArtist && !artistSearch) shownSections.topRelease() else null
            if (topRelease != null) {
                item(key = "top-release") {
                    Box(Modifier.pageEntrance(0, entrance)) {
                    TopReleaseCard(
                        item = topRelease,
                        palette = palette,
                        onClick = { onSectionItemClick(topRelease) },
                        onLongPress = onSectionItemLongPress?.let { { it(topRelease) } },
                        saved = topRelease.browseId?.let { releaseLibrary[it]?.saved },
                        onToggleSaved = onToggleReleaseLibrary?.let { toggle ->
                            topRelease.browseId?.let { id -> { toggle(id) } }
                        },
                    )
                    }
                }
            }
            // Where the artist's songs and shelves start, under the card when there is one.
            val artistSlot = if (topRelease != null) 1 else 0

            // YouTube's own editorial blurb — an album or an artist only, per
            // [DetailPage.description]. A playlist never carries one, and the
            // section is skipped for it even on the rare response that does.
            //
            // On an artist page it closes the page, after the shelves, rather
            // than sitting between the action row and the songs.
            // The artist's counts close it, under the text, so a page whose blurb is
            // empty still gets the section for them.
            // The artist's counts are badges under Play now (see [ArtistStatBadges]).
            // The header holds Apple's logo here, so the ink goes at the foot of the page instead.
            val aboutSignature = if (isArtist && appleArt?.logoUrl != null) signature else null
            val showAbout = (!description.isNullOrBlank() &&
                (page.type == BrowseType.ALBUM || isArtist || isShow)) || aboutSignature != null
            fun LazyListScope.aboutItem(slot: Int) {
                if (!showAbout) return
                item(key = "about") {
                    // Clear of the last shelf above it. Coming with the full page
                    // after the rows were up, it fades in and the rows under it
                    // move down over a moment, not in one frame.
                    Box(
                        Modifier
                            .animateItem(
                                // In once the rows have made room for it: faded in
                                // as they moved, they passed over it for a moment.
                                fadeInSpec = tween(HEADER_FADE_MS, delayMillis = DETAIL_LATE_MOVE_MS),
                                placementSpec = tween(DETAIL_LATE_MOVE_MS, easing = FastOutSlowInEasing),
                                fadeOutSpec = tween(HEADER_FADE_MS / 2),
                            )
                            .pageEntrance(slot, entrance)
                            .padding(top = if (isArtist) 28.dp else 0.dp),
                    ) {
                    AboutSection(
                        title = stringResource(
                            when {
                                isArtist -> R.string.about_artist
                                isShow -> R.string.about_podcast
                                else -> R.string.about_album
                            },
                        ),
                        text = description?.takeIf { it.isNotBlank() },
                        palette = palette,
                        horizontalPadding = if (isArtist) ARTIST_CONTENT_GUTTER else ABOUT_GUTTER,
                        stats = null,
                        footer = aboutSignature?.let { sig ->
                            {
                                AboutSignature(
                                    signature = sig,
                                    name = page.title,
                                    palette = palette,
                                    horizontalPadding = ARTIST_CONTENT_GUTTER,
                                )
                            }
                        },
                    )
                    }
                }
            }
            if (!isArtist) aboutItem(0)
            // A release's rows follow its blurb, when it has one.
            val rowSlot = if (!isArtist && showAbout) 1 else 0

            when (val state = page.songs) {
                is UiState.Loading -> detailSkeleton(isArtist, songRows = placeholderRows, alpha = PLACEHOLDER_ALPHA)
                is UiState.Error -> item { MessageState(state.message) }
                is UiState.Success -> if (artistSearch) {
                    // The artist's songs that match, one under another.
                    if (artistMatches.isEmpty() && artistSongs.isNotEmpty()) {
                        item(key = "no-matches") {
                            MessageState(stringResource(R.string.nothing_matches, query))
                        }
                    }
                    itemsIndexed(
                        items = artistMatches,
                        key = { _, song -> "match_${song.videoId}" },
                    ) { index, song ->
                        Box(Modifier.padding(horizontal = ARTIST_CONTENT_GUTTER)) {
                            CompactSongRow(
                                song = song,
                                palette = palette,
                                onClick = { onSongClick(artistMatches, index) },
                                onLongPress = { onSongLongPress(song) },
                                downloadedTint = downloadedTint,
                                isCurrent = song.isSameTrackAs(currentSong),
                                isPlaying = song.isSameTrackAs(currentSong) && isPlaying,
                            )
                        }
                    }
                } else if (isArtist) {
                    // Said only once the device has been looked through, not while it is.
                    val deviceLooked = deviceArtist != null || onLoadDeviceArtist == null
                    if (localOnly && deviceLooked && artistSongs.isEmpty() && shownSections.isEmpty()) {
                        item(key = "nothing-local") { MessageState(stringResource(R.string.nothing_on_device_for_artist)) }
                    }
                    // An artist's full song list would bury the album shelves, so
                    // it pages sideways four at a time and stops at twenty. What is
                    // on the device is listed whole: it is the listener's own.
                    if (artistSongs.isNotEmpty()) item {
                        // YouTube Music's own order, play counts or not: the counts
                        // show on the rows, they do not reorder them.
                        val top = if (localOnly) artistSongs else artistSongs.take(MAX_ARTIST_SONGS)
                        PlaceheldEntrance(
                            slot = artistSlot,
                            run = entrance,
                            placeheld = placeheld,
                            placeholder = { ArtistTopSongsSkeleton() },
                        ) {
                        SectionHeading(
                            title = stringResource(if (localOnly) R.string.songs else R.string.top_songs),
                            palette = palette,
                            horizontalPadding = ARTIST_CONTENT_GUTTER,
                        )
                        BoxWithConstraints {
                            val columnWidth = trackColumnWidth(maxWidth)
                            val topSongsState = rememberLazyListState()
                            LazyRow(
                                state = topSongsState,
                                contentPadding = trackColumnPadding(maxWidth, ARTIST_CONTENT_GUTTER),
                                horizontalArrangement = Arrangement.spacedBy(TRACK_COLUMN_GAP),
                                flingBehavior = rememberSnapFlingBehavior(lazyListState = topSongsState),
                            ) {
                                items(top.chunked(SONGS_PER_COLUMN)) { column ->
                                    Column(Modifier.width(columnWidth)) {
                                        column.forEach { song ->
                                            androidx.compose.runtime.CompositionLocalProvider(
                                                com.sudhanshu.musicpaglu.ui.components.LocalCountWaveClock provides countWave,
                                            ) {
                                            CompactSongRow(
                                                song = song,
                                                palette = palette,
                                                onClick = { onSongClick(top, top.indexOf(song)) },
                                                onLongPress = { onSongLongPress(song) },
                                                subtitle = remember(song, playCountSource, playCountsVersion, playsFormat, spotifyCountsLoading) {
                                                    playCountSubtitle(
                                                        playCountLabel(song.videoId, playCountSource, playsFormat, spotifyCountsLoading),
                                                        song.artist,
                                                        playCountSource,
                                                    )
                                                },
                                                downloadedTint = downloadedTint,
                                                isCurrent = song.isSameTrackAs(currentSong),
                                                isPlaying = song.isSameTrackAs(currentSong) && isPlaying,
                                            )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                } else {
                    // Every row on an album carries the same sleeve, which is
                    // already the largest thing on the page — Apple Music
                    // numbers those rows instead, and so does this.
                    val numbered = page.type == BrowseType.ALBUM
                    if (matches.isEmpty() && state.data.isNotEmpty()) {
                        item(key = "no-matches") {
                            MessageState(
                                if (query.isBlank() && episodeFilter != EpisodeFilter.ALL) {
                                    stringResource(R.string.episode_filter_none)
                                } else {
                                    stringResource(R.string.nothing_matches, query)
                                },
                            )
                        }
                    }
                    itemsIndexed(
                        items = matches,
                        key = { _, entry -> rowKeys[entry.index] },
                    ) { position, entry ->
                        val song = entry.value
                        val isCurrent = song.isSameTrackAs(currentSong)
                        // The first screenful comes in a row at a time, top to
                        // bottom. Anything after (scrolling, a filter) is
                        // simply there.
                        // A row that lands on a placeholder fades in over it
                        // as the placeholder fades out.
                        PlaceheldEntrance(
                            slot = rowSlot + position,
                            run = entrance,
                            placeheld = placeheld && position < placeholderRows,
                            placeholder = { SongRowSkeleton(index = position) },
                            // Moved down by what comes in late above (the About
                            // text), over a moment rather than in one frame.
                            modifier = if (reduceAnimation) {
                                Modifier
                            } else {
                                // Also what a re-read changes: a row that comes
                                // fades in, one that goes fades out, and the
                                // rest move to their places.
                                Modifier.animateItem(
                                    fadeInSpec = if (rowsSettled) tween(DETAIL_ROW_FADE_MS) else null,
                                    placementSpec = tween(DETAIL_LATE_MOVE_MS, easing = FastOutSlowInEasing),
                                    fadeOutSpec = if (rowsSettled) tween(DETAIL_ROW_FADE_MS) else null,
                                )
                            },
                        ) {
                        // An episode's own row where its row says more than a track's
                        // does, as on its show's page. One listed among tracks (a
                        // playlist, a search) says only that it is an episode, and
                        // keeps a track's row.
                        val episode = song.episode?.takeIf {
                            it.description != null || it.released != null || it.views != null
                        }
                        if (episode != null) {
                            EpisodeRow(
                                song = song,
                                info = episode,
                                palette = palette,
                                onClick = {
                                    if (selecting) toggleSelected(song) else onSongClick(queue, position)
                                },
                                onLongPress = {
                                    if (selecting) {
                                        selectionHaptics.play(Haptic.Select)
                                        toggleSelected(song)
                                    } else {
                                        onSongLongPress(song)
                                    }
                                },
                                // No ⋮: the hold is the way to the menu.
                                onSwipeToQueue = { onSongSwipe(song, it) },
                                selected = song.videoId in selectedIds,
                                selectionMode = selecting,
                                isCurrent = isCurrent,
                                isPlaying = isCurrent && isPlaying,
                            )
                        } else {
                        // An album's row shows its play count before its artist.
                        val playCount = if (numbered) {
                            remember(song.videoId, playCountSource, playCountsVersion, playsFormat, spotifyCountsLoading) {
                                playCountLabel(song.videoId, playCountSource, playsFormat, spotifyCountsLoading && song.localUri == null)
                            }
                        } else null
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.sudhanshu.musicpaglu.ui.components.LocalCountWaveClock provides countWave,
                        ) {
                        SongRow(
                            song = if (numbered) {
                                // A downloaded copy's format ("AAC · 131 kbps") is left off a
                                // release's rows: the listing that replaces the copy has none, and
                                // the line changed twice on the way, once for the count and once
                                // for the format. Now only the count comes in, in one change.
                                val row = albumRowSong(song, onDevicePage = page.browseId.startsWith("local:"))
                                if (playCount == null) row else row.copy(artist = playCountSubtitle(playCount, song.artist, playCountSource))
                            } else {
                                song.copy(
                                    thumbnailUrl = rowArt[song.videoId] ?: song.thumbnailUrl ?: page.thumbnailUrl,
                                )
                            },
                            onClick = {
                                if (selecting) toggleSelected(song) else onSongClick(queue, position)
                            },
                            // A hold opens the track's menu, as on Home; while picking, it ticks.
                            onLongPress = {
                                if (selecting) {
                                    selectionHaptics.play(Haptic.Select)
                                    toggleSelected(song)
                                } else {
                                    onSongLongPress(song)
                                }
                            },
                            // No ⋮: the hold is the way to the menu.
                            showMore = false,
                            selected = song.videoId in selectedIds,
                            selectionMode = selecting,
                            onSwipeToQueue = { onSongSwipe(song, it) },
                            rowBackground = Color.Transparent,
                            // The track's place on the release, not its place in
                            // what the filter — or a sort — left standing.
                            trackNumber = originalTrackNumbers[song.videoId].takeIf { numbered },
                            subtitleColor = palette.onBackgroundVariant,
                            downloadedTint = downloadedTint,
                            // Liked Music: every row is liked.
                            showLiked = page.browseId != YtMusicRepository.LIKED_MUSIC && page.browseId != "LM",
                            isCurrent = isCurrent,
                            isPlaying = isCurrent && isPlaying,
                            activeTint = palette.accent,
                            searchPlayingStyle = true,
                        )
                        }
                        }
                        }
                    }
                    // Placeholders with no song to land on them go out in turn.
                    val leftover = placeholderRows - matches.size
                    if (placeheld && leftover > 0) {
                        item(key = "placeholders-out") {
                            LeftoverPlaceholders(
                                firstRow = matches.size,
                                count = leftover,
                                firstSlot = rowSlot + matches.size,
                                run = entrance,
                            )
                        }
                    }
                }
            }

            // Tracks YouTube offers to round the playlist out, never folded
            // into the list above — see [DetailPage.suggestedSongs].
            if (suggested.isNotEmpty()) {
                // Under the rows, so only a short playlist has these in its entrance.
                val suggestedSlot = rowSlot + matches.size
                item(key = "suggested-heading") {
                    Box(Modifier.pageEntrance(suggestedSlot, entrance)) {
                        SectionHeading(stringResource(R.string.suggested), palette)
                    }
                }
                itemsIndexed(
                    suggested,
                    key = { _, song -> "suggested-${song.videoId}" },
                ) { index, song ->
                    Column(Modifier.pageEntrance(suggestedSlot + 1 + index, entrance)) {
                    SuggestedSongRow(
                        song = song,
                        palette = palette,
                        onClick = { onSongClick(suggested, index) },
                        onLongPress = { onSongLongPress(song) },
                        onAdd = { onAddSuggested(song) },
                        downloadedTint = downloadedTint,
                        isCurrent = song.isSameTrackAs(currentSong),
                        isPlaying = song.isSameTrackAs(currentSong) && isPlaying,
                    )
                    }
                }
            }

            // Albums / Singles & EPs carousels (artist pages).
            val shelfSlot = artistSlot + if (artistSongs.isNotEmpty()) 1 else 0
            itemsIndexed(if (artistSearch) emptyList() else shownSections) { shelfIndex, shelf ->
                val canShowAll = shelf.items.size > ARTIST_ROW_MAX_ITEMS
                val displayItems = remember(shelf.items) {
                    if (canShowAll) shelf.items.take(ARTIST_ROW_MAX_ITEMS) else shelf.items
                }
                PlaceheldEntrance(
                    slot = shelfSlot + shelfIndex,
                    run = entrance,
                    placeheld = placeheld && shelfIndex == 0,
                    placeholder = { ArtistShelfSkeleton() },
                    modifier = Modifier.padding(top = 22.dp),
                ) {
                    SectionHeading(
                        title = shelf.title,
                        palette = palette,
                        onShowAll = if (canShowAll) { { onActiveShelfChange(shelf) } } else null,
                        horizontalPadding = ARTIST_CONTENT_GUTTER,
                    )
                    val carouselState = rememberLazyListState()
                    LazyRow(
                        state = carouselState,
                        contentPadding = PaddingValues(horizontal = ARTIST_CONTENT_GUTTER),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        flingBehavior = rememberSnapFlingBehavior(lazyListState = carouselState),
                    ) {
                        items(displayItems) { item ->
                            SectionCard(
                                item = item,
                                palette = palette,
                                onClick = { onSectionItemClick(item) },
                                onLongPress = onSectionItemLongPress?.let { { it(item) } },
                                modifier = Modifier.width(if (item.isVideo) VIDEO_CARD_WIDTH else SHELF_CARD_WIDTH),
                            )
                        }
                    }
                }
            }
            if (isArtist && !artistSearch) aboutItem(shelfSlot + shownSections.size)
            // Room under a short list, so opening the search can still carry
            // its field all the way up under the bar.
            if (searchUsed) {
                item(key = "search-room") {
                    val room = searchRoomPx
                    Spacer(
                        Modifier.height(
                            if (room < 0) this@BoxWithConstraints.maxHeight else with(LocalDensity.current) { room.toDp() },
                        ),
                    )
                }
            }
        }
                }
                }

                // The held header: a copy of the page's top — title, credit
                // and controls — at the place it stopped. The artwork behind it
                // holds at the same place (see [PageBackground]'s floor), and
                // the list's own copy is cut away while this one is up, so only
                // one is ever seen or pressed. Nothing in it but the buttons
                // takes a touch, so a drag on the title still scrolls the list.
                if (controlsPinned) CompositionLocalProvider(LocalDetailGlass provides pageBackdrop.takeIf { realGlass }) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(0, headerStopTop) },
                    ) {
                        if (isArtist) {
                            Column {
                                ArtistHeader(
                                    page = page,
                                    palette = palette,
                                    artHeight = artHeight + artRoom,
                                    appleArt = appleArt,
                                    signature = signature,
                                    shownLogoUrl = shownLogoUrl,
                                    dock = titleDock,
                                )
                                artistActions(Modifier, 0.dp, false)
                            }
                        } else {
                            ReleaseHeader(
                                page = page,
                                palette = palette,
                                artHeight = artHeight + artRoom,
                                trackCount = songs.size,
                                songs = songs,
                                onPlay = { onSongClick(songs, 0) },
                                onShuffle = { onShuffle(songs) },
                                episodeFilter = filterControl,
                                ownedByUser = ownedByUser,
                                searching = searching,
                                playRowShown = !playRowFolded,
                                onArtistClick = onArtistClick,
                                dock = titleDock,
                            )
                        }
                    }
                }

                // The search field is the top bar's pill, opened out over the
                // place the name docks in: the docked name gives way to it.
                val searchOpen by animateFloatAsState(
                    targetValue = if (searching) 1f else 0f,
                    animationSpec = tween(SEARCH_OPEN_MS, easing = FastOutSlowInEasing),
                    label = "searchOpen",
                )

                // Edit Playlist lies over the page, and the name in the bar,
                // which the app draws above both, has to go with the page.
                val editOpen by animateFloatAsState(
                    targetValue = if (com.sudhanshu.musicpaglu.ui.components.PlaylistEdit.isOn(page.browseId)) 1f else 0f,
                    label = "editOpen",
                )

                // The name in the bar: drawn over the header's own copy the
                // whole way in, and alone once it is there. Drawn by the app
                // over the bar's blur (see [DockedTitles]): drawn here, in the
                // page, the blur went over it with the rows.
                val maxWidthPx = constraints.maxWidth
                val titleInBar: @Composable () -> Unit = {
                    if (titleDock.anchor.isSpecified) {
                        val edgePx = TopBarActionsEdge.startPx
                        val rightPx = if (edgePx == Int.MAX_VALUE) {
                            maxWidthPx - with(dockDensity) { BAR_GUTTER.toPx() }
                        } else {
                            edgePx - with(dockDensity) { DOCK_TITLE_GAP.toPx() }
                        }
                        DockedTitle(
                            title = page.title,
                            color = palette.onBackground,
                            dock = titleDock,
                            slotWidthPx = (rightPx - dockLeftPx).coerceAtLeast(0f),
                            headerTop = { headerStopTop - (controlsOvershoot() ?: 0f).coerceAtMost(0f) },
                            shown = { (1f - searchOpen) * (1f - editOpen) },
                        )
                    }
                }
                val latestTitleInBar by rememberUpdatedState(titleInBar)
                DisposableEffect(page.browseId) {
                    val drawn: @Composable () -> Unit = { latestTitleInBar() }
                    DockedTitles.byPage[page.browseId] = drawn
                    onDispose { if (DockedTitles.byPage[page.browseId] === drawn) DockedTitles.byPage.remove(page.browseId) }
                }
    }
} else {
    ArtistShelfGridPage(
        shelf = targetShelf,
        palette = palette,
        onItemClick = onSectionItemClick,
        onItemLongPress = onSectionItemLongPress,
        contentPadding = contentPadding,
    )
}
}
}

/**
 * An album or playlist: the title, credit, meta and action buttons that sit
 * over the foot of the artwork.
 *
 * The artwork itself is not here — [PageBackground] draws it, pinned behind
 * the list while this scrolls over it. What this item holds in
 * its place is a spacer of exactly the picture's height, which is what keeps
 * the two in step: the list reserves the room, the background fills it.
 */
@Composable
private fun ReleaseHeader(
    page: DetailPage,
    palette: ArtworkPalette,
    artHeight: Dp,
    trackCount: Int,
    songs: List<Song>,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    searching: Boolean,
    onArtistClick: (String, String) -> Unit,
    /** A show's episode filter, in Shuffle's place; null on a release. */
    episodeFilter: EpisodeFilterControl? = null,
    /** False while Play and Shuffle are folded away (see [DetailScreen]). */
    playRowShown: Boolean = true,
    /**
     * Where the controls row sits inside this header, how tall it is, and how
     * far above it the title starts, in px.
     */
    onControlsPlaced: (top: Int, height: Int, lead: Int) -> Unit = { _, _, _ -> },
    /** True while the pinned copy above the list stands in for the row here. */
    controlsPinned: () -> Boolean = { false },
    /** The name on its way into the top bar; null where it stays put. */
    dock: TitleDock? = null,
    /** See [DetailScreen]'s own. */
    ownedByUser: Boolean = false,
) {
    val (listedCredit, meta) = page.headerLines(trackCount, songs.playtime())
    // An album opened from a tile or a card that did not name its artist:
    // the tracks already here (downloaded ones are here at once) do.
    val credit = releaseCredit(listedCredit, page.type == BrowseType.ALBUM, songs.map { it.artist })
    // The title, credit and meta line fade away with Play and Shuffle while
    // searching, and come back with them.
    val infoAlpha by animateFloatAsState(
        targetValue = if (playRowShown) 1f else 0f,
        animationSpec = tween(PLAY_ROW_FOLD_MS, easing = FastOutSlowInEasing),
        label = "releaseInfo",
    )
    val titleLayout = remember { arrayOfNulls<TextLayoutResult>(1) }
    // The credit and meta line are gone by the time the name is most of the
    // way into the bar.
    val detailsAlpha = { infoAlpha * (1f - ((dock?.let { it.progress() } ?: 0f) / DOCK_DETAILS_FADE).coerceIn(0f, 1f)) }
    // Held outside state: only read when the row reports where it landed.
    val headerCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val titleTop = remember { intArrayOf(0) }
    // Every row on a release carries the same credit — see [pageCredit] — so
    // the first one speaks for the whole page, the same source the rows'
    // own long-press "Open artist" already reads from.
    val artist = songs.firstOrNull()

    // The outer Box just needs to be as tall as its content — we don't force
    // an aspect ratio here so the action buttons can extend below the artwork.
    Box(Modifier.fillMaxWidth().onPlaced { headerCoords[0] = it }) {

        Spacer(Modifier.fillMaxWidth().height(artHeight + HEADER_DROP))

        // Text + action row stacked, pinned to the bottom of the Box.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = RELEASE_HEADER_FOOT),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = page.title,
                style = MaterialTheme.typography.headlineMedium,
                color = palette.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { titleLayout[0] = it },
                modifier = Modifier
                    .padding(horizontal = HEADER_GUTTER)
                    .onGloballyPositioned { title ->
                        val header = headerCoords[0]?.takeIf { it.isAttached } ?: return@onGloballyPositioned
                        titleTop[0] = header.localPositionOf(title, Offset.Zero).y.roundToInt()
                    }
                    .dockingName(dock, headerCoords, titleLayout, startScale = 1f) { infoAlpha },
            )
            // Artist / credit line. Its place is held from the page's first
            // frame with a bar standing in, for a page whose credit comes only
            // with the full page: it popped in a moment after the page opened,
            // and the title moved up for it. Given up on after a while.
            var creditWait by remember(page.browseId) {
                // An album always has an artist to name; other pages may have no credit at all.
                mutableStateOf(credit.isBlank() && page.type == BrowseType.ALBUM && !page.browseId.startsWith("local:"))
            }
            LaunchedEffect(page.browseId) {
                kotlinx.coroutines.delay(CREDIT_WAIT_MS)
                creditWait = false
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = credit.isBlank() && creditWait,
                enter = androidx.compose.animation.EnterTransition.None,
                // The credit taking its place: gone at once under it. Given
                // up on: folded away over a moment.
                exit = if (credit.isNotBlank()) {
                    androidx.compose.animation.ExitTransition.None
                } else {
                    fadeOut(tween(HEADER_FADE_MS / 2)) +
                        androidx.compose.animation.shrinkVertically(tween(DETAIL_LATE_MOVE_MS, easing = FastOutSlowInEasing))
                },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(2.dp))
                    // The line's own height where the type sets one in sp; a theme's
                    // line height in em (or none) cannot be turned into dp alone.
                    val lineHeight = creditLineHeight(MaterialTheme.typography.titleMedium.lineHeight, LocalDensity.current)
                    Box(Modifier.height(lineHeight), contentAlignment = Alignment.Center) {
                        val (skeleton, skeletonSweep) = com.sudhanshu.musicpaglu.ui.components.detailSkeletonColors(palette.accent, palette.wash, palette.onBackground)
                        ShimmerBox(Modifier.width(CREDIT_SKELETON_WIDTH).height(lineHeight * 0.7f), RoundedCornerShape(6.dp), skeleton, skeletonSweep)
                    }
                }
            }
            if (credit.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = com.sudhanshu.musicpaglu.ui.components.OwnerMask.hide(credit),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = HEADER_GUTTER)
                        .graphicsLayer { alpha = detailsAlpha() }
                        .let { m ->
                            val id = artist?.artistId
                            if (id == null) {
                                m
                            } else {
                                m.clip(RoundedCornerShape(6.dp))
                                    .clickable { onArtistClick(id, artist.artist) }
                            }
                        },
                )
            }
            // Metadata (kind • year • count)
            if (meta.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                    color = palette.onBackgroundVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = HEADER_GUTTER)
                        .graphicsLayer { alpha = detailsAlpha() },
                )
            }

            // Action buttons — live inside the header so there is zero gap
            // between the cover zone and the first song row.
            // A show's filter stays when nothing is in it, to be tapped on.
            if (songs.isNotEmpty() || episodeFilter != null || page.songs is UiState.Loading) {
                Spacer(Modifier.height(14.dp))
                ReleaseActions(
                    palette = palette,
                    songs = songs,
                    onPlay = onPlay,
                    onShuffle = onShuffle,
                    episodeFilter = episodeFilter,
                    searching = searching,
                    playRowShown = playRowShown,
                    savePageId = page.browseId,
                    savePageTitle = page.title,
                    ownedByUser = ownedByUser,
                    loading = page.songs is UiState.Loading,
                    modifier = Modifier
                        .onGloballyPositioned { row ->
                            val header = headerCoords[0]?.takeIf { it.isAttached } ?: return@onGloballyPositioned
                            val top = header.localPositionOf(row, Offset.Zero).y.roundToInt()
                            onControlsPlaced(top, row.size.height, (top - titleTop[0]).coerceAtLeast(0))
                        }
                        .graphicsLayer { alpha = if (controlsPinned()) 0f else 1f }
                        // Not drawn at all while the held copy stands in: at no
                        // alpha alone, the row still showed above the held one on
                        // a page whose save circle is greyed (a layer of its own).
                        .drawWithContent { if (!controlsPinned()) drawContent() },
                )
            }
        }
    }
}

/**
 * A release's controls, as Apple Music lays them out: Play in the middle, the
 * round Shuffle on its left and the round save "+" on its right. The page's
 * search opens from the bottom bar's Search button, and its field is the top
 * bar's pill, opened out (see [com.sudhanshu.musicpaglu.ui.components.PageSearch]).
 * The release's menu lives up in that pill — see
 * [com.sudhanshu.musicpaglu.ui.components.ReleaseChrome].
 *
 * Drawn in the header, and again pinned under the top bar once the header has
 * scrolled it up there, so both copies have to be the same thing. While the
 * tracks load, placeholders of the same size hold their place, so nothing
 * above or below moves when the real ones fade in over them.
 */
@Composable
private fun ReleaseActions(
    palette: ArtworkPalette,
    songs: List<Song>,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    searching: Boolean,
    modifier: Modifier = Modifier,
    /** A show's episode filter, drawn in Shuffle's place; null on a release. */
    episodeFilter: EpisodeFilterControl? = null,
    playRowShown: Boolean = true,
    /** The page whose save "+" stands right of Play; null where there is none (an artist). */
    savePageId: String? = null,
    /** That page's name, for the sync button of a Spotify playlist. */
    savePageTitle: String = "",
    /** A playlist of the user's own: with nothing to save, the circle stands greyed out. */
    ownedByUser: Boolean = false,
    /** The artist page whose favourite star stands right of Play, where a release's save does. */
    starPageId: String? = null,
    /** Whether the page's tracks & library metadata are still loading. */
    loading: Boolean = false,
) {
    val context = LocalContext.current
    val starred = if (ArtistChrome.owns(starPageId)) ArtistChrome.subscribed else null
    val saved = if (ReleaseChrome.owns(savePageId)) ReleaseChrome.saved else null
    // A Spotify playlist has nothing to save: its third button syncs it.
    val spotifyPage = savePageId?.startsWith(SPOTIFY_PAGE_PREFIX) == true
    val sync = com.sudhanshu.musicpaglu.ui.components.rememberPageSync(savePageId, savePageTitle)
    // While the page loads, whether it is saved is not known yet: the save
    // circle's place is held wherever the page may offer saving, so the circle
    // has a placeholder as Shuffle and Play have. Not a page of this device.
    val saveMayCome = saved != null || ownedByUser ||
        (ReleaseChrome.owns(savePageId) && ReleaseChrome.canSave && savePageId?.startsWith("local:") != true)
    // Decided from the kind of page, before anything of it is known: a release
    // from YouTube Music (not one of this device) or an artist keeps its third
    // button's place from the first frame. Left to the page's library state,
    // which some pages get only with the full page, the button popped in
    // beside Play a moment after the page opened.
    val thirdComes = if (spotifyPage) {
        sync != null
    } else if (ReleaseChrome.owns(savePageId)) {
        saveMayCome || starPageId != null
    } else {
        saveMayCome || starPageId != null || (loading && savePageId != null && !savePageId.startsWith("local:"))
    }
    // Shuffle and Play shrink away while the search is open, and pop back
    // as it closes; the row keeps its height, the field takes it over.
    val rowFold by animateFloatAsState(
        targetValue = if (playRowShown) 0f else 1f,
        animationSpec = tween(PLAY_ROW_FOLD_MS, easing = FastOutSlowInEasing),
        label = "playRowFold",
    )
    val folding = Modifier.graphicsLayer {
        val k = 1f - 0.4f * rowFold
        scaleX = k
        scaleY = k
        alpha = 1f - rowFold
    }
    // On the page's own colour, not the theme's grey.
    val (skeleton, skeletonSweep) = com.sudhanshu.musicpaglu.ui.components.detailSkeletonColors(palette.accent, palette.wash, palette.onBackground)
    AnimatedContent(
        targetState = songs.isNotEmpty() || episodeFilter != null,
        transitionSpec = {
            fadeIn(tween(HEADER_FADE_MS)) togetherWith fadeOut(tween(HEADER_FADE_MS))
        },
        contentAlignment = Alignment.Center,
        label = "releaseActions",
        modifier = modifier,
    ) { ready ->
      // In the Solid style, Shuffle and save in a darker tone of the page's accent.
      com.sudhanshu.musicpaglu.ui.components.ProvideDetailButtonColors(palette.accent, palette.wash) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HEADER_GUTTER)
                .then(if (ready) Modifier else Modifier.graphicsLayer { alpha = 0.4f }),
        ) {
            // The Google theme's Material 3 split button: one group, the outer
            // ends round, the inner corners small, a narrow gap. Every other
            // theme keeps Play as a pill between the Shuffle and save circles.
            val split = com.sudhanshu.musicpaglu.ui.components.googleTheme()
            val gap = if (split) RELEASE_SPLIT_GAP else RELEASE_PILL_GAP
            if (!ready) {
                ReleaseActionsRow(
                    gap = gap,
                    shuffle = { ShimmerBox(it, CircleShape, skeleton, skeletonSweep) },
                    play = { ShimmerBox(it, CircleShape, skeleton, skeletonSweep) },
                    save = if (thirdComes || starred != null) {
                        { ShimmerBox(it, CircleShape, skeleton, skeletonSweep) }
                    } else {
                        null
                    },
                )
                return@Box
            }
            val hasSave = saved != null || ownedByUser || starred != null || sync != null
            val firstShape = if (split) {
                com.sudhanshu.musicpaglu.ui.components.splitSegmentShape(first = true, last = false, inner = RELEASE_INNER_CORNER)
            } else {
                CircleShape
            }
            val playShape = if (split) {
                com.sudhanshu.musicpaglu.ui.components.splitSegmentShape(first = false, last = !hasSave, inner = RELEASE_INNER_CORNER)
            } else {
                CircleShape
            }
            val lastShape = if (split) {
                com.sudhanshu.musicpaglu.ui.components.splitSegmentShape(first = false, last = true, inner = RELEASE_INNER_CORNER)
            } else {
                CircleShape
            }
            // The save button's place while it is not known whether the
            // release is saved: held by a bar, which then cross-fades into
            // the button where it stands.
            val waitingForSave = loading && saved == null && !ownedByUser && starred == null && sync == null && thirdComes
            val realSave: (@Composable (Modifier) -> Unit)? = if (sync != null) {
                {
                    SyncCircle(
                        sync = sync,
                        enabled = !searching,
                        shape = lastShape,
                        modifier = it.then(folding),
                    )
                }
            } else if (saved != null) {
                {
                    SaveCircle(
                        saved = saved,
                        onToggle = ReleaseChrome::toggleSave,
                        enabled = !searching,
                        shape = lastShape,
                        modifier = it.then(folding),
                    )
                }
            } else if (ownedByUser) {
                {
                    SaveCircle(
                        saved = false,
                        greyed = true,
                        onToggle = {
                            com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, R.string.playlist_belongs_to_you, Toast.LENGTH_SHORT, com.sudhanshu.musicpaglu.ui.components.ToastGlyph.INFO).show()
                        },
                        enabled = !searching,
                        shape = lastShape,
                        modifier = it.then(folding),
                    )
                }
            } else if (starred != null) {
                {
                    StarCircle(
                        starred = starred,
                        onToggle = ArtistChrome::toggleFavorite,
                        enabled = !searching,
                        shape = lastShape,
                        modifier = it.then(folding),
                    )
                }
            } else {
                null
            }
            ReleaseActionsRow(
                gap = gap,
                shuffle = if (episodeFilter != null) {
                    {
                        // A show's episodes are listened to in order, so its
                        // filter takes Shuffle's place. The pill names the
                        // filter that is on, as text alone so that it fits,
                        // and opens the menu of filters out of itself.
                        GlassPill(
                            icon = null,
                            label = stringResource(episodeFilterLabel(episodeFilter.filter)),
                            contentDescription = stringResource(R.string.episode_filter) + ", " +
                                stringResource(episodeFilterLabel(episodeFilter.filter)),
                            onClick = { EpisodeFilterMenu.show(episodeFilter.filter, episodeFilter.onSelect) },
                            enabled = !searching,
                            compact = true,
                            shape = firstShape,
                            modifier = it.then(folding).menuAnchor(),
                        )
                    }
                } else {
                    {
                    // Icon only: a circle, as Apple's is.
                    GlassPill(
                        icon = BitChordIcons.Shuffle,
                        label = null,
                        contentDescription = stringResource(R.string.shuffle),
                        onClick = onShuffle,
                        haptic = Haptic.Resume,
                        enabled = !searching,
                        shape = firstShape,
                        modifier = it.then(folding),
                    )
                    }
                },
                play = {
                    PlayPill(
                        onClick = { if (!searching) onPlay() },
                        size = RELEASE_PILL_HEIGHT,
                        horizontalPadding = 12.dp,
                        // The artwork's own colour, as on the artist page, a
                        // touch more see-through than the artist page's circle.
                        containerColor = palette.accent,
                        fillAlpha = RELEASE_PLAY_FILL_ALPHA,
                        lightContent = true,
                        shape = playShape,
                        modifier = it.then(folding),
                    )
                },
                save = if (realSave == null && !waitingForSave) {
                    null
                } else {
                    { slot ->
                        androidx.compose.animation.Crossfade(
                            targetState = waitingForSave,
                            modifier = slot,
                            animationSpec = tween(HEADER_FADE_MS),
                            label = "saveSlot",
                        ) { waiting ->
                            val fill = Modifier.fillMaxSize()
                            if (waiting || realSave == null) {
                                ShimmerBox(fill, CircleShape, skeleton, skeletonSweep)
                            } else {
                                realSave(fill)
                            }
                        }
                    }
                },
            )
        }
      }
    }
}

/**
 * The release controls' one row, as Apple Music's: Play in the middle of the
 * row at [RELEASE_PLAY_SHARE] of its width, Shuffle against its left and the
 * save circle against its right. Shuffle's slot is a circle, or wider for
 * what stands in it on a show (its episode filter, a word). Each slot is
 * handed the modifier that sizes it; [save] is null where nothing is saved.
 */
@Composable
private fun ReleaseActionsRow(
    gap: Dp,
    shuffle: @Composable (Modifier) -> Unit,
    play: @Composable (Modifier) -> Unit,
    save: (@Composable (Modifier) -> Unit)?,
) {
    // On a tablet a narrower Play: the row's share of a wide pane was a bar.
    val playShare = releasePlayShare(tablet = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= TABLET_SMALLEST_WIDTH_DP)
    androidx.compose.ui.layout.Layout(
        content = {
            shuffle(Modifier.height(RELEASE_PILL_HEIGHT))
            play(Modifier.height(RELEASE_PILL_HEIGHT))
            if (save != null) save(Modifier.size(RELEASE_PILL_HEIGHT))
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val gapPx = gap.roundToPx()
        val circle = RELEASE_PILL_HEIGHT.roundToPx()
        val side = ((width - 2 * gapPx) / 2).coerceAtLeast(0)
        val playWidth = (width * playShare).roundToInt()
            .coerceIn(0, (width - 2 * (circle + gapPx)).coerceAtLeast(0))
        val playLeft = (width - playWidth) / 2
        val leftRoom = (playLeft - gapPx).coerceAtLeast(0)
        val shuffle = measurables[0].measure(
            Constraints(minWidth = minOf(circle, leftRoom), maxWidth = minOf(side, leftRoom), minHeight = circle, maxHeight = circle),
        )
        val play = measurables[1].measure(Constraints.fixed(playWidth, circle))
        val save = measurables.getOrNull(2)?.measure(Constraints.fixed(circle, circle))
        layout(width, circle) {
            shuffle.place(playLeft - gapPx - shuffle.width, 0)
            play.place(playLeft, 0)
            save?.place(playLeft + playWidth + gapPx, 0)
        }
    }
}

/**
 * The round save "+" right of Play: a plus that folds into a tick once the
 * release is in the library, with the like heart's burst. [greyed] out where
 * there is nothing to save, it still takes the tap, for [onToggle] to say why.
 */
@Composable
private fun SaveCircle(
    saved: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    greyed: Boolean = false,
    /** Its outline: a circle alone, a segment of the row's split button beside the others. */
    shape: androidx.compose.foundation.shape.CornerBasedShape = CircleShape,
) {
    val haptics = rememberHaptics()
    val burst = rememberLikeAnimation()
    val description = stringResource(
        when {
            greyed -> R.string.playlist_belongs_to_you
            saved -> R.string.remove_from_library
            else -> R.string.add_to_library
        },
    )
    val dent = rememberPressDent()
    Box(
        modifier = modifier
            .pressSink(dent)
            .headerGlass(shape)
            .clip(shape)
            .pressShade(dent)
            .clickable(interactionSource = dent.interactions, indication = null, enabled = enabled) {
                if (greyed) {
                    haptics.play(Haptic.Tap)
                } else {
                    haptics.play(if (saved) Haptic.ToggleOff else Haptic.ToggleOn)
                    burst.onToggle(wasLiked = saved)
                }
                onToggle()
            },
        contentAlignment = Alignment.Center,
    ) {
        // Greyed as one layer of its own, with the glyph drawn opaque: lines
        // that each carry the transparency add up where they cross.
        Box(Modifier.graphicsLayer { alpha = if (greyed) SAVE_GREYED_ALPHA else 1f }) {
            LibraryCheck(
                saved = saved,
                animation = burst,
                tint = com.sudhanshu.musicpaglu.ui.components.LocalDetailButtonColors.current?.ink ?: MaterialTheme.colorScheme.onSurface,
                size = 22.dp,
                contentDescription = description,
            )
        }
    }
}

/**
 * The round sync button right of a Spotify playlist's Play: the sync arrows, a
 * spinner while the copy is made, and a tick once it is synced.
 */
@Composable
private fun SyncCircle(
    sync: com.sudhanshu.musicpaglu.ui.components.PageSyncButton,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    /** Its outline: a circle alone, a segment of the row's split button beside the others. */
    shape: androidx.compose.foundation.shape.CornerBasedShape = CircleShape,
) {
    val haptics = rememberHaptics()
    val dent = rememberPressDent()
    val ink = com.sudhanshu.musicpaglu.ui.components.LocalDetailButtonColors.current?.ink ?: MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .pressSink(dent)
            .headerGlass(shape)
            .clip(shape)
            .pressShade(dent)
            .clickable(interactionSource = dent.interactions, indication = null, enabled = enabled) {
                haptics.play(Haptic.Tap)
                sync.onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.animation.Crossfade(targetState = sync.state, label = "pageSync") { state ->
            if (state == com.sudhanshu.musicpaglu.ui.components.PageSyncState.COPYING) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = ink,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                val on = state == com.sudhanshu.musicpaglu.ui.components.PageSyncState.ON
                androidx.compose.material3.Icon(
                    imageVector = if (on) {
                        androidx.compose.material.icons.Icons.Rounded.Check
                    } else {
                        androidx.compose.material.icons.Icons.Rounded.Sync
                    },
                    contentDescription = stringResource(if (on) R.string.sync_stop else R.string.sync_playlist),
                    tint = ink,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** The round favourite star right of an artist's Play: the star the top bar's pill had, with its burst. */
@Composable
private fun StarCircle(
    starred: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    /** Its outline: a circle alone, a segment of the row's split button beside the others. */
    shape: androidx.compose.foundation.shape.CornerBasedShape = CircleShape,
) {
    val haptics = rememberHaptics()
    val burst = rememberLikeAnimation()
    val dent = rememberPressDent()
    Box(
        modifier = modifier
            .pressSink(dent)
            .headerGlass(shape)
            .clip(shape)
            .pressShade(dent)
            .clickable(interactionSource = dent.interactions, indication = null, enabled = enabled) {
                haptics.play(if (starred) Haptic.ToggleOff else Haptic.ToggleOn)
                burst.onToggle(wasLiked = starred)
                onToggle()
            },
        contentAlignment = Alignment.Center,
    ) {
        LikeHeart(
            liked = starred,
            animation = burst,
            tint = com.sudhanshu.musicpaglu.ui.components.LocalDetailButtonColors.current?.ink ?: MaterialTheme.colorScheme.onSurface,
            size = 22.dp,
            contentDescription = stringResource(if (starred) R.string.unsubscribe else R.string.subscribe),
            filledIcon = Icons.Rounded.Star,
            outlineIcon = Icons.Rounded.StarBorder,
            flash = FavoriteYellow,
            flashBright = FavoriteYellowBright,
        )
    }
}

/** How much of the save circle's glyph shows where there is nothing to save. */
private const val SAVE_GREYED_ALPHA = 0.4f

/**
 * Whether the playlist [browseId] is the user's own, with nothing to save it
 * into: one the account made ([owned], as its page told), its liked songs, or
 * one kept on this device. Not one of YouTube's endless mixes, whose page has
 * no save button either and so reads as owned.
 */
internal fun isOwnPlaylist(browseId: String, owned: Boolean?): Boolean =
    browseId == YtMusicRepository.LIKED_MUSIC || browseId == "LM" ||
        browseId.startsWith(OfflinePlaylists.PREFIX) || browseId.startsWith("local:playlist:") ||
        (owned == true && !MixPaging.isEndlessMix(browseId))

/** The release header's buttons: Play, and the Shuffle and save circles beside it. */
private val RELEASE_PILL_HEIGHT = 50.dp
private val RELEASE_PILL_GAP = 12.dp

/** The gap between the segments of the Google theme's split button. */
private val RELEASE_SPLIT_GAP = com.sudhanshu.musicpaglu.ui.components.SPLIT_GAP

/** The release buttons' inner corners, where they meet as one split button. */
private val RELEASE_INNER_CORNER = 8.dp

/** How long a release's credit line holds its place for a credit still to come, and the width of the bar standing in. */
private const val CREDIT_WAIT_MS = 3_000L
private val CREDIT_SKELETON_WIDTH = 140.dp
private val CREDIT_LINE_FALLBACK = 24.dp

/**
 * The credit line on a release: the one the page was listed with, or, on an
 * album listed without one, the artist most of its tracks name (a feature
 * on a track or two does not count). Blank when neither says. Pure, for the
 * tests.
 */
internal fun releaseCredit(listed: String, isAlbum: Boolean, trackArtists: List<String>): String {
    if (listed.isNotBlank() || !isAlbum) return listed
    return trackArtists
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .groupingBy { it }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key
        .orEmpty()
}

/**
 * The credit line's height for its skeleton bar: the type's line height where
 * it is set in sp, else [CREDIT_LINE_FALLBACK]. A line height in em (as some
 * fonts set it) cannot be turned into dp on its own: converted anyway, it
 * threw, and the album page crashed as it opened.
 */
internal fun creditLineHeight(lineHeight: androidx.compose.ui.unit.TextUnit, density: androidx.compose.ui.unit.Density): androidx.compose.ui.unit.Dp =
    if (lineHeight.isSp) with(density) { lineHeight.toDp() } else CREDIT_LINE_FALLBACK

/** How long what arrives late on a page (the About text) takes to move the rows under it. */
private const val DETAIL_LATE_MOVE_MS = 340
private const val DETAIL_ROW_FADE_MS = 220
private const val DETAIL_ROWS_SETTLE_MS = 400L

/** How much of the row's width Play takes, in its middle. */
private const val RELEASE_PLAY_SHARE = 0.42f

/** How much narrower Play is on a tablet: to 60% of the phone's share. */
private const val TABLET_PLAY_FACTOR = 0.6f

/** A device this wide at its narrowest is a tablet (or an open foldable). */
internal const val TABLET_SMALLEST_WIDTH_DP = 600

/** Play's share of the controls row's width: see [ReleaseActionsRow]. Pure, for the tests. */
internal fun releasePlayShare(tablet: Boolean): Float =
    if (tablet) RELEASE_PLAY_SHARE * TABLET_PLAY_FACTOR else RELEASE_PLAY_SHARE

/** The widest the latest-release card at the top of an artist page goes on a tablet. */
private val TOP_RELEASE_MAX_WIDTH = 460.dp

/** The gap between the top bar and the controls held under it. */
private val CONTROLS_PIN_GAP = 6.dp

/** How far the page scrolls while the name travels from the header into the bar. */
private val DOCK_RANGE = 110.dp

/** The back button the docked name sits beside, and the room either side of the name. */
private val DOCK_BACK_WIDTH = 44.dp
private val DOCK_TITLE_GAP = 12.dp

/** Of the name's way into the bar, how much the header's copy takes to hand over to the bar's. */
private const val DOCK_HANDOVER = 0.25f

/** Of the name's way into the bar, how much the credit and meta line take to fade. */
private const val DOCK_DETAILS_FADE = 0.6f

/** How long Play and Shuffle take to fold away, or back. */
private const val PLAY_ROW_FOLD_MS = 280


/**
 * The release Play pill's fill: 15 points more see-through than the artist
 * page's [PLAY_FILL_ALPHA].
 */
private const val RELEASE_PLAY_FILL_ALPHA = 0.70f

/** The glass the header's buttons are made of, in any [shape]. */
@Composable
private fun Modifier.headerGlass(shape: androidx.compose.foundation.shape.CornerBasedShape): Modifier {
    // The Solid style: one solid darker tone of the page's accent, no gradient.
    com.sudhanshu.musicpaglu.ui.components.LocalDetailButtonColors.current?.let { return this.background(it.fill, shape) }
    val glass = LocalDetailGlass.current
    return if (glass != null) {
        // The real thing, as on the bars: the page under the button, blurred
        // and bent at the rim.
        this.liquidGlass(shape, backdrop = glass, exportedBackdrop = null, pageButton = true, extra = true)
    } else {
        this.lightweightLiquidGlass(
            shape = shape,
            fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
        )
    }
}

/** A capsule of header glass with an icon and a label: Shuffle, Search. */
@Composable
private fun GlassPill(
    /** Null for a pill that is its [label] alone. */
    icon: ImageVector?,
    /** Null for an icon-only pill, which then needs a [contentDescription]. */
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    haptic: Haptic = Haptic.Tap,
    enabled: Boolean = true,
    /** Smaller icon and text, for a word that has to fit beside the Search circle. */
    compact: Boolean = false,
    /** Its outline: a circle alone, a segment of the row's split button beside the others. */
    shape: androidx.compose.foundation.shape.CornerBasedShape = CircleShape,
) {
    val haptics = rememberHaptics()
    val dent = rememberPressDent()
    Row(
        modifier = modifier
            .height(RELEASE_PILL_HEIGHT)
            .pressSink(dent)
            .headerGlass(shape)
            .clip(shape)
            .pressShade(dent)
            .clickable(interactionSource = dent.interactions, indication = null, enabled = enabled) {
                haptics.play(haptic)
                onClick()
            }
            .then(
                if (contentDescription != null) {
                    Modifier.semantics(mergeDescendants = true) { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = if (compact) 10.dp else 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = com.sudhanshu.musicpaglu.ui.components.LocalDetailButtonColors.current?.ink ?: MaterialTheme.colorScheme.onSurface
        val iconSize = when {
            label == null -> 22.dp
            compact -> 16.dp
            else -> 18.dp
        }
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
        }
        if (label != null) {
            if (icon != null) Spacer(Modifier.width(if (compact) 6.dp else 8.dp))
            Text(
                text = label,
                style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val SEARCH_OPEN_MS = 220

private fun List<Song>.sortedForDetail(sort: SongSort): List<Song> = when (sort) {
    SongSort.DEFAULT -> this
    SongSort.TITLE_ASC -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    SongSort.TITLE_DESC -> sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title })
    // A catalogue row carries no added date, so its place in the running
    // order stands in for one: a playlist is appended to as songs are added,
    // and reversed that puts the most recent addition on top. Rows that do
    // carry a MediaStore timestamp — device tracks, downloads — are dated
    // properly, with the position order left to break the ties.
    SongSort.DATE_ADDED_ASC -> withIndex()
        .sortedWith(
            compareBy<IndexedValue<Song>> { (_, song) ->
                song.localDateAddedSeconds ?: Long.MAX_VALUE
            }.thenBy { (position, _) -> position },
        )
        .map { it.value }
    SongSort.DATE_ADDED_DESC -> withIndex()
        .sortedWith(
            compareByDescending<IndexedValue<Song>> { (_, song) ->
                song.localDateAddedSeconds ?: Long.MIN_VALUE
            }.thenByDescending { (position, _) -> position },
        )
        .map { it.value }
}

/**
 * The rows a typed query leaves standing, each still carrying its place in the
 * full list — see the track numbers on an album, which are the release's own
 * and not positions in whatever the filter left.
 */
internal fun List<Song>.matching(query: String): List<IndexedValue<Song>> {
    val all = withIndex().toList()
    if (query.isBlank()) return all
    return all.filter { (_, song) ->
        song.title.contains(query, ignoreCase = true) ||
            song.artist.contains(query, ignoreCase = true) ||
            song.albumName?.contains(query, ignoreCase = true) == true
    }
}

/**
 * An artist: their name across the foot of the photo [PageBackground] is
 * drawing behind this. See [ReleaseHeader] for why the picture isn't here.
 */
@Composable
private fun ArtistHeader(
    page: DetailPage,
    palette: ArtworkPalette,
    artHeight: Dp,
    appleArt: AppleArtistArt?,
    /** Drawn in place of the name when Apple has no title logo. */
    signature: ArtistSignature? = null,
    /** How far the name (or logo) starts above the foot of this header, in px. */
    onNamePlaced: (Int) -> Unit = {},
    /**
     * The logo another copy of this header has already drawn. A copy composed
     * fresh — the held one, or the list's own scrolled back into view — starts
     * with that logo in place: fading it in again showed the plain name for a
     * moment each time the header reached its stop.
     */
    shownLogoUrl: String? = null,
    onLogoShown: (String) -> Unit = {},
    /** The name on its way into the top bar; null where it stays put. */
    dock: TitleDock? = null,
) {
    val headerCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val nameLayout = remember { arrayOfNulls<TextLayoutResult>(1) }
    val nameScale = MaterialTheme.typography.displayLarge.fontSize.value /
        MaterialTheme.typography.headlineMedium.fontSize.value
    fun reportName(name: LayoutCoordinates) {
        val header = headerCoords[0]?.takeIf { it.isAttached } ?: return
        onNamePlaced((header.size.height - header.localPositionOf(name, Offset.Zero).y.roundToInt()).coerceAtLeast(0))
    }
    Box(Modifier.fillMaxWidth().onPlaced { headerCoords[0] = it }) {
        Spacer(Modifier.fillMaxWidth().height(artHeight + HEADER_DROP - ARTIST_HEADER_LIFT))
        val logoUrl = appleArt?.logoUrl
        // Secondary provider: drawn only when Apple has no title logo.
        val isSignature = logoUrl == null && signature != null
        val imageUrl = logoUrl ?: signature?.imageUrl
        // Signature vectors are dark ink on transparency, so they are tinted
        // to the page's text colour. Scans (jpeg/png) go through the ink
        // transformation instead: tinting an opaque scan would flatten it.
        val isSignatureSvg = isSignature && signature?.format == "svg"
        val isSignatureScan = isSignature && !isSignatureSvg
        // Whether the logo has actually been drawn. Until it has — a first fetch
        // of an Apple logo is a few hundred KB the CDN may still be resizing — the
        // name stands in for it, so the header is never left with nothing in it.
        var logoShown by remember(imageUrl) { mutableStateOf(imageUrl != null && imageUrl == shownLogoUrl) }
        // The logo fades in over the name rather than replacing it outright.
        val logoIn by animateFloatAsState(
            targetValue = if (logoShown) 1f else 0f,
            animationSpec = tween(ART_CROSSFADE_MS, easing = FastOutSlowInEasing),
            label = "logoIn",
        )
        if (imageUrl != null) {
            val context = LocalPlatformContext.current
            var attempt by remember(imageUrl) { mutableIntStateOf(0) }
            var failed by remember(imageUrl) { mutableStateOf(false) }
            val aspect = (if (logoUrl != null) appleArt?.logoAspect else signature?.aspect)
                ?.coerceIn(0.4f, 6f) ?: 1f
            // Remembered, and at the size the URL already names: nothing about the
            // load waits on layout to decide how big to decode, and a recomposition
            // can't hand Coil a new request that cancels the one in flight.
            // Vectors decode small and would upscale into a blur, so SVGs render large.
            val request = remember(imageUrl, attempt) {
                ImageRequest.Builder(context).data(imageUrl).apply {
                    if (isSignatureSvg) {
                        size(SVG_DECODE_WIDTH, (SVG_DECODE_WIDTH / aspect).roundToInt())
                    } else {
                        size(coil3.size.Size.ORIGINAL)
                    }
                    if (isSignatureScan) transformations(SignatureInkTransformation)
                }.build()
            }
            // A dropped fetch gets two more tries before the name is left in place.
            LaunchedEffect(failed) {
                if (failed && attempt < LOGO_RETRIES) {
                    delay(LOGO_RETRY_DELAY_MS)
                    failed = false
                    attempt++
                }
            }
            // Apple's own title logo stands in for the name, laid over its photo.
            // Capped in height as well as width: a logo set on two or three
            // lines is nearly square, and by width alone it would swallow the
            // photograph it is meant to sit on. A signature is a panoramic ink
            // strip and reads best smaller than a title logo.
            val sizeFactor = if (isSignature) SIGNATURE_SCALE else 1f
            val maxLogoHeight = artHeight * ARTIST_LOGO_MAX_HEIGHT * sizeFactor
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onGloballyPositioned { if (logoShown) reportName(it) }
                    .dockingName(dock?.takeIf { logoShown }, headerCoords, null, startScale = 1f) { logoIn },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AsyncImage(
                    model = request,
                    contentDescription = page.title,
                    contentScale = ContentScale.Fit,
                    colorFilter = if (isSignatureSvg) ColorFilter.tint(palette.onBackground) else null,
                    onState = { state ->
                        when (state) {
                            is AsyncImagePainter.State.Success -> {
                                logoShown = true
                                onLogoShown(imageUrl)
                            }
                            is AsyncImagePainter.State.Error -> failed = true
                            else -> Unit
                        }
                    },
                    modifier = Modifier
                        .padding(top = 14.dp, bottom = if (isSignature) 6.dp else 20.dp)
                        // Sized from the incoming width in layout rather than through a
                        // BoxWithConstraints, which would subcompose the image.
                        .layout { measurable, constraints ->
                            val widest = constraints.maxWidth * ARTIST_LOGO_WIDTH * sizeFactor
                            val height = minOf(widest / aspect, maxLogoHeight.toPx()).roundToInt()
                            val width = (height * aspect).roundToInt()
                            val placeable = measurable.measure(Constraints.fixed(width, height))
                            layout(width, height) { placeable.place(0, 0) }
                        },
                )
                if (isSignature) {
                    SignedByCaption(
                        name = page.title,
                        palette = palette,
                        modifier = Modifier.padding(horizontal = HEADER_GUTTER).padding(bottom = 20.dp),
                    )
                }
            }
        }
        // The AI badge after the name, when this artist is marked or listed as AI: a glyph inside
        // the same text, so the name still docks and measures as one line of text.
        val aiFlags = com.sudhanshu.musicpaglu.ui.components.rememberAiFlags()
        val aiArtist = remember(page.browseId, aiFlags) {
            com.sudhanshu.musicpaglu.data.aimusic.AiMusicFilter.isFlaggedChannel(page.browseId)
        }
        val badgeFont = MaterialTheme.typography.displayLarge.fontSize * 0.45f
        val badgeInk = palette.onBackground
        val nameText = remember(page.title, aiArtist) {
            if (aiArtist) buildAnnotatedString {
                append(page.title)
                append("  ")
                appendInlineContent("ai", "AI")
            } else AnnotatedString(page.title)
        }
        val nameInline = remember(aiArtist, badgeFont, badgeInk) {
            if (!aiArtist) emptyMap() else mapOf(
                "ai" to InlineTextContent(
                    Placeholder(
                        width = badgeFont * 1.35f,
                        height = badgeFont * 0.9f,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                    ),
                ) { com.sudhanshu.musicpaglu.ui.components.AiBadge(badgeInk, badgeFont) },
            )
        }
        if (logoIn < 1f) Text(
            text = nameText,
            inlineContent = nameInline,
            style = MaterialTheme.typography.displayLarge,
            color = palette.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { nameLayout[0] = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onGloballyPositioned { if (!logoShown) reportName(it) }
                // Bottom is half the top inset — the stats pills (or, absent
                // those, the action row) sit closer under the name than the
                // name sits under the artwork.
                .padding(start = HEADER_GUTTER, end = HEADER_GUTTER, top = 14.dp, bottom = 7.dp)
                .dockingName(dock?.takeIf { !logoShown }, headerCoords, nameLayout, startScale = nameScale) { 1f - logoIn },
        )
    }
}

/**
 * The artist's counts under Play: "1.2M subscribers" (YouTube Music's, always)
 * and "11.7M monthly listeners" (the Play Counts source's, none with it Off).
 * A badge is up from the first frame with a squiggle for its number, and stays:
 * its number fades in, or "Failed to fetch." does, a tap on which looks again.
 * Wraps to a second line where both don't fit.
 */
@Composable
private fun ArtistStatBadges(
    subscribers: ArtistStat,
    monthlyListeners: ArtistStat,
    palette: ArtworkPalette,
    modifier: Modifier = Modifier,
) {
    val shown = subscribers.state != StatBadgeState.GONE || monthlyListeners.state != StatBadgeState.GONE
    Box(
        modifier
            .fillMaxWidth()
            // Closer under Play than the controls' own room below them.
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val pull = STAT_ROW_PULL.roundToPx().coerceAtMost(placeable.height)
                layout(placeable.width, placeable.height - pull) { placeable.place(0, -pull) }
            }
            .animateContentSize(tween(DETAIL_LATE_MOVE_MS, easing = FastOutSlowInEasing)),
    ) {
        if (shown) {
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = ARTIST_CONTENT_GUTTER, end = ARTIST_CONTENT_GUTTER, bottom = 14.dp)
                    .heightIn(min = STAT_BADGE_HEIGHT),
                // Centred under Play, as the controls are.
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatBadgeSlot(subscribers, R.string.subscribers, Icons.Rounded.Person, palette)
                StatBadgeSlot(monthlyListeners, R.string.monthly_listeners, Icons.Rounded.GraphicEq, palette)
            }
        }
    }
}

/**
 * One count's badge: up from the page's first frame with its words and a
 * squiggle for the number while that is looked for; the number fades in over
 * the squiggle when it comes, or the words give way to "Failed to fetch.",
 * and the pill eases to its width. A tap on a failed badge looks again.
 */
@Composable
private fun StatBadgeSlot(
    stat: ArtistStat,
    @androidx.annotation.StringRes words: Int,
    icon: ImageVector,
    palette: ArtworkPalette,
) {
    // The number last shown, for the pill to keep while it goes.
    val shown = remember { arrayOf<String?>(null) }
    if (stat.value != null) shown[0] = stat.value
    androidx.compose.animation.AnimatedVisibility(
        visible = stat.state != StatBadgeState.GONE,
        enter = fadeIn(tween(HEADER_FADE_MS)),
        exit = fadeOut(tween(HEADER_FADE_MS / 2)),
    ) {
        StatBadge(
            words = words,
            number = if (stat.state == StatBadgeState.NUMBER) shown[0] else null,
            failed = stat.state == StatBadgeState.FAILED,
            onRetry = stat.retry,
            icon = icon,
            palette = palette,
        )
    }
}

/**
 * A count's badge in the page's own style: the Google theme's in the page's
 * second accent, filled, with ink that reads on it; elsewhere the page's
 * light glass pill. [words] is the count's string ("%1$s monthly listeners"),
 * drawn around the [number], or around a squiggle while that is null; the
 * pill eases to the width of what it holds.
 */
@Composable
private fun StatBadge(
    @androidx.annotation.StringRes words: Int,
    number: String?,
    failed: Boolean,
    onRetry: () -> Unit,
    icon: ImageVector,
    palette: ArtworkPalette,
) {
    val google = com.sudhanshu.musicpaglu.ui.components.googleTheme()
    val fill = if (google) {
        remember(palette.accent) { com.sudhanshu.musicpaglu.ui.player.squiggleSecondary(palette.accent, emptyList()) }
    } else {
        null
    }
    val ink = if (fill != null) {
        remember(fill) { com.sudhanshu.musicpaglu.ui.player.tonalInk(fill) }
    } else {
        palette.onBackgroundVariant
    }
    // The words either side of the number, whichever side the language puts it.
    val template = stringResource(words, STAT_NUMBER_MARK)
    val before = template.substringBefore(STAT_NUMBER_MARK)
    val after = template.substringAfter(STAT_NUMBER_MARK, "")
    val style = MaterialTheme.typography.labelMedium
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .then(
                if (fill != null) {
                    Modifier.clip(CircleShape).background(fill)
                } else {
                    Modifier.lightweightLiquidGlass(
                        shape = CircleShape,
                        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    )
                },
            )
            // A failed count looks again on a tap; taps while it looks do nothing.
            .then(
                if (failed) {
                    Modifier.clickable(
                        onClickLabel = stringResource(R.string.retry),
                        role = androidx.compose.ui.semantics.Role.Button,
                        onClick = onRetry,
                    )
                } else {
                    Modifier
                },
            )
            .animateContentSize(tween(DETAIL_LATE_MOVE_MS, easing = FastOutSlowInEasing))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        // The count's words, or in their place "Failed to fetch.": one fades
        // into the other while the pill eases to the new width.
        androidx.compose.animation.AnimatedContent(
            targetState = failed,
            transitionSpec = { fadeIn(tween(HEADER_FADE_MS)) togetherWith fadeOut(tween(HEADER_FADE_MS / 2)) },
            contentAlignment = Alignment.CenterStart,
            label = "statBadgeFailed",
        ) { isFailed ->
            if (isFailed) {
                Text(text = stringResource(R.string.stat_failed_to_fetch), style = style, color = ink, maxLines = 1)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (before.isNotEmpty()) Text(text = before, style = style, color = ink, maxLines = 1)
                    androidx.compose.animation.AnimatedContent(
                        targetState = number,
                        transitionSpec = { fadeIn(tween(HEADER_FADE_MS)) togetherWith fadeOut(tween(HEADER_FADE_MS / 2)) },
                        contentAlignment = Alignment.Center,
                        label = "statBadgeNumber",
                    ) { shownNumber ->
                        if (shownNumber == null) {
                            com.sudhanshu.musicpaglu.ui.player.CountLoadingSquiggle(ink = ink, height = 14.dp)
                        } else {
                            Text(text = shownNumber, style = style, color = ink, maxLines = 1)
                        }
                    }
                    if (after.isNotEmpty()) Text(text = after, style = style, color = ink, maxLines = 1)
                }
            }
        }
    }
}

/** Where the number goes in a count's string, for the words to be laid either side of it. */
private const val STAT_NUMBER_MARK = "\u0001"

/** The room a row of count badges takes, kept while a count is on its way. */
private val STAT_BADGE_HEIGHT = 26.dp

/** How much of the controls' room below them the count badges sit in. */
private val STAT_ROW_PULL = 10.dp

/**
 * Everything on a detail page that is colour rather than words: the artwork,
 * with its foot dissolved into the solid [ArtworkPalette.wash] the page is
 * painted in.
 *
 * A layer of its own so the list can be scrolled over it rather than carry it.
 * It follows the scroll instead of being scrolled: the list owns the gesture
 * and reserves the room, and the picture is offset to follow whatever the list
 * did with item zero. Read in a placement block, so a scroll moves it without
 * recomposing anything.
 *
 * The join used to be hidden by a live blur laid across it, re-run on every
 * frame of every scroll. A blurred copy of the sleeve does the same job here
 * drawn once: nothing about it changes as the page moves, so it is rasterised
 * on the first frame and only composited after that.
 */
@Composable
private fun PageBackground(
    page: DetailPage,
    palette: ArtworkPalette,
    canvas: CanvasArtwork?,
    artHeight: Dp,
    listState: LazyListState,
    /**
     * How much further down the page the picture runs before any scroll,
     * zoomed in to fill it (see [zoomedArt]); the first of the scroll takes it
     * back to [artHeight].
     */
    zoomRoom: Dp = 0.dp,
    heroUrl: String? = null,
    /**
     * The dial tile's picture, when the page grew out of one: drawn under the
     * banner (it is already in memory) so the banner is never blank while the
     * full-size art loads.
     */
    placeholderUrl: String? = null,
    /** The picture the card it grew out of was showing: used ahead of [placeholderUrl], with nothing to load. */
    placeholderArt: Painter? = null,
    /**
     * How far the page scrolls before its header holds, or null where it never
     * does. Up to there the picture barely rises and slowly fades as the title
     * climbs over it; from there it stays put. With no stop it follows the list.
     */
    stopScroll: () -> Float? = { null },
    /**
     * The covers of a generated playlist image (see [rememberGeneratedCollage]),
     * drawn in place of the page's own artwork; null shows the artwork.
     */
    collage: List<String>? = null,
    /** Told how bright the top of the moving clip is and how much of it shows; see [BannerClipTone]. */
    clipTone: BannerClipTone? = null,
    modifier: Modifier = Modifier,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    // Kept under a clip too: the clip covers it once faded in, and dropping it
    // the moment a clip turned up cut the foot of the banner from soft to sharp.
    val softenFoot = !reduceDynamicBlur &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    // Asked for at the size the picture is drawn, once that is known: a
    // tablet's page, zoomed in, draws it two or three times wider than a
    // phone's, and the 720-pixel copy came out soft and blocky there while
    // the player beside it was sharp. See [headerArtPxFor].
    var shownPx by remember { mutableIntStateOf(0) }
    val baseArt = if (shownPx == 0) null else page.thumbnailUrl.artworkAt(headerArtPxFor(shownPx))
    // An artist's Apple photo turns up after the page has opened. It fades in
    // over the picture already up rather than cutting to it.
    val heroArt = heroUrl?.takeIf { it != baseArt }
    var heroLoaded by remember(heroArt) { mutableStateOf(false) }
    var baseLoaded by remember(baseArt) { mutableStateOf(false) }
    val baseIn by animateFloatAsState(
        targetValue = if (baseLoaded) 1f else 0f,
        animationSpec = tween(BASE_FADE_MS, easing = FastOutSlowInEasing),
        label = "baseIn",
    )
    // The moving clip, slower and only once it has a frame up, so the banner
    // eases from still to moving instead of jumping to it.
    var clipRendered by remember(canvas) { mutableStateOf(false) }
    val clipIn = remember(canvas) { Animatable(0f) }
    // While a clip is on its way the photo waits for it: the banner goes
    // straight from the picture it opened with to the moving one, rather than
    // to the photo and then again to the clip. Once the clip is in (or has
    // taken too long to start) the photo comes up under it, ready for when the
    // clip is gone.
    var clipSettled by remember(canvas) { mutableStateOf(canvas == null) }
    LaunchedEffect(canvas) {
        if (canvas == null) return@LaunchedEffect
        val started = withTimeoutOrNull(CLIP_WAIT_MS) { snapshotFlow { clipRendered }.first { it } }
        if (started == null) {
            clipSettled = true
            return@LaunchedEffect
        }
        delay(CLIP_FADE_DELAY_MS)
        clipIn.animateTo(1f, tween(CLIP_FADE_MS, easing = FastOutSlowInEasing))
        clipSettled = true
    }
    // How much of the clip is over the picture, for the top controls' tone.
    LaunchedEffect(canvas, clipTone) {
        if (clipTone == null) return@LaunchedEffect
        clipTone.luminance = null
        clipTone.showing = 0f
        if (canvas == null) return@LaunchedEffect
        snapshotFlow { if (clipRendered) clipIn.value else 0f }.collect { clipTone.showing = it }
    }
    val heroIn by animateFloatAsState(
        targetValue = if (heroLoaded && clipSettled) 1f else 0f,
        animationSpec = tween(ART_CROSSFADE_MS, easing = FastOutSlowInEasing),
        label = "heroIn",
    )

    // A release's zoomed picture keeps its detail further down, and meets
    // the page colour about where its title sits; an artist's photo fades
    // where it always has.
    val zoomed = zoomRoom > 0.dp
    val softMask = if (zoomed) ZOOMED_SOFT_FOOT_MASK else SOFT_FOOT_MASK
    // The page colour is part of what is recorded for the glass, not only
    // painted under it: below the picture the recording was otherwise empty,
    // and glass over nothing drew flat.
    Box(
        modifier.clipToBounds().then(
            if (collage == null) {
                Modifier.background(palette.wash)
            } else {
                // Under a collage: the accent's wash, darkening by 15% from
                // the foot of the picture to the foot of the page.
                Modifier.drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            0f to palette.wash,
                            1f to palette.wash.darkened(COLLAGE_PAGE_DARKEN),
                            startY = artHeight.toPx(),
                            endY = size.height,
                        ),
                    )
                }
            },
        ),
    ) {
        // Closing onto its tile, the picture goes back to how the tile shows
        // it, whole and square at the page's width, as the page shrinks: left
        // zoomed in (see [zoomedArt]), it came down onto the tile larger than
        // the tile's own picture, and changed to that only as it landed.
        val launchClose = com.sudhanshu.musicpaglu.ui.screens.LocalLaunchClose.current
        Box(
            Modifier
                // The picture's place as the page first lays it out (zoomed
                // room included): a square cropped to it is as large as its
                // longer side. Taken once, so the page's pull and its close
                // never ask for another copy.
                .onSizeChanged { if (shownPx == 0 && it.width > 0) shownPx = maxOf(it.width, it.height) }
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val full = (artHeight + zoomRoom).roundToPx()
                    val placed = launchClose.placed
                    // The square the tile lands on: the page's width, or on a
                    // page wider than tall its height, centred (see [landingOf]).
                    val square = if (constraints.hasBoundedHeight) minOf(constraints.maxWidth, constraints.maxHeight) else constraints.maxWidth
                    val height = closingArtHeight(full, square, placed)
                    val width = closingArtHeight(constraints.maxWidth, square, placed)
                    val placeable = measurable.measure(Constraints.fixed(width, height))
                    layout(constraints.maxWidth, placeable.height) {
                        placeable.place((constraints.maxWidth - width) / 2, 0)
                    }
                }
                .offset {
                    IntOffset(0, listState.artTop(artHeight.toPx(), stopScroll(), zoomRoom.toPx()).roundToInt())
                }
                .graphicsLayer { alpha = listState.artAlpha(stopScroll(), zoomRoom.toPx()) },
        ) {
        Box(
            Modifier
                .zoomedArt(artHeight, zoomRoom, placed = { launchClose.placed }) { roomPx -> listState.artGrow(roomPx) }
                // The blurred foot is an offscreen layer, and while the page is
                // scaled open its bounds round outward: a row of it past the
                // scrim showed as a thin bright line along the artwork's edge.
                .clipToBounds(),
        ) {
            val placeheld = placeholderArt != null || placeholderUrl != null
            if (placeholderArt != null) {
                HeaderArt(
                    art = null,
                    painter = placeholderArt,
                    softenFoot = softenFoot,
                    softMask = softMask,
                    modifier = Modifier.matchParentSize().background(palette.elevated),
                )
            } else if (placeholderUrl != null) {
                // The tile's own request, so it is the tile's memory-cache entry.
                val context = LocalPlatformContext.current
                HeaderArt(
                    art = remember(placeholderUrl, context) { speedDialArtRequest(context, placeholderUrl) },
                    softenFoot = softenFoot,
                    softMask = softMask,
                    modifier = Modifier.matchParentSize().background(palette.elevated),
                )
            }
            // The page's own artwork gives way to a generated collage, if
            // the playlist gets one, once the check for that has answered.
            // A collage fronted by the playlist's own picture takes over in
            // one go instead: that picture starts out exactly over this one
            // and shrinks into its place, so there is nothing to fade between.
            val ownFront = collageFrontIsOwn(collage)
            var collageEntered by remember(collage) { mutableStateOf(false) }
            val artOut by animateFloatAsState(
                targetValue = if (collage != null && (!ownFront || collageEntered)) 0f else 1f,
                animationSpec = if (ownFront) snap<Float>() else tween<Float>(ART_CROSSFADE_MS, easing = FastOutSlowInEasing),
                label = "artOut",
            )
            if (artOut > 0f) {
                HeaderArt(
                    art = baseArt,
                    softenFoot = softenFoot,
                    softMask = softMask,
                    onLoaded = { baseLoaded = true },
                    modifier = Modifier.matchParentSize().then(
                        if (!placeheld) {
                            Modifier.background(palette.elevated)
                        } else {
                            // Over the tile's picture it eases in, in case the
                            // page's own art is a different shot from the tile's.
                            Modifier.graphicsLayer { alpha = baseIn }
                        },
                    ).graphicsLayer { alpha = artOut },
                )
            }
            if (collage != null) {
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = 1f - artOut }
                        .background(
                            Brush.verticalGradient(
                                0f to palette.accent.copy(alpha = 0.45f),
                                0.55f to palette.elevated,
                                1f to palette.wash,
                            ),
                        ),
                ) {
                    PlaylistCollageArt(
                        covers = collage,
                        modifier = Modifier.matchParentSize(),
                        ownFront = ownFront,
                        onEntrance = { collageEntered = true },
                    )
                }
            }
            if (heroArt != null) {
                HeaderArt(
                    art = heroArt,
                    softenFoot = softenFoot,
                    softMask = softMask,
                    onLoaded = { heroLoaded = true },
                    modifier = Modifier.matchParentSize().graphicsLayer { alpha = heroIn },
                )
            }

            // Above the still art but below the scrim, so the scrim that
            // settles the header into the page still sits over it. Running
            // whatever the transport does: there is none here to follow. It
            // holds its frame while Now Playing covers the page (see
            // [LocalArtworkMotion]), when nobody can see it move.
            val headerMotion = com.sudhanshu.musicpaglu.ui.screens.LocalArtworkMotion.current
            canvas?.let { clip ->
                // A downloaded album's clip is its saved one, the tall cut the
                // player runs under the whole screen. Drawn in until the square
                // in the middle of it fills the banner, it is the picture the
                // square cut gives here: see [savedClipZoom].
                val savedClip = remember(clip.url) { CanvasDownloads.isSavedClip(clip.url) }
                var clipAspect by remember(clip.url) { mutableFloatStateOf(0f) }
                CanvasArtworkPlayer(
                    canvas = clip,
                    isPlaying = true,
                    pausedForTransition = !headerMotion,
                    onAspectRatioChanged = { clipAspect = it },
                    presentationAlpha = { clipIn.value },
                    onRenderedChanged = { clipRendered = it },
                    // Read again as it plays, so the controls over it follow it.
                    onFrameCaptured = { frame -> clipTone?.luminance = frame.topBandLuminance(CLIP_TOP_BAND) },
                    refreshFrameEveryMs = if (clipTone != null) CLIP_TONE_REFRESH_MS else null,
                    modifier = Modifier.matchParentSize().graphicsLayer {
                        val zoom = if (savedClip) savedClipZoom(size.width, size.height, clipAspect) else 1f
                        scaleX = zoom
                        scaleY = zoom
                    },
                )
            }

            // Ends on the page colour at full strength, so there is no edge
            // left where the artwork stops. Eased rather than run straight: a
            // gradient that changes slope at a stop shows a line at that stop,
            // however close the colours either side of it are.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        if (zoomed) {
                            Brush.verticalGradient(
                                0.62f to Color.Transparent,
                                0.70f to palette.wash.copy(alpha = 0.12f),
                                0.78f to palette.wash.copy(alpha = 0.40f),
                                0.84f to palette.wash.copy(alpha = 0.66f),
                                0.90f to palette.wash.copy(alpha = 0.87f),
                                0.95f to palette.wash.copy(alpha = 0.97f),
                                1.00f to palette.wash,
                            )
                        } else {
                            Brush.verticalGradient(
                                0.45f to Color.Transparent,
                                0.65f to palette.wash.copy(alpha = 0.30f),
                                0.82f to palette.wash.copy(alpha = 0.72f),
                                0.94f to palette.wash.copy(alpha = 0.95f),
                                1.00f to palette.wash,
                            )
                        },
                    ),
            )
        }
        }

        // The artwork's last rows can still show a bright hairline where the
        // box ends — the blurred foot's layer and a fractional box height
        // don't land on the same pixel. The scrim has already reached the
        // page colour there, so a strip of it straddling the edge hides the
        // seam without changing anything that's visible around it.
        Box(
            Modifier
                .fillMaxWidth()
                .height(HEADER_SEAM_COVER)
                .offset {
                    val top = listState.artTop(artHeight.toPx(), stopScroll(), zoomRoom.toPx())
                    val edge = top + artHeight.toPx() + listState.artGrow(zoomRoom.toPx()) - HEADER_SEAM_COVER.toPx() / 2f
                    IntOffset(0, edge.roundToInt())
                }
                .background(palette.wash),
        )
    }
}

/**
 * What a banner's moving clip is showing at its top, for [TopChromeTone]: how
 * bright the latest frame read off it is there, and how far the clip has
 * faded in over the still picture.
 */
@Stable
private class BannerClipTone {
    var luminance by mutableStateOf<Float?>(null)
    var showing by mutableFloatStateOf(0f)
}

/** How much darker the foot of a collage page is than its top. */
private const val COLLAGE_PAGE_DARKEN = 0.15f

private fun Color.darkened(by: Float): Color =
    Color(red * (1f - by), green * (1f - by), blue * (1f - by), alpha)

/**
 * The page's colours re-based on its accent, for a generated collage: the
 * wash is the accent laid over the theme's own ground, so the accent's text
 * and the Play pill still read on it.
 */
internal fun ArtworkPalette.collageWashed(): ArtworkPalette {
    // By the text the palette was built for, not by how bright the wash is:
    // a light theme's red or blue wash measures under half luminance, and was
    // taken for a dark page, which put the theme's black text on near-black red.
    val dark = collagePageIsDark(onBackground)
    val ground = if (dark) Color.Black else Color.White
    val share = if (dark) 0.42f else 0.30f
    val newWash = androidx.compose.ui.graphics.lerp(ground, accent, share)
    return copy(
        background = androidx.compose.ui.graphics.lerp(ground, accent, share * 0.8f),
        wash = newWash,
        elevated = androidx.compose.ui.graphics.lerp(newWash, accent, 0.2f),
    )
}

/** This palette [amount] of the way to its [collageWashed] one: the accent and the text never move. */
internal fun ArtworkPalette.collageWashed(amount: Float): ArtworkPalette {
    if (amount <= 0f) return this
    val washed = collageWashed()
    if (amount >= 1f) return washed
    return copy(
        background = androidx.compose.ui.graphics.lerp(background, washed.background, amount),
        wash = androidx.compose.ui.graphics.lerp(wash, washed.wash, amount),
        elevated = androidx.compose.ui.graphics.lerp(elevated, washed.elevated, amount),
    )
}

/** Whether a palette whose body text is [onBackground] is a dark page's: light text means a dark page. */
internal fun collagePageIsDark(onBackground: Color): Boolean = onBackground.luminance() > 0.5f

/** How tall the page-colour strip laid over the artwork's bottom edge is. */
private val HEADER_SEAM_COVER = 4.dp

/**
 * Where the top of the artwork currently is.
 *
 * The list is the one being scrolled; the background only has to agree with it.
 * While the header is item zero and on screen, how far it has been scrolled off
 * the top is exactly the offset the picture behind it needs. Once it isn't,
 * there is nothing to agree with, and the picture parks two artwork-heights up
 * — far enough that no part of it comes back down.
 */
private fun LazyListState.headerTop(artHeightPx: Float): Float =
    if (firstVisibleItemIndex == 0) -firstVisibleItemScrollOffset.toFloat() else -artHeightPx * 2f

/**
 * Where the top of the picture sits. On a page whose header holds ([stop] is
 * how far it scrolls first) the picture rises a fraction of the scroll and
 * stops with the header; past the header item it stays at that stop.
 * Elsewhere it follows the list, as [headerTop].
 */
private fun LazyListState.artTop(artHeightPx: Float, stop: Float?, zoomRoomPx: Float = 0f): Float {
    // The first [zoomRoomPx] of the scroll takes the picture's zoom back out
    // (see [artGrow]); it rises only from there on.
    if (stop == null) return minOf(headerTop(artHeightPx) + zoomRoomPx, 0f)
    val scrolled = if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat() else stop
    return -(minOf(scrolled, stop) - zoomRoomPx).coerceAtLeast(0f) * HEADER_ART_PARALLAX
}

/**
 * How much taller than its own height the header picture is drawn, in px: all
 * of [zoomRoomPx] before any scroll, and less by each pixel scrolled, so the
 * picture's foot goes up with the title under it while its top stays put.
 */
private fun LazyListState.artGrow(zoomRoomPx: Float): Float {
    if (zoomRoomPx <= 0f || firstVisibleItemIndex != 0) return 0f
    return (zoomRoomPx - firstVisibleItemScrollOffset).coerceAtLeast(0f)
}

/**
 * The header picture, zoomed: laid out [zoomRoom] taller than [artHeight] and
 * as much wider in proportion (the same shape, the sides off the page), and
 * scaled about the middle of its top edge so that it is drawn [grow] px
 * taller than [artHeight] ([grow] is given [zoomRoom] in px). At no growth it is the picture at the page's own
 * width. A scale of its layer alone: nothing in it is laid out or drawn again
 * as the page scrolls.
 */
private fun Modifier.zoomedArt(
    artHeight: Dp,
    zoomRoom: Dp,
    /** See [LaunchClose.placed]: below 1, the zoom is let go of on the way back to the tile. */
    placed: () -> Float = { 1f },
    grow: (roomPx: Float) -> Float,
): Modifier =
    layout { measurable, constraints ->
        val zoom = closingArtZoom((artHeight + zoomRoom) / artHeight, placed())
        val wide = (constraints.maxWidth * zoom).roundToInt()
        val placeable = measurable.measure(Constraints.fixed(wide, constraints.maxHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place((constraints.maxWidth - wide) / 2, 0)
        }
    }.graphicsLayer {
        val art = artHeight.toPx()
        val room = zoomRoom.toPx()
        val scale = (art + grow(room)) / (art + room)
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin(0.5f, 0f)
    }

/**
 * The banner's height on a page closing onto its tile: [full] on the page,
 * coming to [width] (square, as the tile shows the picture) as [placed] goes
 * from 1 to 0. Pure, for the tests.
 */
internal fun closingArtHeight(full: Int, width: Int, placed: Float): Int {
    val t = placed.coerceIn(0f, 1f)
    if (t >= 1f) return full
    return (width + (full - width) * t).roundToInt().coerceAtLeast(0)
}

/** The banner's zoom on a closing page: [zoom] on the page, none by the time it is back. */
internal fun closingArtZoom(zoom: Float, placed: Float): Float {
    val t = placed.coerceIn(0f, 1f)
    return 1f + (zoom - 1f) * t
}

/** How far down the page the zoomed picture may run, as a share of the page's height. */
private const val HEADER_ZOOM_REACH = 0.72f

/** How much taller than itself the zoomed picture is at most, as a share of its height. */
private const val HEADER_ZOOM_MAX = 0.25f

/**
 * How much of the picture is under the top bar: where the header holds it
 * stays there, fading as [artAlpha]; elsewhere it is there until the list has
 * carried most of it off the top.
 */
private fun LazyListState.artUnderTopBar(artHeightPx: Float, stop: Float?, zoomRoomPx: Float = 0f): Float {
    if (stop != null) return artAlpha(stop, zoomRoomPx)
    return if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset < artHeightPx * ART_UNDER_BAR) 1f else 0f
}

/** How far down the picture the list can scroll, as a share of its height, with the picture still behind the top bar. */
private const val ART_UNDER_BAR = 0.6f

/** How much of the picture shows: fading toward [HEADER_ART_HELD_ALPHA] as the header nears its stop. */
private fun LazyListState.artAlpha(stop: Float?, zoomRoomPx: Float = 0f): Float {
    if (stop == null) return 1f
    val scrolled = if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat() else stop
    // Not while the first of the scroll takes the zoom back out.
    val progress = ((scrolled - zoomRoomPx) / (stop - zoomRoomPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
    return 1f - (1f - HEADER_ART_HELD_ALPHA) * progress
}

/**
 * One picture for the header: the artwork, and (when [softenFoot]) the same
 * artwork blurred and faded in over its lower half, so the picture loses its
 * detail before it loses its colour — a merge rather than a fade to a flat
 * tint. The same request as the sharp copy, so it is a memory-cache hit and
 * lands on the same frame.
 */
@Composable
private fun HeaderArt(
    /** A URL, or a whole request. */
    art: Any?,
    softenFoot: Boolean,
    modifier: Modifier = Modifier,
    /** A picture already loaded, drawn as it is in place of [art]. */
    painter: Painter? = null,
    onLoaded: () -> Unit = {},
    /** Where the blurred copy comes in, down the picture. */
    softMask: Brush = SOFT_FOOT_MASK,
) {
    Box(modifier) {
        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            AsyncImage(
                model = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onState = { if (it is AsyncImagePainter.State.Success) onLoaded() },
                modifier = Modifier.matchParentSize(),
            )
        }
        if (softenFoot) {
            HeaderPicture(
                art = art,
                painter = painter,
                modifier = Modifier
                    .matchParentSize()
                    // Offscreen so the mask cuts the blurred result rather
                    // than each draw beneath it.
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(softMask, blendMode = BlendMode.DstIn)
                    }
                    // Rectangle keeps the edges clamped to the picture's own
                    // colour rather than fading to transparent at the foot.
                    .blur(SOFT_FOOT_BLUR, BlurredEdgeTreatment.Rectangle),
            )
        }
    }
}

/** The header's picture, loaded from [art] or, when there is one, [painter] as it is. */
@Composable
private fun HeaderPicture(art: Any?, painter: Painter?, modifier: Modifier = Modifier) {
    if (painter != null) {
        Image(painter = painter, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        AsyncImage(model = art, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    }
}

/** How long a late-arriving photo, and then a moving clip (after a beat), take to fade in over the banner. */
private const val ART_CROSSFADE_MS = 700
private const val CLIP_FADE_DELAY_MS = 350L
private const val CLIP_FADE_MS = 1100

/** How long the full-size art takes to ease in over the dial tile's picture. */
private const val BASE_FADE_MS = 300

/** How long the photo holds for a clip that hasn't shown a frame yet before it comes up anyway. */
private const val CLIP_WAIT_MS = 3000L

/** Where the blurred copy starts to show and where it has fully taken over. */
private val SOFT_FOOT_MASK = Brush.verticalGradient(
    0.35f to Color.Transparent,
    0.75f to Color.Black,
)

/** [SOFT_FOOT_MASK] for a release's zoomed picture, which fades lower. */
private val ZOOMED_SOFT_FOOT_MASK = Brush.verticalGradient(
    0.60f to Color.Transparent,
    0.90f to Color.Black,
)

/**
 * Wide enough that no shapes survive where the blurred copy is at full
 * strength — a blur that leaves them reads as a blurred photograph, and a
 * blurred photograph next to a flat colour is still two surfaces.
 */
private val SOFT_FOOT_BLUR = 48.dp

/**
 * The prominent Play control that anchors the action row. Releases and the
 * artist page both use its icon-only circle; the labeled pill is the default.
 * Both use a fixed white surface with black content so the primary action
 * survives every palette.
 */
@Composable
private fun PlayPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 32.dp,
    iconOnly: Boolean = false,
    size: Dp = 50.dp,
    iconScale: Float = 0.44f,
    containerColor: Color = Color.White,
    /** Punch the triangle out of the circle, so the page shows through it, as Apple's does. */
    cutout: Boolean = false,
    /** How much of [containerColor] is laid down. */
    fillAlpha: Float = PLAY_FILL_ALPHA,
    /** White whatever the fill: the release row's Play, on the page's accent. */
    lightContent: Boolean = false,
    /** Its outline: a circle alone, a segment of the row's split button beside the others. */
    shape: androidx.compose.foundation.shape.CornerBasedShape = CircleShape,
) {
    // The Solid style's page: Play white, its word and glyph in the accent.
    val solidButtons = com.sudhanshu.musicpaglu.ui.components.LocalDetailButtonColors.current.takeIf { lightContent }
    // Black on the light fills Apple picks, white on the rare dark one.
    val contentColor = solidButtons?.playInk
        ?: if (!lightContent && containerColor.luminance() > 0.35f) Color.Black else Color.White
    // Resume rather than a flat tap: this button starts a queue, and the rising
    // pair says so.
    val haptics = rememberHaptics()
    val dent = rememberPressDent()
    val glass = LocalDetailGlass.current
    // Slightly see-through, so the page shows faintly through it as it does
    // through the glass circles beside it; on glass, over that glass.
    val fill = solidButtons?.playFill ?: containerColor.copy(alpha = containerColor.alpha * fillAlpha)
    // Glass under the fill where real glass is on, else the sheen and rim
    // that stand in for it.
    val surface = if (glass != null) {
        Modifier.liquidGlass(
            shape,
            backdrop = glass,
            exportedBackdrop = null,
            surfaceTint = Color.Transparent,
            // In Frost too the fill is this button's own, over the blurred
            // page: the frost's fill under it left Play all but opaque.
            pageButton = true,
            extra = true,
        )
    } else {
        Modifier.glassSheen(shape)
    }
    if (iconOnly && cutout) {
        Box(
            modifier = modifier
                .size(size)
                .pressSink(dent)
                .clip(shape)
                .clickable(interactionSource = dent.interactions, indication = null) {
                    haptics.play(Haptic.Resume)
                    onClick()
                }
                // The glass buttons' light and rim, over the fill and the cut.
                .then(surface)
                // Offscreen so the clear below cuts the circle drawn under it,
                // not whatever the page has behind.
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawCircle(fill)
                    val box = this.size.minDimension * iconScale
                    val unit = box / 24f
                    val origin = Offset((this.size.width - box) / 2f, (this.size.height - box) / 2f)
                    val triangle = androidx.compose.ui.graphics.Path().apply {
                        moveTo(origin.x + 6.8f * unit, origin.y + 4.8f * unit)
                        lineTo(origin.x + 19.2f * unit, origin.y + 12f * unit)
                        lineTo(origin.x + 6.8f * unit, origin.y + 19.2f * unit)
                        close()
                    }
                    drawPath(triangle, Color.Black, blendMode = BlendMode.Clear)
                    // The same round-joined pen the icon is drawn with.
                    drawPath(
                        triangle,
                        Color.Black,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 2f * unit,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            join = androidx.compose.ui.graphics.StrokeJoin.Round,
                        ),
                        blendMode = BlendMode.Clear,
                    )
                }
                .semantics { contentDescription = "Play" },
        )
        return
    }
    Row(
        modifier = modifier
            .then(if (iconOnly) Modifier.size(size) else Modifier.height(size))
            .pressSink(dent)
            .clip(shape)
            .then(
                when {
                    // Solid: one flat colour, no sheen.
                    solidButtons != null -> Modifier.background(fill)
                    glass != null -> surface.background(fill)
                    // The glass buttons' light and rim beside it, over its own colour.
                    else -> Modifier.background(fill).glassSheen(shape)
                },
            )
            .pressShade(dent)
            .clickable(interactionSource = dent.interactions, indication = null) {
                haptics.play(Haptic.Resume)
                onClick()
            }
            .then(if (iconOnly) Modifier else Modifier.padding(horizontal = horizontalPadding)),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = BitChordIcons.Play,
            contentDescription = if (iconOnly) stringResource(R.string.play) else null,
            tint = contentColor,
            modifier = Modifier.size(if (iconOnly) size * iconScale else 18.dp),
        )
        if (!iconOnly) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.play),
                style = MaterialTheme.typography.titleMedium,
                color = contentColor,
            )
        }
    }
}

/** How much of the Play circle's colour is laid down: a touch see-through. */
private const val PLAY_FILL_ALPHA = 0.85f

/**
 * Small circular icon-only button — used for Shuffle and Download flanking the
 * Play pill. Translucent glassy fill, accent-coloured icon.
 */
@Composable
private fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    haptic: Haptic = Haptic.Tap,
    size: Dp = 50.dp,
    /** Whiter veil in place of the dark glass — the artist page's Apple look. */
    lightFill: Boolean = false,
    /** A toggle that is on: a solid white circle with a dark glyph. */
    lit: Boolean = false,
    /** False keeps the circle in its slot, greyed out and inert. */
    enabled: Boolean = true,
    /** Drawn in place of [icon], given its tint and size: an animated glyph. */
    glyph: (@Composable (tint: Color, size: Dp) -> Unit)? = null,
) {
    val haptics = rememberHaptics()
    val glass = LocalDetailGlass.current
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            .then(
                if (lit) {
                    Modifier.clip(CircleShape).background(Color.White)
                } else if (glass != null) {
                    // The real thing, as on the bars: the page under the
                    // button, blurred and bent at the rim.
                    Modifier.liquidGlass(CircleShape, backdrop = glass, exportedBackdrop = null, extra = true)
                } else if (lightFill) {
                    Modifier.artistVeil(CircleShape)
                } else {
                    Modifier.lightweightLiquidGlass(
                        shape = CircleShape,
                        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    )
                },
            )
            .clickable(enabled = enabled) {
                haptics.play(haptic)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (lit) Color.Black else MaterialTheme.colorScheme.onSurface
        if (glyph != null) {
            glyph(tint, size * 0.44f)
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size * 0.44f),
            )
        }
    }
}

/**
 * The artist page's buttons and cards: real liquid glass (the page under them,
 * blurred and bent at the rim, as on the round buttons above) where the page
 * records a backdrop for it, keeping the light veil's white wash so the card
 * still reads slightly lighter than the page; the lightweight look-alike when
 * glass is on but there is nothing to sample; else the light veil Apple uses there.
 */
@Composable
private fun Modifier.artistVeil(shape: androidx.compose.foundation.shape.CornerBasedShape): Modifier {
    val glass = LocalDetailGlass.current
    return if (glass != null) {
        liquidGlass(
            shape,
            backdrop = glass,
            exportedBackdrop = null,
            surfaceTint = Color.White.copy(alpha = LIGHT_FILL_ALPHA),
        )
    } else if (LocalLiquidGlassEnabled.current && isGlassSupported()) {
        lightweightLiquidGlass(shape = shape, fallbackColor = Color.White.copy(alpha = LIGHT_FILL_ALPHA))
    } else {
        clip(shape)
            .background(Color.White.copy(alpha = LIGHT_FILL_ALPHA), shape)
            .border(1.dp, Color.White.copy(alpha = TOP_RELEASE_EDGE_ALPHA), shape)
    }
}

/**
 * YouTube's own editorial note for a release or an artist, collapsed to a
 * few lines with a tap to read the rest — the same "About" block Apple
 * Music and YouTube Music itself show under the header.
 *
 * Whether there's anything to expand is only knowable once the text has
 * been laid out at the collapsed line count, so the "More" toggle is held
 * back until that measurement says the clipped text actually lost
 * something — otherwise a two-line bio would show a toggle with nothing
 * behind it to reveal.
 */
@Composable
private fun AboutSection(
    title: String,
    text: String?,
    palette: ArtworkPalette,
    horizontalPadding: Dp = ABOUT_GUTTER,
    /** Drawn under the text. */
    stats: (@Composable () -> Unit)? = null,
    /** Drawn last, under the stats. */
    footer: (@Composable () -> Unit)? = null,
) {
    var expanded by remember(text) { mutableStateOf(false) }
    var clipped by remember(text) { mutableStateOf(false) }
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground,
            modifier = Modifier.padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 2.dp,
                bottom = 6.dp,
            ),
        )
        if (text != null) Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = palette.onBackgroundVariant,
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result -> if (!expanded) clipped = result.hasVisualOverflow },
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .padding(horizontal = horizontalPadding)
                .let { m -> if (clipped || expanded) m.clickable { expanded = !expanded } else m },
        )
        if (clipped || expanded) {
            Text(
                text = stringResource(if (expanded) R.string.less else R.string.more),
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
                modifier = Modifier
                    .padding(horizontal = horizontalPadding, vertical = 4.dp)
                    .clickable { expanded = !expanded },
            )
        }
        if (stats != null) {
            Spacer(Modifier.height(if (text != null) 12.dp else 4.dp))
            stats()
        }
        footer?.invoke()
    }
}

/** "Signed by **Name**" — the artist's name in bold, whatever order the language puts it in. */
@Composable
private fun SignedByCaption(
    name: String,
    palette: ArtworkPalette,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
) {
    val signed = stringResource(R.string.signed_by, name)
    val nameAt = signed.indexOf(name)
    Text(
        text = buildAnnotatedString {
            append(signed)
            if (nameAt >= 0) {
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), nameAt, nameAt + name.length)
            }
        },
        style = MaterialTheme.typography.bodyMedium,
        color = palette.onBackground.copy(alpha = 0.8f),
        textAlign = textAlign,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * The handwritten signature with its signed-by line, closing the About section of an artist whose
 * header already carries Apple's title logo.
 */
@Composable
private fun AboutSignature(
    signature: ArtistSignature,
    name: String,
    palette: ArtworkPalette,
    horizontalPadding: Dp,
) {
    val context = LocalPlatformContext.current
    val isSvg = signature.format == "svg"
    val aspect = signature.aspect.coerceIn(0.4f, 6f)
    val request = remember(signature.imageUrl) {
        ImageRequest.Builder(context).data(signature.imageUrl).apply {
            if (isSvg) {
                size(SVG_DECODE_WIDTH, (SVG_DECODE_WIDTH / aspect).roundToInt())
            } else {
                size(coil3.size.Size.ORIGINAL)
                transformations(SignatureInkTransformation)
            }
        }.build()
    }
    var loaded by remember(signature.imageUrl) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
        horizontalAlignment = Alignment.Start,
    ) {
        AsyncImage(
            model = request,
            contentDescription = name,
            contentScale = ContentScale.Fit,
            colorFilter = if (isSvg) ColorFilter.tint(palette.onBackground) else null,
            onState = { if (it is AsyncImagePainter.State.Success) loaded = true },
            modifier = Modifier
                .padding(top = 20.dp, bottom = 6.dp)
                .height(ABOUT_LOGO_HEIGHT)
                .aspectRatio(aspect),
        )
        if (loaded) SignedByCaption(name = name, palette = palette, textAlign = TextAlign.Start)
    }
}

@Composable
private fun SectionHeading(
    title: String,
    palette: ArtworkPalette,
    onShowAll: (() -> Unit)? = null,
    horizontalPadding: Dp = PAGE_GUTTER,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 10.dp,
                bottom = 8.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.onBackground,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (onShowAll != null) {
            Text(
                text = stringResource(R.string.show_all),
                style = MaterialTheme.typography.titleSmall,
                color = palette.accent,
                modifier = Modifier
                    .clickable(onClick = onShowAll)
                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
            )
        }
    }
}

/** Compact row used inside the artist song grid; no swipe, to keep the
 *  horizontal pager's gestures unambiguous. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactSongRow(
    song: Song,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    downloadedTint: Color? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    /** The second line: the artist, and before it the play count where the row has one. */
    subtitle: String = song.artist,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Rounded, with a margin each side, as Home's rows have it.
            .compactRowPress(Modifier.longPressMenuClickable(onClick = onClick, onLongClick = onLongPress))
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.trackArtSize(48.dp, song.isVideo)) {
            AsyncImage(
                model = song.artworkAt(ROW_ART_PX),
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(7.dp))
                    .thumbnailBorder(RoundedCornerShape(7.dp))
                    .background(palette.elevated),
                    contentScale = com.sudhanshu.musicpaglu.ui.components.thumbnailContentScale(),
            )
            if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            ExplicitSongTitle(
                song = song,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) palette.accent else palette.onBackground,
            )
            com.sudhanshu.musicpaglu.ui.components.PlayCountAwareText(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onBackgroundVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (downloadedTint != null) {
            DownloadedBadge(song.videoId, downloadedTint)
        }
    }
}

/**
 * A row under "Suggested" — a track YouTube offers to round the playlist
 * out but that was never added. [onAdd] is the point of the row, so it gets
 * the trailing spot a track already on the playlist spends on "more"; the
 * long-press sheet is still one gesture away for anything else.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SuggestedSongRow(
    song: Song,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onAdd: () -> Unit,
    downloadedTint: Color? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Inset and rounded: see [insetRowPress].
            .insetRowPress(
                press = Modifier.longPressMenuClickable(onClick = onClick, onLongClick = onLongPress),
                gutter = PAGE_GUTTER,
                top = 4.dp,
                bottom = 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.trackArtSize(52.dp, song.isVideo)) {
            AsyncImage(
                model = song.artworkAt(ROW_ART_PX),
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .thumbnailBorder(RoundedCornerShape(8.dp))
                    .background(palette.elevated),
                    contentScale = com.sudhanshu.musicpaglu.ui.components.thumbnailContentScale(),
            )
            if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            ExplicitSongTitle(
                song = song,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) palette.accent else palette.onBackground,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onBackgroundVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (downloadedTint != null) {
            DownloadedBadge(song.videoId, downloadedTint)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(palette.accent.copy(alpha = 0.16f))
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = stringResource(R.string.add_to_playlist),
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * These shelves with the artist's [albums] on the device added, under
 * [title]: on the shelf of that name if one is left, or a shelf of their own
 * first. An album already on a shelf (a release downloaded whole) is left
 * where it is.
 */
private fun List<HomeShelf>.withDeviceAlbums(albums: List<ShelfItem>, title: String): List<HomeShelf> {
    val shown = flatMapTo(HashSet()) { shelf -> shelf.items.map { it.title.lowercase(Locale.ROOT) } }
    val added = albums.filter { it.title.lowercase(Locale.ROOT) !in shown }
    if (added.isEmpty()) return this
    val shelf = indexOfFirst { it.title.equals(title, ignoreCase = true) }
    if (shelf < 0) return listOf(HomeShelf(title, added)) + this
    return toMutableList().also { it[shelf] = it[shelf].copy(items = it[shelf].items + added) }
}

/**
 * The newest release on an artist's shelves — an album, or a single or EP that
 * came out after it. Playlists, videos and related artists share these shelves
 * and are skipped: only an `MPRE…` browse id is a release.
 *
 * Newest by the year in the card's subtitle, which is all a shelf item says
 * about when. Ties and releases with no year keep YouTube's own order, which
 * lists albums first.
 */
private fun List<HomeShelf>.topRelease(): ShelfItem? =
    asSequence()
        .flatMap { it.items.asSequence() }
        .filter { it.browseId?.startsWith("MPRE") == true }
        .withIndex()
        .maxWithOrNull(
            compareBy<IndexedValue<ShelfItem>> { it.value.releaseYear() ?: 0 }
                .thenByDescending { it.index },
        )?.value

private val RELEASE_YEAR = Regex("""\b(19|20)\d{2}\b""")

private fun ShelfItem.releaseYear(): Int? =
    RELEASE_YEAR.find(subtitle)?.value?.toIntOrNull()

/** "Recent Single" and "Recent EP" where the card says so, otherwise "Recent Album". */
@androidx.annotation.StringRes
private fun ShelfItem.recentLabel(): Int {
    val kind = subtitle.lowercase()
    return when {
        kind.contains("single") -> R.string.recent_single
        Regex("""\bep\b""").containsMatchIn(kind) -> R.string.recent_ep
        else -> R.string.recent_album
    }
}

/**
 * The artist page's top-release card: sleeve, what it is and when, and its
 * title, in a rounded glass panel the width of the page.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopReleaseCard(
    item: ShelfItem,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    /** Whether the album is in the library; null while that is still being read. */
    saved: Boolean?,
    /** Null hides the button. */
    onToggleSaved: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(28.dp)
    val coverShape = RoundedCornerShape(12.dp)
    val haptics = rememberHaptics()
    val saveBurst = rememberLikeAnimation()
    // Held to a card's width on a tablet, at the content's left edge: across
    // a wide pane it was a banner.
    val tablet = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= TABLET_SMALLEST_WIDTH_DP
    Row(
        modifier = Modifier
            .then(if (tablet) Modifier.widthIn(max = TOP_RELEASE_MAX_WIDTH + ARTIST_CONTENT_GUTTER * 2) else Modifier)
            .fillMaxWidth()
            .padding(horizontal = ARTIST_CONTENT_GUTTER)
            .padding(bottom = 22.dp)
            // A light veil rather than the dark glass: Apple's containers read
            // slightly white against the page, and a dark panel reads as a hole.
            .artistVeil(shape)
            .clip(shape)
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
            contentDescription = null,
            modifier = Modifier
                .size(88.dp)
                .clip(coverShape)
                .border(1.dp, Color.White.copy(alpha = TOP_RELEASE_COVER_EDGE_ALPHA), coverShape)
                .background(palette.elevated),
                contentScale = com.sudhanshu.musicpaglu.ui.components.thumbnailContentScale(),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = com.sudhanshu.musicpaglu.ui.components.OwnerMask.hide(item.subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onBackgroundVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(item.recentLabel()),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onBackgroundVariant,
                maxLines = 1,
            )
        }
        if (onToggleSaved != null && saved != null) {
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .artistVeil(CircleShape)
                    .clickable {
                        haptics.play(if (saved) Haptic.ToggleOff else Haptic.ToggleOn)
                        saveBurst.onToggle(wasLiked = saved)
                        onToggleSaved()
                    },
                contentAlignment = Alignment.Center,
            ) {
                LibraryCheck(
                    saved = saved,
                    animation = saveBurst,
                    tint = MaterialTheme.colorScheme.onSurface,
                    size = 22.dp,
                    contentDescription = stringResource(
                        if (saved) R.string.remove_from_library else R.string.add_to_library,
                    ),
                )
            }
        }
    }
}

/** The white veil under Apple-style containers and their buttons. */
private const val LIGHT_FILL_ALPHA = 0.07f

/** Brighter than the default 0.15 hairlines, as on Apple Music's own card. */
private const val TOP_RELEASE_EDGE_ALPHA = 0.10f
private const val TOP_RELEASE_COVER_EDGE_ALPHA = 0.215f

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SectionCard(
    item: ShelfItem,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(SHELF_CARD_WIDTH),
    onLongPress: (() -> Unit)? = null,
) {
    // An artist's Videos shelf: widescreen, as on the web player.
    if (item.isVideo) {
        VideoShelfCard(
            item = item,
            onClick = onClick,
            onLongPress = onLongPress,
            modifier = modifier,
            titleColor = palette.onBackground,
            subtitleColor = palette.onBackgroundVariant,
            placeholderColor = palette.elevated,
        )
        return
    }
    Column(
        // The press rounded, with a margin all round: see [cardPress].
        modifier = modifier
            .cardPress(Modifier.longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)),
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .thumbnailBorder(RoundedCornerShape(10.dp))
                .background(palette.elevated),
                contentScale = com.sudhanshu.musicpaglu.ui.components.thumbnailContentScale(),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = com.sudhanshu.musicpaglu.ui.components.OwnerMask.hide(item.subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onBackgroundVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ArtistShelfGridPage(
    shelf: HomeShelf,
    palette: ArtworkPalette,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    BoxWithConstraints(modifier.fillMaxSize().background(palette.background)) {
        val grid = libraryGrid(maxWidth - PAGE_GUTTER * 2)
        LazyVerticalGrid(
            columns = GridCells.Fixed(grid.columns),
            state = gridState,
            contentPadding = PaddingValues(
                top = topBarContentPadding(),
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = PAGE_GUTTER),
        ) {
            items(shelf.items, key = { it.browseId ?: it.videoId ?: it.title }) { item ->
                SectionCard(
                    item = item,
                    palette = palette,
                    onClick = { onItemClick(item) },
                    onLongPress = onItemLongPress?.let { { it(item) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Splits the one subtitle a browse row hands over — "Album • Travis Scott •
 * 2023", or sometimes just "Travis Scott" — into the credit line and the
 * metadata line the header shows separately.
 *
 * Everything is optional, because every caller supplies a different amount of
 * it: the player knows an album's artist but not its year, search knows both,
 * and a home card frequently knows neither.
 */
@Composable
private fun DetailPage.headerLines(trackCount: Int, playtime: String? = null): Pair<String, String> {
    val parts = subtitle.split("•", "·").map { it.trim() }.filter { it.isNotEmpty() }
    val year = parts.lastOrNull { it.length == 4 && it.all(Char::isDigit) }
    val kind = parts.firstOrNull { it.lowercase(Locale.ROOT) in KIND_WORDS }
    val credit = parts.filter { it != year && it != kind }.joinToString(", ")
    // A show's page is read a part at a time, so it is not said how many
    // episodes it has or how long they play: only what it is.
    val meta = if (browseId.startsWith(PODCAST_SHOW_PREFIX)) {
        stringResource(R.string.podcast).uppercase(Locale.getDefault())
    } else {
        // A playlist says where it is from, where its page would say "playlist".
        val links by com.sudhanshu.musicpaglu.data.playlistsync.PlaylistLinks.links.collectAsStateWithLifecycle()
        val source = playlistKindOf(browseId, synced = links.linkTouching(browseId) != null)
            ?.takeIf { type == BrowseType.PLAYLIST && (kind == null || kind.equals("playlist", ignoreCase = true)) }
        listOfNotNull(
            source?.let { stringResource(it.label) } ?: kind ?: type.localizedLabel(),
            year,
            trackCount.takeIf { it > 0 }?.let {
                pluralStringResource(R.plurals.track_count_plural, it, it)
            },
            playtime,
        ).joinToString(" • ").uppercase(Locale.getDefault())
    }
    return credit to meta
}

/** Subtitle words that name what a page *is* rather than who made it. */
private val KIND_WORDS = setOf(
    "album", "single", "ep", "playlist", "artist", "podcast", "episode", "song", "video",
)

@Composable
private fun BrowseType.localizedLabel(): String? = when (this) {
        BrowseType.ALBUM -> stringResource(R.string.album)
        BrowseType.PLAYLIST -> stringResource(R.string.playlist)
        BrowseType.ARTIST -> stringResource(R.string.artist)
        BrowseType.OTHER -> null
    }

/**
 * How long the page plays for — "41 min", "1h 25m" — summed over the rows
 * on it, or null when none of them carry a duration. A playlist still filling
 * in counts up with it, so the figure is never ahead of the list it sits over.
 */
@Composable
private fun List<Song>.playtime(): String? {
    val minutes = sumOf { it.durationMillis() } / 60_000
    return when {
        minutes <= 0 -> null
        minutes < 60 -> stringResource(R.string.minutes_short, minutes.toInt())
        else -> stringResource(R.string.hours_minutes_short, (minutes / 60).toInt(), (minutes % 60).toInt())
    }
}

/**
 * A page's name on its way into the top bar. As the header scrolls up to its
 * stop, the name leaves its place there and travels in beside the back
 * button, where it holds. The header's own copy and the bar's ([DockedTitle])
 * are drawn over each other the whole way and hand over early on, so a name
 * that fits on one line is never seen to change.
 */
@Stable
private class TitleDock {
    /** The top left of the name's first line inside the header, px. */
    var anchor by mutableStateOf(Offset.Unspecified)

    /** How many times bigger the name is set in the header than in the bar. */
    var startScale by mutableFloatStateOf(1f)

    /** How wide the name's first line is in the header, at the bar's size, px. */
    var startWidth by mutableFloatStateOf(0f)

    /** How tall the name is in the bar, px. */
    var dockedHeight by mutableFloatStateOf(0f)

    /** 0 with the header at rest, 1 once the name is in the bar. Set by the page. */
    var progress: () -> Float = { 0f }

    /** How far the name has moved off its place in the header, px. Set by the page. */
    var shift: () -> Offset = { Offset.Zero }

    /** The bar copy's scale, which the header copy matches. */
    fun scale(p: Float): Float = startScale + (1f - startScale) * p

    /** How far the header's copy has handed over to the bar's. */
    fun handOver(p: Float): Float = (p / DOCK_HANDOVER).coerceIn(0f, 1f)
}

/**
 * The header's own copy of the page's name: says where it rests, and moves,
 * shrinks and fades with the copy that docks in the bar. [alpha] is the
 * copy's own fade (the search folding it away, a logo fading in over it).
 */
private fun Modifier.dockingName(
    dock: TitleDock?,
    header: Array<LayoutCoordinates?>,
    text: Array<TextLayoutResult?>?,
    startScale: Float,
    alpha: () -> Float,
): Modifier {
    if (dock == null) return graphicsLayer { this.alpha = alpha() }
    return onGloballyPositioned { name ->
        val headerCoords = header[0]?.takeIf { it.isAttached } ?: return@onGloballyPositioned
        val layout = text?.get(0)
        val left = layout?.getLineLeft(0) ?: 0f
        val top = layout?.getLineTop(0) ?: 0f
        dock.anchor = headerCoords.localPositionOf(name, Offset(left, top))
        dock.startScale = startScale
        // One line fits as it is; give the bar's copy some slack so the two
        // faces' widths differing can't put an ellipsis on it. Two lines are
        // cut down to the first, with an ellipsis, from the start.
        val lineWidth = layout?.let { it.getLineRight(0) - it.getLineLeft(0) } ?: name.size.width.toFloat()
        val oneLine = layout == null || layout.lineCount <= 1
        dock.startWidth = lineWidth / startScale * (if (oneLine) 1.15f else 1f) + 2f
    }.graphicsLayer {
        val p = dock.progress()
        val shift = dock.shift()
        translationX = shift.x
        translationY = shift.y
        val k = dock.scale(p) / dock.startScale
        scaleX = k
        scaleY = k
        val layout = text?.get(0)
        transformOrigin = TransformOrigin(
            if (size.width > 0f) (layout?.getLineLeft(0) ?: 0f) / size.width else 0f,
            if (size.height > 0f) (layout?.getLineTop(0) ?: 0f) / size.height else 0f,
        )
        this.alpha = alpha() * (1f - dock.handOver(p))
    }
}

/**
 * The page's name in the top bar, between the back button and the actions
 * pill. It starts over the header's copy (at [headerTop], where the header
 * is now) and travels in with it, narrowing to the room the bar has.
 */
/**
 * Each open page's name as it docks in the top bar, by page: drawn by the app
 * over the bar's blur, which would otherwise go over it with the rows.
 */
object DockedTitles {
    val byPage = androidx.compose.runtime.mutableStateMapOf<String, @Composable () -> Unit>()
}

@Composable
private fun DockedTitle(
    title: String,
    color: Color,
    dock: TitleDock,
    slotWidthPx: Float,
    headerTop: () -> Float,
    /** 0 to 1: faded out while the bar's pill is the search field. */
    shown: () -> Float = { 1f },
) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.layout { measurable, constraints ->
            val p = dock.progress()
            val start = dock.startWidth.takeIf { it > 0f } ?: slotWidthPx
            val width = (start + (slotWidthPx - start) * p).roundToInt().coerceIn(0, constraints.maxWidth)
            val placeable = measurable.measure(Constraints(minWidth = width, maxWidth = width))
            dock.dockedHeight = placeable.height.toFloat()
            layout(placeable.width, placeable.height) {
                placeable.placeWithLayer(0, 0) {
                    val q = dock.progress()
                    if (q <= 0f) {
                        alpha = 0f
                        return@placeWithLayer
                    }
                    val shift = dock.shift()
                    translationX = dock.anchor.x + shift.x
                    translationY = headerTop() + dock.anchor.y + shift.y
                    transformOrigin = TransformOrigin(0f, 0f)
                    val s = dock.scale(q)
                    scaleX = s
                    scaleY = s
                    alpha = dock.handOver(q) * shown()
                }
            }
        },
    )
}

/** A show's episode filter for the header: the one that is on, and what takes a new choice. */
@Immutable
internal class EpisodeFilterControl(val filter: EpisodeFilter, val onSelect: (EpisodeFilter) -> Unit)

/**
 * The artist page whose star stands right of Play: a YouTube Music artist's;
 * none for a page of this device's or a server's songs (`local:`), which has
 * no channel to subscribe to. Pure, for the tests.
 */
fun artistStarPageId(browseId: String): String? = browseId.takeUnless { it.startsWith("local:") }

/** The sizes a page's header picture is asked for in: the player's among them, so a cover both show is one copy. */
private val HEADER_ART_SIZES = intArrayOf(HEADER_ART_PX, com.sudhanshu.musicpaglu.data.model.PLAYER_ART_PX, 1600, 2048)

/**
 * The size, in pixels, to ask for a page's header picture drawn [shownPx]
 * pixels across: the smallest of [HEADER_ART_SIZES] that covers it, never more
 * than the largest of them.
 */
internal fun headerArtPxFor(shownPx: Int): Int =
    HEADER_ART_SIZES.firstOrNull { it >= shownPx } ?: HEADER_ART_SIZES.last()
