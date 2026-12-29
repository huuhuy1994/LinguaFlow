package com.linguaflow.app.ui.main

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import com.linguaflow.app.core.data.LessonSummary
import com.linguaflow.app.core.model.UserProfile
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.SmartVisualCardView

/** Hàng trong danh sách bài học: tranh bên trái, chữ ở giữa, sao bên phải. */
object LessonRows {

    fun lesson(context: Context, ui: KidsUi, l: LessonSummary, index: Int, p: UserProfile, palette: GlassThemeEngine.Palette, onTap: (String) -> Unit): View {
        val candy = GlassThemeEngine.candyPalette(index, palette.isDark)
        val done = l.id in p.completedLessons
        val stars = p.lessonStars[l.id] ?: if (done) 3 else 0
        return shell(context, ui, index, palette, l.cover.ifBlank { "DIRECT:${l.emoji}" }, l.emoji).apply {
            contentDescription = "${l.title}, ${l.vi}"
            addView(texts(context, ui, l.title, l.vi, candy.titleInk, candy.subInk))
            addView(ui.text(if (stars > 0) "★".repeat(stars) else if (done) "✓" else "", 17f, Color.parseColor("#E08700")))
            setOnClickListener { onTap(l.id) }
        }
    }

    private fun shell(context: Context, ui: KidsUi, index: Int, palette: GlassThemeEngine.Palette, picture: String, emoji: String) = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = GlassThemeEngine.candyCard(index, palette, context.resources.displayMetrics.density, 20f)
        setPadding(ui.dp(10), ui.dp(8), ui.dp(12), ui.dp(13))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.dp(9) }
        GlassTouchHelper.attachSpring(this)
        addView(SmartVisualCardView(context).apply {
            layoutParams = LinearLayout.LayoutParams(ui.dp(66), ui.dp(66)).apply { marginEnd = ui.dp(12) }
            bindSpec(picture, emoji, palette.isDark)
        })
    }

    private fun texts(context: Context, ui: KidsUi, title: String, sub: String, ink: Int, subInk: Int) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = ui.dp(8) }
        addView(ui.text(title, 18f, ink).apply { gravity = Gravity.START; maxLines = 2 })
        addView(ui.text(sub, 15.5f, subInk, bold = false).apply { gravity = Gravity.START; maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END })
    }
}
