package com.linguaflow.app.ui.visual

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * LinguaFlow Kids v8.0 — Expressive 5-Mood Robot Lingua Mascot:
 * - HAPPY: Cheerful waving hand & warm smile
 * - STAR_EYES: Sparkling golden 5-point star eyes & rosy cheeks (Combo / Reward!)
 * - LISTENING: Glowing sky-blue sound-wave arcs around headphone ears (Mic / Treasure Hunt!)
 * - ENCOURAGING: Gentle head tilt (-7 deg) & warm reassuring smile (Gentle Retry!)
 * - SLEEPY: Closed crescent eyes, cozy nightcap & floating Zzz (21:00 Bedtime Lock!)
 */
class RobotMascotView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class Mood { HAPPY, STAR_EYES, LISTENING, ENCOURAGING, SLEEPY }

    private var accessoryId: String = "none"
    private var mood: Mood = Mood.HAPPY
    private var hopOffset = 0f
    private var animPhase = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private val idleAnimator = ValueAnimator.ofFloat(0f, (2.0 * PI).toFloat()).apply {
        duration = 2800L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            animPhase = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!idleAnimator.isStarted) idleAnimator.start()
    }

    override fun onDetachedFromWindow() {
        idleAnimator.cancel()
        super.onDetachedFromWindow()
    }

    fun setAccessory(id: String) {
        accessoryId = id
        invalidate()
    }

    fun setMood(newMood: Mood) {
        mood = newMood
        invalidate()
    }

    fun bounceCheer() {
        mood = Mood.STAR_EYES
        ValueAnimator.ofFloat(0f, -20f, 0f).apply {
            duration = 520L
            addUpdateListener {
                hopOffset = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val s = min(w, h)
        val floatY = if (mood == Mood.SLEEPY) sin(animPhase) * (s * 0.015f) else sin(animPhase) * (s * 0.022f)
        val cx = w / 2f
        val cy = h * 0.56f + hopOffset + floatY

        // 0. Superhero Cape behind body
        if (accessoryId == "cape") {
            paint.shader = null
            paint.color = Color.parseColor("#EF4444")
            val flap = sin(animPhase * 1.5f) * s * 0.03f
            canvas.drawPath(Path().apply {
                moveTo(cx - s * 0.22f, cy + s * 0.04f)
                lineTo(cx + s * 0.22f, cy + s * 0.04f)
                lineTo(cx + s * 0.38f + flap, cy + s * 0.43f)
                lineTo(cx - s * 0.38f - flap, cy + s * 0.43f)
                close()
            }, paint)
        }

        // 1. Waving / Cheering Cute Arms
        val waveAngle = when (mood) {
            Mood.STAR_EYES -> -35f + sin(animPhase * 3f) * 18f
            Mood.SLEEPY -> 15f
            else -> -18f + sin(animPhase * 2f) * 16f
        }
        paint.shader = null
        paint.color = Color.parseColor("#E2E8F0")
        // Left arm
        canvas.save()
        canvas.rotate(18f, cx - s * 0.22f, cy + s * 0.12f)
        canvas.drawRoundRect(cx - s * 0.32f, cy + s * 0.08f, cx - s * 0.20f, cy + s * 0.28f, s * 0.06f, s * 0.06f, paint)
        canvas.restore()
        // Right waving arm
        canvas.save()
        canvas.rotate(waveAngle, cx + s * 0.22f, cy + s * 0.12f)
        canvas.drawRoundRect(cx + s * 0.20f, cy + s * 0.06f, cx + s * 0.32f, cy + s * 0.26f, s * 0.06f, s * 0.06f, paint)
        paint.color = Color.parseColor("#38BDF8")
        canvas.drawCircle(cx + s * 0.26f, cy + s * 0.26f, s * 0.055f, paint)
        canvas.restore()

        // 2. Rounded Torso + Glowing Heart Core
        paint.shader = LinearGradient(cx, cy, cx, cy + s * 0.4f, Color.WHITE, Color.parseColor("#DCE8FF"), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(cx - s * 0.22f, cy + s * 0.04f, cx + s * 0.22f, cy + s * 0.38f, s * 0.14f, s * 0.14f, paint)
        paint.shader = null
        paint.color = if (mood == Mood.STAR_EYES) Color.parseColor("#F43F5E") else Color.parseColor("#2563EB")
        canvas.drawCircle(cx, cy + s * 0.20f, s * 0.055f, paint)

        // 3. Head with mood tilt
        val tiltDeg = when (mood) {
            Mood.ENCOURAGING -> -7f
            Mood.SLEEPY -> 6f
            Mood.STAR_EYES -> sin(animPhase * 2f) * 4f
            else -> 0f
        }
        canvas.save()
        canvas.rotate(tiltDeg, cx, cy - s * 0.14f)

        // Side Headphone Ears (always cute, glow when LISTENING!)
        val earGlow = mood == Mood.LISTENING || accessoryId == "headphones"
        paint.color = if (earGlow) Color.parseColor("#0EA5E9") else Color.parseColor("#3B82F6")
        canvas.drawRoundRect(cx - s * 0.38f, cy - s * 0.24f, cx - s * 0.29f, cy - s * 0.04f, 10f, 10f, paint)
        canvas.drawRoundRect(cx + s * 0.29f, cy - s * 0.24f, cx + s * 0.38f, cy - s * 0.04f, 10f, 10f, paint)

        if (mood == Mood.LISTENING) {
            val pulse = ((sin(animPhase * 2.5f) + 1f) * 0.5f)
            wavePaint.strokeWidth = s * 0.024f
            wavePaint.color = Color.argb((140 + 100 * pulse).toInt(), 56, 189, 248)
            val rWave = s * (0.07f + pulse * 0.05f)
            canvas.drawArc(cx - s * 0.38f - rWave, cy - s * 0.14f - rWave, cx - s * 0.38f + rWave, cy - s * 0.14f + rWave, 115f, 130f, false, wavePaint)
            canvas.drawArc(cx + s * 0.38f - rWave, cy - s * 0.14f - rWave, cx + s * 0.38f + rWave, cy - s * 0.14f + rWave, -65f, 130f, false, wavePaint)
        }

        // White porcelain head shell
        paint.color = Color.WHITE
        canvas.drawRoundRect(cx - s * 0.32f, cy - s * 0.34f, cx + s * 0.32f, cy + s * 0.06f, s * 0.18f, s * 0.18f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.025f; paint.color = Color.parseColor("#BFDBFE")
        canvas.drawRoundRect(cx - s * 0.32f, cy - s * 0.34f, cx + s * 0.32f, cy + s * 0.06f, s * 0.18f, s * 0.18f, paint)
        paint.style = Paint.Style.FILL

        // Dark visor screen
        paint.color = Color.parseColor("#0B1636")
        canvas.drawRoundRect(cx - s * 0.24f, cy - s * 0.27f, cx + s * 0.24f, cy - s * 0.01f, s * 0.12f, s * 0.12f, paint)

        // Rosy cheeks
        paint.color = Color.argb(135, 244, 114, 182)
        canvas.drawCircle(cx - s * 0.15f, cy - s * 0.09f, s * 0.028f, paint)
        canvas.drawCircle(cx + s * 0.15f, cy - s * 0.09f, s * 0.028f, paint)

        // Eyes & Mouth per Mood
        when (mood) {
            Mood.STAR_EYES -> {
                paint.color = Color.parseColor("#FACC15")
                drawMiniStar(canvas, cx - s * 0.095f, cy - s * 0.165f, s * 0.056f)
                drawMiniStar(canvas, cx + s * 0.095f, cy - s * 0.165f, s * 0.056f)
                paint.color = Color.parseColor("#38BDF8")
                canvas.drawArc(cx - s * 0.08f, cy - s * 0.13f, cx + s * 0.08f, cy - s * 0.03f, 0f, 180f, true, paint)
            }
            Mood.SLEEPY -> {
                paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.028f; paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.parseColor("#7DD3FC")
                canvas.drawArc(cx - s * 0.14f, cy - s * 0.19f, cx - s * 0.04f, cy - s * 0.12f, 15f, 150f, false, paint)
                canvas.drawArc(cx + s * 0.04f, cy - s * 0.19f, cx + s * 0.14f, cy - s * 0.12f, 15f, 150f, false, paint)
                canvas.drawCircle(cx, cy - s * 0.07f, s * 0.022f, paint)
                paint.style = Paint.Style.FILL
                textPaint.color = Color.parseColor("#93C5FD")
                textPaint.textSize = s * 0.11f
                canvas.drawText("Zzz", cx + s * 0.32f, cy - s * 0.34f, textPaint)
            }
            else -> {
                paint.color = Color.parseColor("#38BDF8")
                canvas.drawCircle(cx - s * 0.09f, cy - s * 0.16f, s * 0.042f, paint)
                canvas.drawCircle(cx + s * 0.09f, cy - s * 0.16f, s * 0.042f, paint)
                // Eye sparkle dot
                paint.color = Color.WHITE
                canvas.drawCircle(cx - s * 0.102f, cy - s * 0.172f, s * 0.014f, paint)
                canvas.drawCircle(cx + s * 0.078f, cy - s * 0.172f, s * 0.014f, paint)
                // Smile
                paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.03f; paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.parseColor("#38BDF8")
                canvas.drawArc(cx - s * 0.08f, cy - s * 0.14f, cx + s * 0.08f, cy - s * 0.05f, 15f, 150f, false, paint)
                paint.style = Paint.Style.FILL
            }
        }

        // 4. Head Accessories (or Sleep Nightcap when SLEEPY)
        if (mood == Mood.SLEEPY) {
            paint.color = Color.parseColor("#6366F1")
            canvas.drawPath(Path().apply {
                moveTo(cx - s * 0.24f, cy - s * 0.33f)
                lineTo(cx + s * 0.24f, cy - s * 0.33f)
                lineTo(cx + s * 0.34f, cy - s * 0.54f)
                close()
            }, paint)
            paint.color = Color.parseColor("#FACC15")
            canvas.drawCircle(cx + s * 0.35f, cy - s * 0.54f, s * 0.045f, paint)
        } else {
            when (accessoryId) {
                "headphones" -> {
                    paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.05f; paint.color = Color.parseColor("#2563EB")
                    canvas.drawArc(cx - s * 0.36f, cy - s * 0.40f, cx + s * 0.36f, cy + s * 0.02f, 180f, 180f, false, paint)
                    paint.style = Paint.Style.FILL
                }
                "astronaut" -> {
                    paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.035f; paint.color = Color.argb(190, 125, 211, 252)
                    canvas.drawCircle(cx, cy - s * 0.14f, s * 0.39f, paint); paint.style = Paint.Style.FILL
                }
                "goggles", "glasses" -> {
                    paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.035f; paint.color = Color.parseColor("#F59E0B")
                    canvas.drawCircle(cx - s * 0.09f, cy - s * 0.16f, s * 0.07f, paint)
                    canvas.drawCircle(cx + s * 0.09f, cy - s * 0.16f, s * 0.07f, paint); paint.style = Paint.Style.FILL
                }
                "crown" -> {
                    paint.color = Color.parseColor("#FACC15")
                    canvas.drawPath(Path().apply {
                        moveTo(cx - s * 0.19f, cy - s * 0.34f); lineTo(cx - s * 0.21f, cy - s * 0.51f)
                        lineTo(cx - s * 0.08f, cy - s * 0.41f); lineTo(cx, cy - s * 0.54f)
                        lineTo(cx + s * 0.08f, cy - s * 0.41f); lineTo(cx + s * 0.21f, cy - s * 0.51f)
                        lineTo(cx + s * 0.19f, cy - s * 0.34f); close()
                    }, paint)
                    paint.color = Color.parseColor("#F43F5E")
                    canvas.drawCircle(cx, cy - s * 0.40f, s * 0.025f, paint)
                }
                "wizard", "hat" -> {
                    paint.color = Color.parseColor("#7C3AED")
                    canvas.drawPath(Path().apply {
                        moveTo(cx - s * 0.28f, cy - s * 0.33f); lineTo(cx + s * 0.28f, cy - s * 0.33f); lineTo(cx, cy - s * 0.62f); close()
                    }, paint)
                    paint.color = Color.parseColor("#FACC15")
                    drawMiniStar(canvas, cx, cy - s * 0.44f, s * 0.045f)
                }
            }
        }
        canvas.restore()
    }

    private fun drawMiniStar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Path()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else r * 0.42f
            val a = -PI / 2 + i * PI / 5
            val x = cx + (rad * cos(a)).toFloat()
            val y = cy + (rad * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        canvas.drawPath(p, paint)
    }
}
