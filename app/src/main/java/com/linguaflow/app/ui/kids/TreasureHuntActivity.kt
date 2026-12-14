package com.linguaflow.app.ui.kids

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.CountDownTimer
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
import com.linguaflow.app.ui.visual.ConfettiOverlayView
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * LinguaFlow Kids v8.0 — Active Indoor Treasure Hunt ("Săn Kho Báu Trong Nhà"):
 * - Robot Lingua with glowing LISTENING ears challenges the child to find a real household object
 *   ("Find something RED!", "Find a SPOON!", "Find a BOOK!", "Find SHOES!"...) within 30 seconds!
 * - Shows 3 large 2.5D visual clue cards + giant green "Con tìm thấy rồi! 🎉" button.
 */
class TreasureHuntActivity : AppCompatActivity() {

    private data class HuntMission(
        val promptEn: String,
        val promptVi: String,
        val clueArts: List<String>
    )

    private val missions = listOf(
        HuntMission("Find something RED!", "Tìm một đồ vật màu ĐỎ!", listOf("apple", "ball", "cup")),
        HuntMission("Find something BLUE!", "Tìm một đồ vật màu XANH DƯƠNG!", listOf("car", "hat", "whale")),
        HuntMission("Find something YELLOW!", "Tìm một đồ vật màu VÀNG!", listOf("banana", "sun", "duck")),
        HuntMission("Find something GREEN!", "Tìm một đồ vật màu XANH LÁ!", listOf("leaf", "frog", "tree")),
        HuntMission("Find a SPOON!", "Tìm một chiếc THÌA / MUỖNG!", listOf("spoon", "soup", "kitchen")),
        HuntMission("Find a CUP!", "Tìm một chiếc CỐC UỐNG NƯỚC!", listOf("cup", "water", "milk")),
        HuntMission("Find a BOOK!", "Tìm một quyển SÁCH!", listOf("book", "reading", "library")),
        HuntMission("Find a PENCIL!", "Tìm một cây BÚT CHÌ!", listOf("pencil", "ruler", "eraser")),
        HuntMission("Find SHOES!", "Tìm một đôi GIÀY hoặc DÉP!", listOf("shoes", "socks", "boots")),
        HuntMission("Find a PILLOW or BED!", "Tìm chiếc GỐI hoặc GIƯỜNG NGỦ!", listOf("bed", "lamp", "sleep_bed")),
        HuntMission("Find a CHAIR!", "Tìm một chiếc GHẾ NGỒI!", listOf("chair", "table", "sofa")),
        HuntMission("Find a TOY!", "Tìm một món ĐỒ CHƠI của bé!", listOf("ball", "bear", "blocks")),
        HuntMission("Find a TOWEL!", "Tìm một chiếc KHĂN MẶT!", listOf("towel", "soap", "bathroom")),
        HuntMission("Find a TOOTHBRUSH!", "Tìm BÀN CHẢI ĐÁNH RĂNG!", listOf("toothbrush", "tooth", "bathroom")),
        HuntMission("Find a BAG or BACKPACK!", "Tìm chiếc TÚI hoặc BA LÔ!", listOf("bag", "backpack", "school")),
        HuntMission("Find a CLOCK or WATCH!", "Tìm ĐỒNG HỒ trong nhà!", listOf("clock", "alarm_clock", "hourglass")),
        HuntMission("Find something ROUND!", "Tìm một đồ vật HÌNH TRÒN!", listOf("ball", "orange", "clock")),
        HuntMission("Find something SOFT!", "Tìm một đồ vật MỀM MẠI!", listOf("bear", "towel", "rabbit")),
        HuntMission("Find a HAT or CAP!", "Tìm một chiếc MŨ!", listOf("hat", "helmet", "party_hat")),
        HuntMission("Find a KEY!", "Tìm một chiếc CHÌA KHÓA!", listOf("key", "house", "car"))
    )

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var deck = listOf<HuntMission>()
    private var idx = 0
    private var foundCount = 0
    private var secondsLeft = 30
    private var timer: CountDownTimer? = null
    private var tvTimerRing: TextView? = null
    private var confettiView: ConfettiOverlayView? = null
    private var mascotView: RobotMascotView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        deck = missions.shuffled()

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply {
            GlassTouchHelper.attachSpring(this)
        }.setOnClickListener { finish() }

