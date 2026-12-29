package com.linguaflow.app.ui.exercise

import android.Manifest
import android.animation.ObjectAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.data.KidColors
import com.linguaflow.app.core.data.KidsTopicCatalog
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.engine.ExerciseEngine.QKind
import com.linguaflow.app.core.engine.ExerciseScore
import com.linguaflow.app.core.engine.SpeechDiffEvaluator
import com.linguaflow.app.core.model.Lesson
import com.linguaflow.app.core.model.Skill
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.core.profile.look
import com.linguaflow.app.ui.common.DoubleTapGuard
import com.linguaflow.app.ui.common.IdleVoiceHintController
import com.linguaflow.app.ui.common.KidsActivity
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.common.StorybookDialog
import com.linguaflow.app.ui.kids.PictureProgress
import com.linguaflow.app.ui.lesson.LessonActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.ConfettiOverlayView
import com.linguaflow.app.ui.visual.JourneyProgressView
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * Màn hình luyện tập.
 *
 * Ba nguyên tắc cho trẻ em:
 * - Đề bài nào cũng nghe được, bé chưa biết chữ vẫn tự làm được.
 * - Kết quả và nút "Tiếp theo" luôn nằm sát mép dưới, không phải cuộn tìm.
 * - Chỉ câu đúng ngay mới có điểm. Câu sai được hỏi lại ở cuối buổi và đưa vào lịch ôn.
 *   Chưa đủ điểm thì buổi luyện chưa được tính, bé làm lại. Cách tính nằm trong [ExerciseScore].
 */
