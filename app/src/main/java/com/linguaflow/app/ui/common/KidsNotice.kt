package com.linguaflow.app.ui.common

import android.app.Activity
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * Lời nhắn có hình cho bé, thay cho thông báo chữ nhỏ màu xám của hệ thống.
 * Hiện ngay dưới thanh tiêu đề, không che nút bấm, chạm vào là đóng.
 */
object KidsNotice {
    private const val TAG = "kids_notice"

    fun show(activity: Activity, message: String, picture: String = "ART:star") {
        if (activity.isFinishing || activity.isDestroyed) return
        val host = activity.window.decorView as? ViewGroup ?: return
        host.findViewWithTag<View>(TAG)?.let { host.removeView(it) }
        val ui = KidsUi(activity)
        val density = activity.resources.displayMetrics.density
        val palette = GlassThemeEngine.buildPalette(activity)
        val card = LinearLayout(activity).apply {
            tag = TAG
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.candyCard(2, palette, density, 30f, solid = true)
            elevation = 12f * density
            setPadding(ui.dp(12), ui.dp(10), ui.dp(18), ui.dp(15))
            contentDescription = message
            addView(SmartVisualCardView(activity).apply {
                layoutParams = LinearLayout.LayoutParams(ui.dp(56), ui.dp(56)).apply { marginEnd = ui.dp(12) }
                bindSpec(picture, "🌟", palette.isDark)
            })
            addView(ui.text(message, 18f, Color.parseColor(if (palette.isDark) "#FDE68A" else "#78350F")).apply {
                gravity = Gravity.START
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
        }
        val side = ui.sidePadding(18, 560)
        host.addView(card, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP).apply { topMargin = ui.dp(104); marginStart = side; marginEnd = side })
        val close = { if (card.parent === host) host.removeView(card) }
        card.setOnClickListener { close() }
        card.announceForAccessibility(message)
        card.scaleX = 0.85f; card.scaleY = 0.85f
        card.animate().scaleX(1f).scaleY(1f).setDuration(180L).start()
        card.postDelayed({ close() }, (1800L + message.length * 35L).coerceAtMost(4500L))
    }
}
