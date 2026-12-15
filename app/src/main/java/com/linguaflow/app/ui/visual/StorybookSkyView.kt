package com.linguaflow.app.ui.visual

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * LinguaFlow Kids v8.3 — Real 2.5D Illustrated Home Sky & Meadow Backdrop:
 * Draws `bg_home_sky.webp` full-bleed (CenterCrop) with gently drifting translucent cloud wisps
 * and twinkling golden stars overlaid at 120Hz!
 */
class StorybookSkyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var darkMode = false
    private var phase = 0f
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val srcRect = Rect()
    private val dstRect = RectF()

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 18000L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    fun setDarkMode(isDark: Boolean) {
        darkMode = isDark
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!animator.isStarted) animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        dstRect.set(0f, 0f, w, h)

        val bgBmp = ArtBitmapCache.getScenicBitmap(context, "bg_home_sky")
        if (bgBmp != null) {
            val bw = bgBmp.width.toFloat(); val bh = bgBmp.height.toFloat()
            val scale = maxOf(w / bw, h / bh)
            val cw = w / scale; val ch = h / scale
            val l = ((bw - cw) * 0.5f).toInt().coerceAtLeast(0)
            val t = ((bh - ch) * 0.5f).toInt().coerceAtLeast(0)
            srcRect.set(l, t, (l + cw).toInt().coerceAtMost(bgBmp.width), (t + ch).toInt().coerceAtMost(bgBmp.height))
            canvas.drawBitmap(bgBmp, srcRect, dstRect, bmpPaint)
            if (darkMode) {
                bgPaint.shader = null
                bgPaint.color = Color.argb(175, 16, 24, 54)
                canvas.drawRect(dstRect, bgPaint)
            }
        } else {
            bgPaint.shader = LinearGradient(
                0f, 0f, 0f, h,
                if (darkMode) Color.parseColor("#131B36") else Color.parseColor("#BAE6FD"),
                if (darkMode) Color.parseColor("#1A2447") else Color.parseColor("#FFFBEB"),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(dstRect, bgPaint)
            bgPaint.shader = null
        }

        // Subtle live twinkling golden sparkles across the upper sky
        val stars = listOf(
            Triple(0.24f, 0.08f, 0.4f),
            Triple(0.55f, 0.06f, 1.9f),
            Triple(0.82f, 0.11f, 3.1f),
            Triple(0.71f, 0.19f, 4.4f)
        )
        for ((sx, sy, off) in stars) {
            val twinkle = 0.40f + 0.60f * ((sin(phase * 2.0 * PI + off).toFloat() + 1f) * 0.5f)
            starPaint.color = Color.argb((120 + 130 * twinkle).toInt(), 250, 204, 21)
            drawSparkleStar(canvas, w * sx, h * sy, (w * 0.017f) * (0.75f + 0.35f * twinkle))
        }

        // Soft drifting cloud wisp near the top for gentle live motion
        cloudPaint.color = if (darkMode) Color.argb(26, 203, 213, 225) else Color.argb(120, 255, 255, 255)
        val c1x = ((phase * (w + 260f)) % (w + 260f)) - 130f
        drawFluffyCloud(canvas, c1x, h * 0.14f, w * 0.13f)
    }

    private fun drawFluffyCloud(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        canvas.drawCircle(cx, cy, r * 0.55f, cloudPaint)
        canvas.drawCircle(cx - r * 0.44f, cy + r * 0.12f, r * 0.40f, cloudPaint)
        canvas.drawCircle(cx + r * 0.44f, cy + r * 0.12f, r * 0.40f, cloudPaint)
    }

    private fun drawSparkleStar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Path()
        for (i in 0 until 8) {
            val rad = if (i % 2 == 0) r else r * 0.34f
            val a = i * PI / 4
            val x = cx + (rad * cos(a)).toFloat()
            val y = cy + (rad * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        canvas.drawPath(p, starPaint)
    }
}
