package com.linguaflow.app.ui.kids

import android.animation.ObjectAnimator
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.core.profile.look
import com.linguaflow.app.ui.common.KidsActivity
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.ConfettiOverlayView
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/** Ghép vần: nghe từ, nhìn tranh rồi tự xếp các chữ cái đúng thứ tự. Xếp sai chữ nào thì chữ đó không vào ô. */
class CvcBlendingActivity : KidsActivity() {
    override val dockMain = listOf("Từ tiếp theo", "Nghe lại")
    override val dockSide = listOf("Đọc chậm")


    private lateinit var speech: NativeSpeechEngine
    private lateinit var ui: KidsUi
    private lateinit var container: LinearLayout
    private var words: List<ExerciseBankRepository.CvcWord> = emptyList()
    private var idx = 0
    private var letters = listOf<String>()
    /** Vị trí trong [letters] của những chữ đã xếp đúng. */
    private val placed = mutableListOf<Int>()
    private var mistakes = 0
    /** Số từ xếp đúng ngay, không nhầm chữ nào. */
    private var clean = 0
    private var confetti: ConfettiOverlayView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = ui.dp(v)
    private val word get() = words[idx % words.size]
    private val parts get() = listOf(word.c1, word.v, word.c2)
    private val solved get() = placed.size == parts.size

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ExerciseBankRepository.init(this); ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        ui = KidsUi(this)
        words = ExerciseBankRepository.getAllCvcWords().shuffled()
        setContentView(R.layout.activity_scroll_shell)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        if (words.isEmpty()) { finish(); return }
        startWord()
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }

    private fun startWord() {
        placed.clear(); mistakes = 0
        // Trộn cho tới khi khác thứ tự đúng, nếu không bé chỉ cần chạm lần lượt từ trái sang
        letters = generateSequence { parts.shuffled() }.take(12).firstOrNull { it != parts } ?: parts.reversed()
        render()
        val asked = idx
        container.postDelayed({ if (!isFinishing && !isDestroyed && asked == idx && !solved) speech.speakEnglish(word.word) }, 300L)
    }

    private fun onLetter(at: Int, view: View) {
        if (solved || at in placed) return
        if (letters[at] != parts[placed.size]) {
            mistakes++
            GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
            ObjectAnimator.ofFloat(view, "translationX", 0f, -14f, 14f, -10f, 10f, 0f).setDuration(240L).start()
            speech.speakSlowTurtle(word.word)
            return
        }
        placed += at
        if (!solved) { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakSlowTurtle(letters[at]); render(); return }
        if (mistakes == 0) {
            clean++
            ProfileManager.getActiveProfile().starsBank += 1
            if (clean >= GOAL) ProfileManager.markDailyQuestStep(1)
            ProfileManager.addXp(10); ProfileManager.save()
        }
        GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2)
        render()
        if (mistakes == 0) confetti?.burst()
        speech.speakSlowTurtle("${word.c1}. ${word.v}. ${word.c2}. ${word.word}")
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        findViewById<ScenicBackdropView>(R.id.shell_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Ghép vần"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        body.addView(ui.robotPrompt(
            if (solved) "${word.word}  ${word.ipa}" else "Nghe rồi xếp chữ thành từ nhé!",
            if (solved) word.vi else "Chạm vào đây để nghe lại",
            ProfileManager.getActiveProfile().look, if (solved) RobotMascotView.Mood.STAR_EYES else RobotMascotView.Mood.LISTENING, palette
        ) { speech.speakEnglish(word.word) })
        val art = ui.artSize(190, reservedDp = 520, min = 120)
        body.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(art, art).apply { bottomMargin = dp(12) }
            bindSpec(word.visualSpec, "🧩", palette.isDark)
            contentDescription = word.vi
            setOnClickListener { speech.speakEnglish(word.word) }
        })

        val slot = ui.sized(78)
        body.addView(ui.row(bottom = dp(14)).apply {
            parts.indices.forEach { i ->
                val letter = placed.getOrNull(i)?.let { letters[it] }
                addView(if (letter != null) block(letter, slot, palette) { speech.speakSlowTurtle(letter) } else ui.text("", 40f, palette.textPrimary).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = 18f * density
                        setColor(if (palette.isDark) Color.parseColor("#22315C") else Color.WHITE)
                        setStroke(dp(2), Color.parseColor("#8FB4E8"), 7f * density, 5f * density)
                    }
                    layoutParams = LinearLayout.LayoutParams(slot, slot)
                })
                if (i < parts.lastIndex) addView(ui.gap(if (solved) dp(3) else dp(10)))
            }
        })

        if (!solved) {
            body.addView(ui.row(bottom = dp(14)).apply {
                letters.forEachIndexed { i, letter ->
                    addView(block(letter, ui.sized(84), palette) { onLetter(i, it) }.apply { visibility = if (i in placed) View.INVISIBLE else View.VISIBLE })
                    if (i < letters.lastIndex) addView(ui.gap(dp(12)))
                }
            })
            body.addView(ui.row().apply {
                addView(ui.iconButton("speaker", "Nghe lại", GlassThemeEngine.accentButton(palette, density, 20f)) { speech.speakEnglish(word.word) })
                addView(ui.gap(dp(10)))
                addView(ui.iconButton("turtle", "Đọc chậm", GlassThemeEngine.pinkButton(density, 20f)) { speech.speakSlowTurtle(word.word) })
            })
        } else {
            body.addView(ui.text(if (mistakes == 0) "Đúng ngay! +1 ⭐" else "Đúng rồi! Nhầm $mistakes lần nên chưa có sao", 20f, Color.parseColor(if (palette.isDark) "#FDE68A" else "#A34A00")).apply { setPadding(0, 0, 0, dp(12)) })
            body.addView(ui.bigButton("Từ tiếp theo", GlassThemeEngine.greenButton(density, 24f), sp = 24f) { if (solved) { idx++; startWord() } })
        }
        body.addView(ui.text(if (clean >= GOAL) "Xếp đúng ngay $clean từ rồi!" else "Xếp đúng ngay $clean/$GOAL từ", 17f, palette.textPrimary).apply { setPadding(0, dp(12), 0, 0) })

        container.addView(FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(body, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
            addView(ConfettiOverlayView(context).also { confetti = it }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(360)))
        })
    }

    /** Nguyên âm màu cam, phụ âm màu xanh. */
    private fun block(letter: String, size: Int, palette: GlassThemeEngine.Palette, onTap: (View) -> Unit) = ui.text(letter, 40f, Color.WHITE).apply {
        val vowel = letter.firstOrNull()?.let { ExerciseEngine.isVowel(it) } == true
        background = if (vowel) GlassThemeEngine.warmButton(density, 18f) else GlassThemeEngine.accentButton(palette, density, 18f)
        setPadding(0, 0, 0, dp(6))
        contentDescription = "Chữ $letter"
        layoutParams = LinearLayout.LayoutParams(size, size)
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { onTap(it) }
    }

    private companion object { const val GOAL = 3 }
}
