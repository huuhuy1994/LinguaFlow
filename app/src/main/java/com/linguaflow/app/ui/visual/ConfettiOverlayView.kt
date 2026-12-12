package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.random.Random

class ConfettiOverlayView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) : View(context, attrs, defStyleAttr) {
    private data class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var size: Float, val color: Int, var alpha: Int = 255)
    private val particles = mutableListOf<Particle>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val colors = listOf(Color.parseColor("#FACC15"), Color.parseColor("#38BDF8"), Color.parseColor("#34D399"), Color.parseColor("#F472B6"), Color.parseColor("#A78BFA"), Color.parseColor("#FB923C"))
    private var running = false
    private val frameTick = object : Runnable {
        override fun run() {
            if (!running) return
            val d = resources.displayMetrics.density
            val it = particles.iterator()
            while (it.hasNext()) {
                val p = it.next(); p.x += p.vx; p.y += p.vy; p.vy += 0.65f * d; p.alpha = (p.alpha - 5).coerceAtLeast(0)
                if (p.alpha <= 0 || p.y > height + 40f) it.remove()
            }
            invalidate()
            if (particles.isNotEmpty()) postDelayed(this, 16L) else running = false
        }
    }

    fun burst() {
        val w = width.coerceAtLeast(400).toFloat(); val h = height.coerceAtLeast(400).toFloat(); val d = resources.displayMetrics.density
        particles.clear()
        for (i in 0 until 48) particles.add(Particle(w * (0.2f + Random.nextFloat() * 0.6f), h * 0.25f, (Random.nextFloat() - 0.5f) * 14f * d, (-12f - Random.nextFloat() * 10f) * d, (6f + Random.nextFloat() * 6f) * d, colors[i % colors.size]))
        running = true; removeCallbacks(frameTick); post(frameTick)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        for (p in particles) { paint.color = p.color; paint.alpha = p.alpha; canvas.drawCircle(p.x, p.y, p.size * 0.5f, paint) }
    }
}
