package com.linguaflow.app.ui.kids

import com.linguaflow.app.ui.theme.kidsBold
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.graphics.Color
import android.view.View
import android.os.Bundle
import android.view.Gravity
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
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.SmartVisualCardView

class MemoryFlipActivity : KidsActivity() {
    override val dockMain = listOf("Chơi lại")
    override val dockSide = listOf("Bài khác")


    private data class Tile(val id: Int, val item: VocabItem, val showWord: Boolean, var faceUp: Boolean = false, var matched: Boolean = false)

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var tiles = listOf<Tile>()
    private var firstIdx = -1
    private var lockInput = false
    private var deckGen = 0
    private var justFlippedIdx = -1
    private var moves = 0
    private var currentLessonId = "animals"
    private var currentWords = listOf<VocabItem>()
    private var lessonTitle = ""
    private val cardViews = HashMap<Int, View>()

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()
    private val ui by lazy { com.linguaflow.app.ui.common.KidsUi(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this); ProfileManager.init(this); speech = NativeSpeechEngine(this)

        val lid = intent.getStringExtra("lesson_id") ?: "animals"
        val lesson = CurriculumRepository.getLesson(lid) ?: LessonsDatabase.getLessonById(this, lid) ?: CurriculumRepository.getAllLessons().first()
        currentLessonId = lesson.id
        lessonTitle = lesson.title
        currentWords = lesson.vocab.shuffled().take(4)

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }

        setupDeck(currentWords)
        render()
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }
    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    /** Nhớ giỏi thì lật ít lượt hơn: 3 sao khi mỗi cặp mất không quá 2 lượt, 2 sao khi không quá 3 lượt. */
    private fun starsFor(moves: Int): Int {
        val pairs = (tiles.size / 2).coerceAtLeast(1)
        return if (moves <= pairs * 2) 3 else if (moves <= pairs * 3) 2 else 1
    }

    private fun setupDeck(words: List<VocabItem>) {
        val list = mutableListOf<Tile>()
        var id = 0
        for (w in words) {
            list.add(Tile(id++, w, showWord = false))
            list.add(Tile(id++, w, showWord = true))
        }
        tiles = list.shuffled()
        deckGen++; justFlippedIdx = -1; firstIdx = -1; lockInput = false; moves = 0
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Lật tranh"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        cardViews.clear()
        val matchedPairs = tiles.count { it.matched } / 2
        val totalPairs = tiles.size / 2

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(14), dp(12), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        head.addView(TextView(this).apply {
            text = if (matchedPairs == totalPairs) "Xong trong $moves lượt lật! Nhận ${starsFor(moves)} ⭐"
            else "Tìm tranh và từ giống nhau: $matchedPairs/$totalPairs"
            textSize = 20f; kidsBold(); setTextColor(palette.textPrimary); gravity = Gravity.CENTER
        })
        if (matchedPairs == totalPairs && totalPairs > 0) {
            val replayRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
            }
            replayRow.addView(TextView(this).apply {
                text = "Chơi lại"; textSize = 20f; minimumHeight = dp(60); kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.greenButton(density, 14f); setPadding(dp(10), dp(11), dp(10), dp(13))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { setupDeck(currentWords); postRender() }
            })
            replayRow.addView(TextView(this).apply {
                text = "Bài khác"; textSize = 20f; minimumHeight = dp(60); kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.warmButton(density, 14f); setPadding(dp(10), dp(11), dp(10), dp(13))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    val other = KidsTopicCatalog.randomOtherKidLesson(currentLessonId)
                    if (other != null) {
                        currentLessonId = other.id; lessonTitle = other.title; currentWords = other.vocab.shuffled().take(4)
                    }
                    setupDeck(currentWords); postRender()
                }
            })
            head.addView(replayRow)
            val wrap = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
            val cf = ConfettiOverlayView(this).apply { layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(160)) }
            wrap.addView(head); wrap.addView(cf); container.addView(wrap)
            cf.post { cf.burst() }
        } else {
            container.addView(head)
        }

        tiles.chunked(2).forEachIndexed { rowIdx, pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, ui.sized(144)).apply { bottomMargin = dp(10) }
            }
            pair.forEachIndexed { colIdx, tile ->
                val globalIdx = rowIdx * 2 + colIdx
                val open = tile.faceUp || tile.matched
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    cameraDistance = 9000f * density
                    background = when {
                        tile.matched -> GlassThemeEngine.greenButton(density, 20f)
                        open -> GlassThemeEngine.candyCard(globalIdx, palette, density, 20f)
                        else -> GlassThemeEngine.accentButton(palette, density, 20f)
                    }
                    setPadding(dp(10), dp(10), dp(10), dp(12))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { if (colIdx == 0) marginEnd = dp(10) }
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener { onTileClick(globalIdx) }
                }
                if (!open) {
                    card.addView(KidsUiIconView(this).apply {
                        layoutParams = LinearLayout.LayoutParams(ui.sized(66), ui.sized(66))
                        setIcon("star", Color.argb(65, 255, 255, 255), Color.WHITE, showBadge = true)
                    })
                } else if (tile.showWord) {
                    val ink = if (tile.matched) Color.WHITE else GlassThemeEngine.candyPalette(globalIdx, palette.isDark).titleInk
                    val subInk = if (tile.matched) Color.parseColor("#E0F2FE") else GlassThemeEngine.candyPalette(globalIdx, palette.isDark).subInk
                    card.addView(TextView(this).apply { text = tile.item.en; textSize = 26f; kidsBold(); setTextColor(ink); gravity = Gravity.CENTER })
                    card.addView(TextView(this).apply { text = tile.item.vi; textSize = 17f; setTextColor(subInk); gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0) })
                } else {
                    card.addView(SmartVisualCardView(this).apply {
                        layoutParams = LinearLayout.LayoutParams(ui.sized(112), ui.sized(112))
                        bind(tile.item, palette.isDark)
                    })
                }
                cardViews[globalIdx] = card
                if (globalIdx == justFlippedIdx) {
                    card.rotationY = -90f
                    ObjectAnimator.ofFloat(card, "rotationY", -90f, 0f).setDuration(130L).start()
                }
                row.addView(card)
            }
            container.addView(row)
        }
    }

    private fun onTileClick(idx: Int) {
        if (lockInput) return
        val t = tiles.getOrNull(idx) ?: return
        if (t.faceUp || t.matched) return

        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
        speech.speakEnglish(t.item.en)

        val viewToFlip = cardViews[idx]
        if (viewToFlip != null) {
            lockInput = true
            ObjectAnimator.ofFloat(viewToFlip, "rotationY", 0f, 90f).apply {
                duration = 120L
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        lockInput = false
                        completeTileFlip(idx)
                    }
                })
                start()
            }
        } else {
            completeTileFlip(idx)
        }
    }

    private fun completeTileFlip(idx: Int) {
        val t = tiles.getOrNull(idx) ?: return
        t.faceUp = true
        justFlippedIdx = idx

        if (firstIdx < 0) { firstIdx = idx; postRender(); return }

        moves++
        val first = tiles[firstIdx]
        if (first.item.en == t.item.en && first.id != t.id) {
            first.matched = true; t.matched = true; firstIdx = -1
            GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
            if (tiles.all { it.matched }) {
                val p = ProfileManager.getActiveProfile()
                p.starsBank += starsFor(moves); ProfileManager.addXp(25); ProfileManager.markDailyQuestStep(1)
                GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
            }
            postRender()
        } else {
            lockInput = true; postRender()
            val prevIdx = firstIdx; firstIdx = -1; val myGen = deckGen
            container.postDelayed({
                if (myGen != deckGen || isFinishing || isDestroyed) return@postDelayed
                tiles.getOrNull(prevIdx)?.faceUp = false; t.faceUp = false; justFlippedIdx = -1; lockInput = false
                render()
            }, 850L)
        }
    }
}
