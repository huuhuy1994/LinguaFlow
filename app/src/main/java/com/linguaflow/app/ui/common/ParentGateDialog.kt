package com.linguaflow.app.ui.common

import com.linguaflow.app.ui.theme.kidsBold
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.view.Gravity
import android.view.Window
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import kotlin.random.Random

object ParentGateDialog {

    fun requireGate(context: Context, title: String = "Góc Phụ huynh", onVerified: () -> Unit) {
        if (!ProfileManager.getActiveProfile().kidsUiEnabled) {
            onVerified(); return
        }
        if (!StorybookDialog.canShow(context)) return
        val d = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val palette = GlassThemeEngine.buildPalette(context)
        // Phép cộng dưới 24 thì bé 6–7 tuổi tự giải được, nên dùng phép nhân.
        val a = Random.nextInt(6, 10); val b = Random.nextInt(6, 10); val answer = a * b

        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette, d, 26f)
            setPadding(dp(22), dp(22), dp(22), dp(20))
            minimumWidth = dp(310)
        }

        // Cute golden lock icon badge
        card.addView(KidsUiIconView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(58), dp(58))
            setIcon("lock", Color.parseColor("#F59E0B"), Color.WHITE, showBadge = true)
        })
        card.addView(TextView(context).apply {
            text = "Xác nhận Phụ huynh"
            textSize = 19f; kidsBold(); setTextColor(palette.textPrimary)
            gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(4))
        })
        card.addView(TextView(context).apply {
            text = "Bố mẹ giải phép tính để mở $title"
            textSize = 16f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER
        })

        // Bright Sky Math Pill
        card.addView(TextView(context).apply {
            text = "$a  ×  $b  =  ?"
            textSize = 26f; kidsBold(); setTextColor(Color.parseColor("#1D4ED8"))
            gravity = Gravity.CENTER
            background = GlassThemeEngine.candyCard(0, palette, d, 16f)
            setPadding(dp(20), dp(12), dp(20), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12); bottomMargin = dp(12)
            }
        })

        val input = EditText(context).apply {
            hint = "Nhập đáp án..."
            inputType = InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER
            textSize = 20f; kidsBold()
            setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            background = GlassThemeEngine.glassCard(palette, d, 14f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(16)
            }
        }
        card.addView(input)

        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        btnRow.addView(TextView(context).apply {
            text = "Quay lại"; textSize = 15f; kidsBold(); gravity = Gravity.CENTER
            setTextColor(palette.textPrimary)
            background = GlassThemeEngine.glassCard(palette, d, 14f)
            setPadding(dp(12), dp(13), dp(12), dp(13))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(10) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { dialog.dismiss() }
        })
        btnRow.addView(TextView(context).apply {
            text = "Mở khóa"; textSize = 15f; kidsBold(); gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(d, 14f)
            setPadding(dp(12), dp(13), dp(12), dp(13))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                if (input.text.toString().trim().toIntOrNull() == answer) {
                    GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                    dialog.dismiss()
                    onVerified()
                } else {
                    GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                    Toast.makeText(context, "Chưa đúng rồi, thử lại nhé!", Toast.LENGTH_SHORT).show()
                }
            }
        })
        card.addView(btnRow)
        dialog.setContentView(card)
        dialog.show()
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
            background = GlassThemeEngine.glassCard(palette, d, 24f)
            setPadding(dp(20), dp(20), dp(20), dp(18))
            minimumWidth = dp(310)
        }
        card.addView(TextView(context).apply { text = "Báo cáo học tập cho Phụ huynh"; textSize = 18f; kidsBold(); setTextColor(palette.textPrimary) })
        card.addView(TextView(context).apply {
            text = "\nHồ sơ: ${p.name}\nChuỗi học: $streak ngày · 7 ngày qua: $weekMins phút\nHoàn thành: ${p.completedLessons.size} / 1.000 bài\nTừ đã nhớ lâu (SRS): $mastered / ${p.srsDeck.size} từ\n\nTừ bé hay nói nhầm:\n$weak"
            textSize = 14.5f; setTextColor(palette.textSecondary); setPadding(0, dp(4), 0, dp(16))
        })
        card.addView(TextView(context).apply {
            text = "Đóng"; textSize = 15f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.accentButton(palette, d, 14f); setPadding(dp(14), dp(12), dp(14), dp(12))
            setOnClickListener { dialog.dismiss() }
        })
        dialog.setContentView(card)
        dialog.show()
    }
}
