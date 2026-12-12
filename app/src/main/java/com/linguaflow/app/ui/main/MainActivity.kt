package com.linguaflow.app.ui.main

import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.linguaflow.app.ui.common.StorybookDialog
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
import com.linguaflow.app.ui.visual.KidsUiIconView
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
    private lateinit var starsPillBox: LinearLayout
    private lateinit var ivStarBadge: KidsUiIconView
    private lateinit var tvStarsPill: TextView
    private lateinit var btnSettings: KidsUiIconView

    private val tabContainers = mutableListOf<LinearLayout>()
    private val tabIcons = mutableListOf<KidsUiIconView>()
    private val tabLabels = mutableListOf<TextView>()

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
                postRenderAll(); return
            }
            if (p.kidsUiEnabled && ProfileManager.eyeBreakMinutes > 0 && sessionMinutes >= ProfileManager.eyeBreakMinutes) {
                sessionMinutes = 0; showEyeBreakDialog()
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
        rootLayout = findViewById(R.id.main_root)
        topBar = findViewById(R.id.top_bar)
        contentContainer = findViewById(R.id.tab_content_container)
        bottomNav = findViewById(R.id.bottom_nav)
        btnProfilePill = findViewById(R.id.btn_profile_pill)
        starsPillBox = findViewById(R.id.stars_pill_box)
        ivStarBadge = findViewById(R.id.iv_star_badge)
        tvStarsPill = findViewById(R.id.tv_stars_pill)
        btnSettings = findViewById(R.id.btn_settings)

        tabContainers.addAll(listOf(findViewById(R.id.tab_today), findViewById(R.id.tab_lessons), findViewById(R.id.tab_practice), findViewById(R.id.tab_dict)))
        tabIcons.addAll(listOf(findViewById(R.id.tab_today_icon), findViewById(R.id.tab_lessons_icon), findViewById(R.id.tab_practice_icon), findViewById(R.id.tab_dict_icon)))
        tabLabels.addAll(listOf(findViewById(R.id.tab_today_label), findViewById(R.id.tab_lessons_label), findViewById(R.id.tab_practice_label), findViewById(R.id.tab_dict_label)))

        tabContainers.forEachIndexed { idx, box ->
            GlassTouchHelper.attachSpring(box)
            box.setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); currentTab = idx; postRenderAll() }
        }

        btnProfilePill.setOnClickListener { showProfileSwitcherDialog() }
        GlassTouchHelper.attachSpring(starsPillBox)
        starsPillBox.setOnClickListener { startActivity(Intent(this, StickerWardrobeActivity::class.java)) }
        GlassTouchHelper.attachSpring(btnSettings)
        btnSettings.setOnClickListener { ParentGateDialog.requireGate(this, "Cài đặt") { startActivity(Intent(this, SettingsActivity::class.java)) } }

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
        topBar.background = GlassThemeEngine.glassCard(palette, density, 20f)
        bottomNav.setBackgroundColor(palette.navBarBg)

        btnProfilePill.text = "${p.avatarEmoji} ${p.name} ▾"
        btnProfilePill.setTextColor(palette.textPrimary)

        starsPillBox.background = GlassThemeEngine.candyCard(2, palette, density, 16f)
        ivStarBadge.setIcon("star", Color.parseColor("#F59E0B"), Color.WHITE, showBadge = true)
        tvStarsPill.text = "${p.starsBank}"
        tvStarsPill.setTextColor(GlassThemeEngine.candyPalette(2, palette.isDark).titleInk)

        btnSettings.setIcon("settings", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)

        val navIconNames = listOf("home", "map", "play", "dict")
        val navColors = listOf("#3B82F6", "#10B981", "#F59E0B", "#8B5CF6")
        val navTexts = if (p.kidsUiEnabled) listOf("Bé học", "1000 Bài", "Trò chơi", "Từ điển")
        else listOf("Hôm nay", "Thế giới", "Luyện tập", "100K Từ")

        tabContainers.forEachIndexed { idx, box ->
            val sel = idx == currentTab
            val badgeCol = Color.parseColor(navColors[idx])
            box.background = if (sel) GlassThemeEngine.accentButton(palette, density, 16f) else null
            tabIcons[idx].setIcon(
                navIconNames[idx],
                badgeBg = if (sel) Color.argb(60, 255, 255, 255) else badgeCol,
                fgColor = Color.WHITE,
                showBadge = true
            )
            tabLabels[idx].text = navTexts[idx]
            tabLabels[idx].setTextColor(if (sel) Color.WHITE else palette.textSecondary)
        }

        contentContainer.removeAllViews()

        if (ProfileManager.isBedtimeLockedNow() || ProfileManager.isDailyScreenCapReached(p)) {
            renderSleepLockScreen(palette, ProfileManager.isBedtimeLockedNow()); return
        }

        val app = application as? LinguaFlowApp
        if (app != null && !app.databasesUnpacked) {
            val setupCard = makeGlassCard(palette)
            setupCard.addView(makeTitle("Đang chuẩn bị 1.000 bài học & 100.000+ từ điển...", palette, 15f))
            setupCard.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                isIndeterminate = true; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)).apply { topMargin = dp(8) }
            })
            contentContainer.addView(setupCard)
        }

        when (currentTab) {
            0 -> buildTodayTab(palette)
            1 -> buildWorldsAnd1000LessonsTab(palette)
            2 -> buildPracticePlaylandTab(palette)
            3 -> buildDictionary100kTab(palette)
        }
    }

    private fun renderSleepLockScreen(palette: GlassThemeEngine.Palette, isBedtime: Boolean) {
        val p = ProfileManager.getActiveProfile()
        val card = makeGlassCard(palette).apply { gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(20), dp(26), dp(20), dp(26)) }
        card.addView(RobotMascotView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(120), dp(130)); setAccessory(p.equippedAccessory) })
        val title = if (isBedtime) "Robot Lingua đã đi ngủ rồi!" else "Hôm nay bé đã học đủ ${ProfileManager.dailyScreenCapMinutes} phút!"
        val desc = if (isBedtime) "Đến giờ ngủ ngon (${ProfileManager.bedtimeStartHour}:00 – ${ProfileManager.bedtimeEndHour}:30). Bé vẫn có thể nghe 'Tắm Tiếng Anh' ru ngủ không cần nhìn màn hình!"
        else "Đôi mắt bé cần nghỉ ngơi! Hẹn gặp lại bé vào ngày mai để nhận thêm sao vàng nhé!"
        card.addView(makeTitle(title, palette, 20f).apply { gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(6)) })
        card.addView(makeSub(desc, palette, 14.5f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(16)) })
        card.addView(makeAccentBtn("Nghe 'Tắm Tiếng Anh' (dịu mắt)", palette) { startActivity(Intent(this, AudioBathActivity::class.java)) })
        card.addView(makeSmallBtn("Phụ huynh mở khóa thêm hôm nay", palette) {
            ParentGateDialog.requireGate(this, "Mở khóa thời gian học") {
                ProfileManager.grantParentOverrideToday()
                Toast.makeText(this, "Đã mở khóa thêm cho bé hôm nay!", Toast.LENGTH_SHORT).show()
                postRenderAll()
            }
        }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } })
        contentContainer.addView(card)
    }

    // =========================================================================
    // TAB 0: BRIGHT KIDS STORYBOOK HOME
    // =========================================================================
    private fun buildTodayTab(palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        val nextLesson = LessonsDatabase.getFirstUncompletedLesson(this, selectedStage, p.completedLessons) ?: ProfileManager.nextRecommendedLesson(p)
        val dueSrsCount = SrsSm2Engine.getDueCards(p.srsDeck.values).size

        // 1. Sunny Robot Greeting Hero Card
        val heroCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.candyCard(0, palette, density, 22f)
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        val heroRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val mascot = RobotMascotView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(86), dp(94)); setAccessory(p.equippedAccessory) }
        val cheers = listOf("You can do it!" to "Bé làm được mà!", "Let's learn together!" to "Cùng học thật vui nào!", "Great job!" to "Hôm nay bé thật giỏi!")
        val greetCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) } }
        val heroCandy = GlassThemeEngine.candyPalette(0, palette.isDark)
        val tvGreetEn = TextView(this).apply { text = "Chào ${p.name}!"; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(heroCandy.titleInk) }
        val tvGreetSub = TextView(this).apply {
            text = "Level ${p.level} · Chuỗi ${ProfileManager.getStreak(p)} ngày · Chạm vào Robot Lingua nhé!"
            textSize = 13f; setTextColor(heroCandy.subInk); setPadding(0, dp(3), 0, 0)
        }
        val xpBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 500; progress = p.xp.coerceIn(0, 500); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(9)).apply { topMargin = dp(8) } }
        greetCol.addView(tvGreetEn); greetCol.addView(tvGreetSub); greetCol.addView(xpBar)
        heroRow.addView(mascot); heroRow.addView(greetCol); heroCard.addView(heroRow)
        mascot.setOnClickListener { mascot.bounceCheer(); val (en, vi) = cheers.random(); tvGreetSub.text = "“$en” — $vi"; GlassSoundSynth.play(GlassSoundSynth.Kind.POP); speech.speakEnglish(en) }

        // 2. Daily Quest 3-Step Card
        val questCard = makeGlassCard(palette)
        questCard.addView(makeTitle("Nhiệm vụ 5 phút hôm nay (${p.dailyQuestDone.count { it }}/3)", palette, 16f))
        val qRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } }
        listOf("1. Học bài" to p.dailyQuestDone[0], "2. Ôn thẻ" to p.dailyQuestDone[1], "3. Trò chơi" to p.dailyQuestDone[2]).forEachIndexed { idx, (lbl, ok) ->
            qRow.addView(TextView(this).apply {
                text = if (ok) "$lbl\nXong ✓" else "$lbl\nBắt đầu"; textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (ok) Color.WHITE else GlassThemeEngine.candyPalette(idx, palette.isDark).titleInk)
                background = if (ok) GlassThemeEngine.greenButton(density, 14f) else GlassThemeEngine.candyCard(idx, palette, density, 14f)
                setPadding(dp(6), dp(10), dp(6), dp(12))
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
            text = if (p.dailyChestClaimed) "Đã mở\n+10 ⭐" else if (chestReady) "Mở Rương\n+10 ⭐" else "Rương\nQuà"; textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(if (chestReady) Color.WHITE else GlassThemeEngine.candyPalette(2, palette.isDark).titleInk)
            background = if (chestReady) GlassThemeEngine.warmButton(density, 14f) else GlassThemeEngine.candyCard(2, palette, density, 14f)
            setPadding(dp(8), dp(10), dp(8), dp(12)); GlassTouchHelper.attachSpring(this)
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

        // 3. Featured Next Lesson Card with Storybook Art Preview!
        val contCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.candyCard(1, palette, density, 22f)
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        val mintCandy = GlassThemeEngine.candyPalette(1, palette.isDark)
        val cRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val firstVocab = nextLesson.vocab.firstOrNull()
        if (firstVocab != null) {
            cRow.addView(SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(74), dp(74)).apply { marginEnd = dp(12) }
                bind(firstVocab, palette.isDark)
            })
        }
        val cCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        cCol.addView(TextView(this).apply { text = "BÀI HỌC TIẾP THEO"; textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(mintCandy.subInk) })
        cCol.addView(TextView(this).apply { text = "Bài ${nextLesson.no}: ${nextLesson.title} – ${nextLesson.vi}"; textSize = 18.5f; setTypeface(null, Typeface.BOLD); setTextColor(mintCandy.titleInk) })
        cCol.addView(TextView(this).apply { text = nextLesson.subtitle; textSize = 13f; setTextColor(mintCandy.subInk) })
        cRow.addView(cCol); contCard.addView(cRow)
        contCard.addView(TextView(this).apply {
            text = "Vào học ngay thôi! ➜"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 16f); setPadding(dp(14), dp(13), dp(14), dp(15))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
            GlassTouchHelper.attachSpring(this); setOnClickListener { openLesson(nextLesson.id) }
        })
        contentContainer.addView(contCard)

        // 4. Colorful Quick-Play Kids Grid (Custom Vector Icons — ZERO dark emojis!)
        val hubTitle = makeTitle("Góc vui học yêu thích của bé", palette, 17f).apply { setPadding(dp(4), dp(4), dp(4), dp(8)) }
        contentContainer.addView(hubTitle)

        fun addCandyRow(
            ic1: String, c1: Int, t1: String, s1: String, a1: () -> Unit,
            ic2: String, c2: Int, t2: String, s2: String, a2: () -> Unit
        ) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) } }
            r.addView(makeCandyTileBtn(ic1, c1, t1, s1, palette, a1))
            r.addView(makeSpacerW(10))
            r.addView(makeCandyTileBtn(ic2, c2, t2, s2, palette, a2))
            contentContainer.addView(r)
        }

        addCandyRow(
            "trace", 2, "Tập tô A–Z", "Vẽ chữ phát sáng", { startActivity(Intent(this, LetterTracingActivity::class.java)) },
            "bubble", 5, "Bubble Pop", "Bấm bóng nghe từ", { startActivity(Intent(this, BubblePopActivity::class.java).putExtra("lesson_id", nextLesson.id)) }
        )
        addCandyRow(
            "battle", 6, "Bố Mẹ & Bé Thi", "Chia 2 màn hình", { startActivity(Intent(this, SplitBattleActivity::class.java)) },
            "headphones", 4, "Tắm Tiếng Anh", "Nghe ru ngủ dịu mắt", { startActivity(Intent(this, AudioBathActivity::class.java)) }
        )
        addCandyRow(
            "ai_robot", 0, "AI Talk Lingua", "Nói chuyện cùng Robot", { startActivity(Intent(this, AiTalkActivity::class.java)) },
            "pet", 3, "Thú cưng & Đồ", ProfileManager.petEvolutionStage(p.petXp), { startActivity(Intent(this, StickerWardrobeActivity::class.java)) }
        )
        addCandyRow(
            "flashcard", 7, "Flashcard 3D", if (dueSrsCount > 0) "$dueSrsCount từ đến hạn" else "Ôn nhớ lâu SRS", { startActivity(Intent(this, FlashcardSrsActivity::class.java)) },
            "placement", 1, "Xếp lớp 2 phút", "Chọn đúng Thế giới", { startActivity(Intent(this, PlacementTestActivity::class.java)) }
        )

        // 5. Parent Corner Card
        val parentCard = makeGlassCard(palette)
        parentCard.addView(makeTitle("Góc Phụ huynh", palette, 15.5f))
        parentCard.addView(makeSub("Xem biểu đồ 4 kỹ năng, hẹn giờ ngủ và tạo bộ bài tập từ vựng trên trường cho con trong 5 giây.", palette, 13f))
        parentCard.addView(makeAccentBtn("Mở Góc Phụ huynh", palette) {
            ParentGateDialog.requireGate(this, "Góc Phụ huynh") { startActivity(Intent(this, ParentToolsActivity::class.java)) }
        })
        contentContainer.addView(parentCard)
    }

    // =========================================================================
    // TAB 1: 20 ADVENTURE WORLDS & 1,000 LESSONS
    // =========================================================================
    private fun buildWorldsAnd1000LessonsTab(palette: GlassThemeEngine.Palette) {
        val headerCard = makeGlassCard(palette)
        val total = LessonsDatabase.getTotalLessonCount(this)
        headerCard.addView(makeTitle("20 Thế giới Phiêu lưu · $total Bài học", palette, 18f))

        val stageRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } }
        listOf("3-5" to "3–5 tuổi\nPre-A1", "5-7" to "5–7 tuổi\nStarters", "7-10" to "7–10 tuổi\nMovers", "10-12" to "10–12+\nFlyers").forEach { (st, lbl) ->
            val sel = selectedStage == st
            stageRow.addView(TextView(this).apply {
                text = lbl; textSize = 11.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density); setPadding(dp(4), dp(8), dp(4), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(5) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { selectedStage = st; selectedWorldId = null; postRenderAll() }
            })
        }
        headerCard.addView(stageRow)

        val etSearch = EditText(this).apply {
            hint = "Tìm trong 1.000 bài học (vd: hello, animals, space...)"
            setText(lessonSearchQuery); setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            setPadding(dp(14), dp(10), dp(14), dp(10)); background = GlassThemeEngine.glassCard(palette, density, 14f)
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
            host.addView(RecyclerView(this).apply {
                layoutManager = LinearLayoutManager(this@MainActivity)
                isNestedScrollingEnabled = false
                adapter = LessonRecyclerAdapter(this@MainActivity, hits, p, palette) { openLesson(it) }
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            })
            return
        }
        val worlds = LessonsDatabase.getWorldsForStage(this, selectedStage)
        val curWorld = worlds.firstOrNull { it.id == selectedWorldId }
        if (curWorld == null) {
            worlds.chunked(2).forEachIndexed { rIdx, pair ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) } }
                pair.forEachIndexed { idx, w ->
                    val cIdx = rIdx * 2 + idx
                    val candy = GlassThemeEngine.candyPalette(cIdx, palette.isDark)
                    val wLessons = LessonsDatabase.getLessonsInWorld(this, w.id)
                    val doneCount = wLessons.count { p.completedLessons.contains(it.id) }
                    val wCard = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.candyCard(cIdx, palette, density, 20f)
                        setPadding(dp(14), dp(14), dp(14), dp(16))
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx == 0 && pair.size == 2) marginEnd = dp(10) }
                        GlassTouchHelper.attachSpring(this)
                        setOnClickListener { selectedWorldId = w.id; postRenderAll() }
                    }
                    wCard.addView(TextView(this).apply { text = w.emoji; textSize = 36f })
                    wCard.addView(TextView(this).apply { text = "Thế giới ${w.worldNo}: ${w.titleVi}"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(candy.titleInk); setPadding(0, dp(4), 0, 0) })
                    wCard.addView(TextView(this).apply { text = "$doneCount / ${wLessons.size} bài hoàn thành"; textSize = 12.5f; setTextColor(candy.subInk); setPadding(0, dp(2), 0, 0) })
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
        topRow.addView(makeSmallBtn(if (useTreasureMap) "Xem đủ 50 bài" else "Đảo Kho Báu", palette) { useTreasureMap = !useTreasureMap; postRenderAll() })
        navCard.addView(topRow)
        navCard.addView(makeTitle("${curWorld.emoji} Thế giới ${curWorld.worldNo}: ${curWorld.titleVi}", palette, 17.5f).apply { setPadding(0, dp(8), 0, 0) })
        host.addView(navCard)

        val wLessons = LessonsDatabase.getLessonsInWorld(this, curWorld.id)
        if (useTreasureMap) {
            val mapCard = makeGlassCard(palette)
            val mapped = wLessons.take(20).mapNotNull { LessonsDatabase.getLessonById(this, it.id) }
            mapCard.addView(makeSub("Chạm từng hòn đảo để bắt đầu học!", palette, 13f))
            mapCard.addView(TreasureMapView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); bind(mapped, palette.isDark) { chosen -> openLesson(chosen.id) } })
            host.addView(mapCard)
        } else {
            host.addView(RecyclerView(this).apply {
                layoutManager = LinearLayoutManager(this@MainActivity)
                isNestedScrollingEnabled = false
                adapter = LessonRecyclerAdapter(this@MainActivity, wLessons, p, palette) { openLesson(it) }
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            })
        }
    }

    private fun makeLessonRowCard(id: String, no: Int, colorIdx: Int, title: String, vi: String, themeVi: String, p: UserProfile, palette: GlassThemeEngine.Palette): LinearLayout {
        val pct = ProfileManager.getLessonPct(id, p); val stars = p.lessonStars[id] ?: 0
        val candy = GlassThemeEngine.candyPalette(colorIdx, palette.isDark)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.candyCard(colorIdx, palette, density, 18f); setPadding(dp(14), dp(12), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(9) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { openLesson(id) }
        }
        card.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(12) }
            setIcon(if (pct == 100) "star" else "book", candy.badgeBg, Color.WHITE, showBadge = true)
        })
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        col.addView(TextView(this).apply { text = "#$no · $title"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(candy.titleInk) })
        col.addView(TextView(this).apply { text = "$vi · $themeVi · $pct%${if (stars > 0) " · ${"★".repeat(stars)}" else ""}"; textSize = 12.5f; setTextColor(candy.subInk) })
        card.addView(col)
        return card
    }

    // =========================================================================
    // TAB 2: COLORFUL KIDS PLAYLAND (3 CLEAN SHELVES — FIXES SCREENSHOT 3!)
    // =========================================================================
    private fun buildPracticePlaylandTab(palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()

        fun addShelfHeader(title: String, sub: String) {
            contentContainer.addView(makeTitle(title, palette, 17.5f).apply { setPadding(dp(4), dp(6), dp(4), 0) })
            contentContainer.addView(makeSub(sub, palette, 13f).apply { setPadding(dp(4), dp(2), dp(4), dp(10)) })
        }

        fun addPair(
            ic1: String, c1: Int, t1: String, s1: String, a1: () -> Unit,
            ic2: String, c2: Int, t2: String, s2: String, a2: () -> Unit
        ) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) } }
            r.addView(makeCandyTileBtn(ic1, c1, t1, s1, palette, a1))
            r.addView(makeSpacerW(10))
            r.addView(makeCandyTileBtn(ic2, c2, t2, s2, palette, a2))
            contentContainer.addView(r)
        }

        // SHELF 1: Top 4 Featured Fun Games
        addShelfHeader("Chơi ngay cực vui", "Chạm 1 trò chơi màu sắc bé thích nhất!")
        addPair("bubble", 5, "Bubble Pop", "Bấm bóng 60 giây", { startActivity(Intent(this, BubblePopActivity::class.java).putExtra("lesson_id", selectedExerciseLessonId)) },
                "memory", 4, "Memory Flip", "Lật thẻ tìm cặp", { startActivity(Intent(this, MemoryFlipActivity::class.java).putExtra("lesson_id", selectedExerciseLessonId)) })
        addPair("battle", 6, "Bố Mẹ & Bé Thi", "Chia 2 màn hình", { startActivity(Intent(this, SplitBattleActivity::class.java)) },
                "trace", 2, "Tập tô A–Z", "Tô nét phát sáng", { startActivity(Intent(this, LetterTracingActivity::class.java)) })

        // Featured Arena Banner
        contentContainer.addView(TextView(this).apply {
            text = "Vào Đấu trường 20 câu có tranh vẽ! ➜"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.pinkButton(density, 18f); setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { startActivity(Intent(this@MainActivity, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.MEGA_MIX.id).putExtra("group", p.ageGroup)) }
        })

        // SHELF 2: Interactive Picture & Phonics Labs
        addShelfHeader("Phòng Lab Tranh & Âm thanh", "Vừa nhìn tranh vừa luyện phát âm chuẩn")
        addPair("story", 3, "25 Truyện tranh", "75 câu đọc–nghe", { showStoryPickerDialog() },
                "phonics", 0, "Phonics A–Z", "104 tranh âm đầu", { startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.PHONICS_AZ.id)) })
        addPair("cvc", 1, "Ghép vần CVC", "30 từ c+a+t → cat", { startActivity(Intent(this, CvcBlendingActivity::class.java)) },
                "count_color", 2, "Đếm & Pha màu", "Đếm hình & màu 3D", { startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.COUNT_COLOR.id)) })
        addPair("sort", 5, "Phân loại giỏ", "6 chủ đề hình vẽ", { showCategoryPackPickerDialog() },
                "preposition", 6, "Vị trí in/on/under", "Tranh không gian", { startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.PREPOSITION.id)) })
        addPair("sequence", 7, "Xếp 3 tranh", "Kể chuyện đúng tự", { startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.STORY_SEQ.id)) },
                "ai_robot", 0, "AI Talk Lingua", "Nói chuyện Robot", { startActivity(Intent(this, AiTalkActivity::class.java)) })
        addPair("headphones", 4, "Tắm Tiếng Anh", "Nghe thụ động ngủ", { startActivity(Intent(this, AudioBathActivity::class.java)) },
                "placement", 1, "Xếp lớp 2 phút", "Chọn Thế giới học", { startActivity(Intent(this, PlacementTestActivity::class.java)) })

        // SHELF 3: Practice by Specific Lesson
        val exCard = makeGlassCard(palette)
        exCard.addView(makeTitle("Luyện theo từng bài học", palette, 16.5f))
        val allLessons = CurriculumRepository.getLessonsByGroup(p.ageGroup).ifEmpty { CurriculumRepository.getAllLessons() }
        val activeLesson = CurriculumRepository.getLesson(selectedExerciseLessonId)?.takeIf { allLessons.any { x -> x.id == it.id } } ?: allLessons.first()
        selectedExerciseLessonId = activeLesson.id

        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, allLessons.map { "Bài ${it.no}: ${it.title} – ${it.vi}" })
            setSelection(allLessons.indexOfFirst { it.id == activeLesson.id }.coerceAtLeast(0))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8); bottomMargin = dp(8) }
        }
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val chosen = allLessons.getOrNull(position) ?: return
                if (chosen.id != selectedExerciseLessonId) { selectedExerciseLessonId = chosen.id; postRenderAll() }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        exCard.addView(spinner)

        var modeColorIdx = 0
        ExerciseEngine.availableModesFor(activeLesson, p.kidsUiEnabled).chunked(2).forEach { pair ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
            pair.forEachIndexed { idx, mode ->
                val best = p.exerciseStars["${activeLesson.id}:${mode.id}"] ?: 0
                val ic = when (mode) {
                    ExerciseEngine.Mode.LISTEN -> "headphones"
                    ExerciseEngine.Mode.SPEAK -> "mic"
                    ExerciseEngine.Mode.SPELL -> "spell"
                    ExerciseEngine.Mode.SENTENCE_BUILD -> "sequence"
                    ExerciseEngine.Mode.MATCH -> "memory"
                    else -> "star"
                }
                r.addView(makeCandyTileBtn(ic, modeColorIdx++, mode.titleVi, if (best > 0) "${"★".repeat(best)}${"☆".repeat(3 - best)}" else mode.descVi.take(22), palette) {
                    startActivity(Intent(this, ExerciseActivity::class.java).putExtra("lesson_id", activeLesson.id).putExtra("mode", mode.id))
                })
                if (idx == 0 && pair.size == 2) r.addView(makeSpacerW(8))
            }
            exCard.addView(r)
        }
        contentContainer.addView(exCard)
    }

    // =========================================================================
    // TAB 3: 100,000+ SQLITE FTS5 DICTIONARY
    // =========================================================================
    private fun buildDictionary100kTab(palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        val totalWords = DictionaryDatabase.getTotalWordCount(this) + p.customCards.size
        val searchCard = makeGlassCard(palette)
        searchCard.addView(makeTitle("Từ điển Anh–Việt (${"%,d".format(totalWords)} từ)", palette, 18f))
        searchCard.addView(makeSub("Tra hai chiều Anh ↔ Việt (có dấu & không dấu) — 100% Ngoại tuyến!", palette, 13f))
        val etDict = EditText(this).apply {
            hint = "Nhập từ tiếng Anh hoặc tiếng Việt (vd: rabbit, cầu vồng)..."
            setText(dictSearchQuery); setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            setPadding(dp(14), dp(11), dp(14), dp(11)); background = GlassThemeEngine.glassCard(palette, density, 14f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        etDict.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { dictSearchQuery = s?.toString().orEmpty(); renderDictResults(palette) }
        })
        searchCard.addView(etDict)

        val filterRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        filterRow.addView(makeSmallBtn(if (dictKidsTierOnly) "Chỉ từ có tranh" else "Toàn bộ 100K+", palette) { dictKidsTierOnly = !dictKidsTierOnly; postRenderAll() })
        filterRow.addView(makeSpacerW(8))
        filterRow.addView(makeSmallBtn(if (dictSavedOnly) "Đang xem: Đã lưu (${p.savedDictWords.size})" else "Từ đã lưu (${p.savedDictWords.size})", palette) { dictSavedOnly = !dictSavedOnly; postRenderAll() })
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
        host.addView(RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            isNestedScrollingEnabled = false
            adapter = DictRecyclerAdapter(this@MainActivity, results, palette,
                onSpeak = { speech.speakEnglish(it) },
                onClickEntry = { showDictDetailDialog(it, palette) }
            )
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        })
    }

    private fun showDictDetailDialog(entry: DictEntry, palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile(); p.lookedUpWords.add(entry.en); ProfileManager.checkBadges(p); ProfileManager.save()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(4), dp(6), dp(4), dp(4)) }
        box.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(136), dp(136)); bind(entry.visualType, entry.visualSpec, entry.emoji, palette.isDark) })
        box.addView(TextView(this).apply { text = "${entry.en}  ${entry.ipa}"; textSize = 21f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(2)) })
        box.addView(TextView(this).apply { text = entry.vi; textSize = 17f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER })
        if (entry.exampleEn.isNotBlank()) box.addView(TextView(this).apply { text = "\n“${entry.exampleEn}”\n${entry.exampleVi}"; textSize = 13.5f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER })
        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0) }
        btnRow.addView(KidsUiIconView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply { marginEnd = dp(14) }; setIcon("speaker", Color.parseColor("#2563EB"), Color.WHITE, true); GlassTouchHelper.attachSpring(this); setOnClickListener { speech.speakEnglish(entry.en) } })
        btnRow.addView(KidsUiIconView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)); setIcon("turtle", Color.parseColor("#16A34A"), Color.WHITE, true); GlassTouchHelper.attachSpring(this); setOnClickListener { speech.speakSlowTurtle(entry.en) } })
        box.addView(btnRow)
        val saved = p.savedDictWords.contains(entry.en)
        StorybookDialog.showCustom(
            context = this, title = entry.topic.ifBlank { "Từ điển 2.5D" }, iconName = "dict", badgeColorHex = "#8B5CF6",
            bodyView = box,
            primaryLabel = if (saved) "Bỏ lưu" else "Lưu & SRS",
            neutralLabel = if (entry.lessonId.isNotBlank()) "Mở bài học chứa từ này" else null,
            onNeutral = if (entry.lessonId.isNotBlank()) ({ openLesson(entry.lessonId) }) else null
        ) {
            if (saved) p.savedDictWords.remove(entry.en)
            else { p.savedDictWords.add(entry.en); ProfileManager.enrollWordToSrs(VocabItem(entry.en, entry.ipa, entry.vi, entry.emoji, visualType = entry.visualType, visualSpec = entry.visualSpec), entry.exampleEn) }
            ProfileManager.save(); postRenderAll()
        }
    }

    private fun showProfileSwitcherDialog() {
        val list = ProfileManager.getProfiles(); val activeId = ProfileManager.getActiveProfile().id
        val items = list.map { p -> "${if (p.id == activeId) "✓ " else ""}${p.avatarEmoji} ${p.name}" to "Level ${p.level} · ${p.starsBank} sao · ${p.completedLessons.size}/1000 bài" }
        StorybookDialog.showListPicker(
            this, "Chọn hồ sơ học viên", "home", "#3B82F6", items,
            extraActionLabel = "+ Tạo hồ sơ mới",
            onExtraAction = { ParentGateDialog.requireGate(this, "Tạo hồ sơ") { showCreateProfileDialog() } }
        ) { which ->
            val chosen = list[which]
            if (ProfileManager.getActiveProfile().kidsUiEnabled && !chosen.kidsUiEnabled) {
                ParentGateDialog.requireGate(this, "Hồ sơ Giao tiếp") { ProfileManager.switchProfile(chosen.id); syncProfileDefaults(); postRenderAll() }
            } else { ProfileManager.switchProfile(chosen.id); syncProfileDefaults(); postRenderAll() }
        }
    }

    private fun showCreateProfileDialog() {
        val palette = GlassThemeEngine.buildPalette(this)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(4), dp(6), dp(4), dp(4)) }
        val etName = EditText(this).apply {
            hint = "Tên của bé (vd: Bé Bông, Bé Bo)"
            setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            background = GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val spAge = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("Mầm non 3–6 tuổi (Giao diện Bé)", "Tiểu học 7–10 tuổi (Giao diện Bé)", "Mở rộng 11+ & Phụ huynh"))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        }
        box.addView(etName); box.addView(spAge)
        StorybookDialog.showCustom(this, "Tạo hồ sơ học viên mới", "star", "#F59E0B", box, "Tạo & Xếp lớp", "Hủy") {
            val (group, emo) = when (spAge.selectedItemPosition) { 0 -> "4-6" to "🐣"; 1 -> "7-10" to "🚀"; else -> "basic" to "🌟" }
            ProfileManager.createProfile(etName.text.toString().trim().ifBlank { "Bé Học Giỏi" }, group, emo)
            syncProfileDefaults()
            startActivity(Intent(this, PlacementTestActivity::class.java))
        }
    }

    private fun showStoryPickerDialog() {
        val stories = ExerciseBankRepository.getAllStories()
        val items = stories.mapIndexed { idx, s -> "${idx + 1}. ${s.title}" to "${s.vi} · ${s.questions.size} câu hỏi minh họa" }
        StorybookDialog.showListPicker(this, "Chọn 1 trong ${stories.size} Truyện tranh", "story", "#EC4899", items) { which ->
            startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.STORY_COMP.id).putExtra("story_id", stories[which].id))
        }
    }

    private fun showCategoryPackPickerDialog() {
        val packs = ExerciseBankRepository.getAllCategoryPacks()
        val items = packs.map { "${it.leftTitle}  ⇄  ${it.rightTitle}" to "Phân loại tranh vào 2 giỏ chủ đề" }
        StorybookDialog.showListPicker(this, "Chọn bộ Phân loại tranh", "sort", "#06B6D4", items) { which ->
            startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.CATEGORY_SORT.id).putExtra("pack_id", packs[which].id))
        }
    }

    private fun showEyeBreakDialog() {
        val palette = GlassThemeEngine.buildPalette(this)
        speech.speakKidPromptVi("Bé ơi, mình đã học 15 phút rồi. Hãy nghỉ mắt nhìn ra xa một chút nhé!")
        val msg = TextView(this).apply {
            text = "Bé đã học liên tục ${ProfileManager.eyeBreakMinutes} phút rồi. Hãy đứng dậy vươn vai và nhìn ra xa 1–2 phút cho mắt thật khỏe nhé!"
            textSize = 15f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER
        }
        StorybookDialog.showCustom(this, "Robot Lingua nhắc nghỉ mắt!", "pet", "#10B981", msg, "Con nghỉ chút nhé!", null) {}
    }

    private fun openLesson(lessonId: String) = startActivity(Intent(this, LessonActivity::class.java).putExtra("lesson_id", lessonId))

    private fun makeGlassCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 22f); setPadding(dp(16), dp(14), dp(16), dp(16))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float = 17f) = TextView(this).apply { text = t; textSize = sp; setTypeface(null, Typeface.BOLD); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float = 13.5f) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary); setPadding(0, dp(3), 0, 0) }
    private fun makeAccentBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        background = GlassThemeEngine.accentButton(p, density, 16f); setPadding(dp(14), dp(12), dp(14), dp(14))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        GlassTouchHelper.attachSpring(this); setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
    private fun makeSmallBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(p.textPrimary)
        background = GlassThemeEngine.glassCard(p, density, 14f); setPadding(dp(10), dp(10), dp(10), dp(12))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        GlassTouchHelper.attachSpring(this); setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
    private fun makeCandyTileBtn(iconName: String, colorIdx: Int, title: String, sub: String, p: GlassThemeEngine.Palette, onClick: () -> Unit): LinearLayout {
        val candy = GlassThemeEngine.candyPalette(colorIdx, p.isDark)
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.candyCard(colorIdx, p, density, 20f)
            setPadding(dp(11), dp(12), dp(10), dp(14))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            GlassTouchHelper.attachSpring(this)
            addView(KidsUiIconView(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(10) }
                setIcon(iconName, candy.badgeBg, Color.WHITE, showBadge = true)
            })
            val col = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            col.addView(TextView(this@MainActivity).apply { text = title; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(candy.titleInk); maxLines = 1 })
            col.addView(TextView(this@MainActivity).apply { text = sub; textSize = 11.5f; setTextColor(candy.subInk); maxLines = 1; setPadding(0, dp(2), 0, 0) })
            addView(col)
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
        }
    }
    private fun makeSpacerW(dpVal: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(dpVal), 1) }
}
