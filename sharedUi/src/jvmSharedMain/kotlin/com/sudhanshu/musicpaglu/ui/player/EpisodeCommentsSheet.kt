package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.foundation.background
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.key
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.data.VideoComment
import com.sudhanshu.musicpaglu.data.VideoComments
import com.sudhanshu.musicpaglu.sharedui.resources.*
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** What the drawer has of a video's comments, or of a comment's replies, so far. */
private data class CommentsState(
    val comments: List<VideoComment> = emptyList(),
    /** What asks for the next page; null when there is none. */
    val continuation: String? = null,
    val total: String? = null,
    val loading: Boolean = true,
    /** The video takes no comments. */
    val off: Boolean = false,
    /** The last request did not come back. */
    val failed: Boolean = false,
)

/** A comment longer than this many lines is cut, and opens in full when it is tapped. */
private const val COMMENT_CLOSED_LINES = 6

/** The height of a page of comments or replies: the drawer then stays at its full height. */
private val COMMENTS_PAGE_HEIGHT = 520.dp

/** How long each comment waits after the one before it as a page comes in. */
private const val COMMENT_STAGGER_MS = 45L

/** The most comments of one page that wait their turn: the rest come in together. */
private const val COMMENT_STAGGER_MAX = 8

/**
 * The comments under the song or episode that is playing, in the player's
 * drawer. YouTube's "Top comments", a page of twenty at a time; "More
 * comments" at the foot asks for the next page. A tap on a comment's replies
 * slides a page of them in from the right; back slides it out again. Read
 * only: nothing here writes, likes or replies.
 *
 * The drawer stays at one height, and each comment comes up into its place
 * as it fades in.
 *
 * Asked for when the drawer opens and not before, and not kept after it shuts.
 */
