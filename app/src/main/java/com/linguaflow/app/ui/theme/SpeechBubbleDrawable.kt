package com.linguaflow.app.ui.theme

import android.graphics.*
import android.graphics.drawable.Drawable

/**
 * Lời của robot: một viên kính nằm cạnh robot.
 */
class SpeechBubbleDrawable(
    private val fillColor: Int = Color.WHITE,
    @Suppress("UNUSED_PARAMETER") borderColor: Int = Color.parseColor("#CBD5E1"),
    private val cornerPx: Float,
    private val tailOnLeft: Boolean = true
) : Drawable() {

    private val box = RectF()
    private val dark = Color.luminance(fillColor) < 0.5f

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        // Chừa chỗ phía robot để lời nói không chạm vào robot
        val gap = cornerPx * 0.40f
        box.set(b.left + (if (tailOnLeft) gap else 0f), b.top.toFloat(), b.right.toFloat(), b.bottom - (if (tailOnLeft) 0f else gap))
        val d = cornerPx / 20f
        ToyCardDrawable.card(canvas, LiquidScene.hostOf(this), box, cornerPx * 1.25f, d.coerceAtLeast(1f), dark)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
