package com.linguaflow.app.ui.common

import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.linguaflow.app.core.profile.ProfileManager
import kotlin.random.Random

object ParentGateDialog {

    fun requireGate(context: Context, title: String = "Góc Phụ huynh", onVerified: () -> Unit) {
        if (!ProfileManager.getActiveProfile().kidsUiEnabled) {
            onVerified(); return
        }
        val a = Random.nextInt(4, 12); val b = Random.nextInt(4, 12); val answer = a + b
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (20 * context.resources.displayMetrics.density).toInt()
            setPadding(pad, pad / 2, pad, pad / 2)
        }
        box.addView(TextView(context).apply {
            text = "Để mở $title, bố mẹ hãy giải nhanh phép tính:\n\n$a + $b = ?"
            textSize = 15f
        })
        val input = EditText(context).apply { hint = "Nhập kết quả"; inputType = InputType.TYPE_CLASS_NUMBER }
        box.addView(input)

        AlertDialog.Builder(context)
            .setTitle("🔒 Xác nhận Phụ huynh")
            .setView(box)
            .setPositiveButton("Xác nhận") { _, _ ->
                if (input.text.toString().trim().toIntOrNull() == answer) onVerified()
                else Toast.makeText(context, "Kết quả chưa đúng!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    fun showParentReport(context: Context) {
        val p = ProfileManager.getActiveProfile()
        val streak = ProfileManager.getStreak(p)
        var weekMins = 0
        for (i in 0..6) weekMins += p.minutesByDay[ProfileManager.todayKey(-i)] ?: 0
        val mastered = p.srsDeck.values.count { it.repetitions >= 2 }
        val weak = p.weakPronunciationWords.entries.sortedByDescending { it.value }.take(6)
            .joinToString(", ") { "${it.key} (${it.value} lần)" }.ifBlank { "Bé chưa phát âm nhầm từ nào!" }

        val msg = buildString {
            appendLine("👤 Hồ sơ bé: ${p.avatarEmoji} ${p.name}")
            appendLine("🔥 Chuỗi học liên tiếp: $streak ngày")
            appendLine("⏱ Tổng thời gian 7 ngày qua: $weekMins phút")
            appendLine("✅ Bài học hoàn thành: ${p.completedLessons.size} / 110 bài")
            appendLine("🧠 Từ vựng đã nhớ lâu (SRS): $mastered / ${p.srsDeck.size} từ")
            appendLine("🏷️ Bộ sưu tập Sticker: ${p.unlockedStickers.size} / 110")
            appendLine()
            appendLine("🎤 Từ bé còn hay nói nhầm (bố mẹ cùng ôn thêm):")
            appendLine(weak)
        }
        AlertDialog.Builder(context)
            .setTitle("📊 Báo cáo học tập cho Phụ huynh")
            .setMessage(msg)
            .setPositiveButton("Đóng", null)
            .show()
    }
}
