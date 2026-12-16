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
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.SpeechBubbleDrawable
import com.linguaflow.app.ui.visual.*

/**
 * LinguaFlow Kids v9.0 — Interactive Voice Action Game ("Trò Chơi Giọng Nói · Lingua Says!"):
 * - Glossy 3D Robot Lingua leans forward with glowing soundwave ears saying:
 *   "Lingua says: Touch your NOSE!", "Jump three times!", "Clap your hands!", "Wave goodbye!"...
 * - Large chunky 3D pop-out illustration card + tactile 3D green "Con làm rồi! 🎉" & orange "Nghe chậm 🐢" buttons.
 */
class LinguaSaysActivity : AppCompatActivity() {

    private data class ActionPrompt(
        val commandEn: String,
        val highlightWord: String,
        val commandVi: String,
        val artKey: String
    )

    private val commands = listOf(
        ActionPrompt("Lingua says: Touch your NOSE!", "NOSE", "Chạm vào MŨI của con nhé!", "nose"),
        ActionPrompt("Lingua says: Touch your EARS!", "EARS", "Chạm vào đôi TAI của con!", "ear"),
        ActionPrompt("Lingua says: Touch your HEAD!", "HEAD", "Đặt tay lên ĐẦU nào!", "head"),
        ActionPrompt("Lingua says: Touch your EYES!", "EYES", "Chỉ vào đôi MẮT xinh!", "eye"),
        ActionPrompt("Lingua says: Open your MOUTH!", "MOUTH", "Há MIỆNG nói 'Aaa' nào!", "mouth"),
        ActionPrompt("Lingua says: Touch your SHOULDER!", "SHOULDER", "Vỗ nhẹ vào VAI của con!", "shoulder"),
        ActionPrompt("Lingua says: Touch your KNEE!", "KNEE", "Chạm vào ĐẦU GỐI nào!", "knee"),
        ActionPrompt("Lingua says: Touch your TOES!", "TOES", "Cúi chạm NGÓN CHÂN nào!", "toe"),
        ActionPrompt("Lingua says: CLAP your hands!", "CLAP", "VỖ TAY thật to nào!", "clap"),
        ActionPrompt("Lingua says: JUMP up high!", "JUMP", "NHẢY CAO lên nào!", "jump"),
        ActionPrompt("Lingua says: WAVE hello!", "WAVE", "VẪY TAY chào Lingua nhé!", "wave"),
        ActionPrompt("Lingua says: SMILE big!", "SMILE", "CƯỜI THẬT TƯƠI lên nào!", "smile"),
        ActionPrompt("Lingua says: DANCE around!", "DANCE", "NHÚN NHẢY theo nhạc nào!", "dance"),
        ActionPrompt("Lingua says: RUN in place!", "RUN", "CHẠY BƯỚC NHỎ tại chỗ nào!", "run"),
        ActionPrompt("Lingua says: STRETCH your arms!", "STRETCH", "VƯƠN VAI thật cao nào!", "stretch"),
        ActionPrompt("Lingua says: Pretend to SLEEP!", "SLEEP", "Giả vờ NHẮM MẮT NGỦ nào!", "sleep_bed"),
        ActionPrompt("Lingua says: WASH your hands!", "WASH", "Giả vờ RỬA TAY sạch sẽ!", "wash_hands"),
        ActionPrompt("Lingua says: BRUSH your teeth!", "BRUSH", "Giả vờ ĐÁNH RĂNG nào!", "toothbrush"),
        ActionPrompt("Lingua says: Roar like a LION!", "LION", "Gầm vang như chú SƯ TỬ!", "lion"),
        ActionPrompt("Lingua says: Hop like a RABBIT!", "RABBIT", "Nhảy lò cò như chú THỎ!", "rabbit")
    )

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var skyBackdrop: ScenicBackdropView? = null
    private var deck = listOf<ActionPrompt>()
    private var idx = 0
    private var doneCount = 0
    private var mascotView: RobotMascotView? = null
    private var confettiView: ConfettiOverlayView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        deck = commands.shuffled()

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
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply {
            GlassTouchHelper.attachSpring(this)
        }.setOnClickListener { finish() }

