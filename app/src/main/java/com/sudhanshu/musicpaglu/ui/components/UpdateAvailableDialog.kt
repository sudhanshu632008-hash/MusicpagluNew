package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.foundation.background
import com.sudhanshu.musicpaglu.ui.components.SquareLogo
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.halilibo.richtext.markdown.Markdown
import com.halilibo.richtext.ui.RichTextStyle
import com.halilibo.richtext.ui.material3.RichText
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.AppUpdateChecker
import dev.chrisbanes.haze.HazeState

/** UIAlertController's own metrics: fixed narrow width, 14pt corner, 44pt rows. */
internal val ALERT_WIDTH = 270.dp
internal val ALERT_CORNER = 14.dp
internal val ACTION_HEIGHT = 44.dp

/**
 * The dim behind the alert. Flat on purpose — the glass is the card, and
 * blurring the wallpaper *behind* it too leaves nothing for the card to be
 * frosted against, which is what made this read as a grey box before.
 */
internal val SCRIM_COLOR = Color.Black.copy(alpha = 0.28f)

private val DOWNLOAD_ROW_HEIGHT = 4.dp

/** How much of the card's height the release notes are allowed to fill before scrolling. */
private val NOTES_MAX_HEIGHT = 220.dp

/**
 * Once-per-launch nudge that a newer build is on GitHub Releases — the top
 * bar's [Icons.Rounded.Upgrade][androidx.compose.material.icons.rounded.Upgrade]
 * icon is the quiet, always-there version of this; this is the one-time,
 * hard-to-miss version shown the moment the check comes back.
 *
 * A card with a picture at its head (the release's own, or Dial's mark on the
 * accent), the version, what is new, and full-width pills: the update, Later,
 * and Skip this update. It rises in on a spring, its picture a beat after,
 * gives under a press, and sinks away (or shrinks with a back swipe) as it goes.
 *
 * The update round trip happens here rather than in a browser: Download pulls
 * the release's APK into the app cache (progress fills the hairline under the
 * message), then Install hands it to the system installer. Where the release
 * carries no APK at all, the actions fall back to opening the releases page.
 *
 * Sits over the whole app as an overlay rather than an Android [Dialog][androidx.compose.ui.window.Dialog]
 * so its glass can sample the same [HazeState] the rest of the app's frosted
 * surfaces use, the way [FrostedTopBar] and [MiniPlayer] already do.
 */
