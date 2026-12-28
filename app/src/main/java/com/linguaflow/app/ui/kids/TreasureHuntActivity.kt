package com.linguaflow.app.ui.kids

import com.linguaflow.app.ui.theme.kidsBold
import android.graphics.Color
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.linguaflow.app.ui.common.KidsActivity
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
 * LinguaFlow Kids v8.4 — Active Indoor Treasure Hunt (100% Sketch-Faithful!):
 * - Real 2.5D `bg_home_sky.webp` full-screen backdrop.
 * - Animated `CountdownRingView` (30s sweeping cyan-gold arc + pulsing soundwave lines).
 * - Side-by-side Robot Lingua (`Mood.LISTENING`) + crisp white Pointer Speech Bubble!
 * - Clean 3-clue 2.5D card tray + giant 3D green "Con tìm thấy rồi! 🎉" button.
 */
class TreasureHuntActivity : KidsActivity() {

    private data class HuntMission(
        val promptEn: String,
        val promptVi: String,
        val clueArts: List<String>
    )

    private val missions = listOf(
        HuntMission("Find something RED!", "Tìm đồ vật màu ĐỎ!", listOf("apple", "ball", "cup")),
        HuntMission("Find something BLUE!", "Tìm đồ vật màu XANH DƯƠNG!", listOf("car", "hat", "whale")),
        HuntMission("Find something YELLOW!", "Tìm đồ vật màu VÀNG!", listOf("banana", "sun", "duck")),
        HuntMission("Find something GREEN!", "Tìm đồ vật màu XANH LÁ!", listOf("leaf", "frog", "tree")),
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
        HuntMission("Find a CLOCK!", "Tìm ĐỒNG HỒ trong nhà!", listOf("clock", "alarm_clock", "hourglass")),
        HuntMission("Find something ROUND!", "Tìm đồ vật HÌNH TRÒN!", listOf("ball", "orange", "clock")),
        HuntMission("Find something SOFT!", "Tìm đồ vật MỀM MẠI!", listOf("bear", "towel", "rabbit")),
        HuntMission("Find a HAT!", "Tìm một chiếc MŨ!", listOf("hat", "helmet", "party_hat")),
        HuntMission("Find a KEY!", "Tìm một chiếc CHÌA KHÓA!", listOf("key", "house", "car"))
    )

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var skyBackdrop: ScenicBackdropView? = null
    private var deck = listOf<HuntMission>()
    private var idx = 0
    private var foundCount = 0
    private var secondsLeft = 30
    private var timer: CountDownTimer? = null
    private var found = false
    private var timerPaused = false
    private var ringView: CountdownRingView? = null
    private var topSecPill: TextView? = null
    private var confettiView: ConfettiOverlayView? = null
    private var mascotView: RobotMascotView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()
    private val ui by lazy { com.linguaflow.app.ui.common.KidsUi(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        deck = missions.shuffled()

        setContentView(R.layout.activity_scroll_shell)
        skyBackdrop = findViewById(R.id.shell_scenic_bg)

        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply {
            GlassTouchHelper.attachSpring(this)
        }.setOnClickListener { finish() }

        startMission()
    }

    override fun onPause() {
        super.onPause()
        timer?.cancel(); timerPaused = true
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
        }, 240L)

