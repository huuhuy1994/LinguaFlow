package com.linguaflow.app.ui.theme

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable

/** Nền trời chung: trời, nắng, vài đám mây và đồi cỏ. Ban đêm là trời xanh đậm có sao. Kính bẻ cong chính nền này. */
class SkyDrawable(private val dark: Boolean) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var sky: Shader? = null
    private var sun: Shader? = null
    private val back = Path()
    private val front = Path()

    override fun onBoundsChange(b: Rect) {
        val w = b.width().toFloat(); val h = b.height().toFloat()
        if (w <= 0f || h <= 0f) return
        sky = LinearGradient(
            0f, 0f, 0f, h,
            if (dark) intArrayOf(0xFF18235A.toInt(), 0xFF1D2C63.toInt(), 0xFF22386B.toInt()) else intArrayOf(0xFF9DD3F8.toInt(), 0xFFCBE9FB.toInt(), 0xFFFDF1CF.toInt()),
            if (dark) floatArrayOf(0f, 0.55f, 1f) else floatArrayOf(0f, 0.42f, 0.80f), Shader.TileMode.CLAMP
        )
        sun = RadialGradient(w * 0.86f, h * 0.10f, w * 0.62f, if (dark) 0x337FA0FF else 0x73FFF6CE, 0x00FFFFFF, Shader.TileMode.CLAMP)
        back.rewind(); back.moveTo(0f, h); back.lineTo(0f, h * 0.885f)
        back.cubicTo(w * 0.22f, h * 0.815f, w * 0.46f, h * 0.845f, w * 0.62f, h * 0.90f); back.cubicTo(w * 0.78f, h * 0.945f, w * 0.90f, h * 0.90f, w, h * 0.868f)
        back.lineTo(w, h); back.close()
        front.rewind(); front.moveTo(0f, h); front.lineTo(0f, h * 0.945f)
        front.cubicTo(w * 0.28f, h * 0.975f, w * 0.52f, h * 0.895f, w * 0.80f, h * 0.905f); front.cubicTo(w * 0.90f, h * 0.91f, w * 0.96f, h * 0.925f, w, h * 0.935f)
        front.lineTo(w, h); front.close()
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat(); val h = b.height().toFloat()
        if (w <= 0f || h <= 0f) return
        canvas.save(); canvas.clipRect(b); canvas.translate(b.left.toFloat(), b.top.toFloat())
        p.shader = sky; canvas.drawRect(0f, 0f, w, h, p)
        p.shader = sun; canvas.drawRect(0f, 0f, w, h, p)
        p.shader = null
        if (dark) for (s in STARS) { p.color = Color.argb((s[3] * 255).toInt(), 255, 255, 255); canvas.drawCircle(w * s[0], h * s[1], w * s[2], p) }
        for (c in CLOUDS) cloud(canvas, w * c[0], h * c[1], w * c[2], c[3])
        p.color = if (dark) 0xFF214A5C.toInt() else 0xFFC6E69A.toInt(); canvas.drawPath(back, p)
        p.color = if (dark) 0xFF1B4050.toInt() else 0xFFA9D877.toInt(); canvas.drawPath(front, p)
        canvas.restore()
    }

    private fun cloud(c: Canvas, x: Float, y: Float, r: Float, k: Float) {
        // Mỗi đám mây là một hình liền nên độ trong đều, không có vệt chồng
        val m = Path().apply {
            addCircle(x, y, r, Path.Direction.CW)
            op(Path().apply { addCircle(x - r * 0.95f, y + r * 0.28f, r * 0.68f, Path.Direction.CW) }, Path.Op.UNION)
            op(Path().apply { addCircle(x + r * 1.0f, y + r * 0.20f, r * 0.76f, Path.Direction.CW) }, Path.Op.UNION)
            op(Path().apply { addRoundRect(x - r * 1.9f, y + r * 0.30f, x + r * 2.0f, y + r * 0.98f, r * 0.34f, r * 0.34f, Path.Direction.CW) }, Path.Op.UNION)
        }
        p.color = Color.argb(((if (dark) 0.085f else 0.86f) * k * 255).toInt(), 255, 255, 255)
        c.drawPath(m, p)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(f: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE

    private companion object {
        val CLOUDS = arrayOf(
            floatArrayOf(0.16f, 0.215f, 0.105f, 0.90f), floatArrayOf(0.88f, 0.135f, 0.095f, 0.80f), floatArrayOf(0.80f, 0.335f, 0.12f, 0.85f),
            floatArrayOf(0.10f, 0.50f, 0.13f, 0.80f), floatArrayOf(0.72f, 0.60f, 0.10f, 0.62f), floatArrayOf(0.34f, 0.725f, 0.085f, 0.45f)
        )
        val STARS = arrayOf(
            floatArrayOf(0.12f, 0.06f, 0.0036f, 0.7f), floatArrayOf(0.30f, 0.12f, 0.0026f, 0.5f), floatArrayOf(0.47f, 0.05f, 0.0032f, 0.65f), floatArrayOf(0.64f, 0.10f, 0.0026f, 0.5f),
            floatArrayOf(0.78f, 0.04f, 0.0036f, 0.7f), floatArrayOf(0.93f, 0.24f, 0.0028f, 0.5f), floatArrayOf(0.06f, 0.33f, 0.0026f, 0.45f), floatArrayOf(0.55f, 0.27f, 0.0030f, 0.45f)
        )
    }
}
