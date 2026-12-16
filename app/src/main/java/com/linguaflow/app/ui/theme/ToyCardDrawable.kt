package com.linguaflow.app.ui.theme

import android.graphics.*
import android.graphics.drawable.Drawable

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
        val bw = b.width().toFloat()
        val bh = b.height().toFloat()
        if (bw <= 0f || bh <= 0f) return
        val inset = strokePx * 0.5f

        val effDepth = depthPx.coerceAtMost(bh * 0.16f).coerceAtLeast(2f)
        val effCorner = cornerRadiusPx.coerceAtMost((bh - effDepth) * 0.48f)

        shadowRect.set(b.left + inset + 1.5f, b.top + effDepth + 1.5f, b.right - inset - 1.5f, b.bottom.toFloat())
        fillPaint.shader = null
        fillPaint.color = Color.argb(30, 15, 23, 52)
        canvas.drawRoundRect(shadowRect, effCorner, effCorner, fillPaint)

        lipRect.set(b.left + inset, b.top + effDepth * 0.72f, b.right - inset, (b.bottom - 1.5f).coerceAtLeast(b.top + effDepth))
        fillPaint.color = lipColor
        canvas.drawRoundRect(lipRect, effCorner, effCorner, fillPaint)

        faceRect.set(b.left + inset, b.top + inset, b.right - inset, (b.bottom - effDepth - 1f).coerceAtLeast(b.top + inset + 2f))
        fillPaint.shader = LinearGradient(
            faceRect.left, faceRect.top, faceRect.left, faceRect.bottom,
            faceTop, faceBottom, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(faceRect, effCorner, effCorner, fillPaint)
        fillPaint.shader = null

        val fh = faceRect.height()
        if (fh >= 26f) {
            val glossH = (fh * 0.13f).coerceIn(3f, 9.5f)
            glossRect.set(
                faceRect.left + effCorner * 0.58f,
                faceRect.top + strokePx * 1.4f,
                faceRect.right - effCorner * 0.58f,
                faceRect.top + strokePx * 1.4f + glossH
            )
            if (glossRect.width() > 12f) {
                fillPaint.color = Color.argb(68, 255, 255, 255)
                canvas.drawRoundRect(glossRect, glossH * 0.5f, glossH * 0.5f, fillPaint)
            }
        }

        strokePaint.color = borderColor
        canvas.drawRoundRect(faceRect, effCorner, effCorner, strokePaint)
    }

    override fun setAlpha(alpha: Int) { fillPaint.alpha = alpha; strokePaint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { fillPaint.colorFilter = colorFilter; strokePaint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
