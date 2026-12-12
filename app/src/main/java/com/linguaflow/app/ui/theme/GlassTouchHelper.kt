package com.linguaflow.app.ui.theme

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import com.linguaflow.app.core.profile.ProfileManager

/**
 * 120Hz Storybook 3D Tactile Spring Touch Feedback (scale 0.96 -> 1.0 + optional crisp haptic tap).
 */
object GlassTouchHelper {
    @SuppressLint("ClickableViewAccessibility")
    fun attachSpring(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (ProfileManager.hapticEnabled) {
                        try { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) } catch (_: Throwable) {}
                    }
                    v.animate().scaleX(0.96f).scaleY(0.96f).alpha(0.92f).setDuration(65L).start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f).setDuration(110L).start()
                }
            }
            false
        }
    }
}
