package com.linguaflow.app.ui.kids

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.engine.TreasureHuntEngine
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.core.profile.look
import com.linguaflow.app.ui.common.KidsActivity
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.ConfettiOverlayView
import com.linguaflow.app.ui.visual.HeartsView
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * Săn kho báu: Lingua đọc yêu cầu ("Find 3 red things!"), bé chạm vào đúng các tranh.
 * Tìm đủ mọi món thì nhiệm vụ mới được tính. Chạm sai mất một tim, hết tim thì nhiệm vụ đó không tính.
 * Đủ 5 nhiệm vụ thì rương mở. Luật nằm trong [TreasureHuntEngine].
 */
class TreasureHuntActivity : KidsActivity() {
    override val dockMain = listOf("Mở rương kho báu!", "Nhiệm vụ tiếp theo", "Thử nhiệm vụ khác", "Chơi lại")
    override val dockSide = listOf("Về nhà")


    private enum class Stage { SEARCH, FOUND, MISSED, DONE }

    private lateinit var speech: NativeSpeechEngine
    private lateinit var ui: KidsUi
    private lateinit var container: LinearLayout
    private lateinit var play: TreasureHuntEngine.Play
    private var stage = Stage.SEARCH
    /** Tranh của những nhiệm vụ đã xong, hiện trên đường tới rương. */
    private val done = mutableListOf<String>()
    private val used = linkedSetOf<String>()
    private var earned = 0

    private var robot: RobotMascotView? = null
    private var confetti: ConfettiOverlayView? = null
    private var heartsRow: HeartsView? = null
    private var leftText: TextView? = null
    private val tiles = HashMap<String, Tile>()

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = ui.dp(v)
    private fun alive() = !isFinishing && !isDestroyed
    private val mission get() = play.mission
    private val young get() = ProfileManager.getActiveProfile().ageGroup.let { it == "4-6" || it == "3-5" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        ui = KidsUi(this)
        setContentView(R.layout.activity_scroll_shell)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        newRound()
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }

    private fun newRound() {
        done.clear(); used.clear(); earned = 0
        startMission()
    }

    private fun startMission() {
        play = TreasureHuntEngine.Play(TreasureHuntEngine.mission(young, used))
        used += mission.clue.tag
        stage = Stage.SEARCH
        render()
        container.postDelayed({ if (alive() && stage == Stage.SEARCH) sayMission() }, 300L)
    }

    /** Đọc tiếng Anh trước, rồi nghĩa tiếng Việt để bé hiểu phải tìm gì. */
    private fun sayMission() {
        val m = mission
        speech.speakEnglish(m.en) { if (alive() && stage == Stage.SEARCH && mission === m) speech.speakKidPromptVi(m.vi) }
    }

