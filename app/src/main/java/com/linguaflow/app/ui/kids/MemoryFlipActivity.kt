package com.linguaflow.app.ui.kids

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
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

class MemoryFlipActivity : AppCompatActivity() {

    private data class Tile(val id: Int, val item: VocabItem, val showWord: Boolean, var faceUp: Boolean = false, var matched: Boolean = false)

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var tiles = listOf<Tile>()
    private var firstIdx = -1
    private var lockInput = false
    private var moves = 0
    private var lessonTitle = ""

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)

        val lid = intent.getStringExtra("lesson_id") ?: "animals"
        val lesson = CurriculumRepository.getLesson(lid) ?: CurriculumRepository.getAllLessons().first()
        lessonTitle = lesson.title

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }

        setupDeck(lesson.vocab.take(4))
        render()
    }

    override fun onDestroy() { super.onDestroy(); speech.release() }
    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun setupDeck(words: List<VocabItem>) {
        val list = mutableListOf<Tile>()
        var id = 0
        for (w in words) {
            list.add(Tile(id++, w, showWord = false))
            list.add(Tile(id++, w, showWord = true))
        }
        tiles = list.shuffled()
        firstIdx = -1; lockInput = false; moves = 0
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        rootLayout.background = GlassThemeEngine.auroraBackground(palette)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { text = "🃏 Memory Flip · $lessonTitle"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val matchedPairs = tiles.count { it.matched } / 2
        val totalPairs = tiles.size / 2

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 18f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        head.addView(TextView(this).apply {
            text = if (matchedPairs == totalPairs) "🎉 Bé thắng rồi! Hoàn thành sau $moves lượt lật (+3 ⭐)"
            else "Lật thẻ ghép cặp Hình ↔ Từ tiếng Anh ($matchedPairs/$totalPairs cặp · $moves lượt)"
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); gravity = Gravity.CENTER
        })
        container.addView(head)

        tiles.chunked(2).forEachIndexed { rowIdx, pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            }
            pair.forEachIndexed { colIdx, tile ->
                val globalIdx = rowIdx * 2 + colIdx
                val open = tile.faceUp || tile.matched
                val card = TextView(this).apply {
                    text = when {
                        !open -> "✨\n?"
                        tile.showWord -> "${tile.item.en}\n(${tile.item.vi})"
                        else -> tile.item.emoji
                    }
                    textSize = if (open && !tile.showWord) 40f else 18f
                    setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                    setTextColor(if (tile.matched) Color.WHITE else palette.textPrimary)
                    background = when {
                        tile.matched -> GlassThemeEngine.greenButton(density, 18f)
                        open -> GlassThemeEngine.glassCard(palette, density, 18f)
                        else -> GlassThemeEngine.accentButton(palette, density, 18f)
                    }
                    if (!open) setTextColor(Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(0, dp(104), 1f).apply { if (colIdx == 0) marginEnd = dp(10) }
                    setOnClickListener { onTileClick(globalIdx) }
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

        t.faceUp = true
        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
        speech.speakEnglish(t.item.en)

        if (firstIdx < 0) {
            firstIdx = idx; postRender(); return
        }

        moves++
        val first = tiles[firstIdx]
        if (first.item.en == t.item.en && first.id != t.id) {
            first.matched = true; t.matched = true; firstIdx = -1
            GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
            if (tiles.all { it.matched }) {
                val p = ProfileManager.getActiveProfile()
                p.starsBank += 3; ProfileManager.addXp(25)
                GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
            }
            postRender()
        } else {
            lockInput = true; postRender()
            val prevIdx = firstIdx; firstIdx = -1
            container.postDelayed({
                tiles[prevIdx].faceUp = false; t.faceUp = false; lockInput = false
                if (!isFinishing && !isDestroyed) render()
            }, 850L)
        }
    }
}
