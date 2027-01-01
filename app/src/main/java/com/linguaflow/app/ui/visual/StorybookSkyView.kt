package com.linguaflow.app.ui.visual

import com.linguaflow.app.ui.theme.LiquidScene
import com.linguaflow.app.ui.theme.SkyDrawable
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Nền trang chính: trời, mây, đồi cỏ, thêm một cụm mây trôi chậm và vài ngôi sao lấp lánh. */
class StorybookSkyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var darkMode = false

    private var sky = SkyDrawable(false)
    private var attached: Boolean? = null

    fun setDarkMode(isDark: Boolean) {
        darkMode = isDark
        if (attached != isDark) {
            sky = SkyDrawable(isDark).also { it.setBounds(0, 0, width, height) }
            if (attached == null) LiquidScene.attach(this, SkyDrawable(isDark), paintBackground = false) else LiquidScene.swap(this, SkyDrawable(isDark))
            attached = isDark
        }
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        sky.setBounds(0, 0, w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        sky.draw(canvas)
    }
}

/**
 * Vài ngôi sao lấp lánh và cụm mây trôi ở phần trên của trời. Tách khỏi lớp nền và chỉ cao bằng dải trời phía trên,
 * nên mỗi khung chỉ phải vẽ lại dải này chứ không phải cả trang.
 */
class SkyLifeView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    var darkMode = false
        set(value) { field = value; invalidate() }
    private var phase = 0f
    private var lastTick = 0L
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 18000L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            // Mây trôi và sao lấp lánh rất chậm: 24 khung mỗi giây là đủ, không vẽ theo nhịp 120 Hz của màn hình
            val now = android.os.SystemClock.uptimeMillis()
            if (now - lastTick < 41L) return@addUpdateListener
            lastTick = now
            phase = it.animatedValue as Float
            invalidate()
        }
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
        val w = width.toFloat(); val h = (parent as? View)?.height?.toFloat() ?: return
        if (w <= 0f || h <= 0f) return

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