    private fun onTile(thing: TreasureHuntEngine.Thing) {
        if (stage != Stage.SEARCH) return
        when (play.tap(thing.art)) {
            TreasureHuntEngine.Tap.IGNORED -> { speech.speakEnglish(thing.en); return }
            TreasureHuntEngine.Tap.RIGHT -> {
                GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, mission.targets.size - play.left)
                robot?.bounceCheer()
                speech.speakEnglish(thing.en)
            }
            TreasureHuntEngine.Tap.WRONG -> {
                GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                speech.speakEnglish(thing.en) { if (alive() && stage == Stage.SEARCH) speech.speakKidPromptVi("Chưa đúng rồi, bé tìm món khác nhé!") }
            }
            TreasureHuntEngine.Tap.COMPLETE -> { refresh(); completeMission(); return }
            TreasureHuntEngine.Tap.FAILED -> { refresh(); failMission(); return }
        }
        refresh()
    }

    private fun completeMission() {
        stage = Stage.FOUND
        done += mission.targets.first().art
        val p = ProfileManager.getActiveProfile()
        p.starsBank += play.stars; earned += play.stars
        p.petXp += 12
        ProfileManager.addXp(12)
        GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
        // Cho bé kịp thấy món cuối cùng được đánh dấu đúng rồi mới sang trang khen
        container.postDelayed({
            if (!alive() || stage != Stage.FOUND) return@postDelayed
            render(); celebrate(); speech.speakEnglish(mission.praise)
        }, 650L)
    }

    private fun failMission() {
        stage = Stage.MISSED
        GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
        container.postDelayed({
            if (!alive() || stage != Stage.MISSED) return@postDelayed
            render()
            speech.speakKidPromptVi("Hết tim rồi. Nhiệm vụ này chưa được tính. Bé xem lại đáp án rồi thử nhiệm vụ khác nhé!")
        }, 650L)
    }

    private fun next() {
        when {
            stage == Stage.MISSED -> startMission()
            stage != Stage.FOUND -> return
            done.size >= TreasureHuntEngine.MISSIONS -> finishRound()
            else -> startMission()
        }
    }

    private fun finishRound() {
        stage = Stage.DONE
        val p = ProfileManager.getActiveProfile()
        p.starsBank += CHEST_STARS; earned += CHEST_STARS
        ProfileManager.markDailyQuestStep(1)
        ProfileManager.addXp(20)
        GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
        render()
        celebrate()
        speech.speakKidPromptVi("Bé làm xong ${TreasureHuntEngine.MISSIONS} nhiệm vụ rồi! Rương kho báu mở ra rồi!")
    }

    private fun celebrate() { confetti?.burst(); robot?.bounceCheer() }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        findViewById<ScenicBackdropView>(R.id.shell_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Săn kho báu"; setTextColor(palette.textPrimary) }

        robot = null; heartsRow = null; leftText = null; tiles.clear()
        container.removeAllViews()
        (container.parent as? ScrollView)?.scrollTo(0, 0)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        body.addView(chestRow(palette))
        when (stage) {
            Stage.SEARCH -> renderSearch(body, palette)
            Stage.FOUND -> renderFound(body, palette)
            Stage.MISSED -> renderMissed(body, palette)
            Stage.DONE -> renderDone(body, palette)
        }
        container.addView(FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(body, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
            addView(ConfettiOverlayView(context).also { confetti = it }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(420)))
        })
    }

    /** Năm ô nhiệm vụ dẫn tới rương: bé thấy mình đã xong mấy nhiệm vụ và còn bao nhiêu. */
    private fun chestRow(palette: GlassThemeEngine.Palette) = ui.row(bottom = dp(10)).apply {
        background = GlassThemeEngine.glassCard(palette, density, 24f)
        setPadding(dp(8), dp(7), dp(8), dp(12))
        contentDescription = "Đã xong ${done.size} trên ${TreasureHuntEngine.MISSIONS} nhiệm vụ"
        val slot = ui.sized(42)
        for (i in 0 until TreasureHuntEngine.MISSIONS) addView(FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(slot, slot).apply { marginEnd = dp(6) }
            val got = done.getOrNull(i)
            if (got != null) addView(SmartVisualCardView(context).apply { bindSpec("ART:$got", "🌟", false) }, FrameLayout.LayoutParams(slot, slot))
            else addView(ui.text("${i + 1}", 18f, palette.textSecondary).apply {
                background = GlassThemeEngine.softCard("#F1F5F9", "#E2E8F0", "#CBD5E1", density, 14f)
                if (palette.isDark) setTextColor(Color.parseColor("#334155"))
            }, FrameLayout.LayoutParams(slot, slot))
        })
        addView(SmartVisualCardView(context).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(54), ui.sized(54))
            bindSpec("ART:treasure", "🎁", false)
            alpha = if (stage == Stage.DONE) 1f else 0.55f
        })
    }

    private fun renderSearch(body: LinearLayout, palette: GlassThemeEngine.Palette) {
        body.addView(ui.robotPrompt(mission.en, mission.vi, ProfileManager.getActiveProfile().look, RobotMascotView.Mood.LISTENING, palette) { sayMission() }.also { robot = it.getChildAt(0) as? RobotMascotView })
        body.addView(ui.row(bottom = dp(8)).apply {
            leftText = ui.text("", 18f, palette.textPrimary).apply { gravity = Gravity.START; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(8) } }
            addView(leftText)
            heartsRow = HeartsView(context, TreasureHuntEngine.HEARTS)
            addView(heartsRow)
        })
        body.addView(grid(palette, answers = false))
        refresh()
    }

    /** Bé nhỏ có 6 tranh, xếp 2 cột cho tranh to; 9 tranh hoặc máy thấp thì xếp 3 cột. Máy tính bảng nằm ngang xếp một, hai hàng. */
    private val columns: Int get() {
        val short = resources.displayMetrics.heightPixels / density < 700f
        return if (ui.columns >= 4) 5 else if (mission.tiles.size > 6 || ui.columns == 3 || short) 3 else 2
    }

    /** Cỡ tranh vừa đủ để cả lưới nằm trọn trong màn hình, bé không phải cuộn đi tìm. */
    private val tileSize: Int get() {
        val m = resources.displayMetrics
        val rows = (mission.tiles.size + columns - 1) / columns
        val side = minOf((m.widthPixels / density - 30f * (columns + 1)) / columns, (m.heightPixels / density - 372f) / rows - 46f, 170f)
        return (side.coerceAtLeast(60f) * density).toInt()
    }

    private fun grid(palette: GlassThemeEngine.Palette, answers: Boolean) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        mission.tiles.chunked(columns).forEach { line ->
            val row = ui.equalRow(bottom = dp(8))
            line.forEachIndexed { i, thing ->
                val tile = Tile(thing, palette, answers)
                tiles[thing.art] = tile
                row.addView(tile.view, ui.tileLp(isLast = i == line.lastIndex, gap = dp(8)))
            }
            addView(row)
        }
    }

    /** Một ô tranh. Viền xanh là đúng, viền đỏ và mờ đi là chạm sai. */
    private inner class Tile(val thing: TreasureHuntEngine.Thing, palette: GlassThemeEngine.Palette, private val answers: Boolean) {
        private val frame = GradientDrawable().apply { cornerRadius = 20f * density }
        private val mark = ui.text("", 20f, Color.WHITE)
        private val label = ui.text(thing.en, 15.5f, palette.textPrimary).apply { maxLines = 1 }
        private val face = if (palette.isDark) Color.parseColor("#22315C") else Color.WHITE
        private val idle = if (palette.isDark) Color.parseColor("#4B629E") else Color.parseColor("#BFD6F6")
        private val size = tileSize

        val view: View = LinearLayout(this@TreasureHuntActivity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = frame
            setPadding(dp(5), dp(6), dp(5), dp(6))
            addView(FrameLayout(context).apply {
                layoutParams = LinearLayout.LayoutParams(size, size)
                addView(SmartVisualCardView(context).apply { bindSpec("ART:${thing.art}", "🔍", palette.isDark) }, FrameLayout.LayoutParams(size, size))
                addView(mark, FrameLayout.LayoutParams(dp(34), dp(34), Gravity.TOP or Gravity.END))
            })
            addView(label)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { if (answers) speech.speakEnglish(thing.en) else onTile(thing) }
        }

        fun refresh() {
            val right = play.isFound(thing.art) || answers && play.isTarget(thing.art)
            val wrong = !right && play.isMissed(thing.art)
            val color = if (right) GREEN else if (wrong) RED else idle
            frame.setColor(face)
            frame.setStroke(dp(if (right || wrong) 4 else 2), color)
            mark.visibility = if (right || wrong) View.VISIBLE else View.GONE
            mark.text = if (right) "✓" else "✕"
            mark.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color) }
            // Tên chỉ hiện sau khi bé đã chọn, để bé nhìn tranh mà nghĩ chứ không dò chữ
            label.visibility = if (right || wrong || answers) View.VISIBLE else View.INVISIBLE
            view.alpha = if (wrong || answers && !right) 0.5f else 1f
            view.contentDescription = thing.en + if (right) ", đúng" else if (wrong) ", sai" else ""
        }
    }

    /** Cập nhật ô tranh, số tim và số món còn thiếu mà không dựng lại cả màn hình. */
    private fun refresh() {
        tiles.values.forEach { it.refresh() }
        heartsRow?.hearts = play.hearts
        leftText?.text = if (play.left > 0) "Còn thiếu ${play.left} món" else "Đủ rồi!"
    }

    private fun renderFound(body: LinearLayout, palette: GlassThemeEngine.Palette) {
        body.addView(resultCard(mission.praise, "+${play.stars} ⭐" + if (play.stars == 1) "  (không chạm sai được 2 ⭐)" else "", palette) { speech.speakEnglish(mission.praise) })
        val last = done.size >= TreasureHuntEngine.MISSIONS
        body.addView(ui.bigButton(if (last) "Mở rương kho báu!" else "Nhiệm vụ tiếp theo", GlassThemeEngine.greenButton(density, 24f), sp = 24f) { next() }.apply { minimumHeight = ui.sized(80) })
    }

    private fun renderMissed(body: LinearLayout, palette: GlassThemeEngine.Palette) {
        body.addView(ui.text("Hết tim! Nhiệm vụ này chưa tính", 21f, palette.textPrimary).apply { setPadding(dp(8), dp(4), dp(8), 0) })
        body.addView(ui.text("Đáp án đúng có viền xanh. Chạm vào để nghe tên.", 16f, palette.textSecondary, bold = false).apply { setPadding(dp(8), dp(2), dp(8), dp(10)) })
        body.addView(grid(palette, answers = true))
        tiles.values.forEach { it.refresh() }
        body.addView(ui.gap(1, dp(6)))
        body.addView(ui.bigButton("Thử nhiệm vụ khác", GlassThemeEngine.accentButton(palette, density, 24f), sp = 23f) { next() })
    }

    private fun renderDone(body: LinearLayout, palette: GlassThemeEngine.Palette) {
        val size = ui.artSize(240, reservedDp = 500, min = 130)
        body.addView(card(palette).apply {
            addView(SmartVisualCardView(context).apply { layoutParams = LinearLayout.LayoutParams(size, size); bindSpec("ART:treasure", "🎁", palette.isDark) })
            addView(ui.text("Rương mở rồi!", 28f, Color.parseColor(if (palette.isDark) "#7DD3FC" else "#1D4ED8")).apply { setPadding(0, dp(10), 0, 0) })
            addView(ui.text("Bé xong ${TreasureHuntEngine.MISSIONS} nhiệm vụ, được $earned ⭐", 20f, Color.parseColor(if (palette.isDark) "#FDE68A" else "#A34A00")).apply { setPadding(0, dp(4), 0, 0) })
        })
        body.addView(ui.bigButton("Chơi lại", GlassThemeEngine.greenButton(density, 24f)) { newRound() })
        body.addView(ui.gap(1, dp(10)))
        body.addView(ui.iconButton("home", "Về nhà", GlassThemeEngine.accentButton(palette, density, 24f), weight = 0f, sp = 20f) { finish() })
    }

    private fun card(palette: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = GlassThemeEngine.glassCard(palette, density, 30f)
        setPadding(dp(12), dp(16), dp(12), dp(22))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(16) }
    }

    /** Khen kèm đủ các món vừa tìm, để bé nghe lại từng tên. */
    private fun resultCard(title: String, sub: String, palette: GlassThemeEngine.Palette, onTap: () -> Unit) = card(palette).apply {
        contentDescription = title
        setOnClickListener { onTap() }
        val count = mission.targets.size
        val size = ui.sized(if (count > 2) 100 else 140)
        addView(ui.row().apply {
            mission.targets.forEach { t ->
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    contentDescription = t.en
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    GlassTouchHelper.attachSpring(this)
                    addView(SmartVisualCardView(context).apply { layoutParams = LinearLayout.LayoutParams(size, size); bindSpec("ART:${t.art}", "🌟", palette.isDark) })
                    addView(ui.text(t.en, 18f, palette.textPrimary).apply { setPadding(0, dp(4), 0, 0); maxLines = 2 })
                    setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.POP); speech.speakEnglish(t.en) }
                })
            }
        })
        addView(ui.text(title, 25f, Color.parseColor(if (palette.isDark) "#7DD3FC" else "#1D4ED8")).apply { setPadding(0, dp(12), 0, 0) })
        addView(ui.text(sub, 18f, Color.parseColor(if (palette.isDark) "#FDE68A" else "#A34A00")).apply { setPadding(0, dp(4), 0, 0) })
    }

    private companion object {
        const val CHEST_STARS = 5
        val GREEN = Color.parseColor("#16A34A")
        val RED = Color.parseColor("#DC2626")
    }
}
