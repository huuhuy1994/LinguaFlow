package com.linguaflow.app.ui.theme

import android.graphics.*
import android.graphics.drawable.Drawable

/**
 * LinguaFlow Kids v8.4 — Crisp White Storybook Speech Bubble with Left/Bottom Pointer Tail!
 */
class SpeechBubbleDrawable(
    private val fillColor: Int = Color.WHITE,
    private val borderColor: Int = Color.parseColor("#CBD5E1"),
    private val cornerPx: Float,
    private val tailOnLeft: Boolean = true
) : Drawable() {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LiquidStyle.alpha(fillColor, 0.84f); style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LiquidStyle.alpha(borderColor, 0.62f); style = Paint.Style.STROKE; strokeWidth = 3.5f }
    private val path = Path()
    private val tip = Path()

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val tail = cornerPx * 0.52f
        val l = b.left + (if (tailOnLeft) tail else 2f)
        val t = b.top + 2f
        val r = b.right - 2f
        val bot = b.bottom - (if (!tailOnLeft) tail else 2f)

        path.reset(); tip.reset()
        path.addRoundRect(RectF(l, t, r, bot), cornerPx, cornerPx, Path.Direction.CW)
        if (tailOnLeft) {
            val midY = (t + bot) * 0.52f
            tip.moveTo(l + 2f, midY - tail * 0.65f)
            tip.lineTo(b.left + 2f, midY)
            tip.lineTo(l + 2f, midY + tail * 0.65f)
            tip.close()
        } else {
            val midX = (l + r) * 0.5f
            tip.moveTo(midX - tail * 0.7f, bot - 2f)
            tip.lineTo(midX, b.bottom - 2f)
            tip.lineTo(midX + tail * 0.7f, bot - 2f)
            tip.close()
        }
        path.op(tip, Path.Op.UNION)
        canvas.drawPath(path, fillPaint)
        canvas.drawPath(path, strokePaint)
    }

    override fun setAlpha(alpha: Int) { fillPaint.alpha = alpha; strokePaint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { fillPaint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