@Composable
internal fun EpisodeCommentsSheet(
    hazeState: HazeState,
    videoId: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** The comments are the song's music video's, the song having none of its own: said under the title. */
    fromMusicVideo: Boolean = false,
) {
    var state by remember(videoId) { mutableStateOf(CommentsState()) }
    // The comment whose replies are open, or null for the comments.
    var thread by remember(videoId) { mutableStateOf<VideoComment?>(null) }
    var replies by remember(videoId) { mutableStateOf(CommentsState()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(videoId) {
        val first = VideoComments.first(videoId).getOrNull()
        state = if (first == null) {
            CommentsState(loading = false, failed = true)
        } else {
            CommentsState(first.comments, first.continuation, first.total, loading = false, off = first.off)
        }
    }
    LaunchedEffect(thread?.id) {
        val token = thread?.repliesToken ?: return@LaunchedEffect
        replies = CommentsState()
        val first = VideoComments.replies(token).getOrNull()
        replies = if (first == null) {
            CommentsState(loading = false, failed = true)
        } else {
            CommentsState(first.comments, first.continuation, loading = false)
        }
    }
    val loadMore: (Boolean) -> Unit = { ofReplies ->
        val current = if (ofReplies) replies else state
        val token = current.continuation
        if (token != null && !current.loading) {
            val waiting = current.copy(loading = true, failed = false)
            if (ofReplies) replies = waiting else state = waiting
            scope.launch {
                val next = VideoComments.more(token).getOrNull()
                val done = if (next == null) {
                    waiting.copy(loading = false, failed = true)
                } else {
                    waiting.copy(
                        comments = (waiting.comments + next.comments).distinctBy { it.id },
                        continuation = next.continuation,
                        loading = false,
                    )
                }
                if (ofReplies) replies = done else state = done
            }
        }
    }
    // Back closes the replies first, and the drawer only after that.
    PlayerBackHandler(enabled = thread != null) { thread = null }

    val title = stringResource(Res.string.comments)
    // Material You: the drawer in the "…" menu's accent, its words flipped
    // onto it (see [materialYouCommentsColors]); elsewhere white on the dark.
    val myFill = materialYouMenuFill()
    val colors = if (myFill != null) {
        val sub = materialYouSubtextFor(myFill)
        val mark = materialYouSecondaryFor(myFill)
        remember(myFill, sub, mark) { materialYouCommentsColors(myFill, sub, mark) }
    } else {
        CommentsColors.Default
    }
    PlayerDrawer(
        hazeState = hazeState,
        title = state.total?.let { "$title  $it" } ?: title,
        onDismiss = onDismiss,
        modifier = modifier,
        handlesBack = thread == null,
        glassTint = if (myFill != null) null else PlayerDrawerDefaults.GlassTint,
        surfaceColor = myFill ?: PlayerDrawerDefaults.Surface,
        contentColor = colors.ink,
    ) {
      androidx.compose.runtime.CompositionLocalProvider(LocalCommentsColors provides colors) {
        AnimatedContent(
            targetState = thread,
            transitionSpec = {
                val opening = targetState != null
                // The replies come in from the right and go back out to it.
                (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { if (opening) it else -it } +
                    fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { if (opening) -it else it } +
                        fadeOut(tween(160)))
            },
            label = "commentsPage",
        ) { open ->
            // One height whatever is in it: as tall as the drawer goes, so a
            // page of comments, a page of replies and a spinner all take the
            // same room, and the drawer does not change size between them.
            Column(Modifier.fillMaxWidth().heightIn(min = COMMENTS_PAGE_HEIGHT)) {
                if (open == null) {
                    if (fromMusicVideo) {
                        Text(
                            text = stringResource(Res.string.comments_from_music_video),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.subOr(0.6f),
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                    CommentsPage(
                        state = state,
                        onOpenReplies = { thread = it },
                        onMore = { loadMore(false) },
                    )
                } else {
                    RepliesHeader(onBack = { thread = null })
                    CommentRow(open, onOpenReplies = null)
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 44.dp),
                    ) {
                        CommentsPage(
                            state = replies,
                            onOpenReplies = null,
                            onMore = { loadMore(true) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
      }
    }
}

/**
 * The comments' colours: [ink] for the words and glyphs, [sub] for names,
 * times and counts, [button] and [onButton] for More comments.
 */
internal data class CommentsColors(val ink: Color, val sub: Color?, val button: Color, val onButton: Color) {
    /** The second lines: [sub], or where there is none the ink at [alpha], as each line had it. */
    fun subOr(alpha: Float): Color = sub ?: ink.copy(alpha = alpha)

    companion object {
        /** White on the player's dark drawer, as it always was. */
        val Default = CommentsColors(
            ink = Color.White,
            sub = null,
            button = Color.White.copy(alpha = 0.08f),
            onButton = Color.White,
        )
    }
}

/**
 * Material You's comments on its accent [fill]: the words colour flipped
 * ([tonalInk]), the names, times and counts in the second accent made to read
 * ([sub]), More comments in the second accent ([mark]) with its own words.
 */
internal fun materialYouCommentsColors(fill: Color, sub: Color, mark: Color): CommentsColors =
    CommentsColors(ink = tonalInk(fill), sub = sub, button = mark, onButton = tonalInk(mark))

private val LocalCommentsColors = androidx.compose.runtime.staticCompositionLocalOf { CommentsColors.Default }

/** One page of comments or replies, its spinner, its note or its "More comments". */
@Composable
private fun CommentsPage(
    state: CommentsState,
    onOpenReplies: ((VideoComment) -> Unit)?,
    onMore: () -> Unit,
) {
    // One column: the page is put in a Box on the replies page, and a Box
    // laid the list and "More comments" over each other.
    Column(Modifier.fillMaxWidth()) {
    // The Material You player's solid drawer: each comment its own container,
    // as Material 3's segmented list has them (see [segmentShape]).
    val drawerFill = materialYouMenuFill()
    val segmented = drawerFill != null
    // A step darker than the drawer, as a menu's grouped rows are: see [segmentContainerTone].
    val container = drawerFill?.let { remember(it) { com.sudhanshu.musicpaglu.ui.components.segmentContainerTone(it) } }
        ?: Color.Transparent
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (segmented) com.sudhanshu.musicpaglu.ui.components.SEGMENT_ROW_GAP else 16.dp),
    ) {
        // The comments already on screen when a page comes in: the new ones
        // wait their turn after them, and these do not move again.
        val shown = remember { mutableSetOf<String>() }
        var order = 0
        val count = state.comments.size
        state.comments.forEachIndexed { index, comment ->
            key(comment.id) {
                val delayMs = if (comment.id in shown) -1L else COMMENT_STAGGER_MS * minOf(order++, COMMENT_STAGGER_MAX)
                val box = if (segmented) {
                    Modifier
                        .clip(com.sudhanshu.musicpaglu.ui.components.segmentShape(index, count))
                        .background(container)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                } else {
                    Modifier
                }
                CommentRow(comment, onOpenReplies, Modifier.riseIn(delayMs).then(box))
            }
        }
        LaunchedEffect(state.comments) { state.comments.mapTo(shown) { it.id } }
    }
    when {
        state.loading -> Box(
            Modifier.fillMaxWidth().padding(vertical = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                color = LocalCommentsColors.current.ink.copy(alpha = 0.85f),
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(26.dp),
            )
        }
        state.failed && state.comments.isEmpty() -> CommentsNote(stringResource(Res.string.comments_unavailable))
        state.off -> CommentsNote(stringResource(Res.string.comments_off))
        state.comments.isEmpty() -> CommentsNote(stringResource(Res.string.no_comments))
        state.continuation != null -> Text(
            text = stringResource(Res.string.more_comments),
            style = MaterialTheme.typography.labelLarge,
            color = LocalCommentsColors.current.onButton,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 14.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(LocalCommentsColors.current.button)
                .clickable(onClick = onMore)
                .padding(vertical = 13.dp),
        )
    }
    }
}

/**
 * A comment coming in: it fades in as it rises the last few dp into its
 * place, [delayMs] after the page came. A negative [delayMs] is a comment
 * that was on screen already, which does not move.
 */
@Composable
private fun Modifier.riseIn(delayMs: Long): Modifier {
    val progress = remember { Animatable(if (delayMs < 0) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (progress.value >= 1f) return@LaunchedEffect
        delay(delayMs)
        progress.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 18.dp.toPx()
    }
}

/** The top of the replies page: the way back to the comments. */
@Composable
private fun RepliesHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onBack)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = LocalCommentsColors.current.ink,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(Res.string.replies),
            style = MaterialTheme.typography.titleMedium,
            color = LocalCommentsColors.current.ink,
        )
    }
}

@Composable
private fun CommentsNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalCommentsColors.current.subOr(0.7f),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
    )
}

@Composable
private fun CommentRow(
    comment: VideoComment,
    /** Opens the replies; null where they cannot open (on the replies page). */
    onOpenReplies: ((VideoComment) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var open by remember(comment.id) { mutableStateOf(false) }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        AsyncImage(
            model = comment.avatarUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(LocalCommentsColors.current.ink.copy(alpha = 0.08f)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = comment.author,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (comment.byCreator) FontWeight.Bold else FontWeight.Medium,
                    color = if (comment.byCreator) LocalCommentsColors.current.ink else LocalCommentsColors.current.subOr(0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                comment.published?.let { published ->
                    Text(
                        text = "  •  $published",
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalCommentsColors.current.subOr(0.5f),
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = comment.text,
                style = MaterialTheme.typography.bodyMedium,
                color = LocalCommentsColors.current.ink.copy(alpha = 0.92f),
                maxLines = if (open) Int.MAX_VALUE else COMMENT_CLOSED_LINES,
                overflow = TextOverflow.Ellipsis,
                // A long comment opens and shuts on a tap; a short one has nothing to open.
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { open = !open },
            )
            if (comment.likes != null || comment.replies != null) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    comment.likes?.let { CommentCount(Icons.Rounded.ThumbUp, it) }
                    if (comment.likes != null && comment.replies != null) Spacer(Modifier.width(16.dp))
                    comment.replies?.let { count ->
                        val openReplies = onOpenReplies?.takeIf { comment.repliesToken != null }
                        CommentCount(
                            icon = BitChordIcons.Comments,
                            count = count,
                            modifier = if (openReplies != null) {
                                Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { openReplies(comment) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            } else {
                                Modifier
                            },
                            highlighted = openReplies != null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentCount(
    icon: ImageVector,
    count: String,
    modifier: Modifier = Modifier,
    /** A count that opens something: brighter, as a link is. */
    highlighted: Boolean = false,
) {
    val tone = if (highlighted) LocalCommentsColors.current.ink.copy(alpha = 0.9f) else LocalCommentsColors.current.subOr(0.55f)
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tone,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = count,
            style = MaterialTheme.typography.labelMedium,
            color = tone,
        )
    }
}

