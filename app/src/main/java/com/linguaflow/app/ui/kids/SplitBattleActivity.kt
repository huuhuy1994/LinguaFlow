package com.linguaflow.app.ui.kids

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * Proposal #2: 2-Player Split-Screen Battle ("Bố Mẹ & Bé Cùng Thi"):
 * - Top half rotated 180 degrees facing Parent/Sibling.
 * - Bottom half facing Child.
 * - Built-in 1.0s Adult Handicap so the child always gets a fair, joyful head start!
 */
class SplitBattleActivity : AppCompatActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var root: LinearLayout
    private var pool: List<VocabItem> = emptyList()
    private var target: VocabItem? = null
    private var options: List<VocabItem> = emptyList()
    private var parentScore = 0
    private var kidScore = 0
    private var round = 1
    private val maxRounds = 8
    private var adultHandicapEnabled = true
    private var parentUnlocked = true
    private var roundLocked = false
    private val handler = Handler(Looper.getMainLooper())

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this); ProfileManager.init(this); speech = NativeSpeechEngine(this)
        pool = CurriculumRepository.getAllLessons().filter { !it.isAbstractLesson }.flatMap { it.vocab }.distinctBy { it.en.lowercase() }
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; fitsSystemWindows = true }
        setContentView(root)
        nextRound()
    }

    override fun onDestroy() { super.onDestroy(); handler.removeCallbacksAndMessages(null); speech.release() }

    private fun nextRound() {
        handler.removeCallbacksAndMessages(null)
        if (round > maxRounds) {
            val p = ProfileManager.getActiveProfile()
            val bonus = if (kidScore >= parentScore) 5 else 2
            p.starsBank += bonus; ProfileManager.markDailyQuestStep(1); ProfileManager.addXp(30); GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
            renderWinner()
            return
        }
        roundLocked = false
        val picked = pool.shuffled().take(4)
        target = picked.first()
        options = picked.shuffled()
        parentUnlocked = !adultHandicapEnabled
        renderBoard()
        target?.let { speech.speakEnglish(it.en) }

        if (adultHandicapEnabled) {
            handler.postDelayed({
                parentUnlocked = true
                if (!roundLocked && !isFinishing) renderBoard()
            }, 1000L)
        }
    }

    private fun handleTap(isKid: Boolean, chosen: VocabItem) {
        if (roundLocked) return
        if (!isKid && !parentUnlocked) return
        val ok = chosen.en == target?.en
        if (ok) {
            roundLocked = true
            if (isKid) kidScore++ else parentScore++
            GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2)
            round++
            handler.postDelayed({ if (!isFinishing) nextRound() }, 700L)
        } else {
            GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
        }
    }

    private fun renderBoard() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        root.background = GlassThemeEngine.auroraBackground(palette)
        root.removeAllViews()

        // TOP HALF: Parent / Sibling (Rotated 180 degrees!)
        val topHalf = buildPlayerPanel(isKid = false, palette = palette).apply {
            rotation = 180f
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(topHalf)

        // CENTER SHARED BAR: Visual Target + Score + Handicap toggle + Exit
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.glassCard(palette, density, 18f); setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(10); marginEnd = dp(10)
            }
        }
        center.addView(TextView(this).apply { text = "✕"; textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); setPadding(dp(8), dp(6), dp(10), dp(6)); setOnClickListener { finish() } })
        target?.let { t ->
            center.addView(SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(64), dp(64))
                bind(t, palette.isDark)
                setOnClickListener { speech.speakEnglish(t.en) }
            })
        }
        val midCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        midCol.addView(TextView(this).apply { text = "Vòng $round/$maxRounds  ·  🔊 ${target?.en ?: ""}"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); gravity = Gravity.CENTER })
        midCol.addView(TextView(this).apply { text = "👶 Bé: $kidScore   vs   👨‍👩‍👧 Bố/Mẹ: $parentScore"; textSize = 13.5f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER })
        center.addView(midCol)
        center.addView(TextView(this).apply {
            text = if (adultHandicapEnabled) "⚖️ Chấp 1s" else "⚖️ Bằng"
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = GlassThemeEngine.accentButton(palette, density, 12f); setPadding(dp(8), dp(6), dp(8), dp(6))
            setOnClickListener { adultHandicapEnabled = !adultHandicapEnabled; renderBoard() }
        })
        root.addView(center)

        // BOTTOM HALF: Child
        val botHalf = buildPlayerPanel(isKid = true, palette = palette).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(botHalf)
    }

    private fun buildPlayerPanel(isKid: Boolean, palette: GlassThemeEngine.Palette): LinearLayout {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val title = if (isKid) "👶 BÉ CHẠM NHANH ĐÁP ÁN ĐÚNG!"
        else if (!parentUnlocked) "👨‍👩‍👧 Bố/Mẹ chờ bé 1 giây nhé..." else "👨‍👩‍👧 BỐ/MẸ CHẠM ĐÁP ÁN ĐÚNG!"
        panel.addView(TextView(this).apply { text = title; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8)) })

        options.chunked(2).forEach { pair ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) } }
            pair.forEachIndexed { idx, opt ->
                val enabled = isKid || parentUnlocked
                r.addView(TextView(this).apply {
                    text = "${opt.emoji}  ${opt.en}\n(${opt.vi})"; textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                    setTextColor(if (enabled) palette.textPrimary else palette.textSecondary)
                    alpha = if (enabled) 1f else 0.50f
                    background = GlassThemeEngine.glassCard(palette, density, 16f); setPadding(dp(8), dp(16), dp(8), dp(16))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx == 0 && pair.size == 2) marginEnd = dp(8) }
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener { handleTap(isKid, opt) }
                })
            }
            panel.addView(r)
        }
        return panel
    }

    private fun renderWinner() {
        val palette = GlassThemeEngine.buildPalette(this)
        root.removeAllViews(); root.gravity = Gravity.CENTER; root.setPadding(dp(20), dp(20), dp(20), dp(20))
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = GlassThemeEngine.glassCard(palette, density, 24f); setPadding(dp(22), dp(24), dp(22), dp(24))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val winMsg = when {
            kidScore > parentScore -> "🏆 BÉ CHIẾN THẮNG! Quá siêu luôn! (+5 ⭐)"
            kidScore == parentScore -> "🤝 HÒA NHAU THẬT VUI! (+5 ⭐)"
            else -> "👏 Bố/Mẹ thắng sát nút! Bé cố lên ván sau nhé! (+2 ⭐)"
        }
        card.addView(TextView(this).apply { text = winMsg; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); gravity = Gravity.CENTER })
        card.addView(TextView(this).apply { text = "\n👶 Bé: $kidScore điểm   —   👨‍👩‍👧 Bố/Mẹ: $parentScore điểm\n"; textSize = 16f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER })
        card.addView(TextView(this).apply {
            text = "🔄 Đấu thêm ván mới"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 14f); setPadding(dp(14), dp(13), dp(14), dp(13))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            setOnClickListener { parentScore = 0; kidScore = 0; round = 1; root.gravity = Gravity.NO_GRAVITY; root.setPadding(0, 0, 0, 0); nextRound() }
        })
        card.addView(TextView(this).apply {
            text = "⬅ Quay lại trang chủ"; textSize = 14.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(palette.textPrimary)
            background = GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            setOnClickListener { finish() }
        })
        root.addView(card)
    }
}