@Composable
fun UpdateAvailableDialog(
    version: String,
    notes: String?,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenReleasePage: () -> Unit,
    modifier: Modifier = Modifier,
    /** The release's own picture for the head of the notice; null for the built-in one. */
    headerImage: String? = null,
    /** Skips this version: no notice comes up by itself until a newer one. Null hides the button. */
    onSkip: (() -> Unit)? = null,
) {
    val state by AppUpdateChecker.download.collectAsStateWithLifecycle()
    val reduceMotion by com.sudhanshu.musicpaglu.data.settings.AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val shape = RoundedCornerShape(UPDATE_CORNER)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // 0 gone, 1 up: the card rises into place on a spring, its picture a beat
    // after, and sinks away again before whatever closed it happens.
    val shown = remember { androidx.compose.animation.core.Animatable(0f) }
    val headerIn = remember { androidx.compose.animation.core.Animatable(0f) }
    var closing by remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (reduceMotion) {
            shown.snapTo(1f)
            headerIn.snapTo(1f)
            return@LaunchedEffect
        }
        launch { shown.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 380f)) }
        kotlinx.coroutines.delay(UPDATE_HEADER_DELAY_MS)
        headerIn.animateTo(1f, androidx.compose.animation.core.tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    val close: (() -> Unit) -> Unit = { then ->
        if (!closing) {
            closing = true
            if (reduceMotion) {
                then()
            } else {
                scope.launch {
                    shown.animateTo(0f, androidx.compose.animation.core.tween(UPDATE_EXIT_MS, easing = androidx.compose.animation.core.FastOutLinearInEasing))
                    then()
                }
            }
        }
    }
    // Back as every other pop-up answers it: the card shrinks with the swipe
    // and goes on letting go, or comes back if the swipe is given up.
    androidx.activity.compose.PredictiveBackHandler(enabled = !closing) { events ->
        try {
            events.collect { event -> shown.snapTo(1f - 0.25f * event.progress.coerceIn(0f, 1f)) }
            close(onDismiss)
        } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
            if (!closing) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    shown.animateTo(1f, androidx.compose.animation.core.spring(stiffness = 380f))
                }
            }
            throw cancelled
        }
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val accent = pageAccent()
    val onAccent = remember(accent) { com.sudhanshu.musicpaglu.ui.player.tonalInk(accent) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = shown.value.coerceIn(0f, 1f) }
            .background(SCRIM_COLOR)
            // Tapping the scrim reads the same as Later: nothing about this
            // update is mandatory. Mid-download it only closes the notice;
            // the download keeps going.
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = { close(onDismiss) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalGlassUnderlay provides SCRIM_COLOR) {
        val contentColor = popupContentColor()
        Column(
            modifier = Modifier
                .widthIn(max = UPDATE_WIDTH)
                .fillMaxWidth(0.88f)
                .graphicsLayer {
                    val p = shown.value
                    alpha = p.coerceIn(0f, 1f)
                    val s = 0.9f + 0.1f * p
                    scaleX = s
                    scaleY = s
                    translationY = (1f - p) * with(density) { 40.dp.toPx() }
                }
                .popupSurface(shape, hazeState)
                // Swallows the tap before it reaches the scrim behind.
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {},
                ),
        ) {
            // The picture at the head: the release's own, or Dial's mark on
            // the app's accent. It comes in a beat after the card.
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = UPDATE_CORNER, topEnd = UPDATE_CORNER))
                    .graphicsLayer {
                        alpha = headerIn.value
                        translationY = (1f - headerIn.value) * with(density) { 16.dp.toPx() }
                    },
                contentAlignment = Alignment.Center,
            ) {
                UpdateHeaderArt(accent = accent, onAccent = onAccent)
                if (headerImage != null) {
                    coil3.compose.AsyncImage(
                        model = headerImage,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp),
            ) {
                Text(
                    text = "Music Paglu $version",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.W700),
                    color = contentColor,
                )
                Text(
                    text = when (state) {
                        is AppUpdateChecker.DownloadState.Downloading ->
                            stringResource(R.string.update_downloading_body, version)
                        is AppUpdateChecker.DownloadState.Ready ->
                            stringResource(R.string.update_ready_body, version)
                        is AppUpdateChecker.DownloadState.Failed ->
                            stringResource(R.string.update_failed_body, version)
                        else ->
                            stringResource(R.string.update_new_version_body)
                    },
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.75f),
                )
                val downloading = state as? AppUpdateChecker.DownloadState.Downloading
                if (downloading != null || state is AppUpdateChecker.DownloadState.Failed) {
                    Box(
                        Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth()
                            .height(DOWNLOAD_ROW_HEIGHT)
                            .clip(RoundedCornerShape(DOWNLOAD_ROW_HEIGHT / 2))
                            .background(contentColor.copy(alpha = 0.14f)),
                    ) {
                        if (downloading != null && downloading.fraction > 0f) {
                            Box(
                                Modifier
                                    .fillMaxWidth(downloading.fraction)
                                    .height(DOWNLOAD_ROW_HEIGHT)
                                    .clip(RoundedCornerShape(DOWNLOAD_ROW_HEIGHT / 2))
                                    .background(accent),
                            )
                        }
                    }
                }
                if (state is AppUpdateChecker.DownloadState.Failed) {
                    Text(
                        text = (state as AppUpdateChecker.DownloadState.Failed).message,
                        modifier = Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                // The release's notes, as Markdown: GitHub release bodies lean on
                // headings, lists and bold, and those are the point of reading them.
                if (!notes.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.update_changelog),
                        modifier = Modifier.padding(top = 14.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .heightIn(max = NOTES_MAX_HEIGHT)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        CompositionLocalProvider(LocalContentColor provides contentColor) {
                            RichText(style = RichTextStyle.Default) {
                                Markdown(notes)
                            }
                        }
                    }
                }
            }
            // The choices, as full-width pills: the one to do in the accent,
            // Later quieter, Skip quieter still.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val later = stringResource(R.string.later)
                when (state) {
                    is AppUpdateChecker.DownloadState.Downloading -> {
                        UpdateButton(stringResource(R.string.cancel), UpdateButtonKind.TONAL, accent, onAccent, contentColor, onCancelDownload)
                    }
                    is AppUpdateChecker.DownloadState.Ready -> {
                        UpdateButton(stringResource(R.string.install_now), UpdateButtonKind.FILLED, accent, onAccent, contentColor, onInstall)
                        UpdateButton(later, UpdateButtonKind.TONAL, accent, onAccent, contentColor) { close(onDismiss) }
                    }
                    is AppUpdateChecker.DownloadState.Failed -> {
                        UpdateButton(stringResource(R.string.try_again), UpdateButtonKind.FILLED, accent, onAccent, contentColor, onDownload)
                        UpdateButton(stringResource(R.string.open_releases_page), UpdateButtonKind.TONAL, accent, onAccent, contentColor, onOpenReleasePage)
                    }
                    else -> {
                        UpdateButton(stringResource(R.string.download_now), UpdateButtonKind.FILLED, accent, onAccent, contentColor, onDownload)
                        UpdateButton(later, UpdateButtonKind.TONAL, accent, onAccent, contentColor) { close(onDismiss) }
                        if (onSkip != null) {
                            UpdateButton(stringResource(R.string.skip_this_update), UpdateButtonKind.TEXT, accent, onAccent, contentColor) {
                                close(onSkip)
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

/** How an update notice's button is drawn: the one to do, a quieter one, or words alone. */
private enum class UpdateButtonKind { FILLED, TONAL, TEXT }

/**
 * A full-width pill on the update notice, which gives a little under the
 * finger (down to 96%) and springs back.
 */
@Composable
private fun UpdateButton(
    label: String,
    kind: UpdateButtonKind,
    accent: Color,
    onAccent: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = 600f),
        label = "updateButtonPress",
    )
    val fill = when (kind) {
        UpdateButtonKind.FILLED -> accent
        UpdateButtonKind.TONAL -> contentColor.copy(alpha = 0.10f)
        UpdateButtonKind.TEXT -> Color.Transparent
    }
    val ink = when (kind) {
        UpdateButtonKind.FILLED -> onAccent
        UpdateButtonKind.TONAL -> contentColor
        UpdateButtonKind.TEXT -> contentColor.copy(alpha = 0.7f)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(UPDATE_BUTTON_HEIGHT)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .background(fill)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (kind == UpdateButtonKind.FILLED) FontWeight.W700 else FontWeight.W500),
            color = ink,
        )
    }
}

