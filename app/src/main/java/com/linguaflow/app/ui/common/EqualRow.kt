package com.linguaflow.app.ui.common

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.ViewGroup
import android.widget.TextView
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.LiquidGlass
import com.linguaflow.app.ui.theme.ToyCardDrawable
import android.content.Context
import android.view.View
import android.widget.LinearLayout

/**
 * Hàng ngang mà mọi ô con cao bằng ô cao nhất.
 *
 * LinearLayout thường không làm được việc này một cách an toàn: khi hàng để WRAP_CONTENT, ô con để MATCH_PARENT
 * và có thêm một khoảng trống ở giữa, Android bỏ qua chiều cao của các ô và lấy chiều cao của khoảng trống.
 * Kết quả là cả hàng bị ép dẹt còn 1 pixel (lỗi ô tranh ở tab Học và tab Chơi của bản 9.2.0).
 *
 * Các ô con để chiều cao WRAP_CONTENT. Ô có chiều cao cố định thì giữ nguyên.
 */
class EqualRow(context: Context) : LinearLayout(context) {
    init {
        orientation = HORIZONTAL
        isBaselineAligned = false
        clipChildren = false
    }

    private var joined = false
    private var ownBottom = -1
    private val box = RectF()
    private val line = Paint()

    private fun tiles() = (0 until childCount).map { getChildAt(it) }.filter { it.visibility == View.VISIBLE }
    private fun kind(v: View) = (v.background as? ToyCardDrawable)?.kind

    /** Mọi ô đều là thẻ kính thường thì cả hàng, và các hàng liền kề, dính thành một tấm. */
    private fun canJoin(): Boolean = joined || tiles().let { t -> t.isNotEmpty() && childCount > 1 && t.all { kind(it) == ToyCardDrawable.Kind.PLAIN } }

    private fun side(step: Int): EqualRow? {
        val p = parent as? ViewGroup ?: return null
        return (p.getChildAt(p.indexOfChild(this) + step) as? EqualRow)?.takeIf { it.canJoin() }
    }

    private fun join() {
        val lp = layoutParams as? MarginLayoutParams ?: return
        if (ownBottom < 0) ownBottom = lp.bottomMargin
        if (!joined && canJoin()) {
            joined = true
            setWillNotDraw(false)
            tiles().forEach { it.background = null }
        } else if (!joined) segment()
        if (joined) lp.bottomMargin = if (side(1) != null) 0 else ownBottom
    }

    /** Một hàng chữ có đúng một mục đang chọn: viên kính dài, mục chọn là giọt kính. */
    private fun segment() {
        val t = tiles()
        if (t.size < 2 || t.any { it !is TextView }) return
        val on = t.filter { kind(it) == ToyCardDrawable.Kind.ACCENT }
        if (on.size != 1 || t.count { kind(it) == ToyCardDrawable.Kind.PLAIN } != t.size - 1) return
        val palette = GlassThemeEngine.buildPalette(context)
        val d = resources.displayMetrics.density
        t.forEach { it.background = null }
        on[0].background = GlassThemeEngine.lens(palette, d, 99f)
        (on[0] as TextView).setTextColor(GlassThemeEngine.lensInk(palette))
        background = GlassThemeEngine.glassCard(palette, d, 99f)
        val p = (4 * d).toInt(); setPadding(p, p, p, p)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // Hàng thêm dần sau khi trang đã hiện: hàng phía trên phải bỏ khoảng cách để dính vào
        val up = side(-1) ?: return
        if (canJoin()) { (up.layoutParams as? MarginLayoutParams)?.let { if (up.ownBottom < 0) up.ownBottom = it.bottomMargin; it.bottomMargin = 0 }; up.requestLayout(); up.invalidate() }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!joined) return
        val d = resources.displayMetrics.density
        val dark = GlassThemeEngine.isDarkEffective(context)
        val first = side(-1) == null; val last = side(1) == null
        val over = 80f * d
        val w = width.toFloat(); val h = height.toFloat()
        box.set(0f, if (first) 0f else -over, w, if (last) h else h + over)
        canvas.save(); canvas.clipRect(0f, 0f, w, h)
        LiquidGlass.draw(canvas, this, box, 30f * d, if (dark) 0x452F4690 else 0x7AFFFFFF, if (dark) 0x452F4690 else 0x7AFFFFFF, if (dark) 0x668FB2FF else 0x80FFFFFF.toInt(), d, dark, sheen = first && last)
        canvas.restore()
        line.color = if (dark) 0x24FFFFFF else 0x1F2B4C86
        val t = 0.9f * d
        if (!last) canvas.drawRect(16f * d, h - t, w - 16f * d, h, line)
        for (i in 0 until childCount - 1) {
            val x = (getChildAt(i).right + getChildAt(i + 1).left) / 2f
            canvas.drawRect(x - t / 2, if (first) 14f * d else 0f, x + t / 2, if (last) h - 14f * d else h, line)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        join()
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) return
        var tallest = 0
        forEachVisible { child, lp -> tallest = maxOf(tallest, child.measuredHeight + lp.topMargin + lp.bottomMargin) }
        forEachVisible { child, lp ->
            val target = tallest - lp.topMargin - lp.bottomMargin
            if (lp.height == LayoutParams.WRAP_CONTENT && child.measuredHeight != target) {
                child.measure(
                    MeasureSpec.makeMeasureSpec(child.measuredWidth, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(target, MeasureSpec.EXACTLY)
                )
            }
        }
        setMeasuredDimension(measuredWidth, tallest + paddingTop + paddingBottom)
    }

    private inline fun forEachVisible(action: (View, LayoutParams) -> Unit) {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility != View.GONE) action(child, child.layoutParams as LayoutParams)
        }
    }
}
