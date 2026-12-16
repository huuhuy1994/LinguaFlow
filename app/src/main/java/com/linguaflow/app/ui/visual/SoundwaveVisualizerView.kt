package com.linguaflow.app.ui.visual

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * LinguaFlow Kids v8.1 — Live 24-Bar Rainbow Soundwave Equalizer:
 * Pulses rhythmically in cyan, mint, sunny gold, pink, and lavender while Robot Lingua sings!
 */
class SoundwaveVisualizerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var active = false
    private var phase = 0f
    private var micBoost = 0f
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val wavePath = Path()

    private val barColors = intArrayOf(
        Color.parseColor("#38BDF8"),
        Color.parseColor("#34D399"),
        Color.parseColor("#FBBF24"),
        Color.parseColor("#F472B6"),
        Color.parseColor("#A78BFA"),
        Color.parseColor("#60A5FA")
    )

    private val animator = ValueAnimator.ofFloat(0f, (2.0 * PI).toFloat()).apply {
        duration = 1100L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    fun setLiveMicLevel(level: Float) {
        micBoost = level.coerceIn(0f, 1f)
        if (active) invalidate()
    }

    fun setPlaying(isPlaying: Boolean) {
        active = isPlaying
        if (isPlaying) {
            if (!animator.isStarted) animator.start()
        } else {
            animator.cancel()
            invalidate()
        }
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cy = h * 0.5f
        val d = resources.displayMetrics.density

        // Soft background sine wave ribbon
        wavePaint.strokeWidth = 2.5f * d
        wavePaint.color = Color.argb(120, 56, 189, 248)
        wavePath.reset()
        val steps = 48
        for (s in 0..steps) {
            val t = s.toFloat() / steps
            val x = w * 0.04f + w * 0.92f * t
            val amp = if (active) h * 0.28f * sin(t * PI).toFloat() else h * 0.04f
            val y = cy + sin(t * 4.0 * PI + phase).toFloat() * amp
            if (s == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }
        canvas.drawPath(wavePath, wavePaint)

        // 24 symmetrical rainbow equalizer bars
        val bars = 24
        val span = w * 0.84f
        val startX = (w - span) * 0.5f
        val slotW = span / bars
        val barW = (slotW * 0.54f).coerceAtLeast(3f * d)

        for (i in 0 until bars) {
            val normDist = 1f - abs((i - (bars - 1) * 0.5f) / (bars * 0.5f))
            val env = 0.35f + 0.65f * normDist
            val wave = if (active) {
                ((0.26f + 0.58f * abs(sin(phase * 1.5 + i * 0.58)).toFloat()) * (0.72f + 0.55f * micBoost)).coerceIn(0.18f, 1.0f)
            } else {
                0.16f
            }
            val barH = (h * 0.82f * env * wave).coerceAtLeast(6f * d)
            val bx = startX + i * slotW + (slotW - barW) * 0.5f
            barPaint.color = barColors[i % barColors.size]
            canvas.drawRoundRect(bx, cy - barH * 0.5f, bx + barW, cy + barH * 0.5f, barW * 0.5f, barW * 0.5f, barPaint)
        }
    }
}
