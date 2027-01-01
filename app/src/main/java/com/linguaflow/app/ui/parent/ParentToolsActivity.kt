package com.linguaflow.app.ui.parent

import com.linguaflow.app.core.model.SkillReport
import com.linguaflow.app.core.profile.displayName
import com.linguaflow.app.ui.theme.kidsBold
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.DictionaryDatabase
import com.linguaflow.app.core.data.shortMeaning
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.exercise.ExerciseActivity
import com.linguaflow.app.ui.kids.AudioBathActivity
import com.linguaflow.app.ui.kids.PlacementTestActivity
import com.linguaflow.app.ui.srs.FlashcardSrsActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.LiquidSwitch
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.ProgressPillView

class ParentToolsActivity : KidsActivity() {
    override val dockHome = true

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
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Theo dõi và giờ học"; setTextColor(palette.textPrimary) }

        container.removeAllViews()

        // 0. Quick Launch: Audio Bath (Tắm Tiếng Anh) + Flashcard 3D SRS
        val quickCard = makeCard(palette)
        quickCard.addView(makeTitle("Nghe trước giờ ngủ và ôn từ", palette, 16.5f))
        quickCard.addView(makeSub("Bé nghe tiếng Anh nhẹ nhàng rồi tự tắt sau 10, 20 hoặc 30 phút. Thẻ ôn tập nhắc lại đúng những từ sắp quên.", palette, 14.5f))
        quickCard.addView(makeAccentBtn("Nghe tiếng Anh trước khi ngủ", palette) {
            startActivity(Intent(this, AudioBathActivity::class.java))
        })
        quickCard.addView(makeAccentBtn("Mở thẻ ôn tập", palette) {
            startActivity(Intent(this, FlashcardSrsActivity::class.java))
        })
        container.addView(quickCard)

        // 1. Kỹ năng: phần trăm câu trả lời đúng thật của bé
        val radarCard = makeCard(palette)
        radarCard.addView(makeTitle("Kỹ năng của ${p.displayName}", palette, 16.5f))
        ProfileManager.skillReport(p).forEach { radarCard.addView(skillRow(it, palette)) }
        radarCard.addView(makeSub("Tính theo những câu bé trả lời đúng ngay lần đầu.", palette, 14.5f))
        val weak = p.weakPronunciationWords.entries.sortedByDescending { it.value }.take(6).joinToString(", ") { "${it.key} (${it.value} lần)" }.ifBlank { "Chưa có từ phát âm nhầm!" }
        radarCard.addView(makeSub("🔥 Chuỗi: ${ProfileManager.getStreak(p)} ngày · ⏱ Hôm nay: ${ProfileManager.getTodayMinutes(p)} phút · ✅ Đã học ${p.completedLessons.size} bài", palette, 14.5f))
        radarCard.addView(makeSub("🎤 Từ cần cùng bé ôn thêm: $weak", palette, 14.5f))
        radarCard.addView(makeAccentBtn("Tạo bằng khen cho bé", palette) {
            startActivity(Intent(this, CertificatePreviewActivity::class.java))
        })
        radarCard.addView(makeAccentBtn("Kiểm tra trình độ trong 2 phút", palette) {
            startActivity(Intent(this, PlacementTestActivity::class.java))
        })
        radarCard.addView(makeAccentBtn("Kiểm tra tổng kết 16 câu", palette) {
            startActivity(Intent(this, com.linguaflow.app.ui.exercise.ExerciseActivity::class.java).putExtra("mode", com.linguaflow.app.core.engine.ExerciseEngine.Mode.PATHTEST.id))
        })
        container.addView(radarCard)

