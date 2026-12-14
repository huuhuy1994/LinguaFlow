package com.linguaflow.app.ui.visual

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * LinguaFlow Kids v8.0 — Parabolic Star-Burst Flight Overlay:
 * Launches glowing golden stars along curved arcs directly into the top Star Counter pill!
 */
class StarFlightOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class FlyingStar(
        val sx: Float, val sy: Float,
        val cx: Float, val cy: Float,
        val ex: Float, val ey: Float,
        val delay: Float,
        val radius: Float
    )

    private val stars = mutableListOf<FlyingStar>()
    private var progress = 0f
    private var active = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun launchStars(
        startX: Float, startY: Float,
        targetX: Float, targetY: Float,
        count: Int = 6,
        onArrived: (() -> Unit)? = null
    ) {
        val d = resources.displayMetrics.density
        stars.clear()
        for (i in 0 until count) {
            val spreadX = (i - count / 2f) * 34f * d
            val ctrlX = (startX + targetX) * 0.5f + spreadX - 45f * d
            val ctrlY = minOf(startY, targetY) - (35f + i * 14f) * d
            stars.add(
                FlyingStar(
                    sx = startX + spreadX * 0.35f,
                    sy = startY,
                    cx = ctrlX,
                    cy = ctrlY,
                    ex = targetX,
                    ey = targetY,
                    delay = i * 0.065f,
                    radius = (13f + (i % 3) * 2.5f) * d
                )
            )
        }
        active = true
        progress = 0f
        ValueAnimator.ofFloat(0f, 1.4f).apply {
            duration = 920L
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    active = false
                    stars.clear()
                    invalidate()
                    onArrived?.invoke()
                }
            })
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!active || stars.isEmpty()) return

        for (st in stars) {
            val t = ((progress - st.delay) / (1f - st.delay)).coerceIn(0f, 1f)
            if (t <= 0f) continue
            val inv = 1f - t
            val x = inv * inv * st.sx + 2f * inv * t * st.cx + t * t * st.ex
            val y = inv * inv * st.sy + 2f * inv * t * st.cy + t * t * st.ey
            val scale = if (t < 0.8f) 1f else (1f - (t - 0.8f) * 2.2f).coerceAtLeast(0.35f)
            val r = st.radius * scale

            // Soft golden halo
            glowPaint.color = Color.argb(95, 250, 204, 21)
            canvas.drawCircle(x, y, r * 1.45f, glowPaint)

            // Crisp golden 5-point star + white highlight core
            paint.color = Color.parseColor("#F59E0B")
            drawStar(canvas, x, y, r, t * 240f)
            paint.color = Color.parseColor("#FEF08A")
            drawStar(canvas, x, y, r * 0.65f, t * 240f)
        }
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, r: Float, rotDeg: Float) {
        canvas.save()
        canvas.rotate(rotDeg, cx, cy)
        val p = Path()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else r * 0.44f
            val a = -PI / 2 + i * PI / 5
            val x = cx + (rad * cos(a)).toFloat()
            val y = cy + (rad * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        canvas.drawPath(p, paint)
        canvas.restore()
    }
}
