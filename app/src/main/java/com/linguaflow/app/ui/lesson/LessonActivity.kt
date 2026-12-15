package com.linguaflow.app.ui.lesson

import android.Manifest
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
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
import com.linguaflow.app.ui.exercise.ExerciseActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import android.widget.FrameLayout
import com.linguaflow.app.ui.theme.SpeechBubbleDrawable
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * LinguaFlow Kids v6.0.0 — Focused 4-Minute Guided Lesson Stage 1:
 * - Distraction-free Single-Card Focus (NO bottom nav bar, NO clutter!)
 * - 5 Sunny Progress Dots at top
 * - Huge 210dp 2.5D Storybook Picture Card (auto-speaks on open + tap artwork directly to bounce & hear!)
 * - Big round Sky-Blue Speaker & Mint-Green Turtle 0.6x buttons
 * - Giant 3D green "Tiếp theo ▶" button with 320ms DoubleTapGuard & 5s IdleVoiceHint!
 * - Seamless handoff to Guided Practice ("Thực hành ngay ▶") after the final word!
 */
class LessonActivity : AppCompatActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private var skyBackdrop: ScenicBackdropView? = null
    private lateinit var container: LinearLayout
    private lateinit var lesson: Lesson

    private var cardIdx = 0
    private var showDialogueMode = false
    private val tapGuard = DoubleTapGuard(320L)
    private lateinit var idleHint: IdleVoiceHintController
    private var tvEchoStatus: TextView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)

        idleHint = IdleVoiceHintController(5200L) {
            if (!isFinishing && !isDestroyed && !showDialogueMode) {
                if (ProfileManager.getActiveProfile().kidsUiEnabled && ProfileManager.kidVoiceGuideEnabled) {
                    speech.speakKidPromptVi("Bé chạm vào tranh để nghe, hoặc bấm nút xanh để tiếp tục nhé!")
                }
            }
        }

        val lid = intent.getStringExtra("lesson_id") ?: "hello"
        lesson = LessonsDatabase.getLessonById(this, lid)
            ?: CurriculumRepository.getLesson(lid)
            ?: CurriculumRepository.getAllLessons().first()

        ProfileManager.enrollLessonVocabToSrs(lesson)
        ProfileManager.markDailyQuestStep(0) // Step 1 (1. Học)
        ProfileManager.recordSkillProgress(vocab = 1)

        val outer = FrameLayout(this)
        val bg = ScenicBackdropView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        skyBackdrop = bg
        val shell = layoutInflater.inflate(R.layout.activity_scroll_shell, outer, false)
        outer.addView(bg); outer.addView(shell)
        setContentView(outer)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener {
            idleHint.cancel(); finish()
        }

        render()
        autoSpeakCurrentCard()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 401 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Đã bật Micro! Bấm lại nút Thu Echo 3s để thu giọng bé nhé!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPause() {
        super.onPause()
        idleHint.cancel()
        speech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        idleHint.cancel()
        speech.release()
    }

    private fun postRender(speakWord: Boolean = false) {
        container.post {
            if (!isFinishing && !isDestroyed) {
                render()
                if (speakWord) autoSpeakCurrentCard()
            }
        }
    }

    private fun autoSpeakCurrentCard() {
        if (showDialogueMode) return
        val v = lesson.vocab.getOrNull(cardIdx) ?: return
        container.postDelayed({ if (!isFinishing && !isDestroyed) speech.speakEnglish(v.en) }, 240L)
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        idleHint.cancel()

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        skyBackdrop?.setScenic("bg_home_sky", cornerRadiusDp = 0f, isDark = palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply {
            text = "Bài ${lesson.no} · ${lesson.title}"
            setTextColor(palette.textPrimary)
        }

        container.removeAllViews()

        if (showDialogueMode) {
            renderDialogueAndEcho(palette)
            return
        }

        val words = lesson.vocab
        if (words.isEmpty()) return
        val idx = cardIdx.coerceIn(0, words.lastIndex)
        val v = words[idx]
        val isYoungKid = p.kidsUiEnabled && (p.ageGroup == "4-6" || p.ageGroup == "3-5")

        // 1. Clean 5-Dot Sunny Progress Indicator
        val dotRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4); bottomMargin = dp(14)
            }
        }
        for (i in words.indices) {
            val active = i == idx
            val done = i < idx
            val dotSize = if (active) dp(18) else dp(12)
            dotRow.addView(View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(when {
                        active -> Color.parseColor("#F59E0B")
                        done -> Color.parseColor("#2DBB6F")
                        else -> Color.parseColor(if (palette.isDark) "#475569" else "#CBD5E1")
                    })
                }
                layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                    marginStart = dp(6); marginEnd = dp(6)
                }
                setOnClickListener {
                    if (i != cardIdx) {
                        idleHint.cancel()
                        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                        cardIdx = i
                        postRender(speakWord = true)
                    }
                }
            })
        }
        container.addView(dotRow)

        // 2. ONE Huge Focused 2.5D Picture Card (Tap Directly on Artwork to Bounce & Hear!)
        val focusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette, density, 28f)
            cameraDistance = 10000f * density
            setPadding(dp(20), dp(22), dp(20), dp(24))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(18)
            }
        }
        focusCard.setOnTouchListener { v, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    val nx = ((ev.x / v.width.coerceAtLeast(1)) - 0.5f) * 2f
                    val ny = ((ev.y / v.height.coerceAtLeast(1)) - 0.5f) * 2f
                    v.rotationY = (nx * 6.5f).coerceIn(-7f, 7f)
                    v.rotationX = (-ny * 6.5f).coerceIn(-7f, 7f)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().rotationX(0f).rotationY(0f).setDuration(220L).start()
                }
            }
            false
        }

        val artView = SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(216), dp(216)).apply { bottomMargin = dp(16) }
            bind(v, palette.isDark)
        }
        artView.setOnClickListener {
            idleHint.noteUserInteraction()
            val sx = ObjectAnimator.ofFloat(artView, "scaleX", 1f, 1.07f, 1f).setDuration(240L)
            val sy = ObjectAnimator.ofFloat(artView, "scaleY", 1f, 1.07f, 1f).setDuration(240L)
            AnimatorSet().apply { playTogether(sx, sy); start() }
            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
            speech.speakEnglish(v.en)
        }
        focusCard.addView(artView)

        focusCard.addView(TextView(this).apply {
            text = v.en
            textSize = 34f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(Color.parseColor(if (palette.isDark) "#7DD3FC" else "#1D4ED8"))
        })

        // Hide IPA clutter for young pre-readers (3–6y); show for older kids (7–10y+)
        if (!isYoungKid && v.ipa.isNotBlank()) {
            focusCard.addView(TextView(this).apply {
                text = v.ipa; textSize = 15f; gravity = Gravity.CENTER; setTextColor(palette.textSecondary)
                setPadding(0, dp(2), 0, 0)
            })
        }

        focusCard.addView(TextView(this).apply {
            text = v.vi
            textSize = 19f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(palette.textSecondary)
            setPadding(0, dp(4), 0, 0)
        })
        val deckWrap = FrameLayout(this).apply {
            clipChildren = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(14)
            }
        }
        val backDeckCard = View(this).apply {
            background = GlassThemeEngine.candyCard(2, palette, density, 28f)
            rotation = -2.4f
            alpha = 0.78f
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(330)).apply {
                topMargin = dp(6); marginStart = dp(6); marginEnd = dp(6)
            }
        }
        focusCard.layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        deckWrap.addView(backDeckCard)
        deckWrap.addView(focusCard)
        container.addView(deckWrap)

        // 3. Two Wide Tactile 3D Audio Pills (Blue "Nghe lại" & Mint "Rùa chậm 0.6x" — Matches Sketch!)
        val audioRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(14)
            }
        }
        fun makeAudioPill(icon: String, label: String, bg: android.graphics.drawable.Drawable, onTap: () -> Unit) = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = bg
            setPadding(dp(12), dp(11), dp(14), dp(13))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            GlassTouchHelper.attachSpring(this)
            addView(KidsUiIconView(this@LessonActivity).apply {
                layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply { marginEnd = dp(7) }
                setIcon(icon, Color.TRANSPARENT, Color.WHITE, false)
            })
            addView(TextView(this@LessonActivity).apply {
                text = label; textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            })
            setOnClickListener {
                idleHint.noteUserInteraction()
                GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                onTap()
            }
        }
        audioRow.addView(makeAudioPill("speaker", "Nghe lại", GlassThemeEngine.accentButton(palette, density, 18f)) { speech.speakEnglish(v.en) })
        audioRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(10), 1) })
        audioRow.addView(makeAudioPill("turtle", "Rùa chậm 0.6x", GlassThemeEngine.greenButton(density, 18f)) { speech.speakSlowTurtle(v.en) })
        container.addView(audioRow)

        // 4. ONE Giant 3D Green Primary Action Button (320ms Double-Tap Guard!)
        val isLast = idx >= words.lastIndex
        val btnNext = TextView(this).apply {
            text = if (isLast) "Thực hành ngay ▶" else "Tiếp theo ▶"
            textSize = 19f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 22f)
            setPadding(dp(20), dp(16), dp(20), dp(19))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                if (!tapGuard.allow()) return@setOnClickListener
                idleHint.cancel()
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                if (!isLast) {
                    cardIdx++
                    postRender(speakWord = true)
                } else {
                    ProfileManager.setLessonGoal(lesson.id, 0, true)
                    val targetMode = if (lesson.isAbstractLesson) ExerciseEngine.Mode.MIX.id else ExerciseEngine.Mode.LISTEN.id
                    startActivity(
                        Intent(this@LessonActivity, ExerciseActivity::class.java)
                            .putExtra("lesson_id", lesson.id)
                            .putExtra("mode", targetMode)
                            .putExtra("guided", true)
                    )
                    finish()
                }
            }
        }
        if (idx > 0) {
            val navRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            val btnPrev = KidsUiIconView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(54), dp(54)).apply { marginEnd = dp(10) }
                setIcon("back", Color.parseColor(if (palette.isDark) "#334155" else "#E2E8F0"), Color.parseColor(if (palette.isDark) "#E2E8F0" else "#334155"), showBadge = true)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (!tapGuard.allow()) return@setOnClickListener
                    idleHint.cancel()
                    GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                    cardIdx = (cardIdx - 1).coerceAtLeast(0)
                    postRender(speakWord = true)
                }
            }
            btnNext.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            navRow.addView(btnPrev)
            navRow.addView(btnNext)
            container.addView(navRow)
        } else {
            container.addView(btnNext)
        }

        // Cheering Robot Lingua + Pointer Speech Bubble at Bottom (Matches Sketch!)
        val cheerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(10)
            }
        }
        val cheerBot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(74), dp(80)).apply { marginEnd = dp(6) }
            setAccessory(p.equippedAccessory)
            setMood(if (isLast) RobotMascotView.Mood.STAR_EYES else RobotMascotView.Mood.HAPPY)
        }
        cheerBot.setOnClickListener { cheerBot.bounceCheer(); speech.speakEnglish(v.en) }
        val cheerBubble = TextView(this).apply {
            text = if (isLast) "Tuyệt vời! Sẵn sàng thực hành nhận +5 ⭐!" else "Chạm tranh để nghe lại “${v.en}” nhé! ⭐"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1E293B"))
            background = SpeechBubbleDrawable(Color.WHITE, Color.parseColor("#93C5FD"), 14f * density, tailOnLeft = true)
            setPadding(dp(18), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        cheerRow.addView(cheerBot); cheerRow.addView(cheerBubble)
        container.addView(cheerRow)

        // Arm 5-second Idle Voice Hint pulsing the green Next button!
        idleHint.arm(btnNext)

        // Subtle secondary link for older kids / adults (7-10+ or non-kids mode) to open Dialogue & Echo Studio
        if (!isYoungKid) {
            container.addView(TextView(this).apply {
                text = "Xem hội thoại & Phòng thu Echo"
                textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(palette.textSecondary); setPadding(dp(12), dp(14), dp(12), dp(6))
                setOnClickListener { showDialogueMode = true; postRender() }
            })
        }
    }

    private fun renderDialogueAndEcho(palette: GlassThemeEngine.Palette) {
        val dlgCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 22f)
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        dlgCard.addView(TextView(this).apply { text = "Hội thoại mẫu · ${lesson.practiceSentence}"; textSize = 16.5f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); setPadding(0, 0, 0, dp(8)) })
        for (line in lesson.dialogue) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = GlassThemeEngine.candyCard(0, palette, density, 16f); setPadding(dp(12), dp(10), dp(10), dp(12))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(TextView(this).apply { text = "${line.roleLabel}: ${line.en}"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary) })
            col.addView(TextView(this).apply { text = line.vi; textSize = 13f; setTextColor(palette.textSecondary) })
            row.addView(col)
            row.addView(KidsUiIconView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginStart = dp(8) }
                setIcon("speaker", Color.parseColor("#2563EB"), Color.WHITE, true)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { speech.speakEnglish(line.en) }
            })
            dlgCard.addView(row)
        }

        // Echo 3-second studio
        tvEchoStatus = TextView(this).apply { text = "Thu âm Echo 3s để nghe luân phiên Giọng mẫu ↔ Giọng bé:"; textSize = 13.5f; setTextColor(palette.textSecondary); setPadding(0, dp(6), 0, dp(8)) }
        dlgCard.addView(tvEchoStatus)
        val echoRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        echoRow.addView(TextView(this).apply {
            text = "Thu Echo 3s"; textSize = 14f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.warmButton(density, 14f); setPadding(dp(12), dp(11), dp(12), dp(13))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                if (ContextCompat.checkSelfPermission(this@LessonActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this@LessonActivity, arrayOf(Manifest.permission.RECORD_AUDIO), 401); return@setOnClickListener
                }
                EchoRecorderManager.record3Seconds(
                    onStart = { tvEchoStatus?.text = "Đang thu giọng bé trong 3 giây..." },
                    onFinished = { ok ->
                        if (ok) {
                            tvEchoStatus?.text = "Đang phát luân phiên: Giọng mẫu → Giọng bé!"
                            speech.speakEnglish(lesson.practiceSentence)
                            container.postDelayed({ EchoRecorderManager.playLastRecording { tvEchoStatus?.text = "Giọng bé nghe hay quá!" } }, 1800L)
                        } else tvEchoStatus?.text = "Chưa thu được giọng nói. Thử lại nhé!"
                    }
                )
            }
        })
        echoRow.addView(TextView(this).apply {
            text = "Quay lại thẻ tranh"; textSize = 14f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(palette.textPrimary)
            background = GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(12), dp(11), dp(12), dp(13))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { showDialogueMode = false; postRender() }
        })
        dlgCard.addView(echoRow)
        container.addView(dlgCard)
    }
}