        // 2. Proposal #4: Daily Screen Cap & Bedtime Lock
        val guardCard = makeCard(palette)
        guardCard.addView(makeTitle("Giới hạn giờ học và giờ ngủ", palette, 16.5f))
        guardCard.addView(makeSub("Tính cả thời gian học bài và chơi game. Hết giờ, ứng dụng nghỉ đến ngày mai hoặc đến khi bố mẹ mở khóa.", palette, 14.5f))
        val capRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8); bottomMargin = dp(10) } }
        listOf(0 to "Tắt", 15 to "15p", 20 to "20p", 30 to "30p").forEachIndexed { idx, (mins, lbl) ->
            val sel = ProfileManager.dailyScreenCapMinutes == mins
            capRow.addView(TextView(this).apply {
                text = lbl; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density); setPadding(dp(8), dp(9), dp(8), dp(9))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 3) marginEnd = dp(6) }
                setOnClickListener { ProfileManager.dailyScreenCapMinutes = mins; ProfileManager.save(); postRender() }
            })
        }
        guardCard.addView(capRow)
        guardCard.addView(LiquidSwitch(this).apply {
            text = "Khóa từ ${ProfileManager.bedtimeStartHour}:00 đến ${ProfileManager.bedtimeEndHour}:00 sáng"
            isChecked = ProfileManager.bedtimeLockEnabled; setTextColor(palette.textPrimary)
            setOnCheckedChangeListener { _, checked -> ProfileManager.bedtimeLockEnabled = checked; ProfileManager.save() }
        })
        container.addView(guardCard)

        // 3. Parent Homework Builder (tra từ điển ngoại tuyến)
        val hwCard = makeCard(palette)
        hwCard.addView(makeTitle("Giao bài theo từ con đang học ở trường", palette, 16.5f))
        hwCard.addView(makeSub("Nhập 4–12 từ con đang học trên trường (cách nhau bằng dấu phẩy). Ứng dụng tự tra nghĩa, phiên âm, tranh rồi tạo bài luyện và thẻ ôn cho bé.", palette, 14.5f))
        val etWords = EditText(this).apply {
            hint = "Ví dụ: elephant, butterfly, rainbow, rocket, strawberry"
            setText(ProfileManager.parentHomeworkWords.joinToString(", ") { it.en })
            setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary); minLines = 3; gravity = Gravity.TOP
            background = GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        }
        hwCard.addView(etWords)
        hwCard.addView(makeAccentBtn("Tạo bài cho bé làm", palette) {
            val rawTokens = etWords.text.toString().split(",", "\n", ";").map { it.trim() }.filter { it.length >= 2 }.distinct()
            if (rawTokens.size < 4) { Toast.makeText(this, "Vui lòng nhập ít nhất 4 từ tiếng Anh!", Toast.LENGTH_SHORT).show(); return@makeAccentBtn }
            val hits = rawTokens.take(12).map { w -> w to DictionaryDatabase.findExactWord(this, w) }
            val missing = hits.filter { it.second == null }.map { it.first }
            val found = hits.mapNotNull { it.second }.distinctBy { it.en.lowercase() }
            // Không có nghĩa thì không ra đề được, nên báo để bố mẹ sửa chính tả thay vì tạo câu hỏi lộ đáp án.
            if (found.size < 4) {
                Toast.makeText(this, "Không tìm thấy: ${missing.joinToString(", ")}. Cần ít nhất 4 từ có trong từ điển.", Toast.LENGTH_LONG).show(); return@makeAccentBtn
            }
            val built = found.map { VocabItem(it.en, it.ipa, shortMeaning(it.vi), it.emoji.ifBlank { "📘" }, visualType = it.visualType, visualSpec = it.visualSpec) }
            ProfileManager.parentHomeworkWords.clear(); ProfileManager.parentHomeworkWords.addAll(built)
            built.forEachIndexed { i, w -> ProfileManager.enrollWordToSrs(w, found[i].exampleEn.ifBlank { w.en }) }
            ProfileManager.save(); GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
            Toast.makeText(this, "Đã tạo bài ${built.size} từ." + if (missing.isEmpty()) "" else " Bỏ qua: ${missing.joinToString(", ")}", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.HOMEWORK.id))
        })
        container.addView(hwCard)
    }

    private fun skillRow(r: SkillReport, palette: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        val pct = r.percent
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(makeTitle(r.skill.labelVi, palette, 15.5f).apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) })
            addView(makeSub(if (pct == null) "Chưa đủ câu để tính" else "đúng ${r.right}/${r.tries} câu · $pct%", palette, 14.5f).apply { setPadding(0, 0, 0, 0) })
        })
        addView(ProgressPillView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)).apply { topMargin = dp(5) }
            bind(pct ?: 0, 100, Color.parseColor(if (pct == null || pct >= 80) "#22C55E" else if (pct >= 50) "#F59E0B" else "#EF4444"), palette.isDark)
        })
    }

    private fun makeCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 20f); setPadding(dp(16), dp(14), dp(16), dp(14))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; kidsBold(); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary); setPadding(0, dp(4), 0, 0) }
    private fun makeAccentBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        background = GlassThemeEngine.accentButton(p, density, 14f); setPadding(dp(14), dp(13), dp(14), dp(13))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        setOnClickListener { onClick() }
    }
}
