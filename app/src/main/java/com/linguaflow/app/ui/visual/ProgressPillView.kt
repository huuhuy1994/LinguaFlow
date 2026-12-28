package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/** Thanh nhỏ cho biết bé đã học được bao nhiêu bài trong một chủ đề. */
class ProgressPillView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) : View(context, attrs, defStyleAttr) {
    private var fraction = 0f
    private var tint = Color.parseColor("#2563EB")
    private var darkMode = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    fun bind(done: Int, total: Int, color: Int, isDark: Boolean) {
        fraction = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
        tint = color; darkMode = isDark
        contentDescription = "Đã học $done trên $total bài"
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        rect.set(0f, 0f, w, h)
        paint.color = if (darkMode) Color.argb(70, 255, 255, 255) else Color.argb(34, 20, 40, 90)
        canvas.drawRoundRect(rect, h / 2f, h / 2f, paint)
        if (fraction <= 0f) return
        rect.set(0f, 0f, maxOf(h, w * fraction), h)
        paint.color = tint
        canvas.drawRoundRect(rect, h / 2f, h / 2f, paint)
    }
}
