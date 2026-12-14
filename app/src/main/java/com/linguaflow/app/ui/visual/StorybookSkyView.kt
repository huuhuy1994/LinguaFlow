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
 * LinguaFlow Kids v8.0 — Animated 2.5D Storybook Sky Backdrop:
 * Renders soft drifting fluffy clouds and gently twinkling golden stars behind the Home hero.
 */
class StorybookSkyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var darkMode = false
    private var phase = 0f
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 14000L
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

        bgPaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            if (darkMode) Color.parseColor("#131B36") else Color.parseColor("#DFF2FF"),
            if (darkMode) Color.parseColor("#1A2447") else Color.parseColor("#FFFDF5"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Twinkling stars
        val stars = listOf(
            Triple(0.16f, 0.14f, 0f),
            Triple(0.48f, 0.09f, 1.4f),
            Triple(0.84f, 0.16f, 2.8f),
            Triple(0.72f, 0.28f, 4.1f),
            Triple(0.26f, 0.30f, 5.2f)
        )
        for ((sx, sy, off) in stars) {
            val twinkle = 0.45f + 0.55f * ((sin(phase * 2.0 * PI + off).toFloat() + 1f) * 0.5f)
            starPaint.color = if (darkMode) {
                Color.argb((120 + 135 * twinkle).toInt(), 253, 224, 71)
            } else {
                Color.argb((110 + 135 * twinkle).toInt(), 245, 158, 11)
            }
            drawSparkleStar(canvas, w * sx, h * sy, (w * 0.018f) * (0.75f + 0.35f * twinkle))
        }

        // Drifting fluffy clouds
        cloudPaint.color = if (darkMode) Color.argb(36, 148, 163, 184) else Color.argb(210, 255, 255, 255)
        val c1x = ((phase * (w + 260f)) % (w + 260f)) - 130f
        val c2x = (((phase + 0.48f) % 1f) * (w + 280f)) - 140f
        drawFluffyCloud(canvas, c1x, h * 0.13f, w * 0.14f)
        drawFluffyCloud(canvas, c2x, h * 0.24f, w * 0.11f)
    }

    private fun drawFluffyCloud(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        canvas.drawCircle(cx, cy, r * 0.55f, cloudPaint)
        canvas.drawCircle(cx - r * 0.45f, cy + r * 0.12f, r * 0.42f, cloudPaint)
        canvas.drawCircle(cx + r * 0.45f, cy + r * 0.12f, r * 0.42f, cloudPaint)
        canvas.drawRoundRect(cx - r * 0.78f, cy + r * 0.05f, cx + r * 0.78f, cy + r * 0.48f, r * 0.25f, r * 0.25f, cloudPaint)
    }

    private fun drawSparkleStar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Path()
        for (i in 0 until 8) {
            val rad = if (i % 2 == 0) r else r * 0.35f
            val a = i * PI / 4
            val x = cx + (rad * cos(a)).toFloat()
            val y = cy + (rad * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        canvas.drawPath(p, starPaint)
    }
}
