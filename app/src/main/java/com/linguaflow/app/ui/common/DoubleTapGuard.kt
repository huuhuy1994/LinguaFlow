package com.linguaflow.app.ui.common

import android.os.SystemClock

/**
 * Zero-Clutter Polish #4:
 * Prevents accidental rapid double-taps (within 300ms) from skipping words or questions.
 */
class DoubleTapGuard(private val minIntervalMs: Long = 320L) {
    private var lastClickMs = 0L

    fun allow(): Boolean {
        val now = SystemClock.uptimeMillis()
        if (now - lastClickMs < minIntervalMs) return false
        lastClickMs = now
        return true
    }
}
