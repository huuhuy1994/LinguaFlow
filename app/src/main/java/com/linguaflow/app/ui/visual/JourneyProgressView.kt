package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import com.linguaflow.app.ui.theme.KidsFonts
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Thanh tiến độ dày, có ngôi sao chạy về phía hộp quà. Bé chưa biết đọc vẫn thấy mình còn bao xa,
 * thay cho dòng chữ "Câu 3/10".
 */
class JourneyProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var done = 0
    private var total = 1
    private var combo = 0
    private var darkMode = false

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = KidsFonts.bold(context)
    }
    private val rect = RectF()
    private val star = Path()

    fun bind(done: Int, total: Int, combo: Int, isDark: Boolean) {
        this.total = total.coerceAtLeast(1)
        this.done = done.coerceIn(0, this.total)
        this.combo = combo
        darkMode = isDark
        contentDescription = "Đã xong ${this.done} trên ${this.total} câu"
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val d = resources.displayMetrics.density
        val cy = h * 0.5f
        val giftSize = 32f * d
        val barH = 20f * d
        val left = 4f * d
        val right = w - giftSize - 6f * d

        rect.set(left, cy - barH / 2f, right, cy + barH / 2f)
        paint.shader = null
        paint.color = if (darkMode) Color.parseColor("#33507A") else Color.WHITE
        canvas.drawRoundRect(rect, barH / 2f, barH / 2f, paint)

        val fraction = done.toFloat() / total
        val fillRight = left + barH + (right - left - barH) * fraction
        rect.set(left, cy - barH / 2f, fillRight, cy + barH / 2f)
        val hot = combo >= 3
        paint.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            Color.parseColor(if (hot) "#FDBA3B" else "#5BE39B"), Color.parseColor(if (hot) "#F97316" else "#22B567"), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, barH / 2f, barH / 2f, paint)
        paint.shader = null
        paint.color = Color.argb(95, 255, 255, 255)
        if (rect.width() > barH * 1.2f) {
            canvas.drawRoundRect(rect.left + barH * 0.45f, rect.top + 4f * d, rect.right - barH * 0.45f, rect.top + 8f * d, 2f * d, 2f * d, paint)
        }

        val sx = fillRight - barH / 2f
        drawStar(canvas, sx, cy, 17f * d, Color.parseColor("#E08700"))
        drawStar(canvas, sx, cy - 1.5f * d, 14.5f * d, Color.parseColor("#FFD23F"))
        if (combo >= 2) {
            textPaint.textSize = 12.5f * d
            textPaint.color = Color.parseColor("#7A3E00")
            val fm = textPaint.fontMetrics
            canvas.drawText("$combo", sx, cy - 1f * d - (fm.ascent + fm.descent) / 2f, textPaint)
        }

        // Hộp quà ở cuối đường
        val gx = w - giftSize - 1f * d; val gy = cy - giftSize * 0.42f
        val open = done >= total
        paint.color = Color.parseColor("#D63A6E")
        canvas.drawRoundRect(gx + 2f * d, gy + giftSize * 0.30f, gx + giftSize - 2f * d, gy + giftSize * 0.94f, 5f * d, 5f * d, paint)
        paint.color = Color.parseColor("#F45C8E")
        val lid = if (open) -6f * d else 0f
        canvas.drawRoundRect(gx, gy + giftSize * 0.16f + lid, gx + giftSize, gy + giftSize * 0.42f + lid, 4f * d, 4f * d, paint)
        paint.color = Color.parseColor("#FFE08A")
        canvas.drawRect(gx + giftSize * 0.42f, gy + giftSize * 0.16f + lid, gx + giftSize * 0.58f, gy + giftSize * 0.94f, paint)
        canvas.drawCircle(gx + giftSize * 0.36f, gy + giftSize * 0.08f + lid, 4.4f * d, paint)
        canvas.drawCircle(gx + giftSize * 0.64f, gy + giftSize * 0.08f + lid, 4.4f * d, paint)
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        star.reset()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else r * 0.52f
            val a = -PI / 2 + i * PI / 5
            val x = cx + (rad * cos(a)).toFloat(); val y = cy + (rad * sin(a)).toFloat()
            if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()
        paint.color = color
        canvas.drawPath(star, paint)
    }
}
