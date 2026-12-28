package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.linguaflow.app.ui.theme.KidsFonts
import kotlin.math.hypot

/**
 * Bảng tập tô chữ. Chấm theo phần nét chữ đã được tô phủ thật sự.
 * Bản trước chỉ đo tổng quãng đường ngón tay đi được, nên vẽ nguệch ngoạc ở đâu cũng được tính là tô đẹp.
 */
class LetterTracingView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) : View(context, attrs, defStyleAttr) {

    private var glyph = "A"
    private var darkMode = false
    private val userPaths = mutableListOf<Path>()
    private var currentPath: Path? = null
    private var lastX = 0f
    private var lastY = 0f
    private var finished = false

    /** Các ô nhỏ nằm trong nét chữ: tọa độ tâm và trạng thái đã tô. */
    private var cellX = FloatArray(0)
    private var cellY = FloatArray(0)
    private var covered = BooleanArray(0)
    private var coveredCount = 0
    private var cellSize = 1f
    /** Các ô nằm hẳn ngoài nét chữ (đã trừ hao cho tay bé còn run). Tô vào đây là tô lệch. */
    private var outX = FloatArray(0)
    private var outY = FloatArray(0)
    private var outHit = BooleanArray(0)
    private var outCount = 0
    private var startX = 0f
    private var startY = 0f

    var onTraceCompleted: (() -> Unit)? = null
    /** Bé tô ra ngoài nét chữ quá nhiều. */
    var onStrayed: (() -> Unit)? = null

    private val density get() = resources.displayMetrics.density
    private val brushRadius get() = 17f * density

