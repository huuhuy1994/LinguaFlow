package com.linguaflow.app.ui.theme

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import com.linguaflow.app.core.profile.ProfileManager

/**
 * 120Hz Storybook 3D Tactile Toy-Block Touch Feedback:
 * - Presses physically down by 4.5dp (scale 0.965 -> 1.0) into the 3D extruded base,
 *   then rebounds with a playful spring overshoot on release!
 */
object GlassTouchHelper {
    private val springBack = OvershootInterpolator(1.6f)

    @SuppressLint("ClickableViewAccessibility")
    fun attachSpring(view: View) {
        view.setOnTouchListener { v, event ->
            val d = v.resources.displayMetrics.density
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (ProfileManager.hapticEnabled) {
                        try { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) } catch (_: Throwable) {}
                    }
                    v.animate()
                        .translationY(4.2f * d)
                        .scaleX(0.965f)
                        .scaleY(0.965f)
                        .setDuration(60L)
                        .start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate()
                        .translationY(0f)
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .setInterpolator(springBack)
                        .setDuration(160L)
                        .start()
                }
            }
            false
        }
    }
}
