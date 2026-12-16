package com.linguaflow.app.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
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
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.common.DoubleTapGuard
import com.linguaflow.app.ui.common.IdleVoiceHintController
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
import com.linguaflow.app.ui.visual.RobotMascotView
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import com.linguaflow.app.ui.visual.SmartVisualCardView
import com.linguaflow.app.ui.visual.StarFlightOverlayView
import com.linguaflow.app.ui.visual.StorybookSkyView
import com.linguaflow.app.ui.visual.TreasureQuestBarView
import com.linguaflow.app.widget.WordOfDayWidgetProvider

/**
 * LinguaFlow Kids v6.0.0 — Distraction-Free 3-Tab Focused Kids Architecture:
 * - Tab 0 (Học): Robot Lingua + 1 Giant Green CTA + 3-Step Treasure Chest + 5-Island Stepping-Stone Path
 * - Tab 1 (Chơi): Age-Adaptive Spacious Grid (4 big tiles for 3-6y, 6 tiles for 7-10y+)
 * - Tab 2 (Lingua): Distraction-Free Robot Conversation Buddy + 🐾 Tủ đồ / Thú cưng
 * - Top-Right Padlock 🔒: Hidden Parent Hub (100K+ Dict, 1,000 Lessons, Placement, Audio Bath, 4D Radar, Settings)
 */
