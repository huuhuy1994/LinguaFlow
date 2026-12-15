package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

/**
 * LinguaFlow Kids v8.3 — Real 2.5D Concert Theater Stage View:
 * Draws `bg_theater_stage.webp` (crimson velvet curtains, warm golden spotlights, starry backdrop,
 * hanging moon/stars, musical notes, and golden-oak stage floor) inside a crisp rounded frame.
 */
class TheaterStageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val clipPath = Path()
    private val srcRect = Rect()
    private val dstRect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val d = resources.displayMetrics.density
        val corner = 24f * d
        dstRect.set(0f, 0f, w, h)

        clipPath.reset()
        clipPath.addRoundRect(dstRect, corner, corner, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clipPath)

        val bmp = ArtBitmapCache.getScenicBitmap(context, "bg_theater_stage")
        if (bmp != null) {
            val bw = bmp.width.toFloat(); val bh = bmp.height.toFloat()
            val scale = maxOf(w / bw, h / bh)
            val cw = w / scale; val ch = h / scale
            val l = ((bw - cw) * 0.5f).toInt().coerceAtLeast(0)
            val t = ((bh - ch) * 0.5f).toInt().coerceAtLeast(0)
            srcRect.set(l, t, (l + cw).toInt().coerceAtMost(bmp.width), (t + ch).toInt().coerceAtMost(bmp.height))
            canvas.drawBitmap(bmp, srcRect, dstRect, bmpPaint)
        } else {
            fallbackPaint.shader = LinearGradient(0f, 0f, 0f, h, Color.parseColor("#312E81"), Color.parseColor("#4C1D95"), Shader.TileMode.CLAMP)
            canvas.drawRect(dstRect, fallbackPaint)
            fallbackPaint.shader = null
        }

        canvas.restore()

        borderPaint.strokeWidth = 2.2f * d
        borderPaint.color = Color.argb(200, 253, 224, 71)
        canvas.drawRoundRect(dstRect, corner, corner, borderPaint)
    }
}
