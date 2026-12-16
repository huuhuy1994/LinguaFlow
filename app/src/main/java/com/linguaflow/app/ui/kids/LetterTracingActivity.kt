package com.linguaflow.app.ui.kids

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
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
import com.linguaflow.app.ui.visual.LetterTracingView
import com.linguaflow.app.ui.visual.SmartVisualCardView

class LetterTracingActivity : AppCompatActivity() {
    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private val items = (('A'..'Z').map { it.toString() } + (0..10).map { it.toString() })
    private var idx = 0
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ExerciseBankRepository.init(this); ProfileManager.init(this); speech = NativeSpeechEngine(this)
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
        findViewById<TextView>(R.id.shell_title).apply { text = "✍️ Tập tô chữ A–Z & Số 0–10"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val ch = items[idx]
        val phonicsMatch = ExerciseBankRepository.getAllPhonics().firstOrNull { it.letter.equals(ch, ignoreCase = true) }

        val topCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.glassCard(palette, density, 20f); setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        topCard.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(92), dp(92)); bindSpec(phonicsMatch?.visualSpec ?: "NUMBER:$ch", phonicsMatch?.emoji ?: "🔢", palette.isDark) })
        val infoCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) } }
        infoCol.addView(TextView(this).apply { text = if (phonicsMatch != null) "$ch is for ${phonicsMatch.en}" else "Number $ch"; textSize = 19f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary) })
        infoCol.addView(TextView(this).apply { text = if (phonicsMatch != null) "${phonicsMatch.ipa} · ${phonicsMatch.vi}" else "Tập tô số $ch theo đường nét đứt!"; textSize = 13.5f; setTextColor(palette.textSecondary) })
        topCard.addView(infoCol)
        topCard.addView(KidsUiIconView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)); setIcon("speaker", Color.parseColor("#3B82F6"), Color.WHITE, true); GlassTouchHelper.attachSpring(this); setOnClickListener { speech.speakSlowTurtle(phonicsMatch?.en ?: ch) } })
        container.addView(topCard)

        val frame = FrameLayout(this).apply { background = GlassThemeEngine.glassCard(palette, density, 22f); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(300)).apply { bottomMargin = dp(12) } }
        val confetti = ConfettiOverlayView(this).apply { layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT) }
        val pad = LetterTracingView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setCharacter(ch, palette.isDark)
            onTraceCompleted = {
                confetti.burst(); GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 3)
                speech.speakEnglish(phonicsMatch?.let { "${it.letter}. ${it.en}" } ?: ch)
                ProfileManager.getActiveProfile().starsBank += 1; ProfileManager.recordSkillProgress(read = 3); ProfileManager.markDailyQuestStep(1); ProfileManager.addXp(10)
                Toast.makeText(this@LetterTracingActivity, "🌟 Bé tô '$ch' quá đẹp! +1 ⭐ +10 XP", Toast.LENGTH_SHORT).show()
            }
        }
        frame.addView(pad); frame.addView(confetti); container.addView(frame)

        val ctrl = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        ctrl.addView(makeBtn("⬅ Trước", GlassThemeEngine.glassCard(palette, density, 14f), palette.textPrimary) { idx = (idx - 1 + items.size) % items.size; postRender() })
        ctrl.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        ctrl.addView(makeBtn("🧹 Tô lại", GlassThemeEngine.warmButton(density, 14f), Color.WHITE) { pad.clearTrace() })
        ctrl.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        ctrl.addView(makeBtn("Tiếp ➡", GlassThemeEngine.accentButton(palette, density, 14f), Color.WHITE) { idx = (idx + 1) % items.size; postRender() })
        container.addView(ctrl)
    }

    private fun makeBtn(t: String, bg: android.graphics.drawable.Drawable, tc: Int, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 14.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(tc); background = bg; setPadding(dp(10), dp(13), dp(10), dp(13))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
}
