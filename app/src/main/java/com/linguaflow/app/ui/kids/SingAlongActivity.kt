package com.linguaflow.app.ui.kids

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.KidsSingEngine
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.*

/**
 * LinguaFlow Kids v8.1 — Musical Concert Sing-Along Stage ("Sân khấu Hát & Vè Tiếng Anh"):
 * - Sings with real Music-Box / Xylophone + Bass melody accompaniment & pitch-modulated singing phrases!
 * - TheaterStageView backdrop (crimson curtains, golden spotlights, wooden stage, 3 bouncing podiums).
 * - Live 24-bar Rainbow Soundwave Visualizer + exact onRangeStart karaoke highlight + Star Progress Bar!
 */
class SingAlongActivity : AppCompatActivity() {

    private data class LyricBar(
        val fullLineEn: String,
        val fullLineVi: String,
        val phrases: List<Triple<String, Float, IntArray>> // (phraseText, ttsPitch, melodyMidiNotes)
    )

    private data class RhymeSong(
        val id: String,
        val shortTitle: String,
        val titleEn: String,
        val titleVi: String,
        val artKeys: List<String>,
        val bars: List<LyricBar>
    )

    private val songs = listOf(
        RhymeSong(
            "twinkle", "Twinkle Star", "Twinkle, Twinkle, Little Star", "Ngôi sao nhỏ lấp lánh",
            listOf("star", "moon", "sky"),
            listOf(
                LyricBar(
                    "Twinkle, twinkle, little star,", "Lấp lánh, lấp lánh ngôi sao nhỏ,",
                    listOf(
                        Triple("Twinkle, twinkle,", 1.04f, intArrayOf(60, 60, 67, 67)),
                        Triple("little star,", 1.24f, intArrayOf(69, 69, 67))
                    )
                ),
                LyricBar(
                    "How I wonder what you are!", "Tớ tự hỏi bạn là ai thế nhỉ!",
                    listOf(
                        Triple("How I wonder", 1.16f, intArrayOf(65, 65, 64, 64)),
                        Triple("what you are!", 1.00f, intArrayOf(62, 62, 60))
                    )
                ),
                LyricBar(
                    "Up above the world so high,", "Trên cao tít tận bầu trời xanh,",
                    listOf(
                        Triple("Up above", 1.20f, intArrayOf(67, 67, 65, 65)),
                        Triple("the world so high,", 1.10f, intArrayOf(64, 64, 62))
                    )
                ),
                LyricBar(
                    "Like a diamond in the sky!", "Như viên kim cương tỏa sáng lung linh!",
                    listOf(
                        Triple("Like a diamond", 1.20f, intArrayOf(67, 67, 65, 65)),
                        Triple("in the sky!", 1.04f, intArrayOf(64, 64, 62, 60))
                    )
                )
            )
        ),
        RhymeSong(
            "head_shoulders", "Head & Shoulders", "Head, Shoulders, Knees and Toes", "Đầu, Vai, Đầu gối & Ngón chân",
            listOf("head", "shoulder", "knee"),
            listOf(
                LyricBar(
                    "Head, shoulders, knees and toes!", "Đầu, vai, đầu gối và ngón chân!",
                    listOf(
                        Triple("Head, shoulders,", 1.22f, intArrayOf(67, 64, 60)),
                        Triple("knees and toes!", 1.10f, intArrayOf(62, 64, 65, 64, 62))
                    )
                ),
                LyricBar(
                    "Knees and toes! Knees and toes!", "Đầu gối và ngón chân!",
                    listOf(
                        Triple("Knees and toes!", 1.18f, intArrayOf(64, 65, 64, 62)),
                        Triple("Knees and toes!", 1.26f, intArrayOf(65, 67, 69, 67))
                    )
                ),
                LyricBar(
                    "And eyes, and ears, and mouth, and nose!", "Và mắt, và tai, và miệng, và mũi!",
                    listOf(
                        Triple("And eyes, and ears,", 1.24f, intArrayOf(67, 69, 67, 64)),
                        Triple("and mouth, and nose!", 1.14f, intArrayOf(65, 67, 64, 60))
                    )
                ),
                LyricBar(
                    "Head, shoulders, knees and toes!", "Đầu, vai, đầu gối và ngón chân!",
                    listOf(
                        Triple("Head, shoulders,", 1.22f, intArrayOf(67, 64, 60)),
                        Triple("knees and toes!", 1.06f, intArrayOf(62, 64, 62, 60))
                    )
                )
            )
        ),
        RhymeSong(
            "abc", "ABC Song", "The Alphabet Song A–Z", "Bài ca Bảng chữ cái",
            listOf("apple", "book", "crayon"),
            listOf(
                LyricBar(
                    "A, B, C, D, E, F, G,", "A, B, C, D, E, F, G,",
                    listOf(
                        Triple("A, B, C, D,", 1.06f, intArrayOf(60, 60, 67, 67)),
                        Triple("E, F, G,", 1.24f, intArrayOf(69, 69, 67))
                    )
                ),
                LyricBar(
                    "H, I, J, K, L, M, N, O, P,", "H, I, J, K, L, M, N, O, P,",
                    listOf(
                        Triple("H, I, J, K,", 1.16f, intArrayOf(65, 65, 64, 64)),
                        Triple("L, M, N, O, P,", 1.04f, intArrayOf(62, 62, 62, 62, 60))
                    )
                ),
                LyricBar(
                    "Q, R, S, T, U and V,", "Q, R, S, T, U và V,",
                    listOf(
                        Triple("Q, R, S,", 1.20f, intArrayOf(67, 67, 65)),
                        Triple("T, U and V,", 1.12f, intArrayOf(64, 64, 62))
                    )
                ),
                LyricBar(
                    "W, X, Y and Z! Now I know my ABCs!", "W, X, Y và Z! Giờ bé thuộc ABC rồi!",
                    listOf(
                        Triple("W, X, Y and Z!", 1.22f, intArrayOf(67, 65, 64, 62)),
                        Triple("Now I know my ABCs!", 1.10f, intArrayOf(64, 65, 67, 64, 60))
                    )
                )
            )
        ),
        RhymeSong(
            "macdonald", "Old MacDonald", "Old MacDonald Had a Farm", "Nông trại vui của bác MacDonald",
            listOf("cow", "duck", "pig"),
            listOf(
                LyricBar(
                    "Old MacDonald had a farm, E-I-E-I-O!", "Bác MacDonald có một nông trại vui!",
                    listOf(
                        Triple("Old MacDonald had a farm,", 1.12f, intArrayOf(67, 67, 67, 62, 64, 64, 62)),
                        Triple("E-I-E-I-O!", 1.28f, intArrayOf(71, 71, 69, 69, 67))
                    )
                ),
                LyricBar(
                    "And on his farm he had a cow, E-I-E-I-O!", "Trên nông trại có một chú bò sữa,",
                    listOf(
                        Triple("And on his farm he had a cow,", 1.14f, intArrayOf(62, 67, 67, 67, 62, 64, 64, 62)),
                        Triple("E-I-E-I-O!", 1.28f, intArrayOf(71, 71, 69, 69, 67))
                    )
                ),
                LyricBar(
                    "With a moo-moo here and a moo-moo there!", "Kêu ò ó bên này, ùm bò bên kia!",
                    listOf(
                        Triple("With a moo-moo here", 1.18f, intArrayOf(62, 62, 67, 67, 67)),
                        Triple("and a moo-moo there!", 1.12f, intArrayOf(62, 62, 67, 67, 67))
                    )
                ),
                LyricBar(
                    "Old MacDonald had a farm, E-I-E-I-O!", "Nông trại của bác thật rộn ràng!",
                    listOf(
                        Triple("Old MacDonald had a farm,", 1.12f, intArrayOf(67, 67, 67, 62, 64, 64, 62)),
                        Triple("E-I-E-I-O!", 1.28f, intArrayOf(71, 71, 69, 69, 67))
                    )
                )
            )
        ),
        RhymeSong(
            "rain", "Rain Go Away", "Rain, Rain, Go Away", "Mưa ơi mưa tạnh đi nhé",
            listOf("rain", "sun", "playground"),
            listOf(
                LyricBar(
                    "Rain, rain, go away,", "Mưa ơi, mưa ơi hãy tạnh đi,",
                    listOf(
                        Triple("Rain, rain,", 1.22f, intArrayOf(67, 64)),
                        Triple("go away,", 1.14f, intArrayOf(67, 67, 64))
                    )
                ),
                LyricBar(
                    "Come again another day!", "Hôm khác mưa hãy quay lại nhé!",
                    listOf(
                        Triple("Come again", 1.20f, intArrayOf(67, 67, 64)),
                        Triple("another day!", 1.10f, intArrayOf(69, 67, 67, 64))
                    )
                ),
                LyricBar(
                    "Little children want to play,", "Các bạn nhỏ đang muốn ra sân chơi,",
                    listOf(
                        Triple("Little children", 1.24f, intArrayOf(67, 67, 64, 64)),
                        Triple("want to play,", 1.16f, intArrayOf(69, 67, 64))
                    )
                ),
                LyricBar(
                    "Rain, rain, go away!", "Mưa ơi mau tạnh cho nắng lên!",
                    listOf(
                        Triple("Rain, rain,", 1.22f, intArrayOf(67, 64)),
                        Triple("go away!", 1.06f, intArrayOf(67, 64, 60))
                    )
                )
            )
        ),
        RhymeSong(
            "ducks", "Five Little Ducks", "Five Little Ducks", "Năm chú vịt con",
            listOf("duck", "lake", "sun"),
            listOf(
                LyricBar(
                    "Five little ducks went out one day,", "Năm chú vịt con đi dạo một ngày,",
                    listOf(
                        Triple("Five little ducks", 1.14f, intArrayOf(60, 64, 67, 67)),
                        Triple("went out one day,", 1.22f, intArrayOf(69, 69, 67))
                    )
                ),
                LyricBar(
                    "Over the hill and far away!", "Vượt qua ngọn đồi ra tận đằng xa!",
                    listOf(
                        Triple("Over the hill", 1.18f, intArrayOf(65, 65, 64, 64)),
                        Triple("and far away!", 1.08f, intArrayOf(62, 62, 60))
                    )
                ),
                LyricBar(
                    "Mother duck said: Quack, quack, quack, quack!", "Vịt mẹ gọi to: Cạp, cạp, cạp, cạp!",
                    listOf(
                        Triple("Mother duck said:", 1.16f, intArrayOf(67, 67, 65, 64)),
                        Triple("Quack, quack, quack, quack!", 1.30f, intArrayOf(69, 69, 67, 67))
                    )
                ),
                LyricBar(
                    "And all five little ducks came swimming back!", "Thế là cả năm chú vịt bơi về!",
                    listOf(
                        Triple("And all five little ducks", 1.18f, intArrayOf(60, 64, 67, 69, 67)),
                        Triple("came swimming back!", 1.08f, intArrayOf(65, 64, 62, 60))
                    )
                )
            )
        ),
        RhymeSong(
            "happy", "If You're Happy", "If You're Happy and You Know It", "Nếu bạn vui hãy vỗ tay",
            listOf("happy", "clap", "jump"),
            listOf(
                LyricBar(
                    "If you're happy and you know it, clap your hands!", "Nếu bạn thấy vui hãy vỗ đôi bàn tay!",
                    listOf(
                        Triple("If you're happy and you know it,", 1.14f, intArrayOf(60, 60, 65, 65, 65, 65, 65)),
                        Triple("clap your hands!", 1.26f, intArrayOf(64, 65, 67))
                    )
                ),
                LyricBar(
                    "If you're happy and you know it, smile so bright!", "Nếu bạn thấy vui hãy cười thật tươi!",
                    listOf(
                        Triple("If you're happy and you know it,", 1.16f, intArrayOf(60, 60, 67, 67, 67, 67, 67)),
                        Triple("smile so bright!", 1.28f, intArrayOf(65, 67, 69))
                    )
                ),
                LyricBar(
                    "If you're happy and you know it, jump up high!", "Nếu bạn thấy vui hãy nhảy thật cao!",
                    listOf(
                        Triple("If you're happy and you know it,", 1.18f, intArrayOf(69, 69, 70, 70, 70, 70, 65)),
                        Triple("jump up high!", 1.24f, intArrayOf(69, 67, 65))
                    )
                )
            )
        ),
        RhymeSong(
            "bus", "Wheels on the Bus", "The Wheels on the Bus", "Bánh xe buýt quay tròn",
            listOf("bus", "driver", "town"),
            listOf(
                LyricBar(
                    "The wheels on the bus go round and round,", "Bánh xe buýt quay tròn quay tròn,",
                    listOf(
                        Triple("The wheels on the bus", 1.12f, intArrayOf(60, 65, 65, 65, 65)),
                        Triple("go round and round,", 1.24f, intArrayOf(69, 72, 69, 65))
                    )
                ),
                LyricBar(
                    "Round and round, round and round!", "Quay tròn đều trên phố xinh!",
                    listOf(
                        Triple("Round and round,", 1.20f, intArrayOf(67, 64, 60)),
                        Triple("round and round!", 1.28f, intArrayOf(72, 69, 65))
                    )
                ),
                LyricBar(
                    "The horn on the bus goes beep, beep, beep,", "Còi xe buýt kêu bíp, bíp, bíp,",
                    listOf(
                        Triple("The horn on the bus", 1.14f, intArrayOf(60, 65, 65, 65, 65)),
                        Triple("goes beep, beep, beep!", 1.30f, intArrayOf(69, 72, 69, 65))
                    )
                )
            )
        ),
        RhymeSong(
            "sheep", "Black Sheep", "Baa, Baa, Black Sheep", "Chú cừu đen dễ thương",
            listOf("sheep", "bag", "boy"),
            listOf(
                LyricBar(
                    "Baa, baa, black sheep, have you any wool?", "Be be cừu đen ơi, bạn có len không?",
                    listOf(
                        Triple("Baa, baa, black sheep,", 1.08f, intArrayOf(60, 60, 67, 67)),
                        Triple("have you any wool?", 1.24f, intArrayOf(69, 71, 72, 69, 67))
                    )
                ),
                LyricBar(
                    "Yes sir, yes sir, three bags full!", "Dạ có ạ, ba túi đầy ắp luôn!",
                    listOf(
                        Triple("Yes sir, yes sir,", 1.18f, intArrayOf(65, 65, 64, 64)),
                        Triple("three bags full!", 1.06f, intArrayOf(62, 62, 60))
                    )
                ),
                LyricBar(
                    "One for the master, one for the dame,", "Một túi cho ông chủ, một túi cho bà,",
                    listOf(
                        Triple("One for the master,", 1.20f, intArrayOf(67, 67, 65, 65)),
                        Triple("one for the dame,", 1.12f, intArrayOf(64, 64, 62))
                    )
                )
            )
        ),
        RhymeSong(
            "boat", "Row Your Boat", "Row, Row, Row Your Boat", "Chèo thuyền nhẹ trên sông",
            listOf("boat", "lake", "dream"),
            listOf(
                LyricBar(
                    "Row, row, row your boat,", "Chèo, chèo, chèo chiếc thuyền xinh,",
                    listOf(
                        Triple("Row, row,", 1.04f, intArrayOf(60, 60)),
                        Triple("row your boat,", 1.14f, intArrayOf(60, 62, 64))
                    )
                ),
                LyricBar(
                    "Gently down the stream!", "Nhẹ nhàng xuôi theo dòng suối mát!",
                    listOf(
                        Triple("Gently down", 1.18f, intArrayOf(64, 62, 64)),
                        Triple("the stream!", 1.26f, intArrayOf(65, 67))
                    )
                ),
                LyricBar(
                    "Merrily, merrily, merrily, merrily,", "Vui vẻ, hân hoan, rộn tiếng cười,",
                    listOf(
                        Triple("Merrily, merrily,", 1.32f, intArrayOf(72, 72, 72, 67, 67, 67)),
                        Triple("merrily, merrily,", 1.20f, intArrayOf(64, 64, 64, 60, 60, 60))
                    )
                ),
                LyricBar(
                    "Life is but a dream!", "Cuộc sống đẹp như một giấc mơ!",
                    listOf(
                        Triple("Life is but", 1.16f, intArrayOf(67, 65, 64)),
                        Triple("a dream!", 1.04f, intArrayOf(62, 60))
                    )
                )
            )
        )
    )

