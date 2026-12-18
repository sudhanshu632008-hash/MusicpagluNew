package com.sudhanshu.musicpaglu.data.settings

import android.content.Context
import android.os.Build
import android.os.PowerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors device thermal status (API 29+) and provides adaptive frame/blur
 * pacing so animations stay fluid without overheating during long playback.
 */
object ThermalGuard {
    private val _throttled = MutableStateFlow(false)
    val throttled: StateFlow<Boolean> = _throttled.asStateFlow()

    fun refresh(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            _throttled.value = false
            return
        }
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        val status = runCatching { pm.currentThermalStatus }.getOrDefault(PowerManager.THERMAL_STATUS_NONE)
        _throttled.value = status >= PowerManager.THERMAL_STATUS_MODERATE
    }

    fun ambientStepMs(baseMs: Long = 220L): Long =
        if (_throttled.value) maxOf(baseMs * 2L, 450L) else baseMs

    fun glassScale(baseScale: Float): Float =
        if (_throttled.value) (baseScale * 0.65f).coerceAtLeast(0.25f) else baseScale
}
