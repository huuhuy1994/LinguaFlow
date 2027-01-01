package com.linguaflow.app.ui.common

import com.linguaflow.app.core.profile.displayName
import com.linguaflow.app.ui.theme.kidsBold
import android.animation.ObjectAnimator
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.Window
import android.widget.LinearLayout
import android.widget.TextView
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import kotlin.random.Random

object ParentGateDialog {

    /**
     * [purpose] đọc nối sau "Giải phép tính để", ví dụ "đổi hồ sơ".
     * Có bàn số riêng trong hộp thoại: không gọi bàn phím của máy nên nút bấm không bị che, cũng không hiện gợi ý số điện thoại đã lưu.
     */
    fun requireGate(context: Context, purpose: String = "vào Góc phụ huynh", onVerified: () -> Unit) {
        if (!ProfileManager.getActiveProfile().kidsUiEnabled) {
            onVerified(); return
        }
        if (!StorybookDialog.canShow(context)) return
        val ui = KidsUi(context)
        val d = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val palette = GlassThemeEngine.buildPalette(context)
        val blue = Color.parseColor(if (palette.isDark) "#7DD3FC" else "#1D4ED8")

        // Tích luôn có hai chữ số, nên gõ đủ hai số là tự kiểm tra, không cần thêm nút.
        var a = 0; var b = 0; var typed = ""
        fun newQuestion() { a = Random.nextInt(6, 10); b = Random.nextInt(6, 10); typed = "" }
        newQuestion()

        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.dialogCard(palette, d)
            setPadding(dp(18), dp(18), dp(18), dp(20))
            minimumWidth = dp(300)
        }
        card.addView(ui.text("Dành cho bố mẹ", 21f, palette.textPrimary))
        val hint = ui.text("Giải phép tính để $purpose", 16f, palette.textSecondary, bold = false)
        card.addView(hint)
        val sum = ui.text("", 32f, blue).apply {
            background = GlassThemeEngine.candyCard(0, palette, d, 18f)
            setPadding(dp(16), dp(10), dp(16), dp(15))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12); bottomMargin = dp(12) }
        }
        fun show() { sum.text = "$a × $b = ${typed.padEnd(2, '_').toCharArray().joinToString(" ")}" }
        show()
        card.addView(sum)

        fun press(digit: Int) {
            if (typed.length >= 2) return
            typed += digit
            show()
            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
            if (typed.length < 2) return
            if (typed.toInt() == a * b) {
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                dialog.dismiss()
                onVerified()
            } else {
                // Đổi phép tính sau mỗi lần sai để bé không mò được.
                GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                newQuestion(); show()
                hint.text = "Chưa đúng. Thử phép tính khác nhé."
                hint.setTextColor(palette.warnColor)
                ObjectAnimator.ofFloat(sum, "translationX", 0f, -16f, 16f, -10f, 10f, 0f).setDuration(260L).start()
            }
        }

        fun key(label: String, onTap: () -> Unit) = TextView(context).apply {
            text = label; textSize = if (label.length > 2) 17f else 25f; kidsBold(); gravity = Gravity.CENTER
            setTextColor(palette.textPrimary)
            background = GlassThemeEngine.glassCard(palette, d, 16f)
            setPadding(0, 0, 0, dp(4))
            contentDescription = label
            layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { marginStart = dp(4); marginEnd = dp(4) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { onTap() }
        }
        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("Đóng", "0", "Xóa"))
        rows.forEach { labels ->
            val row = ui.row(bottom = dp(8))
            labels.forEach { label ->
                row.addView(key(label) {
                    when (label) {
                        "Đóng" -> dialog.dismiss()
                        "Xóa" -> { typed = typed.dropLast(1); show() }
                        else -> press(label.toInt())
                    }
                })
            }
            card.addView(row)
        }
        StorybookDialog.glass(context, card, palette.isDark)
        dialog.setContentView(card)
        dialog.show()
        StorybookDialog.fixWidth(dialog)
    }

    fun showParentReport(context: Context) {
        if (!StorybookDialog.canShow(context)) return
        val d = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val palette = GlassThemeEngine.buildPalette(context)
        val p = ProfileManager.getActiveProfile()
        val streak = ProfileManager.getStreak(p)
        var weekMins = 0
        for (i in 0..6) weekMins += p.minutesByDay[ProfileManager.todayKey(-i)] ?: 0
        val mastered = p.srsDeck.values.count { it.repetitions >= 2 }
        val weak = p.weakPronunciationWords.entries.sortedByDescending { it.value }.take(6)
            .joinToString(", ") { "${it.key} (${it.value} lần)" }.ifBlank { "Bé chưa phát âm nhầm từ nào!" }

        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GlassThemeEngine.dialogCard(palette, d)
            setPadding(dp(20), dp(20), dp(20), dp(18))
            minimumWidth = dp(310)
        }
        card.addView(TextView(context).apply { text = "Báo cáo học tập cho Phụ huynh"; textSize = 18f; kidsBold(); setTextColor(palette.textPrimary) })
        card.addView(TextView(context).apply {
            text = "\nHồ sơ: ${p.displayName}\nChuỗi học: $streak ngày · 7 ngày qua: $weekMins phút\nHoàn thành: ${p.completedLessons.size} bài\nTừ đã nhớ lâu (SRS): $mastered / ${p.srsDeck.size} từ\n\nTừ bé hay nói nhầm:\n$weak"
            textSize = 14.5f; setTextColor(palette.textSecondary); setPadding(0, dp(4), 0, dp(16))
        })
        card.addView(TextView(context).apply {
            text = "Đóng"; textSize = 15f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.accentButton(palette, d, 14f); setPadding(dp(14), dp(12), dp(14), dp(12))
            setOnClickListener { dialog.dismiss() }
        })
        StorybookDialog.glass(context, card, palette.isDark)
        dialog.setContentView(card)
        dialog.show()
        StorybookDialog.fixWidth(dialog)
    }
}
