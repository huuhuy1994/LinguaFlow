package com.linguaflow.app.ui.kids

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.NumberWords
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.common.KidsActivity
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.exercise.ExerciseActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.NumberBlocks
import com.linguaflow.app.ui.visual.ScenicBackdropView

/**
 * Khám phá số 1–999: bé bấm mũi tên ở hàng trăm, chục, đơn vị, thấy ngay số khối tương ứng và nghe máy đọc.
 */
class NumberExplorerActivity : KidsActivity() {
    override val dockMain = listOf("Chơi tìm số")
    override val dockSide = listOf("Số khác")

    private lateinit var speech: NativeSpeechEngine
    private lateinit var ui: KidsUi
    private lateinit var container: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private var max = 999
    private var number = 0
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int) = ui.dp(v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        ui = KidsUi(this)
        setContentView(R.layout.activity_scroll_shell)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        if (ProfileManager.getActiveProfile().ageGroup == "4-6") { max = 20; number = 5 } else number = 125
        render()
        say(delayMs = 350L)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacksAndMessages(null)
        speech.stopSpeaking()
    }

    override fun onDestroy() { super.onDestroy(); speech.release() }

    private fun words() = NumberWords.english(number, ProfileManager.getActiveProfile().accentUk)

    /** Bé hay bấm liền nhiều cái, nên chờ bé dừng tay rồi mới đọc. */
    private fun say(delayMs: Long, slow: Boolean = false) {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ if (!isFinishing && !isDestroyed) { if (slow) speech.speakSlowTurtle(words()) else speech.speakEnglish(words()) } }, delayMs)
    }

    private fun show(n: Int) {
        number = n
        container.post { if (!isFinishing && !isDestroyed) render() }
        say(delayMs = 450L)
    }

    /** Tăng hoặc giảm một chữ số. Vượt quá phạm vi đang chọn thì chữ số đó quay về 0. */
    private fun step(place: Int, delta: Int) {
        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
        val digit = number / place % 10
        val rest = number - digit * place
        var next = (digit + delta + 10) % 10
        while (next > 0 && rest + next * place > max) next = if (delta > 0) 0 else next - 1
        show(rest + next * place)
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        findViewById<ScenicBackdropView>(R.id.shell_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Khám phá số"; setTextColor(palette.textPrimary) }
        container.removeAllViews()

        // Phạm vi số
        val ranges = ui.equalRow(bottom = dp(10))
        val choices = listOf(20, 99, 999)
        choices.forEachIndexed { i, top ->
            val on = top == max
            ranges.addView(ui.text("1–$top", 18f, if (on) Color.WHITE else palette.textPrimary).apply {
                background = GlassThemeEngine.chipBg(palette, on, density)
                minimumHeight = dp(50)
                setPadding(dp(6), dp(6), dp(6), dp(10))
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                    max = top
                    show(if (number > top) (1..top).random() else number)
                }
            }, ui.tileLp(isLast = i == choices.lastIndex, gap = dp(8)))
        }
        container.addView(ranges)

        // Cách đọc
        container.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GlassThemeEngine.glassCard(palette, density, 24f)
            setPadding(dp(14), dp(12), dp(14), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            contentDescription = words()
            addView(ui.text(words(), if (number >= 100) 25f else 32f, Color.parseColor(if (palette.isDark) "#7DD3FC" else "#1D4ED8")))
            addView(ui.text(NumberWords.vietnamese(number), 18f, palette.textSecondary, bold = false))
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { say(delayMs = 0L) }
        })

        // Ba hàng: trăm, chục, đơn vị
        val columns = ui.equalRow(bottom = dp(12))
        val places = when { max >= 100 -> listOf(100, 10, 1); else -> listOf(10, 1) }
        places.forEachIndexed { i, place -> columns.addView(placeColumn(place, palette), ui.tileLp(isLast = i == places.lastIndex, gap = dp(8))) }
        container.addView(columns)

        val audio = ui.row(bottom = dp(12))
        audio.addView(ui.iconButton("speaker", "Nghe lại", GlassThemeEngine.accentButton(palette, density, 22f)) { say(0L) })
        audio.addView(ui.gap(dp(10)))
        audio.addView(ui.iconButton("turtle", "Đọc chậm", GlassThemeEngine.pinkButton(density, 22f)) { say(0L, slow = true) })
        container.addView(audio)

        val play = ui.equalRow()
        play.addView(ui.bigButton("Số khác", GlassThemeEngine.warmButton(density, 24f), sp = 20f) {
            GlassSoundSynth.play(GlassSoundSynth.Kind.POP); show((1..max).random())
        }, ui.tileLp(isLast = false, gap = dp(10)))
        play.addView(ui.bigButton("Chơi tìm số", GlassThemeEngine.greenButton(density, 24f), sp = 20f) {
            startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.NUMBER_HUNT.id).putExtra("max", max))
        }, ui.tileLp(isLast = true))
        container.addView(play)
    }

    private fun placeColumn(place: Int, palette: GlassThemeEngine.Palette): LinearLayout {
        val (label, color, tint) = when (place) {
            100 -> Triple("Trăm", NumberBlocks.HUNDRED, 4)
            10 -> Triple("Chục", NumberBlocks.TEN, 0)
            else -> Triple("Đơn vị", NumberBlocks.ONE, 2)
        }
        val ink = if (palette.isDark) NumberBlocks.lighten(color) else color
        val digit = number / place % 10
        fun arrow(up: Boolean) = ui.text(if (up) "▲" else "▼", 24f, Color.WHITE).apply {
            background = GlassThemeEngine.softCard(hex(NumberBlocks.lighten(color, 0.12f)), hex(color), hex(NumberBlocks.darken(color)), density, 18f)
            contentDescription = if (up) "Tăng hàng ${label.lowercase()}" else "Giảm hàng ${label.lowercase()}"
            setPadding(0, 0, 0, dp(6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56))
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { step(place, if (up) 1 else -1) }
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.candyCard(tint, palette, density, 24f)
            setPadding(dp(8), dp(8), dp(8), dp(13))
            addView(ui.text(label, 17f, ink).apply { setPadding(0, 0, 0, dp(4)) })
            addView(arrow(up = true))
            addView(PlaceBlocksView(this@NumberExplorerActivity, place, digit).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, ui.sized(104)).apply { topMargin = dp(8) }
            })
            addView(ui.text("$digit", 54f, ink))
            addView(arrow(up = false))
        }
    }

    private fun hex(c: Int) = "#%06X".format(c and 0xFFFFFF)

    private class PlaceBlocksView(context: Context, private val place: Int, private val digit: Int) : View(context) {
        private val area = RectF()
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            area.set(2f, 2f, width - 2f, height - 2f)
            when (place) {
                100 -> NumberBlocks.hundreds(canvas, area, digit)
                10 -> NumberBlocks.tens(canvas, area, digit, slots = 9)
                else -> NumberBlocks.ones(canvas, area, digit, 3, rowsHint = 3)
            }
        }
    }
}
