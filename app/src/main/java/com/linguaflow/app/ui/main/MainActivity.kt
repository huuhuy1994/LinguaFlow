package com.linguaflow.app.ui.main

import android.app.AlertDialog
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.LinguaFlowApp
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.DictionaryDatabase
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.engine.SrsSm2Engine
import com.linguaflow.app.core.model.DictEntry
import com.linguaflow.app.core.model.UserProfile
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.common.ParentGateDialog
import com.linguaflow.app.ui.exercise.ExerciseActivity
import com.linguaflow.app.ui.kids.*
import com.linguaflow.app.ui.lesson.LessonActivity
import com.linguaflow.app.ui.parent.ParentToolsActivity
import com.linguaflow.app.ui.settings.SettingsActivity
import com.linguaflow.app.ui.srs.FlashcardSrsActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.SmartVisualCardView
import com.linguaflow.app.ui.visual.TreasureMapView
import com.linguaflow.app.widget.WordOfDayWidgetProvider

class MainActivity : AppCompatActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var topBar: LinearLayout
    private lateinit var contentContainer: LinearLayout
    private lateinit var bottomNav: LinearLayout
    private lateinit var btnProfilePill: TextView
    private lateinit var tvStarsPill: TextView
    private lateinit var btnSettings: TextView

    private val tabButtons = mutableListOf<TextView>()
    private var currentTab = 0
    private var selectedStage = "3-5"
    private var selectedWorldId: String? = null
    private var useTreasureMap = true
    private var lessonSearchQuery = ""
    private var dictSearchQuery = ""
    private var dictTopicFilter = ""
    private var dictSavedOnly = false
    private var dictKidsTierOnly = false
    private var selectedExerciseLessonId = "animals"

    private val mainHandler = Handler(Looper.getMainLooper())
    private var sessionMinutes = 0
    private val minuteTicker = object : Runnable {
        override fun run() {
            ProfileManager.addStudyMinute(1)
            sessionMinutes++
            val p = ProfileManager.getActiveProfile()
            if (ProfileManager.isDailyScreenCapReached(p) || ProfileManager.isBedtimeLockedNow()) {
                postRenderAll()
                return
            }
            if (p.kidsUiEnabled && ProfileManager.eyeBreakMinutes > 0 && sessionMinutes >= ProfileManager.eyeBreakMinutes) {
                sessionMinutes = 0
                showEyeBreakDialog()
            }
            mainHandler.postDelayed(this, 60_000L)
        }
    }

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()
    private fun isTabletWide(): Boolean {
        val cfg = resources.configuration
        return cfg.screenWidthDp >= 720 || (cfg.orientation == Configuration.ORIENTATION_LANDSCAPE && cfg.screenWidthDp >= 600)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this); ExerciseBankRepository.init(this); ProfileManager.init(this)
        speech = NativeSpeechEngine(this)

        setContentView(R.layout.activity_main)
        rootLayout = findViewById(R.id.main_root); topBar = findViewById(R.id.top_bar)
        contentContainer = findViewById(R.id.tab_content_container); bottomNav = findViewById(R.id.bottom_nav)
        btnProfilePill = findViewById(R.id.btn_profile_pill); tvStarsPill = findViewById(R.id.tv_stars_pill); btnSettings = findViewById(R.id.btn_settings)

        tabButtons.addAll(listOf(findViewById(R.id.tab_today), findViewById(R.id.tab_lessons), findViewById(R.id.tab_practice), findViewById(R.id.tab_dict)))
        tabButtons.forEachIndexed { idx, tv ->
            GlassTouchHelper.attachSpring(tv)
            tv.setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); currentTab = idx; postRenderAll() }
        }

        btnProfilePill.setOnClickListener { showProfileSwitcherDialog() }
        tvStarsPill.setOnClickListener { startActivity(Intent(this, StickerWardrobeActivity::class.java)) }
        btnSettings.setOnClickListener { ParentGateDialog.requireGate(this, "Cài đặt") { startActivity(Intent(this, SettingsActivity::class.java)) } }

        // First-Run Smooth DB Unpack Listener
        (application as? LinguaFlowApp)?.onDatabasesReady {
            mainHandler.post { if (!isFinishing && !isDestroyed) renderAll() }
        }

        syncProfileDefaults()
        renderAll()
    }

    override fun onResume() {
        super.onResume()
        syncProfileDefaults(); renderAll(); WordOfDayWidgetProvider.refreshAll(this)
        mainHandler.removeCallbacks(minuteTicker); mainHandler.postDelayed(minuteTicker, 60_000L)
    }

    override fun onPause() { super.onPause(); mainHandler.removeCallbacks(minuteTicker); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }
    private fun postRenderAll() { contentContainer.post { if (!isFinishing && !isDestroyed) renderAll() } }

    private fun syncProfileDefaults() {
        val p = ProfileManager.getActiveProfile()
        selectedStage = when {
            p.placementStage.isNotBlank() -> p.placementStage
            p.ageGroup == "4-6" || p.ageGroup == "3-5" -> "3-5"
            p.ageGroup == "5-7" -> "5-7"
            p.ageGroup == "7-10" -> "7-10"
            else -> "10-12"
        }
        useTreasureMap = p.kidsUiEnabled
    }

    private fun renderAll() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        ProfileManager.ensureTodayDailyQuest(p)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark
        }
        rootLayout.background = GlassThemeEngine.auroraBackground(palette)
        topBar.background = GlassThemeEngine.glassCard(palette, density, 18f)
        bottomNav.setBackgroundColor(palette.navBarBg)

        btnProfilePill.text = "${p.avatarEmoji} ${p.name} ▾"; btnProfilePill.setTextColor(palette.textPrimary)
        tvStarsPill.text = "⭐ ${p.starsBank}"; tvStarsPill.background = GlassThemeEngine.glassCard(palette, density, 14f); tvStarsPill.setTextColor(palette.textPrimary)
        btnSettings.setTextColor(palette.textPrimary)

        val tabLabels = if (p.kidsUiEnabled) listOf("🏠\nBé học", "🗺️\n1000 Bài", "🎮\nTrò chơi", "📖\n100K Từ")
        else listOf("🏠\nHôm nay", "🌍\n20 Thế giới", "🎯\n25 Chế độ", "📖\nTừ điển")
        tabButtons.forEachIndexed { idx, tv ->
            val sel = idx == currentTab
            tv.text = tabLabels[idx]; tv.setTextColor(if (sel) Color.WHITE else palette.textSecondary)
            tv.background = if (sel) GlassThemeEngine.accentButton(palette, density, 14f) else null
        }

        contentContainer.removeAllViews()

        // Proposal #4: Bedtime Lock or Daily Screen Cap Sleeping Screen!
        if (ProfileManager.isBedtimeLockedNow() || ProfileManager.isDailyScreenCapReached(p)) {
            renderSleepLockScreen(palette, ProfileManager.isBedtimeLockedNow())
            return
        }

        // Proposal #5: First-Run Setup Banner while 100K+ SQLite FTS5 DB unpacks
        val app = application as? LinguaFlowApp
        if (app != null && !app.databasesUnpacked) {
            val setupCard = makeGlassCard(palette)
            setupCard.addView(makeTitle("⏳ Đang chuẩn bị 1.000 bài học & 100.000+ từ điển...", palette, 15f))
            setupCard.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                isIndeterminate = true; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)).apply { topMargin = dp(8) }
            })
            contentContainer.addView(setupCard)
        }

        when (currentTab) {
            0 -> buildTodayTab(palette)
            1 -> buildWorldsAnd1000LessonsTab(palette)
            2 -> buildPracticeTab(palette)
            3 -> buildDictionary100kTab(palette)
        }
    }

    private fun renderSleepLockScreen(palette: GlassThemeEngine.Palette, isBedtime: Boolean) {
        val p = ProfileManager.getActiveProfile()
        val card = makeGlassCard(palette).apply { gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(20), dp(26), dp(20), dp(26)) }
        card.addView(TextView(this).apply { text = "🌙✨😴✨🌙"; textSize = 38f; gravity = Gravity.CENTER })
        card.addView(RobotMascotView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(120), dp(130)); setAccessory(p.equippedAccessory) })
        val title = if (isBedtime) "Robot Lingua đã đắp chăn đi ngủ rồi!" else "Hôm nay bé đã học đủ ${ProfileManager.dailyScreenCapMinutes} phút rồi!"
        val desc = if (isBedtime) "Đến giờ đi ngủ (${ProfileManager.bedtimeStartHour}:00 – ${ProfileManager.bedtimeEndHour}:30) rồi bé ơi. Bé vẫn có thể nghe 'Tắm Tiếng Anh' ru ngủ không cần nhìn màn hình nhé!"
        else "Đôi mắt của bé cần nghỉ ngơi! Hẹn gặp lại bé vào ngày mai để nhận thêm sao vàng nhé!"
        card.addView(makeTitle(title, palette, 20f).apply { gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(6)) })
        card.addView(makeSub(desc, palette, 14.5f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(16)) })
        card.addView(makeAccentBtn("🎧 Nghe 'Tắm Tiếng Anh' (không hại mắt)", palette) {
            startActivity(Intent(this, AudioBathActivity::class.java))
        })
        card.addView(makeSmallBtn("🔓 Phụ huynh mở khóa thêm hôm nay", palette) {
            ParentGateDialog.requireGate(this, "Mở khóa thời gian học") {
                ProfileManager.grantParentOverrideToday()
                Toast.makeText(this, "Đã mở khóa thêm cho bé hôm nay!", Toast.LENGTH_SHORT).show()
                postRenderAll()
            }
        }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } })
        contentContainer.addView(card)
    }

    private fun buildTodayTab(palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        val nextLesson = LessonsDatabase.getFirstUncompletedLesson(this, selectedStage, p.completedLessons) ?: ProfileManager.nextRecommendedLesson(p)
        val totalLessons = LessonsDatabase.getTotalLessonCount(this)
        val totalDict = DictionaryDatabase.getTotalWordCount(this)
        val dueSrsCount = SrsSm2Engine.getDueCards(p.srsDeck.values).size

        val heroCard = makeGlassCard(palette)
        val heroRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val mascot = RobotMascotView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(86), dp(94)); setAccessory(p.equippedAccessory) }
        val cheers = listOf("You can do it!" to "Bé làm được mà!", "Let's learn together!" to "Cùng chinh phục 1.000 bài học nhé!", "Great job!" to "Hôm nay bé thật giỏi!")
        val greetCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) } }
        val tvGreetEn = makeTitle("Xin chào, ${p.name}!", palette, 18.5f)
        val stageBadge = when (selectedStage) { "3-5" -> "🐣 Mầm non Pre-A1"; "5-7" -> "🌱 Khởi động Starters"; "7-10" -> "🚀 Tiểu học Movers"; else -> "🌟 Giao tiếp Flyers" }
        val tvGreetSub = makeSub("$stageBadge · Lv.${p.level} · 🔥 ${ProfileManager.getStreak(p)} ngày\n$totalLessons bài học · ${"%,d".format(totalDict)} từ điển offline!", palette, 12.5f)
        val xpBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 500; progress = p.xp.coerceIn(0, 500); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)).apply { topMargin = dp(8) } }
        greetCol.addView(tvGreetEn); greetCol.addView(tvGreetSub); greetCol.addView(xpBar)
        heroRow.addView(mascot); heroRow.addView(greetCol); heroCard.addView(heroRow)
        mascot.setOnClickListener { mascot.bounceCheer(); val (en, vi) = cheers.random(); tvGreetSub.text = "🤖 “$en” — $vi"; GlassSoundSynth.play(GlassSoundSynth.Kind.POP); speech.speakEnglish(en) }

        val questCard = makeGlassCard(palette)
        questCard.addView(makeTitle("🏆 Nhiệm vụ 5 phút hôm nay (${p.dailyQuestDone.count { it }}/3)", palette, 16f))
        val qRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        listOf("1. Học bài\n" + if (p.dailyQuestDone[0]) "✅" else "▶", "2. Ôn SRS\n" + if (p.dailyQuestDone[1]) "✅" else "▶", "3. Trò chơi\n" + if (p.dailyQuestDone[2]) "✅" else "▶").forEachIndexed { idx, txt ->
            val ok = p.dailyQuestDone[idx]
            qRow.addView(TextView(this).apply {
                text = txt; textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(if (ok) Color.WHITE else palette.textPrimary)
                background = if (ok) GlassThemeEngine.greenButton(density, 14f) else GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(6), dp(10), dp(6), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    when (idx) {
                        0 -> openLesson(nextLesson.id)
                        1 -> startActivity(Intent(this@MainActivity, FlashcardSrsActivity::class.java))
                        else -> startActivity(Intent(this@MainActivity, ExerciseActivity::class.java).putExtra("lesson_id", nextLesson.id).putExtra("mode", ExerciseEngine.Mode.MIX.id))
                    }
                }
            })
        }
        val chestReady = p.dailyQuestDone.all { it } && !p.dailyChestClaimed
        qRow.addView(TextView(this).apply {
            text = if (p.dailyChestClaimed) "✨\nĐã mở" else if (chestReady) "🎁\nMỞ!" else "🔒\nRương"; textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(if (chestReady) Color.WHITE else palette.textPrimary); background = if (chestReady) GlassThemeEngine.warmButton(density, 14f) else GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(8), dp(10), dp(8), dp(10))
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { val (ok, msg) = ProfileManager.claimDailyTreasureChest(); GlassSoundSynth.play(if (ok) GlassSoundSynth.Kind.FANFARE else GlassSoundSynth.Kind.TICK); Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show(); if (ok) postRenderAll() }
        })
        questCard.addView(qRow)

        if (isTabletWide()) {
            val pairRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            heroCard.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(10); bottomMargin = dp(12) }
            questCard.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { bottomMargin = dp(12) }
            pairRow.addView(heroCard); pairRow.addView(questCard); contentContainer.addView(pairRow)
        } else {
            contentContainer.addView(heroCard); contentContainer.addView(questCard)
        }

        val contCard = makeGlassCard(palette)
        contCard.addView(makeSub("BÀI HỌC TIẾP THEO · ${nextLesson.sceneTheme.titleVi.uppercase()}", palette, 11.5f))
        contCard.addView(makeTitle("${nextLesson.emoji} Bài ${nextLesson.no}: ${nextLesson.title} – ${nextLesson.vi}", palette, 19f))
        contCard.addView(makeSub(nextLesson.subtitle, palette))
        contCard.addView(makeAccentBtn("▶ Vào học ngay!", palette) { openLesson(nextLesson.id) })
        contentContainer.addView(contCard)

        // Flagship v3.0 Interactive Family & Kids Hub (Including Proposals #1, #2, #3!)
        val labCard = makeGlassCard(palette)
        labCard.addView(makeTitle("✨ Phòng học Thông minh & Gia đình v3.0", palette, 16.5f))
        fun addRow(t1: String, s1: String, a1: () -> Unit, t2: String, s2: String, a2: () -> Unit) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
            r.addView(makeTileBtn(t1, s1, palette, a1)); r.addView(makeSpacerW(8)); r.addView(makeTileBtn(t2, s2, palette, a2)); labCard.addView(r)
        }
        addRow("🎧 Tắm Tiếng Anh", "Nghe thụ động & hẹn ngủ", { startActivity(Intent(this, AudioBathActivity::class.java)) },
               "⚔️ Bố Mẹ & Bé Thi", "Chia 2 màn hình chấp 1s", { startActivity(Intent(this, SplitBattleActivity::class.java)) })
        addRow("✍️ Tập tô A–Z", "Tô chữ & số phát sáng", { startActivity(Intent(this, LetterTracingActivity::class.java)) },
               "🧲 Ghép vần CVC", "c + a + t → cat", { startActivity(Intent(this, CvcBlendingActivity::class.java)) })
        addRow("🤖 AI Talk Lingua", "Trò chuyện có tranh", { startActivity(Intent(this, AiTalkActivity::class.java)) },
               "🧭 Xếp lớp 2 phút", "Chọn đúng Thế giới học", { startActivity(Intent(this, PlacementTestActivity::class.java)) })
        addRow("🐾 Thú cưng & Đồ", ProfileManager.petEvolutionStage(p.petXp), { startActivity(Intent(this, StickerWardrobeActivity::class.java)) },
               "🧠 Flashcard 3D", if (dueSrsCount > 0) "$dueSrsCount từ đến hạn" else "Ôn SRS SM-2", { startActivity(Intent(this, FlashcardSrsActivity::class.java)) })
        contentContainer.addView(labCard)

        val wod = CurriculumRepository.getWordOfDay()
        val wodCard = makeGlassCard(palette)
        wodCard.addView(makeSub("☀️ TỪ VỰNG HÔM NAY", palette, 11.5f))
        val wodRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) } }
        wodRow.addView(TextView(this).apply { text = wod.emoji; textSize = 40f; setPadding(0, 0, dp(10), 0) })
        val wodCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        wodCol.addView(makeTitle("${wod.en}  ${wod.ipa}  ·  ${wod.vi}", palette, 16.5f))
        wodCol.addView(makeSub("“${wod.phrase}” — ${wod.phraseVi}", palette, 12.5f))
        wodRow.addView(wodCol); wodCard.addView(wodRow)

        val aRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        aRow.addView(makeSmallBtn("🔊 Nghe chuẩn", palette) { speech.speakEnglish("${wod.en}. ${wod.phrase}") })
        aRow.addView(makeSpacerW(8))
        aRow.addView(makeSmallBtn("🐢 Rùa chậm 0.6x", palette) { speech.speakSlowTurtle(wod.en) })
        wodCard.addView(aRow)

        val btnParent = makeSmallBtn("👨‍👩‍👧 Góc Phụ huynh (Biểu đồ 4D, Kỷ luật giờ & Tạo bài tập)", palette) {
            ParentGateDialog.requireGate(this, "Góc Phụ huynh") { startActivity(Intent(this, ParentToolsActivity::class.java)) }
        }
        (btnParent.layoutParams as LinearLayout.LayoutParams).topMargin = dp(10)
        wodCard.addView(btnParent)
        contentContainer.addView(wodCard)
    }

    private fun buildWorldsAnd1000LessonsTab(palette: GlassThemeEngine.Palette) {
        val headerCard = makeGlassCard(palette)
        val total = LessonsDatabase.getTotalLessonCount(this)
        headerCard.addView(makeTitle("🌍 20 Thế giới Phiêu lưu · $total Bài học", palette, 18f))

        val stageRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        listOf("3-5" to "3–5t\nPre-A1", "5-7" to "5–7t\nStarters", "7-10" to "7–10t\nMovers", "10-12" to "10–12+\nFlyers").forEach { (st, lbl) ->
            val sel = selectedStage == st
            stageRow.addView(TextView(this).apply {
                text = lbl; textSize = 11.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density); setPadding(dp(4), dp(7), dp(4), dp(7))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(4) }
                setOnClickListener { selectedStage = st; selectedWorldId = null; postRenderAll() }
            })
        }
        headerCard.addView(stageRow)

        val etSearch = EditText(this).apply {
            hint = "Tìm trong 1.000 bài học (vd: dinosaur, space, airport...)"
            setText(lessonSearchQuery); setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            setPadding(dp(12), dp(9), dp(12), dp(9)); background = GlassThemeEngine.glassCard(palette, density, 12f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        }
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { lessonSearchQuery = s?.toString().orEmpty(); renderWorldsBody(palette) }
        })
        headerCard.addView(etSearch)
        contentContainer.addView(headerCard)

        contentContainer.addView(LinearLayout(this).apply { id = R.id.dynamic_lesson_list; orientation = LinearLayout.VERTICAL })
        renderWorldsBody(palette)
    }

    private fun renderWorldsBody(palette: GlassThemeEngine.Palette) {
        val host = contentContainer.findViewById<LinearLayout>(R.id.dynamic_lesson_list) ?: return
        host.removeAllViews()
        val p = ProfileManager.getActiveProfile()
        if (lessonSearchQuery.trim().isNotEmpty()) {
            val hits = LessonsDatabase.searchLessons(this, lessonSearchQuery.trim(), 40)
            if (hits.isEmpty()) { host.addView(makeGlassCard(palette).apply { addView(makeSub("Không tìm thấy bài học phù hợp.", palette)) }); return }
            hits.forEach { ls -> host.addView(makeLessonRowCard(ls.id, ls.globalNo, ls.emoji, ls.title, ls.vi, ls.sceneTheme.titleVi, p, palette)) }
            return
        }
        val worlds = LessonsDatabase.getWorldsForStage(this, selectedStage)
        val curWorld = worlds.firstOrNull { it.id == selectedWorldId }
        if (curWorld == null) {
            worlds.chunked(2).forEach { pair ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) } }
                pair.forEachIndexed { idx, w ->
                    val wLessons = LessonsDatabase.getLessonsInWorld(this, w.id)
                    val doneCount = wLessons.count { p.completedLessons.contains(it.id) }
                    val wCard = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 20f); setPadding(dp(14), dp(14), dp(14), dp(14))
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx == 0 && pair.size == 2) marginEnd = dp(10) }
                        GlassTouchHelper.attachSpring(this)
                        setOnClickListener { selectedWorldId = w.id; postRenderAll() }
                    }
                    wCard.addView(TextView(this).apply { text = w.emoji; textSize = 36f })
                    wCard.addView(makeTitle("Thế giới ${w.worldNo}: ${w.titleVi}", palette, 14.5f).apply { setPadding(0, dp(4), 0, 0) })
                    wCard.addView(makeSub("${w.titleEn}\n$doneCount / ${wLessons.size} bài", palette, 12f))
                    row.addView(wCard)
                }
                host.addView(row)
            }
            return
        }

        val navCard = makeGlassCard(palette)
        val topRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        topRow.addView(makeSmallBtn("⬅ 20 Thế giới", palette) { selectedWorldId = null; postRenderAll() })
        topRow.addView(makeSpacerW(8))
        topRow.addView(makeSmallBtn(if (useTreasureMap) "📋 Xem đủ 50 bài" else "🗺️ Đảo Kho Báu", palette) { useTreasureMap = !useTreasureMap; postRenderAll() })
        navCard.addView(topRow)
        navCard.addView(makeTitle("${curWorld.emoji} Thế giới ${curWorld.worldNo}: ${curWorld.titleVi}", palette, 17f).apply { setPadding(0, dp(8), 0, 0) })
        host.addView(navCard)

        val wLessons = LessonsDatabase.getLessonsInWorld(this, curWorld.id)
        if (useTreasureMap) {
            val mapCard = makeGlassCard(palette)
            val mapped = wLessons.take(20).mapNotNull { LessonsDatabase.getLessonById(this, it.id) }
            mapCard.addView(makeSub("Chạm từng đảo để học! (Chuyển 'Xem đủ 50 bài' để duyệt hết 10 đảo trong Thế giới này)", palette, 12.5f))
            mapCard.addView(TreasureMapView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); bind(mapped, palette.isDark) { chosen -> openLesson(chosen.id) } })
            host.addView(mapCard)
        } else {
            wLessons.forEach { ls -> host.addView(makeLessonRowCard(ls.id, ls.globalNo, ls.emoji, "Đảo ${ls.islandNo} · ${ls.title}", ls.vi, ls.sceneTheme.titleVi, p, palette)) }
        }
    }

    private fun makeLessonRowCard(id: String, no: Int, emo: String, title: String, vi: String, themeVi: String, p: UserProfile, palette: GlassThemeEngine.Palette): LinearLayout {
        val pct = ProfileManager.getLessonPct(id, p); val stars = p.lessonStars[id] ?: 0
        val card = makeGlassCard(palette); GlassTouchHelper.attachSpring(card)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(TextView(this).apply { text = emo; textSize = 30f; setPadding(0, 0, dp(10), 0) })
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        col.addView(makeTitle("#$no · $title", palette, 15f))
        col.addView(makeSub("$vi · $themeVi · $pct%${if (stars > 0) " · ${"★".repeat(stars)}${"☆".repeat(3 - stars)}" else ""}", palette, 12.5f))
        row.addView(col); card.addView(row); card.setOnClickListener { openLesson(id) }
        return card
    }

    private fun buildPracticeTab(palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        val megaCard = makeGlassCard(palette)
        megaCard.addView(makeTitle("🎪 25+ Chế độ Bài tập, Game & Phòng Lab v3.0", palette, 17f))
        fun addPair(t1: String, s1: String, a1: () -> Unit, t2: String, s2: String, a2: () -> Unit) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
            r.addView(makeTileBtn(t1, s1, palette, a1)); r.addView(makeSpacerW(8)); r.addView(makeTileBtn(t2, s2, palette, a2)); megaCard.addView(r)
        }
        addPair("⚔️ Bố Mẹ & Bé Thi", "Chia 2 màn hình 180°", { startActivity(Intent(this, SplitBattleActivity::class.java)) },
                "🎧 Tắm Tiếng Anh", "Nghe liên hoàn & hẹn ngủ", { startActivity(Intent(this, AudioBathActivity::class.java)) })
        addPair("✍️ Tập tô A–Z & 0–10", "Tô nét phát sáng cực quang", { startActivity(Intent(this, LetterTracingActivity::class.java)) },
                "🧲 Ghép vần CVC", "30 từ c+a+t → cat", { startActivity(Intent(this, CvcBlendingActivity::class.java)) })
        addPair("🤖 AI Talk Lingua", "Trò chuyện tranh cùng Robot", { startActivity(Intent(this, AiTalkActivity::class.java)) },
                "🧭 Xếp lớp 2 phút", "8 câu chọn chặng chuẩn", { startActivity(Intent(this, PlacementTestActivity::class.java)) })
        addPair("📖 25 Truyện tranh", "75 câu đọc & nghe hiểu", { showStoryPickerDialog() },
                "🅰️ Phonics A–Z", "104 tranh luyện âm đầu", { startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.PHONICS_AZ.id)) })
        addPair("🎨 Đếm & Pha màu", "Vẽ hình đếm & pha màu 3D", { startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.COUNT_COLOR.id)) },
                "🗂️ Phân loại chủ đề", "6 bộ giỏ hình vẽ", { showCategoryPackPickerDialog() })
        addPair("📦 Vị trí in/on/under", "Tranh không gian trực quan", { startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.PREPOSITION.id)) },
                "🎞️ Xếp chuỗi 3 tranh", "Kể chuyện đúng thứ tự", { startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.STORY_SEQ.id)) })
        addPair("🫧 Bubble Pop 60s", "Bấm bóng kính nghe từ", { startActivity(Intent(this, BubblePopActivity::class.java).putExtra("lesson_id", selectedExerciseLessonId)) },
                "🃏 Memory Flip", "Lật thẻ tìm cặp hình–từ", { startActivity(Intent(this, MemoryFlipActivity::class.java).putExtra("lesson_id", selectedExerciseLessonId)) })

        megaCard.addView(makeAccentBtn("🚀 Đấu trường Tổng hợp 20 câu có tranh ➜", palette) {
            startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.MEGA_MIX.id).putExtra("group", p.ageGroup))
        })
        contentContainer.addView(megaCard)

        val exCard = makeGlassCard(palette)
        exCard.addView(makeTitle("🎯 Luyện sâu theo từng bài học", palette, 16.5f))
        val allLessons = CurriculumRepository.getLessonsByGroup(p.ageGroup).ifEmpty { CurriculumRepository.getAllLessons() }
        val activeLesson = CurriculumRepository.getLesson(selectedExerciseLessonId)?.takeIf { allLessons.any { x -> x.id == it.id } } ?: allLessons.first()
        selectedExerciseLessonId = activeLesson.id

        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, allLessons.map { "Bài ${it.no}: ${it.title} – ${it.vi}" })
            setSelection(allLessons.indexOfFirst { it.id == activeLesson.id }.coerceAtLeast(0))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8); bottomMargin = dp(6) }
        }
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val chosen = allLessons.getOrNull(position) ?: return
                if (chosen.id != selectedExerciseLessonId) { selectedExerciseLessonId = chosen.id; postRenderAll() }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        exCard.addView(spinner)
        ExerciseEngine.availableModesFor(activeLesson, p.kidsUiEnabled).chunked(2).forEach { pair ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
            pair.forEachIndexed { idx, mode ->
                val best = p.exerciseStars["${activeLesson.id}:${mode.id}"] ?: 0
                r.addView(makeTileBtn("${mode.emoji} ${mode.titleVi}", if (best > 0) "${"★".repeat(best)}${"☆".repeat(3 - best)}" else mode.descVi.take(24), palette) {
                    startActivity(Intent(this, ExerciseActivity::class.java).putExtra("lesson_id", activeLesson.id).putExtra("mode", mode.id))
                })
                if (idx == 0 && pair.size == 2) r.addView(makeSpacerW(8))
            }
            exCard.addView(r)
        }
        contentContainer.addView(exCard)
    }

    private fun buildDictionary100kTab(palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        val totalWords = DictionaryDatabase.getTotalWordCount(this) + p.customCards.size
        val searchCard = makeGlassCard(palette)
        searchCard.addView(makeTitle("📖 Từ điển Anh–Việt FTS5 (${"%,d".format(totalWords)} từ)", palette, 17.5f))
        searchCard.addView(makeSub("Tra hai chiều Anh ↔ Việt (có dấu & không dấu), tự sửa lỗi gõ 1 chữ — 100% Ngoại tuyến!", palette, 12.5f))
        val etDict = EditText(this).apply {
            hint = "Tra bất kỳ từ nào trong 100.000+ từ (vd: elephant, vũ trụ)..."
            setText(dictSearchQuery); setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            setPadding(dp(12), dp(10), dp(12), dp(10)); background = GlassThemeEngine.glassCard(palette, density, 12f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        etDict.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { dictSearchQuery = s?.toString().orEmpty(); renderDictResults(palette) }
        })
        searchCard.addView(etDict)

        val filterRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        filterRow.addView(makeSmallBtn(if (dictKidsTierOnly) "🎨 Chỉ từ có tranh" else "🌍 Toàn bộ 100K+", palette) { dictKidsTierOnly = !dictKidsTierOnly; postRenderAll() })
        filterRow.addView(makeSpacerW(6))
        filterRow.addView(makeSmallBtn(if (dictSavedOnly) "★ Đã lưu (${p.savedDictWords.size})" else "☆ Đã lưu (${p.savedDictWords.size})", palette) { dictSavedOnly = !dictSavedOnly; postRenderAll() })
        searchCard.addView(filterRow)
        contentContainer.addView(searchCard)
        contentContainer.addView(LinearLayout(this).apply { id = R.id.dynamic_dict_list; orientation = LinearLayout.VERTICAL })
        renderDictResults(palette)
    }

    private fun renderDictResults(palette: GlassThemeEngine.Palette) {
        val host = contentContainer.findViewById<LinearLayout>(R.id.dynamic_dict_list) ?: return
        host.removeAllViews()
        val p = ProfileManager.getActiveProfile()
        var results = DictionaryDatabase.search(this, dictSearchQuery, dictTopicFilter, dictKidsTierOnly, limit = 40)
        if (dictSavedOnly) results = results.filter { p.savedDictWords.contains(it.en) }
        if (results.isEmpty()) { host.addView(makeGlassCard(palette).apply { addView(makeSub("Không tìm thấy từ này. Thử từ khóa khác nhé!", palette)) }); return }
        for (entry in results) {
            val card = makeGlassCard(palette); GlassTouchHelper.attachSpring(card)
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(56), dp(56)); bind(entry.visualType, entry.visualSpec, entry.emoji, palette.isDark) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) } }
            col.addView(makeTitle("${entry.en}  ${entry.ipa}", palette, 15.5f))
            col.addView(makeSub("${entry.vi} · ${entry.topic}", palette, 13f))
            row.addView(col)
            row.addView(TextView(this).apply { text = "🔊"; textSize = 22f; setPadding(dp(10), dp(6), dp(6), dp(6)); setOnClickListener { speech.speakEnglish(entry.en) } })
            card.addView(row); card.setOnClickListener { showDictDetailDialog(entry, palette) }; host.addView(card)
        }
    }

    private fun showDictDetailDialog(entry: DictEntry, palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile(); p.lookedUpWords.add(entry.en); ProfileManager.checkBadges(p); ProfileManager.save()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(20), dp(16), dp(20), dp(12)) }
        box.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(120), dp(120)); bind(entry.visualType, entry.visualSpec, entry.emoji, palette.isDark) })
        box.addView(TextView(this).apply { text = "${entry.en}  ${entry.ipa}"; textSize = 22f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(2)) })
        box.addView(TextView(this).apply { text = entry.vi; textSize = 18f; gravity = Gravity.CENTER })
        if (entry.exampleEn.isNotBlank()) box.addView(TextView(this).apply { text = "\nVí dụ:\n${entry.exampleEn}\n${entry.exampleVi}"; textSize = 14f; gravity = Gravity.CENTER })
        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0) }
        btnRow.addView(Button(this).apply { text = "🔊 Nghe"; setOnClickListener { speech.speakEnglish(entry.en) } })
        btnRow.addView(Button(this).apply { text = "🐢 Chậm"; setOnClickListener { speech.speakSlowTurtle(entry.en) } })
        box.addView(btnRow)
        val saved = p.savedDictWords.contains(entry.en)
        val dlg = AlertDialog.Builder(this).setView(box)
            .setPositiveButton(if (saved) "Bỏ lưu" else "★ Lưu & Thêm SRS") { _, _ ->
                if (saved) p.savedDictWords.remove(entry.en)
                else { p.savedDictWords.add(entry.en); ProfileManager.enrollWordToSrs(VocabItem(entry.en, entry.ipa, entry.vi, entry.emoji, visualType = entry.visualType, visualSpec = entry.visualSpec), entry.exampleEn) }
                ProfileManager.save(); postRenderAll()
            }.setNegativeButton("Đóng", null)
        if (entry.lessonId.isNotBlank()) dlg.setNeutralButton("Mở bài học") { _, _ -> openLesson(entry.lessonId) }
        dlg.show()
    }

    private fun showProfileSwitcherDialog() {
        val list = ProfileManager.getProfiles(); val activeId = ProfileManager.getActiveProfile().id
        val labels = list.map { p -> "${if (p.id == activeId) "✓ " else ""}${p.avatarEmoji} ${p.name} (Lv.${p.level} · ⭐${p.starsBank})" }.toTypedArray()
        AlertDialog.Builder(this).setTitle("👨‍👩‍👧‍👦 Chọn hồ sơ học viên")
            .setItems(labels) { _, which ->
                val chosen = list[which]
                if (ProfileManager.getActiveProfile().kidsUiEnabled && !chosen.kidsUiEnabled) {
                    ParentGateDialog.requireGate(this, "Hồ sơ Giao tiếp") { ProfileManager.switchProfile(chosen.id); syncProfileDefaults(); postRenderAll() }
                } else { ProfileManager.switchProfile(chosen.id); syncProfileDefaults(); postRenderAll() }
            }
            .setPositiveButton("➕ Tạo hồ sơ mới") { _, _ -> ParentGateDialog.requireGate(this, "Tạo hồ sơ") { showCreateProfileDialog() } }
            .setNegativeButton("Đóng", null).show()
    }

    private fun showCreateProfileDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(12), dp(20), dp(8)) }
        val etName = EditText(this).apply { hint = "Tên của bé (vd: Bé Bông, Bé Bo)" }
        val spAge = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("Mầm non 3–6 tuổi (Giao diện Bé)", "Tiểu học 7–10 tuổi (Giao diện Bé)", "Mở rộng 11+ & Phụ huynh"))
        }
        box.addView(etName); box.addView(spAge)
        AlertDialog.Builder(this).setTitle("Tạo hồ sơ học viên mới").setView(box)
            .setPositiveButton("Tạo & Kiểm tra xếp lớp") { _, _ ->
                val (group, emo) = when (spAge.selectedItemPosition) { 0 -> "4-6" to "🐣"; 1 -> "7-10" to "🚀"; else -> "basic" to "🌟" }
                ProfileManager.createProfile(etName.text.toString().trim().ifBlank { "Bé Học Giỏi" }, group, emo)
                syncProfileDefaults()
                startActivity(Intent(this, PlacementTestActivity::class.java))
            }
            .setNegativeButton("Hủy", null).show()
    }

    private fun showStoryPickerDialog() {
        val stories = ExerciseBankRepository.getAllStories()
        AlertDialog.Builder(this).setTitle("📖 Chọn 1 trong ${stories.size} Truyện tranh mini")
            .setItems(stories.mapIndexed { idx, s -> "${idx + 1}. 📖 ${s.title} (${s.vi})" }.toTypedArray()) { _, which ->
                startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.STORY_COMP.id).putExtra("story_id", stories[which].id))
            }.setNegativeButton("Đóng", null).show()
    }

    private fun showCategoryPackPickerDialog() {
        val packs = ExerciseBankRepository.getAllCategoryPacks()
        AlertDialog.Builder(this).setTitle("🗂️ Chọn bộ Phân loại hình ảnh")
            .setItems(packs.map { "${it.leftTitle}  ⇄  ${it.rightTitle}" }.toTypedArray()) { _, which ->
                startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.CATEGORY_SORT.id).putExtra("pack_id", packs[which].id))
            }.setNegativeButton("Đóng", null).show()
    }

    private fun showEyeBreakDialog() {
        speech.speakKidPromptVi("Bé ơi, mình đã học 15 phút rồi. Hãy nghỉ mắt nhìn ra xa một chút nhé!")
        AlertDialog.Builder(this).setTitle("😴 Robot Lingua nhắc nghỉ mắt!")
            .setMessage("Bé đã học liên tục ${ProfileManager.eyeBreakMinutes} phút rồi. Hãy đứng dậy vươn vai và nhìn ra xa 1–2 phút nhé!")
            .setPositiveButton("Con nghỉ chút rồi học tiếp!", null).show()
    }

    private fun openLesson(lessonId: String) = startActivity(Intent(this, LessonActivity::class.java).putExtra("lesson_id", lessonId))

    private fun makeGlassCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 20f); setPadding(dp(16), dp(14), dp(16), dp(14))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float = 17f) = TextView(this).apply { text = t; textSize = sp; setTypeface(null, Typeface.BOLD); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float = 13.5f) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary); setPadding(0, dp(3), 0, 0) }
    private fun makeAccentBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        background = GlassThemeEngine.accentButton(p, density, 14f); setPadding(dp(14), dp(12), dp(14), dp(12))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
    private fun makeSmallBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(p.textPrimary)
        background = GlassThemeEngine.glassCard(p, density, 12f); setPadding(dp(10), dp(9), dp(10), dp(9))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
    private fun makeTileBtn(title: String, sub: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 16f); setPadding(dp(12), dp(10), dp(12), dp(10))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        addView(makeTitle(title, p, 14f)); addView(makeSub(sub, p, 12f))
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
    private fun makeSpacerW(dpVal: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(dpVal), 1) }
}