    private lateinit var singEngine: KidsSingEngine
    private lateinit var wordSpeech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout

    private var songIdx = 0
    private var playing = false
    private var slowMode = false
    private var progressPct = 0

    private var tvLyricEn: TextView? = null
    private var tvLyricVi: TextView? = null
    private var tvPctLabel: TextView? = null
    private var starProgressBar: ProgressBar? = null
    private var soundwaveView: SoundwaveVisualizerView? = null
    private var mascotView: RobotMascotView? = null
    private var confettiView: ConfettiOverlayView? = null
    private val podiumCards = mutableListOf<View>()

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        singEngine = KidsSingEngine(this)
        wordSpeech = NativeSpeechEngine(this)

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
        wordSpeech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        singEngine.release()
        wordSpeech.release()
    }

    private fun stopSinging() {
        playing = false
        singEngine.stop()
        soundwaveView?.setPlaying(false)
        mascotView?.setMood(RobotMascotView.Mood.HAPPY)
    }

    private fun postRender() {
        container.post { if (!isFinishing && !isDestroyed) render() }
    }

    private fun buildPhrasesForSong(song: RhymeSong): List<KidsSingEngine.SingPhrase> {
        val out = mutableListOf<KidsSingEngine.SingPhrase>()
        for (bar in song.bars) {
            var searchFrom = 0
            for ((pText, pitch, midi) in bar.phrases) {
                val foundIdx = bar.fullLineEn.indexOf(pText, startIndex = searchFrom)
                val offset = if (foundIdx >= 0) foundIdx else searchFrom
                searchFrom = offset + pText.length
                out.add(
                    KidsSingEngine.SingPhrase(
                        textEn = pText,
                        fullLineEn = bar.fullLineEn,
                        fullLineVi = bar.fullLineVi,
                        charOffsetInLine = offset,
                        pitchFactor = pitch,
                        melodyMidi = midi
                    )
                )
            }
        }
        return out
    }

    private fun startSinging(slow: Boolean) {
        stopSinging()
        wordSpeech.stopSpeaking()
        slowMode = slow
        playing = true
        progressPct = 4
        val song = songs[songIdx % songs.size]
        val songPhrases = buildPhrasesForSong(song)

        render()
        soundwaveView?.setPlaying(true)
        mascotView?.setMood(RobotMascotView.Mood.STAR_EYES)

        singEngine.startSong(
            songPhrases = songPhrases,
            slow = slow,
            onRange = { lineEn, lineVi, hlStart, hlEnd, pct ->
                if (!isFinishing && !isDestroyed) {
                    progressPct = pct
                    applyHighlightSpan(lineEn, lineVi, hlStart, hlEnd)
                    starProgressBar?.progress = pct
                    tvPctLabel?.text = "$pct%"
                }
            },
            onBeat = { beat ->
                if (!isFinishing && !isDestroyed && podiumCards.isNotEmpty()) {
                    val targetCard = podiumCards[beat % podiumCards.size]
                    val sx = ObjectAnimator.ofFloat(targetCard, "scaleX", 1f, 1.09f, 1f).setDuration(220L)
                    val sy = ObjectAnimator.ofFloat(targetCard, "scaleY", 1f, 1.09f, 1f).setDuration(220L)
                    AnimatorSet().apply { playTogether(sx, sy); start() }
                }
            },
            onComplete = {
                if (!isFinishing && !isDestroyed) {
                    playing = false
                    progressPct = 100
                    soundwaveView?.setPlaying(false)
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
                }
            }
        )
    }

    private fun applyHighlightSpan(enLine: String, viLine: String, hlStart: Int, hlEnd: Int) {
        val tvEn = tvLyricEn ?: return
        val span = SpannableString(enLine)
        val s = hlStart.coerceIn(0, enLine.length)
        val e = hlEnd.coerceIn(s, enLine.length)
        if (playing && e > s) {
            span.setSpan(BackgroundColorSpan(Color.parseColor("#FDE047")), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            span.setSpan(ForegroundColorSpan(Color.parseColor("#1E293B")), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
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
        findViewById<TextView>(R.id.shell_title).apply { text = "♪ Hát & Vè Tiếng Anh ✨"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        podiumCards.clear()

        // 1. Scrollable Song Selector Pills
        val hScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        val pillRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        songs.forEachIndexed { idx, s ->
            val sel = idx == songIdx
            pillRow.addView(TextView(this).apply {
                text = if (sel) "⭐ ${s.shortTitle} ♫" else s.shortTitle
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
                    progressPct = 0
                    postRender()
                }
            })
        }
        hScroll.addView(pillRow)
        container.addView(hScroll)

        // 2. Song Title Banner
        container.addView(TextView(this).apply {
            text = song.titleEn
            textSize = 19f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor(if (palette.isDark) "#FDE047" else "#1E3A8A")); gravity = Gravity.CENTER
        })
        container.addView(TextView(this).apply {
            text = song.titleVi
            textSize = 13.5f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER; setPadding(0, dp(2), 0, dp(10))
        })

        // 3. Grand Concert Theater Stage (Curtains + Spotlights + Robot Singer + 3 Bouncing Podiums!)
        val stageWrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(176)).apply { bottomMargin = dp(12) }
        }
        stageWrap.addView(TheaterStageView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        })

        val castRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(16), dp(12), dp(16))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        val bot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(92), dp(102)).apply { marginEnd = dp(8) }
            setAccessory(p.equippedAccessory)
            setMood(if (playing) RobotMascotView.Mood.STAR_EYES else RobotMascotView.Mood.HAPPY)
        }
        bot.setOnClickListener { bot.bounceCheer(); GlassSoundSynth.play(GlassSoundSynth.Kind.BADGE) }
        mascotView = bot
        castRow.addView(bot)

        val podiumColors = listOf(0, 2, 3) // Sky, Sunny Gold, Berry Pink podiums!
        song.artKeys.forEachIndexed { idx, ak ->
            val podCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(dp(74), LinearLayout.LayoutParams.WRAP_CONTENT).apply { if (idx < 2) marginEnd = dp(6) }
            }
            val card = SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(68), dp(68))
                bindSpec("ART:$ak", "🎵", false)
            }
            card.setOnClickListener {
                val sx = ObjectAnimator.ofFloat(card, "scaleX", 1f, 1.15f, 1f).setDuration(220L)
                val sy = ObjectAnimator.ofFloat(card, "scaleY", 1f, 1.15f, 1f).setDuration(220L)
                AnimatorSet().apply { playTogether(sx, sy); start() }
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                if (!playing) wordSpeech.speakEnglish(ak.replace("_", " "))
            }
            podiumCards.add(card)
            podCol.addView(card)
            // Colorful 3D Stage Podium Base
            podCol.addView(View(this).apply {
                background = GlassThemeEngine.candyCard(podiumColors[idx % podiumColors.size], palette.copy(isDark = false), density, 8f)
                layoutParams = LinearLayout.LayoutParams(dp(64), dp(16 + (idx % 2) * 8)).apply { topMargin = dp(2) }
            })
            castRow.addView(podCol)
        }
        stageWrap.addView(castRow)
        container.addView(stageWrap)

        // 4. Live Rainbow Soundwave + Karaoke Lyrics + Golden Star Progress Card
        val wrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        val cf = ConfettiOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(220))
        }
        confettiView = cf

        val lyricCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.candyCard(4, palette, density, 24f)
            setPadding(dp(14), dp(10), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        val swView = SoundwaveVisualizerView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply { bottomMargin = dp(6) }
            setPlaying(playing)
        }
        soundwaveView = swView
        lyricCard.addView(swView)

        val firstBar = song.bars.first()
        val tvEn = TextView(this).apply {
            text = firstBar.fullLineEn
            textSize = 19.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(palette.textPrimary)
        }
        val tvVi = TextView(this).apply {
            text = firstBar.fullLineVi
            textSize = 13.5f; gravity = Gravity.CENTER; setTextColor(palette.textSecondary)
            setPadding(0, dp(4), 0, dp(10))
        }
        tvLyricEn = tvEn
        tvLyricVi = tvVi
        lyricCard.addView(tvEn)
        lyricCard.addView(tvVi)

        // Golden Star Progress Row
        val progRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val pb = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = progressPct
            layoutParams = LinearLayout.LayoutParams(0, dp(10), 1f).apply { marginEnd = dp(8) }
        }
        starProgressBar = pb
        val tvPct = TextView(this).apply {
            text = "$progressPct%"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#D97706"))
        }
        tvPctLabel = tvPct
        progRow.addView(pb)
        progRow.addView(tvPct)
        lyricCard.addView(progRow)

        wrap.addView(lyricCard)
        wrap.addView(cf)
        container.addView(wrap)

        // 5. Vibrant Orange/Green Sing Buttons
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        btnRow.addView(TextView(this).apply {
            text = if (playing && !slowMode) "Dừng hát ⏸\nĐang hát giai điệu vui ♪" else "Hát cùng Lingua ▶"
            textSize = if (playing && !slowMode) 14.5f else 17f
            setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = if (playing && !slowMode) GlassThemeEngine.warmButton(density, 20f) else GlassThemeEngine.greenButton(density, 20f)
            setPadding(dp(12), dp(12), dp(12), dp(14))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f).apply { marginEnd = dp(8) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                if (playing && !slowMode) { stopSinging(); postRender() } else startSinging(slow = false)
            }
        })
        btnRow.addView(TextView(this).apply {
            text = "Hát chậm 🐢"
            textSize = 15.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.accentButton(palette, density, 20f)
            setPadding(dp(10), dp(14), dp(10), dp(16))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { startSinging(slow = true) }
        })
        container.addView(btnRow)
    }
}
