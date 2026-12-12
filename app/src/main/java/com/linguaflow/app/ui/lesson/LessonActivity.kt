package com.linguaflow.app.ui.lesson

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.audio.EchoRecorderManager
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.engine.SpeechDiffEvaluator
import com.linguaflow.app.core.model.Lesson
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.exercise.ExerciseActivity
import com.linguaflow.app.ui.kids.BubblePopActivity
import com.linguaflow.app.ui.kids.MemoryFlipActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.visual.SceneIllustrationView
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.SmartVisualCardView

class LessonActivity : AppCompatActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var lesson: Lesson
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var rolePlayMode = false
    private var tvPronFeedback: TextView? = null
    private var tvRoleStatus: TextView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)

        val lid = intent.getStringExtra("lesson_id") ?: "animals"
        lesson = LessonsDatabase.getLessonById(this, lid) ?: CurriculumRepository.getLesson(lid) ?: CurriculumRepository.getAllLessons().first()
        ProfileManager.enrollLessonVocabToSrs(lesson); ProfileManager.markDailyQuestStep(0); ProfileManager.recordSkillProgress(vocab = 1)

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        render()
    }

    override fun onDestroy() { super.onDestroy(); speech.release() }

    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        rootLayout.background = GlassThemeEngine.auroraBackground(palette)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply {
            text = "Bài ${lesson.no} · ${lesson.title} (${lesson.vi})"; setTextColor(palette.textPrimary)
        }

        container.removeAllViews()

        // 1. 16-Theme Interactive Scene
        container.addView(SceneIllustrationView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(224)).apply { bottomMargin = dp(12) }
            bindLesson(lesson) { item ->
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                speech.speakEnglish(item.en)
                val heard = p.heardWordsByLesson.getOrPut(lesson.id) { mutableSetOf() }
                heard.add(item.en)
                if (heard.size >= 5) ProfileManager.setLessonGoal(lesson.id, 0, true)
                ProfileManager.save()
            }
        })

        // 2. Smart Visual Vocab Cards + Turtle Slow 0.6x
        val vocabCard = makeCard(palette)
        vocabCard.addView(makeTitle("📘 Từ vựng chính (${lesson.vocab.size} từ)", palette, 16.5f))
        vocabCard.addView(makeSub("Chạm loa Xanh để nghe chuẩn · Chạm Rùa Xanh lá để nghe chậm 0.6x.", palette, 13f))
        lesson.vocab.forEachIndexed { vIdx, v ->
            val candy = GlassThemeEngine.candyPalette(vIdx, palette.isDark)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = GlassThemeEngine.candyCard(vIdx, palette, density, 18f); setPadding(dp(10), dp(10), dp(10), dp(12))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(9) }
                GlassTouchHelper.attachSpring(this)
            }
            row.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)); bind(v, palette.isDark) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) } }
            col.addView(TextView(this).apply { text = v.en; textSize = 19f; setTypeface(null, Typeface.BOLD); setTextColor(candy.titleInk) })
            col.addView(TextView(this).apply { text = "${v.ipa} · ${v.vi}"; textSize = 13.5f; setTextColor(candy.subInk); setPadding(0, dp(2), 0, 0) })
            row.addView(col)
            row.addView(KidsUiIconView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(8) }
                setIcon("speaker", Color.parseColor("#2563EB"), Color.WHITE, showBadge = true)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(v.en) }
            })
            row.addView(KidsUiIconView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
                setIcon("turtle", Color.parseColor("#16A34A"), Color.WHITE, showBadge = true)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakSlowTurtle(v.en) }
            })
            row.setOnClickListener { speech.speakEnglish(v.en) }
            vocabCard.addView(row)
        }
        container.addView(vocabCard)

        // 3. Grammar tip
        if (lesson.grammarNote.isNotBlank()) {
            val gCard = makeCard(palette)
            gCard.addView(makeTitle("💡 Mẫu câu cần nhớ", palette, 15.5f))
            gCard.addView(makeSub(lesson.grammarNote, palette, 14f))
            container.addView(gCard)
        }

        // 4. Role-Matched Dialogue + Role-Play Mode
        val dlgCard = makeCard(palette)
        val dlgHead = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        dlgHead.addView(makeTitle("💬 Hội thoại mẫu", palette, 16.5f).apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) })
        dlgHead.addView(TextView(this).apply {
            text = if (rolePlayMode) "🎭 Đang Đóng vai" else "🎭 Bật Đóng vai"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(if (rolePlayMode) Color.WHITE else palette.textPrimary)
            background = if (rolePlayMode) GlassThemeEngine.accentButton(palette, density, 16f) else GlassThemeEngine.glassCard(palette, density, 16f)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener { rolePlayMode = !rolePlayMode; postRender() }
        })
        dlgCard.addView(dlgHead)

        if (rolePlayMode) {
            tvRoleStatus = makeSub("🎭 Đóng vai: Máy đọc câu 1, bé bấm 🎤 đáp câu 2 nhé!", palette, 13f)
            dlgCard.addView(tvRoleStatus)
        }
        lesson.dialogue.forEachIndexed { idx, line ->
            val isUserTurn = rolePlayMode && idx == 1
            val lineRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            }
            lineRow.addView(TextView(this).apply { text = line.avatar; textSize = 28f; setPadding(0, 0, dp(10), 0) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(makeSub(if (isUserTurn) "${line.roleLabel} (LƯỢT BÉ NÓI 🎤)" else line.roleLabel, palette, 11.5f))
            col.addView(makeTitle(line.en, palette, 15f))
            col.addView(makeSub(line.vi, palette, 12.5f))
            lineRow.addView(col)
            lineRow.addView(KidsUiIconView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
                setIcon(if (isUserTurn) "mic" else "speaker", if (isUserTurn) Color.parseColor("#16A34A") else Color.parseColor("#2563EB"), Color.WHITE, showBadge = true)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { if (isUserTurn) startPronunciationMic(line.en, true) else speech.speakEnglish(line.en) }
            })
            dlgCard.addView(lineRow)
        }
        if (rolePlayMode && lesson.dialogue.size >= 2) {
            dlgCard.addView(makeAccentBtn("▶ Bắt đầu lượt Đóng vai", palette) {
                speech.speakEnglish(lesson.dialogue[0].en)
                tvRoleStatus?.text = "🤖 ${lesson.dialogue[0].roleLabel}: “${lesson.dialogue[0].en}” — Đến lượt bé bấm 🎤 ở câu 2!"
            })
        }
        container.addView(dlgCard)

        // 5. Pronunciation Practice
        val sayCard = makeCard(palette)
        sayCard.addView(makeTitle("🎤 Luyện nói & Chấm từng từ", palette, 16.5f))
        sayCard.addView(makeTitle("“${lesson.practiceSentence}”", palette, 20f).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(4)) })
        val spRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
        }
        spRow.addView(makeSmallBtn("🔊 Nghe mẫu", palette) { speech.speakEnglish(lesson.practiceSentence) })
        spRow.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        spRow.addView(makeSmallBtn("🐢 Rùa chậm 0.6x", palette) { speech.speakSlowTurtle(lesson.practiceSentence) })
        sayCard.addView(spRow)
        sayCard.addView(makeAccentBtn("🎤 Bấm để bé nói theo", palette) { startPronunciationMic(lesson.practiceSentence, false) })
        val echoRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        echoRow.addView(makeSmallBtn("🔴 Thu Echo 3s", palette) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 401); return@makeSmallBtn }
            EchoRecorderManager.record3Seconds(
                onStart = { tvPronFeedback?.text = "🔴 Đang thu giọng bé trong 3 giây..." },
                onFinished = { ok ->
                    if (ok) {
                        tvPronFeedback?.text = "🔊 Đang phát luân phiên: Giọng mẫu ➡ Giọng bé!"
                        speech.speakEnglish(lesson.practiceSentence)
                        container.postDelayed({ EchoRecorderManager.playLastRecording { tvPronFeedback?.text = "✨ Bé nghe lại giọng mình thấy hay không nào?" } }, 1800L)
                    } else tvPronFeedback?.text = "Không thu được giọng nói. Bé thử lại nhé!"
                }
            )
        })
        echoRow.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        echoRow.addView(makeSmallBtn("▶ Nghe lại giọng bé", palette) {
            if (EchoRecorderManager.hasRecording()) EchoRecorderManager.playLastRecording()
            else Toast.makeText(this, "Bé bấm 'Thu Echo 3s' trước nhé!", Toast.LENGTH_SHORT).show()
        })
        sayCard.addView(echoRow)
        tvPronFeedback = makeSub("Chấm từng từ: XANH = chuẩn · VÀNG = gần đúng · ĐỎ = cần luyện thêm.", palette, 13.5f).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0)
        }
        sayCard.addView(tvPronFeedback)
        container.addView(sayCard)

        // 6. Goals & Sticker Unlock
        val goalCard = makeCard(palette)
        goalCard.addView(makeTitle("🎯 Mục tiêu bài học (đủ 4/4 nhận Sticker ${lesson.emoji}!)", palette, 15.5f))
        val goalStates = p.lessonGoals.getOrPut(lesson.id) { mutableListOf(false, false, false, false) }
        lesson.goals.forEachIndexed { idx, gText ->
            goalCard.addView(CheckBox(this).apply {
                text = gText; isChecked = goalStates.getOrElse(idx) { false }; setTextColor(palette.textPrimary)
                setOnCheckedChangeListener { _, checked ->
                    val completed = ProfileManager.setLessonGoal(lesson.id, idx, checked)
                    GlassSoundSynth.play(if (completed) GlassSoundSynth.Kind.FANFARE else GlassSoundSynth.Kind.TICK)
                    if (completed) Toast.makeText(this@LessonActivity, "🎉 Tuyệt vời! Bé nhận Sticker ${lesson.emoji} + 50 XP + 5 ⭐!", Toast.LENGTH_LONG).show()
                }
            })
        }
        container.addView(goalCard)

        // 7. Practice + Kids Mini-Games + Prev/Next
        val ctaCard = makeCard(palette)
        ctaCard.addView(makeAccentBtn("✍️ Làm bài tập bài này ➜", palette) {
            startActivity(Intent(this, ExerciseActivity::class.java).putExtra("lesson_id", lesson.id).putExtra("mode", ExerciseEngine.Mode.MIX.id))
        })
        val gameRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        gameRow.addView(makeSmallBtn("🫧 Bubble Pop", palette) { startActivity(Intent(this, BubblePopActivity::class.java).putExtra("lesson_id", lesson.id)) })
        gameRow.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        gameRow.addView(makeSmallBtn("🃏 Memory Flip", palette) { startActivity(Intent(this, MemoryFlipActivity::class.java).putExtra("lesson_id", lesson.id)) })
        ctaCard.addView(gameRow)

        val prevId = LessonsDatabase.getAdjacentLessonId(this, lesson.id, -1)
        val nextId = LessonsDatabase.getAdjacentLessonId(this, lesson.id, +1)
        val navRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } }
        if (prevId != null) navRow.addView(makeSmallBtn("⬅ Bài trước", palette) { LessonsDatabase.getLessonById(this, prevId)?.let { lesson = it; ProfileManager.enrollLessonVocabToSrs(lesson); ProfileManager.markDailyQuestStep(0); ProfileManager.recordSkillProgress(vocab = 1); postRender() } })
        if (prevId != null && nextId != null) navRow.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        if (nextId != null) navRow.addView(makeSmallBtn("Bài tiếp theo ➡", palette) { LessonsDatabase.getLessonById(this, nextId)?.let { lesson = it; ProfileManager.enrollLessonVocabToSrs(lesson); ProfileManager.markDailyQuestStep(0); ProfileManager.recordSkillProgress(vocab = 1); postRender() } })
        ctaCard.addView(navRow)
        container.addView(ctaCard)
    }

    private fun startPronunciationMic(targetSentence: String, isRolePlay: Boolean) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 401)
            Toast.makeText(this, "Vui lòng cấp quyền Micro rồi bấm nói lại nhé!", Toast.LENGTH_SHORT).show(); return
        }
        val p = ProfileManager.getActiveProfile()
        speech.startListening(
            onStart = { (if (isRolePlay) tvRoleStatus else tvPronFeedback)?.text = "🎙️ Robot Lingua đang nghe bé nói..." },
            onResult = { spoken ->
                val eval = SpeechDiffEvaluator.evaluate(targetSentence, spoken, kidFriendly = p.kidsUiEnabled)
                val sb = SpannableStringBuilder("Độ chuẩn: ${eval.accuracyPercent}%  |  ")
                for (tok in eval.tokens) {
                    val s = sb.length; sb.append(tok.targetWord).append(" ")
                    val c = when (tok.status) {
                        SpeechDiffEvaluator.TokenStatus.CORRECT -> Color.parseColor("#16A34A")
                        SpeechDiffEvaluator.TokenStatus.CLOSE -> Color.parseColor("#D97706")
                        SpeechDiffEvaluator.TokenStatus.MISSING -> Color.parseColor("#DC2626")
                    }
                    sb.setSpan(ForegroundColorSpan(c), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                sb.append("\n").append(eval.encouragementVi)
                (if (isRolePlay) tvRoleStatus else tvPronFeedback)?.text = sb
                if (eval.passed) {
                    GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2)
                    p.speakSuccessTotal++; ProfileManager.setLessonGoal(lesson.id, 2, true); ProfileManager.addXp(20)
                } else {
                    GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                    ProfileManager.recordMissedPronunciation(eval.missedWords)
                    if (p.kidsUiEnabled) speech.speakSlowTurtle(targetSentence)
                }
            },
            onError = { err -> (if (isRolePlay) tvRoleStatus else tvPronFeedback)?.text = err },
            onEnd = {}
        )
    }

    private fun makeCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 20f); setPadding(dp(16), dp(14), dp(16), dp(14))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTypeface(null, Typeface.BOLD); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary); setPadding(0, dp(2), 0, 0) }
    private fun makeAccentBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        background = GlassThemeEngine.accentButton(p, density, 14f); setPadding(dp(14), dp(12), dp(14), dp(12))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
    private fun makeSmallBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(p.textPrimary)
        background = GlassThemeEngine.glassCard(p, density, 12f); setPadding(dp(12), dp(10), dp(12), dp(10))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
}
