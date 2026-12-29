package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View

/** Số tim còn lại, vẽ bằng nét để máy nào cũng hiện giống nhau (vài phông chữ không có hình trái tim). */
class HeartsView(context: Context, private val total: Int) : View(context) {
    private val density = resources.displayMetrics.density
    private val size = 26f * density
    private val gap = 5f * density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f * density; color = Color.parseColor("#E11D48") }
    private val path = Path()

    var hearts: Int = total
        set(value) { field = value.coerceIn(0, total); contentDescription = "Còn $field tim"; invalidate() }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) =
        setMeasuredDimension((size * total + gap * (total + 1)).toInt(), (size + 8f * density).toInt())

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        for (i in 0 until total) {
            val x = gap + i * (size + gap) + size / 2f
            val y = height / 2f
            val r = size / 2f
            path.reset()
            path.moveTo(x, y + r * 0.85f)
            path.cubicTo(x - r * 1.5f, y - r * 0.15f, x - r * 0.75f, y - r * 1.25f, x, y - r * 0.35f)
            path.cubicTo(x + r * 0.75f, y - r * 1.25f, x + r * 1.5f, y - r * 0.15f, x, y + r * 0.85f)
            path.close()
            fill.color = if (i < hearts) Color.parseColor("#F43F5E") else Color.argb(70, 148, 163, 184)
            canvas.drawPath(path, fill)
            if (i < hearts) canvas.drawPath(path, line)
        }
    }
}
