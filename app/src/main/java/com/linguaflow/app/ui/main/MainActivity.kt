package com.linguaflow.app.ui.main

import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.linguaflow.app.ui.theme.KidsFonts
import com.linguaflow.app.ui.theme.LiquidBackdrop
import com.linguaflow.app.ui.theme.LiquidDockView
import com.linguaflow.app.ui.theme.liquidSegment
import com.linguaflow.app.ui.visual.KidsIconDrawable
import com.linguaflow.app.core.profile.displayName
import com.linguaflow.app.ui.common.KidsNotice
import com.linguaflow.app.ui.theme.kidsBold
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.linguaflow.app.LinguaFlowApp
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.EchoRecorderManager
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.data.KidsTopicCatalog
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.data.Riddles
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.engine.TalkJudge
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.core.profile.callName
import com.linguaflow.app.core.profile.look
import com.linguaflow.app.core.session.ScreenTimeTracker
import com.linguaflow.app.core.update.AutoUpdate
import com.linguaflow.app.ui.common.DoubleTapGuard
import com.linguaflow.app.ui.common.IdleVoiceHintController
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.common.ParentGateDialog
import com.linguaflow.app.ui.common.StorybookDialog
import com.linguaflow.app.ui.exercise.ExerciseActivity
import com.linguaflow.app.ui.kids.*
import com.linguaflow.app.ui.lesson.LessonActivity
import com.linguaflow.app.ui.parent.ParentHubActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.SpeechBubbleDrawable
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.ProgressPillView
import com.linguaflow.app.ui.visual.RobotMascotView
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import com.linguaflow.app.ui.visual.SmartVisualCardView
import com.linguaflow.app.ui.visual.StarFlightOverlayView
import com.linguaflow.app.ui.visual.StorybookSkyView
import com.linguaflow.app.ui.visual.TreasureQuestBarView
import com.linguaflow.app.ui.welcome.WelcomeActivity
import com.linguaflow.app.widget.WordOfDayWidgetProvider

/**
 * Trang chủ 3 tab: Học, Chơi, Lingua. Khu vực phụ huynh nằm sau ổ khóa ở góc trên.
 */
class MainActivity : KidsActivity(), ScreenTimeTracker.Host {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var skyBgView: StorybookSkyView
    private lateinit var starFlightOverlay: StarFlightOverlayView
    private lateinit var rootLayout: LinearLayout
    private var lastObservedStars = -1
    private lateinit var topBar: LinearLayout
    private lateinit var contentContainer: LinearLayout
    private lateinit var dock: LiquidDockView
    private lateinit var btnProfilePill: TextView
    private lateinit var starsPillBox: LinearLayout
    private lateinit var ivStarBadge: KidsUiIconView
    private lateinit var tvStreakPill: TextView
    private lateinit var tvStarsPill: TextView
    private lateinit var btnParentLock: KidsUiIconView

    private var currentTab = 0 // 0=Học, 1=Chơi, 2=Lingua
    private var dockDark: Boolean? = null
    private var linguaTopicIdx = 0
    private var linguaTurnIdx = 0
    private var homeMascotView: RobotMascotView? = null

    private val tapGuard = DoubleTapGuard(320L)
    private lateinit var idleHint: IdleVoiceHintController
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var ui: KidsUi
    private lateinit var scrollView: ScrollView

    override fun onScreenTimeChanged() = postRenderAll()
    override fun onEyeBreakDue() = showEyeBreakDialog()

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ExerciseBankRepository.init(this)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        ui = KidsUi(this)

        idleHint = IdleVoiceHintController(8000L) {
            if (currentTab == 0 && !isFinishing && !isDestroyed) {
                homeMascotView?.bounceCheer()
                if (ProfileManager.getActiveProfile().kidsUiEnabled) speech.speakKidPromptVi("Bé chạm vào nút xanh để học nhé!")
            }
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)
        skyBgView = findViewById(R.id.storybook_sky_bg)
        starFlightOverlay = findViewById(R.id.star_flight_overlay)
        rootLayout = findViewById(R.id.main_root)
        topBar = findViewById(R.id.top_bar)
        contentContainer = findViewById(R.id.tab_content_container)
        scrollView = findViewById(R.id.main_scroll)
        dock = findViewById(R.id.bottom_dock)
        setupDock()
        btnProfilePill = findViewById(R.id.btn_profile_pill)
        starsPillBox = findViewById(R.id.stars_pill_box)
        ivStarBadge = findViewById(R.id.iv_star_badge)
        tvStreakPill = findViewById(R.id.tv_streak_pill)
        tvStarsPill = findViewById(R.id.tv_stars_pill)
        btnParentLock = findViewById(R.id.btn_parent_lock)

        listOf(btnProfilePill, tvStreakPill, tvStarsPill).forEach { it.kidsBold() }

        // Tapping profile pill lets parents switch profiles safely via Parent Gate
        btnProfilePill.setOnClickListener {
            idleHint.noteUserInteraction()
            ParentGateDialog.requireGate(this, "đổi hồ sơ") { showProfileSwitcherDialog() }
        }

        GlassTouchHelper.attachSpring(starsPillBox)
        starsPillBox.setOnClickListener {
            idleHint.cancel()
            startActivity(Intent(this, StickerWardrobeActivity::class.java))
        }
        // Discreet Top-Right Padlock -> Hidden Parent Hub!
        GlassTouchHelper.attachSpring(btnParentLock)
        btnParentLock.setOnClickListener {
            idleHint.cancel()
            ParentGateDialog.requireGate(this) {
                startActivity(Intent(this, ParentHubActivity::class.java))
            }
        }

