package com.linguaflow.app.ui.visual

import com.linguaflow.app.ui.theme.KidsFonts
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * LinguaFlow Kids v8.4 — Storybook 3-Step Golden Star & 2.5D Treasure Chest Progress Bar:
 * Matches Sketch 1: clean white floating pill bar with warm golden progress fill,
 * 3 large 3D golden stars along the track, and a real 2.5D wooden Treasure Chest at the right end!
 */
class TreasureQuestBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var stepsDone = booleanArrayOf(false, false, false)
    private var chestClaimed = false
    private var darkMode = false
    var onStepTapped: ((stepIdx: Int) -> Unit)? = null // 0=Learn, 1=Play, 2=Lingua, 3=Chest

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = KidsFonts.bold(context)
    }
    private val rect = RectF()
    private val clipPath = Path()

    fun bind(done: List<Boolean>, claimed: Boolean, isDark: Boolean) {
        stepsDone = booleanArrayOf(
            done.getOrElse(0) { false },
            done.getOrElse(1) { false },
            done.getOrElse(2) { false }
        )
        chestClaimed = claimed
        darkMode = isDark
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP && width > 0) {
            val ratio = event.x / width.toFloat()
            val idx = when {
                ratio >= 0.76f -> 3
                ratio >= 0.50f -> 2
                ratio >= 0.25f -> 1
                else -> 0
            }
            onStepTapped?.invoke(idx)
            performClick()
            return true
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val d = resources.displayMetrics.density
        val padX = 18f * d
        val trackCy = h * 0.37f
        val trackH = 18f * d
        val chestSize = 58f * d
        val trackLeft = padX
        val trackRight = w - chestSize - 26f * d

        // 1. Track groove
        rect.set(trackLeft, trackCy - trackH * 0.5f, trackRight, trackCy + trackH * 0.5f)
        paint.shader = null
        paint.color = if (darkMode) Color.parseColor("#334155") else Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(rect, trackH * 0.5f, trackH * 0.5f, paint)

        // 2. Golden progress fill
        val completedCount = stepsDone.count { it }
        val fillFrac = when (completedCount) {
            0 -> 0.07f
            1 -> 0.36f
            2 -> 0.70f
            else -> 1.0f
        }
        val fillRight = trackLeft + (trackRight - trackLeft) * fillFrac
        rect.set(trackLeft, trackCy - trackH * 0.5f, fillRight, trackCy + trackH * 0.5f)
        paint.shader = LinearGradient(trackLeft, trackCy - trackH, fillRight, trackCy + trackH, Color.parseColor("#FDE047"), Color.parseColor("#F59E0B"), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, trackH * 0.5f, trackH * 0.5f, paint)
        paint.shader = null

        // 3. Three 3D Golden Star Milestones + crisp labels underneath
        val labels = listOf("Học", "Chơi", "Lingua")
        val fractions = listOf(0.20f, 0.54f, 0.88f)
        for (i in 0..2) {
            val sx = trackLeft + (trackRight - trackLeft) * fractions[i]
            val ok = stepsDone[i]
            val starR = 21f * d
            if (ok) {
                paint.color = Color.argb(75, 250, 204, 21)
                canvas.drawCircle(sx, trackCy, starR * 1.25f, paint)
            }
            paint.color = if (ok) Color.parseColor("#F59E0B") else Color.parseColor(if (darkMode) "#475569" else "#CBD5E1")
            drawStar(canvas, sx, trackCy, starR)
            paint.color = if (ok) Color.parseColor("#FEF08A") else Color.parseColor(if (darkMode) "#64748B" else "#F1F5F9")
            drawStar(canvas, sx, trackCy, starR * 0.72f)

            txtPaint.textSize = 15f * d
            txtPaint.color = if (ok) Color.parseColor("#D97706") else Color.parseColor(if (darkMode) "#CBD5E1" else "#64748B")
            canvas.drawText(if (ok) "${labels[i]} ✓" else labels[i], sx, h - 17f * d, txtPaint)
        }

        // 4. Real 2.5D Wooden Treasure Chest at the right end!
        val chestL = w - chestSize - 14f * d
        val chestT = trackCy - chestSize * 0.46f
        val chestReady = completedCount == 3 && !chestClaimed
        if (chestReady) {
            paint.color = Color.argb(95, 250, 204, 21)
            canvas.drawCircle(chestL + chestSize * 0.5f, chestT + chestSize * 0.5f, chestSize * 0.62f, paint)
        }
        rect.set(chestL, chestT, chestL + chestSize, chestT + chestSize)
        val chestBmp = ArtBitmapCache.getWebpBitmap(context, "treasure")
        if (chestBmp != null) {
            clipPath.reset(); clipPath.addRoundRect(rect, 12f * d, 12f * d, Path.Direction.CW)
            canvas.save(); canvas.clipPath(clipPath)
            canvas.drawBitmap(chestBmp, null, rect, bmpPaint)
            canvas.restore()
            stroke.strokeWidth = 2f * d
            stroke.color = if (chestReady) Color.parseColor("#F59E0B") else Color.parseColor("#FDE68A")
            canvas.drawRoundRect(rect, 12f * d, 12f * d, stroke)
        }
        txtPaint.textSize = 15f * d
        txtPaint.color = if (chestReady) Color.parseColor("#EA580C") else Color.parseColor(if (darkMode) "#FDE68A" else "#92400E")
        canvas.drawText(if (chestClaimed) "Đã mở" else if (chestReady) "Mở quà!" else "Kho báu", chestL + chestSize * 0.5f, h - 17f * d, txtPaint)
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Path()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else r * 0.44f
            val a = -PI / 2 + i * PI / 5
            val x = cx + (rad * cos(a)).toFloat(); val y = cy + (rad * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close(); canvas.drawPath(p, paint)
    }
}
