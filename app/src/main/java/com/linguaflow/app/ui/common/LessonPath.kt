package com.linguaflow.app.ui.common

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.SmartVisualCardView

/** Con đường bài học uốn lượn, mỗi bài là một huy hiệu tròn có tranh. Dùng chung cho chủ đề của bé và kho bài. */
class LessonPath(private val context: Context, private val ui: KidsUi) {

    class Stop(val id: String, val title: String, val picture: String, val emoji: String, val done: Boolean, val isNext: Boolean, val stars: Int)

    private val density = context.resources.displayMetrics.density
    private fun dp(v: Int) = ui.dp(v)

    fun row(index: Int, stop: Stop, onTap: (String) -> Unit): View = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = SIDES[index % SIDES.size]
        clipChildren = false
        setPadding(dp(16), 0, dp(16), 0)
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        addView(medal(stop, onTap))
    }

    private fun medal(stop: Stop, onTap: (String) -> Unit): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        clipChildren = false
        layoutParams = LinearLayout.LayoutParams(dp(200), LinearLayout.LayoutParams.WRAP_CONTENT)
        contentDescription = stop.title
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { onTap(stop.id) }

        // Vòng vàng cho bài học tiếp, xanh lá cho bài đã xong, xanh trời cho bài chưa học
        val size = dp(if (stop.isNext) 136 else 116)
        val ring = Color.parseColor(if (stop.isNext) "#F59E0B" else if (stop.done) "#22C55E" else "#38BDF8")
        addView(FrameLayout(context).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.WHITE); setStroke(dp(if (stop.isNext) 6 else 5), ring) }
            elevation = dp(if (stop.isNext) 8 else 5).toFloat()
            setPadding(dp(4), dp(4), dp(4), dp(4))
            layoutParams = LinearLayout.LayoutParams(size, size).apply { bottomMargin = dp(6) }
            addView(SmartVisualCardView(context).apply {
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                setCircle()
                bindSpec(stop.picture.ifBlank { "DIRECT:${stop.emoji}" }, stop.emoji, isDark = false)
            })
        })
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = 14f * density
                setColor(if (stop.isNext) Color.parseColor("#FEF9C3") else Color.argb(242, 255, 255, 255))
                setStroke(dp(2), Color.parseColor(if (stop.isNext) "#F59E0B" else "#CBD5E1"))
            }
            setPadding(dp(10), dp(5), dp(10), dp(6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(ui.text(stop.title, 17f, Color.parseColor("#1E293B")).apply { maxLines = 3 })
            val (line, color) = when {
                stop.stars > 0 -> "★".repeat(stop.stars) + "☆".repeat(3 - stop.stars) to "#E08700"
                stop.isNext -> "Học ngay!" to "#A34A00"
                else -> "☆☆☆" to "#94A3B8"
            }
            addView(ui.text(line, 18f, Color.parseColor(color)))
        })
    }

    private companion object {
        val SIDES = listOf(Gravity.START, Gravity.CENTER_HORIZONTAL, Gravity.END, Gravity.CENTER_HORIZONTAL)
    }
}
