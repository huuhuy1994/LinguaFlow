package com.linguaflow.app.ui.kids

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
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

/**
 * Làm theo Lingua: bé nghe lệnh tiếng Anh, chọn đúng tranh của động tác, rồi đứng lên làm theo.
 * Sao chỉ tính ở bước chọn tranh, vì ứng dụng không nhìn thấy bé làm động tác.
 */
class LinguaSaysActivity : KidsActivity() {
    override val dockMain = listOf("Lệnh tiếp theo", "Nghe lại")
    override val dockSide = listOf("Đọc chậm")


    private class Command(val en: String, val vi: String, val art: String, val kind: Kind)
    private enum class Kind { BODY, MOVE, DAILY, ANIMAL }
    private enum class Stage { ASK, DO }

    private val commands = listOf(
        Command("Touch your nose!", "Chạm vào mũi của con nhé!", "nose", Kind.BODY),
        Command("Touch your ears!", "Chạm vào đôi tai của con!", "ear", Kind.BODY),
        Command("Touch your head!", "Đặt tay lên đầu nào!", "head", Kind.BODY),
        Command("Point to your eyes!", "Chỉ vào đôi mắt xinh!", "eye", Kind.BODY),
        Command("Open your mouth!", "Há miệng nói “Aaa” nào!", "mouth", Kind.BODY),
        Command("Touch your shoulders!", "Vỗ nhẹ vào vai của con!", "shoulder", Kind.BODY),
        Command("Touch your knees!", "Chạm vào đầu gối nào!", "knee", Kind.BODY),
        Command("Touch your toes!", "Cúi chạm ngón chân nào!", "toe", Kind.BODY),
        Command("Clap your hands!", "Vỗ tay thật to nào!", "clap", Kind.MOVE),
        Command("Jump up high!", "Nhảy cao lên nào!", "jump", Kind.MOVE),
        Command("Wave hello!", "Vẫy tay chào Lingua nhé!", "hello", Kind.MOVE),
        Command("Dance around!", "Nhún nhảy theo nhạc nào!", "dance", Kind.MOVE),
        Command("Run in place!", "Chạy bước nhỏ tại chỗ nào!", "run", Kind.MOVE),
        Command("Stretch your arms!", "Vươn vai thật cao nào!", "stretch", Kind.MOVE),
        Command("Go to sleep!", "Giả vờ nhắm mắt ngủ nào!", "sleep_bed", Kind.DAILY),
        Command("Wash your hands!", "Giả vờ rửa tay sạch sẽ!", "wash_hands", Kind.DAILY),
        Command("Brush your teeth!", "Giả vờ đánh răng nào!", "toothbrush", Kind.DAILY),
        Command("Roar like a lion!", "Gầm vang như chú sư tử!", "lion", Kind.ANIMAL),
        Command("Hop like a rabbit!", "Nhảy lò cò như chú thỏ!", "rabbit", Kind.ANIMAL)
    )

