package com.linguaflow.app.ui.parent

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.DictionaryDatabase
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.model.VisualType
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.exercise.ExerciseActivity
import com.linguaflow.app.ui.kids.AudioBathActivity
import com.linguaflow.app.ui.kids.PlacementTestActivity
import com.linguaflow.app.ui.srs.FlashcardSrsActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.SkillRadarView

class ParentToolsActivity : AppCompatActivity() {
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this); ProfileManager.init(this)
        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root); container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        render()
    }

    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this); val p = ProfileManager.getActiveProfile()
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { text = "👨‍👩‍👧 Góc Phụ huynh & Kỷ luật màn hình"; setTextColor(palette.textPrimary) }

        container.removeAllViews()

        // 0. Quick Launch: Audio Bath (Tắm Tiếng Anh) + Flashcard 3D SRS
        val quickCard = makeCard(palette)
        quickCard.addView(makeTitle("Tắm Tiếng Anh & Ôn thẻ SRS", palette, 16.5f))
        quickCard.addView(makeSub("Nghe thụ động trước giờ ngủ (hẹn giờ 10/20/30p) hoặc ôn lại toàn bộ từ bé đã học theo đường cong quên lãng SM-2.", palette, 12.5f))
        quickCard.addView(makeAccentBtn("Mở Tắm Tiếng Anh & Hẹn giờ ngủ 🌙", palette) {
            startActivity(Intent(this, AudioBathActivity::class.java))
        })
        quickCard.addView(makeAccentBtn("Mở Flashcard 3D · Ôn tập SRS 🧠", palette) {
            startActivity(Intent(this, FlashcardSrsActivity::class.java))
        })
        container.addView(quickCard)

        // 1. 4D Skill Radar Chart
        val radarCard = makeCard(palette)
        radarCard.addView(makeTitle("📊 Biểu đồ kỹ năng 4 chiều của ${p.name}", palette, 16.5f))
        radarCard.addView(SkillRadarView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(220)).apply { topMargin = dp(8) }; bind(p.skillListen, p.skillSpeak, p.skillRead, p.skillVocab, palette.isDark) })
        val weak = p.weakPronunciationWords.entries.sortedByDescending { it.value }.take(6).joinToString(", ") { "${it.key} (${it.value} lần)" }.ifBlank { "Chưa có từ phát âm nhầm!" }
        radarCard.addView(makeSub("🔥 Chuỗi: ${ProfileManager.getStreak(p)} ngày · ⏱ Hôm nay: ${ProfileManager.getTodayMinutes(p)} phút · ✅ ${p.completedLessons.size}/1.050 bài", palette, 13f))
        radarCard.addView(makeSub("🎤 Từ cần cùng bé ôn thêm: $weak", palette, 13f))
        radarCard.addView(makeAccentBtn("🏆 Xuất & Chia sẻ Bằng Khen Tuần cho Bé", palette) {
            startActivity(Intent(this, CertificatePreviewActivity::class.java))
        })
        radarCard.addView(makeAccentBtn("🧭 Chạy Kiểm tra Xếp lớp 2 phút cho bé", palette) {
            startActivity(Intent(this, PlacementTestActivity::class.java))
        })
        container.addView(radarCard)

        // 2. Proposal #4: Daily Screen Cap & Bedtime Lock
        val guardCard = makeCard(palette)
        guardCard.addView(makeTitle("🛡️ Kỷ luật màn hình & Giờ đi ngủ cho Bé", palette, 16.5f))
        guardCard.addView(makeSub("Giới hạn tổng thời gian học mỗi ngày (hết giờ sẽ khóa trò chơi cho đến ngày mai hoặc khi bố mẹ mở khóa):", palette, 12.5f))
        val capRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8); bottomMargin = dp(10) } }
        listOf(0 to "Tắt", 15 to "15p", 20 to "20p", 30 to "30p").forEachIndexed { idx, (mins, lbl) ->
            val sel = ProfileManager.dailyScreenCapMinutes == mins
            capRow.addView(TextView(this).apply {
                text = lbl; textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density); setPadding(dp(8), dp(9), dp(8), dp(9))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 3) marginEnd = dp(6) }
                setOnClickListener { ProfileManager.dailyScreenCapMinutes = mins; ProfileManager.save(); postRender() }
            })
        }
        guardCard.addView(capRow)
        guardCard.addView(Switch(this).apply {
            text = "🌙 Khóa giờ đi ngủ (21:00 – 06:30): Robot Lingua đắp chăn đi ngủ"
            isChecked = ProfileManager.bedtimeLockEnabled; setTextColor(palette.textPrimary)
            setOnCheckedChangeListener { _, checked -> ProfileManager.bedtimeLockEnabled = checked; ProfileManager.save() }
        })
        container.addView(guardCard)

        // 3. Parent Homework Builder (5-second quiz from 100,000+ dictionary)
        val hwCard = makeCard(palette)
        hwCard.addView(makeTitle("📝 Tạo Bộ Bài Tập Riêng cho Con (5 giây)", palette, 16.5f))
        hwCard.addView(makeSub("Nhập 4–12 từ con đang học trên trường (cách nhau bằng dấu phẩy). Ứng dụng tự tra từ điển 100.000+ từ lấy IPA, nghĩa, tranh vẽ và sinh bài kiểm tra + Flashcard SRS!", palette, 12.5f))
        val etWords = EditText(this).apply {
            hint = "Ví dụ: elephant, butterfly, rainbow, rocket, strawberry"
            setText(ProfileManager.parentHomeworkWords.joinToString(", ") { it.en })
            setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary); minLines = 3; gravity = Gravity.TOP
            background = GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        }
        hwCard.addView(etWords)
        hwCard.addView(makeAccentBtn("⚡ Tạo bài tập & Cho bé làm ngay ➜", palette) {
            val rawTokens = etWords.text.toString().split(",", "\n", ";").map { it.trim() }.filter { it.length >= 2 }.distinct()
            if (rawTokens.size < 4) { Toast.makeText(this, "Vui lòng nhập ít nhất 4 từ tiếng Anh!", Toast.LENGTH_SHORT).show(); return@makeAccentBtn }
            val built = rawTokens.take(12).map { w ->
                val hit = DictionaryDatabase.findExactWord(this, w)
                if (hit != null) VocabItem(hit.en, hit.ipa, hit.vi, hit.emoji.ifBlank { "📘" }, visualType = hit.visualType, visualSpec = hit.visualSpec)
                else VocabItem(w, "", "Từ bài tập ($w)", "📘", visualType = VisualType.DIRECT, visualSpec = "DIRECT:📘")
            }
            ProfileManager.parentHomeworkWords.clear(); ProfileManager.parentHomeworkWords.addAll(built)
            built.forEach { ProfileManager.enrollWordToSrs(it, "School homework word: ${it.en}") }
            ProfileManager.save(); GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
            Toast.makeText(this, "✅ Đã tạo bộ ${built.size} từ & nạp vào Flashcard SRS!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.HOMEWORK.id))
        })
        container.addView(hwCard)
    }

    private fun makeCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 20f); setPadding(dp(16), dp(14), dp(16), dp(14))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTypeface(null, Typeface.BOLD); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary); setPadding(0, dp(4), 0, 0) }
    private fun makeAccentBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 14.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        background = GlassThemeEngine.accentButton(p, density, 14f); setPadding(dp(14), dp(13), dp(14), dp(13))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        setOnClickListener { onClick() }
    }
}
