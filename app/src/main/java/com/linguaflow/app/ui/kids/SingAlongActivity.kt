package com.linguaflow.app.ui.kids

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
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
 * LinguaFlow Kids v8.0 — Interactive Sing-Along Rhymes Stage ("Sân khấu Hát & Vè Tiếng Anh"):
 * - 10 beloved kids' English songs & chants with word-by-word karaoke highlight!
 * - Tappable 2.5D song characters on stage + Robot Lingua singing with STAR_EYES mood.
 */
class SingAlongActivity : AppCompatActivity() {

    private data class RhymeSong(
        val id: String,
        val shortTitle: String,
        val titleEn: String,
        val titleVi: String,
        val artKeys: List<String>,
        val lines: List<Pair<String, String>>
    )

    private val songs = listOf(
        RhymeSong(
            "twinkle", "Twinkle Star", "Twinkle, Twinkle, Little Star", "Ngôi sao nhỏ lấp lánh",
            listOf("star", "moon", "sky"),
            listOf(
                "Twinkle, twinkle, little star," to "Lấp lánh, lấp lánh ngôi sao nhỏ,",
                "How I wonder what you are!" to "Tớ tự hỏi bạn là ai thế nhỉ!",
                "Up above the world so high," to "Trên cao tít tận bầu trời xanh,",
                "Like a diamond in the sky!" to "Như viên kim cương tỏa sáng lung linh!"
            )
        ),
        RhymeSong(
            "abc", "ABC Song", "The Alphabet Song A–Z", "Bài ca Bảng chữ cái",
            listOf("apple", "book", "crayon"),
            listOf(
                "A, B, C, D, E, F, G," to "A, B, C, D, E, F, G,",
                "H, I, J, K, L, M, N, O, P," to "H, I, J, K, L, M, N, O, P,",
                "Q, R, S, T, U and V," to "Q, R, S, T, U và V,",
                "W, X, Y and Z! Now I know my ABCs!" to "W, X, Y và Z! Giờ bé thuộc ABC rồi!"
            )
        ),
        RhymeSong(
            "head_shoulders", "Head & Shoulders", "Head, Shoulders, Knees and Toes", "Đầu, Vai, Đầu gối & Ngón chân",
            listOf("head", "shoulder", "knee"),
            listOf(
                "Head, shoulders, knees and toes, knees and toes!" to "Đầu, vai, đầu gối và ngón chân!",
                "Head, shoulders, knees and toes, knees and toes!" to "Đầu, vai, đầu gối và ngón chân!",
                "And eyes, and ears, and mouth, and nose!" to "Và mắt, và tai, và miệng, và mũi!",
                "Head, shoulders, knees and toes!" to "Đầu, vai, đầu gối và ngón chân!"
            )
        ),
        RhymeSong(
            "macdonald", "Old MacDonald", "Old MacDonald Had a Farm", "Nông trại vui của bác MacDonald",
            listOf("cow", "duck", "pig"),
            listOf(
                "Old MacDonald had a farm, E-I-E-I-O!" to "Bác MacDonald có một nông trại vui!",
                "And on his farm he had a cow, E-I-E-I-O!" to "Trên nông trại có một chú bò sữa,",
                "With a moo-moo here and a moo-moo there!" to "Kêu ò ó bên này, ùm bò bên kia!",
                "Old MacDonald had a farm, E-I-E-I-O!" to "Nông trại của bác thật rộn ràng!"
            )
        ),
        RhymeSong(
            "rain", "Rain Go Away", "Rain, Rain, Go Away", "Mưa ơi mưa tạnh đi nhé",
            listOf("rain", "sun", "playground"),
            listOf(
                "Rain, rain, go away," to "Mưa ơi, mưa ơi hãy tạnh đi,",
                "Come again another day!" to "Hôm khác mưa hãy quay lại nhé!",
                "Little children want to play," to "Các bạn nhỏ đang muốn ra sân chơi,",
                "Rain, rain, go away!" to "Mưa ơi mau tạnh cho nắng lên!"
            )
        ),
        RhymeSong(
            "ducks", "Five Little Ducks", "Five Little Ducks", "Năm chú vịt con",
            listOf("duck", "lake", "sun"),
            listOf(
                "Five little ducks went out one day," to "Năm chú vịt con đi dạo một ngày,",
                "Over the hill and far away!" to "Vượt qua ngọn đồi ra tận đằng xa!",
                "Mother duck said: Quack, quack, quack, quack!" to "Vịt mẹ gọi to: Cạp, cạp, cạp, cạp!",
                "And all five little ducks came swimming back!" to "Thế là cả năm chú vịt bơi về!"
            )
        ),
        RhymeSong(
            "happy", "If You're Happy", "If You're Happy and You Know It", "Nếu bạn vui hãy vỗ tay",
            listOf("happy", "clap", "jump"),
            listOf(
                "If you're happy and you know it, clap your hands!" to "Nếu bạn thấy vui hãy vỗ đôi bàn tay!",
                "If you're happy and you know it, clap your hands!" to "Nếu bạn thấy vui hãy vỗ đôi bàn tay!",
                "If you're happy and you know it, smile so bright!" to "Nếu bạn thấy vui hãy cười thật tươi!",
                "If you're happy and you know it, jump up high!" to "Nếu bạn thấy vui hãy nhảy thật cao!"
            )
        ),
        RhymeSong(
            "bus", "Wheels on the Bus", "The Wheels on the Bus", "Bánh xe buýt quay tròn",
            listOf("bus", "horn", "driver"),
            listOf(
                "The wheels on the bus go round and round," to "Bánh xe buýt quay tròn quay tròn,",
                "Round and round, round and round!" to "Quay tròn đều trên phố xinh!",
                "The horn on the bus goes beep, beep, beep," to "Còi xe buýt kêu bíp, bíp, bíp,",
                "All through the sunny town!" to "Khắp cả thành phố nắng vàng!"
            )
        ),
        RhymeSong(
            "sheep", "Black Sheep", "Baa, Baa, Black Sheep", "Chú cừu đen dễ thương",
            listOf("sheep", "bag", "boy"),
            listOf(
                "Baa, baa, black sheep, have you any wool?" to "Be be cừu đen ơi, bạn có len không?",
                "Yes sir, yes sir, three bags full!" to "Dạ có ạ, ba túi đầy ắp luôn!",
                "One for the master, one for the dame," to "Một túi cho ông chủ, một túi cho bà,",
                "And one for the little boy down the lane!" to "Và một túi cho cậu bé cuối đường!"
            )
        ),
        RhymeSong(
            "boat", "Row Your Boat", "Row, Row, Row Your Boat", "Chèo thuyền nhẹ trên sông",
            listOf("boat", "lake", "dream"),
            listOf(
                "Row, row, row your boat," to "Chèo, chèo, chèo chiếc thuyền xinh,",
                "Gently down the stream!" to "Nhẹ nhàng xuôi theo dòng suối mát!",
                "Merrily, merrily, merrily, merrily," to "Vui vẻ, hân hoan, rộn tiếng cười,",
                "Life is but a dream!" to "Cuộc sống đẹp như một giấc mơ!"
            )
        )
    )

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private val handler = Handler(Looper.getMainLooper())

