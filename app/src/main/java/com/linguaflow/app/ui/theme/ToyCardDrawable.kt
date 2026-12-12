package com.linguaflow.app.ui.theme

import android.graphics.*
import android.graphics.drawable.Drawable

/**
 * Tactile 3D Storybook Kids Card / Button (v5.1):
 * - Raised 3D colored bottom lip (depthPx)
 * - Clean specular top-edge sheen (strictly capped so tall cards NEVER get a giant floating oval blob!)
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

        // 3. Subtle top specular strip ONLY on compact buttons/pills (height <= 220px), strictly capped at <= 10px!
        val fh = faceRect.height()
        if (fh in 28f..220f) {
            val glossH = (fh * 0.14f).coerceIn(3f, 10f)
            glossRect.set(
                faceRect.left + cornerRadiusPx * 0.65f,
                faceRect.top + strokePx * 1.6f,
                faceRect.right - cornerRadiusPx * 0.65f,
                faceRect.top + strokePx * 1.6f + glossH
            )
            if (glossRect.width() > 14f) {
                fillPaint.color = Color.argb(38, 255, 255, 255)
                canvas.drawRoundRect(glossRect, glossH * 0.5f, glossH * 0.5f, fillPaint)
            }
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
