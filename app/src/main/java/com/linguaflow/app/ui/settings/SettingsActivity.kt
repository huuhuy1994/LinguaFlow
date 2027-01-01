package com.linguaflow.app.ui.settings

import com.linguaflow.app.core.profile.displayName
import com.linguaflow.app.ui.theme.kidsBold
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.backup.BackupManager
import com.linguaflow.app.core.notify.StreakReminderWorker
import com.linguaflow.app.core.data.DictionaryDatabase
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.data.PackedDatabase
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.core.update.InAppUpdateManager
import android.content.Intent
import android.widget.ImageView
import com.linguaflow.app.core.theme.AppIconSwitcher
import com.linguaflow.app.ui.common.ParentGateDialog
import com.linguaflow.app.ui.parent.ParentToolsActivity
import com.linguaflow.app.ui.common.StorybookDialog
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.LiquidSwitch
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView

class SettingsActivity : KidsActivity() {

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

    private var showAdvanced = false
    private val ui by lazy { com.linguaflow.app.ui.common.KidsUi(this) }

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
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Cài đặt"; setTextColor(palette.textPrimary) }

        container.removeAllViews()

        // 1. Kid Profile & Audio Settings
        val profCard = makeCard(palette)
        profCard.addView(makeTitle("Hồ sơ của bé: ${p.avatarEmoji} ${p.displayName}", palette, 16.5f))
        val etName = EditText(this).apply {
            setText(p.displayName); hint = "Đổi tên hiển thị"; setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            background = GlassThemeEngine.glassCard(palette, density, 12f); setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        profCard.addView(etName)
        profCard.addView(makeAccentBtn("Lưu tên hồ sơ", palette) {
            p.name = etName.text.toString().trim().ifBlank { "Bé Học Giỏi" }; ProfileManager.save()
            Toast.makeText(this, "Đã đổi tên thành ${p.name}", Toast.LENGTH_SHORT).show(); postRender()
        })

        profCard.addView(makeSub("Tuổi của bé (quyết định dạng bài phù hợp):", palette, 15f).apply { setPadding(0, dp(12), 0, dp(6)) })
        val ageRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("4-6" to "4–6", "7-10" to "7–10", "basic" to "Trên 10").forEachIndexed { i, (group, label) ->
            val sel = p.ageGroup == group
            ageRow.addView(TextView(this).apply {
                text = label; gravity = Gravity.CENTER; textSize = 16f; kidsBold()
                setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density); setPadding(dp(8), dp(9), dp(8), dp(12))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (i < 2) marginEnd = dp(6) }
                setOnClickListener { p.ageGroup = group; p.placementStage = ""; ProfileManager.save(); GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); postRender() }
            })
        }
        profCard.addView(ageRow)
        profCard.addView(LiquidSwitch(this).apply {
            text = "Khóa phụ huynh và giao diện cho bé"
            isChecked = p.kidsUiEnabled; setTextColor(palette.textPrimary); textSize = 16f; minimumHeight = dp(46); setPadding(0, dp(6), 0, dp(2))
            setOnCheckedChangeListener { _, checked -> p.kidsUiEnabled = checked; ProfileManager.save() }
        })
        profCard.addView(LiquidSwitch(this).apply {
            text = "Đọc lời hướng dẫn bằng tiếng Việt"
            isChecked = ProfileManager.kidVoiceGuideEnabled; setTextColor(palette.textPrimary); textSize = 16f; minimumHeight = dp(46); setPadding(0, dp(2), 0, dp(2))
            setOnCheckedChangeListener { _, checked -> ProfileManager.kidVoiceGuideEnabled = checked; ProfileManager.save() }
        })
        profCard.addView(LiquidSwitch(this).apply {
            text = "Giọng Anh – Anh (tắt là giọng Mỹ)"
            isChecked = p.accentUk; setTextColor(palette.textPrimary); textSize = 16f; minimumHeight = dp(46); setPadding(0, dp(2), 0, dp(2))
            setOnCheckedChangeListener { _, checked -> p.accentUk = checked; ProfileManager.save() }
        })
        profCard.addView(LiquidSwitch(this).apply {
            text = "Âm thanh khi trả lời đúng, sai"
            isChecked = ProfileManager.soundEnabled; setTextColor(palette.textPrimary); textSize = 16f; minimumHeight = dp(46); setPadding(0, dp(2), 0, dp(2))
            setOnCheckedChangeListener { _, checked -> ProfileManager.soundEnabled = checked; ProfileManager.save() }
        })
        profCard.addView(LiquidSwitch(this).apply {
            text = "Nhắc học hằng ngày lúc ${"%02d:%02d".format(ProfileManager.reminderHour, ProfileManager.reminderMinute)}"
            isChecked = ProfileManager.reminderEnabled; setTextColor(palette.textPrimary); textSize = 16f; minimumHeight = dp(46); setPadding(0, dp(2), 0, dp(2))
            setOnCheckedChangeListener { _, checked ->
                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(this@SettingsActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        ActivityCompat.requestPermissions(this@SettingsActivity, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 409)
                    }
                    ProfileManager.reminderEnabled = checked; ProfileManager.save(); StreakReminderWorker.schedule(this@SettingsActivity)
            }
        })
        profCard.addView(makeSmallBtn("Xem tiến bộ của bé", palette) { startActivity(Intent(this, ParentToolsActivity::class.java)) }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        })
        container.addView(profCard)

        // 2. ColorOS 17 Liquid Glass Appearance Card
        val themeCard = makeCard(palette)
        themeCard.addView(makeTitle("Giao diện", palette, 16.5f))
        if (palette.isAcrylicFallback) {
            themeCard.addView(makeSub("⚡ Chế độ Tiết kiệm pin đang bật: Tự động dùng lớp kính Acrylic dự phòng mượt 120Hz.", palette, 14.5f))
        }
        val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        listOf(0 to "Tự động", 1 to "Sáng", 2 to "Tối").forEach { (m, label) ->
            val sel = ProfileManager.themeMode == m
            modeRow.addView(TextView(this).apply {
                text = label; gravity = Gravity.CENTER; textSize = 14.5f; kidsBold()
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

        themeCard.addView(makeSub("Tông màu:", palette, 14.5f).apply { setPadding(0, dp(10), 0, dp(4)) })
        val presets = GlassThemeEngine.presetNames.withIndex().toList()
        presets.chunked(2).forEach { pair ->
            val row = ui.equalRow().apply { (layoutParams as LinearLayout.LayoutParams).topMargin = dp(6) }
            pair.forEachIndexed { col, (idx, name) ->
                val sel = ProfileManager.glassPreset == idx
                row.addView(TextView(this).apply {
                    text = if (sel) "✓ $name" else name; textSize = 15f; kidsBold(); gravity = Gravity.CENTER
                    setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                    background = if (sel) GlassThemeEngine.accentButton(palette, density, 14f) else GlassThemeEngine.glassCard(palette, density, 14f)
                    setPadding(dp(8), dp(10), dp(8), dp(13))
                    setOnClickListener { ProfileManager.glassPreset = idx; ProfileManager.themeMode = if (idx == 3) 2 else 1; ProfileManager.save(); postRender() }
                }, ui.tileLp(isLast = col == 1, gap = dp(8)))
            }
            if (pair.size == 1) row.addView(ui.emptyTile(isLast = true))
            themeCard.addView(row)
        }

        themeCard.addView(LiquidSwitch(this).apply {
            text = "Rung nhẹ khi chạm nút"
            isChecked = ProfileManager.hapticEnabled; setTextColor(palette.textPrimary); textSize = 16f; minimumHeight = dp(46); setPadding(0, dp(6), 0, dp(2))
            setOnCheckedChangeListener { _, checked -> ProfileManager.hapticEnabled = checked; ProfileManager.save() }
        })
        val tvSpd = makeSub("Tốc độ đọc tiếng Anh: ${"%.2f".format(p.speechRate)}x", palette, 15f).apply { setPadding(0, dp(6), 0, dp(2)) }
        val sbSpd = SeekBar(this).apply {
            max = 50; progress = ((p.speechRate - 0.65f) * 100f).toInt().coerceIn(0, 50)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, prog: Int, fromUser: Boolean) {
                    p.speechRate = (0.65f + prog / 100f).coerceIn(0.65f, 1.15f)
                    tvSpd.text = "Tốc độ đọc tiếng Anh: ${"%.2f".format(p.speechRate)}x"
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { ProfileManager.save() }
            })
        }
        themeCard.addView(tvSpd); themeCard.addView(sbSpd)
        container.addView(themeCard)

        val iconCard = makeCard(palette)
        iconCard.addView(makeTitle("Biểu tượng ứng dụng", palette, 16.5f))
        iconCard.addView(makeSub("Chạm để đổi hình ở màn hình chính của máy. Máy có thể mất vài giây để cập nhật.", palette, 14.5f))
        val iconRow = ui.equalRow().apply { (layoutParams as LinearLayout.LayoutParams).topMargin = dp(10) }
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
            col.addView(ImageView(this).apply { setImageResource(previewDrawables[style] ?: R.drawable.ic_app_fresh); layoutParams = LinearLayout.LayoutParams(dp(68), dp(68)); scaleType = ImageView.ScaleType.FIT_CENTER })
            col.addView(TextView(this).apply { text = (if (sel) "✓ " else "") + style.labelVi; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(if (sel) Color.WHITE else palette.textPrimary); setPadding(0, dp(6), 0, 0) })
            iconRow.addView(col)
        }
        iconCard.addView(iconRow); container.addView(iconCard)

        // 3. GitHub In-Place APK Updater (No Uninstall, Preserves All Kid Progress!)
        val updCard = makeCard(palette)
        val (verName, verCode) = InAppUpdateManager.getCurrentVersionInfo(this)
        updCard.addView(makeTitle("Phiên bản", palette, 16f))
        updCard.addView(makeSub("LinguaFlow Kids $verName ($verCode)\n${dataStatus()}", palette, 15f))
        val etRepo = EditText(this).apply {
            setText(ProfileManager.githubRepo); hint = "owner/repo (vd: Huuhuy1994/LinguaFlow)"
            setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            background = GlassThemeEngine.glassCard(palette, density, 12f); setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        if (showAdvanced) { updCard.addView(makeSub("Kho mã nguồn trên GitHub:", palette, 14.5f).apply { setPadding(0, dp(8), 0, 0) }); updCard.addView(etRepo) }
        tvUpdateStatus = makeSub("Cài bản mới đè lên bản cũ thì sao và tiến độ của bé vẫn giữ nguyên.", palette, 14.5f).apply { setPadding(0, dp(6), 0, 0) }
        updCard.addView(tvUpdateStatus)
        updCard.addView(makeAccentBtn("Kiểm tra bản mới", palette) {
            ProfileManager.githubRepo = etRepo.text.toString().trim().ifBlank { "Huuhuy1994/LinguaFlow" }
            ProfileManager.save()
            tvUpdateStatus?.text = "Đang kiểm tra ${ProfileManager.githubRepo}..."
            InAppUpdateManager.checkLatestRelease(this, ProfileManager.githubRepo) { info, err ->
                if (err != null || info == null) {
                    tvUpdateStatus?.text = err ?: "Không tìm thấy bản cập nhật."
                } else if (!info.isNewer) {
                    tvUpdateStatus?.text = "Bạn đang dùng bản mới nhất (${info.tagName})."
                } else if (info.apkDownloadUrl.isBlank()) {
                    tvUpdateStatus?.text = "Có bản ${info.tagName} nhưng chưa đính kèm tệp .apk."
                } else {
                    val msgView = TextView(this).apply {
                        text = "${info.notes}\n\nCài đè trực tiếp sẽ giữ nguyên toàn bộ sao, sticker và tiến độ của bé."
                        textSize = 14.5f; setTextColor(palette.textSecondary)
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
        dataCard.addView(makeTitle("Sao lưu tiến độ", palette, 16f))
        val bRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        bRow.addView(makeSmallBtn("Lưu ra tệp", palette) { exportLauncher.launch("linguaflow_kids_backup.json") })
        bRow.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        bRow.addView(makeSmallBtn("Mở từ tệp", palette) { importLauncher.launch(arrayOf("application/json", "*/*")) })
        dataCard.addView(bRow)
        dataCard.addView(makeSmallBtn("Xóa tiến độ của ${p.name}", palette) {
            val warnMsg = TextView(this).apply {
                text = "Toàn bộ sao, nhãn dán và lịch ôn của hồ sơ '${p.name}' sẽ về 0."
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
        if (ProfileManager.getProfiles().size > 1) dataCard.addView(makeSmallBtn("Xóa hồ sơ ${p.name}", palette) {
            val warn = makeSub("Xóa hẳn hồ sơ “${p.name}” cùng toàn bộ tiến độ. Không lấy lại được nếu chưa sao lưu.", palette, 16f).apply { gravity = Gravity.CENTER }
            StorybookDialog.showCustom(this, "Xóa hồ sơ này?", "settings", "#EF4444", warn, "Xóa hồ sơ", "Hủy") {
                ProfileManager.deleteProfile(p.id)
                Toast.makeText(this, "Đã xóa hồ sơ.", Toast.LENGTH_SHORT).show()
                postRender()
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        })
        container.addView(dataCard)

        val creditCard = makeCard(palette)
        creditCard.addView(makeTitle("Nguồn tranh và từ điển", palette, 16f))
        creditCard.addView(makeSub(
            "Tranh từ vựng dùng Fluent Emoji (Microsoft, MIT), Mulberry Symbols (Steve Lee, CC BY-SA 4.0), OpenMoji (CC BY-SA 4.0), Noto Emoji (Google, Apache 2.0), Flat Color Icons và Circle Flags (MIT); đã ghép và đổi nền.\n" +
                "Từ điển Anh – Việt: Hồ Ngọc Đức, The Free Vietnamese Dictionary Project (GNU GPL).", palette, 14.5f))
        container.addView(creditCard)

        container.addView(makeSmallBtn(if (showAdvanced) "Ẩn phần nâng cao" else "Hiện phần nâng cao", palette) { showAdvanced = !showAdvanced; postRender() }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        })
        if (showAdvanced) addAdvancedCard(palette)
    }

    /** Cho biết dữ liệu bài học và từ điển có mở được trên máy này không. */
    private fun dataStatus(): String {
        val problem = PackedDatabase.errorOf(LessonsDatabase.ASSET_NAME) ?: PackedDatabase.errorOf(DictionaryDatabase.ASSET_NAME)
        return when {
            problem != null -> "Dữ liệu bị lỗi, đang dùng bản rút gọn. Chi tiết: $problem"
            !LessonsDatabase.isReady || !DictionaryDatabase.isReady -> "Dữ liệu đang được chuẩn bị"
            else -> "${com.linguaflow.app.ui.common.KidsUi.number(LessonsDatabase.getTotalLessonCount(this))} bài học, ${com.linguaflow.app.ui.common.KidsUi.number(DictionaryDatabase.getTotalWordCount(this))} từ trong từ điển"
        }
    }

    private fun addAdvancedCard(palette: GlassThemeEngine.Palette) {
        val aiCard = makeCard(palette)
        aiCard.addView(makeTitle("Khóa Gemini API", palette, 16f))
        aiCard.addView(makeSub("Không bắt buộc. Có khóa thì Lingua trả lời tự do hơn khi trò chuyện, cần mạng. Để trống thì Lingua chỉ dùng câu có sẵn, không cần mạng.", palette, 14.5f))
        val etGemini = EditText(this).apply { setText(ProfileManager.geminiApiKey); hint = "AIza... (tùy chọn)"; setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary); background = GlassThemeEngine.glassCard(palette, density, 12f); setPadding(dp(10), dp(8), dp(10), dp(8)); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        aiCard.addView(etGemini)
        aiCard.addView(makeAccentBtn("Lưu khóa", palette) { ProfileManager.geminiApiKey = etGemini.text.toString().trim(); ProfileManager.save(); Toast.makeText(this, if (ProfileManager.geminiApiKey.isBlank()) "Lingua dùng câu có sẵn, không cần mạng." else "Đã lưu khóa Gemini.", Toast.LENGTH_SHORT).show() })
        container.addView(aiCard)
    }

    private fun makeCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 20f); setPadding(dp(16), dp(14), dp(16), dp(14))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; kidsBold(); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary) }
    private fun makeAccentBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        background = GlassThemeEngine.accentButton(p, density, 14f); setPadding(dp(12), dp(11), dp(12), dp(11))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
    private fun makeSmallBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(p.textPrimary)
        background = GlassThemeEngine.glassCard(p, density, 12f); setPadding(dp(10), dp(10), dp(10), dp(10))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
}