class ExerciseActivity : KidsActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var ui: KidsUi
    private lateinit var container: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var sheet: FrameLayout
    private lateinit var progressView: JourneyProgressView
    private lateinit var confetti: ConfettiOverlayView

    private var lesson: Lesson? = null
    private var activeStory: ExerciseBankRepository.MiniStory? = null
    private var showStoryVi = true
    private var readingStoryStage = false
    private var resultAwarded = false
    private var earnedStars = 0
    private var passed = false
    private var starReward = 0
    private var mode: ExerciseEngine.Mode = ExerciseEngine.Mode.MIX
    private var pathGroup: String = "4-6"
    private var guidedMode = false

    private val questions = mutableListOf<ExerciseEngine.Question>()
    private var qIndex = 0
    private var points = ExerciseScore()
    /** Số câu đúng ngay lần đầu. */
    private val score get() = points.right
    /** Tổng điểm của buổi luyện, không kể câu hỏi lại. */
    private val total get() = questions.filter { !it.isRetry }.sumOf { weightOf(it) }
    private var combo = 0
    private var answered: Boolean? = null
    private var pickedKey: String? = null
    private var feedbackText = ""
    private val spellBuilt = mutableListOf<Int>()
    private val sentenceBuilt = mutableListOf<Int>()
    private val seqBuilt = mutableListOf<Int>()
    private val gentleDismissed = mutableSetOf<String>()
    private val introducedKinds = mutableSetOf<QKind>()
    private var matchSelectedLeft = -1
    private val matchDoneSet = mutableSetOf<String>()
    private var matchMistakes = 0
    private var listening = false
    private var speakTries = 0
    private var typedText = ""

    private var speedTimer: CountDownTimer? = null
    private var speedLeftMs = SPEED_MS
    private var speedBarRef: ProgressBar? = null

    private val tapGuard = DoubleTapGuard(320L)
    private var idleHint: IdleVoiceHintController? = null
    private val delayHandler = Handler(Looper.getMainLooper())

    private fun dp(v: Int): Int = ui.dp(v)
    private val density get() = resources.displayMetrics.density
    private val isKid get() = ProfileManager.getActiveProfile().kidsUiEnabled
    private val isYoung get() = ProfileManager.getActiveProfile().let { it.kidsUiEnabled && it.ageGroup == "4-6" }
    private fun alive() = !isFinishing && !isDestroyed

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ExerciseBankRepository.init(this)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        ui = KidsUi(this)

        setContentView(R.layout.activity_exercise)
        container = findViewById(R.id.ex_container)
        scroll = findViewById(R.id.ex_scroll)
        sheet = findViewById(R.id.ex_sheet)
        progressView = findViewById(R.id.ex_progress)
        confetti = findViewById(R.id.ex_confetti)
        val side = ui.sidePadding()
        scroll.setPadding(side, dp(4), side, dp(12))
        // Xếp từ trên xuống để câu hỏi không bị giật lên khi bảng kết quả hiện ra.
        container.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL

        findViewById<KidsUiIconView>(R.id.ex_btn_back).apply {
            contentDescription = "Quay lại"
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { askBeforeLeaving() }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = askBeforeLeaving()
        })

        val modeId = intent.getStringExtra("mode") ?: ExerciseEngine.Mode.MIX.id
        mode = ExerciseEngine.Mode.entries.firstOrNull { it.id == modeId } ?: ExerciseEngine.Mode.MIX
        pathGroup = intent.getStringExtra("group") ?: ProfileManager.getActiveProfile().ageGroup
        guidedMode = intent.getBooleanExtra("guided", false) || mode == ExerciseEngine.Mode.GUIDED

        idleHint = IdleVoiceHintController(6500L) {
            if (alive() && answered == null) questions.getOrNull(qIndex)?.let { speakPrompt(it, full = true) }
        }
        initSessionData()
        render()
    }

    private fun initSessionData() {
        qIndex = 0; combo = 0; readingStoryStage = false; resultAwarded = false
        points = ExerciseScore(if (mode == ExerciseEngine.Mode.PATHTEST) ExerciseScore.PATH_TEST_PASS else ExerciseScore.PASS)
        introducedKinds.clear()
        val p = ProfileManager.getActiveProfile()
        val built: List<ExerciseEngine.Question> = when (mode) {
            ExerciseEngine.Mode.PATHTEST -> ExerciseEngine.buildPathTest(CurriculumRepository.getLessonsByGroup(pathGroup))
            ExerciseEngine.Mode.PHONICS_AZ -> ExerciseEngine.buildPhonicsSession(12)
            ExerciseEngine.Mode.COUNT_COLOR -> ExerciseEngine.buildCountColorSession(10)
            ExerciseEngine.Mode.CATEGORY_SORT -> ExerciseEngine.buildCategorySortSession(12, intent.getStringExtra("pack_id"))
            ExerciseEngine.Mode.MEGA_MIX -> ExerciseEngine.buildMegaArena(pathGroup, CurriculumRepository.getAllLessons())
            ExerciseEngine.Mode.PREPOSITION -> ExerciseEngine.buildPrepositionSession(10)
            ExerciseEngine.Mode.STORY_SEQ -> ExerciseEngine.buildStorySeqSession(6)
            ExerciseEngine.Mode.HOMEWORK -> ExerciseEngine.buildHomeworkSession(ProfileManager.parentHomeworkWords)
            ExerciseEngine.Mode.REVIEW -> ExerciseEngine.buildReviewSession(ProfileManager.wordsToReview(), p.ageGroup)
            ExerciseEngine.Mode.NUMBER_HUNT -> ExerciseEngine.buildNumberHunt(intent.getIntExtra("max", if (p.ageGroup == "4-6") 20 else 100), british = p.accentUk)
            ExerciseEngine.Mode.COLOR_HUNT -> ExerciseEngine.buildColorHunt(pool = if (p.ageGroup == "4-6") KidColors.basic else KidColors.all)
            ExerciseEngine.Mode.PICTURE_HUNT -> {
                val group = intent.getStringExtra("picture_group")
                ExerciseEngine.buildPictureHunt(group, PictureProgress.heard(this, group.orEmpty()))
            }
            ExerciseEngine.Mode.STORY_COMP -> {
                val sid = intent.getStringExtra("story_id")
                val story = (if (!sid.isNullOrBlank()) ExerciseBankRepository.getStory(sid) else null)
                    ?: ExerciseBankRepository.getStoriesForGroup(pathGroup).randomOrNull()
                    ?: ExerciseBankRepository.getAllStories().firstOrNull()
                activeStory = story
                readingStoryStage = story != null
                story?.let { ExerciseEngine.buildStorySession(it) }.orEmpty()
            }
            else -> {
                val lid = intent.getStringExtra("lesson_id") ?: "animals"
                val l = LessonsDatabase.getLessonById(this, lid) ?: CurriculumRepository.getLesson(lid) ?: CurriculumRepository.getAllLessons().first()
                lesson = l
                if (mode == ExerciseEngine.Mode.GUIDED) ExerciseEngine.buildGuidedSession(l, p.ageGroup, speech.isSpeechRecognitionAvailable())
                else ExerciseEngine.buildSession(l, mode)
            }
        }
        questions.clear()
        questions.addAll(built)
        if (!readingStoryStage) startQuestionState()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_MIC && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startSpeaking()
    }

    override fun onResume() {
        super.onResume()
        if (mode == ExerciseEngine.Mode.SPEED && answered == null && speedBarRef != null) startSpeedCountdown()
    }

    override fun onPause() {
        super.onPause()
        idleHint?.cancel()
        delayHandler.removeCallbacksAndMessages(null)
        speedTimer?.cancel()
        if (listening) { listening = false; speech.stopListening(); postRender() }
        speech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        idleHint?.cancel()
        delayHandler.removeCallbacksAndMessages(null)
        speedTimer?.cancel()
        speech.release()
    }

    private fun postRender() { container.post { if (alive()) render() } }

    private fun askBeforeLeaving() {
        if (qIndex == 0 || qIndex >= questions.size || readingStoryStage) { finish(); return }
        idleHint?.cancel()
        val palette = GlassThemeEngine.buildPalette(this)
        val body = ui.text("Còn ${questions.size - qIndex} câu nữa là mở được hộp quà!", 17f, palette.textSecondary, bold = false)
        StorybookDialog.showCustom(
            this, "Bé muốn nghỉ à?", "pet", "#F59E0B", body,
            primaryLabel = "Học tiếp", secondaryLabel = null,
            neutralLabel = "Nghỉ một chút", onNeutral = { finish() }
        ) {}
    }

    // ------------------------------------------------------------------ Lời nhắc bằng giọng nói

    private data class Prompt(val vi: String, val sub: String = "", val en: String? = null)

    private fun promptOf(q: ExerciseEngine.Question): Prompt = when (q.kind) {
        QKind.LISTEN -> Prompt(
            when (mode) {
                ExerciseEngine.Mode.NUMBER_HUNT -> "Nghe rồi chọn số đúng nhé!"
                ExerciseEngine.Mode.COLOR_HUNT -> "Nghe rồi chọn màu đúng nhé!"
                else -> "Nghe rồi chọn tranh đúng nhé!"
            }, en = q.target.en
        )
        QKind.PIC -> Prompt("Đây là gì nhỉ? Chọn từ đúng nhé!")
        QKind.SITUATION -> Prompt("Từ nào hợp với câu này?", sub = "“${q.target.vi}”")
        QKind.MEAN -> Prompt("Từ này nghĩa là gì?", en = q.target.en)
        QKind.TF -> Prompt("Tranh và từ có khớp nhau không?", en = q.tfShown?.en ?: q.target.en)
        QKind.CLOZE -> Prompt("Chọn từ điền vào chỗ trống nhé!", sub = q.clozeHintVi)
        QKind.DICTATION -> Prompt("Nghe rồi gõ lại câu nhé!", sub = q.clozeHintVi, en = q.fullSentence)
        QKind.SPELL -> Prompt("Xếp chữ thành từ nhé!", sub = q.target.vi, en = q.target.en)
        QKind.SENTENCE_BUILD -> Prompt("Xếp các từ thành câu nhé!", sub = q.promptVi, en = q.fullSentence)
        QKind.ODD_ONE_OUT -> Prompt("Tìm một hình khác loại nhé!")
        // Không hỏi bằng nghĩa Việt: "Sao Mộc" bắt đầu bằng S, còn Jupiter bắt đầu bằng J.
        QKind.PHONICS_AZ -> Prompt(
            if (startsWithAnswer(q)) "Nghe xem từ này bắt đầu bằng chữ nào nhé!" else "Nghe xem từ này còn thiếu chữ nào nhé!",
            sub = q.target.vi.substringBefore(" (có chữ"), en = q.target.en
        )
        QKind.COUNT_COLOR, QKind.STORY_Q, QKind.PREPOSITION -> Prompt(q.promptVi, sub = q.promptEn)
        QKind.CATEGORY_SORT -> Prompt("“${q.target.vi}” thuộc nhóm nào?", en = q.target.en)
        QKind.MATCH -> Prompt(if (q.matchByMeaning) "Nối từ với nghĩa đúng nhé!" else "Nối từ với tranh đúng nhé!")
        QKind.SPEAK -> Prompt("Bé nói to từ này nhé!", en = q.target.en)
        QKind.STORY_SEQ -> Prompt("Xếp 3 tranh theo đúng thứ tự nhé!", sub = q.target.en)
    }

    /** Bộ câu hỏi có box và six cho chữ X: chữ X nằm ở cuối từ chứ không phải chữ đầu. */
    private fun startsWithAnswer(q: ExerciseEngine.Question) = q.target.en.startsWith(q.textAnswer, ignoreCase = true)

    private fun speakPrompt(q: ExerciseEngine.Question, full: Boolean) {
        val pr = promptOf(q)
        val en = pr.en
        when {
            full && isKid && ProfileManager.kidVoiceGuideEnabled ->
                if (en != null) speech.speakKidPromptViThenEnglish(pr.vi, en, slowEnglish = false, pauseAfterViMs = 260L)
                else speech.speakKidPromptVi(if (q.kind == QKind.SITUATION) "${pr.vi} ${q.target.vi}" else pr.vi)
            en != null -> speech.speakEnglish(en)
        }
    }

    private fun startQuestionState() {
        speedTimer?.cancel()
        speedLeftMs = SPEED_MS
        idleHint?.cancel()
        delayHandler.removeCallbacksAndMessages(null)
        speech.stopSpeaking()
        speech.stopListening()
        answered = null; pickedKey = null; feedbackText = ""; typedText = ""
        spellBuilt.clear(); sentenceBuilt.clear(); seqBuilt.clear(); gentleDismissed.clear()
        matchSelectedLeft = -1; matchDoneSet.clear(); matchMistakes = 0
        listening = false; speakTries = 0
        scroll.scrollTo(0, 0)

        val q = questions.getOrNull(qIndex) ?: return
        // Mỗi dạng bài chỉ đọc trọn lời hướng dẫn ở lần gặp đầu, các câu sau vào thẳng từ tiếng Anh cho nhanh.
        val firstTime = introducedKinds.add(q.kind) || q.kind in ALWAYS_READ_ALOUD
        delayHandler.postDelayed({ if (alive() && answered == null) speakPrompt(q, full = firstTime) }, 300L)
    }

    // ------------------------------------------------------------------ Vẽ màn hình

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<ScenicBackdropView>(R.id.ex_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<KidsUiIconView>(R.id.ex_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        progressView.visibility = if (readingStoryStage) View.INVISIBLE else View.VISIBLE
        progressView.bind(qIndex + if (answered != null) 1 else 0, questions.size, combo, palette.isDark)

        container.removeAllViews()
        sheet.removeAllViews()
        speedBarRef = null

        val story = activeStory
        if (readingStoryStage && story != null) { renderStoryReader(story, palette); return }
        if (questions.isEmpty()) { renderEmpty(palette); return }
        if (qIndex >= questions.size) { renderResultScreen(palette); return }

        val q = questions[qIndex]
        val pr = promptOf(q)
        if (mode == ExerciseEngine.Mode.SPEED && answered == null) addSpeedBar()
        container.addView(ui.robotPrompt(
            prompt = pr.vi, sub = pr.sub, look = ProfileManager.getActiveProfile().look,
            mood = when {
                answered == true || combo >= 3 -> RobotMascotView.Mood.STAR_EYES
                gentleDismissed.isNotEmpty() || answered == false -> RobotMascotView.Mood.ENCOURAGING
                q.kind == QKind.LISTEN || listening -> RobotMascotView.Mood.LISTENING
                else -> RobotMascotView.Mood.HAPPY
            },
            palette = palette
        ) { idleHint?.noteUserInteraction(); speakPrompt(q, full = true) })

        when (q.kind) {
            QKind.PIC, QKind.SITUATION -> renderWordChoice(q, palette)
            QKind.LISTEN -> renderListen(q, palette)
            QKind.MEAN -> renderMean(q, palette)
            QKind.TF -> renderTrueFalse(q, palette)
            QKind.CLOZE -> renderCloze(q, palette)
            QKind.DICTATION -> renderDictation(q, palette)
            QKind.SPELL -> renderSpell(q, palette)
            QKind.SENTENCE_BUILD -> renderSentence(q, palette)
            QKind.ODD_ONE_OUT -> renderOddOneOut(q, palette)
            QKind.PHONICS_AZ -> renderPhonics(q, palette)
            QKind.COUNT_COLOR, QKind.PREPOSITION, QKind.STORY_Q -> renderTextGrid(q, palette)
            QKind.CATEGORY_SORT -> renderCategorySort(q, palette)
            QKind.MATCH -> renderMatch(q, palette)
            QKind.SPEAK -> renderSpeak(q, palette)
            QKind.STORY_SEQ -> renderStorySeq(q, palette)
        }
        if (answered != null) renderSheet(q, palette)
    }

    /** Bảng kết quả trượt lên từ dưới: xanh khi đúng, vàng ấm khi chưa đúng. */
    private fun renderSheet(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        val ok = answered == true
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val r = 28f * density
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (ok) "#DDFBE8" else "#FFF1CF"))
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            val side = ui.sidePadding(18)
            setPadding(side, dp(14), side, dp(12))
        }
        val head = ui.row(Gravity.CENTER_VERTICAL, bottom = dp(10))
        if (!ok && q.kind in SHOW_ANSWER_CARD) {
            head.addView(SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)).apply { marginEnd = dp(12) }
                bind(q.target, false)
                setOnClickListener { speech.speakEnglish(q.target.en) }
            })
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        col.addView(TextView(this).apply {
            text = when {
                !ok -> "Chưa đúng rồi!"
                mistakesNow() > 0 -> "Cuối cùng cũng đúng!"
                combo >= 3 -> "Đúng liền $combo câu!"
                else -> PRAISES[qIndex % PRAISES.size]
            }
            textSize = 23f; kidsBold(); setTextColor(Color.parseColor(if (ok) "#0B7A3E" else "#A34A00"))
        })
        col.addView(TextView(this).apply {
            text = feedbackText; textSize = 16.5f; setTextColor(Color.parseColor(if (ok) "#14532D" else "#6B3200"))
        })
        head.addView(col)
        panel.addView(head)
        val next = ui.bigButton(
            if (qIndex + 1 >= questions.size) "Mở quà thôi!" else "Tiếp theo",
            if (ok) GlassThemeEngine.greenButton(density, 22f) else GlassThemeEngine.warmButton(density, 22f)
        ) {
            if (tapGuard.allow()) { qIndex++; startQuestionState(); postRender() }
        }
        panel.addView(next)
        sheet.addView(panel)
        if (ok) confetti.post { confetti.burst() }
    }

    private fun renderEmpty(palette: GlassThemeEngine.Palette) {
        val review = mode == ExerciseEngine.Mode.REVIEW
        container.addView(ui.robotPrompt(
            if (review) "Hôm nay bé nhớ hết từ rồi, giỏi quá!" else "Bài này chưa có câu hỏi.",
            if (review) "Học bài mới để mai ôn tiếp nhé." else "Bé chọn bài khác nhé.",
            ProfileManager.getActiveProfile().look, RobotMascotView.Mood.STAR_EYES, palette
        ) { speech.speakEnglish("Great job!") })
        container.addView(ui.bigButton("Về nhà", GlassThemeEngine.greenButton(density, 22f)) { finish() })
    }

    // ------------------------------------------------------------------ Các mảnh dùng chung

    private fun picture(spec: VocabItem, size: Int, bottom: Int = dp(14), onTap: (() -> Unit)? = null) = SmartVisualCardView(this).apply {
        layoutParams = LinearLayout.LayoutParams(size, size).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = bottom }
        bind(spec, GlassThemeEngine.isDarkEffective(this@ExerciseActivity))
        onTap?.let { tap -> setOnClickListener { tap() } }
    }

    private fun scene(spec: String, emoji: String, w: Int, h: Int) = SmartVisualCardView(this).apply {
        layoutParams = LinearLayout.LayoutParams(w, h).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(16) }
        bindSpec(spec, emoji, GlassThemeEngine.isDarkEffective(this@ExerciseActivity))
    }

    private fun softRed(): Drawable = GlassThemeEngine.softCard("#FFE4E1", "#FFD0CA", "#F29A8E", density, 20f)

    private fun optionBackground(isRight: Boolean, key: String, normal: Drawable): Drawable = when {
        answered == null -> normal
        isRight -> GlassThemeEngine.greenButton(density, 20f)
        key == pickedKey -> softRed()
        else -> normal
    }

    private fun optionInk(isRight: Boolean, key: String, palette: GlassThemeEngine.Palette): Int = when {
        answered != null && isRight -> Color.WHITE
        answered != null && key == pickedKey -> Color.parseColor("#8A2318")
        else -> palette.textPrimary
    }

    /** Đáp án bằng chữ, có loa riêng ở đầu dòng: bé chưa đọc được thì nghe từng từ rồi mới chọn. */
    private fun wordOption(word: String, isRight: Boolean, palette: GlassThemeEngine.Palette, onPick: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = optionBackground(isRight, word, GlassThemeEngine.glassCard(palette, density, 20f))
            minimumHeight = ui.sized(62)
            setPadding(dp(8), dp(6), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(9) }
            alpha = if (answered != null && !isRight && word != pickedKey) 0.55f else 1f
            addView(KidsUiIconView(this@ExerciseActivity).apply {
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
                setIcon("speaker", Color.parseColor(if (answered != null && isRight) "#0F7A3F" else "#DCEBFF"), Color.parseColor(if (answered != null && isRight) "#FFFFFF" else "#2563EB"), showBadge = true)
                contentDescription = "Nghe $word"
                setOnClickListener { idleHint?.noteUserInteraction(); speech.speakEnglish(word) }
            })
            addView(TextView(this@ExerciseActivity).apply {
                text = word; textSize = 21f; kidsBold(); gravity = Gravity.CENTER
                setTextColor(optionInk(isRight, word, palette))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(30) }
            })
            if (answered == null) { GlassTouchHelper.attachSpring(this); setOnClickListener { pickedKey = word; onPick() } }
        }

    private fun plainOption(label: String, isRight: Boolean, palette: GlassThemeEngine.Palette, sp: Float = 19f, onPick: () -> Unit): TextView =
        TextView(this).apply {
            text = label; textSize = sp; kidsBold(); gravity = Gravity.CENTER
            setTextColor(optionInk(isRight, label, palette))
            background = optionBackground(isRight, label, GlassThemeEngine.glassCard(palette, density, 20f))
            minimumHeight = ui.sized(62)
            alpha = if (answered != null && !isRight && label != pickedKey) 0.55f else 1f
            setPadding(dp(14), dp(8), dp(14), dp(13))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(9) }
            isEnabled = answered == null
            if (answered == null) { GlassTouchHelper.attachSpring(this); setOnClickListener { pickedKey = label; onPick() } }
        }

    private fun <T> grid2(items: List<T>, gap: Int = dp(12), make: (T) -> View) {
        items.chunked(2).forEach { pair ->
            val row = ui.row(bottom = gap)
            pair.forEachIndexed { i, item ->
                row.addView(make(item))
                if (i == 0 && pair.size == 2) row.addView(ui.gap(gap))
            }
            container.addView(row)
        }
    }

    private fun audioRow(en: String, palette: GlassThemeEngine.Palette, bottom: Int = dp(14)): LinearLayout = ui.row(bottom = bottom).apply {
        addView(ui.iconButton("speaker", "Nghe lại", GlassThemeEngine.accentButton(palette, density, 20f)) {
            idleHint?.noteUserInteraction(); speech.speakEnglish(en)
        })
        addView(ui.gap(dp(10)))
        addView(ui.iconButton("turtle", "Đọc chậm", GlassThemeEngine.pinkButton(density, 20f)) {
            idleHint?.noteUserInteraction(); speech.speakSlowTurtle(en)
        })
    }

    // ------------------------------------------------------------------ Từng dạng câu hỏi

    private fun renderListen(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        val audio = audioRow(q.target.en, palette)
        container.addView(audio)
        if (answered == null) idleHint?.arm(audio.getChildAt(0))
        val tints = listOf(0, 1, 2, 4)
        val art = ui.sized(138)
        grid2(q.options.withIndex().toList()) { (i, opt) ->
            pictureTile(opt, tints[i % tints.size], art, isRight = opt.en == q.target.en, palette = palette, dimmed = opt.en in gentleDismissed) { tile ->
                idleHint?.noteUserInteraction()
                when {
                    opt.en == q.target.en -> judge(true, "“${q.target.en}” là ${q.target.vi}")
                    (isKid || guidedMode) && gentleDismissed.isEmpty() -> {
                        // Bé được chọn lại một lần. Sai lần nữa thì hiện đáp án, không để bé chạm hết các ô cho tới khi trúng.
                        gentleDismissed.add(opt.en)
                        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                        ObjectAnimator.ofFloat(tile, "translationX", 0f, -14f, 14f, -10f, 10f, 0f).setDuration(240L).start()
                        tile.isEnabled = false
                        speech.speakSlowTurtle(q.target.en)
                        delayHandler.postDelayed({ if (alive() && answered == null) render() }, 260L)
                    }
                    else -> { pickedKey = opt.en; judge(false, "Từ vừa nghe là ${q.target.en}: ${q.target.vi}") }
                }
            }
        }
    }

    private fun pictureTile(
        item: VocabItem, tint: Int, art: Int, isRight: Boolean, palette: GlassThemeEngine.Palette,
        dimmed: Boolean = false, showEnglish: Boolean = false, onPick: (View) -> Unit
    ): LinearLayout {
        val candy = GlassThemeEngine.candyPalette(tint, palette.isDark)
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = optionBackground(isRight, item.en, GlassThemeEngine.candyCard(tint, palette, density, 26f))
            alpha = when { dimmed -> 0.36f; answered != null && !isRight && item.en != pickedKey -> 0.5f; else -> 1f }
            setPadding(dp(8), dp(10), dp(8), dp(15))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            contentDescription = if (showEnglish) item.en else item.vi
            addView(SmartVisualCardView(this@ExerciseActivity).apply {
                layoutParams = LinearLayout.LayoutParams(art, art).apply { bottomMargin = dp(4) }
                bind(item, palette.isDark)
            })
            addView(TextView(this@ExerciseActivity).apply {
                text = if (answered != null || showEnglish) item.en else item.vi
                textSize = 18f; kidsBold(); gravity = Gravity.CENTER; maxLines = 2
                setTextColor(if (answered != null && isRight) Color.WHITE else if (answered != null && item.en == pickedKey) Color.parseColor("#8A2318") else candy.titleInk)
            })
            if (answered == null && !dimmed) {
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { onPick(this) }
            }
        }
    }

    private fun renderWordChoice(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        container.addView(picture(q.target, ui.sized(if (q.kind == QKind.PIC) 184 else 140)))
        q.options.forEach { opt ->
            val right = opt.en == q.target.en
            container.addView(wordOption(opt.en, right, palette) { judge(right, "“${q.target.en}” là ${q.target.vi}") })
        }
    }

    private fun renderMean(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        container.addView(ui.text(q.target.en, 40f, Color.parseColor(if (palette.isDark) "#7DD3FC" else "#1D4ED8")))
        if (!isYoung && q.target.ipa.isNotBlank()) container.addView(ui.text(q.target.ipa, 17f, palette.textSecondary, bold = false))
        container.addView(ui.gap(1, dp(10)))
        container.addView(audioRow(q.target.en, palette))
        q.options.forEach { opt ->
            val right = opt.en == q.target.en
            container.addView(plainOption(opt.vi, right, palette) { judge(right, "“${q.target.en}” là ${q.target.vi}") })
        }
    }

    private fun renderTrueFalse(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        val shown = q.tfShown?.en ?: q.target.en
        container.addView(picture(q.target, ui.sized(200), bottom = dp(8)))
        container.addView(ui.text(shown, 38f, Color.parseColor(if (palette.isDark) "#7DD3FC" else "#1D4ED8")).apply {
            setPadding(0, 0, 0, dp(12)); setOnClickListener { speech.speakEnglish(shown) }
        })
        val row = ui.row()
        fun btn(label: String, value: Boolean, bg: Drawable) = ui.bigButton(label, bg) {
            pickedKey = label
            judge(value == q.tfTruth, if (q.tfTruth) "Đúng là “${q.target.en}”: ${q.target.vi}" else "Tranh này là “${q.target.en}”: ${q.target.vi}")
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            minimumHeight = ui.sized(84)
            isEnabled = answered == null
            alpha = if (answered != null && value != q.tfTruth) 0.45f else 1f
        }
        row.addView(btn("✓ Khớp", true, GlassThemeEngine.greenButton(density, 24f)))
        row.addView(ui.gap(dp(12)))
        row.addView(btn("✕ Không", false, GlassThemeEngine.warmButton(density, 24f)))
        container.addView(row)
    }

    private fun renderCloze(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        container.addView(picture(q.target, ui.sized(130)))
        val shown = if (answered != null) q.fullSentence else q.clozeText
        container.addView(ui.text(shown, 25f, palette.textPrimary).apply {
            background = GlassThemeEngine.glassCard(palette, density, 22f)
            setPadding(dp(16), dp(14), dp(16), dp(19))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        })
        q.clozeOptions.forEach { opt ->
            val right = opt.equals(q.clozeAnswer, ignoreCase = true)
            container.addView(wordOption(opt, right, palette) { judge(right, q.fullSentence) })
        }
    }

    private fun renderDictation(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        container.addView(audioRow(q.fullSentence, palette))
        val input = EditText(this).apply {
            hint = "Gõ câu bé vừa nghe..."; textSize = 20f
            setText(typedText)
            setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(16), dp(16), dp(16), dp(20))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            isEnabled = answered == null
        }
        container.addView(input)
        if (answered == null) container.addView(ui.bigButton("Kiểm tra", GlassThemeEngine.accentButton(palette, density, 22f)) {
            typedText = input.text.toString()
            if (typedText.isBlank()) { speakPrompt(q, full = false); return@bigButton }
            // Thiếu hay sai một từ là chưa đúng; chỉ bỏ qua chữ hoa, dấu câu và cách viết tắt
            judge(SpeechDiffEvaluator.sameWords(q.fullSentence, typedText), q.fullSentence)
        })
    }

    private fun renderSpell(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        container.addView(picture(q.target, ui.sized(136), bottom = dp(10)) { speech.speakSlowTurtle(q.target.en) })
        val target = ExerciseEngine.cleanLetters(q.target.en)
        val slotSize = minOf(ui.sized(50), (resources.displayMetrics.widthPixels - 2 * ui.sidePadding() - dp(6) * target.length) / target.length)
        val slots = ui.row(bottom = dp(18))
        for (i in target.indices) {
            val ch = spellBuilt.getOrNull(i)?.let { q.spellLetters[it] }
            slots.addView(TextView(this).apply {
                text = ch?.toString() ?: ""
                textSize = 27f; kidsBold(); gravity = Gravity.CENTER; setTextColor(palette.textPrimary)
                background = GradientDrawable().apply {
                    cornerRadius = 14f * density
                    setColor(if (palette.isDark) Color.parseColor("#1E363C") else Color.WHITE)
                    setStroke(dp(2), Color.parseColor(if (ch != null) "#22B567" else "#A9C4EA"), if (ch != null) 0f else 6f * density, if (ch != null) 0f else 4f * density)
                }
                layoutParams = LinearLayout.LayoutParams(slotSize, ui.sized(56)).apply { marginStart = dp(3); marginEnd = dp(3) }
            })
        }
        container.addView(slots)
        if (answered == null) {
            q.spellLetters.indices.chunked(5).forEach { chunk ->
                val row = ui.row(bottom = dp(10))
                for (idx in chunk) {
                    val ch = q.spellLetters[idx]
                    val used = idx in spellBuilt
                    row.addView(TextView(this).apply {
                        text = ch.toString(); textSize = 28f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                        background = if (ExerciseEngine.isVowel(ch)) GlassThemeEngine.warmButton(density, 18f) else GlassThemeEngine.accentButton(palette, density, 18f)
                        setPadding(0, 0, 0, dp(5))
                        layoutParams = LinearLayout.LayoutParams(ui.sized(60), ui.sized(64)).apply { marginStart = dp(4); marginEnd = dp(4) }
                        visibility = if (used) View.INVISIBLE else View.VISIBLE
                        GlassTouchHelper.attachSpring(this)
                        setOnClickListener {
                            if (answered != null || idx in spellBuilt) return@setOnClickListener
                            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(ch.toString())
                            spellBuilt.add(idx)
                            if (spellBuilt.size == target.length) {
                                judge(spellBuilt.map { q.spellLetters[it] }.joinToString("") == target, "“${q.target.en}” là ${q.target.vi}")
                            } else postRender()
                        }
                    })
                }
                container.addView(row)
            }
            addUndoRow(q.target.en, palette) { if (spellBuilt.isNotEmpty()) { spellBuilt.removeAt(spellBuilt.lastIndex); postRender() } }
        }
    }

    private fun addUndoRow(en: String, palette: GlassThemeEngine.Palette, onUndo: () -> Unit) {
        val row = ui.row()
        row.addView(ui.iconButton("speaker", "Nghe lại", GlassThemeEngine.accentButton(palette, density, 20f)) { speech.speakSlowTurtle(en) })
        row.addView(ui.gap(dp(10)))
        row.addView(ui.iconButton("back", "Bỏ bớt", GlassThemeEngine.warmButton(density, 20f)) { onUndo() })
        container.addView(row)
    }

    private fun renderSentence(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        container.addView(picture(q.target, ui.sized(130), bottom = dp(10)))
        val built = sentenceBuilt.joinToString(" ") { q.shuffledSentenceWords[it] }
        container.addView(ui.text(built.ifEmpty { "…" }, 25f, palette.textPrimary).apply {
            background = GlassThemeEngine.glassCard(palette, density, 22f)
            minimumHeight = dp(76)
            setPadding(dp(16), dp(12), dp(16), dp(17))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        })
        if (answered != null) return
        q.shuffledSentenceWords.indices.chunked(3).forEach { chunk ->
            val row = ui.row(bottom = dp(10))
            for (idx in chunk) {
                val word = q.shuffledSentenceWords[idx]
                row.addView(TextView(this).apply {
                    text = word; textSize = 21f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                    background = GlassThemeEngine.accentButton(palette, density, 18f)
                    minimumHeight = dp(58)
                    setPadding(dp(16), dp(6), dp(16), dp(11))
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4); marginEnd = dp(4) }
                    visibility = if (idx in sentenceBuilt) View.INVISIBLE else View.VISIBLE
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener {
                        if (answered != null || idx in sentenceBuilt) return@setOnClickListener
                        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(word)
                        sentenceBuilt.add(idx)
                        if (sentenceBuilt.size == q.sentenceWords.size) {
                            val made = sentenceBuilt.joinToString(" ") { q.shuffledSentenceWords[it] }
                            judge(made.equals(q.sentenceWords.joinToString(" "), ignoreCase = true), q.fullSentence)
                        } else postRender()
                    }
                })
            }
            container.addView(row)
        }
        addUndoRow(q.fullSentence, palette) { if (sentenceBuilt.isNotEmpty()) { sentenceBuilt.removeAt(sentenceBuilt.lastIndex); postRender() } }
    }

    private fun renderOddOneOut(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        val tints = listOf(0, 1, 2, 4)
        grid2(q.options.withIndex().toList()) { (i, opt) ->
            val right = opt.en == q.target.en
            pictureTile(opt, tints[i % tints.size], ui.sized(158), right, palette) {
                pickedKey = opt.en
                judge(right, "Ba hình kia là “${lesson?.vi ?: "cùng nhóm"}”, còn đây là ${q.target.vi}")
            }
        }
    }

    private fun renderPhonics(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        container.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(176), ui.sized(176)).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(4) }
            bindSpec(q.customVisualSpec, q.target.emoji, palette.isDark)
            setOnClickListener { speech.speakEnglish(q.target.en) }
        })
        container.addView(ui.text(if (answered != null) q.target.en else q.target.en.replaceFirst(q.textAnswer, "_", ignoreCase = true), 36f, palette.textPrimary).apply { setPadding(0, 0, 0, dp(8)) })
        grid2(q.textOptions) { letter ->
            val right = letter.equals(q.textAnswer, ignoreCase = true)
            val vowel = letter.firstOrNull()?.let { ExerciseEngine.isVowel(it) } == true
            TextView(this).apply {
                text = "$letter ${letter.lowercase()}"
                textSize = 34f; kidsBold(); gravity = Gravity.CENTER
                setTextColor(if (answered != null && !right && letter == pickedKey) Color.parseColor("#8A2318") else Color.WHITE)
                background = optionBackground(right, letter, if (vowel) GlassThemeEngine.warmButton(density, 22f) else GlassThemeEngine.accentButton(palette, density, 22f))
                alpha = if (answered != null && !right && letter != pickedKey) 0.45f else 1f
                setPadding(0, 0, 0, dp(6))
                layoutParams = LinearLayout.LayoutParams(0, ui.sized(84), 1f)
                if (answered == null) {
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener { pickedKey = letter; judge(right, if (startsWithAnswer(q)) "${q.textAnswer} is for ${q.target.en}" else "“${q.target.en}” có chữ ${q.textAnswer}") }
                }
            }
        }
        container.addView(audioRow(q.target.en, palette, bottom = 0))
    }

    /** Đếm, pha màu, vị trí, đọc hiểu: một tranh lớn và các đáp án ngắn. */
    private fun renderTextGrid(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        val spec = if (answered != null && q.customVisualSpec.startsWith("COLOR_MIX:")) q.customVisualSpec.removeSuffix("|0") + "|1" else q.customVisualSpec
        val wide = q.kind != QKind.STORY_Q || spec.startsWith("COUNT_GROUP:") || spec.startsWith("COLOR_MIX:")
        container.addView(scene(spec, "🎨", if (wide) ui.sized(300) else ui.sized(180), ui.sized(180)))
        val feedback = if (q.kind == QKind.STORY_Q) "Đáp án là: ${q.textAnswer}" else q.fullSentence
        // Bé 4–6 tuổi chưa đọc được "three" hay "under" nên mỗi đáp án cần có loa riêng.
        if (isYoung || q.textOptions.any { it.length > 14 }) {
            q.textOptions.forEach { opt ->
                val right = opt.equals(q.textAnswer, ignoreCase = true)
                container.addView(wordOption(opt, right, palette) { judge(right, feedback) })
            }
        } else grid2(q.textOptions) { opt ->
            val right = opt.equals(q.textAnswer, ignoreCase = true)
            plainOption(opt, right, palette, sp = 23f) { judge(right, feedback) }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ui.sized(76), 1f)
            }
        }
        val story = activeStory
        if (q.kind == QKind.STORY_Q && story != null && answered == null) {
            container.addView(ui.iconButton("book", "Đọc lại truyện", GlassThemeEngine.pinkButton(density, 20f), weight = 0f) { readingStoryStage = true; postRender() })
        }
    }

    private fun renderCategorySort(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        container.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(210), ui.sized(210)).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(4) }
            bindSpec(q.customVisualSpec, "🗂️", palette.isDark)
            setOnClickListener { speech.speakEnglish(q.target.en) }
        })
        container.addView(ui.text(q.target.en, 34f, palette.textPrimary).apply { setPadding(0, 0, 0, dp(14)) })
        val row = ui.row()
        fun bucket(label: String, isLeft: Boolean, bg: Drawable) = TextView(this).apply {
            val right = isLeft == q.correctBucketIsLeft
            text = label; textSize = 20f; kidsBold(); gravity = Gravity.CENTER
            setTextColor(if (answered != null && !right && label == pickedKey) Color.parseColor("#8A2318") else Color.WHITE)
            background = optionBackground(right, label, bg)
            alpha = if (answered != null && !right && label != pickedKey) 0.45f else 1f
            setPadding(dp(10), dp(8), dp(10), dp(14))
            layoutParams = LinearLayout.LayoutParams(0, ui.sized(112), 1f)
            if (answered == null) {
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    pickedKey = label
                    judge(right, "“${q.target.en}” thuộc nhóm ${if (q.correctBucketIsLeft) q.bucketLeftTitle else q.bucketRightTitle}")
                }
            }
        }
        row.addView(bucket(q.bucketLeftTitle, true, GlassThemeEngine.accentButton(palette, density, 24f)))
        row.addView(ui.gap(dp(12)))
        row.addView(bucket(q.bucketRightTitle, false, GlassThemeEngine.pinkButton(density, 24f)))
        container.addView(row)
    }

    private fun renderMatch(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        val cols = ui.row(Gravity.TOP)
        fun column(weight: Float) = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
        }
        val left = column(1f); val right = column(if (q.matchByMeaning) 1.1f else 0.9f)
        val h = ui.sized(if (q.matchLeft.size > 5) 78 else 92)
        q.matchLeft.forEachIndexed { idx, w ->
            val done = w.en in matchDoneSet; val sel = matchSelectedLeft == idx
            left.addView(TextView(this).apply {
                text = w.en; textSize = if (w.en.length > 9) 16.5f else 20f; kidsBold(); gravity = Gravity.CENTER; maxLines = 2
                setTextColor(if (done || sel) Color.WHITE else palette.textPrimary)
                background = when {
                    done -> GlassThemeEngine.greenButton(density, 20f)
                    sel -> GlassThemeEngine.accentButton(palette, density, 20f)
                    else -> GlassThemeEngine.glassCard(palette, density, 20f)
                }
                alpha = if (done) 0.6f else 1f
                setPadding(dp(8), dp(4), dp(8), dp(10))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h).apply { bottomMargin = dp(8) }
                if (!done && answered == null) {
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener { matchSelectedLeft = idx; GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(w.en); postRender() }
                }
            })
        }
        q.matchRight.forEachIndexed { idx, w ->
            val done = w.en in matchDoneSet
            val candy = GlassThemeEngine.candyPalette(idx, palette.isDark)
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = if (done) GlassThemeEngine.greenButton(density, 20f) else GlassThemeEngine.candyCard(idx, palette, density, 20f)
                alpha = if (done) 0.6f else 1f
                contentDescription = w.vi
                setPadding(dp(8), dp(3), dp(8), dp(9))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h).apply { bottomMargin = dp(8) }
                if (!done && answered == null) { GlassTouchHelper.attachSpring(this); setOnClickListener { onMatchRight(q, w) } }
            }
            if (q.matchByMeaning) tile.addView(ui.text(w.vi, 18f, if (done) Color.WHITE else candy.titleInk).apply { maxLines = 2 })
            else tile.addView(SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(h - dp(16), h - dp(16)); bind(w, palette.isDark)
            })
            right.addView(tile)
        }
        cols.addView(left); cols.addView(ui.gap(dp(14))); cols.addView(right)
        container.addView(cols)
    }

    private fun onMatchRight(q: ExerciseEngine.Question, w: VocabItem) {
        if (answered != null || w.en in matchDoneSet) return
        val picked = q.matchLeft.getOrNull(matchSelectedLeft)
        if (picked == null) {
            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
            speech.speakKidPromptVi("Bé chạm một từ bên trái trước nhé!")
            return
        }
        matchSelectedLeft = -1
        if (picked.en == w.en) {
            matchDoneSet.add(w.en)
            if (matchDoneSet.size == q.matchLeft.size) {
                val pairs = q.matchLeft.size
                judge(matchMistakes < pairs, if (matchMistakes == 0) "Bé nối đúng hết ngay lần đầu!" else "Nối sai $matchMistakes lần nên được ${(pairs - matchMistakes).coerceAtLeast(0)}/$pairs điểm."); return
            }
            GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
        } else {
            matchMistakes++
            GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
            speech.speakSlowTurtle(picked.en)
        }
        postRender()
    }

    private fun renderSpeak(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        container.addView(picture(q.target, ui.sized(180), bottom = dp(4)) { speech.speakEnglish(q.target.en) })
        container.addView(ui.text(q.target.en, 40f, Color.parseColor(if (palette.isDark) "#7DD3FC" else "#1D4ED8")))
        container.addView(ui.text(q.target.vi, 19f, palette.textSecondary).apply { setPadding(0, 0, 0, dp(10)) })
        if (answered != null) return
        container.addView(audioRow(q.target.en, palette))
        if (feedbackText.isNotBlank()) container.addView(ui.text(feedbackText, 17f, palette.warnColor).apply { setPadding(0, 0, 0, dp(8)) })
        container.addView(ui.iconButton(
            "mic", if (listening) "Tớ đang nghe…" else "Chạm rồi nói",
            if (listening) GlassThemeEngine.warmButton(density, 26f) else GlassThemeEngine.pinkButton(density, 26f), weight = 0f, sp = 23f
        ) { if (!listening) startSpeaking() }.apply { minimumHeight = ui.sized(86) })
        container.addView(ui.text("Bỏ qua câu này", 17f, palette.textSecondary).apply {
            minimumHeight = dp(52)
            setPadding(dp(20), dp(12), dp(20), dp(8))
            setOnClickListener { skipQuestion() }
        })
    }

    private fun startSpeaking() {
        val q = questions.getOrNull(qIndex) ?: return
        if (q.kind != QKind.SPEAK || answered != null) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC); return
        }
        idleHint?.cancel()
        val askedAt = qIndex
        listening = true
        postRender()
        fun stillHere() = alive() && qIndex == askedAt && answered == null
        speech.startListening(
            onStart = {},
            onResult = { spoken ->
                listening = false
                if (stillHere()) {
                    val eval = SpeechDiffEvaluator.evaluate(q.target.en, spoken, kidFriendly = isKid, acceptedAlts = q.target.alts)
                    speakTries++
                    when {
                        eval.passed -> { ProfileManager.recordSpeakSuccess(); judge(true, "Bé nói “${q.target.en}” rõ lắm!") }
                        speakTries >= 3 -> { ProfileManager.recordMissedPronunciation(eval.missedWords); judge(false, "Mình nghe mẫu thêm rồi nói lại sau nhé!") }
                        else -> { feedbackText = "Tớ nghe thành “$spoken”. Bé thử lại nhé!"; speech.speakSlowTurtle(q.target.en); postRender() }
                    }
                }
            },
            onError = { err -> listening = false; if (stillHere()) { feedbackText = err; postRender() } },
            onEnd = {},
            pickBest = { heard ->
                heard.map { it to SpeechDiffEvaluator.evaluate(q.target.en, it, kidFriendly = isKid, acceptedAlts = q.target.alts) }
                    .maxByOrNull { (_, e) -> e.accuracyPercent + if (e.passed) 1000 else 0 }?.first ?: heard.first()
            }
        )
    }

    /** Bỏ qua câu nói (máy không có micro, chỗ đông người...) thì không tính là sai. */
    private fun skipQuestion() {
        if (answered != null || qIndex >= questions.size) return
        questions.removeAt(qIndex)
        startQuestionState()
        postRender()
    }

    private fun renderStorySeq(q: ExerciseEngine.Question, palette: GlassThemeEngine.Palette) {
        val art = (resources.displayMetrics.widthPixels - 2 * ui.sidePadding() - dp(16)) / 3 - dp(14)
        val row = ui.equalRow(bottom = dp(14))
        q.seqShuffled.forEachIndexed { sIdx, raw ->
            val spec = raw.substringBefore("|"); val cap = raw.substringAfter("|").replaceFirst(Regex("^\\d+\\.\\s*"), "")
            val pos = seqBuilt.indexOf(sIdx)
            row.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                background = if (pos >= 0) GlassThemeEngine.accentButton(palette, density, 20f) else GlassThemeEngine.candyCard(sIdx, palette, density, 20f)
                setPadding(dp(6), dp(8), dp(6), dp(12))
                layoutParams = ui.tileLp(isLast = sIdx == 2, gap = dp(8))
                addView(ui.text(if (pos >= 0) "${pos + 1}" else "?", 26f, if (pos >= 0) Color.WHITE else GlassThemeEngine.candyPalette(sIdx, palette.isDark).titleInk))
                addView(SmartVisualCardView(this@ExerciseActivity).apply { layoutParams = LinearLayout.LayoutParams(art, art); bindSpec(spec, "🎞️", palette.isDark) })
                addView(ui.text(cap, 15f, if (pos >= 0) Color.WHITE else palette.textPrimary).apply { setPadding(0, dp(4), 0, 0) })
                if (pos < 0 && answered == null) {
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener {
                        if (sIdx in seqBuilt || answered != null) return@setOnClickListener
                        seqBuilt.add(sIdx); GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(cap)
                        if (seqBuilt.size == q.seqFrames.size) judge(seqBuilt.map { q.seqShuffled[it] } == q.seqFrames, q.fullSentence)
                        else postRender()
                    }
                }
            })
        }
        container.addView(row)
        if (answered == null && seqBuilt.isNotEmpty()) {
            container.addView(ui.iconButton("back", "Xếp lại", GlassThemeEngine.warmButton(density, 20f), weight = 0f) { seqBuilt.clear(); postRender() })
        }
    }

    private fun renderStoryReader(story: ExerciseBankRepository.MiniStory, palette: GlassThemeEngine.Palette) {
        val whole = story.lines.joinToString(" ") { it.en }
        container.addView(ui.robotPrompt(story.title, story.vi, ProfileManager.getActiveProfile().look, RobotMascotView.Mood.HAPPY, palette) { speech.speakEnglish(whole) })
        val art = ui.row(bottom = dp(12))
        val size = (resources.displayMetrics.widthPixels - 2 * ui.sidePadding() - dp(16)) / 3
        story.artKeys.take(3).forEachIndexed { i, key ->
            art.addView(SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(size, size).apply { if (i < 2) marginEnd = dp(8) }
                bindSpec("ART:$key", "📖", palette.isDark)
                contentDescription = key
                setOnClickListener { speech.speakEnglish(key.replace('_', ' ')); GlassSoundSynth.play(GlassSoundSynth.Kind.POP) }
            })
        }
        container.addView(art)
        container.addView(audioRow(whole, palette))
        story.lines.forEachIndexed { i, line ->
            container.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GlassThemeEngine.candyCard(i, palette, density, 20f)
                setPadding(dp(16), dp(10), dp(16), dp(16))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(line.en) }
                addView(TextView(this@ExerciseActivity).apply { text = line.en; textSize = 20f; kidsBold(); setTextColor(GlassThemeEngine.candyPalette(i, palette.isDark).titleInk) })
                if (showStoryVi) addView(TextView(this@ExerciseActivity).apply { text = line.vi; textSize = 16f; setTextColor(palette.textSecondary) })
            })
        }
        container.addView(ui.text(if (showStoryVi) "Ẩn tiếng Việt" else "Hiện tiếng Việt", 17f, palette.accentEnd).apply {
            minimumHeight = dp(52)
            setPadding(dp(20), dp(10), dp(20), dp(10))
            setOnClickListener { showStoryVi = !showStoryVi; postRender() }
        })
        val bar = LinearLayout(this).apply { val side = ui.sidePadding(16); setPadding(side, dp(6), side, dp(12)) }
        bar.addView(ui.bigButton("Trả lời câu hỏi", GlassThemeEngine.greenButton(density, 24f), sp = 23f) {
            if (!tapGuard.allow()) return@bigButton
            readingStoryStage = false; startQuestionState(); postRender()
        })
        sheet.addView(bar)
    }

    // ------------------------------------------------------------------ Tính giờ, chấm điểm, kết quả

    private fun addSpeedBar() {
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = SPEED_MS.toInt(); progress = speedLeftMs.toInt()
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(12)).apply { bottomMargin = dp(8) }
        }
        speedBarRef = bar
        container.addView(bar)
        startSpeedCountdown()
    }

    private fun startSpeedCountdown() {
        speedTimer?.cancel()
        speedTimer = object : CountDownTimer(speedLeftMs.coerceAtLeast(300L), 100L) {
            override fun onTick(ms: Long) { speedLeftMs = ms; speedBarRef?.progress = ms.toInt() }
            override fun onFinish() {
                val q = questions.getOrNull(qIndex)
                if (alive() && answered == null && q != null) judge(false, "Hết giờ mất rồi. Đáp án là “${q.target.en}”")
            }
        }.start()
    }

    private fun judge(ok: Boolean, msg: String) {
        // Hai ngón tay chạm hai đáp án cùng lúc thì chỉ tính lần chạm đầu.
        if (answered != null) return
        val q = questions.getOrNull(qIndex) ?: return
        speedTimer?.cancel()
        idleHint?.cancel()
        delayHandler.removeCallbacksAndMessages(null)
        answered = ok; feedbackText = msg
        val p = ProfileManager.getActiveProfile()
        val firstTry = ok && mistakesNow() == 0
        points.add(ok, weightOf(q), mistakesNow(), q.isRetry)
        if (ok && !firstTry && q.kind != QKind.MATCH) feedbackText = "$msg. Bé phải chọn lại nên câu này chưa có điểm."
        if (ok) {
            combo = if (firstTry) combo + 1 else 0
            if (firstTry) p.quizCorrectTotal++
            GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, combo.coerceAtLeast(1))
        } else {
            combo = 0
            GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
        }
        // Câu hỏi lại cuối buổi không tính, nếu không câu sai sẽ được đếm thêm một lần đúng
        if (!q.isRetry) SKILL_OF[q.kind]?.let { ProfileManager.recordAnswer(it, firstTry) }
        if (q.kind in VOCAB_KINDS && mode !in NO_REVIEW_MODES) {
            if (!firstTry) ProfileManager.enrollWordToSrs(q.target, q.fullSentence)
            ProfileManager.recordReviewAnswer(q.target.en, firstTry)
        } else ProfileManager.save()
        if (!firstTry && !q.isRetry && mode in RETRY_MODES && q.kind != QKind.MATCH) questions.add(ExerciseEngine.asRetry(q))
        if (q.kind != QKind.MATCH) speech.speakEnglish(if (q.fullSentence.isNotBlank() && q.kind != QKind.STORY_SEQ) q.fullSentence else if (q.kind == QKind.STORY_SEQ) "Great job!" else q.target.en)
        postRender()
    }

    private fun weightOf(q: ExerciseEngine.Question) = if (q.kind == QKind.MATCH) q.matchLeft.size.coerceAtLeast(1) else 1
    private fun mistakesNow() = gentleDismissed.size + matchMistakes

    private fun awardOnce() {
        if (resultAwarded) return
        resultAwarded = true
        passed = points.passed(total)
        earnedStars = points.stars(total)
        starReward = if (!passed) 0 else if (guidedMode) earnedStars + 5 else earnedStars + 2
        val p = ProfileManager.getActiveProfile()
        if (!passed) {
            // Chưa đạt: giữ lại kinh nghiệm của những câu đúng, còn bài học và nhiệm vụ thì chưa tính
            ProfileManager.addXp(score * 4); ProfileManager.save()
            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
            return
        }
        p.exercisesDoneTotal++; p.starsBank += starReward; p.petXp += 15
        if (mode == ExerciseEngine.Mode.PATHTEST) p.pathTestPassed = 1
        else lesson?.let { l ->
            val key = "${l.id}:${mode.id}"
            p.exerciseStars[key] = maxOf(p.exerciseStars[key] ?: 0, earnedStars)
            ProfileManager.completeLesson(l.id, earnedStars)
        }
        ProfileManager.addXp(score * 8 + earnedStars * 6)
        ProfileManager.markDailyQuestStep(if (mode == ExerciseEngine.Mode.STORY_COMP) 1 else 0)
        if (mode == ExerciseEngine.Mode.HOMEWORK) { ProfileManager.parentHomeworkWords.clear(); ProfileManager.save() }
        GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
        confetti.post { confetti.burst() }
    }

    private fun renderResultScreen(palette: GlassThemeEngine.Palette) {
        idleHint?.cancel()
        val first = !resultAwarded
        awardOnce()
        val p = ProfileManager.getActiveProfile()
        progressView.bind(1, 1, 0, palette.isDark)

        container.addView(RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(200), ui.sized(214))
            setAccessory(p.equippedAccessory); setRobotColor(p.robotColorId); setMood(if (passed) RobotMascotView.Mood.STAR_EYES else RobotMascotView.Mood.ENCOURAGING)
            setOnClickListener { bounceCheer() }
            if (first && passed) post { bounceCheer() }
        })
        container.addView(ui.text(when (earnedStars) { 3 -> "Xuất sắc!"; 2 -> "Bé giỏi quá!"; 1 -> "Bé qua bài rồi!"; else -> "Chưa qua bài" }, 34f, palette.textPrimary))
        val stars = ui.row(bottom = dp(8))
        for (i in 0 until 3) {
            val on = i < earnedStars
            stars.addView(KidsUiIconView(this).apply {
                val s = ui.sized(if (i == 1) 92 else 74)
                layoutParams = LinearLayout.LayoutParams(s, s).apply { marginStart = dp(4); marginEnd = dp(4) }
                setIcon("star", Color.parseColor(if (on) "#FFB020" else "#D5DEEA"), Color.WHITE, showBadge = true)
                if (first && on) {
                    scaleX = 0f; scaleY = 0f
                    animate().scaleX(1f).scaleY(1f).setStartDelay(180L + i * 220L).setDuration(260L).start()
                }
            })
        }
        container.addView(stars)
        container.addView(ui.text("Đúng ngay $score/$total câu" + if (points.fixed > 0) ", sửa được ${points.fixed} câu" else "", 19f, palette.textPrimary).apply { setPadding(dp(8), 0, dp(8), dp(8)) })
        container.addView(ui.text(if (passed) "Bé nhận được $starReward sao vàng" else "Cần đúng ${points.needed(total)} câu mới qua bài. Mình làm lại nhé!", 20f, Color.parseColor(if (palette.isDark) "#FDE68A" else "#A34A00")).apply {
            background = GlassThemeEngine.candyCard(2, palette, density, 20f)
            setPadding(dp(22), dp(8), dp(22), dp(14))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(22) }
        })

        val nextId = if (guidedMode && passed) KidsTopicCatalog.nextUncompletedLesson(p.completedLessons, p.ageGroup)?.id else null
        if (nextId != null && nextId != lesson?.id) {
            container.addView(ui.bigButton("Học bài tiếp theo", GlassThemeEngine.greenButton(density, 24f)) {
                if (!tapGuard.allow()) return@bigButton
                startActivity(Intent(this, LessonActivity::class.java).putExtra("lesson_id", nextId)); finish()
            })
        } else container.addView(ui.bigButton(if (passed) "Chơi lại" else "Làm lại", GlassThemeEngine.greenButton(density, 24f)) {
            if (!tapGuard.allow()) return@bigButton
            initSessionData(); postRender()
        })
        container.addView(ui.gap(1, dp(10)))
        container.addView(ui.iconButton("home", "Về nhà", GlassThemeEngine.accentButton(palette, density, 24f), weight = 0f, sp = 20f) { finish() })
        if (first && isKid) delayHandler.postDelayed({ if (alive()) speech.speakKidPromptVi(if (passed) "Giỏi lắm! Bé nhận được $starReward sao vàng!" else "Bé đúng $score trên $total câu. Mình làm lại một lần nữa nhé!") }, 700L)
    }

    private companion object {
        const val REQ_MIC = 402
        const val SPEED_MS = 8000L
        val PRAISES = listOf("Giỏi lắm!", "Tuyệt vời!", "Chuẩn luôn!", "Siêu quá!", "Bé đỉnh thật!")
        /** Đề bài thay đổi theo từng câu nên câu nào cũng phải đọc to. */
        val ALWAYS_READ_ALOUD = setOf(QKind.COUNT_COLOR, QKind.STORY_Q, QKind.PREPOSITION, QKind.CATEGORY_SORT, QKind.SITUATION)
        val SHOW_ANSWER_CARD = setOf(QKind.PIC, QKind.SITUATION, QKind.MEAN, QKind.SPELL, QKind.CLOZE, QKind.LISTEN, QKind.TF, QKind.SPEAK)
        val SKILL_OF: Map<QKind, Skill> = mapOf(
            QKind.LISTEN to Skill.LISTEN, QKind.DICTATION to Skill.LISTEN,
            QKind.SPEAK to Skill.SPEAK,
            QKind.PIC to Skill.READ, QKind.SPELL to Skill.READ, QKind.SENTENCE_BUILD to Skill.READ, QKind.CLOZE to Skill.READ,
            QKind.PHONICS_AZ to Skill.READ,
            QKind.MEAN to Skill.WORDS, QKind.TF to Skill.WORDS, QKind.SITUATION to Skill.WORDS, QKind.MATCH to Skill.WORDS
        )
        val VOCAB_KINDS = setOf(QKind.PIC, QKind.SITUATION, QKind.LISTEN, QKind.MEAN, QKind.TF, QKind.SPELL, QKind.CLOZE)
        val RETRY_MODES = setOf(ExerciseEngine.Mode.GUIDED, ExerciseEngine.Mode.REVIEW, ExerciseEngine.Mode.MIX, ExerciseEngine.Mode.LISTEN, ExerciseEngine.Mode.PIC, ExerciseEngine.Mode.NUMBER_HUNT, ExerciseEngine.Mode.COLOR_HUNT, ExerciseEngine.Mode.PICTURE_HUNT)
        /** Số và màu có cả trăm câu ngẫu nhiên, không đưa vào thẻ ôn từ vựng. */
        val NO_REVIEW_MODES = setOf(ExerciseEngine.Mode.NUMBER_HUNT, ExerciseEngine.Mode.COLOR_HUNT)
    }
}
