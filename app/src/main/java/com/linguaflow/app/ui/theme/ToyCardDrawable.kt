package com.linguaflow.app.ui.theme

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * Kính lỏng cùng chất với dock: mặt trong nhìn thấy nền trời, viền bắt sáng chéo, cạnh kính mỏng nhuộm màu ở dưới để bé thấy đây là nút bấm được.
 */
class ToyCardDrawable(
    private val faceTop: Int,
    private val faceBottom: Int,
    private val lipColor: Int,
    private val borderColor: Int,
    private val cornerRadiusPx: Float,
    private val depthPx: Float,
    private val strokePx: Float,
    /** Hộp thoại nằm đè lên nội dung khác nên phải gần đặc thì chữ mới rõ. */
    private val solid: Boolean = false
) : Drawable() {

    private val face = RectF()
    private val line = RectF()
    private val lip = Path()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lipPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var corner = 0f

    /** Mặt trắng thì trong hơn để thấy nền trời; mặt đậm màu giữ gần đặc để chữ trắng vẫn rõ. */
    private val pale = Color.luminance(faceBottom) > 0.72f
    private val deep = Color.luminance(faceBottom) < 0.06f

    override fun onBoundsChange(b: Rect) {
        val bh = b.height().toFloat()
        if (b.isEmpty) { face.setEmpty(); return }
        val inset = strokePx * 0.5f
        val depth = depthPx.coerceAtMost(bh * 0.14f).coerceAtLeast(2f) * 0.5f
        corner = cornerRadiusPx.coerceAtMost((bh - depth) * 0.5f)
        face.set(b.left + inset, b.top + inset, b.right - inset, (b.bottom - depth - 1f).coerceAtLeast(b.top + inset + 2f))

        val whole = Path().apply {
            addRoundRect(RectF(face.left, face.top + depth, face.right, (b.bottom - 1.5f).coerceAtLeast(face.bottom)), corner, corner, Path.Direction.CW)
        }
        val front = Path().apply { addRoundRect(face, corner, corner, Path.Direction.CW) }
        lip.rewind()
        lip.op(whole, front, Path.Op.DIFFERENCE)
        lipPaint.color = LiquidStyle.alpha(lipColor, if (pale) 0.42f else if (deep) 0.55f else 0.80f)

        val tint = if (pale) LiquidStyle.mix(faceBottom, lipColor, 0.20f) else faceBottom
        fill.shader = LinearGradient(
            0f, face.top, 0f, face.bottom,
            LiquidStyle.alpha(faceTop, if (solid) 0.985f else if (pale) 0.74f else if (deep) 0.70f else 0.95f), LiquidStyle.alpha(tint, if (solid) 0.97f else if (pale) 0.60f else if (deep) 0.80f else 0.95f), Shader.TileMode.CLAMP
        )
        edge.color = LiquidStyle.alpha(borderColor, if (pale) 0.30f else if (deep) 0.16f else 0.40f)
        edge.strokeWidth = strokePx * 0.8f
        val reach = minOf(face.width(), face.height() * 2.4f)
        rim.strokeWidth = strokePx
        rim.shader = LinearGradient(
            face.left, face.top, face.left + reach, face.bottom,
            intArrayOf(Color.argb(if (pale) 255 else if (deep) 120 else 200, 255, 255, 255), Color.argb(if (pale) 60 else 24, 255, 255, 255), Color.argb(if (pale) 210 else if (deep) 70 else 120, 255, 255, 255)),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.MIRROR
        )
        glow.color = Color.argb(if (pale) 30 else 7, 255, 255, 255)
    }

    override fun draw(canvas: Canvas) {
        if (face.isEmpty) return
        canvas.drawPath(lip, lipPaint)
        canvas.drawRoundRect(face, corner, corner, fill)
        for (i in 1..4) {
            val g = strokePx * 0.55f * i
            line.set(face); line.inset(g, g)
            if (line.width() <= 0 || line.height() <= 0) break
            glow.strokeWidth = g * 2
            canvas.drawRoundRect(line, (corner - g).coerceAtLeast(0f), (corner - g).coerceAtLeast(0f), glow)
        }
        canvas.drawRoundRect(face, corner, corner, edge)
        val half = edge.strokeWidth / 2 + rim.strokeWidth / 2
        line.set(face); line.inset(half, half)
        if (line.width() > 0 && line.height() > 0) canvas.drawRoundRect(line, (corner - half).coerceAtLeast(0f), (corner - half).coerceAtLeast(0f), rim)
    }

    override fun setAlpha(alpha: Int) { fill.alpha = alpha; lipPaint.alpha = alpha; edge.alpha = alpha; rim.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { fill.colorFilter = colorFilter; lipPaint.colorFilter = colorFilter; edge.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