    private var songIdx = 0
    private var playing = false
    private var slowMode = false
    private var lineIdx = 0
    private var wordIdx = 0
    private var tvLyricEn: TextView? = null
    private var tvLyricVi: TextView? = null
    private var mascotView: RobotMascotView? = null
    private var confettiView: ConfettiOverlayView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    private val wordTicker = object : Runnable {
        override fun run() {
            if (!playing || isFinishing || isDestroyed) return
            val song = songs[songIdx % songs.size]
            val line = song.lines.getOrNull(lineIdx) ?: return
            val words = line.first.split(" ")
            if (wordIdx < words.size - 1) {
                wordIdx++
                updateKaraokeText(line.first, line.second, wordIdx)
                val stepMs = if (slowMode) 560L else 360L
                handler.postDelayed(this, stepMs)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply {
            GlassTouchHelper.attachSpring(this)
        }.setOnClickListener {
            stopSinging()
            finish()
        }

        render()
    }

    override fun onPause() {
        super.onPause()
        stopSinging()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopSinging()
        speech.release()
    }

    private fun stopSinging() {
        playing = false
        handler.removeCallbacksAndMessages(null)
        speech.stopSpeaking()
        mascotView?.setMood(RobotMascotView.Mood.HAPPY)
    }

    private fun postRender() {
        container.post { if (!isFinishing && !isDestroyed) render() }
    }

    private fun startSinging(slow: Boolean) {
        stopSinging()
        slowMode = slow
        playing = true
        lineIdx = 0
        wordIdx = 0
        GlassSoundSynth.play(GlassSoundSynth.Kind.BADGE)
        mascotView?.setMood(RobotMascotView.Mood.STAR_EYES)
        singCurrentLine()
        render()
    }

    private fun singCurrentLine() {
        if (!playing || isFinishing || isDestroyed) return
        val song = songs[songIdx % songs.size]
        if (lineIdx >= song.lines.size) {
            playing = false
            handler.removeCallbacks(wordTicker)
            val p = ProfileManager.getActiveProfile()
            p.starsBank += 3
            p.petXp += 15
            ProfileManager.markDailyQuestStep(1)
            ProfileManager.recordSkillProgress(listen = 3, speak = 2)
            ProfileManager.addXp(15)
            ProfileManager.save()
            GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
            confettiView?.burst()
            mascotView?.bounceCheer()
            Toast.makeText(this, "🎶 Bé hát hay quá! (+3 ⭐)", Toast.LENGTH_SHORT).show()
            postRender()
            return
        }

        val (enLine, viLine) = song.lines[lineIdx]
        wordIdx = 0
        updateKaraokeText(enLine, viLine, 0)
        handler.removeCallbacks(wordTicker)
        handler.postDelayed(wordTicker, if (slowMode) 560L else 360L)

        val rate = if (slowMode) 0.65f else 0.90f
        speech.speakEnglish(enLine, rateOverride = rate) {
            if (playing && !isFinishing && !isDestroyed) {
                handler.removeCallbacks(wordTicker)
                lineIdx++
                handler.postDelayed({ singCurrentLine() }, 320L)
            }
        }
    }

    private fun updateKaraokeText(enLine: String, viLine: String, activeWordIndex: Int) {
        val tvEn = tvLyricEn ?: return
        val words = enLine.split(" ")
        val span = SpannableString(enLine)
        var cursor = 0
        words.forEachIndexed { idx, w ->
            val start = cursor
            val end = (start + w.length).coerceAtMost(enLine.length)
            if (idx == activeWordIndex && playing) {
                span.setSpan(BackgroundColorSpan(Color.parseColor("#FDE047")), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                span.setSpan(ForegroundColorSpan(Color.parseColor("#1E293B")), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            cursor = end + 1
        }
        tvEn.text = span
        tvLyricVi?.text = viLine
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        val song = songs[songIdx % songs.size]

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        rootLayout.background = GlassThemeEngine.auroraBackground(palette)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { text = "Hát & Vè Tiếng Anh"; setTextColor(palette.textPrimary) }

        container.removeAllViews()

        // 1. Scrollable Song Selector Pills
        val hScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        val pillRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        songs.forEachIndexed { idx, s ->
            val sel = idx == songIdx
            pillRow.addView(TextView(this).apply {
                text = s.shortTitle
                textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density)
                setPadding(dp(14), dp(8), dp(14), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    stopSinging()
                    GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                    songIdx = idx
                    lineIdx = 0
                    wordIdx = 0
                    postRender()
                }
            })
        }
        hScroll.addView(pillRow)
        container.addView(hScroll)

        // 2. Musical Stage Card with Robot Singer + 3 Tappable 2.5D Song Characters + Karaoke Lyrics!
        val wrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        val cf = ConfettiOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(360))
        }
        confettiView = cf

        val stageCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.candyCard(4, palette, density, 26f)
            setPadding(dp(16), dp(14), dp(16), dp(18))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        }

        val candy = GlassThemeEngine.candyPalette(4, palette.isDark)
        stageCard.addView(TextView(this).apply {
            text = song.titleEn
            textSize = 18.5f; setTypeface(null, Typeface.BOLD); setTextColor(candy.titleInk); gravity = Gravity.CENTER
        })
        stageCard.addView(TextView(this).apply {
            text = song.titleVi
            textSize = 13.5f; setTextColor(candy.subInk); gravity = Gravity.CENTER; setPadding(0, dp(2), 0, dp(10))
        })

        // Singing Robot + 3 Tappable 2.5D Character Cards
        val castRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        val bot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(84), dp(92)).apply { marginEnd = dp(8) }
            setAccessory(p.equippedAccessory)
            setMood(if (playing) RobotMascotView.Mood.STAR_EYES else RobotMascotView.Mood.HAPPY)
        }
        bot.setOnClickListener { bot.bounceCheer(); GlassSoundSynth.play(GlassSoundSynth.Kind.BADGE) }
        mascotView = bot
        castRow.addView(bot)

