package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.data.settings.ThermalGuard
import kotlinx.coroutines.launch

/**
 * Small elastic top capsule for Settings: pops down with bouncy spring physics
 * when pulled/swiped down, reflecting active theme & thermal state.
 */
@Composable
fun SettingsElasticCapsule(
    title: String = "Music Paglu",
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val pullOffset = remember { Animatable(0f) }
    val throttled by ThermalGuard.throttled.collectAsState()
    val scheme = MaterialTheme.colorScheme

    val stretch = (pullOffset.value / 140f).coerceIn(0f, 0.35f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 6.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            pullOffset.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            )
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            val next = (pullOffset.value + dragAmount).coerceIn(0f, 96f)
                            pullOffset.snapTo(next)
                        }
                    },
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Row(
            modifier = Modifier
                .graphicsLayer {
                    translationY = pullOffset.value * 0.45f
                    scaleX = 1f + stretch * 0.25f
                    scaleY = 1f + stretch * 0.45f
                }
                .clip(RoundedCornerShape(50))
                .background(scheme.surfaceContainerHighest.copy(alpha = 0.92f))
                .padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(scheme.primary),
            )
            Text(
                text = if (throttled) "$title · Eco" else title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
            )
        }
    }
}
