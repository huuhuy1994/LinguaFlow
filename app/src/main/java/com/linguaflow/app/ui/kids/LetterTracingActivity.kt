package com.linguaflow.app.ui.kids

import com.linguaflow.app.ui.common.KidsNotice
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
import com.linguaflow.app.ui.visual.LetterTracingView
import com.linguaflow.app.ui.visual.SmartVisualCardView

class LetterTracingActivity : KidsActivity() {
    override val dockMain = listOf("Chữ tiếp")
    override val dockSide = listOf("Tô lại")

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private val items = ('A'..'Z').map { it.toString() } + ('a'..'z').map { it.toString() } + (0..10).map { it.toString() }
    private val rewarded = mutableSetOf<String>()
    private val ui by lazy { com.linguaflow.app.ui.common.KidsUi(this) }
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
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Tập tô chữ"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val ch = items[idx]
        val phonicsMatch = ExerciseBankRepository.getAllPhonics().firstOrNull { it.letter.equals(ch, ignoreCase = true) }

        val topCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.glassCard(palette, density, 24f); setPadding(dp(12), dp(10), dp(14), dp(15))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        val say = phonicsMatch?.let { "$ch. ${it.en}" } ?: ch
        topCard.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(88), ui.sized(88))
            bindSpec(phonicsMatch?.visualSpec ?: "NUMBER:$ch", phonicsMatch?.emoji ?: "🔢", palette.isDark)
            setOnClickListener { speech.speakEnglish(say) }
        })
        topCard.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) }
            addView(TextView(this@LetterTracingActivity).apply { text = if (phonicsMatch != null) "$ch is for ${phonicsMatch.en}" else "Number $ch"; textSize = 24f; kidsBold(); setTextColor(palette.textPrimary) })
            if (phonicsMatch != null) addView(TextView(this@LetterTracingActivity).apply { text = phonicsMatch.vi; textSize = 18f; setTextColor(palette.textSecondary) })
        })
        topCard.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54)); setIcon("speaker", Color.parseColor("#3B82F6"), Color.WHITE, true)
            contentDescription = "Nghe chữ $ch"; GlassTouchHelper.attachSpring(this); setOnClickListener { speech.speakEnglish(say) }
        })
        container.addView(topCard)

        val padHeight = (resources.displayMetrics.heightPixels / density - 400f).toInt().coerceIn(260, 720)
        val frame = FrameLayout(this).apply {
            background = GlassThemeEngine.glassCard(palette, density, 28f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(padHeight)).apply { bottomMargin = dp(12) }
        }
        val confetti = ConfettiOverlayView(this).apply { layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT) }
        val pad = LetterTracingView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setCharacter(ch, palette.isDark)
            onStrayed = { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakKidPromptVi("Bé tô vào bên trong chữ nhé!") }
            onTraceCompleted = {
                confetti.burst(); GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 3)
                speech.speakEnglish(say)
                // Mỗi chữ chỉ thưởng một lần trong một buổi, tô lại để luyện thêm thì không cộng sao nữa.
                if (rewarded.add(ch)) {
                    ProfileManager.getActiveProfile().starsBank += 1
                    if (rewarded.size >= 3) ProfileManager.markDailyQuestStep(1)
                    ProfileManager.addXp(10)
                    KidsNotice.show(this@LetterTracingActivity, "Bé tô đẹp quá! +1 ⭐")
                }
            }
        }
        frame.addView(pad); frame.addView(confetti); container.addView(frame)

        val ctrl = ui.row()
        // Nút chữ trước nằm ở góc bảng tô, vì hai nút còn lại đã xuống thanh ở đáy
        frame.addView(KidsUiIconView(this).apply {
            layoutParams = FrameLayout.LayoutParams(dp(52), dp(52), android.view.Gravity.TOP or android.view.Gravity.START).apply { topMargin = dp(8); marginStart = dp(8) }
            setIcon("back", Color.WHITE, Color.parseColor("#2563EB"), true); contentDescription = "Chữ trước"
            GlassTouchHelper.attachSpring(this); setOnClickListener { go(-1) }
        })
        ctrl.addView(ui.bigButton("Tô lại", GlassThemeEngine.warmButton(density, 22f), sp = 20f) { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); pad.clearTrace() }.apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(10) } })
        ctrl.addView(ui.bigButton("Chữ tiếp", GlassThemeEngine.greenButton(density, 22f), sp = 20f) { go(1) }.apply { layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f) })
        container.addView(ctrl)
    }

    private fun go(delta: Int) {
        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
        idx = (idx + delta + items.size) % items.size
        postRender()
        container.postDelayed({ if (!isFinishing && !isDestroyed) speech.speakEnglish(items[idx]) }, 260L)
    }
}
