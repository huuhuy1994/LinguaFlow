package com.linguaflow.app.ui.lesson

import android.Manifest
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.EchoRecorderManager
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.model.Lesson
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.common.DoubleTapGuard
import com.linguaflow.app.ui.common.IdleVoiceHintController
import com.linguaflow.app.ui.common.KidsActivity
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.exercise.ExerciseActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.JourneyProgressView
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView
import kotlin.math.abs

/**
 * Học từ mới: mỗi lần một thẻ tranh lớn, tự đọc khi mở.
 * Bé vuốt ngang hoặc bấm nút xanh để sang từ tiếp theo, chạm tranh để nghe lại.
 */
class LessonActivity : KidsActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var ui: KidsUi
    private lateinit var container: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var sheet: FrameLayout
    private lateinit var progressView: JourneyProgressView
    private lateinit var lesson: Lesson
    private lateinit var idleHint: IdleVoiceHintController

    private var cardIdx = 0
    private var slideFrom = 0
    private var showDialogueMode = false
    private val tapGuard = DoubleTapGuard(320L)
    private var tvEchoStatus: TextView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = ui.dp(v)
    private fun alive() = !isFinishing && !isDestroyed

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        ui = KidsUi(this)
        idleHint = IdleVoiceHintController(7000L) {
            if (alive() && !showDialogueMode && ProfileManager.getActiveProfile().kidsUiEnabled) {
                speech.speakKidPromptVi("Bé chạm vào tranh để nghe, hoặc bấm nút xanh để học tiếp nhé!")
            }
        }

        val lid = intent.getStringExtra("lesson_id") ?: "hello"
        lesson = LessonsDatabase.getLessonById(this, lid)
            ?: CurriculumRepository.getLesson(lid)
            ?: CurriculumRepository.getAllLessons().first()
        ProfileManager.enrollLessonVocabToSrs(lesson)
        ProfileManager.markDailyQuestStep(0)
        ProfileManager.recordSkillProgress(vocab = 1)

        setContentView(R.layout.activity_exercise)
        container = findViewById(R.id.ex_container)
        scroll = findViewById(R.id.ex_scroll)
        sheet = findViewById(R.id.ex_sheet)
        progressView = findViewById(R.id.ex_progress)
        val side = ui.sidePadding()
        scroll.setPadding(side, dp(4), side, dp(8))
        findViewById<KidsUiIconView>(R.id.ex_btn_back).apply {
            contentDescription = "Quay lại"
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { goBack() }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goBack()
        })

        render()
        autoSpeakCurrentCard()
    }

    private fun goBack() {
        idleHint.cancel()
        if (showDialogueMode) { showDialogueMode = false; postRender() } else finish()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_MIC && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Đã bật micro. Bé bấm lại nút thu âm nhé!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPause() {
        super.onPause()
        idleHint.cancel()
        EchoRecorderManager.cancel()
        speech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        idleHint.cancel()
        speech.release()
    }

    private fun postRender(speakWord: Boolean = false) {
        container.post {
            if (alive()) {
                render()
                if (speakWord) autoSpeakCurrentCard()
            }
        }
    }

    private fun autoSpeakCurrentCard() {
        if (showDialogueMode) return
        val shown = cardIdx
        val v = lesson.vocab.getOrNull(shown) ?: return
        container.postDelayed({ if (alive() && cardIdx == shown && !showDialogueMode) speech.speakEnglish(v.en) }, 240L)
    }

    private fun move(delta: Int) {
        if (!tapGuard.allow()) return
        idleHint.cancel()
        val target = cardIdx + delta
        if (target < 0) return
        GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
        if (target > lesson.vocab.lastIndex) { startPractice(); return }
        slideFrom = if (delta > 0) 1 else -1
        cardIdx = target
        postRender(speakWord = true)
    }

    private fun startPractice() {
        ProfileManager.setLessonGoal(lesson.id, 0, true)
        startActivity(
            Intent(this, ExerciseActivity::class.java)
                .putExtra("lesson_id", lesson.id)
                .putExtra("mode", ExerciseEngine.Mode.GUIDED.id)
                .putExtra("guided", true)
        )
        finish()
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        idleHint.cancel()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<ScenicBackdropView>(R.id.ex_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<KidsUiIconView>(R.id.ex_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        container.removeAllViews()
        sheet.removeAllViews()
        if (showDialogueMode) { progressView.visibility = View.INVISIBLE; renderDialogueAndEcho(palette); return }
        progressView.visibility = View.VISIBLE

        val words = lesson.vocab
        if (words.isEmpty()) return
        val idx = cardIdx.coerceIn(0, words.lastIndex)
        val v = words[idx]
        val p = ProfileManager.getActiveProfile()
        val young = p.kidsUiEnabled && (p.ageGroup == "4-6" || p.ageGroup == "3-5")
        progressView.bind(idx + 1, words.size + 1, 0, palette.isDark)

        container.addView(ui.text(lesson.vi, 19f, palette.textPrimary).apply { setPadding(0, 0, 0, dp(8)); maxLines = 2 })
        container.addView(buildWordCard(v, young, palette))

        val audio = ui.row(bottom = dp(4))
        audio.addView(ui.iconButton("speaker", "Nghe lại", GlassThemeEngine.accentButton(palette, density, 22f)) { idleHint.noteUserInteraction(); speech.speakEnglish(v.en) })
        audio.addView(ui.gap(dp(10)))
        audio.addView(ui.iconButton("turtle", "Đọc chậm", GlassThemeEngine.pinkButton(density, 22f)) { idleHint.noteUserInteraction(); speech.speakSlowTurtle(v.en) })
        container.addView(audio)
        if (!young) container.addView(ui.text("Hội thoại và thu giọng của bé", 17f, palette.accentEnd).apply {
            minimumHeight = dp(52)
            setPadding(dp(16), dp(12), dp(16), dp(8))
            setOnClickListener { showDialogueMode = true; postRender() }
        })

        // Thanh nút cố định ở dưới, vừa tầm ngón cái
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val side = ui.sidePadding(16)
            setPadding(side, dp(6), side, dp(12))
        }
        if (idx > 0) nav.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(62), dp(62)).apply { marginEnd = dp(12) }
            setIcon("back", Color.WHITE, Color.parseColor("#2563EB"), showBadge = true)
            contentDescription = "Từ trước"
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { move(-1) }
        })
        val next = ui.bigButton(if (idx >= words.lastIndex) "Luyện tập nào!" else "Tiếp theo", GlassThemeEngine.greenButton(density, 24f), sp = 23f) { move(1) }
        next.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        nav.addView(next)
        sheet.addView(nav)
        idleHint.arm(next)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildWordCard(v: com.linguaflow.app.core.model.VocabItem, young: Boolean, palette: GlassThemeEngine.Palette): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette, density, 32f)
            setPadding(dp(16), dp(20), dp(16), dp(22))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(16) }
            contentDescription = "${v.en}: ${v.vi}"
        }
        val size = ui.artSize(280, reservedDp = if (young) 480 else 560)
        val art = SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(size, size).apply { bottomMargin = dp(10) }
            bind(v, palette.isDark)
        }
        card.addView(art)
        card.addView(ui.text(v.en, if (v.en.length > 12) 36f else 46f, Color.parseColor(if (palette.isDark) "#7DD3FC" else "#1D4ED8")))
        if (!young && v.ipa.isNotBlank()) card.addView(ui.text(v.ipa, 17f, palette.textSecondary, bold = false))
        card.addView(ui.text(v.vi, 23f, palette.textSecondary))

        fun sayAgain() {
            idleHint.noteUserInteraction()
            AnimatorSet().apply {
                playTogether(
                    ObjectAnimator.ofFloat(art, "scaleX", 1f, 1.08f, 1f).setDuration(260L),
                    ObjectAnimator.ofFloat(art, "scaleY", 1f, 1.08f, 1f).setDuration(260L)
                )
                start()
            }
            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
            speech.speakEnglish(v.en)
        }

        // Chạm = nghe lại, vuốt ngang = đổi từ. Phải trả về true ở ACTION_DOWN, nếu không thẻ sẽ không nhận
        // được ACTION_UP và bị nghiêng mãi (lỗi của bản trước).
        var downX = 0f; var downY = 0f; var dragging = false
        card.setOnTouchListener { view, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = ev.rawX; downY = ev.rawY; dragging = false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.rawX - downX
                    if (!dragging && abs(dx) > dp(12) && abs(dx) > abs(ev.rawY - downY)) {
                        dragging = true
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    if (dragging) { view.translationX = dx * 0.6f; view.rotation = dx / view.width.coerceAtLeast(1) * 5f }
                }
                MotionEvent.ACTION_UP -> {
                    val dx = ev.rawX - downX
                    val canMove = dx < 0 || cardIdx > 0
                    if (dragging && abs(dx) > dp(64) && canMove) move(if (dx < 0) 1 else -1)
                    else if (!dragging) view.performClick()
                    view.animate().translationX(0f).rotation(0f).setDuration(160L).start()
                }
                MotionEvent.ACTION_CANCEL -> view.animate().translationX(0f).rotation(0f).setDuration(160L).start()
            }
            true
        }
        card.setOnClickListener { sayAgain() }

        if (slideFrom != 0) {
            card.translationX = slideFrom * resources.displayMetrics.widthPixels * 0.5f
            card.alpha = 0f
            card.animate().translationX(0f).alpha(1f).setDuration(200L).start()
            slideFrom = 0
        }
        return card
    }

    private fun renderDialogueAndEcho(palette: GlassThemeEngine.Palette) {
        container.addView(ui.text("Hội thoại", 26f, palette.textPrimary).apply { setPadding(0, 0, 0, dp(10)) })
        lesson.dialogue.forEachIndexed { i, line ->
            val candy = GlassThemeEngine.candyPalette(i % 2, palette.isDark)
            container.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = GlassThemeEngine.candyCard(i % 2, palette, density, 22f)
                setPadding(dp(16), dp(10), dp(12), dp(16))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    // Khung chứa căn giữa, nên phải neo lề trái: nếu không, lề bị cộng hai lần và ô thoại tràn ra ngoài.
                    gravity = Gravity.START
                    bottomMargin = dp(10); if (i % 2 == 0) marginEnd = dp(28) else marginStart = dp(28)
                }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { speech.speakEnglish(line.en) }
                addView(LinearLayout(this@LessonActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    addView(TextView(this@LessonActivity).apply { text = line.en; textSize = 20f; kidsBold(); setTextColor(candy.titleInk) })
                    addView(TextView(this@LessonActivity).apply { text = line.vi; textSize = 16f; setTextColor(candy.subInk) })
                })
                addView(KidsUiIconView(this@LessonActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginStart = dp(8) }
                    setIcon("speaker", candy.badgeBg, Color.WHITE, true)
                })
            })
        }
        container.addView(ui.text(lesson.practiceSentence, 22f, palette.textPrimary).apply { setPadding(0, dp(12), 0, 0) })
        val status = ui.text("Thu 3 giây rồi nghe lại giọng của bé", 17f, palette.textSecondary, bold = false).apply { setPadding(0, dp(2), 0, dp(10)) }
        tvEchoStatus = status
        container.addView(status)
        container.addView(ui.iconButton("mic", "Thu giọng bé", GlassThemeEngine.pinkButton(density, 24f), weight = 0f, sp = 21f) { recordEcho() })
        container.addView(ui.gap(1, dp(10)))
        container.addView(ui.iconButton("back", "Về thẻ tranh", GlassThemeEngine.accentButton(palette, density, 24f), weight = 0f, sp = 19f) { showDialogueMode = false; postRender() })
    }

    private fun recordEcho() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC); return
        }
        speech.stopSpeaking()
        EchoRecorderManager.record3Seconds(
            onStart = { tvEchoStatus?.text = "Đang thu, bé nói đi nào!" },
            onFinished = { ok ->
                if (!alive()) return@record3Seconds
                if (ok) {
                    tvEchoStatus?.text = "Nghe giọng mẫu, rồi tới giọng của bé"
                    // Chờ giọng mẫu đọc xong hẳn mới phát giọng bé, không đoán thời gian như trước.
                    speech.speakEnglish(lesson.practiceSentence) {
                        if (alive()) EchoRecorderManager.playLastRecording { tvEchoStatus?.text = "Giọng bé nghe hay quá!" }
                    }
                } else tvEchoStatus?.text = "Chưa thu được giọng. Bé thử lại nhé!"
            }
        )
    }

    private companion object { const val REQ_MIC = 401 }
}