class MainActivity : AppCompatActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var skyBgView: StorybookSkyView
    private lateinit var starFlightOverlay: StarFlightOverlayView
    private lateinit var rootLayout: LinearLayout
    private var lastObservedStars = -1
    private lateinit var topBar: LinearLayout
    private lateinit var contentContainer: LinearLayout
    private lateinit var bottomNav: LinearLayout
    private lateinit var btnProfilePill: TextView
    private lateinit var starsPillBox: LinearLayout
    private lateinit var ivStarBadge: KidsUiIconView
    private lateinit var tvStreakPill: TextView
    private lateinit var tvStarsPill: TextView
    private lateinit var btnPetBadge: SmartVisualCardView
    private lateinit var btnParentLock: KidsUiIconView

    private val tabContainers = mutableListOf<LinearLayout>()
    private val tabIcons = mutableListOf<KidsUiIconView>()
    private val tabLabels = mutableListOf<TextView>()

    private var currentTab = 0 // 0=Học, 1=Chơi, 2=Lingua
    private var selectedStage = "3-5"
    private var linguaTopicIdx = 0
    private var linguaTurnIdx = 0
    private var tvHomeSpeechBubble: TextView? = null
    private var homeMascotView: RobotMascotView? = null

    private val tapGuard = DoubleTapGuard(320L)
    private lateinit var idleHint: IdleVoiceHintController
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ExerciseBankRepository.init(this)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)

        idleHint = IdleVoiceHintController(5200L) {
            if (currentTab == 0 && !isFinishing && !isDestroyed) {
                homeMascotView?.bounceCheer()
                tvHomeSpeechBubble?.text = "Bé chạm vào nút xanh để học nhé!"
                if (ProfileManager.getActiveProfile().kidsUiEnabled && ProfileManager.kidVoiceGuideEnabled) {
                    speech.speakKidPromptVi("Bé chạm vào nút xanh để học tiếp nhé!")
                }
            }
        }

        setContentView(R.layout.activity_main)
        skyBgView = findViewById(R.id.storybook_sky_bg)
        starFlightOverlay = findViewById(R.id.star_flight_overlay)
        rootLayout = findViewById(R.id.main_root)
        topBar = findViewById(R.id.top_bar)
        contentContainer = findViewById(R.id.tab_content_container)
        bottomNav = findViewById(R.id.bottom_nav)
        btnProfilePill = findViewById(R.id.btn_profile_pill)
        starsPillBox = findViewById(R.id.stars_pill_box)
        ivStarBadge = findViewById(R.id.iv_star_badge)
        tvStreakPill = findViewById(R.id.tv_streak_pill)
        tvStarsPill = findViewById(R.id.tv_stars_pill)
        btnPetBadge = findViewById(R.id.btn_pet_badge)
        btnParentLock = findViewById(R.id.btn_parent_lock)

        tabContainers.addAll(listOf(findViewById(R.id.tab_learn), findViewById(R.id.tab_play), findViewById(R.id.tab_lingua)))
        tabIcons.addAll(listOf(findViewById(R.id.tab_learn_icon), findViewById(R.id.tab_play_icon), findViewById(R.id.tab_lingua_icon)))
        tabLabels.addAll(listOf(findViewById(R.id.tab_learn_label), findViewById(R.id.tab_play_label), findViewById(R.id.tab_lingua_label)))

        tabContainers.forEachIndexed { idx, box ->
            GlassTouchHelper.attachSpring(box)
            box.setOnClickListener {
                idleHint.cancel()
                GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                currentTab = idx
                postRenderAll()
                if (idx == 2) {
                    val topics = ExerciseBankRepository.getAllAiTalkTopics()
                    val t = topics.getOrNull(linguaTopicIdx % topics.size.coerceAtLeast(1))
                    val tr = t?.turns?.getOrNull(linguaTurnIdx) ?: t?.turns?.firstOrNull()
                    tr?.let { q -> mainHandler.postDelayed({ if (!isFinishing && currentTab == 2) speech.speakEnglish(q.robotEn) }, 260L) }
                }
            }
        }

        // Tapping profile pill lets parents switch profiles safely via Parent Gate
        btnProfilePill.setOnClickListener {
            idleHint.noteUserInteraction()
            ParentGateDialog.requireGate(this, "Đổi hồ sơ") { showProfileSwitcherDialog() }
        }

        GlassTouchHelper.attachSpring(starsPillBox)
        starsPillBox.setOnClickListener {
            idleHint.cancel()
            startActivity(Intent(this, StickerWardrobeActivity::class.java))
        }
        GlassTouchHelper.attachSpring(btnPetBadge)
        btnPetBadge.setOnClickListener {
            idleHint.cancel()
            startActivity(Intent(this, StickerWardrobeActivity::class.java))
        }

        // Discreet Top-Right Padlock -> Hidden Parent Hub!
        GlassTouchHelper.attachSpring(btnParentLock)
        btnParentLock.setOnClickListener {
            idleHint.cancel()
            ParentGateDialog.requireGate(this, "Góc Phụ Huynh") {
                startActivity(Intent(this, ParentHubActivity::class.java))
            }
        }

        (application as? LinguaFlowApp)?.onDatabasesReady {
            mainHandler.post { if (!isFinishing && !isDestroyed) renderAll() }
        }

        syncProfileDefaults()
        renderAll()
    }

    override fun onResume() {
        super.onResume()
        syncProfileDefaults()
        renderAll()
        WordOfDayWidgetProvider.refreshAll(this)
        mainHandler.removeCallbacks(minuteTicker)
        mainHandler.postDelayed(minuteTicker, 60_000L)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 405 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Đã bật Micro! Bé chạm nút 'Nói với Lingua' để nói nhé!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPause() {
        super.onPause()
        idleHint.cancel()
        mainHandler.removeCallbacks(minuteTicker)
        speech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        idleHint.cancel()
        speech.release()
    }

    private fun postRenderAll() {
        contentContainer.post { if (!isFinishing && !isDestroyed) renderAll() }
    }

    private fun syncProfileDefaults() {
        val p = ProfileManager.getActiveProfile()
        selectedStage = when {
            p.placementStage.isNotBlank() -> p.placementStage
            p.ageGroup == "4-6" || p.ageGroup == "3-5" -> "3-5"
            p.ageGroup == "5-7" -> "5-7"
            p.ageGroup == "7-10" -> "7-10"
            else -> "10-12"
        }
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
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        topBar.setBackgroundColor(Color.TRANSPARENT)
        bottomNav.setBackgroundColor(palette.navBarBg)

        btnProfilePill.text = "${p.avatarEmoji} ${p.name}"
        btnProfilePill.setTextColor(palette.textPrimary)

        val streak = ProfileManager.getStreak(p).coerceAtLeast(1)
        tvStreakPill.text = "🔥 $streak"
        tvStreakPill.background = GlassThemeEngine.candyCard(6, palette, density, 16f)
        tvStreakPill.setTextColor(GlassThemeEngine.candyPalette(6, palette.isDark).titleInk)

        starsPillBox.background = GlassThemeEngine.candyCard(2, palette, density, 16f)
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
        val petArt = when (p.selectedPetId) { "moon_rabbit" -> "ART:rabbit"; "green_dino" -> "ART:dinosaur"; else -> "ART:cat" }
        btnPetBadge.bindSpec(petArt, "🐱", palette.isDark)

        // Subtle, discreet grey-gold padlock so kids don't tap it accidentally
        val lockBg = if (palette.isDark) Color.parseColor("#334155") else Color.parseColor("#E2E8F0")
        val lockFg = if (palette.isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#64748B")
        btnParentLock.setIcon("lock", lockBg, lockFg, showBadge = true)

        // 3 Focused Bottom Tabs (Học · Chơi · Lingua)
        val navIconNames = listOf("book", "play", "ai_robot")
        val navColors = listOf("#3B82F6", "#F59E0B", "#8B5CF6")
        val navTexts = listOf("Học", "Chơi", "Lingua")
        val navPastelIdx = listOf(0, 2, 4)

        tabContainers.forEachIndexed { idx, box ->
            val sel = idx == currentTab
            val badgeCol = Color.parseColor(navColors[idx])
            box.background = if (sel) GlassThemeEngine.candyCard(navPastelIdx[idx], palette, density, 18f) else null
            tabIcons[idx].setIcon(
                navIconNames[idx],
                badgeBg = if (sel) badgeCol else Color.parseColor(if (palette.isDark) "#334155" else "#E2E8F0"),
                fgColor = if (sel) Color.WHITE else Color.parseColor(if (palette.isDark) "#CBD5E1" else "#64748B"),
                showBadge = true
            )
            tabLabels[idx].text = navTexts[idx]
            tabLabels[idx].setTextColor(
                if (sel) GlassThemeEngine.candyPalette(navPastelIdx[idx], palette.isDark).titleInk else palette.textSecondary
            )
        }

        contentContainer.removeAllViews()

        // Bedtime Lock (21:00 - 06:30) or Daily Screen Cap Sleeping Screen
        if (ProfileManager.isBedtimeLockedNow() || ProfileManager.isDailyScreenCapReached(p)) {
            renderSleepLockScreen(palette, ProfileManager.isBedtimeLockedNow())
            return
        }

        // First-Run Smooth DB Unpack Banner
        val app = application as? LinguaFlowApp
        if (app != null && !app.databasesUnpacked) {
            val setupCard = makeGlassCard(palette)
            setupCard.addView(makeTitle("Đang chuẩn bị bài học & tranh vẽ 2.5D...", palette, 15f))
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
    // TAB 0: ULTRA-FOCUSED LEARN HOME (1 GIANT GREEN BUTTON + 3-STEP CHEST + 5 ISLANDS)
    // =========================================================================
    private fun buildLearnTab(palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        val nextLesson = KidsTopicCatalog.nextUncompletedLesson(p.completedLessons, p.ageGroup)
            ?: ProfileManager.nextRecommendedLesson(p)

        // 1. Open-Sky Floating Hero (Matches Sketch 1: Robot & Giant Green CTA float right over bg_home_sky!)
        val heroCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(4), dp(4), dp(4), dp(6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }

        val heroTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }

        val mascot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(108), dp(118)).apply { marginEnd = dp(10) }
            setAccessory(p.equippedAccessory)
            setRobotColor(p.robotColorId)
        }
        homeMascotView = mascot
        heroTop.addView(mascot)

        val rightCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val bubble = TextView(this).apply {
            text = "Bài tiếp: ${nextLesson.vi}"
            textSize = 14f; setTypeface(null, Typeface.BOLD)
            setTextColor(GlassThemeEngine.candyPalette(0, palette.isDark).titleInk)
            maxLines = 1
            setPadding(dp(2), 0, 0, dp(6))
        }
        tvHomeSpeechBubble = bubble
        rightCol.addView(bubble)

        mascot.setOnClickListener {
            idleHint.noteUserInteraction()
            mascot.bounceCheer()
            val cheers = listOf("Let's learn together!" to "Học cùng tớ nhé!", "You can do it!" to "Bé làm được mà!", "Great job!" to "Bé giỏi quá!")
            val (en, vi) = cheers.random()
            bubble.text = vi
            GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
            speech.speakEnglish(en)
        }

        val btnStart = TextView(this).apply {
            text = "Học tiếp ▶"
            textSize = 18.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 20f)
            setPadding(dp(16), dp(13), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                if (!tapGuard.allow()) return@setOnClickListener
                idleHint.cancel()
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                openLesson(nextLesson.id)
            }
        }
        rightCol.addView(btnStart)
        heroTop.addView(rightCol)
        heroCard.addView(heroTop)

        // 3-Step Golden Star Progress Track + 2.5D Wooden Treasure Chest (Matches Sketch 1!)
        val chestCard = FrameLayout(this).apply {
            background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(6), dp(4), dp(6), dp(6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(76))
        }
        val questBar = TreasureQuestBarView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            bind(p.dailyQuestDone, p.dailyChestClaimed, palette.isDark)
            onStepTapped = { stepIdx ->
                idleHint.noteUserInteraction()
                when (stepIdx) {
                    0 -> { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); openLesson(nextLesson.id) }
                    1 -> { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); currentTab = 1; postRenderAll() }
                    2 -> { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); currentTab = 2; postRenderAll() }
                    else -> {
                        val (ok, msg) = ProfileManager.claimDailyTreasureChest()
                        GlassSoundSynth.play(if (ok) GlassSoundSynth.Kind.FANFARE else GlassSoundSynth.Kind.TICK)
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                        if (ok) postRenderAll()
                    }
                }
            }
        }
        chestCard.addView(questBar)
        heroCard.addView(chestCard)
        contentContainer.addView(heroCard)

        // Arm 5-second Idle Voice Hint pulsing the giant green CTA!
        idleHint.arm(btnStart)

        // 2. Daily 3D Lucky Wheel Pill Banner + 6 Tactile 3D Pop-Out Topic Blocks!
        val wheelBanner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.candyCard(2, palette, density, 18f)
            setPadding(dp(12), dp(8), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                if (!tapGuard.allow()) return@setOnClickListener
                idleHint.cancel()
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                startActivity(Intent(this@MainActivity, LuckyWheelActivity::class.java))
            }
        }
        wheelBanner.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { marginEnd = dp(10) }
            bindSpec("ART:treasure", "🎡", false)
        })
        wheelBanner.addView(TextView(this).apply {
            text = if (p.lastLuckyWheelDate == ProfileManager.todayKey()) "Vòng Quay Kho Báu 3D · Quay thêm! 🎡" else "🎁 Vòng Quay Kho Báu 3D Hằng Ngày (Miễn phí!)"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#78350F"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        wheelBanner.addView(TextView(this).apply {
            text = "Quay ▶"; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = GlassThemeEngine.warmButton(density, 12f)
            setPadding(dp(10), dp(5), dp(10), dp(6))
        })
        contentContainer.addView(wheelBanner)

        contentContainer.clipChildren = false
        contentContainer.clipToPadding = false

        KidsTopicCatalog.clusters.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                clipChildren = false
                clipToPadding = false
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(13) }
            }
            pair.forEachIndexed { idx, cl ->
                val candy = GlassThemeEngine.candyPalette(cl.colorIndex, palette.isDark)
                val doneInCluster = cl.lessonIds.count { p.completedLessons.contains(it) }
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                    clipChildren = false
                    clipToPadding = false
                    background = GlassThemeEngine.candyCard(cl.colorIndex, palette, density, 24f)
                    setPadding(dp(10), dp(10), dp(10), dp(15))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (idx == 0 && pair.size == 2) marginEnd = dp(10)
                    }
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener {
                        if (!tapGuard.allow()) return@setOnClickListener
                        idleHint.cancel()
                        GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                        startActivity(Intent(this@MainActivity, TopicMapActivity::class.java).putExtra("cluster_id", cl.id))
                    }
                }
                tile.addView(SmartVisualCardView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(108), dp(108)).apply {
                        topMargin = -dp(6)
                        bottomMargin = dp(6)
                    }
                    bindSpec("ART:${cl.coverArtKey}", "🌟", palette.isDark)
                })
                tile.addView(TextView(this).apply {
                    text = cl.titleVi; textSize = 14.5f; setTypeface(null, Typeface.BOLD)
                    setTextColor(candy.titleInk); gravity = Gravity.CENTER; maxLines = 1
                })
                tile.addView(TextView(this).apply {
                    text = "$doneInCluster/${cl.lessonIds.size} bài ⭐"
                    textSize = 12f; setTypeface(null, Typeface.BOLD)
                    setTextColor(candy.badgeBg); gravity = Gravity.CENTER; setPadding(0, dp(2), 0, 0)
                })
                row.addView(tile)
            }
            contentContainer.addView(row)
        }
    }

    // =========================================================================
    // TAB 1: FOCUSED KIDS PLAYLAND (4 BIG TILES FOR 3–6y, 6 TILES FOR 7–10y+)
    // =========================================================================
    private fun buildPlayTab(palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        val nextLesson = KidsTopicCatalog.nextUncompletedLesson(p.completedLessons, p.ageGroup)
            ?: ProfileManager.nextRecommendedLesson(p)
        val isOlderKid = p.ageGroup == "7-10" || p.ageGroup == "basic" || selectedStage in listOf("7-10", "10-12")

        // Clean Cloud-Style Title
        contentContainer.addView(TextView(this).apply {
            text = "Chơi mà học"
            textSize = 22f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(palette.textPrimary)
            background = GlassThemeEngine.glassCard(palette, density, 24f)
            setPadding(dp(24), dp(10), dp(24), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(4); bottomMargin = dp(16)
            }
        })

        fun addPlayRow(
            ic1: String, c1: Int, t1: String, a1: () -> Unit,
            ic2: String, c2: Int, t2: String, a2: () -> Unit
        ) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
            }
            row.addView(makeBigPlayTile(ic1, c1, t1, palette, a1))
            row.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(14), 1) })
            row.addView(makeBigPlayTile(ic2, c2, t2, palette, a2))
            contentContainer.addView(row)
        }

        // Core 4 Spacious 3D Pastel Tiles (Ages 3-6 & Everyone)
        addPlayRow(
            "bubble", 0, "Bong bóng", {
                startActivity(Intent(this, BubblePopActivity::class.java).putExtra("lesson_id", nextLesson.id))
            },
            "memory", 1, "Lật tranh", {
                startActivity(Intent(this, MemoryFlipActivity::class.java).putExtra("lesson_id", nextLesson.id))
            }
        )
        addPlayRow(
            "trace", 2, "Tập tô A–Z", {
                startActivity(Intent(this, LetterTracingActivity::class.java))
            },
            "story", 3, "Truyện tranh", {
                showStoryPickerDialog()
            }
        )

        // New Active Play Rows: Sing-Along Rhymes + Indoor Treasure Hunt + Lingua Says + 3D Lucky Wheel!
        addPlayRow(
            "sing", 4, "Hát & Vè 🎶", {
                startActivity(Intent(this, SingAlongActivity::class.java))
            },
            "hunt", 6, "Săn Kho Báu 🔍", {
                startActivity(Intent(this, TreasureHuntActivity::class.java))
            }
        )
        addPlayRow(
            "ai_robot", 0, "Lingua Says! 🗣️", {
                startActivity(Intent(this, LinguaSaysActivity::class.java))
            },
            "trophy", 2, "Vòng Quay 3D 🎡", {
                startActivity(Intent(this, LuckyWheelActivity::class.java))
            }
        )

        // Adaptive +2 Tiles for Older Kids (Ages 7–10+)
        if (isOlderKid) {
            addPlayRow(
                "cvc", 5, "Ghép vần CVC", {
                    startActivity(Intent(this, CvcBlendingActivity::class.java))
                },
                "battle", 7, "Thi cùng Bố Mẹ", {
                    startActivity(Intent(this, SplitBattleActivity::class.java))
                }
            )
        }

        // Interactive Touch Mini-Labs Banner (Số & Pha màu · Cơ thể bé · Bầu trời & 12 Tháng)
        val labCard = makeGlassCard(palette)
        labCard.addView(makeTitle("Phòng Lab Chạm Tương Tác ✨", palette, 16f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8)) })
        val labRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        listOf(
            Triple("count_color", "Đếm & Màu", 2),
            Triple("body_touch", "Cơ thể bé", 1),
            Triple("time_sky", "Thứ & Tháng", 4)
        ).forEachIndexed { idx, (lid, lbl, cIdx) ->
            val candy = GlassThemeEngine.candyPalette(cIdx, palette.isDark)
            labRow.addView(TextView(this).apply {
                text = lbl; textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(candy.titleInk)
                background = GlassThemeEngine.candyCard(cIdx, palette, density, 14f); setPadding(dp(6), dp(12), dp(6), dp(14))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 2) marginEnd = dp(6) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (!tapGuard.allow()) return@setOnClickListener
                    GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                    startActivity(Intent(this@MainActivity, InteractiveMiniLabActivity::class.java).putExtra("lab_id", lid))
                }
            })
        }
        labCard.addView(labRow)
        contentContainer.addView(labCard)
    }

    private fun makeBigPlayTile(icon: String, colorIdx: Int, label: String, palette: GlassThemeEngine.Palette, onClick: () -> Unit): LinearLayout {
        val candy = GlassThemeEngine.candyPalette(colorIdx, palette.isDark)
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = GlassThemeEngine.candyCard(colorIdx, palette, density, 24f)
            setPadding(dp(12), dp(22), dp(12), dp(22))
            layoutParams = LinearLayout.LayoutParams(0, dp(168), 1f)
            GlassTouchHelper.attachSpring(this)
            addView(KidsUiIconView(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)).apply { bottomMargin = dp(12) }
                setIcon(icon, candy.badgeBg, Color.WHITE, showBadge = true)
            })
            addView(TextView(this@MainActivity).apply {
                text = label; textSize = 17f; setTypeface(null, Typeface.BOLD)
                setTextColor(candy.titleInk); gravity = Gravity.CENTER
            })
            setOnClickListener {
                if (!tapGuard.allow()) return@setOnClickListener
                GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                onClick()
            }
        }
    }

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
        headRow.addView(makeTitle("Nói cùng Lingua", palette, 19f).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        headRow.addView(TextView(this).apply {
            text = "🐾 Tủ đồ 3D"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = GlassThemeEngine.pinkButton(density, 16f)
            setPadding(dp(14), dp(8), dp(14), dp(10))
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                startActivity(Intent(this@MainActivity, StickerWardrobeActivity::class.java))
            }
        })
        contentContainer.addView(headRow)

        // 2. 4 Topic Selector Pills (Thú cưng · Đồ ăn · Vũ trụ · Trường học)
        val chipRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        listOf("Thú cưng", "Đồ ăn", "Vũ trụ", "Trường học").forEachIndexed { idx, lbl ->
            if (idx < topics.size) {
                val sel = (linguaTopicIdx % topics.size) == idx
                chipRow.addView(TextView(this).apply {
                    text = lbl; textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; maxLines = 1
                    setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                    background = GlassThemeEngine.chipBg(palette, sel, density)
                    setPadding(dp(4), dp(8), dp(4), dp(10))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 3) marginEnd = dp(6) }
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener {
                        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                        linguaTopicIdx = idx; linguaTurnIdx = 0
                        postRenderAll()
                        topics[idx].turns.firstOrNull()?.let { firstTurn ->
                            mainHandler.postDelayed({ if (!isFinishing && currentTab == 2) speech.speakEnglish(firstTurn.robotEn) }, 220L)
                        }
                    }
                })
            }
        }
        contentContainer.addView(chipRow)

        // 3. Full-Width Pointer Speech Bubble ABOVE the 3D Robot (Zero Squished Text!)
        var tvRobotEnRef: TextView? = null
        var tvRobotViRef: TextView? = null
        var mascotRef: RobotMascotView? = null

        val speechCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = SpeechBubbleDrawable(Color.WHITE, Color.parseColor("#93C5FD"), 18f * density, tailOnLeft = false)
            setPadding(dp(16), dp(12), dp(16), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { speech.speakEnglish(turn.robotEn) }
        }
        val tvEn = TextView(this).apply {
            text = turn.robotEn; textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1E3A8A")); gravity = Gravity.CENTER
        }
        val tvVi = TextView(this).apply {
            text = "(${turn.robotVi})"; textSize = 13f; setTextColor(Color.parseColor("#475569")); gravity = Gravity.CENTER; setPadding(0, dp(3), 0, dp(4))
        }
        tvRobotEnRef = tvEn
        tvRobotViRef = tvVi
        speechCol.addView(tvEn)
        speechCol.addView(tvVi)
        speechCol.addView(TextView(this).apply {
            text = "🔊 Chạm để nghe Lingua nói"; textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#2563EB")); gravity = Gravity.CENTER
        })
        contentContainer.addView(speechCol)

        val stageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }

        val mascot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(148), dp(160)).apply { marginEnd = dp(12) }
            setAccessory(p.equippedAccessory)
            setRobotColor(p.robotColorId)
            setShowPedestal(true)
            setMood(RobotMascotView.Mood.LISTENING)
        }
        mascot.onBodyTickled = {
            GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
            tvRobotEnRef?.text = "Hehe! That tickles!"
            tvRobotViRef?.text = "(Hi hi! Nhột quá đi mất!)"
            speech.speakEnglish("Hehe! That tickles!")
        }
        mascot.onHandHighFive = {
            GlassSoundSynth.play(GlassSoundSynth.Kind.BADGE)
            tvRobotEnRef?.text = "High five! Great job!"
            tvRobotViRef?.text = "(Đập tay nào! Bé giỏi quá!)"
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
            layoutParams = LinearLayout.LayoutParams(dp(122), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        fun makeBubblePill(label: String, cIdx: Int, onTap: () -> Unit) = TextView(this).apply {
            text = label; textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(GlassThemeEngine.candyPalette(cIdx, palette.isDark).titleInk)
            background = GlassThemeEngine.candyCard(cIdx, palette, density, 16f)
            setPadding(dp(10), dp(9), dp(10), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { onTap() }
        }
        actionCol.addView(makeBubblePill("Cù lét 😄", 2) {
            mascotRef?.triggerTickle()
            GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
            tvRobotEnRef?.text = "Hehe! That tickles!"
            tvRobotViRef?.text = "(Hi hi! Nhột quá đi mất!)"
            speech.speakEnglish("Hehe! That tickles!")
        })
        actionCol.addView(makeBubblePill("Đập tay ✋", 1) {
            mascotRef?.triggerHighFive()
            GlassSoundSynth.play(GlassSoundSynth.Kind.BADGE)
            tvRobotEnRef?.text = "High five! You're awesome!"
            tvRobotViRef?.text = "(Đập tay nào! Bé siêu đỉnh!)"
            speech.speakEnglish("High five! You're awesome!")
        })
        actionCol.addView(makeBubblePill("Đố vui 🎲", 4) {
            mascotRef?.bounceCheer()
            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
            val riddles = listOf(
                Triple("What says 'Meow'?", "(Con gì kêu 'Meo meo'?)", "A cat!"),
                Triple("What color is a banana?", "(Quả chuối màu gì nhỉ?)", "Yellow!"),
                Triple("What flies in space?", "(Cái gì bay vào vũ trụ?)", "A rocket!"),
                Triple("What says 'Woof woof'?", "(Con gì sủa 'Gâu gâu'?)", "A dog!")
            )
            val (qEn, qVi, ans) = riddles.random()
            tvRobotEnRef?.text = "$qEn → $ans"
            tvRobotViRef?.text = qVi
            speech.speakEnglish("$qEn ... $ans")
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
                background = GlassThemeEngine.candyCard(idx, palette, density, 20f)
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
                layoutParams = LinearLayout.LayoutParams(dp(74), dp(74)).apply { bottomMargin = dp(6) }
                bindSpec(hint.visualSpec, "💬", false)
            })
            card.addView(TextView(this).apply {
                text = hint.en; textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(candy.titleInk); maxLines = 2
            })
            ansRow.addView(card)
        }
        contentContainer.addView(ansRow)

        // 5. Giant Tactile 3D Green Mic Button + Voice Echo Buddy Option!
        val micBtn = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = GlassThemeEngine.greenButton(density, 22f)
            setPadding(dp(16), dp(14), dp(16), dp(17))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this@MainActivity, arrayOf(Manifest.permission.RECORD_AUDIO), 405)
                    return@setOnClickListener
                }
                mascot.setMood(RobotMascotView.Mood.LISTENING)
                speech.startListening(
                    onStart = { Toast.makeText(this@MainActivity, "🎤 Robot Lingua đang nghe bé nói...", Toast.LENGTH_SHORT).show() },
                    onResult = { spoken ->
                        mascot.bounceCheer()
                        onLinguaReply(spoken, topics.size, topic.turns.size)
                    },
                    onError = { err ->
                        mascot.setMood(RobotMascotView.Mood.HAPPY)
                        Toast.makeText(this@MainActivity, err, Toast.LENGTH_SHORT).show()
                    },
                    onEnd = {}
                )
            }
        }
        micBtn.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(26)).apply { marginEnd = dp(8) }
            setIcon("mic", Color.TRANSPARENT, Color.WHITE, false)
        })
        micBtn.addView(TextView(this).apply {
            text = "Giữ để nói với Lingua 🎤"; textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
        })
        contentContainer.addView(micBtn)

        // Voice Echo Buddy Button
        contentContainer.addView(TextView(this).apply {
            text = "🤖 Nhại giọng vui cùng Lingua (Thu 3s & Nhại giọng Robot)"
            textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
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
                    onStart = { Toast.makeText(this@MainActivity, "🎙️ Bé nói câu gì đó đi nào (3 giây)...", Toast.LENGTH_SHORT).show() },
                    onFinished = { ok ->
                        if (ok) {
                            mascot.triggerTickle()
                            Toast.makeText(this@MainActivity, "🤖 Lingua nhại lại giọng bé nè!", Toast.LENGTH_SHORT).show()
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
                text = "Trò chuyện AI mở rộng (Gemini) ✨"
                textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(palette.accentEnd); setPadding(dp(12), dp(10), dp(12), dp(4))
                setOnClickListener { startActivity(Intent(this@MainActivity, AiTalkActivity::class.java)) }
            })
        }
    }

    private fun onLinguaReply(replyEn: String, totalTopics: Int, totalTurns: Int) {
        GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2)
        speech.speakEnglish(replyEn)
        ProfileManager.markDailyQuestStep(2) // Step 3 (3. Lingua) on Daily Treasure Chest!
        ProfileManager.recordSkillProgress(speak = 3)
        ProfileManager.addXp(10)

        linguaTurnIdx++
        if (linguaTurnIdx >= totalTurns) {
            linguaTurnIdx = 0
            linguaTopicIdx = (linguaTopicIdx + 1) % totalTopics.coerceAtLeast(1)
            val p = ProfileManager.getActiveProfile()
            p.starsBank += 2; p.petXp += 10; ProfileManager.save()
            GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
            Toast.makeText(this, "Tuyệt vời quá! Bé nói tiếng Anh thật giỏi (+2 ⭐)", Toast.LENGTH_SHORT).show()
        }
        mainHandler.postDelayed({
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
        val desc = if (isBedtime) "Đến giờ đi ngủ (${ProfileManager.bedtimeStartHour}:00 – ${ProfileManager.bedtimeEndHour}:30). Bé có thể nghe 'Tắm Tiếng Anh' dịu nhẹ tự động tắt nhé!"
        else "Đôi mắt bé cần nghỉ ngơi! Hẹn gặp bé ngày mai để mở thêm rương kho báu nhé!"
        card.addView(TextView(this).apply { text = title; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(6)) })
        card.addView(TextView(this).apply { text = desc; textSize = 14.5f; setTextColor(Color.parseColor("#CBD5E1")); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(16)) })
        card.addView(TextView(this).apply {
            text = "Nghe 'Tắm Tiếng Anh' ru ngủ"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.accentButton(palette, density, 18f); setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { startActivity(Intent(this@MainActivity, AudioBathActivity::class.java)) }
        })
        card.addView(TextView(this).apply {
            text = "Phụ huynh mở khóa thêm hôm nay"; textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.parseColor("#93C5FD"))
            setPadding(dp(12), dp(16), dp(12), dp(6))
            setOnClickListener {
                ParentGateDialog.requireGate(this@MainActivity, "Mở khóa thời gian học") {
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
        val items = list.map { p -> "${if (p.id == activeId) "✓ " else ""}${p.avatarEmoji} ${p.name}" to "Level ${p.level} · ${p.starsBank} sao · ${p.completedLessons.size}/${LessonsDatabase.getTotalLessonCount(this)} bài" }
        StorybookDialog.showListPicker(
            this, "Chọn hồ sơ học viên", "home", "#3B82F6", items,
            extraActionLabel = "🔒 Góc Phụ Huynh",
            onExtraAction = {
                ParentGateDialog.requireGate(this, "Góc Phụ Huynh") {
                    startActivity(Intent(this, ParentHubActivity::class.java))
                }
            }
        ) { which ->
            ProfileManager.switchProfile(list[which].id)
            syncProfileDefaults()
            postRenderAll()
        }
    }

    private fun showStoryPickerDialog() {
        val stories = ExerciseBankRepository.getAllStories()
        val items = stories.mapIndexed { idx, s -> "${idx + 1}. ${s.title}" to s.vi }
        StorybookDialog.showListPicker(this, "Chọn truyện tranh cho bé", "story", "#EC4899", items) { which ->
            ProfileManager.markDailyQuestStep(1) // Step 2 (2. Chơi)
            startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.STORY_COMP.id).putExtra("story_id", stories[which].id))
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
}
