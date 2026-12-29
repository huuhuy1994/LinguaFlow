package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

/**
 * LinguaFlow Kids v8.3 — Crisp CenterCrop 2.5D Storybook Scenic Backdrop View:
 * Draws any bundled scenic WebP (bg_pet_garden, bg_topic_map, bg_scene_*, bg_certificate_frame)
 * with optional rounded clipping and gentle dark-mode veil.
 */
class ScenicBackdropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var scenicKey: String = ""
    private var cornerDp: Float = 0f
    private var darkVeil: Boolean = false
    private val clipPath = Path()
    private val rect = RectF()
    private val srcRect = Rect()
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    fun setScenic(key: String, cornerRadiusDp: Float = 0f, isDark: Boolean = false) {
        scenicKey = key
        cornerDp = cornerRadiusDp
        darkVeil = isDark
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val d = resources.displayMetrics.density
        val r = cornerDp * d
        rect.set(0f, 0f, w, h)

        val save = canvas.save()
        if (r > 0f) {
            clipPath.reset()
            clipPath.addRoundRect(rect, r, r, Path.Direction.CW)
            canvas.clipPath(clipPath)
        }

        val bmp = if (scenicKey.isNotEmpty()) ArtBitmapCache.getScenicBitmap(context, scenicKey) else null
        if (bmp != null) {
            // CenterCrop calculation
            val bw = bmp.width.toFloat(); val bh = bmp.height.toFloat()
            val scale = maxOf(w / bw, h / bh)
            val cropW = w / scale; val cropH = h / scale
            val left = ((bw - cropW) * 0.5f).toInt().coerceAtLeast(0)
            val top = ((bh - cropH) * 0.5f).toInt().coerceAtLeast(0)
            srcRect.set(left, top, (left + cropW).toInt().coerceAtMost(bmp.width), (top + cropH).toInt().coerceAtMost(bmp.height))
            canvas.drawBitmap(bmp, srcRect, rect, bmpPaint)
        } else {
            veilPaint.color = if (darkVeil) Color.parseColor("#1A2447") else Color.parseColor("#EAF6FF")
            canvas.drawRect(rect, veilPaint)
        }

        if (darkVeil) {
            // Nền cả màn hình phải đủ tối để chữ đặt thẳng lên trời đêm vẫn dễ đọc
            veilPaint.color = Color.argb(if (r > 0f) 128 else 205, 14, 20, 50)
            canvas.drawRect(rect, veilPaint)
        }

        canvas.restoreToCount(save)

        if (r > 0f) {
            borderPaint.strokeWidth = 2f * d
            borderPaint.color = if (darkVeil) Color.argb(95, 255, 255, 255) else Color.argb(225, 255, 255, 255)
            canvas.drawRoundRect(rect, r, r, borderPaint)
        }
    }
}