/**
 * The notice's own picture where the release has none: Dial's mark, the grid
 * of squares, in white on the app's accent, the accent darkening toward the
 * foot.
 */
@Composable
private fun UpdateHeaderArt(accent: Color, onAccent: Color) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(accent, androidx.compose.ui.graphics.lerp(accent, Color.Black, 0.45f)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        SquareLogo(modifier = Modifier.height(72.dp), color = onAccent)
    }
}

private val UPDATE_WIDTH = 380.dp
private val UPDATE_CORNER = 28.dp
private val UPDATE_BUTTON_HEIGHT = 48.dp
private const val UPDATE_HEADER_DELAY_MS = 120L
private const val UPDATE_EXIT_MS = 220

/**
 * Full-bleed action row. Tinted rather than filled, so the two read as equals
 * in weight and only the font differentiates the default action — the alert's
 * whole point is that neither choice is a trap.
 *
 * [destructive] is the one exception to that: an action that deletes something
 * is red in this lineage, because the point there *is* to break the symmetry.
 * It stays a plain row rather than a filled button, so it reads as a warning
 * and not as the thing to press.
 */
@Composable
internal fun AlertAction(
    label: String,
    emphasised: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ACTION_HEIGHT)
            // iOS washes the whole row instead of drawing a ripple inside it.
            .background(
                if (pressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f) else Color.Transparent,
            )
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = interactionSource,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                fontWeight = if (emphasised) FontWeight.W600 else FontWeight.W400,
            ),
            color = (if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                .copy(alpha = if (enabled) 1f else 0.4f),
        )
    }
}

/** Hairline separator — [HorizontalDivider][androidx.compose.material3.HorizontalDivider]'s 1dp reads as a bar at this scale. */
@Composable
internal fun AlertRule(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
    )
}