        secondsLeft = 30
        runTimer()
    }

    /** Đếm tiếp từ số giây còn lại, để bé rời màn hình rồi quay lại không bị đứng đồng hồ. */
    private fun runTimer() {
        val m = deck[idx % deck.size]
        timer?.cancel(); timerPaused = false
        found = false
        ringView?.setSeconds(secondsLeft, 30)
        topSecPill?.text = "${secondsLeft}s"
        timer = object : CountDownTimer(secondsLeft * 1000L, 1000L) {
            override fun onTick(ms: Long) {
                secondsLeft = ((ms + 500L) / 1000L).toInt().coerceAtLeast(1)
                ringView?.setSeconds(secondsLeft, 30)
                topSecPill?.text = "${secondsLeft}s"
            }

            override fun onFinish() {
                secondsLeft = 0
                ringView?.setSeconds(0, 30)
                topSecPill?.text = "0s"
                speech.speakSlowTurtle(m.promptEn)
            }
        }.start()
    }

    override fun onResume() {
        super.onResume()
        if (timerPaused && !found && secondsLeft > 0) runTimer()
    }

    private fun onFoundTreasure() {
        if (found) return // Bấm liên tiếp chỉ nhận sao một lần
        found = true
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
        skyBackdrop?.setScenic("bg_home_sky", cornerRadiusDp = 0f, isDark = palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)

        val topBar = findViewById<LinearLayout>(R.id.shell_top_bar)
        topBar.background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Săn kho báu"; setTextColor(palette.textPrimary) }
        topBar.findViewWithTag<TextView>("hunt_sec_pill")?.let { topBar.removeView(it) }
        val pill = TextView(this).apply {
            tag = "hunt_sec_pill"
            text = "${secondsLeft}s"
            textSize = 14.5f; kidsBold(); setTextColor(Color.parseColor("#1D4ED8"))
            background = GlassThemeEngine.candyCard(2, palette, density, 14f)
            setPadding(dp(10), dp(5), dp(10), dp(6))
        }
        topSecPill = pill
        topBar.addView(pill)

        container.removeAllViews()

        val wrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        val cf = ConfettiOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(380))
        }
        confettiView = cf

        val mainCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        }

        // 1. Animated Circular 30s Countdown Ring with Side Soundwaves!
        val ring = CountdownRingView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(190), dp(108)).apply { bottomMargin = dp(6) }
            setSeconds(secondsLeft, 30)
        }
        ringView = ring
        mainCol.addView(ring)

        // 2. Side-by-Side Robot Lingua (LISTENING) + White Pointer Speech Bubble (Matches Sketch!)
        val heroRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        val bot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(122), dp(132)).apply { marginEnd = dp(4) }
            setAccessory(if (p.equippedAccessory == "none") "crown" else p.equippedAccessory)
            setRobotColor(p.robotColorId)
            setMood(RobotMascotView.Mood.LISTENING)
        }
        bot.setOnClickListener { bot.bounceCheer(); speech.speakEnglish(m.promptEn) }
        mascotView = bot
        heroRow.addView(bot)

        val bubbleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = SpeechBubbleDrawable(Color.WHITE, Color.parseColor("#93C5FD"), 18f * density, tailOnLeft = true)
            setPadding(dp(20), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { speech.speakEnglish(m.promptEn) }
        }
        bubbleCol.addView(TextView(this).apply {
            text = m.promptEn
            textSize = 24f; kidsBold(); setTextColor(Color.parseColor("#C81E1E")); gravity = Gravity.CENTER
        })
        bubbleCol.addView(TextView(this).apply {
            text = m.promptVi
            textSize = 17f; kidsBold(); setTextColor(Color.parseColor("#334155")); gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(6))
        })
        bubbleCol.addView(TextView(this).apply {
            text = "🔊 Chạm để nghe lại"
            textSize = 15f; kidsBold(); setTextColor(Color.parseColor("#2563EB")); gravity = Gravity.CENTER
        })
        heroRow.addView(bubbleCol)
        mainCol.addView(heroRow)

        // 3. Clean White 3-Clue 2.5D Card Tray (Matches Sketch!)
        val clueTray = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = GlassThemeEngine.glassCard(palette, density, 22f)
            setPadding(dp(14), dp(14), dp(14), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        m.clueArts.forEachIndexed { cIdx, art ->
            val cv = SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(ui.sized(102), ui.sized(102)).apply { if (cIdx < 2) marginEnd = dp(8) }
                bindSpec("ART:$art", "🔍", false)
            }
            cv.setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(art.replace("_", " ")) }
            clueTray.addView(cv)
        }
        mainCol.addView(clueTray)

        mainCol.addView(TextView(this).apply {
            text = "Đã tìm được $foundCount kho báu"
            textSize = 18f; kidsBold(); setTextColor(Color.parseColor("#B45309")); gravity = Gravity.CENTER
        })

        wrap.addView(mainCol)
        wrap.addView(cf)
        container.addView(wrap)

        // 4. Giant 3D Green "Con tìm thấy rồi! 🎉" Button + Skip
        container.addView(TextView(this).apply {
            text = "Con tìm thấy rồi!"
            textSize = 24f; minimumHeight = ui.sized(76); kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 22f)
            setPadding(dp(20), dp(16), dp(20), dp(19))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { onFoundTreasure() }
        })

        container.addView(TextView(this).apply {
            text = "Đổi đồ vật khác"
            textSize = 18f; minimumHeight = dp(54); kidsBold(); gravity = Gravity.CENTER
            setTextColor(palette.textSecondary); setPadding(dp(12), dp(12), dp(12), dp(6))
            setOnClickListener { timer?.cancel(); idx++; startMission() }
        })
    }
}
