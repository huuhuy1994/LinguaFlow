package com.linguaflow.app.ui.theme

import android.graphics.*
import android.graphics.drawable.Drawable

/**
 * Tactile 3D Toy-Block Card / Button (v9.0):
 * - Chunky 3D colored bottom extruded base (depthPx) + contact shadow
 * - Top-edge specular sun-bevel highlight + crisp inner rim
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

    private val shadowRect = RectF()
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

        // 0. Soft ambient ground shadow underneath extruded 3D block
        shadowRect.set(b.left + inset + 2f, b.top + depthPx + 2f, b.right - inset - 2f, b.bottom.toFloat())
        fillPaint.shader = null
        fillPaint.color = Color.argb(34, 15, 23, 52)
        canvas.drawRoundRect(shadowRect, cornerRadiusPx, cornerRadiusPx, fillPaint)

        // 1. Chunky 3D Extruded Bottom Lip Base
        lipRect.set(b.left + inset, b.top + depthPx * 0.72f, b.right - inset, (b.bottom - 2f).coerceAtLeast(b.top + depthPx))
        fillPaint.color = lipColor
        canvas.drawRoundRect(lipRect, cornerRadiusPx, cornerRadiusPx, fillPaint)

        // 2. Main Raised Glossy Face
        faceRect.set(b.left + inset, b.top + inset, b.right - inset, (b.bottom - depthPx - 1f).coerceAtLeast(b.top + inset + 2f))
        fillPaint.shader = LinearGradient(
            faceRect.left, faceRect.top, faceRect.left, faceRect.bottom,
            faceTop, faceBottom, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(faceRect, cornerRadiusPx, cornerRadiusPx, fillPaint)
        fillPaint.shader = null

        // 3. Top Specular Sun-Bevel Highlight Strip
        val fh = faceRect.height()
        if (fh >= 26f) {
            val glossH = (fh * 0.14f).coerceIn(3.5f, 11f)
            glossRect.set(
                faceRect.left + cornerRadiusPx * 0.58f,
                faceRect.top + strokePx * 1.5f,
                faceRect.right - cornerRadiusPx * 0.58f,
                faceRect.top + strokePx * 1.5f + glossH
            )
            if (glossRect.width() > 14f) {
                fillPaint.color = Color.argb(72, 255, 255, 255)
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