    private lateinit var speech: NativeSpeechEngine
    private lateinit var ui: KidsUi
    private lateinit var container: LinearLayout
    private var deck = listOf<Command>()
    private var idx = 0
    private var stage = Stage.ASK
    private var choices = listOf<Command>()
    private val wrongPicks = mutableSetOf<String>()
    /** Số lệnh bé chọn đúng ngay lần đầu. */
    private var right = 0
    private var gained = 0
    private var robot: RobotMascotView? = null
    private var confetti: ConfettiOverlayView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = ui.dp(v)
    private val command get() = deck[idx % deck.size]

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        ui = KidsUi(this)
        deck = commands.shuffled()
        setContentView(R.layout.activity_scroll_shell)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        ask()
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }

    private fun ask() {
        stage = Stage.ASK
        wrongPicks.clear()
        val c = command
        // Một tranh cùng nhóm để phải nghe kỹ, một tranh khác nhóm cho dễ phân biệt
        val near = commands.filter { it !== c && it.kind == c.kind }.shuffled().take(1)
        val far = commands.filter { it.kind != c.kind }.shuffled().take(3 - 1 - near.size)
        choices = (near + far + c).shuffled()
        render()
        container.postDelayed({ if (!isFinishing && !isDestroyed && stage == Stage.ASK) say() }, 260L)
    }

    private fun say() = speech.speakEnglish("Lingua says: ${command.en}")

    private fun pick(c: Command) {
        if (stage != Stage.ASK || c.art in wrongPicks) return
        if (c !== command) {
            wrongPicks += c.art
            GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
            render()
            say()
            return
        }
        stage = Stage.DO
        gained = if (wrongPicks.isEmpty()) 2 else 0
        if (gained > 0) {
            right++
            val p = ProfileManager.getActiveProfile()
            p.starsBank += gained; p.petXp += 12
            if (right >= GOAL) ProfileManager.markDailyQuestStep(1)
            ProfileManager.addXp(12); ProfileManager.save()
        }
        GlassSoundSynth.play(if (gained > 0) GlassSoundSynth.Kind.FANFARE else GlassSoundSynth.Kind.POP)
        render()
        if (gained > 0) confetti?.burst()
        robot?.bounceCheer()
        speech.speakEnglish(command.en) { if (!isFinishing && !isDestroyed && stage == Stage.DO) speech.speakKidPromptVi(command.vi) }
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        findViewById<ScenicBackdropView>(R.id.shell_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Làm theo Lingua"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        val prompt = if (stage == Stage.ASK) "Nghe Lingua rồi chọn tranh đúng nhé!" else command.en
        val sub = if (stage == Stage.ASK) (if (wrongPicks.isEmpty()) "Chạm vào đây để nghe lại" else "Chưa đúng, nghe lại rồi chọn nhé!") else command.vi
        body.addView(ui.robotPrompt(prompt, sub, ProfileManager.getActiveProfile().look, if (stage == Stage.ASK) RobotMascotView.Mood.LISTENING else RobotMascotView.Mood.STAR_EYES, palette) { say() }
            .also { robot = it.getChildAt(0) as? RobotMascotView })
        if (stage == Stage.ASK) renderAsk(body, palette) else renderDo(body, palette)
        body.addView(ui.text(if (right >= GOAL) "Đúng ngay $right lệnh rồi, giỏi quá!" else "Đúng ngay $right/$GOAL lệnh", 18f, palette.textPrimary).apply { setPadding(0, dp(12), 0, 0) })
        container.addView(FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(body, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
            addView(ConfettiOverlayView(context).also { confetti = it }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(380)))
        })
    }

    private fun renderAsk(body: LinearLayout, palette: GlassThemeEngine.Palette) {
        body.addView(ui.row(bottom = dp(12)).apply {
            addView(ui.iconButton("speaker", "Nghe lại", GlassThemeEngine.accentButton(palette, density, 20f)) { say() })
            addView(ui.gap(dp(10)))
            addView(ui.iconButton("turtle", "Đọc chậm", GlassThemeEngine.pinkButton(density, 20f)) { speech.speakSlowTurtle(command.en) })
        })
        val size = ui.artSize(150, reservedDp = 520, min = 200).coerceAtMost(ui.sized(150))
        // Hai tranh trên, một tranh dưới: tranh to, bé nhỏ dễ chạm
        choices.chunked(2).forEach { line ->
            body.addView(ui.row(bottom = dp(10)).apply {
                line.forEachIndexed { i, c ->
                    val missed = c.art in wrongPicks
                    addView(FrameLayout(context).apply {
                        background = GlassThemeEngine.candyCard(choices.indexOf(c), palette, density, 24f)
                        setPadding(dp(9), dp(9), dp(9), dp(15))
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { if (i < line.lastIndex) marginEnd = dp(12) }
                        alpha = if (missed) 0.35f else 1f
                        contentDescription = "Tranh ${choices.indexOf(c) + 1}"
                        addView(SmartVisualCardView(context).apply { bindSpec("ART:${c.art}", "🌟", palette.isDark) }, FrameLayout.LayoutParams(size, size))
                        if (!missed) { GlassTouchHelper.attachSpring(this); setOnClickListener { pick(c) } }
                    })
                }
            })
        }
    }

    private fun renderDo(body: LinearLayout, palette: GlassThemeEngine.Palette) {
        val size = ui.artSize(230, reservedDp = 480, min = 150)
        body.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette, density, 28f)
            setPadding(dp(14), dp(14), dp(14), dp(20))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            addView(SmartVisualCardView(context).apply { layoutParams = LinearLayout.LayoutParams(size, size); bindSpec("ART:${command.art}", "🌟", palette.isDark) })
            addView(ui.text(if (gained > 0) "Đúng rồi! +$gained ⭐" else "Đúng rồi! Lần sau chọn đúng ngay để có sao nhé", 20f, Color.parseColor(if (palette.isDark) "#FDE68A" else "#A34A00")).apply { setPadding(0, dp(10), 0, 0) })
            addView(ui.text("Giờ bé đứng lên làm theo nào!", 18f, palette.textPrimary).apply { setPadding(0, dp(4), 0, 0) })
        })
        body.addView(ui.bigButton("Lệnh tiếp theo", GlassThemeEngine.greenButton(density, 24f), sp = 24f) { if (stage == Stage.DO) { idx++; ask() } })
    }

    private companion object { const val GOAL = 5 }
}
