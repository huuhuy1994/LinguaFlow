package com.linguaflow.app.ui.kids

import com.linguaflow.app.ui.theme.kidsBold
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.ConfettiOverlayView
import com.linguaflow.app.ui.visual.SmartVisualCardView

class CvcBlendingActivity : KidsActivity() {
    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var words: List<ExerciseBankRepository.CvcWord> = emptyList()
    private var idx = 0; private var blended = false
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()
    private val ui by lazy { com.linguaflow.app.ui.common.KidsUi(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ExerciseBankRepository.init(this); ProfileManager.init(this); speech = NativeSpeechEngine(this)
        words = ExerciseBankRepository.getAllCvcWords().shuffled()
        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root); container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        render()
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }
    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Ghép vần"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val w = words.getOrNull(idx) ?: return
        val wrapper = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        val confetti = ConfettiOverlayView(this).apply { layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(360)) }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette, density, 22f); setPadding(dp(18), dp(18), dp(18), dp(18))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        }
        card.addView(TextView(this).apply { text = "Chạm từng chữ để nghe, rồi ghép lại nhé!"; textSize = 18f; kidsBold(); setTextColor(palette.textSecondary); gravity = Gravity.CENTER })
        card.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(ui.sized(200), ui.sized(200)).apply { topMargin = dp(12); bottomMargin = dp(10) }; bindSpec(w.visualSpec, "🧩", palette.isDark); setOnClickListener { speech.speakEnglish(w.word) } })
        card.addView(TextView(this).apply { text = if (blended) "${w.word.uppercase()}  ${w.ipa}  ·  ${w.vi}" else w.vi; textSize = 24f; kidsBold(); setTextColor(palette.textPrimary); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(14)) })

        val blocksRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(16) } }
        val gap = if (blended) dp(2) else dp(18)
        // Tô màu theo đúng nguyên âm: "ant" có a là nguyên âm chứ không phải chữ đứng giữa.
        listOf(w.c1, w.v, w.c2).forEachIndexed { pos, letter ->
            val isVowel = letter.firstOrNull()?.let { com.linguaflow.app.core.engine.ExerciseEngine.isVowel(it) } == true
            blocksRow.addView(TextView(this).apply {
                text = letter.uppercase(); textSize = 44f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = if (isVowel) GlassThemeEngine.warmButton(density, 18f) else GlassThemeEngine.accentButton(palette, density, 18f)
                layoutParams = LinearLayout.LayoutParams(ui.sized(88), ui.sized(94)).apply { if (pos < 2) marginEnd = gap }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakSlowTurtle(letter) }
            })
        }
        card.addView(blocksRow)

        card.addView(TextView(this).apply {
            text = if (!blended) "Ghép lại nào!" else "Nghe lại “${w.word}”"
            textSize = 24f; minimumHeight = ui.sized(74); kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 16f); setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                if (!blended) { blended = true; confetti.burst(); GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2); ProfileManager.recordSkillProgress(read = 3, listen = 2); ProfileManager.markDailyQuestStep(1); ProfileManager.addXp(10); postRender() }
                speech.speakSlowTurtle("${w.c1}. ${w.v}. ${w.c2}. ${w.word}")
            }
        })

        val navRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } }
        navRow.addView(TextView(this).apply { text = "Đọc chậm"; textSize = 19f; minimumHeight = dp(60); kidsBold(); gravity = Gravity.CENTER; setTextColor(palette.textPrimary); background = GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(12), dp(12), dp(12), dp(12)); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }; GlassTouchHelper.attachSpring(this); setOnClickListener { speech.speakSlowTurtle(w.word) } })
        navRow.addView(TextView(this).apply { text = "Từ tiếp theo"; textSize = 19f; minimumHeight = dp(60); kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE); background = GlassThemeEngine.accentButton(palette, density, 14f); setPadding(dp(12), dp(12), dp(12), dp(12)); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f); GlassTouchHelper.attachSpring(this); setOnClickListener { idx = (idx + 1) % words.size; blended = false; postRender() } })
        card.addView(navRow)

        wrapper.addView(card); wrapper.addView(confetti); container.addView(wrapper)
    }
}
