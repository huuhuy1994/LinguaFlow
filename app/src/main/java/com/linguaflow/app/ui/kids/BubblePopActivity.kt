package com.linguaflow.app.ui.kids

import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import kotlin.math.hypot
import kotlin.random.Random

class BubblePopActivity : AppCompatActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private lateinit var vocabPool: List<VocabItem>
    private var targetWord: VocabItem? = null
    private var score = 0
    private var timer: CountDownTimer? = null
    private var gameActive = true
    private var tvHud: TextView? = null
    private var tvTarget: TextView? = null
    private var canvasView: BubbleCanvasView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)

        val lid = intent.getStringExtra("lesson_id") ?: "animals"
        val lesson = CurriculumRepository.getLesson(lid) ?: CurriculumRepository.getAllLessons().first()
        vocabPool = lesson.vocab

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }

        buildGameUi(lesson.title)
        pickNextTarget()
        startGameTimer()
    }

    override fun onDestroy() {
        super.onDestroy()
        timer?.cancel()
        canvasView?.stopLoop()
        speech.release()
    }

    private fun buildGameUi(lessonTitle: String) {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        rootLayout.background = GlassThemeEngine.auroraBackground(palette)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { text = "🫧 Bubble Pop · $lessonTitle"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val hudCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 18f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        tvHud = TextView(this).apply { text = "⏱ 60s   ·   🎯 Điểm: 0"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); gravity = Gravity.CENTER }
        tvTarget = TextView(this).apply {
            text = "🔊 Chạm vào bong bóng đúng với từ vừa nghe!"
            textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(palette.accentStart); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(4))
        }
        val btnReplay = TextView(this).apply {
            text = "🔊 Nghe lại từ cần tìm  ·  🐢 Chậm"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.accentButton(palette, density, 12f); setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { targetWord?.let { speech.speakSlowTurtle(it.en) } }
        }
        hudCard.addView(tvHud); hudCard.addView(tvTarget); hudCard.addView(btnReplay)
        container.addView(hudCard)

        canvasView = BubbleCanvasView(this, vocabPool, palette.isDark) { tapped ->
            if (!gameActive) return@BubbleCanvasView
            if (tapped.en == targetWord?.en) {
                score++
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                pickNextTarget()
            } else {
                GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                targetWord?.let { speech.speakSlowTurtle(it.en) }
            }
        }.apply {
            background = GlassThemeEngine.glassCard(palette, density, 22f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(420))
        }
        container.addView(canvasView)
    }

    private fun pickNextTarget() {
        targetWord = vocabPool.random()
        val w = targetWord ?: return
        tvTarget?.text = "🔎 Tìm bong bóng: “${w.en}” (${w.vi})"
        speech.speakEnglish(w.en)
    }

    private fun startGameTimer() {
        timer?.cancel()
        timer = object : CountDownTimer(60_000L, 1000L) {
            override fun onTick(ms: Long) {
                tvHud?.text = "⏱ ${ms / 1000L}s   ·   🎯 Điểm: $score"
            }
            override fun onFinish() {
                gameActive = false
                canvasView?.stopLoop()
                val stars = (score / 4).coerceIn(1, 5)
                val p = ProfileManager.getActiveProfile()
                p.starsBank += stars
                ProfileManager.addXp(score * 4 + 10)
                GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
                tvHud?.text = "🎉 HẾT GIỜ! Bé làm vỡ $score bong bóng! (+$stars ⭐)"
                tvTarget?.text = "Chạm nút Quay lại ở trên hoặc chơi tiếp ở màn hình chính!"
            }
        }.start()
    }

    private class BubbleCanvasView(
        context: Context,
        private val pool: List<VocabItem>,
        private val darkMode: Boolean,
        private val onPop: (VocabItem) -> Unit
    ) : View(context) {

        private data class Bubble(var x: Float, var y: Float, val r: Float, val vy: Float, var item: VocabItem)
        private val bubbles = mutableListOf<Bubble>()
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3.5f }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
        private var running = true
        private val tick = object : Runnable {
            override fun run() {
                if (!running) return
                step(); invalidate(); postDelayed(this, 16L)
            }
        }

        init { post(tick) }
        fun stopLoop() { running = false; removeCallbacks(tick) }

        private fun ensureBubbles() {
            if (bubbles.isNotEmpty() || width <= 0 || height <= 0 || pool.isEmpty()) return
            val d = resources.displayMetrics.density
            val rad = 38f * d
            pool.forEachIndexed { idx, item ->
                val bx = rad + ((width - rad * 2f) * (idx + 0.5f) / pool.size)
                val by = height + idx * 72f * d
                bubbles.add(Bubble(bx, by, rad, (1.4f + Random.nextFloat() * 1.1f) * d, item))
            }
        }

        private fun step() {
            ensureBubbles()
            for (b in bubbles) {
                b.y -= b.vy
                if (b.y < -b.r) {
                    b.y = height + b.r
                    b.x = b.r + Random.nextFloat() * (width - b.r * 2f).coerceAtLeast(10f)
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN) {
                for (b in bubbles) {
                    if (hypot(event.x - b.x, event.y - b.y) <= b.r * 1.25f) {
                        val hit = b.item
                        b.y = height + b.r
                        b.x = b.r + Random.nextFloat() * (width - b.r * 2f).coerceAtLeast(10f)
                        onPop(hit); performClick(); return true
                    }
                }
            }
            return true
        }
        override fun performClick(): Boolean = super.performClick()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            ensureBubbles()
            for (b in bubbles) {
                fillPaint.color = if (darkMode) Color.argb(135, 96, 165, 250) else Color.argb(190, 255, 255, 255)
                canvas.drawCircle(b.x, b.y, b.r, fillPaint)
                rimPaint.color = Color.argb(230, 255, 255, 255)
                canvas.drawCircle(b.x, b.y, b.r, rimPaint)
                // Glossy bubble highlight
                fillPaint.color = Color.argb(170, 255, 255, 255)
                canvas.drawCircle(b.x - b.r * 0.32f, b.y - b.r * 0.34f, b.r * 0.18f, fillPaint)
                // Visual cue inside bubble
                textPaint.textSize = b.r * 0.95f
                textPaint.color = if (darkMode) Color.WHITE else Color.parseColor("#12224A")
                val fm = textPaint.fontMetrics
                canvas.drawText(b.item.emoji, b.x, b.y - (fm.ascent + fm.descent) / 2f, textPaint)
            }
        }
    }
}