        (application as? LinguaFlowApp)?.onDatabasesReady {
            mainHandler.post { if (!isFinishing && !isDestroyed) renderAll() }
        }

    }

    override fun onResume() {
        super.onResume()
        if (!ProfileManager.onboardingDone) {
            startActivity(Intent(this, WelcomeActivity::class.java))
        } else askAutoUpdate()
        renderAll()
        try { WordOfDayWidgetProvider.refreshAll(this) } catch (_: Throwable) {} // Máy không hỗ trợ tiện ích màn hình chính
    }

    /** Hỏi bố mẹ đúng một lần; bé bấm vào thì gặp khóa phụ huynh. */
    private fun askAutoUpdate() {
        if (!AutoUpdate.shouldAsk(this)) return
        val body = ui.text("Bố mẹ bật “Cho phép cài ứng dụng từ nguồn này” một lần. Từ đó LinguaFlow tự tải và tự cài bản mới khi bé không học, sao và tiến độ giữ nguyên.", 15.5f, GlassThemeEngine.buildPalette(this).textSecondary, bold = false)
        StorybookDialog.showCustom(this, "Nhờ bố mẹ một chút", "settings", "#3B82F6", body, "Mở cài đặt", "Để sau") {
            ParentGateDialog.requireGate(this, "bật tự cập nhật") { AutoUpdate.openPermission(this) }
        } ?: return
        AutoUpdate.markAsked(this)
    }

    /** Dock nổi trên nội dung; trang cuộn chừa đủ chỗ để ô cuối không bị dock che. */
    private fun setupDock() {
        dock.source = findViewById<LiquidBackdrop>(R.id.main_backdrop)
        dock.iconSizePx = 36f * density
        dock.labelSizePx = 15.5f * resources.displayMetrics.scaledDensity
        dock.labelTypeface = KidsFonts.bold(this)
        dock.onSelect = ::selectTab
        dock.onReselect = ::selectTab
        val maxWidth = dp(520)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_frame)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            rootLayout.setPadding(bars.left, bars.top, bars.right, 0)
            val side = ui.sidePadding()
            scrollView.setPadding(side, dp(4), side, bars.bottom + dp(78 + 12 + 16))
            ((dock.parent as View).layoutParams as FrameLayout.LayoutParams).apply {
                bottomMargin = bars.bottom + dp(if (bars.bottom > 0) 6 else 12)
                if (resources.displayMetrics.widthPixels > maxWidth) width = maxWidth
                (dock.parent as View).layoutParams = this
            }
            insets
        }
    }

    private fun selectTab(idx: Int) {
        if (idx == currentTab) { scrollView.smoothScrollTo(0, 0); return }
        idleHint.cancel()
        speech.stopSpeaking()
        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
        currentTab = idx
        scrollView.scrollTo(0, 0) // Đổi tab luôn bắt đầu từ đầu trang
        postRenderAll()
        if (idx == 2) {
            val topics = ExerciseBankRepository.getAllAiTalkTopics()
            val t = topics.getOrNull(linguaTopicIdx % topics.size.coerceAtLeast(1))
            val turn = t?.turns?.getOrNull(linguaTurnIdx) ?: t?.turns?.firstOrNull()
            turn?.let { q -> mainHandler.postDelayed({ if (!isFinishing && currentTab == 2) speech.speakEnglish(q.robotEn) }, 260L) }
        } else if (ProfileManager.getActiveProfile().kidsUiEnabled) {
            speech.speakKidPromptVi(if (idx == 1) "Bé muốn chơi gì nào?" else "Mình học tiếp nhé!")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 405 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Đã bật micro. Bé chạm nút xanh rồi nói nhé!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPause() {
        super.onPause()
        idleHint.cancel()
        speech.stopListening()
        EchoRecorderManager.cancel()
        speech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        idleHint.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        speech.release()
    }

    private fun postRenderAll() {
        contentContainer.post { if (!isFinishing && !isDestroyed) renderAll() }
    }

    private fun renderAll() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        ProfileManager.ensureTodayDailyQuest(p)
        idleHint.cancel()

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        skyBgView.setDarkMode(palette.isDark)
        findViewById<com.linguaflow.app.ui.visual.SkyLifeView>(R.id.sky_life).darkMode = palette.isDark
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        topBar.background = GlassThemeEngine.glassCard(palette, density, 99f)

        btnProfilePill.text = "${p.avatarEmoji} ${p.displayName}"
        btnProfilePill.setTextColor(palette.textPrimary)

        val streak = ProfileManager.getStreak(p)
        tvStreakPill.visibility = if (streak > 0) View.VISIBLE else View.GONE
        tvStreakPill.contentDescription = "Học liền $streak ngày"
        tvStreakPill.text = "🔥 $streak"
        tvStreakPill.background = GlassThemeEngine.softPill(6, palette, density)
        tvStreakPill.setTextColor(GlassThemeEngine.candyPalette(6, palette.isDark).titleInk)

        starsPillBox.background = GlassThemeEngine.softPill(2, palette, density)
        ivStarBadge.setIcon("star", Color.parseColor("#F59E0B"), Color.WHITE, showBadge = true)
        if (lastObservedStars in 0 until p.starsBank) {
            starsPillBox.post {
                val loc = IntArray(2)
                starsPillBox.getLocationInWindow(loc)
                val tx = loc[0] + starsPillBox.width * 0.5f
                val ty = loc[1] + starsPillBox.height * 0.5f
                val sx = resources.displayMetrics.widthPixels * 0.5f
                val sy = resources.displayMetrics.heightPixels * 0.45f
                starFlightOverlay.launchStars(sx, sy, tx, ty, count = 6) {
                    val bx = ObjectAnimator.ofFloat(starsPillBox, "scaleX", 1f, 1.18f, 1f).setDuration(260L)
                    val by = ObjectAnimator.ofFloat(starsPillBox, "scaleY", 1f, 1.18f, 1f).setDuration(260L)
                    AnimatorSet().apply { playTogether(bx, by); start() }
                }
            }
            homeMascotView?.bounceCheer()
        }
        lastObservedStars = p.starsBank
        tvStarsPill.text = "${p.starsBank}"
        tvStarsPill.setTextColor(GlassThemeEngine.candyPalette(2, palette.isDark).titleInk)
        // Subtle, discreet grey-gold padlock so kids don't tap it accidentally
        val lockBg = if (palette.isDark) Color.parseColor("#334155") else Color.parseColor("#E2E8F0")
        val lockFg = if (palette.isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#64748B")
        btnParentLock.setIcon("lock", lockBg, lockFg, showBadge = true)

        // 3 Focused Bottom Tabs (Học · Chơi · Lingua)
        val navIconNames = listOf("book", "play", "ai_robot")
        val navColors = listOf("#3B82F6", "#F59E0B", "#8B5CF6")
        val quietBadge = Color.parseColor(if (palette.isDark) "#4A5A6E" else "#8A9BB5")
        dock.setStyle(GlassThemeEngine.liquidStyle(palette))
        if (dockDark != palette.isDark) {
            dockDark = palette.isDark
            dock.setTabs(TAB_NAMES.mapIndexed { i, name ->
                LiquidDockView.Tab(
                    name,
                    KidsIconDrawable(this, navIconNames[i], quietBadge, Color.WHITE),
                    KidsIconDrawable(this, navIconNames[i], Color.parseColor(navColors[i]), Color.WHITE),
                    Color.parseColor((if (palette.isDark) NAV_INK_DARK else NAV_INK)[i])
                )
            }, currentTab)
        } else dock.select(currentTab)

        contentContainer.removeAllViews()
        contentContainer.clipChildren = false

        // Bedtime Lock (21:00 - 06:30) or Daily Screen Cap Sleeping Screen
        if (ProfileManager.isBedtimeLockedNow() || ProfileManager.isDailyScreenCapReached(p)) {
            renderSleepLockScreen(palette, ProfileManager.isBedtimeLockedNow())
            return
        }

        // First-Run Smooth DB Unpack Banner
        val app = application as? LinguaFlowApp
        if (app != null && !app.databasesUnpacked) {
            val setupCard = makeGlassCard(palette)
            setupCard.addView(makeTitle("Đang chuẩn bị tranh cho bé...", palette, 18f))
            setupCard.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                isIndeterminate = true
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)).apply { topMargin = dp(8) }
            })
            contentContainer.addView(setupCard)
        }

        when (currentTab) {
            0 -> buildLearnTab(palette)
            1 -> buildPlayTab(palette)
            else -> buildLinguaBuddyTab(palette)
        }
    }

    // =========================================================================
    // TAB HỌC: một việc chính rõ ràng (học tiếp), rồi tới nhiệm vụ trong ngày và 6 chủ đề
    // =========================================================================
    private fun buildLearnTab(palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        val nextLesson = KidsTopicCatalog.nextUncompletedLesson(p.completedLessons, p.ageGroup)
            ?: ProfileManager.nextRecommendedLesson(p)

        val hello = ui.robotPrompt(
            prompt = if (p.completedLessons.isEmpty()) "Chào ${p.callName}! Mình học bài đầu tiên nhé!" else "Chào ${p.callName}! Học tiếp nào!",
            sub = "", look = p.look, mood = RobotMascotView.Mood.HAPPY, palette = palette
        ) {
            idleHint.noteUserInteraction()
            GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
            speech.speakKidPromptVi("Chào ${p.callName}! Hôm nay mình học bài ${nextLesson.vi} nhé!")
        }
        homeMascotView = hello.getChildAt(0) as? RobotMascotView
        contentContainer.addView(hello)

        // Thẻ "Học tiếp": cả thẻ là một nút, có tranh của bài để bé chưa biết chữ cũng nhận ra
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette, density, 38f)
            setPadding(dp(14), dp(18), dp(14), dp(17))
            clipChildren = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
            contentDescription = "Học tiếp bài ${nextLesson.vi}"
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { startLesson(nextLesson.id) }
        }
        val artRow = ui.row(bottom = dp(6))
        nextLesson.vocab.take(3).forEachIndexed { i, v ->
            // Ba tranh xếp chồng như xấp thẻ: tranh giữa to và nằm trên, hai bên nghiêng ra
            val size = ui.sized(if (i == 1) 148 else 104)
            val item = SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(size, size).apply { if (i == 0) marginEnd = -ui.sized(20); if (i == 2) marginStart = -ui.sized(20) }
                rotation = (i - 1) * 7f
                translationZ = if (i == 1) 1f else 0f
                bind(v, palette.isDark)
            }
            artRow.addView(item)
        }
        hero.addView(artRow)
        hero.addView(ui.text(nextLesson.vi, 25f, palette.textPrimary).apply { maxLines = 2; setPadding(dp(6), 0, dp(6), dp(8)) })
        val btnStart = ui.bigButton("Học thôi!", GlassThemeEngine.greenButton(density, 26f), sp = 26f) { startLesson(nextLesson.id) }.apply { minimumHeight = ui.sized(74) }
        // Nút học và hòn bi loa: cùng bố cục với dock và hòn bi bên cạnh
        val go = ui.row()
        btnStart.background = GlassThemeEngine.greenButton(density, 50f)
        go.addView(btnStart, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        go.addView(FrameLayout(this).apply {
            background = GlassThemeEngine.orb(0, palette, density)
            contentDescription = "Nghe tên bài"
            addView(KidsUiIconView(context).apply { setIcon("speaker", Color.TRANSPARENT, GlassThemeEngine.candyPalette(0, palette.isDark).badgeBg, showBadge = false) }, FrameLayout.LayoutParams(ui.sized(42), ui.sized(42), Gravity.CENTER))
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                idleHint.noteUserInteraction()
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                speech.speakKidPromptVi("Bài ${nextLesson.vi}")
            }
        }, LinearLayout.LayoutParams(ui.sized(74), ui.sized(74)).apply { marginStart = dp(10) })
        hero.addView(go)
        contentContainer.addView(hero)
        idleHint.arm(btnStart)

        // Ba nhiệm vụ trong ngày và rương quà
        val questBar = TreasureQuestBarView(this).apply {
            background = GlassThemeEngine.glassCard(palette, density, 34f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(104)).apply { bottomMargin = dp(14) }
            bind(p.dailyQuestDone, p.dailyChestClaimed, palette.isDark)
            onStepTapped = { step ->
                idleHint.noteUserInteraction()
                when (step) {
                    0 -> startLesson(nextLesson.id)
                    1, 2 -> selectTab(step)
                    else -> {
                        val (ok, msg) = ProfileManager.claimDailyTreasureChest()
                        GlassSoundSynth.play(if (ok) GlassSoundSynth.Kind.FANFARE else GlassSoundSynth.Kind.TICK)
                        speech.speakKidPromptVi(if (ok) "Chúc mừng bé! Rương kho báu có 10 sao vàng!" else msg)
                        KidsNotice.show(this@MainActivity, msg, if (ok) "ART:treasure" else "ART:gift")
                        if (ok) postRenderAll()
                    }
                }
            }
        }
        contentContainer.addView(questBar)

        val due = ProfileManager.wordsToReview(p = p)
        val spunToday = p.lastLuckyWheelDate == ProfileManager.todayKey()
        val tiles = mutableListOf<PlayTile>()
        if (ProfileManager.parentHomeworkWords.size >= 4) tiles.add(PlayTile("write", 0, "Bài bố mẹ giao") { openExercise(ExerciseEngine.Mode.HOMEWORK) })
        if (due.isNotEmpty()) tiles.add(PlayTile("hourglass", 3, "Ôn ${due.size} từ") { openExercise(ExerciseEngine.Mode.REVIEW) })
        tiles.add(PlayTile("gift", 2, if (spunToday) "Vòng quay" else "Quay nhận quà") { open(LuckyWheelActivity::class.java) })
        if (due.isEmpty()) tiles.add(PlayTile("reading", 3, "Truyện tranh") { showStoryPickerDialog() })
        tiles.chunked(ui.columns).forEach { group ->
            val row = ui.equalRow(bottom = dp(12))
            group.forEachIndexed { i, t -> row.addView(makeWideTile(t, palette, 62, 17.5f, group.size == 1), ui.tileLp(isLast = i == group.size - 1)) }
            contentContainer.addView(row)
        }

        addSectionTitle("Chọn chủ đề", palette)
        KidsTopicCatalog.clusters.chunked(ui.columns).forEach { group ->
            val row = ui.equalRow(bottom = dp(12))
            group.forEachIndexed { i, cl ->
                val candy = GlassThemeEngine.candyPalette(cl.colorIndex, palette.isDark)
                val done = cl.lessonIds.count { it in p.completedLessons }
                val tile = makeArtTile(cl.coverArtKey, cl.colorIndex, cl.titleVi, palette, ui.sized(112)) {
                    startActivity(Intent(this, TopicMapActivity::class.java).putExtra("cluster_id", cl.id))
                }
                tile.addView(ProgressPillView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)).apply { topMargin = dp(6); marginStart = dp(10); marginEnd = dp(10) }
                    bind(done, cl.lessonIds.size, candy.badgeBg, palette.isDark)
                })
                row.addView(tile, ui.tileLp(isLast = i == ui.columns - 1))
            }
            for (i in group.size until ui.columns) row.addView(ui.emptyTile(isLast = i == ui.columns - 1))
            contentContainer.addView(row)
        }
    }

    // =========================================================================
    // TAB CHƠI: trò chơi và toàn bộ dạng bài luyện
    // =========================================================================
    private class PlayTile(val art: String, val color: Int, val label: String, val onTap: () -> Unit)

    private fun buildPlayTab(palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        val lessonId = (KidsTopicCatalog.nextUncompletedLesson(p.completedLessons, p.ageGroup) ?: ProfileManager.nextRecommendedLesson(p)).id
        val older = p.ageGroup != "4-6"

        val games = mutableListOf(
            PlayTile("bubble", 0, "Bong bóng") { open(BubblePopActivity::class.java, "lesson_id" to lessonId) },
            PlayTile("puzzle", 1, "Lật tranh") { open(MemoryFlipActivity::class.java, "lesson_id" to lessonId) },
            PlayTile("treasure_map", 6, "Săn kho báu") { open(TreasureHuntActivity::class.java) },
            PlayTile("dance", 4, "Làm theo Lingua") { open(LinguaSaysActivity::class.java) },
            PlayTile("singer", 3, "Hát tiếng Anh") { open(SingAlongActivity::class.java) },
            PlayTile("reading", 5, "Truyện tranh") { showStoryPickerDialog() },
            PlayTile("book", 0, "Từ điển tranh") { open(PictureDictionaryActivity::class.java) }
        )
        if (!older) games.add(PlayTile("gift", 2, "Vòng quay") { open(LuckyWheelActivity::class.java) })
        if (older) {
            games.add(PlayTile("team", 7, "Thi cùng bố mẹ") { open(SplitBattleActivity::class.java) })
            games.add(PlayTile("gift", 2, "Vòng quay") { open(LuckyWheelActivity::class.java) })
        }

        val skills = mutableListOf(
            PlayTile("write", 2, "Tập tô chữ") { open(LetterTracingActivity::class.java) },
            PlayTile("blocks", 0, "Chữ cái đầu") { openExercise(ExerciseEngine.Mode.PHONICS_AZ) },
            PlayTile("palette", 3, "Đếm và màu") { openExercise(ExerciseEngine.Mode.COUNT_COLOR) },
            PlayTile("basket", 1, "Phân nhóm") { openExercise(ExerciseEngine.Mode.CATEGORY_SORT) },
            PlayTile("box", 6, "Ở đâu nhỉ?") { openExercise(ExerciseEngine.Mode.PREPOSITION) },
            PlayTile("camera", 4, "Xếp tranh") { openExercise(ExerciseEngine.Mode.STORY_SEQ) }
        )
        if (older) {
            skills.add(PlayTile("magnet", 5, "Ghép vần") { open(CvcBlendingActivity::class.java) })
            skills.add(PlayTile("rocket", 7, "Thử thách 20 câu") { openExercise(ExerciseEngine.Mode.MEGA_MIX) })
        }

        val labs = listOf(
            PlayTile("NUMBER:123", 4, "Số 1 đến 999") { open(NumberExplorerActivity::class.java) },
            PlayTile("crayon", 3, "Bảng màu") { open(ColorPaletteActivity::class.java) },
            PlayTile("apple", 2, "Đếm táo") { open(InteractiveMiniLabActivity::class.java, "lab_id" to "count_color") },
            PlayTile("boy", 1, "Cơ thể bé") { open(InteractiveMiniLabActivity::class.java, "lab_id" to "body_touch") },
            PlayTile("calendar", 4, "Thứ và tháng") { open(InteractiveMiniLabActivity::class.java, "lab_id" to "time_sky") },
            PlayTile("bg_pet_garden", 5, "Vườn thú cưng") { open(StickerWardrobeActivity::class.java) }
        )

        // Một thanh chọn thay cho ba đoạn cuộn dài: bé thấy ngay cả ba nhóm
        val groups = listOf(games, skills, labs)
        val host = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; clipChildren = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        fun fill() {
            host.removeAllViews()
            val list = groups[playPart]
            host.addView(wideRow(list.first(), palette))
            list.drop(1).chunked(ui.columns).forEach { if (it.size == 1) host.addView(wideRow(it[0], palette)) else addTileRow(it, palette, host) }
        }
        contentContainer.addView(kidsSegment(listOf("Trò chơi", "Chữ và số", "Khám phá"), playPart, palette) { part ->
            playPart = part
            idleHint.noteUserInteraction()
            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
            fill()
            host.alpha = 0f; host.translationY = dp(14).toFloat()
            host.animate().alpha(1f).translationY(0f).setDuration(220L).start()
        })
        fill()
        contentContainer.addView(host)
    }

    private fun addSectionTitle(title: String, palette: GlassThemeEngine.Palette) {
        contentContainer.addView(ui.text(title, 24f, palette.textPrimary).apply {
            gravity = Gravity.START
            setPadding(dp(6), dp(4), 0, dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        })
    }

    private var playPart = 0

    /** Thanh chọn cỡ cho bé, dùng đúng giọt kính của dock: chạm hoặc kéo đều được. */
    private fun kidsSegment(items: List<String>, selected: Int, palette: GlassThemeEngine.Palette, onSelect: (Int) -> Unit): LiquidDockView =
        liquidSegment(this, items, selected, GlassThemeEngine.liquidStyle(palette), 58f, if (items.size > 3 || ui.scale < 0.95f) 14.5f else 16.5f, onSelect).apply {
            labelTypeface = KidsFonts.bold(context)
            (layoutParams as LinearLayout.LayoutParams).bottomMargin = this@MainActivity.dp(12)
        }

    private fun wideRow(t: PlayTile, palette: GlassThemeEngine.Palette) = makeWideTile(t, palette, 104, 24f, true).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = this@MainActivity.dp(12) }
    }

    /** Ô nằm ngang: tranh bên trái, chữ bên phải, kèm hòn bi chơi khi ô chiếm cả hàng. */
    private fun makeWideTile(t: PlayTile, palette: GlassThemeEngine.Palette, art: Int, sp: Float, play: Boolean): LinearLayout {
        val candy = GlassThemeEngine.candyPalette(t.color, palette.isDark)
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.candyCard(t.color, palette, density, 32f)
            setPadding(dp(11), dp(10), dp(13), dp(13))
            contentDescription = t.label
            GlassTouchHelper.attachSpring(this)
            val size = ui.sized(art)
            addView(SmartVisualCardView(context).apply {
                layoutParams = LinearLayout.LayoutParams(size, size).apply { marginEnd = this@MainActivity.dp(if (play) 16 else 10) }
                bindSpec(if (':' in t.art) t.art else "ART:${t.art}", "🌟", palette.isDark)
            })
            addView(ui.text(t.label, sp, candy.titleInk).apply {
                maxLines = 2; gravity = Gravity.START or Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            if (play) addView(KidsUiIconView(context).apply {
                layoutParams = LinearLayout.LayoutParams(ui.sized(46), ui.sized(46)).apply { marginStart = this@MainActivity.dp(8) }
                setIcon("start", candy.badgeBg, Color.WHITE, showBadge = true)
            })
            setOnClickListener {
                if (!tapGuard.allow()) return@setOnClickListener
                idleHint.cancel()
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                t.onTap()
            }
        }
    }

    private fun addTileRow(tiles: List<PlayTile>, palette: GlassThemeEngine.Palette, host: LinearLayout = contentContainer) {
        val row = ui.equalRow(bottom = dp(12))
        tiles.forEachIndexed { i, t ->
            row.addView(makeArtTile(t.art, t.color, t.label, palette, ui.sized(100)) { t.onTap() }, ui.tileLp(isLast = i == ui.columns - 1))
        }
        for (i in tiles.size until ui.columns) row.addView(ui.emptyTile(isLast = i == ui.columns - 1))
        host.addView(row)
    }

    private fun makeArtTile(art: String, colorIdx: Int, label: String, palette: GlassThemeEngine.Palette, artSize: Int, onTap: () -> Unit): LinearLayout {
        val candy = GlassThemeEngine.candyPalette(colorIdx, palette.isDark)
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = GlassThemeEngine.candyCard(colorIdx, palette, density, 32f)
            setPadding(dp(8), dp(12), dp(8), dp(18))
            contentDescription = label
            GlassTouchHelper.attachSpring(this)
            addView(SmartVisualCardView(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(artSize, artSize).apply { bottomMargin = dp(6) }
                bindSpec(if (':' in art) art else "ART:$art", "🌟", palette.isDark)
            })
            addView(ui.text(label, 19f, candy.titleInk).apply { maxLines = 2 })
            setOnClickListener {
                if (!tapGuard.allow()) return@setOnClickListener
                idleHint.cancel()
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                onTap()
            }
        }
    }

    private fun startLesson(id: String) {
        if (!tapGuard.allow()) return
        idleHint.cancel()
        GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
        openLesson(id)
    }

    private fun open(target: Class<*>, vararg extras: Pair<String, String>) {
        startActivity(Intent(this, target).apply { extras.forEach { (k, v) -> putExtra(k, v) } })
    }

    private fun openExercise(mode: ExerciseEngine.Mode) = open(ExerciseActivity::class.java, "mode" to mode.id)

    // =========================================================================
    // TAB 2: INTERACTIVE 3D ROBOT LINGUA BUDDY + TICKLE / HIGH-FIVE / VOICE ECHO!
    // =========================================================================
    private fun buildLinguaBuddyTab(palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        val topics = ExerciseBankRepository.getAllAiTalkTopics()
        if (topics.isEmpty()) return
        val topic = topics[linguaTopicIdx % topics.size]
        val turn = topic.turns.getOrNull(linguaTurnIdx) ?: topic.turns.first()

        // 1. Header Row: "Nói cùng Lingua" + 3D Pink "🐾 Tủ đồ 3D" Pill
        val headRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        headRow.addView(makeTitle("Nói cùng Lingua", palette, 24f).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        headRow.addView(TextView(this).apply {
            text = "Tủ đồ"
            textSize = 18f; kidsBold(); setTextColor(Color.WHITE)
            background = GlassThemeEngine.pinkButton(density, 40f)
            setPadding(dp(20), dp(10), dp(20), dp(12))
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                startActivity(Intent(this@MainActivity, StickerWardrobeActivity::class.java))
            }
        })
        contentContainer.addView(headRow)

        // 2. 4 Topic Selector Pills (Thú cưng · Đồ ăn · Vũ trụ · Trường học)
        val names = listOf("Thú cưng", "Đồ ăn", "Vũ trụ", "Trường học").take(topics.size)
        contentContainer.addView(kidsSegment(names, (linguaTopicIdx % topics.size).coerceAtMost(names.size - 1), palette) { idx ->
            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
            linguaTopicIdx = idx; linguaTurnIdx = 0
            // Chờ giọt kính trượt xong mới dựng lại trang
            mainHandler.postDelayed({ if (!isFinishing && currentTab == 2) renderAll() }, 260L)
            topics[idx].turns.firstOrNull()?.let { firstTurn ->
                mainHandler.postDelayed({ if (!isFinishing && currentTab == 2) speech.speakEnglish(firstTurn.robotEn) }, 320L)
            }
        })

        // 3. Full-Width Pointer Speech Bubble ABOVE the 3D Robot (Zero Squished Text!)
        var tvRobotEnRef: TextView? = null
        var tvRobotViRef: TextView? = null
        var mascotRef: RobotMascotView? = null

        val speechCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = SpeechBubbleDrawable(if (palette.isDark) Color.parseColor("#172554") else Color.WHITE, Color.parseColor("#93C5FD"), 26f * density, tailOnLeft = false)
            setPadding(dp(16), dp(12), dp(16), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { speech.speakEnglish(turn.robotEn) }
        }
        val tvEn = TextView(this).apply {
            text = turn.robotEn; textSize = 22f; kidsBold(); setTextColor(if (palette.isDark) palette.textPrimary else Color.parseColor("#1E3A8A")); gravity = Gravity.CENTER
        }
        val tvVi = TextView(this).apply {
            text = turn.robotVi; textSize = 17f; setTextColor(if (palette.isDark) palette.textSecondary else Color.parseColor("#475569")); gravity = Gravity.CENTER; setPadding(0, dp(3), 0, dp(4))
        }
        tvRobotEnRef = tvEn
        tvRobotViRef = tvVi
        speechCol.addView(tvEn)
        speechCol.addView(tvVi)
        speechCol.addView(TextView(this).apply {
            text = "🔊 Chạm để nghe lại"; textSize = 16f; kidsBold(); setTextColor(GlassThemeEngine.lensInk(palette)); gravity = Gravity.CENTER
        })
        contentContainer.addView(speechCol)

        val stageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }

        val mascot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(156), ui.sized(168)).apply { marginEnd = dp(12) }
            setAccessory(p.equippedAccessory)
            setRobotColor(p.robotColorId)
            setShowPedestal(true)
            setMood(RobotMascotView.Mood.LISTENING)
        }
        mascot.onBodyTickled = {
            GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
            tvRobotEnRef?.text = "Hehe! That tickles!"
            tvRobotViRef?.text = "Hi hi! Nhột quá đi mất!"
            speech.speakEnglish("Hehe! That tickles!")
        }
        mascot.onHandHighFive = {
            GlassSoundSynth.play(GlassSoundSynth.Kind.BADGE)
            tvRobotEnRef?.text = "High five! Great job!"
            tvRobotViRef?.text = "Đập tay nào! Bé giỏi quá!"
            speech.speakEnglish("High five! Great job!")
        }
        mascot.setOnClickListener {
            mascot.bounceCheer()
            speech.speakEnglish(turn.robotEn)
        }
        mascotRef = mascot
        stageRow.addView(mascot)

        val actionCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ui.sized(150), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        fun makeBubblePill(label: String, cIdx: Int, onTap: () -> Unit) = TextView(this).apply {
            text = label; textSize = 19f; kidsBold(); gravity = Gravity.CENTER; minimumHeight = dp(52)
            setTextColor(GlassThemeEngine.candyPalette(cIdx, palette.isDark).titleInk)
            background = GlassThemeEngine.candyCard(cIdx, palette, density, 40f)
            setPadding(dp(10), dp(9), dp(10), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { onTap() }
        }
        actionCol.addView(makeBubblePill("Cù lét 😄", 2) {
            mascotRef?.triggerTickle()
            GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
            tvRobotEnRef?.text = "Hehe! That tickles!"
            tvRobotViRef?.text = "Hi hi! Nhột quá đi mất!"
            speech.speakEnglish("Hehe! That tickles!")
        })
        actionCol.addView(makeBubblePill("Đập tay ✋", 1) {
            mascotRef?.triggerHighFive()
            GlassSoundSynth.play(GlassSoundSynth.Kind.BADGE)
            tvRobotEnRef?.text = "High five! You're awesome!"
            tvRobotViRef?.text = "Đập tay nào! Bé siêu đỉnh!"
            speech.speakEnglish("High five! You're awesome!")
        })
        actionCol.addView(makeBubblePill("Đố vui 🎲", 4) {
            mascotRef?.bounceCheer()
            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
            showRiddle()
        })
        stageRow.addView(actionCol)
        contentContainer.addView(stageRow)

        // 4. 3 Chunky 3D Extruded Picture Answer Tiles
        val ansRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            clipChildren = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        turn.hints.take(3).forEachIndexed { idx, hint ->
            val candy = GlassThemeEngine.candyPalette(idx, palette.isDark)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = GlassThemeEngine.candyCard(idx, palette, density, 28f)
                setPadding(dp(6), dp(10), dp(6), dp(12))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 2) marginEnd = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (!tapGuard.allow()) return@setOnClickListener
                    mascot.bounceCheer()
                    onLinguaReply(hint.en, topics.size, topic.turns.size)
                }
            }
            card.addView(SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(ui.sized(88), ui.sized(88)).apply { bottomMargin = dp(6) }
                bindSpec(hint.visualSpec, "💬", false)
            })
            card.addView(TextView(this).apply {
                text = hint.en; textSize = 17f; kidsBold(); gravity = Gravity.CENTER
                setTextColor(candy.titleInk); maxLines = 3
            })
            ansRow.addView(card)
        }
        contentContainer.addView(ansRow)

        // 5. Giant Tactile 3D Green Mic Button + Voice Echo Buddy Option!
        val micBtn = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = GlassThemeEngine.greenButton(density, 50f)
            setPadding(dp(16), dp(15), dp(16), dp(17))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this@MainActivity, arrayOf(Manifest.permission.RECORD_AUDIO), 405)
                    return@setOnClickListener
                }
                mascot.setMood(RobotMascotView.Mood.LISTENING)
                speech.startListening(
                    onStart = { KidsNotice.show(this@MainActivity, "Lingua đang nghe bé nói…", "ART:microphone") },
                    onResult = { spoken ->
                        val known = TalkJudge.match(spoken, turn.hints.map { it.en }) { w -> CurriculumRepository.findDictWord(w)?.topic }
                        if (known != null) { mascot.bounceCheer(); onLinguaReply(spoken, topics.size, topic.turns.size) }
                        else {
                            // Nói chưa hợp với câu hỏi thì hỏi lại, không cho qua
                            mascot.setMood(RobotMascotView.Mood.ENCOURAGING)
                            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                            KidsNotice.show(this@MainActivity, "Lingua nghe thành “$spoken”. Bé nói theo một tranh nhé!", "ART:hear")
                            speech.speakEnglish(turn.robotEn)
                        }
                    },
                    onError = { err ->
                        mascot.setMood(RobotMascotView.Mood.HAPPY)
                        KidsNotice.show(this@MainActivity, err, "ART:hear")
                    },
                    onEnd = {}
                )
            }
        }
        micBtn.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(8) }
            setIcon("mic", Color.TRANSPARENT, Color.WHITE, false)
        })
        micBtn.addView(TextView(this).apply {
            text = "Chạm rồi nói"; textSize = 23f; kidsBold(); setTextColor(Color.WHITE)
        })
        contentContainer.addView(micBtn)

        // Voice Echo Buddy Button
        contentContainer.addView(TextView(this).apply {
            text = "Lingua nhại giọng bé"
            textSize = 20f; minimumHeight = dp(62); kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.accentButton(palette, density, 16f)
            setPadding(dp(12), dp(10), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this@MainActivity, arrayOf(Manifest.permission.RECORD_AUDIO), 405)
                    return@setOnClickListener
                }
                mascot.setMood(RobotMascotView.Mood.LISTENING)
                EchoRecorderManager.record3Seconds(
                    onStart = { KidsNotice.show(this@MainActivity, "Bé nói một câu đi nào!", "ART:microphone") },
                    onFinished = { ok ->
                        if (ok) {
                            mascot.triggerTickle()
                            KidsNotice.show(this@MainActivity, "Lingua nhại giọng bé nè!", "ART:robot")
                            EchoRecorderManager.playLastRecordingRobotPitch {
                                mascot.setMood(RobotMascotView.Mood.HAPPY)
                            }
                        } else {
                            mascot.setMood(RobotMascotView.Mood.HAPPY)
                        }
                    }
                )
            }
        })

        if (ProfileManager.geminiApiKey.isNotBlank()) {
            contentContainer.addView(TextView(this).apply {
                text = "Trò chuyện mở rộng (AI)"
                textSize = 18f; kidsBold(); gravity = Gravity.CENTER
                setTextColor(palette.accentEnd); setPadding(dp(12), dp(10), dp(12), dp(4))
                setOnClickListener { startActivity(Intent(this@MainActivity, AiTalkActivity::class.java)) }
            })
        }
    }

    /** Câu đố đã thưởng sao trong lần mở ứng dụng này, để không trả lời lại một câu mà nhận sao mãi. */
    private val riddlesDone = mutableSetOf<String>()

    private fun showRiddle() {
        val r = Riddles.all.filter { it.en !in riddlesDone }.ifEmpty { Riddles.all }.random()
        val palette = GlassThemeEngine.buildPalette(this)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(0, dp(4), 0, dp(4)) }
        body.addView(ui.text(r.en, 22f, palette.textPrimary).apply { setOnClickListener { speech.speakEnglish(r.en) } })
        body.addView(ui.text(r.vi, 17f, palette.textSecondary, bold = false).apply { setPadding(0, dp(2), 0, dp(10)) })
        val verdict = ui.text("", 20f, palette.textPrimary).apply { setPadding(0, dp(10), 0, 0) }
        var missed = false
        var solved = false
        body.addView(ui.row().apply {
            r.pictures.shuffled().forEachIndexed { i, art ->
                addView(SmartVisualCardView(context).apply {
                    val size = dp(88)
                    layoutParams = LinearLayout.LayoutParams(size, size).apply { if (i < 2) marginEnd = dp(8) }
                    bindSpec("ART:$art", "❓", palette.isDark)
                    contentDescription = art.replace('_', ' ')
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener {
                        if (solved || alpha < 1f) return@setOnClickListener
                        if (art != r.art) {
                            missed = true
                            alpha = 0.35f
                            verdict.text = "Chưa đúng, bé chọn lại nhé!"
                            GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                            speech.speakEnglish(art.replace('_', ' '))
                            return@setOnClickListener
                        }
                        solved = true
                        val prize = !missed && riddlesDone.add(r.en)
                        verdict.text = r.answer + if (prize) "  +1 ⭐" else ""
                        if (prize) { ProfileManager.getActiveProfile().starsBank += 1; ProfileManager.save() }
                        GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2)
                        speech.speakEnglish(r.answer)
                    }
                })
            }
        })
        body.addView(verdict)
        speech.speakEnglish(r.en)
        StorybookDialog.showCustom(this, "Lingua đố bé!", "dict", "#8B5CF6", body, primaryLabel = "Câu khác") { showRiddle() }
    }

    /** Đang chờ sang câu tiếp theo: chạm thêm lúc này không được tính thành câu trả lời mới. */
    private var linguaBusy = false

    private fun onLinguaReply(replyEn: String, totalTopics: Int, totalTurns: Int) {
        if (linguaBusy) return
        linguaBusy = true
        GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2)
        speech.speakEnglish(replyEn)
        ProfileManager.addXp(10)

        linguaTurnIdx++
        if (linguaTurnIdx >= totalTurns) {
            linguaTurnIdx = 0
            linguaTopicIdx = (linguaTopicIdx + 1) % totalTopics.coerceAtLeast(1)
            // Trò chuyện trọn một chủ đề mới xong bước "Lingua" của rương trong ngày
            ProfileManager.markDailyQuestStep(2)
            val p = ProfileManager.getActiveProfile()
            p.starsBank += 2; p.petXp += 10; ProfileManager.save()
            GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
            KidsNotice.show(this, "Bé nói giỏi quá! +2 ⭐", "ART:clap")
        }
        mainHandler.postDelayed({
            linguaBusy = false
            if (!isFinishing && !isDestroyed) {
                renderAll()
                val ts = ExerciseBankRepository.getAllAiTalkTopics()
                val nextT = ts.getOrNull(linguaTopicIdx % ts.size.coerceAtLeast(1))
                val nextTr = nextT?.turns?.getOrNull(linguaTurnIdx)
                nextTr?.let { q ->
                    mainHandler.postDelayed({ if (!isFinishing && currentTab == 2) speech.speakEnglish(q.robotEn) }, 450L)
                }
            }
        }, 1200L)
    }

    // =========================================================================
    // BEDTIME LOCK (21:00–06:30) & DAILY SCREEN CAP CALM NIGHT SCREEN
    // =========================================================================
    private fun renderSleepLockScreen(palette: GlassThemeEngine.Palette, isBedtime: Boolean) {
        val p = ProfileManager.getActiveProfile()
        rootLayout.setBackgroundColor(Color.parseColor("#14254C"))
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette.copy(isDark = true, cardTop = Color.parseColor("#1E3A6E"), cardBottom = Color.parseColor("#162B54")), density, 26f)
            setPadding(dp(20), dp(26), dp(20), dp(24))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        card.addView(RobotMascotView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(124), dp(134)); setAccessory(p.equippedAccessory); setRobotColor(p.robotColorId); setMood(RobotMascotView.Mood.SLEEPY) })
        val title = if (isBedtime) "Robot Lingua đi ngủ rồi!" else "Hôm nay bé học đủ ${ProfileManager.dailyScreenCapMinutes} phút rồi!"
        val desc = if (isBedtime) "Đến giờ đi ngủ (${ProfileManager.bedtimeStartHour}:00 – ${ProfileManager.bedtimeEndHour}:00). Bé có thể nghe 'Tắm Tiếng Anh' dịu nhẹ tự động tắt nhé!"
        else "Đôi mắt bé cần nghỉ ngơi! Hẹn gặp bé ngày mai để mở thêm rương kho báu nhé!"
        card.addView(TextView(this).apply { text = title; textSize = 20f; kidsBold(); setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(6)) })
        card.addView(TextView(this).apply { text = desc; textSize = 16f; setTextColor(Color.parseColor("#CBD5E1")); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(16)) })
        card.addView(TextView(this).apply {
            text = "Nghe 'Tắm Tiếng Anh' ru ngủ"; textSize = 15.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.accentButton(palette, density, 18f); setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { startActivity(Intent(this@MainActivity, AudioBathActivity::class.java)) }
        })
        card.addView(TextView(this).apply {
            text = "Phụ huynh mở khóa thêm hôm nay"; textSize = 15f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.parseColor("#93C5FD"))
            setPadding(dp(12), dp(16), dp(12), dp(6))
            setOnClickListener {
                ParentGateDialog.requireGate(this@MainActivity, "mở khóa giờ học") {
                    ProfileManager.grantParentOverrideToday()
                    Toast.makeText(this@MainActivity, "Đã mở khóa thêm cho bé hôm nay!", Toast.LENGTH_SHORT).show()
                    postRenderAll()
                }
            }
        })
        contentContainer.addView(card)
    }

    private fun showProfileSwitcherDialog() {
        val list = ProfileManager.getProfiles(); val activeId = ProfileManager.getActiveProfile().id
        val items = list.map { p -> "${if (p.id == activeId) "✓ " else ""}${p.avatarEmoji} ${p.displayName}" to "Level ${p.level} · ${p.starsBank} sao · ${p.completedLessons.size}/${LessonsDatabase.getTotalLessonCount(this)} bài" }
        StorybookDialog.showListPicker(
            this, "Chọn hồ sơ học viên", "home", "#3B82F6", items,
            extraActionLabel = "Thêm hồ sơ bé",
            onExtraAction = { startActivity(Intent(this, WelcomeActivity::class.java).putExtra("new_profile", true)) }
        ) { which ->
            ProfileManager.switchProfile(list[which].id)
            postRenderAll()
        }
    }

    private fun showStoryPickerDialog() {
        val stories = ExerciseBankRepository.getAllStories()
        val items = stories.mapIndexed { idx, s -> "${idx + 1}. ${s.title}" to s.vi }
        StorybookDialog.showListPicker(this, "Chọn truyện tranh cho bé", "story", "#EC4899", items) { which ->
            startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.STORY_COMP.id).putExtra("story_id", stories[which].id))
        }
    }

    private fun showEyeBreakDialog() {
        val palette = GlassThemeEngine.buildPalette(this)
        speech.speakKidPromptVi("Bé ơi, mình đã học ${ProfileManager.eyeBreakMinutes} phút rồi. Hãy nghỉ mắt nhìn ra xa một chút nhé!")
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
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float = 17f) = TextView(this).apply { text = t; textSize = sp; kidsBold(); setTextColor(p.textPrimary) }

    private companion object {
        val TAB_NAMES = listOf("Học", "Chơi", "Lingua")

        /** Màu chữ của mục đang chọn, đủ đậm trên nền kính sáng và đủ sáng trên nền kính tối. */
        val NAV_INK = listOf("#1D4ED8", "#B45309", "#6D28D9")
        val NAV_INK_DARK = listOf("#7DB8FF", "#FFC663", "#C4B1FF")
    }
}
