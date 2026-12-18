package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.canvas.AnimatedArtKind
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.ui.components.IosSwitch
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The animated cover, Spotify Canvas and music video switches under
 * Appearance › Animated cover art, listed in priority order: the first one a
 * song has is what the player shows. A kind is moved by dragging the handle
 * on its left; let go, it glides into its place.
 */
@Composable
internal fun AnimatedArtPriorityRows() {
    val prefs by AppSettings.animatedArt.collectAsStateWithLifecycle()
    // The gesture outlives a change of the settings: it reads them fresh.
    val currentPrefs by rememberUpdatedState(prefs)
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    // The order while a row is held; the saved one at any other time.
    var dragged by remember { mutableStateOf<AnimatedArtKind?>(null) }
    var held by remember { mutableStateOf(prefs.order) }
    val order = if (dragged != null) held else prefs.order
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var startIndex by remember { mutableIntStateOf(0) }
    var pitchPx by remember { mutableFloatStateOf(1f) }
    // The row let go, while it glides the rest of the way into its slot.
    var settling by remember { mutableStateOf<AnimatedArtKind?>(null) }
    val settle = remember { Animatable(0f) }

    Column(Modifier.fillMaxWidth()) {
        order.forEachIndexed { index, kind ->
            // Keyed on the kind, so its handle's gesture follows it from slot
            // to slot as the others move round it, instead of restarting.
            key(kind) {
                val on = prefs.allows(kind)
                val isDragged = kind == dragged
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragged || kind == settling) 1f else 0f)
                        .onSizeChanged { pitchPx = it.height.toFloat().coerceAtLeast(1f) }
                        .graphicsLayer {
                            // The row stays under the finger: where it was
                            // picked up, plus the drag, less what the swaps
                            // have moved its slot already.
                            translationY = when (kind) {
                                dragged -> totalDrag - (held.indexOf(kind) - startIndex) * pitchPx
                                settling -> settle.value
                                else -> 0f
                            }
                            val lift = if (isDragged) 1.02f else 1f
                            scaleX = lift
                            scaleY = lift
                        }
                        .clickable { AppSettings.setAnimatedArt(prefs.withEnabled(kind, !on)) }
                        .padding(start = ROW_INSET - 8.dp, end = ROW_INSET, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = stringResource(R.string.drag_to_reorder),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDragged) 1f else 0.6f),
                        modifier = Modifier
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = {
                                        haptics.play(Haptic.Expand)
                                        scope.launch { settle.snapTo(0f) }
                                        settling = null
                                        held = currentPrefs.order
                                        startIndex = held.indexOf(kind)
                                        totalDrag = 0f
                                        dragged = kind
                                    },
                                    onDrag = { change, delta ->
                                        change.consume()
                                        totalDrag += delta.y
                                        val from = held.indexOf(kind)
                                        val to = (startIndex + (totalDrag / pitchPx).roundToInt())
                                            .coerceIn(0, held.lastIndex)
                                        if (to != from) {
                                            held = held.toMutableList().apply { add(to, removeAt(from)) }
                                            haptics.play(Haptic.Tap)
                                        }
                                    },
                                    onDragEnd = {
                                        // From where it is let go into its slot.
                                        val rest = totalDrag - (held.indexOf(kind) - startIndex) * pitchPx
                                        AppSettings.setAnimatedArt(currentPrefs.copy(order = held))
                                        dragged = null
                                        totalDrag = 0f
                                        settling = kind
                                        scope.launch {
                                            settle.snapTo(rest)
                                            settle.animateTo(0f, tween(220))
                                            if (settling == kind) settling = null
                                        }
                                    },
                                    onDragCancel = {
                                        dragged = null
                                        totalDrag = 0f
                                    },
                                )
                            }
                            .padding(8.dp)
                            .size(22.dp),
                    )
                    Text(
                        text = "${index + 1}.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                        Text(
                            text = stringResource(kind.label),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = if (on) 1f else 0.5f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(kind.detail),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    IosSwitch(
                        checked = on,
                        onCheckedChange = { AppSettings.setAnimatedArt(prefs.withEnabled(kind, it)) },
                    )
                }
            }
        }
        Spacer(Modifier.size(8.dp))
    }
}

private val AnimatedArtKind.label: Int
    get() = when (this) {
        AnimatedArtKind.ANIMATED_COVER -> R.string.animated_art_cover
        AnimatedArtKind.CANVAS -> R.string.animated_art_canvas
        AnimatedArtKind.MUSIC_VIDEO -> R.string.animated_art_music_video
    }

private val AnimatedArtKind.detail: Int
    get() = when (this) {
        AnimatedArtKind.ANIMATED_COVER -> R.string.animated_art_cover_detail
        AnimatedArtKind.CANVAS -> R.string.animated_art_canvas_detail
        AnimatedArtKind.MUSIC_VIDEO -> R.string.animated_art_music_video_detail
    }
