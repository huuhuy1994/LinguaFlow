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
    /** Đứng yên: dùng cho ảnh xem trước phụ kiện, không chạy hoạt hình và không đọc cảm biến nghiêng. */
    private var still = false

    fun setStill() {
        still = true
        idleAnimator.cancel()
        invalidate()
    }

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
    private val seen = Rect()
    private var lastTick = 0L
    private val dstRect = RectF()
    private val pedRect = RectF()

    private val sensorMgr = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelSensor = sensorMgr?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val idleAnimator = ValueAnimator.ofFloat(0f, (2.0 * PI).toFloat()).apply {
        duration = 2800L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            val now = android.os.SystemClock.uptimeMillis()
            if (now - lastTick < 32L || !getGlobalVisibleRect(seen)) return@addUpdateListener
            lastTick = now
            animPhase = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (still) return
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
        // Màu bóng đổ ở trên rất trong suốt, mà nét tô chuyển màu dùng lại độ trong suốt đó: phải trả về đặc,
        // nếu không vương miện, mũ và áo choàng chỉ hiện mờ mờ.
        paint.color = Color.BLACK

        // 2. Tư thế robot và vị trí đầu, thân trong tư thế đó
        val poseKey = when (mood) {
            Mood.STAR_EYES -> "robot_3d_star"
            Mood.SINGING -> "robot_3d_singing"
            Mood.LISTENING, Mood.ENCOURAGING -> "robot_3d_listening"
            Mood.TICKLE -> "robot_3d_tickle"
            Mood.SLEEPY -> "robot_3d_sleepy"
            else -> "robot_3d_happy"
        }

        val pose = POSES[poseKey] ?: POSES.getValue("robot_3d_happy")
        val robotSize = s * 0.84f
        dstRect.set(cx - robotSize * 0.5f, robotBotY - robotSize, cx + robotSize * 0.5f, robotBotY)

        // 3. Đồ mặc sau lưng, vẽ theo tỉ lệ của tranh robot (0..1)
        if (accessoryId == "wings" || accessoryId == "cape") {
            canvas.save()
            canvas.translate(dstRect.left, dstRect.top)
            canvas.scale(robotSize / 100f, robotSize / 100f)
            if (accessoryId == "wings") drawWings(canvas, pose.bodyX * 100f) else drawCape(canvas, pose.bodyX * 100f)
            canvas.restore()
        }

        bmpPaint.colorFilter = when (colorId) {
            "cotton_pink" -> PorterDuffColorFilter(Color.argb(42, 244, 114, 182), PorterDuff.Mode.SRC_ATOP)
            "mint_aqua" -> PorterDuffColorFilter(Color.argb(42, 52, 211, 153), PorterDuff.Mode.SRC_ATOP)
            "honey_gold" -> PorterDuffColorFilter(Color.argb(46, 251, 191, 36), PorterDuff.Mode.SRC_ATOP)
            else -> null
        }

        val bmp = ArtBitmapCache.getRobot3dBitmap(context, poseKey)
        if (bmp != null) {
            srcRect.set(0, 0, bmp.width, bmp.height)
            canvas.drawBitmap(bmp, srcRect, dstRect, bmpPaint)
        }
        bmpPaint.colorFilter = null

        // 4. Đồ đội đầu: gốc tọa độ đặt giữa đầu và nghiêng theo đầu của từng tư thế
        canvas.save()
        canvas.translate(dstRect.left + pose.headX * robotSize, dstRect.top + HEAD_Y * robotSize)
        canvas.rotate(pose.tilt)
        canvas.scale(robotSize / 100f, robotSize / 100f)
        when (accessoryId) {
            "crown" -> drawCrown(canvas)
            "headphones" -> drawHeadphones(canvas)
            "astronaut" -> drawSpaceHelmet(canvas)
            "goggles", "glasses" -> drawGoggles(canvas)
            "wizard", "hat" -> drawWizardHat(canvas)
        }
        canvas.restore()
        val headCenterY = dstRect.top + robotSize * HEAD_Y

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

    // ------------------------------------------------------------------ Phụ kiện. Đơn vị: 100 = chiều cao tranh robot

    private fun fill(color: String) { paint.shader = null; paint.color = Color.parseColor(color) }

    private fun outline(color: String, width: Float) { strokePaint.color = Color.parseColor(color); strokePaint.strokeWidth = width }

    private fun drawWings(canvas: Canvas, bodyX: Float) {
        val flap = sin(animPhase * 2.4f) * 2.5f
        for (side in intArrayOf(-1, 1)) {
            val wing = Path().apply {
                moveTo(bodyX + side * 10f, 64f)
                cubicTo(bodyX + side * 20f, 46f - flap, bodyX + side * 40f, 38f - flap, bodyX + side * 49f, 45f - flap)
                cubicTo(bodyX + side * 50f, 53f, bodyX + side * 47f, 57f, bodyX + side * 42f, 59f)
                cubicTo(bodyX + side * 43f, 65f, bodyX + side * 38f, 69f, bodyX + side * 33f, 69f)
                cubicTo(bodyX + side * 31f, 75f, bodyX + side * 18f, 77f, bodyX + side * 10f, 72f)
                close()
            }
            paint.color = Color.BLACK
            paint.shader = LinearGradient(0f, 40f, 0f, 76f, Color.WHITE, Color.parseColor("#BFE3FF"), Shader.TileMode.CLAMP)
            canvas.drawPath(wing, paint); paint.shader = null
            outline("#5AAEEB", 1.2f)
            canvas.drawPath(wing, strokePaint)
            canvas.drawArc(bodyX + side * 27f - 12f, 50f, bodyX + side * 27f + 12f, 64f, if (side > 0) 10f else 80f, 90f, false, strokePaint)
        }
    }

    private fun drawCape(canvas: Canvas, bodyX: Float) {
        val flap = sin(animPhase * 1.8f) * 2f
        val hem = 93f
        val cape = Path().apply {
            moveTo(bodyX - 15f, 55f)
            cubicTo(bodyX - 27f, 62f, bodyX - 34f - flap, 80f, bodyX - 38f - flap, hem)
            quadTo(bodyX - 26f, hem + 5f, bodyX - 13f, hem)
            quadTo(bodyX, hem + 5f, bodyX + 13f, hem)
            quadTo(bodyX + 26f, hem + 5f, bodyX + 38f + flap, hem)
            cubicTo(bodyX + 34f + flap, 80f, bodyX + 27f, 62f, bodyX + 15f, 55f)
            close()
        }
        paint.color = Color.BLACK
        paint.shader = LinearGradient(0f, 55f, 0f, hem, Color.parseColor("#F43F5E"), Color.parseColor("#B91C1C"), Shader.TileMode.CLAMP)
        canvas.drawPath(cape, paint); paint.shader = null
        outline("#7F1D1D", 1.2f)
        canvas.drawPath(cape, strokePaint)
    }

    private fun drawCrown(canvas: Canvas) {
        val crown = Path().apply {
            moveTo(-15f, -21.5f); lineTo(-18.5f, -36f); lineTo(-7.5f, -28.5f); lineTo(0f, -39.5f)
            lineTo(7.5f, -28.5f); lineTo(18.5f, -36f); lineTo(15f, -21.5f)
            quadTo(0f, -25f, -15f, -21.5f); close()
        }
        paint.color = Color.BLACK
        paint.shader = LinearGradient(0f, -39f, 0f, -21f, Color.parseColor("#FFE98A"), Color.parseColor("#F0A80B"), Shader.TileMode.CLAMP)
        canvas.drawPath(crown, paint); paint.shader = null
        outline("#A85A08", 1.4f)
        canvas.drawPath(crown, strokePaint)
        fill("#EF4444"); canvas.drawCircle(0f, -27.5f, 2f, paint)
        fill("#3B82F6"); canvas.drawCircle(-10f, -26.2f, 1.4f, paint); canvas.drawCircle(10f, -26.2f, 1.4f, paint)
    }

    private fun drawHeadphones(canvas: Canvas) {
        outline("#4C1D95", 5.2f)
        canvas.drawArc(-30.5f, -29.5f, 30.5f, 29.5f, 188f, 164f, false, strokePaint)
        outline("#8B5CF6", 3.2f)
        canvas.drawArc(-30.5f, -29.5f, 30.5f, 29.5f, 188f, 164f, false, strokePaint)
        for (side in intArrayOf(-1, 1)) {
            val x = side * 30f
            fill("#4C1D95"); canvas.drawRoundRect(x - 5.2f, -9.8f, x + 5.2f, 9.8f, 5f, 5f, paint)
            fill("#A78BFA"); canvas.drawRoundRect(x - 3.6f, -8f, x + 3.6f, 8f, 3.6f, 3.6f, paint)
        }
    }

    private fun drawSpaceHelmet(canvas: Canvas) {
        paint.shader = null
        paint.color = Color.argb(46, 125, 211, 252)
        canvas.drawCircle(0f, -6f, 32.5f, paint)
        outline("#7CC7F2", 2f)
        canvas.drawCircle(0f, -6f, 32.5f, strokePaint)
        strokePaint.color = Color.argb(220, 255, 255, 255); strokePaint.strokeWidth = 2.6f
        canvas.drawArc(-26.5f, -32.5f, 26.5f, 20.5f, 200f, 42f, false, strokePaint)
        fill("#F97316"); canvas.drawRoundRect(-17f, 22.5f, 17f, 26.5f, 2.5f, 2.5f, paint)
    }

    private fun drawGoggles(canvas: Canvas) {
        outline("#C2410C", 3f)
        canvas.drawLine(-25.5f, -2f, -19f, -2f, strokePaint)
        canvas.drawLine(19f, -2f, 25.5f, -2f, strokePaint)
        canvas.drawLine(-3f, -2.5f, 3f, -2.5f, strokePaint)
        for (side in intArrayOf(-1, 1)) {
            paint.shader = null
            paint.color = Color.argb(70, 56, 189, 248)
            canvas.drawCircle(side * 10.8f, -2f, 8.5f, paint)
            outline("#FB923C", 2.6f)
            canvas.drawCircle(side * 10.8f, -2f, 8.5f, strokePaint)
        }
    }

    private fun drawWizardHat(canvas: Canvas) {
        val hat = Path().apply {
            moveTo(-17f, -22.5f)
            cubicTo(-13f, -30f, -8f, -38f, 4.5f, -43.5f)
            cubicTo(6f, -37f, 12f, -30f, 17f, -22.5f)
            quadTo(0f, -27.5f, -17f, -22.5f); close()
        }
        paint.color = Color.BLACK
        paint.shader = LinearGradient(0f, -43f, 0f, -20f, Color.parseColor("#A78BFA"), Color.parseColor("#5B21B6"), Shader.TileMode.CLAMP)
        canvas.drawPath(hat, paint)
        canvas.drawOval(-29f, -26.2f, 29f, -17.8f, paint); paint.shader = null
        outline("#3B0F87", 1.2f)
        canvas.drawPath(hat, strokePaint)
        canvas.drawOval(-29f, -26.2f, 29f, -17.8f, strokePaint)
        outline("#FBBF24", 2.4f)
        canvas.drawArc(-16.5f, -29f, 16.5f, -22.2f, 200f, 140f, false, strokePaint)
        fill("#FDE047"); canvas.drawCircle(-2f, -32.5f, 1.7f, paint); canvas.drawCircle(5.5f, -34.5f, 1.1f, paint)
    }

    /** Vị trí đầu và thân trong từng tranh tư thế, tính theo tỉ lệ của tranh. [tilt]: độ nghiêng của đầu. */
    private class Pose(val headX: Float, val tilt: Float, val bodyX: Float)

    private companion object {
        const val HEAD_Y = 0.32f
        val POSES = mapOf(
            "robot_3d_happy" to Pose(0.550f, 0f, 0.550f),
            "robot_3d_star" to Pose(0.502f, 0f, 0.500f),
            "robot_3d_singing" to Pose(0.500f, 6f, 0.450f),
            "robot_3d_listening" to Pose(0.525f, -6f, 0.565f),
            "robot_3d_tickle" to Pose(0.550f, 7f, 0.500f),
            "robot_3d_sleepy" to Pose(0.500f, -6f, 0.520f)
        )
    }
}
