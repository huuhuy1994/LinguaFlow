package com.linguaflow.app.ui.theme

import android.graphics.*
import android.graphics.drawable.Drawable

/**
 * Tactile 3D Storybook Kids Card / Button (Duolingo / Lingokids style):
 * - Raised 3D colored bottom lip (depthPx) so every card feels joyful & pressable
 * - Crisp rounded body with soft top specular highlight
 * - Clean border stroke for effortless readability on bright pastel backgrounds
 */
class ToyCardDrawable(
    private val faceTop: Int,
    private val faceBottom: Int,
    private val lipColor: Int,
    private val borderColor: Int,
    private val cornerRadiusPx: Float,
    private val depthPx: Float,
    private val strokePx: Float
) : Drawable() {

    private val lipRect = RectF()
    private val faceRect = RectF()
    private val glossRect = RectF()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val inset = strokePx * 0.5f

        // 1. 3D Bottom Lip Base
        lipRect.set(b.left + inset, b.top + depthPx, b.right - inset, b.bottom - inset)
        fillPaint.shader = null
        fillPaint.color = lipColor
        canvas.drawRoundRect(lipRect, cornerRadiusPx, cornerRadiusPx, fillPaint)

        // 2. Main Raised Face
        faceRect.set(b.left + inset, b.top + inset, b.right - inset, (b.bottom - depthPx).coerceAtLeast(b.top + inset + 2f))
        fillPaint.shader = LinearGradient(
            faceRect.left, faceRect.top, faceRect.left, faceRect.bottom,
            faceTop, faceBottom, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(faceRect, cornerRadiusPx, cornerRadiusPx, fillPaint)
        fillPaint.shader = null

        // 3. Soft Top Specular Gloss Pill
        glossRect.set(
            faceRect.left + cornerRadiusPx * 0.45f,
            faceRect.top + strokePx * 1.4f,
            faceRect.right - cornerRadiusPx * 0.45f,
            faceRect.top + faceRect.height() * 0.24f
        )
        if (glossRect.width() > 8f && glossRect.height() > 4f) {
            fillPaint.color = Color.argb(48, 255, 255, 255)
            canvas.drawRoundRect(glossRect, glossRect.height() * 0.5f, glossRect.height() * 0.5f, fillPaint)
        }

        // 4. Crisp Rim Border
        strokePaint.color = borderColor
        canvas.drawRoundRect(faceRect, cornerRadiusPx, cornerRadiusPx, strokePaint)
    }

    override fun setAlpha(alpha: Int) { fillPaint.alpha = alpha; strokePaint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { fillPaint.colorFilter = colorFilter; strokePaint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
