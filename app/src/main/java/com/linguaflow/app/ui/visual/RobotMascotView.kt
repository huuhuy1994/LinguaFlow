package com.linguaflow.app.ui.visual

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * LinguaFlow Kids v9.0 — Glossy 3D Porcelain Robot Lingua on Floating 3D Sky Pedestal:
 * - Renders real Pixar-style 3D porcelain robot WebP poses (`robot_3d_happy`, `robot_3d_star`,
 *   `robot_3d_singing`, `robot_3d_listening`, `robot_3d_tickle`, `robot_3d_sleepy`) with
 *   customizable 4 porcelain body colors (`sky_white`, `cotton_pink`, `mint_aqua`, `honey_gold`),
 *   3D accessories (`crown`, `wings`, `headphones`, `astronaut`, `goggles`, `wizard`, `cape`),
 *   subtle accelerometer parallax tilt, and direct touch reactions (Tickle vs High-Five)!
 */
class RobotMascotView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr), SensorEventListener {

    enum class Mood { HAPPY, STAR_EYES, SINGING, LISTENING, TICKLE, ENCOURAGING, SLEEPY }

    private var accessoryId: String = "none"
    private var colorId: String = "sky_white"
    private var showPedestal: Boolean = true
    private var mood: Mood = Mood.HAPPY
    private var hopOffset = 0f
    private var wiggleDeg = 0f
    private var animPhase = 0f
    private var tiltX = 0f
    private var tiltY = 0f

    var onBodyTickled: (() -> Unit)? = null
    var onHandHighFive: (() -> Unit)? = null

    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val srcRect = Rect()
    private val dstRect = RectF()
    private val pedRect = RectF()

