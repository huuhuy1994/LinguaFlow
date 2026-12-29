package com.linguaflow.app.ui.kids

import com.linguaflow.app.ui.theme.kidsBold
import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.MotionEvent
import android.widget.FrameLayout

import android.widget.LinearLayout
import android.widget.TextView
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.PictureDictionary
import com.linguaflow.app.core.data.PictureNames
import com.linguaflow.app.core.data.KidsTopicCatalog
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.SpeechBubbleDrawable
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView
import kotlin.math.hypot

/**
 * LinguaFlow Kids v8.0 — Interactive Sticker Storybook Creator ("Sân chơi Dán Sticker Kể Chuyện"):
 * - Choose 1 of 4 scenic pastel storybook backdrops (Lâu đài · Nông trại · Đại dương · Vũ trụ).
 * - Tap unlocked 2.5D stickers from the bottom tray to drop onto the scene, drag freely with finger,
 *   and tap any placed sticker to hear Robot Lingua speak an English story sentence!
 */
class StickerSceneActivity : KidsActivity() {

    private data class Backdrop(
        val id: String,
        val titleVi: String,
        val placeEn: String,
        val topHex: String,
        val botHex: String,
        val groundHex: String,
        val decorArts: List<String>
    )

    private val backdrops = listOf(
        Backdrop("castle", "Lâu đài", "in the magic castle", "#E0F2FE", "#FCE7F3", "#BBF7D0", listOf("castle", "rainbow")),
        Backdrop("farm", "Nông trại", "on the sunny farm", "#DBEAFE", "#FEF9C3", "#86EFAC", listOf("sun", "tree")),
        Backdrop("ocean", "Đại dương", "in the blue ocean", "#BAE6FD", "#7DD3FC", "#38BDF8", listOf("whale", "starfish")),
        Backdrop("space", "Vũ trụ", "in outer space", "#1E1B4B", "#312E81", "#4338CA", listOf("planet", "moon"))
    )

