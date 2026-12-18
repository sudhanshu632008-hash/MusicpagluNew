package com.sudhanshu.musicpaglu.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import com.sudhanshu.musicpaglu.R

/**
 * The splash's logo animation, drawn by the app itself.
 *
 * A start from a widget gets a plain splash from the system: its colour and
 * no logo, so the screen stayed black until the app let go and the lit logo
 * came on all at once (see [LaunchWipeView]). Where the app knows it was
 * started that way, it lays this over its window in the first frame instead:
 * the same black or white ground and the same squares building themselves
 * (`drawable/splash_logo`), centred as the system centres its icon. It goes
 * once the app is ready and the animation has played through, by the same
 * sweep as the system splash's, which takes over with the logo lit, so the
 * two starts end alike.
 *
 * Touches pass through: it is never clickable.
 */
class LaunchLogoView(context: Context, private val dark: Boolean) : View(context) {
    private val logo: Drawable? =
        context.getDrawable(if (dark) R.drawable.splash_logo else R.drawable.splash_logo_light)?.mutate()
    private var attachedAt = 0L

    /** When the dim logo began to fade in, and when the squares began to build. */
    private var shownAt = 0L
    private var startedAt = 0L
    private var leaving = false

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attachedAt = SystemClock.uptimeMillis()
        postOnAnimation(::checkReady)
    }

    /**
     * The animation starts here, when the system's own splash lets go and this
     * is first to be seen: the window is drawn well before that, behind the
     * system's splash and the transition that opens the app, and an animation
     * started at the first draw would be half over by the time anyone saw it.
     */
    fun begin() {
        if (shownAt != 0L) return
        shownAt = SystemClock.uptimeMillis()
        logo?.alpha = 0
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(if (dark) Color.BLACK else Color.WHITE)
        if (shownAt == 0L) return
        // The dim logo fades in first, then the squares build themselves.
        val now = SystemClock.uptimeMillis()
        val fade = ((now - shownAt) / FADE_IN_MS.toFloat()).coerceIn(0f, 1f)
        logo?.alpha = (255 * fade).toInt()
        if (fade < 1f) {
            postInvalidateOnAnimation()
        } else if (startedAt == 0L) {
            startedAt = now
            (logo as? Animatable)?.start()
        }
        val half = (LOGO_DP * resources.displayMetrics.density / 2f).toInt()
        val cx = width / 2
        val cy = height / 2
        logo?.let {
            it.bounds = Rect(cx - half, cy - half, cx + half, cy + half)
            it.draw(canvas)
        }
    }

    private fun checkReady() {
        if (leaving || !isAttachedToWindow) return
        // The system's splash should have let go long since: do not wait on it forever.
        if (startedAt == 0L) {
            if (shownAt == 0L && SystemClock.uptimeMillis() - attachedAt > SPLASH_WAIT_MS) begin()
            postOnAnimation(::checkReady)
            return
        }
        val shown = SystemClock.uptimeMillis() - startedAt
        val ready = LaunchGate.open && shown >= LaunchGate.ANIMATION_MS
        if (!ready && shown < LaunchGate.MAX_HOLD_MS) {
            postOnAnimation(::checkReady)
            return
        }
        leaving = true
        val root = parent as? ViewGroup ?: return
        // The wipe draws the same ground and the lit logo, then this goes.
        LaunchWipeView(context, dark).runOver(root, null) { root.removeView(this) }
    }

    private companion object {
        /** The splash icon's box when it has no icon background. */
        const val LOGO_DP = 288f

        /** How long the dim logo takes to fade in before the squares start to build. */
        const val FADE_IN_MS = 200L

        /** The longest to wait for the system's splash to let go before the logo starts anyway. */
        const val SPLASH_WAIT_MS = 3_000L
    }
}
