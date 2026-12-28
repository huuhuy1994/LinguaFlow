package com.linguaflow.app.ui.common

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

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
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
