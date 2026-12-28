package com.linguaflow.app.ui.visual

import com.linguaflow.app.ui.theme.KidsFonts
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.linguaflow.app.core.model.Lesson
import com.linguaflow.app.core.profile.ProfileManager
import kotlin.math.hypot
import kotlin.math.sin

class TreasureMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var lessons: List<Lesson> = emptyList()
    private var darkMode: Boolean = false
    private var onLessonSelected: ((Lesson) -> Unit)? = null
    private val nodes = mutableListOf<Triple<Float, Float, Lesson>>()

    private val density get() = resources.displayMetrics.density
    private val stepHeightPx get() = 116f * density
    private val nodeRadiusPx get() = 38f * density

    private val pathPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; typeface = KidsFonts.bold(context)
    }

    fun bind(list: List<Lesson>, isDark: Boolean, onSelect: (Lesson) -> Unit) {
        lessons = list; darkMode = isDark; onLessonSelected = onSelect; requestLayout(); invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val totalH = ((lessons.size.coerceAtLeast(1) * stepHeightPx) + 84f * density).toInt()
        setMeasuredDimension(w, totalH)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val hitR = nodeRadiusPx * 1.35f
            for ((nx, ny, lesson) in nodes) {
                if (hypot(event.x - nx, event.y - ny) <= hitR) {
                    onLessonSelected?.invoke(lesson); performClick(); return true
                }
            }
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (lessons.isEmpty() || width <= 0) return
        val w = width.toFloat(); val cx = w / 2f; val amp = w * 0.25f

        nodes.clear()
        val curve = Path()
        lessons.forEachIndexed { idx, l ->
            val nx = cx + (sin(idx * 0.95) * amp).toFloat()
            val ny = 58f * density + idx * stepHeightPx
            nodes.add(Triple(nx, ny, l))
            if (idx == 0) curve.moveTo(nx, ny) else curve.lineTo(nx, ny)
        }

        pathPaint.strokeWidth = 10f * density
        pathPaint.color = if (darkMode) Color.argb(120, 148, 163, 184) else Color.argb(160, 251, 191, 36)
        pathPaint.pathEffect = DashPathEffect(floatArrayOf(18f * density, 14f * density), 0f)
        canvas.drawPath(curve, pathPaint)

        val profile = ProfileManager.getActiveProfile()
        val nextLessonId = ProfileManager.nextRecommendedLesson(profile).id

        for ((nx, ny, l) in nodes) {
            val pct = ProfileManager.getLessonPct(l.id, profile)
            val isNext = l.id == nextLessonId
            val isDone = pct == 100
            val stars = profile.lessonStars[l.id] ?: 0

            if (isNext) {
                fillPaint.color = Color.argb(80, 59, 130, 246)
                canvas.drawCircle(nx, ny, nodeRadiusPx * 1.32f, fillPaint)
            }
            fillPaint.color = when {
                isDone -> Color.parseColor("#22C55E")
                isNext -> Color.parseColor("#2563EB")
                else -> if (darkMode) Color.parseColor("#28396E") else Color.WHITE
            }
            canvas.drawCircle(nx, ny, nodeRadiusPx, fillPaint)

            pathPaint.pathEffect = null; pathPaint.strokeWidth = 3f * density; pathPaint.color = Color.WHITE
            canvas.drawCircle(nx, ny, nodeRadiusPx, pathPaint)

            textPaint.textSize = 30f * density; textPaint.color = Color.WHITE
            val fm = textPaint.fontMetrics
            canvas.drawText(l.emoji, nx, ny - (fm.ascent + fm.descent) / 2f, textPaint)

            textPaint.color = if (darkMode) Color.parseColor("#F1F5FF") else Color.parseColor("#12224A")
            textPaint.textSize = 13.5f * density
            canvas.drawText("Bài ${l.no} · ${l.title}", nx, ny + nodeRadiusPx + 18f * density, textPaint)

            if (stars > 0) {
                textPaint.color = Color.parseColor("#F59E0B"); textPaint.textSize = 13f * density
                canvas.drawText("★".repeat(stars) + "☆".repeat(3 - stars), nx, ny + nodeRadiusPx + 35f * density, textPaint)
            }
        }
    }
}
