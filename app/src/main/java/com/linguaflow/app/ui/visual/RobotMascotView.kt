package com.linguaflow.app.ui.visual

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class RobotMascotView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var accessoryId: String = "none"
    private var hopOffset = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun setAccessory(id: String) { accessoryId = id; invalidate() }

    fun bounceCheer() {
        ValueAnimator.ofFloat(0f, -18f, 0f).apply {
            duration = 460L
            addUpdateListener { hopOffset = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val s = min(w, h); val cx = w / 2f; val cy = h * 0.56f + hopOffset

        if (accessoryId == "cape") {
            paint.shader = null; paint.color = Color.parseColor("#EF4444")
            canvas.drawPath(Path().apply {
                moveTo(cx - s * 0.22f, cy + s * 0.04f); lineTo(cx + s * 0.22f, cy + s * 0.04f)
                lineTo(cx + s * 0.36f, cy + s * 0.42f); lineTo(cx - s * 0.36f, cy + s * 0.42f); close()
            }, paint)
        }

        paint.shader = LinearGradient(cx, cy, cx, cy + s * 0.4f, Color.WHITE, Color.parseColor("#DCE8FF"), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(cx - s * 0.22f, cy + s * 0.04f, cx + s * 0.22f, cy + s * 0.38f, s * 0.14f, s * 0.14f, paint)
        paint.shader = null
        paint.color = Color.parseColor("#2563EB"); canvas.drawCircle(cx, cy + s * 0.20f, s * 0.055f, paint)

        paint.color = Color.WHITE
        canvas.drawRoundRect(cx - s * 0.32f, cy - s * 0.34f, cx + s * 0.32f, cy + s * 0.06f, s * 0.18f, s * 0.18f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.025f; paint.color = Color.parseColor("#BFDBFE")
        canvas.drawRoundRect(cx - s * 0.32f, cy - s * 0.34f, cx + s * 0.32f, cy + s * 0.06f, s * 0.18f, s * 0.18f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.parseColor("#0B1636")
        canvas.drawRoundRect(cx - s * 0.24f, cy - s * 0.27f, cx + s * 0.24f, cy - s * 0.01f, s * 0.12f, s * 0.12f, paint)
        paint.color = Color.parseColor("#38BDF8")
        canvas.drawCircle(cx - s * 0.09f, cy - s * 0.16f, s * 0.042f, paint)
        canvas.drawCircle(cx + s * 0.09f, cy - s * 0.16f, s * 0.042f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.03f; paint.strokeCap = Paint.Cap.ROUND
        canvas.drawArc(cx - s * 0.08f, cy - s * 0.14f, cx + s * 0.08f, cy - s * 0.05f, 15f, 150f, false, paint)
        paint.style = Paint.Style.FILL

        when (accessoryId) {
            "headphones" -> {
                paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.05f; paint.color = Color.parseColor("#2563EB")
                canvas.drawArc(cx - s * 0.36f, cy - s * 0.40f, cx + s * 0.36f, cy + s * 0.02f, 180f, 180f, false, paint)
                paint.style = Paint.Style.FILL
                canvas.drawRoundRect(cx - s * 0.40f, cy - s * 0.22f, cx - s * 0.30f, cy - s * 0.04f, 10f, 10f, paint)
                canvas.drawRoundRect(cx + s * 0.30f, cy - s * 0.22f, cx + s * 0.40f, cy - s * 0.04f, 10f, 10f, paint)
            }
            "astronaut" -> {
                paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.035f; paint.color = Color.argb(190, 125, 211, 252)
                canvas.drawCircle(cx, cy - s * 0.14f, s * 0.38f, paint); paint.style = Paint.Style.FILL
            }
            "goggles" -> {
                paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.035f; paint.color = Color.parseColor("#F59E0B")
                canvas.drawCircle(cx - s * 0.09f, cy - s * 0.16f, s * 0.07f, paint)
                canvas.drawCircle(cx + s * 0.09f, cy - s * 0.16f, s * 0.07f, paint); paint.style = Paint.Style.FILL
            }
            "crown" -> {
                paint.color = Color.parseColor("#FACC15")
                canvas.drawPath(Path().apply {
                    moveTo(cx - s * 0.18f, cy - s * 0.34f); lineTo(cx - s * 0.20f, cy - s * 0.50f)
                    lineTo(cx - s * 0.08f, cy - s * 0.41f); lineTo(cx, cy - s * 0.53f)
                    lineTo(cx + s * 0.08f, cy - s * 0.41f); lineTo(cx + s * 0.20f, cy - s * 0.50f)
                    lineTo(cx + s * 0.18f, cy - s * 0.34f); close()
                }, paint)
            }
            "wizard" -> {
                paint.color = Color.parseColor("#7C3AED")
                canvas.drawPath(Path().apply {
                    moveTo(cx - s * 0.28f, cy - s * 0.33f); lineTo(cx + s * 0.28f, cy - s * 0.33f); lineTo(cx, cy - s * 0.62f); close()
                }, paint)
            }
        }
    }
}
