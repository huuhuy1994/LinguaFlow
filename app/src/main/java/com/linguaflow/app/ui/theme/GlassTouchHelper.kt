package com.linguaflow.app.ui.theme

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View

/**
 * Flagship 120Hz ColorOS 17 Liquid Glass Spring Touch Feedback (scale 0.96 -> 1.0 + 70ms specular brightness pulse).
 */
object GlassTouchHelper {
    @SuppressLint("ClickableViewAccessibility")
    fun attachSpring(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().scaleX(0.96f).scaleY(0.96f).alpha(0.90f).setDuration(70L).start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f).setDuration(110L).start()
                }
            }
            false
        }
    }
}
