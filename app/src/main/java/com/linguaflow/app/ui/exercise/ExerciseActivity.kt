package com.linguaflow.app.ui.exercise

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.CountDownTimer
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.engine.SpeechDiffEvaluator
import com.linguaflow.app.core.model.Lesson
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import android.animation.ObjectAnimator
import android.widget.FrameLayout
import com.linguaflow.app.ui.common.DoubleTapGuard
import com.linguaflow.app.ui.common.IdleVoiceHintController
import com.linguaflow.app.ui.visual.ConfettiOverlayView
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.SmartVisualCardView

class ExerciseActivity : AppCompatActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout

    private var lesson: Lesson? = null
    private var activeStory: ExerciseBankRepository.MiniStory? = null
    private var showStoryVi = true
    private var readingStoryStage = false
    private var resultAwarded = false
    private var mode: ExerciseEngine.Mode = ExerciseEngine.Mode.MIX
    private var pathGroup: String = "4-6"
    private var questions: List<ExerciseEngine.Question> = emptyList()
    private var qIndex = 0
    private var score = 0
    private var combo = 0
    private var answered: Boolean? = null
    private var feedbackText = ""
    private var spellBuilt = mutableListOf<Int>()
    private var sentenceBuilt = mutableListOf<Int>()
    private var seqBuilt = mutableListOf<Int>()
    private var gentleDismissed = mutableSetOf<String>()
    private var gentleRetryActive = false
    private val tapGuard = DoubleTapGuard(320L)
    private var idleHint: IdleVoiceHintController? = null
    private var guidedMode = false
    private val speechDelayHandler = Handler(Looper.getMainLooper())
    private var matchSelectedLeft = -1
    private val matchDoneSet = mutableSetOf<String>()
    private var matchMistakes = 0
    private var speedTimer: CountDownTimer? = null
    private var speedBarRef: ProgressBar? = null
    private var speedLabelRef: TextView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ExerciseBankRepository.init(this)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }

        val modeId = intent.getStringExtra("mode") ?: ExerciseEngine.Mode.MIX.id
        mode = ExerciseEngine.Mode.entries.firstOrNull { it.id == modeId } ?: ExerciseEngine.Mode.MIX
        pathGroup = intent.getStringExtra("group") ?: ProfileManager.getActiveProfile().ageGroup

        guidedMode = intent.getBooleanExtra("guided", false)
        idleHint = IdleVoiceHintController(5200L) {
            if (!isFinishing && !isDestroyed && answered == null && qIndex < questions.size) {
                val q = questions[qIndex]
                if (ProfileManager.getActiveProfile().kidsUiEnabled && ProfileManager.kidVoiceGuideEnabled) {
                    speech.speakKidPromptViThenEnglish(
                        viText = "Bé nghe lại rồi chạm vào bức tranh nhé!",
                        enText = q.target.en,
                        slowEnglish = true,
                        pauseAfterViMs = 340L
                    )
                } else {
                    speech.speakSlowTurtle(q.target.en)
                }
            }
        }
        initSessionData()
        render()
    }

    private fun initSessionData() {
        qIndex = 0; score = 0; combo = 0; readingStoryStage = false; resultAwarded = false
        when (mode) {
            ExerciseEngine.Mode.PATHTEST -> {
                questions = ExerciseEngine.buildPathTest(CurriculumRepository.getLessonsByGroup(pathGroup))
            }
            ExerciseEngine.Mode.PHONICS_AZ -> {
                questions = ExerciseEngine.buildPhonicsSession(12)
            }
            ExerciseEngine.Mode.COUNT_COLOR -> {
                questions = ExerciseEngine.buildCountColorSession(10)
            }
            ExerciseEngine.Mode.CATEGORY_SORT -> {
                val packId = intent.getStringExtra("pack_id")
                questions = ExerciseEngine.buildCategorySortSession(12, packId)
            }
            ExerciseEngine.Mode.MEGA_MIX -> {
                questions = ExerciseEngine.buildMegaArena(pathGroup, CurriculumRepository.getAllLessons())
            }
            ExerciseEngine.Mode.PREPOSITION -> { questions = ExerciseEngine.buildPrepositionSession(10) }
            ExerciseEngine.Mode.STORY_SEQ -> { questions = ExerciseEngine.buildStorySeqSession(6) }
            ExerciseEngine.Mode.HOMEWORK -> { questions = ExerciseEngine.buildHomeworkSession(ProfileManager.parentHomeworkWords) }
            ExerciseEngine.Mode.STORY_COMP -> {
                val sid = intent.getStringExtra("story_id")
                activeStory = (if (!sid.isNullOrBlank()) ExerciseBankRepository.getStory(sid) else null)
                    ?: ExerciseBankRepository.getStoriesForGroup(pathGroup).randomOrNull()
                    ?: ExerciseBankRepository.getAllStories().firstOrNull()
                if (activeStory != null) {
                    readingStoryStage = true
                    questions = ExerciseEngine.buildStorySession(activeStory!!)
                }
            }
            else -> {
                val lid = intent.getStringExtra("lesson_id") ?: "animals"
                lesson = LessonsDatabase.getLessonById(this, lid) ?: CurriculumRepository.getLesson(lid) ?: CurriculumRepository.getAllLessons().first()
                questions = ExerciseEngine.buildSession(lesson!!, mode)
            }
        }
        if (!readingStoryStage) startQuestionState()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 402 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Đã bật Micro! Bé chạm 'Bấm để nói' để đọc từ nhé!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPause() {
        super.onPause()
        idleHint?.cancel()
        speechDelayHandler.removeCallbacksAndMessages(null)
        speech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        idleHint?.cancel()
        speechDelayHandler.removeCallbacksAndMessages(null)
        speedTimer?.cancel()
        speech.release()
    }

    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun startQuestionState() {
        speedTimer?.cancel()
        idleHint?.cancel()
        speechDelayHandler.removeCallbacksAndMessages(null)
        speech.stopSpeaking()
        answered = null; feedbackText = ""; spellBuilt.clear(); sentenceBuilt.clear(); seqBuilt.clear()
        gentleDismissed.clear(); gentleRetryActive = false
        matchSelectedLeft = -1; matchDoneSet.clear(); matchMistakes = 0

        val q = questions.getOrNull(qIndex) ?: return
        val p = ProfileManager.getActiveProfile()
        when (q.kind) {
            ExerciseEngine.QKind.LISTEN, ExerciseEngine.QKind.DICTATION -> {
                val toSpeak = if (q.kind == ExerciseEngine.QKind.DICTATION) q.fullSentence else q.target.en
                speechDelayHandler.postDelayed({ if (!isFinishing && !isDestroyed && answered == null) speech.speakEnglish(toSpeak) }, 320L)
            }
            ExerciseEngine.QKind.PHONICS_AZ -> {
                speechDelayHandler.postDelayed({ if (!isFinishing && !isDestroyed && answered == null) speech.speakEnglish(q.target.en) }, 260L)
            }
            ExerciseEngine.QKind.PIC -> {
                if (p.kidsUiEnabled) speechDelayHandler.postDelayed({
                    if (!isFinishing && !isDestroyed && answered == null) speech.speakKidPromptVi("Bé hãy chọn từ đúng với hình nhé!")
                }, 220L)
            }
            ExerciseEngine.QKind.ODD_ONE_OUT -> {
                if (p.kidsUiEnabled) speechDelayHandler.postDelayed({
                    if (!isFinishing && !isDestroyed && answered == null) speech.speakKidPromptVi("Bé tìm một hình khác loại nhé!")
                }, 220L)
            }
            else -> {}
        }
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply {
            text = mode.titleVi
            setTextColor(palette.textPrimary)
        }

        container.removeAllViews()
        if (readingStoryStage && activeStory != null) {
            renderStoryReader(activeStory!!, palette)
            return
        }
        if (questions.isEmpty()) {
            container.addView(makeCard(palette).apply { addView(makeTitle("Chưa đủ dữ liệu cho dạng bài này.", palette, 16f)) })
            return
        }
        if (qIndex >= questions.size) {
            renderResultScreen(palette); return
        }

        val q = questions[qIndex]
        val card = makeCard(palette)

        val pRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val pb = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = questions.size; progress = qIndex + if (answered != null) 1 else 0
            layoutParams = LinearLayout.LayoutParams(0, dp(9), 1f)
        }
        pRow.addView(pb)
        pRow.addView(makeSub("  Câu ${qIndex + 1}/${questions.size}", palette, 13f))
        if (combo >= 2) {
            pRow.addView(TextView(this).apply {
                text = "🔥 Combo x$combo!"
                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = GlassThemeEngine.warmButton(density, 14f)
                setPadding(dp(10), dp(4), dp(10), dp(5))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) }
            })
        }
        card.addView(pRow)

        if (mode == ExerciseEngine.Mode.SPEED && answered == null) {
            val spRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            }
            speedBarRef = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 8000; progress = 8000; layoutParams = LinearLayout.LayoutParams(0, dp(8), 1f)
            }
            speedLabelRef = makeTitle(" 8s", palette, 14f)
            spRow.addView(speedBarRef); spRow.addView(speedLabelRef)
            card.addView(spRow)
            startSpeedCountdown()
        }

        when (q.kind) {
            ExerciseEngine.QKind.PIC -> renderPicQuestion(card, q, palette)
            ExerciseEngine.QKind.SITUATION -> renderSituationQuestion(card, q, palette)
            ExerciseEngine.QKind.LISTEN -> renderListenQuestion(card, q, palette)
            ExerciseEngine.QKind.MEAN -> renderMeanQuestion(card, q, palette)
            ExerciseEngine.QKind.TF -> renderTfQuestion(card, q, palette)
            ExerciseEngine.QKind.CLOZE -> renderClozeQuestion(card, q, palette)
            ExerciseEngine.QKind.DICTATION -> renderDictationQuestion(card, q, palette)
            ExerciseEngine.QKind.SPELL -> renderPhonicsSpellQuestion(card, q, palette)
            ExerciseEngine.QKind.SENTENCE_BUILD -> renderSentenceBuildQuestion(card, q, palette)
            ExerciseEngine.QKind.ODD_ONE_OUT -> renderOddOneOutQuestion(card, q, palette)
            ExerciseEngine.QKind.PHONICS_AZ -> renderPhonicsAzQuestion(card, q, palette)
            ExerciseEngine.QKind.COUNT_COLOR -> renderCountColorQuestion(card, q, palette)
            ExerciseEngine.QKind.CATEGORY_SORT -> renderCategorySortQuestion(card, q, palette)
            ExerciseEngine.QKind.STORY_Q -> renderStoryQuizQuestion(card, q, palette)
            ExerciseEngine.QKind.MATCH -> renderMatchQuestion(card, q, palette)
            ExerciseEngine.QKind.SPEAK -> renderSpeakQuestion(card, q, palette)
            ExerciseEngine.QKind.PREPOSITION -> renderPrepositionQuestion(card, q, palette)
            ExerciseEngine.QKind.STORY_SEQ -> renderStorySeqQuestion(card, q, palette)
        }

        if (answered != null) {
            card.addView(TextView(this).apply {
                text = feedbackText; textSize = 15.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (answered == true) palette.successColor else palette.dangerColor)
                setPadding(dp(12), dp(12), dp(12), dp(6))
            })
            card.addView(TextView(this).apply {
                text = if (qIndex + 1 >= questions.size) "Mở quà thôi! 🎁" else "Tiếp theo ▶"
                textSize = 17.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.greenButton(density, 18f)
                setPadding(dp(16), dp(14), dp(16), dp(16))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (!tapGuard.allow()) return@setOnClickListener
                    qIndex++; startQuestionState(); postRender()
                }
            })
        }
        if (answered == true) {
            val wrap = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            val miniBurst = ConfettiOverlayView(this).apply {
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(320))
            }
            wrap.addView(card)
            wrap.addView(miniBurst)
            container.addView(wrap)
            miniBurst.post { miniBurst.burst() }
        } else {
            container.addView(card)
        }

        // Friendly Robot Lingua Cheer Footer (fills lower screen with warmth & joy for kids!)
        val p = ProfileManager.getActiveProfile()
        val cheerCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.candyCard(2, palette, density, 20f)
            setPadding(dp(14), dp(10), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val bot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(68), dp(74))
            setAccessory(p.equippedAccessory)
            setRobotColor(p.robotColorId)
            setShowPedestal(false)
            setMood(when {
                answered == true || combo >= 2 -> RobotMascotView.Mood.STAR_EYES
                gentleRetryActive -> RobotMascotView.Mood.ENCOURAGING
                else -> RobotMascotView.Mood.HAPPY
            })
        }
        val cheerTxt = TextView(this).apply {
            text = when {
                answered == true -> "Giỏi lắm! Bé chọn chuẩn luôn, bấm Tiếp theo nào!"
                gentleRetryActive -> "Nghe chậm lại rồi chọn nhé! Bé sắp tìm ra rồi!"
                answered == false -> "Không sao đâu bé ơi, lần sau sẽ nhớ ngay!"
                combo >= 2 -> "Siêu đỉnh! Bé đang đúng liên tiếp $combo câu rồi!"
                else -> "Nghe kỹ rồi chạm vào bức tranh đúng nhé!"
            }
            textSize = 13.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(GlassThemeEngine.candyPalette(2, palette.isDark).titleInk)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(10) }
        }
        cheerCard.addView(bot); cheerCard.addView(cheerTxt)
        cheerCard.setOnClickListener { bot.bounceCheer(); speech.speakEnglish("You can do it!") }
        container.addView(cheerCard)
    }

    // ===== NEW v2.0: ILLUSTRATED MINI-STORY READER =====
    private fun renderStoryReader(story: ExerciseBankRepository.MiniStory, palette: GlassThemeEngine.Palette) {
        val card = makeCard(palette)
        card.addView(makeSub("📖 TRUYỆN TRANH MINI · ${story.sceneTheme.titleVi.uppercase()}", palette, 11.5f))
        card.addView(makeTitle("${story.title} — ${story.vi}", palette, 19f).apply { setPadding(0, dp(4), 0, dp(10)) })

        // 3 custom Storybook illustrations side by side!
        val artRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        story.artKeys.take(3).forEachIndexed { idx, key ->
            artRow.addView(SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(102), dp(102)).apply { if (idx < 2) marginEnd = dp(8) }
                bindSpec("ART:$key", "📖", palette.isDark)
                setOnClickListener { speech.speakEnglish(key); GlassSoundSynth.play(GlassSoundSynth.Kind.POP) }
            })
        }
        card.addView(artRow)

        val audioRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        val fullStoryEn = story.lines.joinToString(" ") { it.en }
        audioRow.addView(makeSmallBtn("🔊 Nghe cả truyện", palette) { speech.speakEnglish(fullStoryEn) })
        audioRow.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        audioRow.addView(makeSmallBtn("🐢 Nghe chậm", palette) { speech.speakSlowTurtle(fullStoryEn) })
        audioRow.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        audioRow.addView(makeSmallBtn(if (showStoryVi) "👁️ Ẩn dịch" else "👁️ Hiện dịch", palette) {
            showStoryVi = !showStoryVi; postRender()
        })
        card.addView(audioRow)

        story.lines.forEachIndexed { idx, line ->
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GlassThemeEngine.glassCard(palette, density, 14f)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
                setOnClickListener { speech.speakEnglish(line.en); GlassSoundSynth.play(GlassSoundSynth.Kind.TICK) }
            }
            box.addView(makeTitle("${idx + 1}. ${line.en}  🔊", palette, 15.5f))
            if (showStoryVi) box.addView(makeSub(line.vi, palette, 13.5f))
            card.addView(box)
        }

        card.addView(makeAccentBtn("✍️ Trả lời ${story.questions.size} câu hỏi đọc hiểu ➜", palette) {
            readingStoryStage = false
            startQuestionState()
            postRender()
        })
        container.addView(card)
    }

    // ===== NEW v2.0: STORY COMPREHENSION QUESTION =====
    private fun renderStoryQuizQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("📖 ${q.promptEn}", palette))
        card.addView(makeSub(q.promptVi, palette, 14f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8)) })
        card.addView(SmartVisualCardView(this).apply {
            val wide = q.customVisualSpec.startsWith("COUNT_GROUP:") || q.customVisualSpec.startsWith("COLOR_MIX:")
            layoutParams = LinearLayout.LayoutParams(if (wide) dp(240) else dp(136), dp(132)).apply {
                gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(10)
            }
            bindSpec(q.customVisualSpec, "📖", palette.isDark)
        })
        q.textOptions.forEach { opt ->
            val ok = opt.equals(q.textAnswer, ignoreCase = true)
            card.addView(makeOptionBtn(opt, palette, ok) {
                judge(ok, if (ok) "Bé hiểu truyện quá giỏi! 🌟" else "Đáp án đúng là: ${q.textAnswer}")
            })
        }
        if (activeStory != null && answered == null) {
            card.addView(makeSmallBtn("📖 Đọc lại truyện", palette) {
                readingStoryStage = true; postRender()
            }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } })
        }
    }

    // ===== NEW v2.0: PHONICS A-Z INITIAL SOUND =====
    private fun renderPhonicsAzQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("🅰️ ${q.promptVi}", palette))
        card.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(144), dp(144)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(8) }
            bindSpec(q.customVisualSpec, q.target.emoji, palette.isDark)
            setOnClickListener { speech.speakEnglish(q.target.en) }
        })
        val masked = if (answered != null) q.target.en else "_${q.target.en.drop(1)}"
        card.addView(makeTitle("$masked  (${q.target.vi})", palette, 22f).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(6)) })

        val aRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) } }
        aRow.addView(makeSmallBtn("🔊 Nghe từ", palette) { speech.speakEnglish(q.target.en) })
        aRow.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        aRow.addView(makeSmallBtn("🐢 Rùa chậm", palette) { speech.speakSlowTurtle(q.target.en) })
        card.addView(aRow)

        q.textOptions.chunked(2).forEach { pair ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) } }
            pair.forEachIndexed { idx, letter ->
                val isCorrect = letter.equals(q.textAnswer, ignoreCase = true)
                val isVowel = letter.firstOrNull()?.let { ExerciseEngine.isVowel(it) } == true
                val bg = when {
                    answered != null && isCorrect -> GlassThemeEngine.greenButton(density, 16f)
                    isVowel -> GlassThemeEngine.warmButton(density, 16f)
                    else -> GlassThemeEngine.accentButton(palette, density, 16f)
                }
                r.addView(TextView(this).apply {
                    text = "$letter  ${letter.lowercase()}"
                    textSize = 26f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                    background = bg; setPadding(dp(12), dp(18), dp(12), dp(18))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx == 0 && pair.size == 2) marginEnd = dp(10) }
                    isEnabled = answered == null
                    setOnClickListener {
                        judge(isCorrect, if (isCorrect) "Chuẩn Phonics! ${q.textAnswer} is for ${q.target.en}! 🌟" else "Từ ${q.target.en} bắt đầu bằng chữ ${q.textAnswer} nhé!")
                    }
                })
            }
            card.addView(r)
        }
    }

    // ===== NEW v2.0: COUNT & COLOR-MIX VISUAL LAB =====
    private fun renderCountColorQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("🎨 ${q.promptEn}", palette))
        card.addView(makeSub(q.promptVi, palette, 14.5f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8)) })
        val specToDraw = if (answered != null && q.customVisualSpec.startsWith("COLOR_MIX:")) {
            q.customVisualSpec.removeSuffix("|0") + "|1"
        } else q.customVisualSpec

        card.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(260), dp(156)).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(12) }
            bindSpec(specToDraw, "🎨", palette.isDark)
        })
        q.textOptions.chunked(2).forEach { pair ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) } }
            pair.forEachIndexed { idx, opt ->
                val ok = opt.equals(q.textAnswer, ignoreCase = true)
                r.addView(TextView(this).apply {
                    text = opt; textSize = 18f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                    val showGreen = answered != null && ok
                    setTextColor(if (showGreen) Color.WHITE else palette.textPrimary)
                    background = if (showGreen) GlassThemeEngine.greenButton(density, 14f) else GlassThemeEngine.glassCard(palette, density, 14f)
                    setPadding(dp(12), dp(14), dp(12), dp(14))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx == 0 && pair.size == 2) marginEnd = dp(8) }
                    isEnabled = answered == null
                    setOnClickListener {
                        judge(ok, if (ok) "Tuyệt vời! ${q.fullSentence}! 🎉" else "Đáp án đúng là: ${q.textAnswer}")
                    }
                })
            }
            card.addView(r)
        }
    }

    // ===== NEW v2.0: CATEGORY SORT (2 BUCKETS) =====
    private fun renderCategorySortQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("🗂️ ${q.promptVi}", palette))
        card.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(146), dp(146)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(8) }
            bindSpec(q.customVisualSpec, "🗂️", palette.isDark)
            setOnClickListener { speech.speakEnglish(q.target.en) }
        })
        card.addView(makeTitle("${q.target.en}  (${q.target.vi})", palette, 21f).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(14)) })

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnL = TextView(this).apply {
            text = q.bucketLeftTitle; textSize = 16f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = if (answered != null && q.correctBucketIsLeft) GlassThemeEngine.greenButton(density, 16f) else GlassThemeEngine.accentButton(palette, density, 16f)
            setPadding(dp(12), dp(20), dp(12), dp(20))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
            isEnabled = answered == null
            setOnClickListener {
                val ok = q.correctBucketIsLeft
                judge(ok, if (ok) "Đúng giỏ rồi bé ơi! 🌟" else "${q.target.en} thuộc giỏ ${q.bucketRightTitle} nhé!")
            }
        }
        val btnR = TextView(this).apply {
            text = q.bucketRightTitle; textSize = 16f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = if (answered != null && !q.correctBucketIsLeft) GlassThemeEngine.greenButton(density, 16f) else GlassThemeEngine.warmButton(density, 16f)
            setPadding(dp(12), dp(20), dp(12), dp(20))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            isEnabled = answered == null
            setOnClickListener {
                val ok = !q.correctBucketIsLeft
                judge(ok, if (ok) "Chuẩn xác luôn! 🎉" else "${q.target.en} thuộc giỏ ${q.bucketLeftTitle} nhé!")
            }
        }
        row.addView(btnL); row.addView(btnR); card.addView(row)
    }

    // ===== NEW v2.0: ODD ONE OUT (4 ILLUSTRATED CARDS) =====
    private fun renderOddOneOutQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("🔍 ${q.promptVi}", palette))
        q.options.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
            }
            pair.forEachIndexed { idx, opt ->
                val isOdd = opt.en == q.target.en
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    background = if (answered != null && isOdd) GlassThemeEngine.greenButton(density, 16f) else GlassThemeEngine.glassCard(palette, density, 16f)
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx == 0 && pair.size == 2) marginEnd = dp(10) }
                }
                tile.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(108), dp(108)); bind(opt, palette.isDark) })
                tile.addView(makeTitle(opt.en, palette, 15f).apply {
                    gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0)
                    if (answered != null && isOdd) setTextColor(Color.WHITE)
                })
                tile.addView(makeSub(opt.vi, palette, 12f).apply {
                    gravity = Gravity.CENTER
                    if (answered != null && isOdd) setTextColor(Color.WHITE)
                })
                if (answered == null) {
                    tile.setOnClickListener {
                        judge(isOdd, if (isOdd) "Tinh mắt quá! ${q.oddCategoryHint}" else "Chưa đúng rồi! ${q.oddCategoryHint}")
                    }
                }
                row.addView(tile)
            }
            card.addView(row)
        }
    }

    // ===== NEW v2.0: ILLUSTRATED SENTENCE BUILDER =====
    private fun renderSentenceBuildQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("🧩 Sắp xếp các từ thành câu hoàn chỉnh:", palette))
        card.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(116), dp(116)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(6) }
            bindSpec(q.customVisualSpec, q.target.emoji, palette.isDark)
        })
        if (q.promptVi.isNotBlank()) card.addView(makeSub("Nghĩa: ${q.promptVi}", palette, 14.5f).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(8)) })

        val builtStr = if (sentenceBuilt.isEmpty()) "👇 Bấm các khối từ bên dưới theo đúng thứ tự"
        else sentenceBuilt.joinToString(" ") { q.shuffledSentenceWords[it] }
        card.addView(TextView(this).apply {
            text = builtStr; textSize = 18.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(palette.textPrimary)
            background = GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(12), dp(14), dp(12), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        })

        val remaining = q.shuffledSentenceWords.indices.filter { !sentenceBuilt.contains(it) }
        remaining.chunked(3).forEach { chunk ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) } }
            for (idx in chunk) {
                val word = q.shuffledSentenceWords[idx]
                r.addView(TextView(this).apply {
                    text = word; textSize = 16f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                    background = GlassThemeEngine.accentButton(palette, density, 14f); setPadding(dp(14), dp(11), dp(14), dp(11))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) }
                    isEnabled = answered == null
                    setOnClickListener {
                        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                        speech.speakEnglish(word)
                        sentenceBuilt.add(idx)
                        if (sentenceBuilt.size == q.sentenceWords.size) {
                            val built = sentenceBuilt.map { q.shuffledSentenceWords[it] }
                            val ok = built.joinToString(" ").equals(q.sentenceWords.joinToString(" "), ignoreCase = true)
                            judge(ok, if (ok) "Ghép câu chuẩn 100%! 🌟 ${q.fullSentence}" else "Câu đúng là: ${q.fullSentence}")
                        } else postRender()
                    }
                })
            }
            card.addView(r)
        }

        if (answered == null) {
            val ctrl = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) } }
            ctrl.addView(makeSmallBtn("🔊 Nghe mẫu", palette) { speech.speakSlowTurtle(q.fullSentence) })
            ctrl.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
            ctrl.addView(makeSmallBtn("⌫ Xóa từ cuối", palette) { if (sentenceBuilt.isNotEmpty()) { sentenceBuilt.removeAt(sentenceBuilt.lastIndex); postRender() } })
            card.addView(ctrl)
        }
    }

    private fun renderPrepositionQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("📦 ${q.promptEn}", palette))
        card.addView(makeSub(q.promptVi, palette, 14f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8)) })
        card.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(200), dp(154)).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(12) }; bindSpec(q.customVisualSpec, "📦", palette.isDark) })
        q.textOptions.chunked(2).forEach { pair ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) } }
            pair.forEachIndexed { idx, opt ->
                val ok = opt.equals(q.textAnswer, ignoreCase = true)
                r.addView(TextView(this).apply {
                    text = opt; textSize = 18f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                    val showGreen = answered != null && ok
                    setTextColor(if (showGreen) Color.WHITE else palette.textPrimary)
                    background = if (showGreen) GlassThemeEngine.greenButton(density, 14f) else GlassThemeEngine.glassCard(palette, density, 14f)
                    setPadding(dp(12), dp(14), dp(12), dp(14))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx == 0 && pair.size == 2) marginEnd = dp(8) }
                    isEnabled = answered == null
                    setOnClickListener { judge(ok, if (ok) "Chuẩn vị trí! ${q.fullSentence} 🎉" else "Đáp án đúng: ${q.textAnswer} (${q.fullSentence})") }
                })
            }
            card.addView(r)
        }
    }

    private fun renderStorySeqQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt(q.promptVi, palette))
        val orderTxt = if (seqBuilt.isEmpty()) "👇 Bấm lần lượt từ khung 1 → 2 → 3" else seqBuilt.mapIndexed { idx, sIdx -> "${idx + 1}) ${q.seqShuffled[sIdx].substringAfter("|")}" }.joinToString("  ➜  ")
        card.addView(makeSub(orderTxt, palette, 13.5f).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(10)) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) } }
        q.seqShuffled.forEachIndexed { sIdx, rawFrame ->
            val spec = rawFrame.substringBefore("|"); val cap = rawFrame.substringAfter("|").replaceFirst(Regex("^\\d+\\.\\s*"), "")
            val pickedPos = seqBuilt.indexOf(sIdx)
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = if (pickedPos >= 0) GlassThemeEngine.accentButton(palette, density, 16f) else GlassThemeEngine.glassCard(palette, density, 16f)
                setPadding(dp(6), dp(8), dp(6), dp(8)); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (sIdx < 2) marginEnd = dp(6) }
                isEnabled = pickedPos < 0 && answered == null
                setOnClickListener {
                    seqBuilt.add(sIdx); GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(cap)
                    if (seqBuilt.size == q.seqFrames.size) {
                        val ok = seqBuilt.map { q.seqShuffled[it] } == q.seqFrames
                        judge(ok, if (ok) "Kể chuyện chuẩn thứ tự! 🌟 ${q.fullSentence}" else "Thứ tự đúng: ${q.fullSentence}")
                    } else postRender()
                }
            }
            tile.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(96), dp(96)); bindSpec(spec, "🎞️", palette.isDark) })
            tile.addView(TextView(this).apply { text = if (pickedPos >= 0) "#${pickedPos + 1} $cap" else cap; textSize = 11.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(if (pickedPos >= 0) Color.WHITE else palette.textPrimary); setPadding(0, dp(4), 0, 0) })
            row.addView(tile)
        }
        card.addView(row)
        if (answered == null && seqBuilt.isNotEmpty()) card.addView(makeSmallBtn("🔄 Xếp lại", palette) { seqBuilt.clear(); postRender() }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) })
    }

    private fun startSpeedCountdown() {
        speedTimer?.cancel()
        speedTimer = object : CountDownTimer(8000L, 100L) {
            override fun onTick(ms: Long) { speedBarRef?.progress = ms.toInt(); speedLabelRef?.text = " ${(ms / 1000L) + 1}s" }
            override fun onFinish() { if (answered == null) judge(false, "⏱ Hết 8 giây rồi! Đáp án: ${questions[qIndex].target.en}") }
        }.start()
    }

    private fun renderPicQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("🖼️ Hình vẽ này là từ tiếng Anh nào?", palette))
        card.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(146), dp(146)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(8); bottomMargin = dp(12) }
            bind(q.target, palette.isDark)
        })
        q.options.forEach { opt ->
            card.addView(makeOptionBtn(opt.en, palette, opt.en == q.target.en) {
                judge(opt.en == q.target.en, if (opt.en == q.target.en) "Chính xác! 🎉" else "Đáp án đúng là: ${q.target.en} (${q.target.vi})")
            })
        }
    }

    private fun renderSituationQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("🧭 Chọn từ khớp với tình huống sau:", palette))
        card.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(156), dp(116)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(8); bottomMargin = dp(6) }
            bind(q.target, palette.isDark)
        })
        card.addView(makeTitle("“${q.target.vi}”", palette, 18f).apply { gravity = Gravity.CENTER; setPadding(0, dp(4), 0, dp(10)) })
        q.options.forEach { opt ->
            card.addView(makeOptionBtn("${opt.en}  ${opt.ipa}", palette, opt.en == q.target.en) {
                judge(opt.en == q.target.en, if (opt.en == q.target.en) "Chuẩn tình huống! 🌟" else "Đáp án đúng là: ${q.target.en}")
            })
        }
    }

    private fun makeIconActionBtn(icon: String, label: String, bg: android.graphics.drawable.Drawable, onClick: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = bg; setPadding(dp(12), dp(11), dp(14), dp(13))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            GlassTouchHelper.attachSpring(this)
            addView(KidsUiIconView(this@ExerciseActivity).apply {
                layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply { marginEnd = dp(8) }
                setIcon(icon, Color.TRANSPARENT, Color.WHITE, showBadge = false)
            })
            addView(TextView(this@ExerciseActivity).apply {
                text = label; textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            })
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
        }
    }

    private fun renderListenQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("Nghe và chọn đúng tranh vẽ!", palette))
        val audioRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10); bottomMargin = dp(16) }
        }
        val btnReplay = makeIconActionBtn("speaker", "Nghe lại", GlassThemeEngine.accentButton(palette, density, 16f)) {
            idleHint?.noteUserInteraction(); speech.speakEnglish(q.target.en)
        }
        val btnSlow = makeIconActionBtn("turtle", "Chậm", GlassThemeEngine.greenButton(density, 16f)) {
            idleHint?.noteUserInteraction(); speech.speakSlowTurtle(q.target.en)
        }
        audioRow.addView(btnReplay)
        audioRow.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(10), 1) })
        audioRow.addView(btnSlow)
        card.addView(audioRow)

        if (answered == null) idleHint?.arm(btnReplay)

        val p = ProfileManager.getActiveProfile()
        val cardTints = listOf(0, 1, 2, 4) // Sky, Mint, Sunny, Lavender
        var cardIdx = 0
        q.options.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            }
            pair.forEachIndexed { idx, opt ->
                val tintIdx = cardTints[cardIdx++ % cardTints.size]
                val candy = GlassThemeEngine.candyPalette(tintIdx, palette.isDark)
                val isOk = opt.en == q.target.en
                val dismissed = gentleDismissed.contains(opt.en)

                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    background = if (answered != null && isOk) GlassThemeEngine.greenButton(density, 22f)
                    else GlassThemeEngine.candyCard(tintIdx, palette, density, 22f)
                    if (answered != null) {
                        if (isOk) { scaleX = 1.05f; scaleY = 1.05f; elevation = dp(12).toFloat(); alpha = 1f }
                        else { scaleX = 0.95f; scaleY = 0.95f; alpha = 0.55f }
                    } else {
                        alpha = if (dismissed) 0.36f else 1f
                        elevation = dp(4).toFloat()
                    }
                    setPadding(dp(10), dp(14), dp(10), dp(16))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    if (!dismissed) GlassTouchHelper.attachSpring(this)
                }
                tile.addView(SmartVisualCardView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(128), dp(128)).apply { bottomMargin = dp(6) }
                    bind(opt, palette.isDark)
                })
                // Hide cramped labels on clean 2x2 tiles for very young kids once answered or show concise label
                tile.addView(TextView(this).apply {
                    text = if (answered != null && isOk) "✓ ${opt.en}" else opt.vi
                    textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                    setTextColor(if (answered != null && isOk) Color.WHITE else candy.titleInk)
                })

                if (answered == null && !dismissed) {
                    tile.setOnClickListener {
                        idleHint?.noteUserInteraction()
                        if (isOk) {
                            idleHint?.cancel()
                            judge(true, "Giỏi lắm! Đúng là ${q.target.en}!")
                        } else if (p.kidsUiEnabled || guidedMode) {
                            // Zero-Clutter Polish #2: NO-FAIL GENTLE RETRY!
                            gentleDismissed.add(opt.en)
                            gentleRetryActive = true
                            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                            ObjectAnimator.ofFloat(tile, "translationX", 0f, -14f, 14f, -10f, 10f, 0f).setDuration(240L).start()
                            tile.animate().alpha(0.36f).setDuration(200L).start()
                            tile.isEnabled = false
                            speech.speakSlowTurtle(q.target.en)
                            container.postDelayed({ if (!isFinishing && answered == null) render() }, 260L)
                        } else {
                            judge(false, "Từ vừa đọc là: ${q.target.en} (${q.target.vi})")
                        }
                    }
                }
                row.addView(tile)
                if (idx == 0 && pair.size == 2) row.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(12), 1) })
            }
            card.addView(row)
        }
    }

    private fun renderMeanQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("📘 Chọn nghĩa tiếng Việt đúng:", palette))
        card.addView(makeTitle(q.target.en, palette, 28f).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(2)) })
        card.addView(makeSub(q.target.ipa, palette, 15f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8)) })
        card.addView(makeSmallBtn("🔊 Nghe phát âm", palette) { speech.speakEnglish(q.target.en) }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(12) }
        })
        q.options.forEach { opt ->
            card.addView(makeOptionBtn(opt.vi, palette, opt.en == q.target.en) {
                judge(opt.en == q.target.en, if (opt.en == q.target.en) "Chính xác! 🌟" else "Nghĩa đúng của ${q.target.en} là: ${q.target.vi}")
            })
        }
    }

    private fun renderTfQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("✅ Hình và từ dưới đây có khớp không?", palette))
        card.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(136), dp(136)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(8) }
            bind(q.target, palette.isDark)
        })
        card.addView(makeTitle(q.tfShown?.en ?: q.target.en, palette, 26f).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(12)) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(TextView(this).apply {
            text = "✓ Đúng"; textSize = 16f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 14f); setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
            isEnabled = answered == null
            setOnClickListener { judge(q.tfTruth, if (q.tfTruth) "Chuẩn luôn! 🎉" else "Sai rồi, hình này là: ${q.target.en}") }
        })
        row.addView(TextView(this).apply {
            text = "✕ Sai"; textSize = 16f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.warmButton(density, 14f); setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            isEnabled = answered == null
            setOnClickListener { judge(!q.tfTruth, if (!q.tfTruth) "Bé tinh mắt quá! 🌟" else "Thật ra hình và từ khớp nhau đấy!") }
        })
        card.addView(row)
    }

    private fun renderClozeQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("✍️ Chọn từ điền vào chỗ trống:", palette))
        card.addView(makeTitle(q.clozeText, palette, 21f).apply { gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(4)) })
        if (q.clozeHintVi.isNotBlank()) card.addView(makeSub(q.clozeHintVi, palette, 14f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(12)) })
        q.clozeOptions.forEach { opt ->
            val ok = opt.equals(q.clozeAnswer, ignoreCase = true)
            card.addView(makeOptionBtn(opt, palette, ok) { judge(ok, if (ok) "Hoàn hảo! 🎉 ${q.fullSentence}" else "Đáp án đúng: ${q.clozeAnswer}") })
        }
    }

    private fun renderDictationQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("⌨️ Nghe câu mẫu và gõ lại:", palette))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8); bottomMargin = dp(8) } }
        row.addView(makeSmallBtn("🔊 Nghe câu", palette) { speech.speakEnglish(q.fullSentence) })
        row.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        row.addView(makeSmallBtn("🐢 Nghe chậm", palette) { speech.speakSlowTurtle(q.fullSentence) })
        card.addView(row)
        if (q.clozeHintVi.isNotBlank()) card.addView(makeSub("Gợi ý nghĩa: ${q.clozeHintVi}", palette, 13.5f))
        val et = EditText(this).apply {
            hint = "Gõ câu tiếng Anh bạn vừa nghe..."; setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            setPadding(dp(12), dp(12), dp(12), dp(12)); background = GlassThemeEngine.glassCard(palette, density, 14f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
            isEnabled = answered == null
        }
        card.addView(et)
        if (answered == null) {
            card.addView(makeAccentBtn("Kiểm tra chính tả ✓", palette) {
                val eval = SpeechDiffEvaluator.evaluate(q.fullSentence, et.text.toString(), kidFriendly = true)
                judge(eval.accuracyPercent >= 80, if (eval.accuracyPercent >= 80) "Viết chính xác (${eval.accuracyPercent}%)! 🎉" else "Câu chuẩn là: ${q.fullSentence}")
            })
        }
    }

    private fun renderPhonicsSpellQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("🔤 Xếp chữ Phonics (Cam = Nguyên âm · Xanh = Phụ âm)", palette))
        card.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(112), dp(112)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(6) }
            bind(q.target, palette.isDark)
        })
        card.addView(makeSub(q.target.vi, palette, 15f).apply { gravity = Gravity.CENTER; setPadding(0, dp(4), 0, dp(8)) })

        val builtWord = spellBuilt.map { q.spellLetters[it] }.joinToString("")
        val targetLen = ExerciseEngine.cleanLetters(q.target.en).length
        val displaySlots = (0 until targetLen).joinToString(" ") { idx -> builtWord.getOrNull(idx)?.toString() ?: "_" }
        card.addView(makeTitle(displaySlots, palette, 28f).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(12)) })

        val availableIndices = q.spellLetters.indices.filter { !spellBuilt.contains(it) }
        availableIndices.chunked(5).forEach { chunk ->
            val tileRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) } }
            for (idx in chunk) {
                val ch = q.spellLetters[idx]
                tileRow.addView(TextView(this).apply {
                    text = ch.toString(); textSize = 22f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                    background = if (ExerciseEngine.isVowel(ch)) GlassThemeEngine.warmButton(density, 14f) else GlassThemeEngine.accentButton(palette, density, 14f)
                    layoutParams = LinearLayout.LayoutParams(dp(52), dp(54)).apply { marginEnd = dp(6) }
                    isEnabled = answered == null
                    setOnClickListener {
                        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(ch.toString())
                        spellBuilt.add(idx)
                        if (spellBuilt.size == targetLen) {
                            val ok = spellBuilt.map { q.spellLetters[it] }.joinToString("") == ExerciseEngine.cleanLetters(q.target.en)
                            judge(ok, if (ok) "Ghép chữ quá giỏi! 🌟 ${q.target.en}" else "Chưa đúng rồi! Từ đúng là: ${q.target.en}")
                        } else postRender()
                    }
                })
            }
            card.addView(tileRow)
        }
        if (answered == null) {
            val ctrl = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) } }
            ctrl.addView(makeSmallBtn("🔊 Nghe từ", palette) { speech.speakSlowTurtle(q.target.en) })
            ctrl.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
            ctrl.addView(makeSmallBtn("⌫ Xóa chữ cuối", palette) { if (spellBuilt.isNotEmpty()) { spellBuilt.removeAt(spellBuilt.lastIndex); postRender() } })
            card.addView(ctrl)
        }
    }

    private fun renderMatchQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        val hintText = if (matchSelectedLeft >= 0) {
            "Đã chọn “${q.matchLeft[matchSelectedLeft].en}” — chạm hình khớp ở cột bên phải!"
        } else if (q.matchByMeaning) "Chạm 1 từ bên trái rồi chạm nghĩa Việt bên phải:" else "Chạm 1 từ bên trái rồi chạm đúng hình vẽ bên phải:"
        card.addView(makePrompt(hintText, palette))

        val cols = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } }
        val leftCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.88f).apply { marginEnd = dp(6) } }
        val rightCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.12f).apply { marginStart = dp(6) } }

        val rowHeight = dp(80)
        q.matchLeft.forEachIndexed { idx, w ->
            val done = matchDoneSet.contains(w.en); val sel = matchSelectedLeft == idx
            leftCol.addView(TextView(this).apply {
                text = w.en; textSize = 15.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (done || sel) Color.WHITE else palette.textPrimary)
                background = when { done -> GlassThemeEngine.greenButton(density, 14f); sel -> GlassThemeEngine.accentButton(palette, density, 14f); else -> GlassThemeEngine.glassCard(palette, density, 14f) }
                setPadding(dp(8), dp(8), dp(8), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, rowHeight).apply { bottomMargin = dp(8) }
                isEnabled = !done && answered == null
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { matchSelectedLeft = idx; GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(w.en); postRender() }
            })
        }

        q.matchRight.forEachIndexed { rIdx, w ->
            val done = matchDoneSet.contains(w.en)
            val candy = GlassThemeEngine.candyPalette(rIdx, palette.isDark)
            val rightTile = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = if (done) GlassThemeEngine.greenButton(density, 14f) else GlassThemeEngine.candyCard(rIdx, palette, density, 14f)
                setPadding(dp(8), dp(6), dp(8), dp(8))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, rowHeight).apply { bottomMargin = dp(8) }
                isEnabled = !done && answered == null
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (matchSelectedLeft < 0) {
                        Toast.makeText(this@ExerciseActivity, "Hãy chạm chọn 1 từ tiếng Anh ở cột bên trái trước nhé!", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    if (q.matchLeft[matchSelectedLeft].en == w.en) {
                        matchDoneSet.add(w.en); matchSelectedLeft = -1; GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                        if (matchDoneSet.size == q.matchLeft.size) judge(matchMistakes <= 2, "Hoàn thành nối cặp! (Nhầm $matchMistakes lần)") else postRender()
                    } else {
                        matchMistakes++; matchSelectedLeft = -1; GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                        Toast.makeText(this@ExerciseActivity, "Chưa khớp, thử lại nhé!", Toast.LENGTH_SHORT).show(); postRender()
                    }
                }
            }
            if (!q.matchByMeaning) {
                rightTile.addView(SmartVisualCardView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)).apply { marginEnd = dp(8) }
                    bind(w, palette.isDark)
                })
            }
            rightTile.addView(TextView(this).apply {
                text = w.vi; textSize = 13.5f; setTypeface(null, Typeface.BOLD); maxLines = 2
                gravity = if (q.matchByMeaning) Gravity.CENTER else Gravity.START or Gravity.CENTER_VERTICAL
                setTextColor(if (done) Color.WHITE else candy.titleInk)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            rightCol.addView(rightTile)
        }
        cols.addView(leftCol); cols.addView(rightCol); card.addView(cols)
    }

    private fun renderSpeakQuestion(card: LinearLayout, q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        card.addView(makePrompt("🎤 Bé hãy nói to từ này vào Micro:", palette))
        card.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(120), dp(120)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(6) }
            bind(q.target, palette.isDark)
        })
        card.addView(makeTitle(q.target.en, palette, 28f).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(2)) })
        card.addView(makeSub("${q.target.ipa} · ${q.target.vi}", palette, 14.5f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(10)) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(makeSmallBtn("🔊 Nghe mẫu", palette) { speech.speakEnglish(q.target.en) })
        row.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        row.addView(makeSmallBtn("🐢 Rùa chậm", palette) { speech.speakSlowTurtle(q.target.en) })
        card.addView(row)
        if (answered == null) {
            card.addView(makeAccentBtn("🎤 Bấm để nói", palette) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 402); return@makeAccentBtn
                }
                val p = ProfileManager.getActiveProfile()
                speech.startListening(
                    onStart = { Toast.makeText(this, "🎙️ Đang nghe...", Toast.LENGTH_SHORT).show() },
                    onResult = { spoken ->
                        val eval = SpeechDiffEvaluator.evaluate(q.target.en, spoken, kidFriendly = p.kidsUiEnabled, acceptedAlts = q.target.alts)
                        if (!eval.passed) ProfileManager.recordMissedPronunciation(eval.missedWords)
                        judge(eval.passed, "${eval.encouragementVi} (Nghe được: “$spoken”)")
                    },
                    onError = { err -> Toast.makeText(this, err, Toast.LENGTH_SHORT).show() },
                    onEnd = {}
                )
            })
            card.addView(makeSmallBtn("Bỏ qua câu này", palette) { judge(false, "Từ cần nói: ${q.target.en}") }.apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            })
        }
    }

    private fun judge(ok: Boolean, msg: String) {
        speedTimer?.cancel()
        speechDelayHandler.removeCallbacksAndMessages(null)
        answered = ok; feedbackText = msg
        val p = ProfileManager.getActiveProfile()
        val q = questions[qIndex]
        if (ok) {
            score++; combo++; p.quizCorrectTotal++; p.reviewWords.remove(q.target.en)
            GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, combo)
        } else {
            combo = 0; p.reviewWords.add(q.target.en)
            ProfileManager.enrollWordToSrs(q.target, q.fullSentence)
            GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
        }
        ProfileManager.save()
        if (q.kind != ExerciseEngine.QKind.MATCH && q.kind != ExerciseEngine.QKind.LISTEN) {
            speech.speakEnglish(if (q.fullSentence.isNotBlank()) q.fullSentence else q.target.en)
        }
        postRender()
    }

    private fun renderResultScreen(palette: GlassThemeEngine.Palette) {
        idleHint?.cancel()
        val total = questions.size.coerceAtLeast(1)
        val ratio = score.toDouble() / total.toDouble()
        val stars = when { ratio >= 0.85 -> 3; ratio >= 0.6 -> 2; ratio >= 0.3 -> 1; else -> 1 }
        val xpGain = score * 8 + stars * 6
        val starReward = if (guidedMode) stars + 5 else stars + 2

        val p = ProfileManager.getActiveProfile()
        if (!resultAwarded) {
            resultAwarded = true
            p.exercisesDoneTotal++; p.starsBank += starReward; p.petXp += 15; ProfileManager.save()
            if (mode == ExerciseEngine.Mode.PATHTEST) {
                if (ratio >= 0.7) p.pathTestPassed = 1
            } else lesson?.let { l ->
                val key = "${l.id}:${mode.id}"
                p.exerciseStars[key] = maxOf(p.exerciseStars[key] ?: 0, stars)
                p.lessonStars[l.id] = maxOf(p.lessonStars[l.id] ?: 0, stars)
                if (ratio >= 0.6) {
                    ProfileManager.setLessonGoal(l.id, 1, true)
                    p.completedLessons.add(l.id)
                    p.unlockedStickers.add(l.id)
                    ProfileManager.save()
                }
            }
            ProfileManager.addXp(xpGain)
            if (mode == ExerciseEngine.Mode.STORY_COMP) ProfileManager.markDailyQuestStep(1) else ProfileManager.markDailyQuestStep(0)
            ProfileManager.recordSkillProgress(listen = 3, read = 2, vocab = 3)
            GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
        }

        val wrapper = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val confetti = ConfettiOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(420))
        }
        val card = makeCard(palette).apply { gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(20), dp(24), dp(20), dp(24)) }

        card.addView(TextView(this).apply {
            text = "Hoàn thành bài học! 🎉"
            textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(GlassThemeEngine.candyPalette(2, palette.isDark).titleInk)
            background = GlassThemeEngine.candyCard(2, palette, density, 16f)
            setPadding(dp(16), dp(7), dp(16), dp(9))
        })
        card.addView(makeTitle("Bé siêu quá!", palette, 26f).apply { gravity = Gravity.CENTER; setPadding(0, dp(14), 0, dp(4)) })
        card.addView(TextView(this).apply { text = "🎁"; textSize = 68f; gravity = Gravity.CENTER })
        card.addView(TextView(this).apply {
            text = "+$starReward ⭐   ·   ${"★".repeat(stars)}${"☆".repeat(3 - stars)}"
            textSize = 24f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F59E0B")); gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(6))
        })
        card.addView(makeSub("Thú cưng: ${ProfileManager.petEvolutionStage(p.petXp)} (+15 XP)", palette, 15f).apply {
            gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD); setPadding(0, dp(2), 0, dp(18))
        })

        card.addView(TextView(this).apply {
            text = "Tuyệt vời!"
            textSize = 19f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 20f); setPadding(dp(18), dp(15), dp(18), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { finish() }
        })

        wrapper.addView(card)
        wrapper.addView(confetti)
        container.addView(wrapper)
        confetti.post { confetti.burst() }
    }

    private fun makeCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 22f); setPadding(dp(16), dp(16), dp(16), dp(16))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makePrompt(t: String, p: GlassThemeEngine.Palette) = makeTitle(t, p, 16.5f).apply { gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(4)) }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTypeface(null, Typeface.BOLD); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary) }
    private fun makeAccentBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        background = GlassThemeEngine.accentButton(p, density, 14f); setPadding(dp(14), dp(13), dp(14), dp(13))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { onClick() }
    }
    private fun makeSmallBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(p.textPrimary)
        background = GlassThemeEngine.glassCard(p, density, 12f); setPadding(dp(10), dp(10), dp(10), dp(10))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { onClick() }
    }
    private fun makeOptionBtn(label: String, p: GlassThemeEngine.Palette, isCorrect: Boolean, onClick: () -> Unit) = TextView(this).apply {
        text = label; textSize = 16.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
        val showGreen = answered != null && isCorrect
        setTextColor(if (showGreen) Color.WHITE else p.textPrimary)
        background = if (showGreen) GlassThemeEngine.greenButton(density, 14f) else GlassThemeEngine.glassCard(p, density, 14f)
        setPadding(dp(14), dp(14), dp(14), dp(14))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        isEnabled = answered == null
        if (answered == null) GlassTouchHelper.attachSpring(this)
        setOnClickListener { onClick() }
    }
}
