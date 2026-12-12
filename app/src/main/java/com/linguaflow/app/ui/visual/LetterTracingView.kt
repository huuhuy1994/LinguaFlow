package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

class LetterTracingView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) : View(context, attrs, defStyleAttr) {
    private var glyph = "A"; private var darkMode = false
    private val userPaths = mutableListOf<Path>(); private var currentPath: Path? = null
    private var drawnDistancePx = 0f; private var lastX = 0f; private var lastY = 0f; private var completedNotified = false
    var onTraceCompleted: (() -> Unit)? = null

    private val guideFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    private val guideStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f) }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FACC15") }

    fun setCharacter(ch: String, isDark: Boolean) { glyph = ch; darkMode = isDark; clearTrace() }
    fun clearTrace() { userPaths.clear(); currentPath = null; drawnDistancePx = 0f; completedNotified = false; invalidate() }
    fun progressPercent(): Int = ((drawnDistancePx / width.coerceAtLeast(300) / 1.45f) * 100f).toInt().coerceIn(0, 100)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        when (event.action) {
            MotionEvent.ACTION_DOWN -> { val p = Path().apply { moveTo(event.x, event.y) }; currentPath = p; userPaths.add(p); lastX = event.x; lastY = event.y; invalidate() }
            MotionEvent.ACTION_MOVE -> {
                currentPath?.lineTo(event.x, event.y); drawnDistancePx += hypot(event.x - lastX, event.y - lastY); lastX = event.x; lastY = event.y
                if (!completedNotified && progressPercent() >= 100) { completedNotified = true; onTraceCompleted?.invoke() }
                invalidate()
            }
            MotionEvent.ACTION_UP -> { currentPath = null; performClick() }
        }
        return true
    }
    override fun performClick(): Boolean = super.performClick()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f || h <= 0f) return
        val cx = w / 2f; val cy = h / 2f
        guideStrokePaint.strokeWidth = 3f; guideStrokePaint.color = if (darkMode) Color.argb(65, 148, 163, 184) else Color.argb(85, 100, 116, 139)
        canvas.drawLine(w * 0.08f, h * 0.22f, w * 0.92f, h * 0.22f, guideStrokePaint)
        canvas.drawLine(w * 0.08f, h * 0.50f, w * 0.92f, h * 0.50f, guideStrokePaint)
        canvas.drawLine(w * 0.08f, h * 0.78f, w * 0.92f, h * 0.78f, guideStrokePaint)
        val tSize = minOf(w, h) * 0.72f
        guideFillPaint.textSize = tSize; guideFillPaint.color = if (darkMode) Color.argb(46, 147, 197, 253) else Color.argb(50, 37, 99, 235)
        val fm = guideFillPaint.fontMetrics; val baseY = cy - (fm.ascent + fm.descent) / 2f
        canvas.drawText(glyph, cx, baseY, guideFillPaint)
        guideStrokePaint.textSize = tSize; guideStrokePaint.strokeWidth = 5f; guideStrokePaint.color = if (darkMode) Color.argb(145, 125, 211, 252) else Color.argb(145, 37, 99, 235)
        canvas.drawText(glyph, cx, baseY, guideStrokePaint)
        canvas.drawCircle(cx, h * 0.24f, 12f, dotPaint)
        val d = resources.displayMetrics.density
        glowPaint.strokeWidth = 22f * d; glowPaint.color = Color.argb(95, 56, 189, 248)
        inkPaint.strokeWidth = 11f * d; inkPaint.shader = LinearGradient(0f, 0f, w, h, Color.parseColor("#38BDF8"), Color.parseColor("#818CF8"), Shader.TileMode.CLAMP)
        for (p in userPaths) { canvas.drawPath(p, glowPaint); canvas.drawPath(p, inkPaint) }
    }
}
