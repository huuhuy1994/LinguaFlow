package com.linguaflow.app.ui.parent

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.data.DictionaryDatabase
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.settings.SettingsActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView

/**
 * Hidden Parent Hub behind the top-right padlock icon.
 * Houses all advanced tools cleanly in 4 tidy cards so the Child's 3-Tab UI stays 100% focused.
 */
class ParentHubActivity : AppCompatActivity() {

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
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        val totalWords = DictionaryDatabase.getTotalWordCount(this)
        val totalLessons = LessonsDatabase.getTotalLessonCount(this)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { text = "Góc Phụ Huynh"; setTextColor(palette.textPrimary) }

        container.removeAllViews()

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
        headCol.addView(TextView(this).apply { text = "Góc dành cho Bố Mẹ"; textSize = 17.5f; setTypeface(null, Typeface.BOLD); setTextColor(headCandy.titleInk) })
        headCol.addView(TextView(this).apply {
            text = "Hồ sơ: ${p.name} · ${p.completedLessons.size}/$totalLessons bài · Chuỗi ${ProfileManager.getStreak(p)} ngày"
            textSize = 12.5f; setTextColor(headCandy.subInk); setPadding(0, dp(2), 0, 0)
        })
        headCard.addView(headCol)
        container.addView(headCard)

        // 4 Tidy Parent Navigation Cards
        addHubRow(
            icon = "dict", badgeColor = "#8B5CF6",
            title = "Từ điển ${"%,d".format(totalWords)} từ",
            sub = "Tra cứu song ngữ Anh – Việt offline FTS4 & thêm SRS",
            palette = palette
        ) { startActivity(Intent(this, DictionaryActivity::class.java)) }

        addHubRow(
            icon = "map", badgeColor = "#10B981",
            title = "Kho $totalLessons Bài & Xếp lớp",
            sub = "20 Thế giới Cambridge · Chọn chặng & Kiểm tra xếp lớp",
            palette = palette
        ) { startActivity(Intent(this, WorldCatalogActivity::class.java)) }

        addHubRow(
            icon = "headphones", badgeColor = "#3B82F6",
            title = "Tắm Tiếng Anh & Báo cáo 4D",
            sub = "Nghe thụ động hẹn ngủ · Flashcard SRS · Tạo bài tập riêng",
            palette = palette
        ) { startActivity(Intent(this, ParentToolsActivity::class.java)) }

        addHubRow(
            icon = "settings", badgeColor = "#F59E0B",
            title = "Giới hạn giờ chơi & Cài đặt",
            sub = "Hồ sơ tuổi · Giờ ngủ 21:00 · Đổi 3 icon ColorOS 17 · Sao lưu",
            palette = palette
        ) { startActivity(Intent(this, SettingsActivity::class.java)) }

        // Clean Exit Button back to Focused Kids Mode
        container.addView(TextView(this).apply {
            text = "Thoát ra màn hình Bé học"
            textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(palette.textPrimary)
            background = GlassThemeEngine.glassCard(palette, density, 18f)
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); finish() }
        })
    }

    private fun addHubRow(icon: String, badgeColor: String, title: String, sub: String, palette: GlassThemeEngine.Palette, onClick: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(14), dp(14), dp(14), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(11) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
        }
        row.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply { marginEnd = dp(14) }
            setIcon(icon, Color.parseColor(badgeColor), Color.WHITE, true)
        })
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        col.addView(TextView(this).apply { text = title; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary) })
        col.addView(TextView(this).apply { text = sub; textSize = 12.5f; setTextColor(palette.textSecondary); setPadding(0, dp(2), 0, 0) })
        row.addView(col)
        row.addView(TextView(this).apply { text = "›"; textSize = 24f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textSecondary); setPadding(dp(8), 0, dp(2), 0) })
        container.addView(row)
    }
}