        showCurrentCommand()
    }

    override fun onPause() {
        super.onPause()
        speech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        speech.release()
    }

    private fun showCurrentCommand() {
        render()
        val c = deck[idx % deck.size]
        container.postDelayed({
            if (!isFinishing && !isDestroyed) speech.speakEnglish(c.commandEn)
        }, 240L)
    }

    private fun completeAction() {
        doneCount++
        val p = ProfileManager.getActiveProfile()
        p.starsBank += 2
        p.petXp += 12
        ProfileManager.markDailyQuestStep(1)
        ProfileManager.recordSkillProgress(listen = 2, speak = 1)
        ProfileManager.addXp(12)
        ProfileManager.save()

        GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
        confettiView?.burst()
        mascotView?.bounceCheer()
        Toast.makeText(this, "🎉 Giỏi quá! Bé làm chuẩn luôn! (+2 ⭐)", Toast.LENGTH_SHORT).show()

        container.postDelayed({
            if (!isFinishing && !isDestroyed) {
                idx++
                showCurrentCommand()
            }
        }, 1150L)
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        val c = deck[idx % deck.size]

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        skyBackdrop?.setScenic("bg_home_sky", cornerRadiusDp = 0f, isDark = palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)

        val topBar = findViewById<LinearLayout>(R.id.shell_top_bar)
        topBar.background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { text = "Trò Chơi Giọng Nói"; setTextColor(palette.textPrimary) }
        topBar.findViewWithTag<TextView>("ls_star_pill")?.let { topBar.removeView(it) }
        topBar.addView(TextView(this).apply {
            tag = "ls_star_pill"
            text = "⭐ ${p.starsBank}"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#92400E"))
            background = GlassThemeEngine.candyCard(2, palette, density, 14f)
            setPadding(dp(10), dp(5), dp(10), dp(6))
        })

        container.removeAllViews()

        val wrap = FrameLayout(this).apply {
            clipChildren = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        val cf = ConfettiOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(380))
        }
        confettiView = cf

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; clipChildren = false
            layoutParams = FrameLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        // 1. Glossy 3D Robot with Glowing Listening Ears + Pointer Speech Bubble (Matches Sketch 2!)
        val heroRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        val bot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(124), dp(134)).apply { marginEnd = dp(4) }
            setAccessory(if (p.equippedAccessory == "none") "crown" else p.equippedAccessory)
            setRobotColor(p.robotColorId)
            setMood(RobotMascotView.Mood.LISTENING)
        }
        bot.setOnClickListener { bot.bounceCheer(); speech.speakEnglish(c.commandEn) }
        mascotView = bot
        heroRow.addView(bot)

        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = SpeechBubbleDrawable(Color.WHITE, Color.parseColor("#93C5FD"), 18f * density, tailOnLeft = true)
            setPadding(dp(20), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { speech.speakEnglish(c.commandEn) }
        }
        bubble.addView(TextView(this).apply {
            text = c.commandEn
            textSize = 18.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1E3A8A")); gravity = Gravity.CENTER
        })
        bubble.addView(TextView(this).apply {
            text = c.commandVi
            textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#EA580C")); gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        })
        heroRow.addView(bubble)
        col.addView(heroRow)

        // 2. Chunky 3D Pop-Out Action Illustration Card
        val artCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; clipChildren = false
            background = GlassThemeEngine.candyCard(2, palette, density, 26f)
            setPadding(dp(18), dp(16), dp(18), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        artCard.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(176), dp(176)).apply { topMargin = -dp(6) }
            bindSpec("ART:${c.artKey}", "🌟", false)
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.POP); speech.speakEnglish(c.highlightWord.lowercase()) }
        })
        artCard.addView(TextView(this).apply {
            text = c.highlightWord
            textSize = 24f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#B45309"))
            setPadding(0, dp(6), 0, 0)
        })
        col.addView(artCard)

        col.addView(TextView(this).apply {
            text = "Đã hoàn thành: $doneCount động tác ⭐"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#047857"))
        })

        wrap.addView(col)
        wrap.addView(cf)
        container.addView(wrap)

        // 3. Thick 3D Green "Con làm rồi! 🎉" & Orange "Nghe chậm 🐢" Buttons (Matches Sketch 2!)
        container.addView(TextView(this).apply {
            text = "Con làm rồi! 🎉"
            textSize = 19f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 22f)
            setPadding(dp(20), dp(16), dp(20), dp(20))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { completeAction() }
        })

        container.addView(TextView(this).apply {
            text = "Nghe chậm 🐢"
            textSize = 16.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.warmButton(density, 20f)
            setPadding(dp(18), dp(13), dp(18), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakSlowTurtle(c.commandEn) }
        })
    }
}
