package com.linguaflow.app.ui.kids

import com.linguaflow.app.ui.theme.KidsFonts
import com.linguaflow.app.ui.theme.kidsBold
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import android.widget.FrameLayout
import com.linguaflow.app.core.data.KidsTopicCatalog
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.ui.visual.ConfettiOverlayView
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.ArtBitmapCache
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.SmartVisualCardView
import kotlin.math.hypot
import kotlin.random.Random

class BubblePopActivity : KidsActivity() {
    override val dockMain = listOf("Chơi lại", "Nghe lại")
    override val dockSide = listOf("Bài khác", "Đọc chậm")


    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private lateinit var vocabPool: List<VocabItem>
    private var targetWord: VocabItem? = null
    private var score = 0
    private var wrong = 0
    private var timer: CountDownTimer? = null
    /** Thời gian còn lại của ván; giữ nguyên khi bé tạm rời màn hình. */
    private var leftMs = GAME_MS
    private var gameActive = true
    private var tvHud: TextView? = null
    private var tvTarget: TextView? = null
    private var currentLessonId: String = "animals"
    private var currentLessonTitle: String = "Animals"
    private var canvasView: BubbleCanvasView? = null
    private var endActionRow: LinearLayout? = null
    private var confettiView: ConfettiOverlayView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ProfileManager.init(this)
        ArtBitmapCache.preloadPack(this)
        speech = NativeSpeechEngine(this)

