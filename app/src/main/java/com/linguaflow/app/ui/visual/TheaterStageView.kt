package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

/**
 * LinguaFlow Kids v8.1 — Musical Concert Theater Backdrop:
 * Draws warm red-berry theater curtains with golden ties, glowing golden stage spotlights,
 * floating musical notes, and a polished wooden stage floor!
 */
class TheaterStageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clipPath = Path()
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val d = resources.displayMetrics.density
        val corner = 24f * d

        rect.set(0f, 0f, w, h)
        clipPath.reset()
        clipPath.addRoundRect(rect, corner, corner, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clipPath)

        // 1. Warm Starry Indigo-Purple Stage Backwall
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            Color.parseColor("#312E81"),
            Color.parseColor("#4C1D95"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect, paint)
        paint.shader = null

        // 2. Warm Golden Spotlight Cones
        paint.color = Color.argb(46, 253, 224, 71)
        canvas.drawPath(Path().apply {
            moveTo(w * 0.22f, 0f); lineTo(w * 0.04f, h * 0.85f); lineTo(w * 0.42f, h * 0.85f); close()
        }, paint)
        canvas.drawPath(Path().apply {
            moveTo(w * 0.78f, 0f); lineTo(w * 0.56f, h * 0.85f); lineTo(w * 0.96f, h * 0.85f); close()
        }, paint)

        // 3. Polished Warm Golden-Oak Stage Floor
        paint.shader = LinearGradient(
            0f, h * 0.76f, 0f, h,
            Color.parseColor("#F59E0B"),
            Color.parseColor("#B45309"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, h * 0.78f, w, h, paint)
        paint.shader = null
        paint.color = Color.parseColor("#FDE68A")
        canvas.drawRect(0f, h * 0.78f, w, h * 0.795f, paint)

        // 4. Side Theater Curtains (Rose-Crimson)
        paint.color = Color.parseColor("#E11D48")
        canvas.drawPath(Path().apply {
            moveTo(0f, 0f); lineTo(w * 0.14f, 0f)
            quadTo(w * 0.06f, h * 0.45f, w * 0.12f, h * 0.82f)
            lineTo(0f, h * 0.82f); close()
        }, paint)
        canvas.drawPath(Path().apply {
            moveTo(w, 0f); lineTo(w * 0.86f, 0f)
            quadTo(w * 0.94f, h * 0.45f, w * 0.88f, h * 0.82f)
            lineTo(w, h * 0.82f); close()
        }, paint)

        // Top scalloped curtain valance
        val scallops = 7
        val sw = w / scallops
        paint.color = Color.parseColor("#BE123C")
        for (i in 0 until scallops) {
            canvas.drawCircle(sw * (i + 0.5f), 0f, sw * 0.56f, paint)
        }

        // Twinkling stage stars
        paint.color = Color.parseColor("#FDE047")
        canvas.drawCircle(w * 0.36f, h * 0.16f, 4f * d, paint)
        canvas.drawCircle(w * 0.64f, h * 0.14f, 5f * d, paint)
        canvas.drawCircle(w * 0.50f, h * 0.11f, 3.5f * d, paint)

        canvas.restore()
    }
}
