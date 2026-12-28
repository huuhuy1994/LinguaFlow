package com.linguaflow.app.ui.visual

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.min

/**
 * Vẽ số lượng bằng khối: một khối vuông là 1, một thanh là 10, một tấm là 100.
 * Bé nhìn thấy 30 nhiều hơn 3 mười lần, thay vì chỉ thấy hai chữ số.
 */
object NumberBlocks {
    val HUNDRED = Color.parseColor("#8B5CF6")
    val TEN = Color.parseColor("#2F80ED")
    val ONE = Color.parseColor("#F08C00")

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 255, 255, 255) }

    /** Màu của từng chữ số theo hàng trăm, chục, đơn vị. */
    fun digitColor(n: Int, index: Int, dark: Boolean): Int {
        val place = n.toString().length - 1 - index
        val base = when (place) { 0 -> ONE; 1 -> TEN; else -> HUNDRED }
        return if (dark) lighten(base) else base
    }

    fun lighten(c: Int, k: Float = 0.35f): Int = Color.rgb(
        (Color.red(c) + (255 - Color.red(c)) * k).toInt(), (Color.green(c) + (255 - Color.green(c)) * k).toInt(), (Color.blue(c) + (255 - Color.blue(c)) * k).toInt()
    )

    fun darken(c: Int, k: Float = 0.28f): Int = Color.rgb((Color.red(c) * (1 - k)).toInt(), (Color.green(c) * (1 - k)).toInt(), (Color.blue(c) * (1 - k)).toInt())

    private fun cube(canvas: Canvas, x: Float, y: Float, u: Float, color: Int) {
        val g = u * 0.07f; val r = u * 0.22f
        fill.color = color
        canvas.drawRoundRect(x + g, y + g, x + u - g, y + u - g, r, r, fill)
        canvas.drawRoundRect(x + u * 0.20f, y + u * 0.17f, x + u * 0.62f, y + u * 0.33f, u * 0.08f, u * 0.08f, shine)
    }

    /** [n] khối lẻ, xếp mỗi hàng [perRow] khối, canh giữa. */
    fun ones(canvas: Canvas, area: RectF, n: Int, perRow: Int, color: Int = ONE, rowsHint: Int = 0) {
        if (n <= 0) return
        val rows = maxOf(rowsHint, (n + perRow - 1) / perRow)
        val u = min(area.width() / perRow, area.height() / rows)
        val used = (n + perRow - 1) / perRow
        var y = area.centerY() - used * u / 2f
        var left = n
        repeat(used) {
            val c = min(perRow, left); left -= c
            var x = area.centerX() - c * u / 2f
            repeat(c) { cube(canvas, x, y, u, color); x += u }
            y += u
        }
    }

    private fun rod(canvas: Canvas, x: Float, y: Float, u: Float) { for (i in 0 until 10) cube(canvas, x, y + i * u, u, TEN) }

    /** [n] thanh chục đứng cạnh nhau. */
    fun tens(canvas: Canvas, area: RectF, n: Int, slots: Int = n) {
        if (n <= 0) return
        val step = 1.35f
        val u = min(area.height() / 10f, area.width() / (slots * step))
        var x = area.centerX() - (n * step - (step - 1f)) * u / 2f
        repeat(n) { rod(canvas, x, area.centerY() - 5f * u, u); x += u * step }
    }

    private fun flat(canvas: Canvas, x: Float, y: Float, side: Float) {
        val u = side / 10f
        fill.color = HUNDRED
        canvas.drawRoundRect(x, y, x + side, y + side, u, u, fill)
        val light = lighten(HUNDRED, 0.28f)
        for (r in 0 until 10) for (c in 0 until 10) {
            fill.color = light
            canvas.drawRoundRect(x + c * u + u * 0.12f, y + r * u + u * 0.12f, x + (c + 1) * u - u * 0.12f, y + (r + 1) * u - u * 0.12f, u * 0.2f, u * 0.2f, fill)
        }
    }

    /** [n] tấm trăm xếp thành lưới vuông. */
    fun hundreds(canvas: Canvas, area: RectF, n: Int, cols: Int = if (n <= 1) 1 else if (n <= 4) 2 else 3, rows: Int = cols) {
        if (n <= 0) return
        val cell = min(area.width() / cols, area.height() / rows)
        val side = cell * 0.90f
        val usedRows = (n + cols - 1) / cols
        var left = n
        for (r in 0 until usedRows) {
            val c = min(cols, left); left -= c
            val x0 = area.centerX() - c * cell / 2f
            val y0 = area.centerY() - usedRows * cell / 2f + r * cell
            for (i in 0 until c) flat(canvas, x0 + i * cell + (cell - side) / 2f, y0 + (cell - side) / 2f, side)
        }
    }

    /** Vẽ trọn một số từ 1 đến 100 trong [area]. */
    fun upTo100(canvas: Canvas, area: RectF, n: Int, smallColor: Int) {
        when {
            n <= 0 -> Unit
            n <= 10 -> ones(canvas, area, n, if (n <= 3) 3 else 5, smallColor)
            n >= 100 -> hundreds(canvas, area, 1, 1, 1)
            else -> {
                // Mỗi thanh chục nằm ngang một hàng, các khối lẻ ở hàng cuối
                val t = n / 10; val o = n % 10
                val rows = t + if (o > 0) 1 else 0
                val step = 1.12f
                val u = min(area.width() / 10f, area.height() / (rows * step))
                val x = area.centerX() - 5f * u
                var y = area.centerY() - rows * step * u / 2f
                repeat(t) { for (i in 0 until 10) cube(canvas, x + i * u, y, u, TEN); y += u * step }
                for (i in 0 until o) cube(canvas, x + i * u, y, u, ONE)
            }
        }
    }
}