        val lid = intent.getStringExtra("lesson_id") ?: "animals"
        val lesson = CurriculumRepository.getLesson(lid)
            ?: LessonsDatabase.getLessonById(this, lid)
            ?: CurriculumRepository.getAllLessons().first()
        currentLessonId = lesson.id
        currentLessonTitle = lesson.title
        vocabPool = lesson.vocab

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }

        buildGameUi(lesson.title)
        pickNextTarget()
    }

    override fun onPause() {
        super.onPause()
        timer?.cancel()
        canvasView?.pauseLoop()
        speech.stopSpeaking()
    }

    override fun onResume() {
        super.onResume()
        if (gameActive) { canvasView?.resumeLoop(); startGameTimer() }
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
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Bong bóng"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val hudCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(14), dp(12), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        tvHud = TextView(this).apply {
            text = "Còn 60 giây   ·   đúng 0   ·   sai 0"
            textSize = 18f; kidsBold(); setTextColor(palette.textPrimary); gravity = Gravity.CENTER
        }
        tvTarget = TextView(this).apply {
            text = "Chạm bong bóng đúng với từ vừa nghe!"
            textSize = 26f; kidsBold()
            // High contrast in BOTH Light (#1D4ED8) and Dark (#38BDF8) mode!
            setTextColor(if (palette.isDark) Color.parseColor("#7DD3FC") else Color.parseColor("#1D4ED8"))
            gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(8))
        }

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnRow.addView(makeActionBtn("speaker", "Nghe lại", GlassThemeEngine.accentButton(palette, density, 18f)) { targetWord?.let { speech.speakEnglish(it.en) } })
        btnRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(10), 1) })
        btnRow.addView(makeActionBtn("turtle", "Đọc chậm", GlassThemeEngine.pinkButton(density, 18f)) { targetWord?.let { speech.speakSlowTurtle(it.en) } })
        endActionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        }
        endActionRow?.addView(TextView(this).apply {
            text = "Chơi lại"; textSize = 20f; minimumHeight = dp(60); kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 14f); setPadding(dp(10), dp(11), dp(10), dp(13))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { restartGame(currentLessonId) }
        })
        endActionRow?.addView(TextView(this).apply {
            text = "Bài khác"; textSize = 20f; minimumHeight = dp(60); kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.warmButton(density, 14f); setPadding(dp(10), dp(11), dp(10), dp(13))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                val other = KidsTopicCatalog.randomOtherKidLesson(currentLessonId)
                restartGame(other?.id ?: currentLessonId)
            }
        })
        hudCard.addView(tvHud); hudCard.addView(tvTarget); hudCard.addView(btnRow); hudCard.addView(endActionRow)
        container.addView(hudCard)

        val stageWrap = FrameLayout(this).apply {
            // Khung chơi vừa phần màn hình còn lại, bé không phải cuộn để thấy bong bóng
            val freeDp = resources.displayMetrics.heightPixels / density - 330f
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(freeDp.toInt().coerceIn(300, 900)))
        }
        confettiView = ConfettiOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        canvasView = BubbleCanvasView(this, vocabPool, palette.isDark) { tapped ->
            if (!gameActive) return@BubbleCanvasView
            if (tapped.en == targetWord?.en) {
                score++
                updateHud()
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                pickNextTarget()
            } else {
                wrong++
                updateHud()
                GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                targetWord?.let { speech.speakSlowTurtle(it.en) }
            }
        }.apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        stageWrap.addView(canvasView)
        stageWrap.addView(confettiView)
        container.addView(stageWrap)
    }

    private fun makeActionBtn(icon: String, label: String, bg: android.graphics.drawable.Drawable, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = bg; setPadding(dp(10), dp(10), dp(12), dp(14)); minimumHeight = dp(58)
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        GlassTouchHelper.attachSpring(this)
        addView(KidsUiIconView(this@BubblePopActivity).apply { layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(6) }; setIcon(icon, Color.TRANSPARENT, Color.WHITE, false) })
        addView(TextView(this@BubblePopActivity).apply { text = label; textSize = 18f; maxLines = 1; kidsBold(); setTextColor(Color.WHITE) })
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }

    private fun pickNextTarget() {
        val prev = targetWord?.en
        val candidates = if (vocabPool.size > 1 && prev != null) vocabPool.filter { it.en != prev } else vocabPool
        targetWord = candidates.randomOrNull() ?: vocabPool.firstOrNull()
        val w = targetWord ?: return
        tvTarget?.text = "Tìm “${w.en}”!"
        speech.speakEnglish(w.en)
    }

    private fun startGameTimer() {
        timer?.cancel()
        timer = object : CountDownTimer(leftMs.coerceAtLeast(1000L), 1000L) {
            override fun onTick(ms: Long) { leftMs = ms; updateHud() }
            override fun onFinish() {
                gameActive = false; canvasView?.stopLoop()
                // Chạm sai bị trừ, nên chạm bừa hay ngồi chờ hết giờ thì không có sao
                val net = (score - wrong).coerceAtLeast(0)
                val stars = (net / POINTS_PER_STAR).coerceAtMost(5)
                val p = ProfileManager.getActiveProfile()
                p.starsBank += stars; ProfileManager.addXp(net * 4)
                if (stars > 0) ProfileManager.markDailyQuestStep(1)
                ProfileManager.save()
                GlassSoundSynth.play(if (stars > 0) GlassSoundSynth.Kind.FANFARE else GlassSoundSynth.Kind.TICK)
                tvHud?.text = "Đúng $score, sai $wrong" + if (stars > 0) ", nhận $stars ⭐" else ". Cần đúng hơn sai $POINTS_PER_STAR quả để có sao"
                tvTarget?.text = if (stars > 0) "Giỏi quá bé ơi!" else "Mình chơi lại nhé!"
                endActionRow?.visibility = View.VISIBLE
                if (stars > 0) confettiView?.burst()
            }
        }.start()
    }

    private fun updateHud() { if (gameActive) tvHud?.text = "Còn ${(leftMs + 999L) / 1000L} giây   ·   đúng $score   ·   sai $wrong" }

    private fun restartGame(lessonId: String) {
        timer?.cancel()
        canvasView?.stopLoop()
        val next = CurriculumRepository.getLesson(lessonId)
            ?: LessonsDatabase.getLessonById(this, lessonId)
            ?: CurriculumRepository.getAllLessons().first()
        currentLessonId = next.id
        currentLessonTitle = next.title
        vocabPool = next.vocab
        score = 0
        wrong = 0
        leftMs = GAME_MS
        gameActive = true
        buildGameUi(currentLessonTitle)
        pickNextTarget()
        startGameTimer()
    }

    private companion object { const val GAME_MS = 60_000L; const val POINTS_PER_STAR = 4 }

    private class BubbleCanvasView(
        context: Context,
        private val pool: List<VocabItem>,
        private val darkMode: Boolean,
        private val onPop: (VocabItem) -> Unit
    ) : View(context) {

        private data class Bubble(var x: Float, var y: Float, val r: Float, val vy: Float, val rimColor: Int, var item: VocabItem)
        private val bubbles = mutableListOf<Bubble>()
        private val renderedCache = HashMap<String, Bitmap>()
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = KidsFonts.bold(context)
        }
        private val clipPath = Path()
        private val bubbleClipPath = Path()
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
        fun pauseLoop() { running = false; removeCallbacks(tick) }
        fun resumeLoop() { if (!running) { running = true; post(tick) } }
        fun stopLoop() {
            running = false
            removeCallbacks(tick)
            renderedCache.values.forEach { if (!it.isRecycled) it.recycle() }
            renderedCache.clear()
        }

        private fun ensureBubbles() {
            if (bubbles.isNotEmpty() || width <= 0 || height <= 0 || pool.isEmpty()) return
            val d = resources.displayMetrics.density
            val rad = (width / d / 7.2f).coerceIn(46f, 84f) * d
            pool.forEachIndexed { idx, item ->
                val bx = rad + ((width - rad * 2f) * (idx + 0.5f) / pool.size)
                val by = height * 0.25f + (idx % 3) * (height * 0.26f)
                bubbles.add(Bubble(bx, by, rad, (1.10f + Random.nextFloat() * 0.80f) * d, rimColors[idx % rimColors.size], item))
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
                parent?.requestDisallowInterceptTouchEvent(true)
                for (b in bubbles) {
                    if (hypot(event.x - b.x, event.y - b.y) <= b.r * 1.22f) {
                        val hit = b.item
                        b.y = height + b.r
                        b.x = b.r + Random.nextFloat() * (width - b.r * 2f).coerceAtLeast(10f)
                        onPop(hit); performClick(); return true
                    }
                }
            } else if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
                parent?.requestDisallowInterceptTouchEvent(false)
            }
            return true
        }
        override fun performClick(): Boolean = super.performClick()

        /**
         * Resolves ANY VocabItem (2.5D WebP, NUMBER:*, COLOR:*, SHAPE:*, CALENDAR:*, PLANET:*, etc.)
         * into a cached bitmap so parametric lessons like "Tens 30–100" NEVER show "NUMBE"!
         */
        private fun getBubbleVisualBitmap(item: VocabItem, pixelSize: Int): Bitmap? {
            val spec = item.visualSpec
            if (spec.startsWith("ART:")) {
                val artKey = spec.removePrefix("ART:").substringBefore(":").ifBlank { item.en.lowercase() }
                ArtBitmapCache.getWebpBitmap(context, artKey)?.let { return it }
            }
            val cacheKey = "${item.visualType.name}:$spec:${item.en}"
            renderedCache[cacheKey]?.let { if (!it.isRecycled) return it }

            val sz = pixelSize.coerceIn(128, 224)
            val cardView = SmartVisualCardView(context).apply {
                bind(item, isDark = false)
                measure(
                    MeasureSpec.makeMeasureSpec(sz, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(sz, MeasureSpec.EXACTLY)
                )
                layout(0, 0, sz, sz)
            }
            val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            cardView.draw(c)
            renderedCache[cacheKey] = bmp
            return bmp
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f || h <= 0f) return
            val d = resources.displayMetrics.density
            val corner = 24f * d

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
                fillPaint.shader = null
                fillPaint.color = Color.argb(42, 15, 23, 42)
                canvas.drawCircle(b.x, b.y + 4f * d, b.r, fillPaint)

                // Crisp white bubble base
                fillPaint.color = Color.WHITE
                canvas.drawCircle(b.x, b.y, b.r, fillPaint)

                val innerR = b.r - 4f * d
                val spec = b.item.visualSpec

                when {
                    // Direct crystal-clear large numerals for NUMBER:* (30, 40, 50, 80, 100, 1st, +...)
                    spec.startsWith("NUMBER:") -> {
                        val numStr = spec.removePrefix("NUMBER:")
                        numPaint.color = b.rimColor
                        numPaint.textSize = when {
                            numStr.length <= 2 -> b.r * 0.96f
                            numStr.length == 3 -> b.r * 0.72f
                            else -> b.r * 0.58f
                        }
                        val fm = numPaint.fontMetrics
                        canvas.drawText(numStr, b.x, b.y - (fm.ascent + fm.descent) / 2f, numPaint)
                    }
                    // Direct vivid glossy droplet for COLOR:#HEX
                    spec.startsWith("COLOR:") -> {
                        val base = try { Color.parseColor(spec.removePrefix("COLOR:")) } catch (_: Exception) { b.rimColor }
                        fillPaint.color = base
                        canvas.drawCircle(b.x, b.y, innerR * 0.84f, fillPaint)
                    }
                    // All other items (2.5D WebP, SHAPE, CALENDAR, PLANET, DIRECTION, WEATHER, etc.)
                    else -> {
                        val bmp = getBubbleVisualBitmap(b.item, (b.r * 2f).toInt())
                        if (bmp != null) {
                            bubbleClipPath.reset()
                            bubbleClipPath.addCircle(b.x, b.y, innerR, Path.Direction.CW)
                            canvas.save(); canvas.clipPath(bubbleClipPath)
                            dstRect.set(b.x - innerR, b.y - innerR, b.x + innerR, b.y + innerR)
                            canvas.drawBitmap(bmp, null, dstRect, null)
                            canvas.restore()
                        }
                    }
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
