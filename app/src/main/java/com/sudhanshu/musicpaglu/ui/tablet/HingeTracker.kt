package com.sudhanshu.musicpaglu.ui.tablet

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

/**
 * The hinge of a foldable opened out, where it runs top to bottom and splits
 * the window in two ([FoldingFeature.isSeparating]), in dp from the window's
 * left; null on anything else (a tablet, a phone, a foldable folded or held
 * as a laptop with the hinge across). Follows the device as it is folded and
 * turned.
 */
@Composable
fun rememberSeparatingHinge(): HingeSpan? {
    val context = LocalContext.current
    val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
        .filterIsInstance<Activity>()
        .firstOrNull() ?: return null
    val density = LocalDensity.current
    val hinge by produceState<HingeSpan?>(initialValue = null, activity, density) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { info ->
            value = info.displayFeatures
                .filterIsInstance<FoldingFeature>()
                .firstOrNull { it.isSeparating && it.orientation == FoldingFeature.Orientation.VERTICAL }
                ?.let { fold ->
                    with(density) { HingeSpan(start = fold.bounds.left.toDp(), end = fold.bounds.right.toDp()) }
                }
        }
    }
    return hinge
}
