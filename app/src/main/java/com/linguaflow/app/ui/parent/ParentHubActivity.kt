package com.linguaflow.app.ui.parent

import com.linguaflow.app.core.profile.displayName
import com.linguaflow.app.ui.theme.kidsBold
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.data.DictionaryDatabase
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.settings.SettingsActivity
import com.linguaflow.app.ui.theme.BentoLayout
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView

/**
 * Hidden Parent Hub behind the top-right padlock icon.
 * Houses all advanced tools cleanly in 4 tidy cards so the Child's 3-Tab UI stays 100% focused.
 */
class ParentHubActivity : KidsActivity() {

    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
        val app = application as? com.linguaflow.app.LinguaFlowApp ?: return
        if (!app.databasesUnpacked) app.onDatabasesReady { container.post { if (!isFinishing && !isDestroyed) render() } }
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        // Lần đầu mở ứng dụng, từ điển còn đang được bung ra: chưa có số thì để trống, không bắt màn hình đứng chờ.
        val totalWords = if (DictionaryDatabase.isReady) DictionaryDatabase.getTotalWordCount(this) else 0
        val totalLessons = if (LessonsDatabase.isReady) LessonsDatabase.getTotalLessonCount(this) else 0

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Góc Phụ Huynh"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        grid = null

        // Calm Lavender Welcome Header
        val headCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.candyCard(4, palette, density, 22f)
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        headCard.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(12) }
            setIcon("lock", Color.parseColor("#8B5CF6"), Color.WHITE, true)
        })
        val headCandy = GlassThemeEngine.candyPalette(4, palette.isDark)
        val headCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        headCol.addView(TextView(this).apply { text = "Góc dành cho Bố Mẹ"; textSize = 17.5f; kidsBold(); setTextColor(headCandy.titleInk) })
        headCol.addView(TextView(this).apply {
            text = "Hồ sơ: ${p.displayName} · đã học ${p.completedLessons.size} bài · Chuỗi ${ProfileManager.getStreak(p)} ngày"
            textSize = 14.5f; setTextColor(headCandy.subInk); setPadding(0, dp(2), 0, 0)
        })
        headCard.addView(headCol)
        container.addView(headCard)

        // Thiếu giọng tiếng Việt thì bé không nghe được lời hướng dẫn mà không ai biết vì sao
        if (NativeSpeechEngine.isVietnameseVoiceMissing()) {
            addHubRow(
                icon = "speaker", badgeColor = "#DB5206",
                title = "Cài giọng đọc tiếng Việt",
                sub = "Máy chưa có giọng Việt nên bé chưa nghe được lời hướng dẫn. Chạm để cài.",
                palette = palette
            ) {
                val opened = listOf(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA, "com.android.settings.TTS_SETTINGS").any { action ->
                    try { startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (_: Throwable) { false }
                }
                if (!opened) Toast.makeText(this, "Vào Cài đặt, tìm \"Chuyển văn bản thành giọng nói\" rồi tải tiếng Việt.", Toast.LENGTH_LONG).show()
            }
        }

        grid = BentoLayout(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        container.addView(grid)
        addHubRow(
            icon = "dict", badgeColor = "#8B5CF6",
            title = if (totalWords > 0) "Từ điển ${com.linguaflow.app.ui.common.KidsUi.number(totalWords)} từ" else "Từ điển Anh – Việt",
            sub = "Tra Anh – Việt không cần mạng, lưu từ để ôn",
            palette = palette
        ) { startActivity(Intent(this, DictionaryActivity::class.java)) }

        addHubRow(
            icon = "map", badgeColor = "#10B981",
            title = if (totalLessons > 0) "Kho ${com.linguaflow.app.ui.common.KidsUi.number(totalLessons)} bài học" else "Kho bài học",
            sub = "Chọn bài theo trình độ, kiểm tra xếp lớp",
            palette = palette
        ) { startActivity(Intent(this, WorldCatalogActivity::class.java)) }

        addHubRow(
            icon = "headphones", badgeColor = "#3B82F6",
            title = "Theo dõi và giờ học",
            sub = "Tiến bộ của bé, giới hạn giờ, giao bài riêng",
            palette = palette
        ) { startActivity(Intent(this, ParentToolsActivity::class.java)) }

        addHubRow(
            icon = "settings", badgeColor = "#F59E0B",
            title = "Cài đặt",
            sub = "Hồ sơ và tuổi của bé, giọng đọc, sao lưu, cập nhật",
            palette = palette
        ) { startActivity(Intent(this, SettingsActivity::class.java)) }

        // Clean Exit Button back to Focused Kids Mode
        container.addView(TextView(this).apply {
            text = "Về màn hình của bé"
            textSize = 15f; kidsBold(); gravity = Gravity.CENTER
            setTextColor(palette.textPrimary)
            background = GlassThemeEngine.glassCard(palette, density, 18f)
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); finish() }
        })
    }

    private var grid: BentoLayout? = null

    private fun addHubRow(icon: String, badgeColor: String, title: String, sub: String, palette: GlassThemeEngine.Palette, onClick: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GlassThemeEngine.glassCard(palette, density, 28f)
            setPadding(dp(16), dp(16), dp(14), dp(18))
            minimumHeight = dp(168)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { if (grid == null) bottomMargin = dp(12) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
        }
        row.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(50), dp(50)).apply { bottomMargin = dp(12) }
            setIcon(icon, Color.parseColor(badgeColor), Color.WHITE, true)
        })
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        col.addView(TextView(this).apply { text = title; textSize = 17f; kidsBold(); setTextColor(palette.textPrimary) })
        col.addView(TextView(this).apply { text = sub; textSize = 14.5f; setTextColor(palette.textSecondary); setPadding(0, dp(2), 0, 0) })
        row.addView(col)
        grid?.let { it.addView(row); BentoLayout.setHalf(row, true) } ?: container.addView(row)
    }
}
