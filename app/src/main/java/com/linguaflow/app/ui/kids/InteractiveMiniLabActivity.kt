package com.linguaflow.app.ui.kids

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * LinguaFlow Kids v7.0 — 3 Interactive Hands-On Mini-Labs:
 * - "count_color": Tap to Count Apples 1–10 + Magic Color-Mixing Splash!
 * - "body_touch": Tap-to-Hear 12 Body Parts with Sparkle Bounce!
 * - "time_sky": Interactive Time-of-Day Sky Shifter + 7 Days + 12 Months!
 */
class InteractiveMiniLabActivity : AppCompatActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var labId: String = "count_color"

    // Count & Color lab state
    private var appleCount = 5
    private var selectedMixIdx = 0

    // Body lab state
    private var selectedBodyIdx = 0

    // Sky & Calendar lab state
    private var selectedSkyIdx = 0

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        labId = intent.getStringExtra("lab_id") ?: "count_color"

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply {
            GlassTouchHelper.attachSpring(this)
        }.setOnClickListener { finish() }

        render()
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() {
        super.onDestroy()
        speech.release()
    }

    private fun postRender() {
        container.post { if (!isFinishing && !isDestroyed) render() }
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        val titleTxt = when (labId) {
            "body_touch" -> "Khám phá Cơ thể bé"
            "time_sky" -> "Bầu trời, Thứ & 12 Tháng"
            else -> "Đếm Táo & Pha Màu"
        }
        findViewById<TextView>(R.id.shell_title).apply { text = titleTxt; setTextColor(palette.textPrimary) }

        container.removeAllViews()

        // Top 3 Lab Switcher Chips
        val tabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        listOf("count_color" to "Số & Màu", "body_touch" to "Cơ thể bé", "time_sky" to "Thứ & Tháng").forEachIndexed { idx, (id, lbl) ->
            val sel = labId == id
            tabRow.addView(TextView(this).apply {
                text = lbl; textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density)
                setPadding(dp(6), dp(10), dp(6), dp(12))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 2) marginEnd = dp(6) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); labId = id; postRender() }
            })
        }
        container.addView(tabRow)

        when (labId) {
            "body_touch" -> renderBodyExplorerLab(palette)
            "time_sky" -> renderTimeSkyCalendarLab(palette)
            else -> renderCountAndColorLab(palette)
        }
    }

    // =========================================================================
    // MINI-LAB 1: INTERACTIVE APPLE COUNTING 1–10 + MAGIC COLOR MIXING SPLASH!
    // =========================================================================
    private fun renderCountAndColorLab(palette: GlassThemeEngine.Palette) {
        val numWords = listOf("", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten")
        val countCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette, density, 24f)
            setPadding(dp(16), dp(16), dp(16), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        countCard.addView(TextView(this).apply {
            text = "Chạm số để đếm những quả táo đỏ!"
            textSize = 16.5f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); gravity = Gravity.CENTER
        })
        countCard.addView(TextView(this).apply {
            text = "$appleCount  ·  ${numWords[appleCount].uppercase()}  ${if (appleCount == 1) "APPLE" else "APPLES"}"
            textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#EA580C")); gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(10))
        })

        // Display `appleCount` real 2.5D apples in 2 clean rows!
        val appleRows = (1..appleCount).toList().chunked(5)
        for (rowList in appleRows) {
            val aRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
            }
            for (n in rowList) {
                val av = SmartVisualCardView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(56), dp(56)).apply { marginStart = dp(3); marginEnd = dp(3) }
                    bindSpec("ART:apple", "🍎", palette.isDark)
                }
                av.setOnClickListener {
                    bounce(av); GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                    speech.speakEnglish(numWords[n])
                }
                aRow.addView(av)
            }
            countCard.addView(aRow)
        }

        // 2 rows of tactile rainbow number tiles 1..10
        listOf(1..5, 6..10).forEach { range ->
            val nRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            }
            for (n in range) {
                val sel = n == appleCount
                nRow.addView(TextView(this).apply {
                    text = "$n"; textSize = 19f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                    setTextColor(if (sel) Color.WHITE else GlassThemeEngine.candyPalette(n, palette.isDark).titleInk)
                    background = if (sel) GlassThemeEngine.greenButton(density, 14f) else GlassThemeEngine.candyCard(n, palette, density, 14f)
                    setPadding(dp(4), dp(10), dp(4), dp(12))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener {
                        appleCount = n
                        GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                        speech.speakEnglish("${numWords[n]} ${if (n == 1) "apple" else "apples"}")
                        ProfileManager.markDailyQuestStep(1)
                        postRender()
                    }
                })
            }
            countCard.addView(nRow)
        }
        container.addView(countCard)

        // Magic Color-Mixing Splash Card
        data class ColorMix(val c1: String, val c2: String, val res: String, val en: String, val vi: String)
        val mixes = listOf(
            ColorMix("#EF4444", "#FACC15", "#F97316", "Red + Yellow = Orange!", "Đỏ + Vàng = Cam"),
            ColorMix("#3B82F6", "#FACC15", "#22C55E", "Blue + Yellow = Green!", "Xanh dương + Vàng = Xanh lá"),
            ColorMix("#EF4444", "#3B82F6", "#A855F7", "Red + Blue = Purple!", "Đỏ + Xanh dương = Tím"),
            ColorMix("#EF4444", "#FFFFFF", "#F472B6", "Red + White = Pink!", "Đỏ + Trắng = Hồng")
        )
        val curMix = mixes[selectedMixIdx % mixes.size]

        val mixCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.candyCard(2, palette, density, 24f)
            setPadding(dp(16), dp(16), dp(16), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        mixCard.addView(TextView(this).apply {
            text = "Phép thuật Pha Màu!"
            textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(GlassThemeEngine.candyPalette(2, palette.isDark).titleInk)
        })
        mixCard.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(250), dp(104)).apply { topMargin = dp(10); bottomMargin = dp(8) }
            bindSpec("COLOR_MIX:${curMix.c1}|${curMix.c2}|${curMix.res}|1", "🎨", palette.isDark)
            setOnClickListener { bounce(this); speech.speakEnglish(curMix.en) }
        })
        mixCard.addView(TextView(this).apply {
            text = "${curMix.en}\n(${curMix.vi})"
            textSize = 16.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(palette.textPrimary)
            setPadding(0, 0, 0, dp(12))
        })
        val mixBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        mixes.forEachIndexed { idx, m ->
            val sel = idx == selectedMixIdx
            mixBtnRow.addView(TextView(this).apply {
                text = when (idx) { 0 -> "Cam"; 1 -> "Xanh lá"; 2 -> "Tím"; else -> "Hồng" }
                textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = 16f * density
                    setColor(Color.parseColor(m.res))
                    if (sel) setStroke(dp(3), Color.parseColor("#1E293B"))
                }
                setPadding(dp(4), dp(10), dp(4), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 3) marginEnd = dp(6) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    selectedMixIdx = idx; GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                    speech.speakEnglish(m.en); postRender()
                }
            })
        }
        mixCard.addView(mixBtnRow)
        container.addView(mixCard)
    }

    // =========================================================================
    // MINI-LAB 2: INTERACTIVE BODY PARTS EXPLORER (12 REAL 2.5D BODY PARTS!)
    // =========================================================================
    private fun renderBodyExplorerLab(palette: GlassThemeEngine.Palette) {
        val parts = listOf(
            Triple("head", "Head", "Cái đầu"), Triple("hair", "Hair", "Mái tóc"),
            Triple("eye", "Eye", "Đôi mắt"), Triple("ear", "Ear", "Đôi tai"),
            Triple("nose", "Nose", "Cái mũi"), Triple("mouth", "Mouth", "Cái miệng"),
            Triple("shoulder", "Shoulder", "Bờ vai"), Triple("arm", "Arm", "Cánh tay"),
            Triple("hand", "Hand", "Bàn tay"), Triple("tummy", "Tummy", "Cái bụng"),
            Triple("leg", "Leg", "Cẳng chân"), Triple("foot", "Foot", "Bàn chân")
        )
        val (curKey, curEn, curVi) = parts[selectedBodyIdx % parts.size]

        // Spotlight Card
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette, density, 26f)
            setPadding(dp(18), dp(16), dp(18), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        val bigArt = SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(156), dp(156)).apply { bottomMargin = dp(10) }
            bindSpec("ART:$curKey", "🧒", palette.isDark)
        }
        bigArt.setOnClickListener { bounce(bigArt); GlassSoundSynth.play(GlassSoundSynth.Kind.POP); speech.speakEnglish(curEn) }
        hero.addView(bigArt)
        hero.addView(TextView(this).apply { text = "$curEn  ·  $curVi"; textSize = 23f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1D4ED8")); gravity = Gravity.CENTER })
        val audioRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(10), 0, 0) }
        audioRow.addView(KidsUiIconView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(16) }; setIcon("speaker", Color.parseColor("#3B82F6"), Color.WHITE, true); GlassTouchHelper.attachSpring(this); setOnClickListener { speech.speakEnglish(curEn) } })
        audioRow.addView(KidsUiIconView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)); setIcon("turtle", Color.parseColor("#2DBB6F"), Color.WHITE, true); GlassTouchHelper.attachSpring(this); setOnClickListener { speech.speakSlowTurtle(curEn) } })
        hero.addView(audioRow)
        container.addView(hero)

        // 3x4 Grid of Tappable Body Parts
        parts.chunked(3).forEachIndexed { rIdx, rowItems ->
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            rowItems.forEachIndexed { cIdx, (k, en, vi) ->
                val gIdx = rIdx * 3 + cIdx
                val sel = gIdx == selectedBodyIdx
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    background = if (sel) GlassThemeEngine.greenButton(density, 18f) else GlassThemeEngine.candyCard(gIdx, palette, density, 18f)
                    setPadding(dp(6), dp(8), dp(6), dp(10))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (cIdx < 2) marginEnd = dp(8) }
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener {
                        selectedBodyIdx = gIdx
                        GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                        speech.speakEnglish(en)
                        ProfileManager.markDailyQuestStep(1)
                        postRender()
                    }
                }
                tile.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(74), dp(74)); bindSpec("ART:$k", "🧒", palette.isDark) })
                tile.addView(TextView(this).apply { text = en; textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(if (sel) Color.WHITE else palette.textPrimary); gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0) })
                tile.addView(TextView(this).apply { text = vi; textSize = 11f; setTextColor(if (sel) Color.parseColor("#E0F2FE") else palette.textSecondary); gravity = Gravity.CENTER })
                r.addView(tile)
            }
            container.addView(r)
        }
    }

    // =========================================================================
    // MINI-LAB 3: INTERACTIVE TIME-OF-DAY SKY + 7 DAYS + 12 MONTHS!
    // =========================================================================
    private fun renderTimeSkyCalendarLab(palette: GlassThemeEngine.Palette) {
        data class SkyPhase(val art: String, val en: String, val vi: String, val greet: String, val topHex: String, val botHex: String, val darkText: Boolean)
        val phases = listOf(
            SkyPhase("morning", "Morning", "Buổi sáng", "Good morning!", "#FEF3C7", "#BAE6FD", true),
            SkyPhase("noon", "Noon", "Buổi trưa", "It is sunny noon!", "#DBEAFE", "#93C5FD", true),
            SkyPhase("afternoon", "Afternoon", "Buổi chiều", "Good afternoon!", "#FFEDD5", "#FDE68A", true),
            SkyPhase("evening", "Evening", "Buổi tối", "Good evening!", "#FBCFE8", "#C4B5FD", true),
            SkyPhase("night", "Night", "Ban đêm", "Good night!", "#1E293B", "#312E81", false)
        )
        val cur = phases[selectedSkyIdx % phases.size]

        val skyCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.parseColor(cur.topHex), Color.parseColor(cur.botHex))).apply {
                cornerRadius = 24f * density
            }
            setPadding(dp(16), dp(16), dp(16), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        val ink = if (cur.darkText) Color.parseColor("#1E293B") else Color.WHITE
        skyCard.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(136), dp(136)).apply { bottomMargin = dp(8) }
            bindSpec("ART:${cur.art}", "🌅", !cur.darkText)
            setOnClickListener { bounce(this); speech.speakEnglish(cur.greet) }
        })
        skyCard.addView(TextView(this).apply { text = "${cur.en} · ${cur.vi}"; textSize = 21f; setTypeface(null, Typeface.BOLD); setTextColor(ink); gravity = Gravity.CENTER })
        skyCard.addView(TextView(this).apply { text = "“${cur.greet}”"; textSize = 14.5f; setTextColor(ink); gravity = Gravity.CENTER; setPadding(0, dp(2), 0, dp(10)) })

        val phaseRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        phases.forEachIndexed { idx, ph ->
            val sel = idx == selectedSkyIdx
            phaseRow.addView(TextView(this).apply {
                text = ph.vi.removePrefix("Buổi ").removePrefix("Ban ")
                textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else Color.parseColor("#1E293B"))
                background = if (sel) GlassThemeEngine.greenButton(density, 12f) else GlassThemeEngine.glassCard(palette.copy(isDark = false), density, 12f)
                setPadding(dp(2), dp(8), dp(2), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 4) marginEnd = dp(4) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { selectedSkyIdx = idx; GlassSoundSynth.play(GlassSoundSynth.Kind.POP); speech.speakEnglish(ph.greet); postRender() }
            })
        }
        skyCard.addView(phaseRow)
        container.addView(skyCard)

        // 7 Days of the Week (Tap to Hear!)
        val dayCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 22f)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        dayCard.addView(TextView(this).apply { text = "7 Ngày trong Tuần (Chạm để nghe)"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); setPadding(0, 0, 0, dp(8)) })
        val days = listOf("Monday" to "Thứ 2", "Tuesday" to "Thứ 3", "Wednesday" to "Thứ 4", "Thursday" to "Thứ 5", "Friday" to "Thứ 6", "Saturday" to "Thứ 7", "Sunday" to "Chủ Nhật")
        days.chunked(4).forEachIndexed { rIdx, chunk ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) } }
            chunk.forEachIndexed { cIdx, (en, vi) ->
                val ci = rIdx * 4 + cIdx
                val candy = GlassThemeEngine.candyPalette(ci, palette.isDark)
                r.addView(TextView(this).apply {
                    text = "$en\n$vi"; textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(candy.titleInk)
                    background = GlassThemeEngine.candyCard(ci, palette, density, 14f); setPadding(dp(4), dp(8), dp(4), dp(10))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (cIdx < chunk.lastIndex) marginEnd = dp(6) }
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(en) }
                })
            }
            dayCard.addView(r)
        }
        container.addView(dayCard)

        // 12 Months of the Year (Tap to Hear!)
        val monthCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 22f)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        monthCard.addView(TextView(this).apply { text = "12 Tháng trong Năm (Chạm để nghe)"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); setPadding(0, 0, 0, dp(8)) })
        val months = listOf(
            "January" to "Tháng 1", "February" to "Tháng 2", "March" to "Tháng 3", "April" to "Tháng 4",
            "May" to "Tháng 5", "June" to "Tháng 6", "July" to "Tháng 7", "August" to "Tháng 8",
            "September" to "Tháng 9", "October" to "Tháng 10", "November" to "Tháng 11", "December" to "Tháng 12"
        )
        months.chunked(3).forEachIndexed { rIdx, chunk ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) } }
            chunk.forEachIndexed { cIdx, (en, vi) ->
                val ci = (rIdx + cIdx) % 6
                val candy = GlassThemeEngine.candyPalette(ci, palette.isDark)
                r.addView(TextView(this).apply {
                    text = "$en\n$vi"; textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(candy.titleInk)
                    background = GlassThemeEngine.candyCard(ci, palette, density, 14f); setPadding(dp(4), dp(8), dp(4), dp(10))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (cIdx < chunk.lastIndex) marginEnd = dp(6) }
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); speech.speakEnglish(en) }
                })
            }
            monthCard.addView(r)
        }
        container.addView(monthCard)
    }

    private fun bounce(v: View) {
        val sx = ObjectAnimator.ofFloat(v, "scaleX", 1f, 1.12f, 1f).setDuration(240L)
        val sy = ObjectAnimator.ofFloat(v, "scaleY", 1f, 1.12f, 1f).setDuration(240L)
        AnimatorSet().apply { playTogether(sx, sy); start() }
    }
}
