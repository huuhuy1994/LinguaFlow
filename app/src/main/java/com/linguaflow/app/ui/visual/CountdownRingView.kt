package com.linguaflow.app.ui.visual

import com.linguaflow.app.ui.theme.KidsFonts
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/**
 * LinguaFlow Kids v8.4 — Animated Circular 30s Countdown Ring with Side Soundwave Arcs!
 * Matches Sketch 2 ("Săn Kho Báu Trong Nhà").
 */
class CountdownRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var secondsLeft = 30
    private var maxSeconds = 30
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = KidsFonts.bold(context)
    }
    private val rect = RectF()

    fun setSeconds(sec: Int, total: Int = 30) {
        secondsLeft = sec.coerceAtLeast(0)
        maxSeconds = total.coerceAtLeast(1)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val d = resources.displayMetrics.density
        val cx = w * 0.5f; val cy = h * 0.5f
        val r = min(w, h) * 0.36f

        // Side pulsing soundwave arcs (left & right of ring)
        stroke.strokeWidth = 3f * d
        for (k in 0..1) {
            val wr = r + (10f + k * 9f) * d
            stroke.color = Color.argb(175 - k * 55, 56, 189, 248)
            rect.set(cx - wr, cy - wr, cx + wr, cy + wr)
            canvas.drawArc(rect, 150f, 60f, false, stroke)
            canvas.drawArc(rect, -30f, 60f, false, stroke)
        }

        // Crisp white inner badge
        paint.color = Color.WHITE
        canvas.drawCircle(cx, cy, r, paint)

        // Track ring
        stroke.strokeWidth = 7f * d
        stroke.color = Color.parseColor("#E2E8F0")
        rect.set(cx - r, cy - r, cx + r, cy + r)
        canvas.drawCircle(cx, cy, r, stroke)

        // Sweeping Sky-Blue -> Sunny-Gold Progress Arc
        val sweep = 360f * (secondsLeft.toFloat() / maxSeconds.toFloat())
        stroke.shader = SweepGradient(cx, cy, intArrayOf(Color.parseColor("#38BDF8"), Color.parseColor("#F59E0B"), Color.parseColor("#38BDF8")), null)
        canvas.drawArc(rect, -90f, sweep, false, stroke)
        stroke.shader = null

        // Crisp bold seconds text
        txtPaint.color = if (secondsLeft <= 5) Color.parseColor("#EA580C") else Color.parseColor("#1D4ED8")
        txtPaint.textSize = if (secondsLeft > 0) 24f * d else 14f * d
        val fm = txtPaint.fontMetrics
        val label = if (secondsLeft > 0) "${secondsLeft}s" else "Hết giờ!"
        canvas.drawText(label, cx, cy - (fm.ascent + fm.descent) * 0.5f, txtPaint)
    }
}
