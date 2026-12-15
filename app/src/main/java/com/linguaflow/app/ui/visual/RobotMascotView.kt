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
 * LinguaFlow Kids v8.4 — High-Craft 2.5D Shaded Glossy Storybook Robot Lingua (6 Expressive Moods):
 * - Multi-stop porcelain radial/linear shading, diagonal visor glass reflection, glowing cyan heart core,
 *   cute floating boots, soft ground shadow, jeweled golden crown, and 6 animated moods:
 *   HAPPY, STAR_EYES, SINGING (with golden concert microphone!), LISTENING (pulsing soundwaves!),
 *   ENCOURAGING (gentle head tilt), SLEEPY (starry nightcap + Zzz).
 */
class RobotMascotView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class Mood { HAPPY, STAR_EYES, SINGING, LISTENING, ENCOURAGING, SLEEPY }

    private var accessoryId: String = "none"
    private var mood: Mood = Mood.HAPPY
    private var hopOffset = 0f
    private var animPhase = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private val idleAnimator = ValueAnimator.ofFloat(0f, (2.0 * PI).toFloat()).apply {
        duration = 2600L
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
        ValueAnimator.ofFloat(0f, -22f, 0f).apply {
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
        val floatY = sin(animPhase) * (s * if (mood == Mood.SLEEPY) 0.012f else 0.022f)
        val cx = w * 0.5f
        val cy = h * 0.54f + hopOffset + floatY
        val outlineInk = Color.parseColor("#334E7B")

        // 0. Soft Ground Shadow (shrinks slightly when robot hops!)
        paint.shader = null
        val shadowScale = (1f - (-hopOffset / 48f)).coerceIn(0.65f, 1.05f)
        paint.color = Color.argb(38, 15, 23, 52)
        canvas.drawOval(
            cx - s * 0.24f * shadowScale, h * 0.89f,
            cx + s * 0.24f * shadowScale, h * 0.96f, paint
        )

        // 1. Flowing Superhero Cape behind body (shaded crimson-coral)
        if (accessoryId == "cape") {
            val flap = sin(animPhase * 1.6f) * s * 0.03f
            paint.shader = LinearGradient(cx, cy + s * 0.04f, cx, cy + s * 0.42f, Color.parseColor("#F87171"), Color.parseColor("#DC2626"), Shader.TileMode.CLAMP)
            val capePath = Path().apply {
                moveTo(cx - s * 0.21f, cy + s * 0.05f)
                lineTo(cx + s * 0.21f, cy + s * 0.05f)
                quadTo(cx + s * 0.36f + flap, cy + s * 0.24f, cx + s * 0.38f + flap, cy + s * 0.42f)
                lineTo(cx - s * 0.38f - flap, cy + s * 0.42f)
                quadTo(cx - s * 0.36f - flap, cy + s * 0.24f, cx - s * 0.21f, cy + s * 0.05f)
                close()
            }
            canvas.drawPath(capePath, paint)
            paint.shader = null
            strokePaint.color = Color.parseColor("#991B1B"); strokePaint.strokeWidth = s * 0.018f
            canvas.drawPath(capePath, strokePaint)
        }

        // 2. Cute Glossy Rounded Boots/Feet
        paint.shader = LinearGradient(cx, cy + s * 0.32f, cx, cy + s * 0.44f, Color.parseColor("#60A5FA"), Color.parseColor("#2563EB"), Shader.TileMode.CLAMP)
        val leftFoot = RectF(cx - s * 0.17f, cy + s * 0.31f, cx - s * 0.03f, cy + s * 0.42f)
        val rightFoot = RectF(cx + s * 0.03f, cy + s * 0.31f, cx + s * 0.17f, cy + s * 0.42f)
        canvas.drawRoundRect(leftFoot, s * 0.06f, s * 0.06f, paint)
        canvas.drawRoundRect(rightFoot, s * 0.06f, s * 0.06f, paint)
        paint.shader = null
        strokePaint.color = outlineInk; strokePaint.strokeWidth = s * 0.018f
        canvas.drawRoundRect(leftFoot, s * 0.06f, s * 0.06f, strokePaint)
        canvas.drawRoundRect(rightFoot, s * 0.06f, s * 0.06f, strokePaint)

        // 3. Articulated 2.5D Arms (Waving, Cheering, or Holding Golden Concert Mic!)
        val rightArmAngle = when (mood) {
            Mood.STAR_EYES -> -48f + sin(animPhase * 3f) * 16f
            Mood.SINGING -> -26f + sin(animPhase * 2.5f) * 8f
            Mood.SLEEPY -> 20f
            else -> -28f + sin(animPhase * 2.2f) * 15f
        }
        val leftArmAngle = if (mood == Mood.STAR_EYES) 45f - sin(animPhase * 3f) * 14f else 22f

        // Left arm
        canvas.save()
        canvas.rotate(leftArmAngle, cx - s * 0.21f, cy + s * 0.11f)
        drawLimb(canvas, cx - s * 0.32f, cy + s * 0.08f, cx - s * 0.19f, cy + s * 0.27f, s, outlineInk)
        canvas.restore()

        // Right arm (+ Golden Concert Microphone when SINGING!)
        canvas.save()
        canvas.rotate(rightArmAngle, cx + s * 0.21f, cy + s * 0.11f)
        drawLimb(canvas, cx + s * 0.19f, cy + s * 0.07f, cx + s * 0.32f, cy + s * 0.26f, s, outlineInk)
        if (mood == Mood.SINGING) {
            // Golden handheld concert microphone
            paint.shader = null
            paint.color = Color.parseColor("#334155")
            canvas.drawRoundRect(cx + s * 0.24f, cy - s * 0.03f, cx + s * 0.30f, cy + s * 0.13f, s * 0.02f, s * 0.02f, paint)
            paint.shader = RadialGradient(cx + s * 0.25f, cy - s * 0.06f, s * 0.07f, Color.parseColor("#FEF08A"), Color.parseColor("#D97706"), Shader.TileMode.CLAMP)
            canvas.drawCircle(cx + s * 0.27f, cy - s * 0.05f, s * 0.058f, paint)
            paint.shader = null
            strokePaint.color = Color.parseColor("#92400E"); strokePaint.strokeWidth = s * 0.014f
            canvas.drawCircle(cx + s * 0.27f, cy - s * 0.05f, s * 0.058f, strokePaint)
        }
        canvas.restore()

        // 4. Shaded Porcelain 2.5D Torso + Sky-Blue Heart Emblem
        val bodyRect = RectF(cx - s * 0.21f, cy + s * 0.04f, cx + s * 0.21f, cy + s * 0.35f)
        paint.shader = LinearGradient(bodyRect.left, bodyRect.top, bodyRect.right, bodyRect.bottom, Color.WHITE, Color.parseColor("#CBE1FF"), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(bodyRect, s * 0.14f, s * 0.14f, paint)
        paint.shader = null
        strokePaint.color = outlineInk; strokePaint.strokeWidth = s * 0.020f
        canvas.drawRoundRect(bodyRect, s * 0.14f, s * 0.14f, strokePaint)

        // Glowing chest panel + heart/star core
        paint.color = Color.parseColor("#E0F2FE")
        canvas.drawRoundRect(cx - s * 0.10f, cy + s * 0.12f, cx + s * 0.10f, cy + s * 0.27f, s * 0.05f, s * 0.05f, paint)
        paint.color = if (mood == Mood.STAR_EYES || mood == Mood.SINGING) Color.parseColor("#38BDF8") else Color.parseColor("#3B82F6")
        drawMiniHeart(canvas, cx, cy + s * 0.195f, s * 0.055f)

        // 5. Shaded 2.5D Head with Mood Tilt
        val tiltDeg = when (mood) {
            Mood.ENCOURAGING -> -7.5f
            Mood.SLEEPY -> 6f
            Mood.STAR_EYES, Mood.SINGING -> sin(animPhase * 2f) * 4.5f
            else -> sin(animPhase) * 2f
        }
        canvas.save()
        canvas.rotate(tiltDeg, cx, cy - s * 0.14f)

        // Top cute glowing antenna (if no crown/wizard hat covers it)
        if (accessoryId != "crown" && accessoryId != "wizard" && accessoryId != "hat" && mood != Mood.SLEEPY) {
            strokePaint.color = outlineInk; strokePaint.strokeWidth = s * 0.024f
            canvas.drawLine(cx, cy - s * 0.34f, cx, cy - s * 0.43f, strokePaint)
            paint.shader = RadialGradient(cx - s * 0.015f, cy - s * 0.455f, s * 0.055f, Color.parseColor("#BAE6FD"), Color.parseColor("#0284C7"), Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy - s * 0.445f, s * 0.044f, paint)
            paint.shader = null
            strokePaint.strokeWidth = s * 0.016f
            canvas.drawCircle(cx, cy - s * 0.445f, s * 0.044f, strokePaint)
        }

        // 2.5D Glossy Headphone Ear-Cups
        val earTop = Color.parseColor(if (mood == Mood.LISTENING) "#38BDF8" else "#60A5FA")
        val earBot = Color.parseColor(if (mood == Mood.LISTENING) "#0284C7" else "#2563EB")
        paint.shader = LinearGradient(cx, cy - s * 0.25f, cx, cy - s * 0.04f, earTop, earBot, Shader.TileMode.CLAMP)
        val leftEar = RectF(cx - s * 0.39f, cy - s * 0.25f, cx - s * 0.29f, cy - s * 0.04f)
        val rightEar = RectF(cx + s * 0.29f, cy - s * 0.25f, cx + s * 0.39f, cy - s * 0.04f)
        canvas.drawRoundRect(leftEar, s * 0.06f, s * 0.06f, paint)
        canvas.drawRoundRect(rightEar, s * 0.06f, s * 0.06f, paint)
        paint.shader = null
        strokePaint.color = outlineInk; strokePaint.strokeWidth = s * 0.018f
        canvas.drawRoundRect(leftEar, s * 0.06f, s * 0.06f, strokePaint)
        canvas.drawRoundRect(rightEar, s * 0.06f, s * 0.06f, strokePaint)

        // Animated Soundwave Arcs around Ears when LISTENING
        if (mood == Mood.LISTENING) {
            val pulse = (sin(animPhase * 2.6f) + 1f) * 0.5f
            strokePaint.strokeWidth = s * 0.024f
            for (k in 0..1) {
                strokePaint.color = Color.argb((180 - k * 55 + 50 * pulse).toInt().coerceIn(40, 255), 56, 189, 248)
                val rr = s * (0.075f + k * 0.055f + pulse * 0.03f)
                canvas.drawArc(cx - s * 0.40f - rr, cy - s * 0.145f - rr, cx - s * 0.40f + rr, cy - s * 0.145f + rr, 118f, 124f, false, strokePaint)
                canvas.drawArc(cx + s * 0.40f - rr, cy - s * 0.145f - rr, cx + s * 0.40f + rr, cy - s * 0.145f + rr, -62f, 124f, false, strokePaint)
            }
        }

        // 2.5D Porcelain Head Shell with Soft Top-Left Specular Shine
        val headRect = RectF(cx - s * 0.32f, cy - s * 0.34f, cx + s * 0.32f, cy + s * 0.06f)
        paint.shader = LinearGradient(headRect.left, headRect.top, headRect.right, headRect.bottom, Color.WHITE, Color.parseColor("#D4E6FF"), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(headRect, s * 0.18f, s * 0.18f, paint)
        paint.shader = null
        // Glossy top-left porcelain highlight
        paint.color = Color.argb(185, 255, 255, 255)
        canvas.drawOval(cx - s * 0.24f, cy - s * 0.31f, cx + s * 0.05f, cy - s * 0.25f, paint)
        strokePaint.color = outlineInk; strokePaint.strokeWidth = s * 0.022f
        canvas.drawRoundRect(headRect, s * 0.18f, s * 0.18f, strokePaint)

        // Deep Glossy Sapphire Visor Screen with Diagonal Reflection
        val visorRect = RectF(cx - s * 0.24f, cy - s * 0.265f, cx + s * 0.24f, cy - s * 0.01f)
        paint.shader = LinearGradient(visorRect.left, visorRect.top, visorRect.right, visorRect.bottom, Color.parseColor("#1E3A6D"), Color.parseColor("#0B1636"), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(visorRect, s * 0.12f, s * 0.12f, paint)
        paint.shader = null
        // Glass reflection streak
        paint.color = Color.argb(38, 255, 255, 255)
        canvas.drawPath(Path().apply {
            moveTo(visorRect.left + s * 0.06f, visorRect.top + s * 0.02f)
            lineTo(visorRect.left + s * 0.18f, visorRect.top + s * 0.02f)
            lineTo(visorRect.left + s * 0.09f, visorRect.bottom - s * 0.02f)
            lineTo(visorRect.left + s * 0.02f, visorRect.bottom - s * 0.02f)
            close()
        }, paint)

        // Warm Rosy Cheeks
        paint.color = Color.argb(150, 244, 114, 182)
        canvas.drawOval(cx - s * 0.19f, cy - s * 0.105f, cx - s * 0.12f, cy - s * 0.065f, paint)
        canvas.drawOval(cx + s * 0.12f, cy - s * 0.105f, cx + s * 0.19f, cy - s * 0.065f, paint)

        // Expressive Glowing LED Eyes & Mouth per Mood
        when (mood) {
            Mood.STAR_EYES -> {
                paint.color = Color.parseColor("#FACC15")
                drawMiniStar(canvas, cx - s * 0.095f, cy - s * 0.16f, s * 0.058f)
                drawMiniStar(canvas, cx + s * 0.095f, cy - s * 0.16f, s * 0.058f)
                paint.color = Color.parseColor("#38BDF8")
                canvas.drawArc(cx - s * 0.085f, cy - s * 0.125f, cx + s * 0.085f, cy - s * 0.025f, 0f, 180f, true, paint)
            }
            Mood.SINGING -> {
                // Joyful arched singing eyes + open singing mouth + floating golden notes!
                strokePaint.color = Color.parseColor("#38BDF8"); strokePaint.strokeWidth = s * 0.032f
                canvas.drawArc(cx - s * 0.145f, cy - s * 0.195f, cx - s * 0.045f, cy - s * 0.115f, 195f, 150f, false, strokePaint)
                canvas.drawArc(cx + s * 0.045f, cy - s * 0.195f, cx + s * 0.145f, cy - s * 0.115f, 195f, 150f, false, strokePaint)
                paint.color = Color.parseColor("#38BDF8")
                canvas.drawOval(cx - s * 0.055f, cy - s * 0.11f, cx + s * 0.055f, cy - s * 0.03f, paint)
                paint.color = Color.parseColor("#F472B6")
                canvas.drawOval(cx - s * 0.032f, cy - s * 0.07f, cx + s * 0.032f, cy - s * 0.035f, paint)
                textPaint.color = Color.parseColor("#FDE047")
                textPaint.textSize = s * 0.12f
                canvas.drawText("♪", cx - s * 0.34f, cy - s * 0.34f - sin(animPhase * 2f) * s * 0.03f, textPaint)
                canvas.drawText("♫", cx + s * 0.35f, cy - s * 0.28f + cos(animPhase * 2f) * s * 0.03f, textPaint)
            }
            Mood.SLEEPY -> {
                strokePaint.color = Color.parseColor("#7DD3FC"); strokePaint.strokeWidth = s * 0.028f
                canvas.drawArc(cx - s * 0.14f, cy - s * 0.185f, cx - s * 0.04f, cy - s * 0.115f, 15f, 150f, false, strokePaint)
                canvas.drawArc(cx + s * 0.04f, cy - s * 0.185f, cx + s * 0.14f, cy - s * 0.115f, 15f, 150f, false, strokePaint)
                canvas.drawCircle(cx, cy - s * 0.068f, s * 0.022f, strokePaint)
                textPaint.color = Color.parseColor("#93C5FD"); textPaint.textSize = s * 0.115f
                canvas.drawText("Zzz", cx + s * 0.34f, cy - s * 0.34f, textPaint)
            }
            else -> {
                paint.color = Color.parseColor("#38BDF8")
                canvas.drawCircle(cx - s * 0.092f, cy - s * 0.155f, s * 0.044f, paint)
                canvas.drawCircle(cx + s * 0.092f, cy - s * 0.155f, s * 0.044f, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(cx - s * 0.105f, cy - s * 0.170f, s * 0.016f, paint)
                canvas.drawCircle(cx + s * 0.079f, cy - s * 0.170f, s * 0.016f, paint)
                strokePaint.color = Color.parseColor("#38BDF8"); strokePaint.strokeWidth = s * 0.030f
                canvas.drawArc(cx - s * 0.08f, cy - s * 0.135f, cx + s * 0.08f, cy - s * 0.045f, 15f, 150f, false, strokePaint)
            }
        }

        // 6. Shaded 2.5D Head Accessories
        if (mood == Mood.SLEEPY) {
            paint.shader = LinearGradient(cx - s * 0.24f, cy - s * 0.54f, cx + s * 0.34f, cy - s * 0.32f, Color.parseColor("#818CF8"), Color.parseColor("#4F46E5"), Shader.TileMode.CLAMP)
            val cap = Path().apply {
                moveTo(cx - s * 0.24f, cy - s * 0.33f)
                lineTo(cx + s * 0.24f, cy - s * 0.33f)
                lineTo(cx + s * 0.34f, cy - s * 0.54f)
                close()
            }
            canvas.drawPath(cap, paint); paint.shader = null
            paint.color = Color.parseColor("#FACC15")
            canvas.drawCircle(cx + s * 0.35f, cy - s * 0.54f, s * 0.045f, paint)
        } else {
            when (accessoryId) {
                "headphones" -> {
                    strokePaint.color = Color.parseColor("#2563EB"); strokePaint.strokeWidth = s * 0.055f
                    canvas.drawArc(cx - s * 0.36f, cy - s * 0.41f, cx + s * 0.36f, cy + s * 0.02f, 180f, 180f, false, strokePaint)
                }
                "astronaut" -> {
                    strokePaint.color = Color.argb(190, 125, 211, 252); strokePaint.strokeWidth = s * 0.035f
                    canvas.drawCircle(cx, cy - s * 0.14f, s * 0.40f, strokePaint)
                }
                "goggles", "glasses" -> {
                    strokePaint.color = Color.parseColor("#F59E0B"); strokePaint.strokeWidth = s * 0.035f
                    canvas.drawCircle(cx - s * 0.092f, cy - s * 0.155f, s * 0.072f, strokePaint)
                    canvas.drawCircle(cx + s * 0.092f, cy - s * 0.155f, s * 0.072f, strokePaint)
                }
                "crown" -> {
                    paint.shader = LinearGradient(cx, cy - s * 0.55f, cx, cy - s * 0.33f, Color.parseColor("#FEF08A"), Color.parseColor("#EAB308"), Shader.TileMode.CLAMP)
                    val crown = Path().apply {
                        moveTo(cx - s * 0.20f, cy - s * 0.33f); lineTo(cx - s * 0.23f, cy - s * 0.51f)
                        lineTo(cx - s * 0.09f, cy - s * 0.41f); lineTo(cx, cy - s * 0.56f)
                        lineTo(cx + s * 0.09f, cy - s * 0.41f); lineTo(cx + s * 0.23f, cy - s * 0.51f)
                        lineTo(cx + s * 0.20f, cy - s * 0.33f); close()
                    }
                    canvas.drawPath(crown, paint); paint.shader = null
                    strokePaint.color = Color.parseColor("#B45309"); strokePaint.strokeWidth = s * 0.018f
                    canvas.drawPath(crown, strokePaint)
                    // Crown ruby & sapphire gems
                    paint.color = Color.parseColor("#EF4444"); canvas.drawCircle(cx, cy - s * 0.39f, s * 0.026f, paint)
                    paint.color = Color.parseColor("#3B82F6")
                    canvas.drawCircle(cx - s * 0.11f, cy - s * 0.38f, s * 0.020f, paint)
                    canvas.drawCircle(cx + s * 0.11f, cy - s * 0.38f, s * 0.020f, paint)
                }
                "wizard", "hat" -> {
                    paint.shader = LinearGradient(cx, cy - s * 0.62f, cx, cy - s * 0.32f, Color.parseColor("#A78BFA"), Color.parseColor("#6D28D9"), Shader.TileMode.CLAMP)
                    val hat = Path().apply {
                        moveTo(cx - s * 0.29f, cy - s * 0.33f); lineTo(cx + s * 0.29f, cy - s * 0.33f); lineTo(cx, cy - s * 0.63f); close()
                    }
                    canvas.drawPath(hat, paint); paint.shader = null
                    strokePaint.color = Color.parseColor("#4C1D95"); strokePaint.strokeWidth = s * 0.018f
                    canvas.drawPath(hat, strokePaint)
                    paint.color = Color.parseColor("#FACC15")
                    drawMiniStar(canvas, cx, cy - s * 0.44f, s * 0.048f)
                }
            }
        }
        canvas.restore()
    }

    private fun drawLimb(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, s: Float, outline: Int) {
        paint.shader = LinearGradient(l, t, r, b, Color.WHITE, Color.parseColor("#CBDDF7"), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(l, t, r, b, s * 0.06f, s * 0.06f, paint)
        paint.shader = null
        strokePaint.color = outline; strokePaint.strokeWidth = s * 0.016f
        canvas.drawRoundRect(l, t, r, b, s * 0.06f, s * 0.06f, strokePaint)
        paint.color = Color.parseColor("#38BDF8")
        canvas.drawCircle((l + r) * 0.5f, b, s * 0.046f, paint)
        canvas.drawCircle((l + r) * 0.5f, b, s * 0.046f, strokePaint)
    }

    private fun drawMiniStar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Path()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else r * 0.42f
            val a = -PI / 2 + i * PI / 5
            val x = cx + (rad * cos(a)).toFloat(); val y = cy + (rad * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        canvas.drawPath(p, paint)
    }

    private fun drawMiniHeart(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Path().apply {
            moveTo(cx, cy + r * 0.72f)
            cubicTo(cx - r * 1.15f, cy + r * 0.05f, cx - r * 0.95f, cy - r * 0.95f, cx, cy - r * 0.25f)
            cubicTo(cx + r * 0.95f, cy - r * 0.95f, cx + r * 1.15f, cy + r * 0.05f, cx, cy + r * 0.72f)
            close()
        }
        canvas.drawPath(p, paint)
    }
}