        song.artKeys.forEachIndexed { idx, ak ->
            val card = SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)).apply { if (idx < 2) marginEnd = dp(8) }
                bindSpec("ART:$ak", "🎵", palette.isDark)
            }
            card.setOnClickListener {
                val sx = ObjectAnimator.ofFloat(card, "scaleX", 1f, 1.12f, 1f).setDuration(220L)
                val sy = ObjectAnimator.ofFloat(card, "scaleY", 1f, 1.12f, 1f).setDuration(220L)
                AnimatorSet().apply { playTogether(sx, sy); start() }
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                speech.speakEnglish(ak.replace("_", " "))
            }
            castRow.addView(card)
        }
        stageCard.addView(castRow)

        // Bouncing Karaoke Lyric Box
        val lyricBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(14), dp(14), dp(14), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val curPair = song.lines.getOrElse(lineIdx) { song.lines.first() }
        val tvEn = TextView(this).apply {
            textSize = 20f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(palette.textPrimary)
        }
        val tvVi = TextView(this).apply {
            textSize = 14f; gravity = Gravity.CENTER; setTextColor(palette.textSecondary)
            setPadding(0, dp(6), 0, 0)
        }
        tvLyricEn = tvEn
        tvLyricVi = tvVi
        updateKaraokeText(curPair.first, curPair.second, wordIdx)
        lyricBox.addView(tvEn)
        lyricBox.addView(tvVi)
        stageCard.addView(lyricBox)

        wrap.addView(stageCard)
        wrap.addView(cf)
        container.addView(wrap)

        // 3. Giant Green Sing CTA + Slow Turtle Sing Pill
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        btnRow.addView(TextView(this).apply {
            text = if (playing && !slowMode) "Dừng hát ⏸" else "Hát cùng Lingua ▶"
            textSize = 17f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = if (playing && !slowMode) GlassThemeEngine.warmButton(density, 20f) else GlassThemeEngine.greenButton(density, 20f)
            setPadding(dp(14), dp(14), dp(14), dp(16))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f).apply { marginEnd = dp(8) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                if (playing && !slowMode) { stopSinging(); postRender() } else startSinging(slow = false)
            }
        })
        btnRow.addView(TextView(this).apply {
            text = "Hát chậm 🐢"
            textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.accentButton(palette, density, 20f)
            setPadding(dp(10), dp(14), dp(10), dp(16))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { startSinging(slow = true) }
        })
        container.addView(btnRow)
    }
}
