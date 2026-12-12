package com.linguaflow.app.ui.theme

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

class FrostedGlassDrawable(
    private val fillTop: Int,
    private val fillBottom: Int,
    private val rimStart: Int,
    private val rimEnd: Int,
    private val cornerRadiusPx: Float,
    private val strokePx: Float
) : Drawable() {

    private val rect = RectF()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val inset = strokePx * 0.6f
        rect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset)

        fillPaint.shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, fillTop, fillBottom, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint)

        sheenPaint.shader = LinearGradient(
            rect.left, rect.top, rect.left + rect.width() * 0.55f, rect.top + rect.height() * 0.45f,
            Color.argb(46, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, sheenPaint)

        rimPaint.shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, rimStart, rimEnd, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, rimPaint)
    }

    override fun setAlpha(alpha: Int) { fillPaint.alpha = alpha; rimPaint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { fillPaint.colorFilter = colorFilter; rimPaint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
