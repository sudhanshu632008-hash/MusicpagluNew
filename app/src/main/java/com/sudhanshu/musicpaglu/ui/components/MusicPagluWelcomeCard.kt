package com.sudhanshu.musicpaglu.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.ThermalGuard
import com.sudhanshu.musicpaglu.data.stats.ListeningStats
import com.sudhanshu.musicpaglu.data.stats.StoredBucket
import kotlinx.coroutines.delay

object MusicPagluWelcomeStore {
    private const val PREFS = "musicpaglu_welcome"
    private const val KEY_USER_NAME = "listener_name"
    private const val KEY_DISMISSED = "welcome_dismissed"

    fun savedName(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_USER_NAME, "").orEmpty()

    fun isDismissed(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_DISMISSED, false)

    fun saveNameAndDismiss(context: Context, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_NAME, name.trim().take(28))
            .putBoolean(KEY_DISMISSED, true)
            .apply()
    }
}

@Composable
fun MusicPagluWelcomeCard(
    visible: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reduceAnim by AppSettings.reduceAnimation.collectAsState()
    val ambientOn by CustomizationSettings.ambientBackground.collectAsState()
    val throttled by ThermalGuard.throttled.collectAsState()
    var showCard by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf(MusicPagluWelcomeStore.savedName(context)) }

    LaunchedEffect(visible) {
        if (visible) {
            delay(if (reduceAnim) 40L else 180L)
            showCard = true
        } else {
            showCard = false
        }
    }

    val buckets by produceState<List<StoredBucket>>(initialValue = emptyList(), key1 = visible) {
        if (visible) {
            value = runCatching { ListeningStats.exportAll() }.getOrDefault(emptyList())
        }
    }
    val totalPlays = buckets.sumOf { it.totalPlays }
    val monthsCount = buckets.size

    val scheme = MaterialTheme.colorScheme
    val cardBg = if (ambientOn && !throttled) {
        Brush.verticalGradient(
            listOf(
                scheme.surfaceContainerHigh.copy(alpha = 0.94f),
                scheme.surfaceContainer.copy(alpha = 0.97f),
            ),
        )
    } else {
        Brush.verticalGradient(listOf(scheme.surfaceContainerHigh, scheme.surfaceContainer))
    }

    AnimatedVisibility(
        visible = visible && showCard,
        enter = if (reduceAnim) fadeIn() else fadeIn() + scaleIn(
            initialScale = 0.92f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        ),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background.copy(alpha = 0.72f))
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = scheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cardBg)
                    .border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(28.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = if (nameInput.isBlank()) "Welcome to Music Paglu" else "Hey, ${nameInput.trim()}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "Your listening profile, stats & visual theme in one place.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatPill(label = "Plays", value = totalPlays.toString(), modifier = Modifier.weight(1f))
                        StatPill(label = "Months", value = monthsCount.toString(), modifier = Modifier.weight(1f))
                        StatPill(label = "Thermal", value = if (throttled) "Eco" else "Smooth", modifier = Modifier.weight(1f))
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        label = { Text("Your Name") },
                        placeholder = { Text("Sudhanshu") },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = {
                            MusicPagluWelcomeStore.saveNameAndDismiss(context, nameInput)
                            onContinue()
                        }) {
                            Text("Skip")
                        }
                        Button(onClick = {
                            MusicPagluWelcomeStore.saveNameAndDismiss(context, nameInput)
                            onContinue()
                        }) {
                            Text("Continue")
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerHighest.copy(alpha = 0.7f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = scheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
    }
}