        startMission()
    }

    override fun onPause() {
        super.onPause()
        timer?.cancel()
        speech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        timer?.cancel()
        speech.release()
    }

    private fun startMission() {
        render()
        val m = deck[idx % deck.size]
        container.postDelayed({
            if (!isFinishing && !isDestroyed) speech.speakEnglish(m.promptEn)
        }, 250L)

        timer?.cancel()
        secondsLeft = 30
        timer = object : CountDownTimer(30_000L, 1000L) {
            override fun onTick(ms: Long) {
                secondsLeft = ((ms + 500L) / 1000L).toInt().coerceAtLeast(1)
                tvTimerRing?.text = "${secondsLeft}s"
            }

            override fun onFinish() {
                secondsLeft = 0
                tvTimerRing?.text = "Hết giờ!"
                speech.speakSlowTurtle(m.promptEn)
            }
        }.start()
    }

    private fun onFoundTreasure() {
        timer?.cancel()
        foundCount++
        val p = ProfileManager.getActiveProfile()
        p.starsBank += 2
        p.petXp += 12
        ProfileManager.markDailyQuestStep(1)
        ProfileManager.recordSkillProgress(listen = 2, vocab = 2)
        ProfileManager.addXp(12)
        ProfileManager.save()

        GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
        confettiView?.burst()
        mascotView?.bounceCheer()
        Toast.makeText(this, "🎉 Siêu quá! Bé tìm thấy kho báu rồi! (+2 ⭐)", Toast.LENGTH_SHORT).show()

        container.postDelayed({
            if (!isFinishing && !isDestroyed) {
                idx++
                startMission()
            }
        }, 1250L)
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        val m = deck[idx % deck.size]

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        rootLayout.background = GlassThemeEngine.auroraBackground(palette)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { text = "Săn Kho Báu Trong Nhà"; setTextColor(palette.textPrimary) }

        container.removeAllViews()

        val wrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        val cf = ConfettiOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(390))
        }
        confettiView = cf

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette, density, 26f)
            setPadding(dp(18), dp(16), dp(18), dp(20))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        }

        // Top HUD: Found count + Circular 30s Timer Ring
        val topHud = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        topHud.addView(TextView(this).apply {
            text = "Tìm được: $foundCount món ⭐"
            textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#D97706"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val timerBadge = TextView(this).apply {
            text = "${secondsLeft}s"
            textSize = 16f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#1D4ED8"))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#DBEAFE"))
                setStroke(dp(3), Color.parseColor("#3B82F6"))
            }
            layoutParams = LinearLayout.LayoutParams(dp(56), dp(56))
        }
        tvTimerRing = timerBadge
        topHud.addView(timerBadge)
        card.addView(topHud)

        // Expressive Robot with Glowing Listening Sound-Wave Ears
        val bot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(116), dp(124)).apply { bottomMargin = dp(6) }
            setAccessory(p.equippedAccessory)
            setMood(RobotMascotView.Mood.LISTENING)
        }
        bot.setOnClickListener { bot.bounceCheer(); speech.speakEnglish(m.promptEn) }
        mascotView = bot
        card.addView(bot)

        // Challenge Speech Card
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = GlassThemeEngine.candyCard(2, palette, density, 20f)
            setPadding(dp(16), dp(12), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        val candy = GlassThemeEngine.candyPalette(2, palette.isDark)
        bubble.addView(TextView(this).apply {
            text = m.promptEn
            textSize = 22f; setTypeface(null, Typeface.BOLD); setTextColor(candy.titleInk); gravity = Gravity.CENTER
        })
        bubble.addView(TextView(this).apply {
            text = m.promptVi
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(candy.subInk); gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0)
        })
        card.addView(bubble)

        // 3 Large 2.5D Visual Clue Cards
        val clueRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        m.clueArts.forEachIndexed { cIdx, art ->
            val cv = SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(86), dp(86)).apply { if (cIdx < 2) marginEnd = dp(10) }
                bindSpec("ART:$art", "🔍", palette.isDark)
            }
            cv.setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(art.replace("_", " ")) }
            clueRow.addView(cv)
        }
        card.addView(clueRow)

        // Speaker & Turtle Audio Row
        val audioRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        audioRow.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(50), dp(50)).apply { marginEnd = dp(18) }
            setIcon("speaker", Color.parseColor("#3B82F6"), Color.WHITE, true)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { speech.speakEnglish(m.promptEn) }
        })
        audioRow.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(50), dp(50))
            setIcon("turtle", Color.parseColor("#2DBB6F"), Color.WHITE, true)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { speech.speakSlowTurtle(m.promptEn) }
        })
        card.addView(audioRow)

        wrap.addView(card)
        wrap.addView(cf)
        container.addView(wrap)

        // Giant Tactile Green "Con tìm thấy rồi! 🎉" Button + Skip link
        container.addView(TextView(this).apply {
            text = "Con tìm thấy rồi! 🎉"
            textSize = 19f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 22f)
            setPadding(dp(20), dp(16), dp(20), dp(19))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { onFoundTreasure() }
        })

        container.addView(TextView(this).apply {
            text = "Đổi thử thách khác ↻"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(palette.textSecondary); setPadding(dp(12), dp(12), dp(12), dp(6))
            setOnClickListener { timer?.cancel(); idx++; startMission() }
        })
    }
}