    private val sensorMgr = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelSensor = sensorMgr?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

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
        try {
            if (accelSensor != null) {
                sensorMgr?.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_UI)
            }
        } catch (_: Throwable) {}
    }

    override fun onDetachedFromWindow() {
        idleAnimator.cancel()
        try { sensorMgr?.unregisterListener(this) } catch (_: Throwable) {}
        super.onDetachedFromWindow()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val vals = event?.values ?: return
        if (vals.size >= 2) {
            tiltX = (vals[0] * -1.4f).coerceIn(-10f, 10f)
            tiltY = ((vals[1] - 5f) * 1.1f).coerceIn(-8f, 8f)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    fun setAccessory(id: String) {
        accessoryId = id
        invalidate()
    }

    fun setRobotColor(id: String) {
        colorId = id
        invalidate()
    }

    fun setShowPedestal(show: Boolean) {
        showPedestal = show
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

    fun triggerTickle() {
        mood = Mood.TICKLE
        ValueAnimator.ofFloat(0f, -12f, 12f, -9f, 9f, 0f).apply {
            duration = 560L
            addUpdateListener {
                wiggleDeg = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun triggerHighFive() {
        mood = Mood.STAR_EYES
        ValueAnimator.ofFloat(0f, -24f, 0f).apply {
            duration = 480L
            addUpdateListener {
                hopOffset = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private var downTouchX = 0f
    private var downTouchY = 0f

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val hasCustomZones = onHandHighFive != null || onBodyTickled != null
        if (!hasCustomZones) return super.onTouchEvent(event)

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downTouchX = event.x; downTouchY = event.y
                return true
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - downTouchX; val dy = event.y - downTouchY
                if (dx * dx + dy * dy < 36f * 36f && width > 0 && height > 0) {
                    val rx = event.x / width.toFloat()
                    val ry = event.y / height.toFloat()
                    when {
                        (rx < 0.28f || rx > 0.72f) && ry in 0.32f..0.74f && onHandHighFive != null -> {
                            triggerHighFive()
                            onHandHighFive?.invoke()
                        }
                        ry in 0.46f..0.82f && onBodyTickled != null -> {
                            triggerTickle()
                            onBodyTickled?.invoke()
                        }
                        else -> performClick()
                    }
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean = super.performClick()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val s = min(w, h)
        val floatY = sin(animPhase) * (s * if (mood == Mood.SLEEPY) 0.012f else 0.024f)
        val cx = w * 0.5f + tiltX * 0.45f
        val baseBotY = if (showPedestal) h * 0.85f else h * 0.94f

        // 1. Floating 3D Sky-Blue Pedestal + Soft Ground Contact Shadow
        if (showPedestal) {
            val pedCx = w * 0.5f
            val pedCy = h * 0.86f
            val pw = s * 0.58f
            val ph = s * 0.14f
            val lipH = s * 0.048f

            // Ground shadow below floating pedestal
            paint.shader = null
            paint.color = Color.argb(38, 15, 23, 52)
            canvas.drawOval(pedCx - pw * 0.52f, pedCy + ph * 0.55f, pedCx + pw * 0.52f, pedCy + ph * 0.98f, paint)

            // 3D Extruded Pedestal Lip
            pedRect.set(pedCx - pw * 0.5f, pedCy - ph * 0.5f + lipH, pedCx + pw * 0.5f, pedCy + ph * 0.5f + lipH)
            paint.color = Color.parseColor("#2563EB")
            canvas.drawRoundRect(pedRect, ph * 0.5f, ph * 0.5f, paint)

            // 3D Pedestal Top Face
            pedRect.set(pedCx - pw * 0.5f, pedCy - ph * 0.5f, pedCx + pw * 0.5f, pedCy + ph * 0.5f)
            paint.shader = LinearGradient(pedRect.left, pedRect.top, pedRect.right, pedRect.bottom, Color.parseColor("#BAE6FD"), Color.parseColor("#38BDF8"), Shader.TileMode.CLAMP)
            canvas.drawRoundRect(pedRect, ph * 0.5f, ph * 0.5f, paint)
            paint.shader = null
            strokePaint.color = Color.WHITE; strokePaint.strokeWidth = s * 0.015f
            canvas.drawRoundRect(pedRect, ph * 0.5f, ph * 0.5f, strokePaint)
        }

        // Contact shadow right under robot feet
        val shadowScale = (1f - (-hopOffset / 52f)).coerceIn(0.62f, 1.05f)
        paint.shader = null
        paint.color = Color.argb(46, 15, 23, 52)
        canvas.drawOval(
            cx - s * 0.22f * shadowScale, baseBotY - s * 0.045f,
            cx + s * 0.22f * shadowScale, baseBotY + s * 0.025f, paint
        )

        // 2. Back Accessories (3D Angel Wings or Superhero Cape)
        val robotTopY = baseBotY - s * 0.80f + hopOffset + floatY + tiltY * 0.35f
        val robotBotY = baseBotY + hopOffset + floatY + tiltY * 0.35f
        val midY = (robotTopY + robotBotY) * 0.54f

        canvas.save()
        canvas.rotate(wiggleDeg, cx, midY)

        if (accessoryId == "wings") {
            val flap = sin(animPhase * 2.4f) * s * 0.035f
            paint.shader = LinearGradient(cx, midY - s * 0.12f, cx, midY + s * 0.14f, Color.WHITE, Color.parseColor("#BAE6FD"), Shader.TileMode.CLAMP)
            val leftWing = Path().apply {
                moveTo(cx - s * 0.14f, midY)
                cubicTo(cx - s * 0.42f, midY - s * 0.22f - flap, cx - s * 0.46f, midY + s * 0.06f, cx - s * 0.18f, midY + s * 0.10f)
                close()
            }
            val rightWing = Path().apply {
                moveTo(cx + s * 0.14f, midY)
                cubicTo(cx + s * 0.42f, midY - s * 0.22f - flap, cx + s * 0.46f, midY + s * 0.06f, cx + s * 0.18f, midY + s * 0.10f)
                close()
            }
            canvas.drawPath(leftWing, paint); canvas.drawPath(rightWing, paint)
            paint.shader = null
            strokePaint.color = Color.parseColor("#38BDF8"); strokePaint.strokeWidth = s * 0.016f
            canvas.drawPath(leftWing, strokePaint); canvas.drawPath(rightWing, strokePaint)
        } else if (accessoryId == "cape") {
            val flap = sin(animPhase * 1.8f) * s * 0.03f
            paint.shader = LinearGradient(cx, midY - s * 0.05f, cx, robotBotY, Color.parseColor("#F87171"), Color.parseColor("#DC2626"), Shader.TileMode.CLAMP)
            val cape = Path().apply {
                moveTo(cx - s * 0.18f, midY - s * 0.04f); lineTo(cx + s * 0.18f, midY - s * 0.04f)
                lineTo(cx + s * 0.34f + flap, robotBotY - s * 0.03f); lineTo(cx - s * 0.34f - flap, robotBotY - s * 0.03f); close()
            }
            canvas.drawPath(cape, paint); paint.shader = null
        }

        // 3. Draw Glossy 3D Porcelain Robot WebP Pose!
        val poseKey = when (mood) {
            Mood.STAR_EYES -> "robot_3d_star"
            Mood.SINGING -> "robot_3d_singing"
            Mood.LISTENING, Mood.ENCOURAGING -> "robot_3d_listening"
            Mood.TICKLE -> "robot_3d_tickle"
            Mood.SLEEPY -> "robot_3d_sleepy"
            else -> "robot_3d_happy"
        }

        bmpPaint.colorFilter = when (colorId) {
            "cotton_pink" -> PorterDuffColorFilter(Color.argb(42, 244, 114, 182), PorterDuff.Mode.SRC_ATOP)
            "mint_aqua" -> PorterDuffColorFilter(Color.argb(42, 52, 211, 153), PorterDuff.Mode.SRC_ATOP)
            "honey_gold" -> PorterDuffColorFilter(Color.argb(46, 251, 191, 36), PorterDuff.Mode.SRC_ATOP)
            else -> null
        }

        val robotSize = s * 0.84f
        dstRect.set(cx - robotSize * 0.5f, robotBotY - robotSize, cx + robotSize * 0.5f, robotBotY)

        val bmp = ArtBitmapCache.getRobot3dBitmap(context, poseKey)
        if (bmp != null) {
            srcRect.set(0, 0, bmp.width, bmp.height)
            canvas.drawBitmap(bmp, srcRect, dstRect, bmpPaint)
        }
        bmpPaint.colorFilter = null

        // 4. Layered 3D Head Accessories (Golden Crown, DJ Headphones, Astronaut Bubble, Goggles, Wizard Hat)
        val headTopY = dstRect.top + robotSize * 0.13f
        val headCenterY = dstRect.top + robotSize * 0.34f
        when (accessoryId) {
            "crown" -> {
                paint.shader = LinearGradient(cx, headTopY - s * 0.16f, cx, headTopY + s * 0.02f, Color.parseColor("#FEF08A"), Color.parseColor("#EAB308"), Shader.TileMode.CLAMP)
                val crown = Path().apply {
                    moveTo(cx - s * 0.15f, headTopY + s * 0.01f); lineTo(cx - s * 0.18f, headTopY - s * 0.13f)
                    lineTo(cx - s * 0.07f, headTopY - s * 0.05f); lineTo(cx, headTopY - s * 0.16f)
                    lineTo(cx + s * 0.07f, headTopY - s * 0.05f); lineTo(cx + s * 0.18f, headTopY - s * 0.13f)
                    lineTo(cx + s * 0.15f, headTopY + s * 0.01f); close()
                }
                canvas.drawPath(crown, paint); paint.shader = null
                strokePaint.color = Color.parseColor("#B45309"); strokePaint.strokeWidth = s * 0.016f
                canvas.drawPath(crown, strokePaint)
                paint.color = Color.parseColor("#EF4444"); canvas.drawCircle(cx, headTopY - s * 0.04f, s * 0.020f, paint)
            }
            "headphones" -> {
                strokePaint.color = Color.parseColor("#2563EB"); strokePaint.strokeWidth = s * 0.042f
                canvas.drawArc(cx - s * 0.28f, headTopY - s * 0.06f, cx + s * 0.28f, headCenterY + s * 0.08f, 180f, 180f, false, strokePaint)
            }
            "astronaut" -> {
                strokePaint.color = Color.argb(195, 125, 211, 252); strokePaint.strokeWidth = s * 0.028f
                canvas.drawCircle(cx, headCenterY, s * 0.30f, strokePaint)
            }
            "goggles", "glasses" -> {
                strokePaint.color = Color.parseColor("#F59E0B"); strokePaint.strokeWidth = s * 0.028f
                canvas.drawCircle(cx - s * 0.07f, headCenterY - s * 0.01f, s * 0.055f, strokePaint)
                canvas.drawCircle(cx + s * 0.07f, headCenterY - s * 0.01f, s * 0.055f, strokePaint)
            }
            "wizard", "hat" -> {
                paint.shader = LinearGradient(cx, headTopY - s * 0.22f, cx, headTopY + s * 0.02f, Color.parseColor("#A78BFA"), Color.parseColor("#6D28D9"), Shader.TileMode.CLAMP)
                val hat = Path().apply {
                    moveTo(cx - s * 0.22f, headTopY + s * 0.01f); lineTo(cx + s * 0.22f, headTopY + s * 0.01f); lineTo(cx, headTopY - s * 0.22f); close()
                }
                canvas.drawPath(hat, paint); paint.shader = null
                strokePaint.color = Color.parseColor("#4C1D95"); strokePaint.strokeWidth = s * 0.016f
                canvas.drawPath(hat, strokePaint)
            }
        }

        // 5. Pulsing Soundwave Arcs when LISTENING
        if (mood == Mood.LISTENING) {
            val pulse = (sin(animPhase * 2.8f) + 1f) * 0.5f
            strokePaint.strokeWidth = s * 0.022f
            for (k in 0..1) {
                strokePaint.color = Color.argb((190 - k * 55 + 45 * pulse).toInt().coerceIn(40, 255), 56, 189, 248)
                val rr = s * (0.06f + k * 0.048f + pulse * 0.025f)
                canvas.drawArc(cx - s * 0.30f - rr, headCenterY - rr, cx - s * 0.30f + rr, headCenterY + rr, 118f, 124f, false, strokePaint)
                canvas.drawArc(cx + s * 0.30f - rr, headCenterY - rr, cx + s * 0.30f + rr, headCenterY + rr, -62f, 124f, false, strokePaint)
            }
        }

        canvas.restore()
    }
}
