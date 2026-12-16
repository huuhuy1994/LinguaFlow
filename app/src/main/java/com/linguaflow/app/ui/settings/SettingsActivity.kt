package com.linguaflow.app.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.backup.BackupManager
import com.linguaflow.app.core.notify.StreakReminderWorker
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.core.update.InAppUpdateManager
import android.content.Intent
import android.widget.ImageView
import com.linguaflow.app.core.theme.AppIconSwitcher
import com.linguaflow.app.ui.common.ParentGateDialog
import com.linguaflow.app.ui.parent.ParentToolsActivity
import com.linguaflow.app.ui.common.StorybookDialog
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView

class SettingsActivity : AppCompatActivity() {

    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var tvUpdateStatus: TextView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    private val exportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = BackupManager.exportToUri(this, uri)
            Toast.makeText(this, if (ok) "✅ Đã xuất tệp sao lưu JSON thành công!" else "Lỗi khi xuất sao lưu.", Toast.LENGTH_LONG).show()
        }
    }

    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val ok = BackupManager.importFromUri(this, uri)
            Toast.makeText(this, if (ok) "✅ Đã khôi phục toàn bộ tiến độ & sticker!" else "Tệp sao lưu không hợp lệ.", Toast.LENGTH_LONG).show()
            if (ok) postRender()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        render()
    }

    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { text = "⚙️ Cài đặt & Góc Phụ huynh"; setTextColor(palette.textPrimary) }

        container.removeAllViews()

        // 1. Kid Profile & Audio Settings
        val profCard = makeCard(palette)
        profCard.addView(makeTitle("👶 Hồ sơ đang chọn: ${p.avatarEmoji} ${p.name}", palette, 16.5f))
        val etName = EditText(this).apply {
            setText(p.name); hint = "Đổi tên hiển thị"; setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            background = GlassThemeEngine.glassCard(palette, density, 12f); setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        profCard.addView(etName)
        profCard.addView(makeAccentBtn("Lưu tên hồ sơ", palette) {
            p.name = etName.text.toString().trim().ifBlank { "Bé Học Giỏi" }; ProfileManager.save()
            Toast.makeText(this, "Đã đổi tên thành ${p.name}", Toast.LENGTH_SHORT).show(); postRender()
        })

        profCard.addView(Switch(this).apply {
            text = "Chế độ Bé học (Bản đồ Đảo Kho Báu + Khóa Phụ huynh)"
            isChecked = p.kidsUiEnabled; setTextColor(palette.textPrimary); setPadding(0, dp(10), 0, dp(4))
            setOnCheckedChangeListener { _, checked -> p.kidsUiEnabled = checked; ProfileManager.save() }
        })
        profCard.addView(Switch(this).apply {
            text = "Giọng đọc hướng dẫn tiếng Việt cho bé chưa biết chữ"
            isChecked = ProfileManager.kidVoiceGuideEnabled; setTextColor(palette.textPrimary); setPadding(0, dp(4), 0, dp(4))
            setOnCheckedChangeListener { _, checked -> ProfileManager.kidVoiceGuideEnabled = checked; ProfileManager.save() }
        })
        profCard.addView(Switch(this).apply {
            text = "Giọng đọc Anh–Anh (UK) (Tắt = Anh–Mỹ US)"
            isChecked = p.accentUk; setTextColor(palette.textPrimary); setPadding(0, dp(4), 0, dp(4))
            setOnCheckedChangeListener { _, checked -> p.accentUk = checked; ProfileManager.save() }
        })
        profCard.addView(Switch(this).apply {
            text = "Âm thanh hiệu ứng vui nhộn (Đúng / Sai / Pháo hoa)"
            isChecked = ProfileManager.soundEnabled; setTextColor(palette.textPrimary); setPadding(0, dp(4), 0, dp(4))
            setOnCheckedChangeListener { _, checked -> ProfileManager.soundEnabled = checked; ProfileManager.save() }
        })
        profCard.addView(Switch(this).apply {
            text = "Nhắc bé giữ chuỗi học hằng ngày lúc ${ProfileManager.reminderHour}:${ProfileManager.reminderMinute}"
            isChecked = ProfileManager.reminderEnabled; setTextColor(palette.textPrimary); setPadding(0, dp(4), 0, dp(4))
            setOnCheckedChangeListener { _, checked ->
                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(this@SettingsActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        ActivityCompat.requestPermissions(this@SettingsActivity, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 409)
                    }
                    ProfileManager.reminderEnabled = checked; ProfileManager.save(); StreakReminderWorker.schedule(this@SettingsActivity)
            }
        })
        profCard.addView(makeSmallBtn("📊 Mở Báo cáo học tập Phụ huynh", palette) { startActivity(Intent(this, ParentToolsActivity::class.java)) }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        })
        container.addView(profCard)

        // 2. ColorOS 17 Liquid Glass Appearance Card
        val themeCard = makeCard(palette)
        themeCard.addView(makeTitle("✨ Giao diện Kính mờ ColorOS 17", palette, 16.5f))
        if (palette.isAcrylicFallback) {
            themeCard.addView(makeSub("⚡ Chế độ Tiết kiệm pin đang bật: Tự động dùng lớp kính Acrylic dự phòng mượt 120Hz.", palette, 12.5f))
        }
        val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        listOf(0 to "Tự động", 1 to "Sáng", 2 to "Tối").forEach { (m, label) ->
            val sel = ProfileManager.themeMode == m
            modeRow.addView(TextView(this).apply {
                text = label; gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD)
                setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density); setPadding(dp(8), dp(8), dp(8), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                setOnClickListener {
                    ProfileManager.themeMode = m
                    if (m == 2) ProfileManager.glassPreset = 3
                    else if (ProfileManager.glassPreset == 3) ProfileManager.glassPreset = 0
                    ProfileManager.save()
                    postRender()
                }
            })
        }
        themeCard.addView(modeRow)

        themeCard.addView(makeSub("Bộ tông kính Liquid Glass:", palette, 13f).apply { setPadding(0, dp(10), 0, dp(4)) })
        GlassThemeEngine.presetNames.forEachIndexed { idx, name ->
            val sel = ProfileManager.glassPreset == idx
            themeCard.addView(TextView(this).apply {
                text = if (sel) "✓ $name" else name; textSize = 13.5f; setTypeface(null, Typeface.BOLD)
                setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = if (sel) GlassThemeEngine.accentButton(palette, density, 12f) else GlassThemeEngine.glassCard(palette, density, 12f)
                setPadding(dp(12), dp(9), dp(12), dp(9))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(5) }
                setOnClickListener { ProfileManager.glassPreset = idx; ProfileManager.themeMode = if (idx == 3) 2 else 1; ProfileManager.save(); postRender() }
            })
        }

        themeCard.addView(Switch(this).apply {
            text = "📳 Rung phản hồi nhẹ 3D khi chạm nút"
            isChecked = ProfileManager.hapticEnabled; setTextColor(palette.textPrimary); setPadding(0, dp(10), 0, dp(4))
            setOnCheckedChangeListener { _, checked -> ProfileManager.hapticEnabled = checked; ProfileManager.save() }
        })
        val tvSpd = makeSub("🐢 Tốc độ đọc tiếng Anh chuẩn: ${"%.2f".format(p.speechRate)}x", palette, 13f).apply { setPadding(0, dp(6), 0, dp(2)) }
        val sbSpd = SeekBar(this).apply {
            max = 50; progress = ((p.speechRate - 0.65f) * 100f).toInt().coerceIn(0, 50)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, prog: Int, fromUser: Boolean) {
                    p.speechRate = (0.65f + prog / 100f).coerceIn(0.65f, 1.15f)
                    tvSpd.text = "🐢 Tốc độ đọc tiếng Anh chuẩn: ${"%.2f".format(p.speechRate)}x"
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { ProfileManager.save() }
            })
        }
        themeCard.addView(tvSpd); themeCard.addView(sbSpd)
        container.addView(themeCard)

        val iconCard = makeCard(palette)
        iconCard.addView(makeTitle("🎨 Đổi Biểu tượng Ứng dụng (ColorOS 17)", palette, 16.5f))
        iconCard.addView(makeSub("Mặc định: Icon 1 (ColorOS 17 Fresh). Chạm để đổi tức thì giữa 3 phong cách ngoài màn hình chính:", palette, 12.5f))
        val iconRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } }
        val previewDrawables = mapOf(AppIconSwitcher.IconStyle.FRESH to R.drawable.ic_app_fresh, AppIconSwitcher.IconStyle.CERAMIC to R.drawable.ic_app_ceramic, AppIconSwitcher.IconStyle.SLATE to R.drawable.ic_app_slate)
        AppIconSwitcher.IconStyle.entries.forEachIndexed { idx, style ->
            val sel = ProfileManager.appIconStyle == style.id
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = if (sel) GlassThemeEngine.accentButton(palette, density, 16f) else GlassThemeEngine.glassCard(palette, density, 16f)
                setPadding(dp(8), dp(10), dp(8), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 2) marginEnd = dp(6) }
                setOnClickListener {
                    ProfileManager.appIconStyle = style.id; ProfileManager.save(); AppIconSwitcher.switchTo(this@SettingsActivity, style); GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                    Toast.makeText(this@SettingsActivity, "Đã đổi biểu tượng sang ${style.labelVi}!", Toast.LENGTH_LONG).show(); postRender()
                }
            }
            col.addView(ImageView(this).apply { setImageResource(previewDrawables[style] ?: R.drawable.ic_app_fresh); layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)); scaleType = ImageView.ScaleType.FIT_CENTER })
            col.addView(TextView(this).apply { text = (if (sel) "✓ " else "") + style.labelVi.substringBefore(" ("); textSize = 11.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(if (sel) Color.WHITE else palette.textPrimary); setPadding(0, dp(6), 0, 0) })
            iconRow.addView(col)
        }
        iconCard.addView(iconRow); container.addView(iconCard)

        val aiCard = makeCard(palette)
        aiCard.addView(makeTitle("🤖 Gemini API Key (Tùy chọn cho AI Talk)", palette, 16f))
        aiCard.addView(makeSub("Để trống = Robot Lingua chạy 100% ngoại tuyến an toàn. Nhập khóa để bé 7–10 tuổi trò chuyện AI mở rộng.", palette, 12.5f))
        val etGemini = EditText(this).apply { setText(ProfileManager.geminiApiKey); hint = "AIza... (tùy chọn)"; setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary); background = GlassThemeEngine.glassCard(palette, density, 12f); setPadding(dp(10), dp(8), dp(10), dp(8)); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        aiCard.addView(etGemini)
        aiCard.addView(makeAccentBtn("Lưu Gemini API Key", palette) { ProfileManager.geminiApiKey = etGemini.text.toString().trim(); ProfileManager.save(); Toast.makeText(this, if (ProfileManager.geminiApiKey.isBlank()) "Đã chuyển AI Talk về Ngoại tuyến." else "✅ Đã lưu khóa Gemini!", Toast.LENGTH_SHORT).show() })
        container.addView(aiCard)

        // 3. GitHub In-Place APK Updater (No Uninstall, Preserves All Kid Progress!)
        val updCard = makeCard(palette)
        val (verName, verCode) = InAppUpdateManager.getCurrentVersionInfo(this)
        updCard.addView(makeTitle("🚀 Tự động cập nhật APK (không mất dữ liệu)", palette, 16f))
        updCard.addView(makeSub("Phiên bản hiện tại: v$verName (build $verCode) · Ký khóa cố định.", palette, 12.5f))
        val etRepo = EditText(this).apply {
            setText(ProfileManager.githubRepo); hint = "owner/repo (vd: Huuhuy1994/LinguaFlow)"
            setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            background = GlassThemeEngine.glassCard(palette, density, 12f); setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        updCard.addView(etRepo)
        tvUpdateStatus = makeSub("Chạm nút dưới để kiểm tra bản cập nhật mới từ GitHub Releases.", palette, 12.5f).apply { setPadding(0, dp(6), 0, 0) }
        updCard.addView(tvUpdateStatus)
        updCard.addView(makeAccentBtn("🔍 Kiểm tra & Cài đè bản mới", palette) {
            ProfileManager.githubRepo = etRepo.text.toString().trim().ifBlank { "Huuhuy1994/LinguaFlow" }
            ProfileManager.save()
            tvUpdateStatus?.text = "Đang kiểm tra ${ProfileManager.githubRepo}..."
            InAppUpdateManager.checkLatestRelease(this, ProfileManager.githubRepo) { info, err ->
                if (err != null || info == null) {
                    tvUpdateStatus?.text = err ?: "Không tìm thấy bản cập nhật."
                } else if (!info.isNewer) {
                    tvUpdateStatus?.text = "✅ Bạn đang dùng bản mới nhất (${info.tagName})!"
                } else if (info.apkDownloadUrl.isBlank()) {
                    tvUpdateStatus?.text = "Có bản ${info.tagName} nhưng chưa đính kèm tệp .apk."
                } else {
                    val msgView = TextView(this).apply {
                        text = "${info.notes}\n\nCài đè trực tiếp sẽ giữ nguyên toàn bộ sao, sticker và tiến độ của bé."
                        textSize = 14f; setTextColor(palette.textSecondary)
                    }
                    StorybookDialog.showCustom(this, "Có bản cập nhật ${info.tagName}!", "trophy", "#3B82F6", msgView, "Tải & Cài ngay", "Để sau") {
                        tvUpdateStatus?.text = "Đang tải APK..."
                        InAppUpdateManager.downloadAndInstall(this, info.apkDownloadUrl,
                            onProgress = { pct -> tvUpdateStatus?.text = "Đang tải bản ${info.tagName}: $pct%" },
                            onError = { msg -> tvUpdateStatus?.text = msg }
                        )
                    }
                }
            }
        })
        container.addView(updCard)

        // 4. Backup & Reset Card
        val dataCard = makeCard(palette)
        dataCard.addView(makeTitle("💾 Sao lưu & Khôi phục JSON", palette, 16f))
        val bRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        bRow.addView(makeSmallBtn("📤 Xuất JSON", palette) { exportLauncher.launch("linguaflow_kids_backup.json") })
        bRow.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        bRow.addView(makeSmallBtn("📥 Nhập JSON", palette) { importLauncher.launch(arrayOf("application/json", "*/*")) })
        dataCard.addView(bRow)
        dataCard.addView(makeSmallBtn("🗑️ Đặt lại tiến độ hồ sơ hiện tại", palette) {
            val warnMsg = TextView(this).apply {
                text = "Toàn bộ sao, sticker và lịch ôn SRS của hồ sơ '${p.name}' sẽ về 0."
                textSize = 14.5f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER
            }
            StorybookDialog.showCustom(this, "Đặt lại tiến độ?", "settings", "#EF4444", warnMsg, "Xóa tiến độ", "Hủy") {
                ProfileManager.resetActiveProfileProgress()
                Toast.makeText(this, "Đã đặt lại tiến độ hồ sơ.", Toast.LENGTH_SHORT).show()
                postRender()
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        })
        container.addView(dataCard)
    }

    private fun makeCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 20f); setPadding(dp(16), dp(14), dp(16), dp(14))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTypeface(null, Typeface.BOLD); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary) }
    private fun makeAccentBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 14.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        background = GlassThemeEngine.accentButton(p, density, 14f); setPadding(dp(12), dp(11), dp(12), dp(11))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
    private fun makeSmallBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(p.textPrimary)
        background = GlassThemeEngine.glassCard(p, density, 12f); setPadding(dp(10), dp(10), dp(10), dp(10))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
}
