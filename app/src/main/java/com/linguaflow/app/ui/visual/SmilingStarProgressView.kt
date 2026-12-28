package com.linguaflow.app.ui.visual

import com.linguaflow.app.ui.theme.KidsFonts
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * LinguaFlow Kids v8.4 — Glowing Singing Progress Track with Smiling Golden Star Thumb!
 */
class SmilingStarProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var progressPct = 0
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        typeface = KidsFonts.bold(context)
    }

    fun setProgressPct(pct: Int) {
        progressPct = pct.coerceIn(0, 100)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val d = resources.displayMetrics.density
        val cy = h * 0.5f
        val barH = 10f * d
        val left = 14f * d
        val right = w - 48f * d
        val span = (right - left).coerceAtLeast(10f)

        // Track background
        paint.shader = null
        paint.color = Color.argb(90, 148, 163, 184)
        canvas.drawRoundRect(left, cy - barH * 0.5f, right, cy + barH * 0.5f, barH * 0.5f, barH * 0.5f, paint)

        // Glowing cyan-to-gold fill
        val thumbX = left + span * (progressPct / 100f)
        paint.shader = LinearGradient(left, cy, right, cy, Color.parseColor("#38BDF8"), Color.parseColor("#FACC15"), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(left, cy - barH * 0.5f, thumbX.coerceAtLeast(left + barH), cy + barH * 0.5f, barH * 0.5f, barH * 0.5f, paint)
        paint.shader = null

        // Smiling golden star thumb
        val starR = 14f * d
        paint.color = Color.argb(80, 250, 204, 21)
        canvas.drawCircle(thumbX, cy, starR * 1.25f, paint)
        paint.color = Color.parseColor("#F59E0B")
        drawStar(canvas, thumbX, cy, starR)
        paint.color = Color.parseColor("#FEF08A")
        drawStar(canvas, thumbX, cy, starR * 0.78f)
        // Tiny smiling face on star!
        paint.color = Color.parseColor("#78350F")
        canvas.drawCircle(thumbX - 3.2f * d, cy - 1.5f * d, 1.4f * d, paint)
        canvas.drawCircle(thumbX + 3.2f * d, cy - 1.5f * d, 1.4f * d, paint)
        stroke.color = Color.parseColor("#78350F"); stroke.strokeWidth = 1.4f * d
        canvas.drawArc(thumbX - 3.5f * d, cy - 1f * d, thumbX + 3.5f * d, cy + 4f * d, 15f, 150f, false, stroke)

        // Crisp percentage label
        txtPaint.textSize = 13.5f * d
        txtPaint.color = Color.parseColor("#FEF08A")
        canvas.drawText("$progressPct%", w - 2f * d, cy + 4.5f * d, txtPaint)
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Path()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else r * 0.48f
            val a = -PI / 2 + i * PI / 5
            val x = cx + (rad * cos(a)).toFloat(); val y = cy + (rad * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close(); canvas.drawPath(p, paint)
    }
}
