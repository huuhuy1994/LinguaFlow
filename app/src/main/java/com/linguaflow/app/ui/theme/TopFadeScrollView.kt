package com.linguaflow.app.ui.theme

import android.content.Context
import android.util.AttributeSet
import android.widget.ScrollView

/** Trang cuộn mờ dần ở mép trên, để thẻ không bị cắt ngang dưới tiêu đề. */
class TopFadeScrollView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : ScrollView(context, attrs) {
    init {
        isVerticalFadingEdgeEnabled = true; setFadingEdgeLength((20f * resources.displayMetrics.density).toInt())
        // Tự cắt theo khung của mình, kể cả khi lớp cha không cắt
        outlineProvider = android.view.ViewOutlineProvider.BOUNDS; clipToOutline = true
    }
    override fun getBottomFadingEdgeStrength() = 0f
    override fun isPaddingOffsetRequired() = true
    override fun getTopPaddingOffset() = -paddingTop
}