    private val guideFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = KidsFonts.bold(context) }
    private val guideStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; textAlign = Paint.Align.CENTER; typeface = KidsFonts.bold(context)
        pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f) }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun setCharacter(ch: String, isDark: Boolean) {
        glyph = ch; darkMode = isDark
        if (width > 0 && height > 0) buildCells(width, height)
        clearTrace()
    }

    fun clearTrace() {
        userPaths.clear(); currentPath = null; finished = false
        covered = BooleanArray(cellX.size); coveredCount = 0
        outHit = BooleanArray(outX.size); outCount = 0
        invalidate()
    }

    fun progressPercent(): Int = if (cellX.isEmpty()) 0 else coveredCount * 100 / cellX.size

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) { buildCells(w, h); clearTrace() }
    }

    private fun textSizeFor(w: Int, h: Int) = minOf(w, h) * 0.86f

    private fun baseline(h: Int): Float {
        val fm = guideFill.fontMetrics
        return h / 2f - (fm.ascent + fm.descent) / 2f
    }

    private fun buildCells(w: Int, h: Int) {
        cellSize = (minOf(w, h) / 44f).coerceAtLeast(2f)
        val bw = (w / cellSize).toInt() + 1
        val bh = (h / cellSize).toInt() + 1
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(1f / cellSize, 1f / cellSize)
        guideFill.textSize = textSizeFor(w, h)
        guideFill.color = Color.BLACK
        c.drawText(glyph, w / 2f, baseline(h), guideFill)
        val xs = ArrayList<Float>(); val ys = ArrayList<Float>()
        for (y in 0 until bh) for (x in 0 until bw) {
            if (Color.alpha(bmp.getPixel(x, y)) > 128) { xs.add((x + 0.5f) * cellSize); ys.add((y + 0.5f) * cellSize) }
        }
        bmp.recycle()
        cellX = xs.toFloatArray(); cellY = ys.toFloatArray(); covered = BooleanArray(cellX.size)
        val margin = (brushRadius * SLOPPY_MARGIN).let { it * it }
        val ox = ArrayList<Float>(); val oy = ArrayList<Float>()
        for (y in 0 until bh) for (x in 0 until bw) {
            val px = (x + 0.5f) * cellSize; val py = (y + 0.5f) * cellSize
            val nearGlyph = cellX.indices.any { val dx = cellX[it] - px; val dy = cellY[it] - py; dx * dx + dy * dy <= margin }
            if (!nearGlyph) { ox.add(px); oy.add(py) }
        }
        outX = ox.toFloatArray(); outY = oy.toFloatArray(); outHit = BooleanArray(outX.size)
        // Điểm bắt đầu: giữa hàng trên cùng của nét chữ
        if (cellX.isNotEmpty()) {
            val top = cellY[0]
            val row = cellX.indices.filter { cellY[it] <= top + cellSize * 1.5f }
            startX = row.map { cellX[it] }.average().toFloat()
            startY = top + brushRadius
        }
    }

    private fun paintAt(x: Float, y: Float) {
        val reach = brushRadius + cellSize * 0.5f
        for (i in cellX.indices) {
            if (covered[i]) continue
            val dx = cellX[i] - x; val dy = cellY[i] - y
            if (dx * dx + dy * dy <= reach * reach) { covered[i] = true; coveredCount++ }
        }
        for (i in outX.indices) {
            if (outHit[i]) continue
            val dx = outX[i] - x; val dy = outY[i] - y
            if (dx * dx + dy * dy <= brushRadius * brushRadius) { outHit[i] = true; outCount++ }
        }
    }

    private fun paintLine(x: Float, y: Float) {
        val dist = hypot(x - lastX, y - lastY)
        val steps = (dist / (brushRadius * 0.6f)).toInt().coerceIn(1, 60)
        for (s in 1..steps) paintAt(lastX + (x - lastX) * s / steps, lastY + (y - lastY) * s / steps)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                val p = Path().apply { moveTo(event.x, event.y); lineTo(event.x + 0.1f, event.y) }
                currentPath = p; userPaths.add(p); lastX = event.x; lastY = event.y
                if (!finished) paintAt(event.x, event.y)
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                currentPath?.lineTo(event.x, event.y)
                if (!finished) paintLine(event.x, event.y)
                lastX = event.x; lastY = event.y
                checkFinished()
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                currentPath = null
                parent?.requestDisallowInterceptTouchEvent(false)
                if (event.actionMasked == MotionEvent.ACTION_UP) { performClick(); checkFinished() }
            }
        }
        return true
    }

    private fun checkFinished() {
        if (finished || cellX.isEmpty()) return
        if (outCount > cellX.size * MAX_STRAY_RATIO) { clearTrace(); onStrayed?.invoke(); return }
        if (progressPercent() >= DONE_PERCENT) { finished = true; onTraceCompleted?.invoke() }
    }

    override fun performClick(): Boolean = super.performClick()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        linePaint.strokeWidth = 3f
        linePaint.color = if (darkMode) Color.argb(65, 148, 163, 184) else Color.argb(85, 100, 116, 139)
        for (f in floatArrayOf(0.20f, 0.50f, 0.80f)) canvas.drawLine(w * 0.06f, h * f, w * 0.94f, h * f, linePaint)

        val size = textSizeFor(width, height)
        guideFill.textSize = size
        guideFill.color = if (darkMode) Color.argb(60, 147, 197, 253) else Color.argb(52, 37, 99, 235)
        canvas.drawText(glyph, w / 2f, baseline(height), guideFill)
        guideStroke.textSize = size; guideStroke.strokeWidth = 5f
        guideStroke.color = if (darkMode) Color.argb(145, 125, 211, 252) else Color.argb(150, 37, 99, 235)
        canvas.drawText(glyph, w / 2f, baseline(height), guideStroke)

        glowPaint.strokeWidth = brushRadius * 2.2f; glowPaint.color = Color.argb(80, 56, 189, 248)
        inkPaint.strokeWidth = brushRadius * 1.5f
        inkPaint.shader = LinearGradient(0f, 0f, w, h, Color.parseColor("#2E9BF0"), Color.parseColor("#8B5CF6"), Shader.TileMode.CLAMP)
        for (p in userPaths) { canvas.drawPath(p, glowPaint); canvas.drawPath(p, inkPaint) }
        if (coveredCount == 0 && cellX.isNotEmpty()) {
            dotPaint.color = Color.WHITE; canvas.drawCircle(startX, startY, 15f * density, dotPaint)
            dotPaint.color = Color.parseColor("#F59E0B"); canvas.drawCircle(startX, startY, 11f * density, dotPaint)
        }
    }

    private companion object {
        const val DONE_PERCENT = 80
        /** Phần tô lệch tối đa, so với diện tích nét chữ. */
        const val MAX_STRAY_RATIO = 0.25f
        /** Khoảng trừ hao quanh nét chữ, tính theo bán kính bút. */
        const val SLOPPY_MARGIN = 0.9f
    }
}
