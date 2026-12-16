package com.linguaflow.app.ui.kids

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.theme.GlassTouchHelper

/**
 * Proposal #1: "Tắm Tiếng Anh" Passive Audio Immersion & Sleep Timer (10 / 20 / 30 min).
 * Cycle per item: Normal English -> Slow Turtle 0.58x -> Vietnamese Meaning -> Example Sentence.
 */
class AudioBathActivity : AppCompatActivity() {

    private data class AudioTrackItem(val en: String, val vi: String, val exampleEn: String, val badge: String)

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private val mainHandler = Handler(Looper.getMainLooper())

    private var sourceMode = 0 // 0 = World Vocab, 1 = 25 Mini Stories
    private var selectedWorldIdx = 0
    private var playlist = listOf<AudioTrackItem>()
    private var trackIdx = 0
    private var subStep = 0 // 0=EN normal, 1=EN slow, 2=VI, 3=Example
    private var playing = false
    private var sleepMinutes = 10
    private var sleepTimer: CountDownTimer? = null
    private var sleepLeftTxt = "Hẹn giờ tắt: 10 phút"
    private var tvNowPlaying: TextView? = null
    private var tvStepHint: TextView? = null
    private var tvSleepStatus: TextView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    private val stepRunner = object : Runnable {
        override fun run() {
            if (!playing || playlist.isEmpty() || isFinishing || isDestroyed) return
            val item = playlist[trackIdx % playlist.size]
            val scheduleNext: (Long) -> Unit = { pauseMs ->
                if (playing && !isFinishing && !isDestroyed) {
                    mainHandler.removeCallbacks(this)
                    mainHandler.postDelayed(this, pauseMs)
                }
            }
            when (subStep) {
                0 -> {
                    tvNowPlaying?.text = "${item.badge}  ${item.en}"
                    tvStepHint?.text = "🔊 Đọc chuẩn tiếng Anh..."
                    subStep = 1
                    speech.speakEnglish(item.en) { scheduleNext(650L) }
                }
                1 -> {
                    tvStepHint?.text = "🐢 Rùa chậm 0.58x (tách rõ âm cuối)..."
                    subStep = 2
                    speech.speakSlowTurtle(item.en) { scheduleNext(650L) }
                }
                2 -> {
                    tvStepHint?.text = "🇻🇳 Nghĩa: ${item.vi}"
                    subStep = 3
                    val ok = speech.speakKidPromptVi(item.vi) { scheduleNext(750L) }
                    if (!ok) scheduleNext(900L)
                }
                else -> {
                    tvStepHint?.text = "💬 Câu mẫu: ${item.exampleEn}"
                    subStep = 0
                    trackIdx = (trackIdx + 1) % playlist.size
                    ProfileManager.recordSkillProgress(listen = 1)
                    if (item.exampleEn.isNotBlank()) {
                        speech.speakEnglish(item.exampleEn) { scheduleNext(1000L) }
                    } else {
                        scheduleNext(800L)
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this); ExerciseBankRepository.init(this); ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root); container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { stopPlayback(); finish() }
        rebuildPlaylist()
        render()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopPlayback()
        speech.release()
    }

    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun rebuildPlaylist() {
        val worlds = LessonsDatabase.getAllWorlds(this)
        playlist = if (sourceMode == 1) {
            ExerciseBankRepository.getAllStories().flatMap { st ->
                st.lines.map { ln -> AudioTrackItem(ln.en, ln.vi, "", "📖 ${st.title}") }
            }
        } else {
            val w = worlds.getOrNull(selectedWorldIdx)
            if (w != null) {
                LessonsDatabase.getWorldVocabSample(this, w.id, 30).map { v ->
                    AudioTrackItem(v.en, v.vi, "This is ${v.en}.", "${w.emoji} ${w.titleVi}")
                }
            } else {
                CurriculumRepository.getAllLessons().take(6).flatMap { l ->
                    l.vocab.map { v -> AudioTrackItem(v.en, v.vi, l.practiceSentence, "${l.emoji} ${l.title}") }
                }
            }
        }
        trackIdx = 0; subStep = 0
    }

    private fun startPlayback() {
        if (playlist.isEmpty()) return
        playing = true
        mainHandler.removeCallbacks(stepRunner)
        mainHandler.post(stepRunner)
        startSleepTimer()
        postRender()
    }

    private fun stopPlayback() {
        playing = false
        mainHandler.removeCallbacks(stepRunner)
        sleepTimer?.cancel()
        speech.stopSpeaking()
    }

    private fun startSleepTimer() {
        sleepTimer?.cancel()
        sleepTimer = object : CountDownTimer(sleepMinutes * 60_000L, 1000L) {
            override fun onTick(ms: Long) {
                val m = ms / 60_000L; val s = (ms % 60_000L) / 1000L
                sleepLeftTxt = "🌙 Tự tắt sau: %02d:%02d".format(m, s)
                tvSleepStatus?.text = sleepLeftTxt
            }
            override fun onFinish() {
                stopPlayback()
                sleepLeftTxt = "😴 Đã tự tắt theo hẹn giờ ngủ ngon!"
                postRender()
            }
        }.start()
    }

    private fun render() {
        val basePalette = GlassThemeEngine.buildPalette(this)
        val palette = basePalette.copy(
            isDark = true,
            cardTop = Color.parseColor("#1D2C56"),
            cardBottom = Color.parseColor("#141F40"),
            textPrimary = Color.WHITE,
            textSecondary = Color.parseColor("#CBD5E1")
        )
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = false; isAppearanceLightNavigationBars = false }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.visibility = android.view.View.GONE
        rootLayout.setBackgroundColor(Color.parseColor("#0B132B"))
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { text = "🎧 Tắm Tiếng Anh · Nghe thụ động"; setTextColor(Color.WHITE) }

        container.removeAllViews()
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette.copy(isDark = true, cardTop = Color.argb(150, 30, 46, 92), cardBottom = Color.argb(130, 18, 28, 62)), density, 22f)
            setPadding(dp(18), dp(18), dp(18), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        card.addView(TextView(this).apply { text = "🌙 Giao diện tối dịu mắt — nghe lúc ăn sáng, đi xe hoặc trước khi ngủ"; textSize = 13f; setTextColor(Color.parseColor("#CBD5E1")); gravity = Gravity.CENTER })

        // Source mode toggle
        val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) } }
        listOf(0 to "🌍 Từ vựng 20 Thế giới", 1 to "📖 25 Truyện tranh").forEach { (m, label) ->
            val sel = sourceMode == m
            modeRow.addView(TextView(this).apply {
                text = label; textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(Color.WHITE); background = if (sel) GlassThemeEngine.accentButton(palette, density, 14f) else GlassThemeEngine.glassCard(palette, density, 14f)
                setPadding(dp(8), dp(10), dp(8), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (m == 0) marginEnd = dp(8) }
                setOnClickListener { stopPlayback(); sourceMode = m; rebuildPlaylist(); postRender() }
            })
        }
        card.addView(modeRow)

        if (sourceMode == 0) {
            val worlds = LessonsDatabase.getAllWorlds(this)
            val w = worlds.getOrNull(selectedWorldIdx)
            val wRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } }
            wRow.addView(TextView(this).apply { text = "⬅"; textSize = 20f; setTextColor(Color.WHITE); setPadding(dp(12), dp(8), dp(12), dp(8)); setOnClickListener { if (worlds.isNotEmpty()) { stopPlayback(); selectedWorldIdx = (selectedWorldIdx - 1 + worlds.size) % worlds.size; rebuildPlaylist(); postRender() } } })
            wRow.addView(TextView(this).apply { text = if (w != null) "${w.emoji} Thế giới ${w.worldNo}: ${w.titleVi}" else "Kho từ vựng"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) })
            wRow.addView(TextView(this).apply { text = "➡"; textSize = 20f; setTextColor(Color.WHITE); setPadding(dp(12), dp(8), dp(12), dp(8)); setOnClickListener { if (worlds.isNotEmpty()) { stopPlayback(); selectedWorldIdx = (selectedWorldIdx + 1) % worlds.size; rebuildPlaylist(); postRender() } } })
            card.addView(wRow)
        }

        // Now playing readout
        val curItem = playlist.getOrNull(trackIdx % playlist.size.coerceAtLeast(1))
        tvNowPlaying = TextView(this).apply {
            text = if (curItem != null) "${curItem.badge}\n${curItem.en}" else "Sẵn sàng phát"
            textSize = 24f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#7DD3FC")); gravity = Gravity.CENTER; setPadding(0, dp(22), 0, dp(6))
        }
        tvStepHint = TextView(this).apply {
            text = if (playing) "Đang phát liên hoàn (Anh → Chậm 0.6x → Việt → Ví dụ)..." else "Bấm Phát để bắt đầu Tắm Tiếng Anh (${playlist.size} mục)"
            textSize = 14.5f; setTextColor(Color.parseColor("#E2E8F0")); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(16))
        }
        card.addView(tvNowPlaying); card.addView(tvStepHint)

        // Play / Pause main button
        card.addView(TextView(this).apply {
            text = if (playing) "⏸ Tạm dừng nghe" else "▶ Bắt đầu Tắm Tiếng Anh"
            textSize = 16.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = if (playing) GlassThemeEngine.warmButton(density, 18f) else GlassThemeEngine.greenButton(density, 18f)
            setPadding(dp(18), dp(16), dp(18), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); if (playing) { stopPlayback(); postRender() } else startPlayback() }
        })

        // Sleep timer selector (10 / 20 / 30 min)
        tvSleepStatus = TextView(this).apply { text = sleepLeftTxt; textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE047")); gravity = Gravity.CENTER; setPadding(0, dp(16), 0, dp(8)) }
        card.addView(tvSleepStatus)

        val tRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        listOf(10, 20, 30).forEachIndexed { idx, mins ->
            val sel = sleepMinutes == mins
            tRow.addView(TextView(this).apply {
                text = "🌙 $mins phút"; textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = if (sel) GlassThemeEngine.accentButton(palette, density, 14f) else GlassThemeEngine.glassCard(palette, density, 14f)
                setPadding(dp(8), dp(10), dp(8), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 2) marginEnd = dp(6) }
                setOnClickListener {
                    sleepMinutes = mins; sleepLeftTxt = "Hẹn giờ tắt: $mins phút"
                    if (playing) startSleepTimer()
                    Toast.makeText(this@AudioBathActivity, "Đã đặt hẹn giờ tự tắt sau $mins phút", Toast.LENGTH_SHORT).show()
                    postRender()
                }
            })
        }
        card.addView(tRow)
        container.addView(card)
    }
}
