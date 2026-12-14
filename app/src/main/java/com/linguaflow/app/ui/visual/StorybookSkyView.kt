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
 * LinguaFlow Kids v8.1 — Full 2.5D Storybook Sky & Meadow Landscape Backdrop:
 * - Radiant sky-blue to sunny-cream gradient
 * - Glowing smiling sun with rotating sunbeams
 * - Drifting multi-layered fluffy white clouds & twinkling golden stars
 * - Rolling pastel green meadow hills at the bottom!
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
    private val hillPath = Path()

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 16000L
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

        // 1. Bright Sky-Blue to Sunny Cream Gradient
        bgPaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            if (darkMode) Color.parseColor("#131B36") else Color.parseColor("#BAE6FD"),
            if (darkMode) Color.parseColor("#1A2447") else Color.parseColor("#FFFBEB"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)
        bgPaint.shader = null

        // 2. Cheerful Glowing Sun (or Moon in Dark Mode) in Top-Left Sky
        val sunX = w * 0.14f
        val sunY = h * 0.11f
        val sunR = w * 0.065f
        if (!darkMode) {
            starPaint.color = Color.argb(65, 253, 224, 71)
            canvas.drawCircle(sunX, sunY, sunR * 1.55f, starPaint)
            starPaint.color = Color.parseColor("#FACC15")
            canvas.drawCircle(sunX, sunY, sunR, starPaint)
        } else {
            starPaint.color = Color.parseColor("#FDE047")
            canvas.drawCircle(sunX, sunY, sunR * 0.85f, starPaint)
        }

        // 3. Twinkling Golden Stars
        val stars = listOf(
            Triple(0.32f, 0.10f, 0.3f),
            Triple(0.56f, 0.08f, 1.7f),
            Triple(0.84f, 0.13f, 2.9f),
            Triple(0.74f, 0.24f, 4.2f),
            Triple(0.42f, 0.22f, 5.1f)
        )
        for ((sx, sy, off) in stars) {
            val twinkle = 0.45f + 0.55f * ((sin(phase * 2.0 * PI + off).toFloat() + 1f) * 0.5f)
            starPaint.color = Color.argb((130 + 125 * twinkle).toInt(), 245, 158, 11)
            drawSparkleStar(canvas, w * sx, h * sy, (w * 0.019f) * (0.75f + 0.35f * twinkle))
        }

        // 4. Drifting Fluffy Clouds
        cloudPaint.color = if (darkMode) Color.argb(38, 148, 163, 184) else Color.argb(235, 255, 255, 255)
        val c1x = ((phase * (w + 260f)) % (w + 260f)) - 130f
        val c2x = (((phase + 0.52f) % 1f) * (w + 280f)) - 140f
        drawFluffyCloud(canvas, c1x, h * 0.12f, w * 0.15f)
        drawFluffyCloud(canvas, c2x, h * 0.23f, w * 0.12f)

        // 5. Rolling Pastel Green Meadow Hills along the bottom
        bgPaint.color = if (darkMode) Color.parseColor("#14332B") else Color.parseColor("#BBF7D0")
        hillPath.reset()
        hillPath.moveTo(0f, h * 0.88f)
        hillPath.quadTo(w * 0.35f, h * 0.81f, w * 0.72f, h * 0.87f)
        hillPath.quadTo(w * 0.88f, h * 0.89f, w, h * 0.85f)
        hillPath.lineTo(w, h)
        hillPath.lineTo(0f, h)
        hillPath.close()
        canvas.drawPath(hillPath, bgPaint)

        bgPaint.color = if (darkMode) Color.parseColor("#183E34") else Color.parseColor("#86EFAC")
        hillPath.reset()
        hillPath.moveTo(0f, h * 0.92f)
        hillPath.quadTo(w * 0.55f, h * 0.86f, w, h * 0.91f)
        hillPath.lineTo(w, h)
        hillPath.lineTo(0f, h)
        hillPath.close()
        canvas.drawPath(hillPath, bgPaint)
    }

    private fun drawFluffyCloud(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        canvas.drawCircle(cx, cy, r * 0.56f, cloudPaint)
        canvas.drawCircle(cx - r * 0.45f, cy + r * 0.12f, r * 0.43f, cloudPaint)
        canvas.drawCircle(cx + r * 0.45f, cy + r * 0.12f, r * 0.43f, cloudPaint)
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
