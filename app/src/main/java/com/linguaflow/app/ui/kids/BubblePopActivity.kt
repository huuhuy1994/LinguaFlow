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
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.ArtBitmapCache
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
        CurriculumRepository.init(this); ProfileManager.init(this); speech = NativeSpeechEngine(this)

        val lid = intent.getStringExtra("lesson_id") ?: "animals"
        val lesson = LessonsDatabase.getLessonById(this, lid) ?: CurriculumRepository.getLesson(lid) ?: CurriculumRepository.getAllLessons().first()
        vocabPool = lesson.vocab

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }

        buildGameUi(lesson.title)
        pickNextTarget()
        startGameTimer()
    }

    override fun onDestroy() { super.onDestroy(); timer?.cancel(); canvasView?.stopLoop(); speech.release() }

    private fun buildGameUi(lessonTitle: String) {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark
        }
        rootLayout.background = GlassThemeEngine.auroraBackground(palette)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { text = "Bubble Pop · $lessonTitle"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val hudCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(14), dp(12), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        tvHud = TextView(this).apply { text = "Thời gian: 60s   ·   Điểm: 0"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); gravity = Gravity.CENTER }
        tvTarget = TextView(this).apply {
            text = "Chạm bong bóng đúng với từ vừa nghe!"
            textSize = 17.5f; setTypeface(null, Typeface.BOLD); setTextColor(palette.accentEnd); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(8))
        }

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnRow.addView(makeActionBtn("speaker", "Nghe lại", GlassThemeEngine.accentButton(palette, density, 14f)) { targetWord?.let { speech.speakEnglish(it.en) } })
        btnRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(10), 1) })
        btnRow.addView(makeActionBtn("turtle", "Rùa chậm 0.6x", GlassThemeEngine.greenButton(density, 14f)) { targetWord?.let { speech.speakSlowTurtle(it.en) } })
        hudCard.addView(tvHud); hudCard.addView(tvTarget); hudCard.addView(btnRow)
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
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(450))
        }
        container.addView(canvasView)
    }

    private fun makeActionBtn(icon: String, label: String, bg: android.graphics.drawable.Drawable, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = bg; setPadding(dp(10), dp(10), dp(12), dp(12))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        GlassTouchHelper.attachSpring(this)
        addView(KidsUiIconView(this@BubblePopActivity).apply { layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(6) }; setIcon(icon, Color.TRANSPARENT, Color.WHITE, false) })
        addView(TextView(this@BubblePopActivity).apply { text = label; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE) })
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }

    private fun pickNextTarget() {
        targetWord = vocabPool.random()
        val w = targetWord ?: return
        tvTarget?.text = "Tìm bong bóng: “${w.en}” (${w.vi})"
        speech.speakEnglish(w.en)
    }

    private fun startGameTimer() {
        timer?.cancel()
        timer = object : CountDownTimer(60_000L, 1000L) {
            override fun onTick(ms: Long) { tvHud?.text = "Thời gian: ${ms / 1000L}s   ·   Điểm: $score" }
            override fun onFinish() {
                gameActive = false; canvasView?.stopLoop()
                val stars = (score / 4).coerceIn(1, 5)
                val p = ProfileManager.getActiveProfile()
                p.starsBank += stars; ProfileManager.addXp(score * 4 + 10); ProfileManager.markDailyQuestStep(1)
                GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
                tvHud?.text = "HẾT GIỜ! Bé làm vỡ $score bong bóng! (+$stars ⭐)"
                tvTarget?.text = "Giỏi quá bé ơi! Bấm nút Quay lại để chơi tiếp nhé!"
            }
        }.start()
    }

    private class BubbleCanvasView(
        context: Context,
        private val pool: List<VocabItem>,
        private val darkMode: Boolean,
        private val onPop: (VocabItem) -> Unit
    ) : View(context) {

        private data class Bubble(var x: Float, var y: Float, val r: Float, val vy: Float, val rimColor: Int, var item: VocabItem)
        private val bubbles = mutableListOf<Bubble>()
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val clipPath = Path()
        private val dstRect = RectF()
        private val rimColors = listOf(
            Color.parseColor("#38BDF8"), Color.parseColor("#34D399"),
            Color.parseColor("#F59E0B"), Color.parseColor("#F472B6"),
            Color.parseColor("#A78BFA")
        )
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
            val rad = 46f * d
            pool.forEachIndexed { idx, item ->
                val bx = rad + ((width - rad * 2f) * (idx + 0.5f) / pool.size)
                val by = height * 0.25f + (idx % 3) * (height * 0.26f)
                bubbles.add(Bubble(bx, by, rad, (1.15f + Random.nextFloat() * 0.85f) * d, rimColors[idx % rimColors.size], item))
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
                    if (hypot(event.x - b.x, event.y - b.y) <= b.r * 1.20f) {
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
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f || h <= 0f) return
            val d = resources.displayMetrics.density
            val corner = 24f * d

            // Cheerful soft pastel sky/bubble ocean backdrop so every bubble pops vividly!
            bgPaint.shader = LinearGradient(
                0f, 0f, 0f, h,
                if (darkMode) Color.parseColor("#1D2E5E") else Color.parseColor("#D8F1FF"),
                if (darkMode) Color.parseColor("#121D3D") else Color.parseColor("#EEF9FF"),
                Shader.TileMode.CLAMP
            )
            dstRect.set(0f, 0f, w, h)
            clipPath.reset(); clipPath.addRoundRect(dstRect, corner, corner, Path.Direction.CW)
            canvas.save(); canvas.clipPath(clipPath)
            canvas.drawRect(dstRect, bgPaint)

            ensureBubbles()
            for (b in bubbles) {
                // Soft drop shadow
                fillPaint.color = Color.argb(42, 15, 23, 42)
                canvas.drawCircle(b.x, b.y + 4f * d, b.r, fillPaint)

                // Crisp white bubble base
                fillPaint.color = Color.WHITE
                canvas.drawCircle(b.x, b.y, b.r, fillPaint)

                // Real 2.5D Storybook WebP / Cached Vector clipped inside circle!
                val artKey = b.item.visualSpec.removePrefix("ART:").substringBefore(":").ifBlank { b.item.en.lowercase() }
                val bmp = ArtBitmapCache.getWebpBitmap(context, artKey)
                    ?: ArtBitmapCache.getOrRenderVectorBitmap(artKey, (b.r * 1.8f).toInt().coerceAtLeast(96))
                if (bmp != null) {
                    val innerR = b.r - 4f * d
                    val cPath = Path().apply { addCircle(b.x, b.y, innerR, Path.Direction.CW) }
                    canvas.save(); canvas.clipPath(cPath)
                    dstRect.set(b.x - innerR, b.y - innerR, b.x + innerR, b.y + innerR)
                    canvas.drawBitmap(bmp, null, dstRect, null)
                    canvas.restore()
                }

                // Vivid colorful candy bubble ring + glossy white shine dot
                rimPaint.strokeWidth = 4.5f * d
                rimPaint.color = b.rimColor
                canvas.drawCircle(b.x, b.y, b.r - 2f * d, rimPaint)

                fillPaint.color = Color.argb(175, 255, 255, 255)
                canvas.drawOval(b.x - b.r * 0.56f, b.y - b.r * 0.68f, b.x - b.r * 0.14f, b.y - b.r * 0.36f, fillPaint)
            }
            canvas.restore()

            rimPaint.strokeWidth = 2f * d
            rimPaint.color = if (darkMode) Color.parseColor("#3C528E") else Color.parseColor("#BAE6FD")
            dstRect.set(1f, 1f, w - 1f, h - 1f)
            canvas.drawRoundRect(dstRect, corner, corner, rimPaint)
        }
    }
}