    private data class PlacedSticker(
        val artKey: String,
        val wordEn: String,
        val wordVi: String,
        var xRatio: Float,
        var yRatio: Float,
        var sizeDp: Int
    )

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var sceneIdx = 0
    private var stickerSizeDp = 76
    private val placed = mutableListOf<PlacedSticker>()
    private var tvStoryLine: TextView? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)

        // Pre-populate 2 cute starter stickers so the canvas feels alive immediately
        placed.add(PlacedSticker("unicorn", "unicorn", "kỳ lân trắng", 0.24f, 0.56f, 82))
        placed.add(PlacedSticker("dragon", "dragon", "rồng nhỏ", 0.64f, 0.58f, 78))

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply {
            GlassTouchHelper.attachSpring(this)
        }.setOnClickListener { finish() }

        render()
    }

    override fun onPause() {
        super.onPause()
        speech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        speech.release()
    }

    private fun isPlural(en: String) = en.endsWith("s") && !en.endsWith("ss") && !en.endsWith("us") && en !in setOf("Tet", "Christmas")

    private companion object {
        val STARTERS = listOf("princess", "knight", "cat", "dog", "rabbit", "horse", "duck", "robot", "fish", "octopus", "mermaid", "rocket", "astronaut", "flower", "treasure", "apple")
    }

    private fun postRender() {
        container.post { if (!isFinishing && !isDestroyed) render() }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        val bg = backdrops[sceneIdx % backdrops.size]

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Dán hình kể chuyện"; setTextColor(palette.textPrimary) }

        container.removeAllViews()

        // 1. 4 Scenic Backdrop Switcher Pills
        val sceneRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        backdrops.forEachIndexed { idx, b ->
            val sel = idx == sceneIdx
            sceneRow.addView(TextView(this).apply {
                text = b.titleVi; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; maxLines = 2
                setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density)
                setPadding(dp(4), dp(8), dp(4), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 3) marginEnd = dp(6) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                    sceneIdx = idx
                    postRender()
                }
            })
        }
        container.addView(sceneRow)

        // 2. Interactive Drag-and-Drop Scenic Storybook Canvas
        val canvasHeight = dp(310)
        val stageFrame = FrameLayout(this).apply {
            clipChildren = true
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, canvasHeight).apply { bottomMargin = dp(10) }
        }
        stageFrame.addView(ScenicBackdropView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setScenic("bg_scene_${bg.id}", cornerRadiusDp = 24f, isDark = false)
        })

        // Storybook Speech Bubble with Bottom Pointer Tail (Matches Sketch!)
        val storyTv = TextView(this).apply {
            text = "Dán hình vào đây rồi kéo nhé! 🔊"
            textSize = 14.5f; kidsBold()
            setTextColor(Color.parseColor("#1E293B"))
            background = SpeechBubbleDrawable(Color.argb(245, 255, 255, 255), Color.parseColor("#93C5FD"), 14f * density, tailOnLeft = false)
            setPadding(dp(14), dp(8), dp(14), dp(14))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.START
                topMargin = dp(12)
                marginStart = dp(12)
            }
        }
        tvStoryLine = storyTv
        stageFrame.addView(storyTv)

        // Render all placed draggable stickers
        stageFrame.post {
            val fw = stageFrame.width.coerceAtLeast(dp(300))
            val fh = stageFrame.height.coerceAtLeast(canvasHeight)
            for (st in placed) {
                val szPx = dp(st.sizeDp)
                val sv = SmartVisualCardView(this).apply {
                    layoutParams = FrameLayout.LayoutParams(szPx, szPx).apply {
                        leftMargin = ((fw - szPx) * st.xRatio).toInt().coerceIn(0, (fw - szPx).coerceAtLeast(0))
                        topMargin = ((fh - szPx) * st.yRatio).toInt().coerceIn(0, (fh - szPx).coerceAtLeast(0))
                    }
                    bindSpec("ART:${st.artKey}", "⭐", bg.id == "space")
                }

                var downX = 0f; var downY = 0f; var startL = 0; var startT = 0; var moved = false
                sv.setOnTouchListener { v, ev ->
                    val lp = v.layoutParams as FrameLayout.LayoutParams
                    when (ev.action) {
                        MotionEvent.ACTION_DOWN -> {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                            downX = ev.rawX; downY = ev.rawY
                            startL = lp.leftMargin; startT = lp.topMargin
                            moved = false
                            v.bringToFront()
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                            val dx = ev.rawX - downX; val dy = ev.rawY - downY
                            if (hypot(dx, dy) > 8f) moved = true
                            val maxL = (fw - szPx).coerceAtLeast(1)
                            val maxT = (fh - szPx).coerceAtLeast(1)
                            lp.leftMargin = (startL + dx.toInt()).coerceIn(0, maxL)
                            lp.topMargin = (startT + dy.toInt()).coerceIn(0, maxT)
                            v.layoutParams = lp
                            st.xRatio = lp.leftMargin.toFloat() / maxL
                            st.yRatio = lp.topMargin.toFloat() / maxT
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                            if (!moved) {
                                val sentence = "The ${st.wordEn} ${if (isPlural(st.wordEn)) "are" else "is"} ${bg.placeEn}!"
                                tvStoryLine?.text = "🔊 $sentence"
                                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                                speech.speakEnglish(sentence)
                            } else {
                                GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                            }
                            true
                        }
                        else -> false
                    }
                }
                stageFrame.addView(sv)
            }
        }
        container.addView(stageFrame)

        // 3. Size & Clear Controls
        val ctrlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        listOf(62 to "Nhỏ", 78 to "Vừa", 96 to "Lớn").forEach { (sz, lbl) ->
            val sel = stickerSizeDp == sz
            ctrlRow.addView(TextView(this).apply {
                text = lbl; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density)
                setPadding(dp(8), dp(8), dp(8), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { stickerSizeDp = sz; GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); postRender() }
            })
        }
        ctrlRow.addView(TextView(this).apply {
            text = "Xóa cảnh 🧹"; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.warmButton(density, 14f)
            setPadding(dp(10), dp(8), dp(10), dp(10))
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { placed.clear(); GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); postRender() }
        })
        container.addView(ctrlRow)

        // 4. Tray of Unlocked 2.5D Stickers (Tap to Add onto Canvas!)
        val trayCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(12), dp(10), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        trayCard.addView(TextView(this).apply {
            text = "Chạm một hình để dán vào cảnh"
            textSize = 14.5f; kidsBold(); setTextColor(palette.textPrimary)
            setPadding(0, 0, 0, dp(8))
        })

        // Combine unlocked lesson stickers + curated favorites so tray always has rich choices
        val starterIds = listOf("hello", "colors", "animals", "fairy_royalty", "fairy_magic", "toys", "fruits", "space", "ocean")
        // Chỉ lấy đồ vật, con vật, người. Từ như "hello", "red" dán vào cảnh thì câu kể thành vô nghĩa
        val earned = (p.unlockedStickers + p.completedLessons + starterIds).distinct()
            .mapNotNull { CurriculumRepository.getLesson(it) }
            .mapNotNull { l -> l.vocab.firstNotNullOfOrNull { PictureDictionary.nounsByArt[PictureNames.normalizeKey(it.visualSpec)] } }
        val trayWords = (earned + STARTERS.mapNotNull { PictureDictionary.nounsByArt[it] }).distinctBy { it.art }.take(28)

        val ui = com.linguaflow.app.ui.common.KidsUi(this)
        val cols = if (ui.columns >= 3) 6 else 4
        val stickers = mutableListOf<View>()
        for (v in trayWords) {
            val ak = v.art
            val itemBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = GlassThemeEngine.candyCard(0, palette, density, 14f)
                setPadding(dp(6), dp(6), dp(6), dp(6))
                contentDescription = v.en
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (placed.size >= 14) placed.removeAt(0)
                    val rx = (0.15f + (placed.size % 4) * 0.20f).coerceIn(0.1f, 0.8f)
                    val ry = (0.28f + (placed.size / 4) * 0.22f).coerceIn(0.2f, 0.78f)
                    placed.add(PlacedSticker(ak, v.en, v.vi, rx, ry, stickerSizeDp))
                    GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                    speech.speakEnglish(v.en)
                    postRender()
                }
            }
            itemBox.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(ui.sized(62), ui.sized(62)); bindSpec("ART:$ak", "⭐", palette.isDark) })
            itemBox.addView(ui.text(v.en, ui.fitSp(v.en, 14.5f, ui.cellWidth(cols, 6, 20, outerDp = 24)), palette.textPrimary).apply { maxLines = 2 })
            stickers.add(itemBox)
        }
        stickers.chunked(cols).forEach { group ->
            val row = ui.equalRow(bottom = dp(8))
            group.forEachIndexed { i, box -> row.addView(box, ui.tileLp(isLast = i == cols - 1, gap = dp(6))) }
            for (i in group.size until cols) row.addView(ui.emptyTile(isLast = i == cols - 1, gap = dp(6)))
            trayCard.addView(row)
        }
        container.addView(trayCard)
    }
}
