package com.linguaflow.app.ui.common

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.os.Handler
import android.os.Looper
import android.view.View

/**
 * Zero-Clutter Polish #1:
 * If a young child hesitates for ~5 seconds without tapping, gently breathes/pulses the primary
 * action view and triggers a warm Vietnamese voice nudge so pre-readers never get stuck.
 */
class IdleVoiceHintController(
    private val delayMs: Long = 5200L,
    private val onHintFire: () -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private var pulseTarget: View? = null
    private var active = false
    private var firedOnce = false

    private val hintTask = Runnable {
        if (!active || firedOnce) return@Runnable
        firedOnce = true
        pulseTarget?.let { v ->
            val sx = ObjectAnimator.ofFloat(v, "scaleX", 1f, 1.055f, 1f).setDuration(680L)
            val sy = ObjectAnimator.ofFloat(v, "scaleY", 1f, 1.055f, 1f).setDuration(680L)
            AnimatorSet().apply { playTogether(sx, sy); start() }
        }
        onHintFire()
    }

    fun arm(targetView: View? = null) {
        pulseTarget = targetView
        active = true
        firedOnce = false
        handler.removeCallbacks(hintTask)
        handler.postDelayed(hintTask, delayMs)
    }

    fun noteUserInteraction() {
        if (!active) return
        handler.removeCallbacks(hintTask)
        if (!firedOnce) {
            handler.postDelayed(hintTask, delayMs)
        }
    }

    fun cancel() {
        active = false
        handler.removeCallbacks(hintTask)
        pulseTarget = null
    }
}
