package com.linguaflow.app.ui.parent

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.kids.PlacementTestActivity
import com.linguaflow.app.ui.lesson.LessonActivity
import com.linguaflow.app.ui.main.LessonRecyclerAdapter
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.TreasureMapView

class WorldCatalogActivity : AppCompatActivity() {

    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var selectedStage = "3-5"
    private var selectedWorldId: String? = null
    private var useTreasureMap = false
    private var lessonSearchQuery = ""

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this); ProfileManager.init(this)
        val p = ProfileManager.getActiveProfile()
        selectedStage = when {
            p.placementStage.isNotBlank() -> p.placementStage
            p.ageGroup == "4-6" || p.ageGroup == "3-5" -> "3-5"
            p.ageGroup == "5-7" -> "5-7"
            p.ageGroup == "7-10" -> "7-10"
            else -> "10-12"
        }
        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        render()
    }

    override fun onResume() { super.onResume(); render() }
    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val total = LessonsDatabase.getTotalLessonCount(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { text = "Kho $total Bài & 20 Thế giới"; setTextColor(palette.textPrimary) }

        container.removeAllViews()

        val headerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        headerCard.addView(TextView(this).apply { text = "Chọn chặng Cambridge cho bé:"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary) })

        val stageRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } }
        listOf("3-5" to "3–5t\nPre-A1", "5-7" to "5–7t\nStarters", "7-10" to "7–10t\nMovers", "10-12" to "10–12+\nFlyers").forEachIndexed { idx, (st, lbl) ->
            val sel = selectedStage == st
            stageRow.addView(TextView(this).apply {
                text = lbl; textSize = 11.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density); setPadding(dp(4), dp(8), dp(4), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 3) marginEnd = dp(5) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    selectedStage = st; selectedWorldId = null
                    ProfileManager.getActiveProfile().placementStage = st; ProfileManager.save()
                    postRender()
                }
            })
        }
        headerCard.addView(stageRow)

        val etSearch = EditText(this).apply {
            hint = "Tìm trong $total bài học (vd: Hello, animals, space...)"
            setText(lessonSearchQuery); setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            setPadding(dp(14), dp(10), dp(14), dp(10)); background = GlassThemeEngine.glassCard(palette, density, 14f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        }
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { lessonSearchQuery = s?.toString().orEmpty(); renderBody(palette) }
        })
        headerCard.addView(etSearch)

        headerCard.addView(TextView(this).apply {
            text = "Chạy Kiểm tra Xếp lớp 2 phút cho con ➜"
            textSize = 14f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 14f); setPadding(dp(12), dp(11), dp(12), dp(13))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { startActivity(Intent(this@WorldCatalogActivity, PlacementTestActivity::class.java)) }
        })
        container.addView(headerCard)

        container.addView(LinearLayout(this).apply { id = R.id.dynamic_lesson_list; orientation = LinearLayout.VERTICAL })
        renderBody(palette)
    }

    private fun renderBody(palette: GlassThemeEngine.Palette) {
        val host = container.findViewById<LinearLayout>(R.id.dynamic_lesson_list) ?: return
        host.removeAllViews()
        val p = ProfileManager.getActiveProfile()

        if (lessonSearchQuery.trim().isNotEmpty()) {
            val hits = LessonsDatabase.searchLessons(this, lessonSearchQuery.trim(), 50)
            if (hits.isEmpty()) {
                host.addView(TextView(this).apply { text = "Không tìm thấy bài học phù hợp."; textSize = 14.5f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER; setPadding(dp(16), dp(20), dp(16), dp(20)) })
                return
            }
            host.addView(RecyclerView(this).apply {
                layoutManager = LinearLayoutManager(this@WorldCatalogActivity)
                isNestedScrollingEnabled = false
                adapter = LessonRecyclerAdapter(this@WorldCatalogActivity, hits, p, palette) { openLesson(it) }
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            })
            return
        }

        val worlds = LessonsDatabase.getWorldsForStage(this, selectedStage)
        val curWorld = worlds.firstOrNull { it.id == selectedWorldId }
        if (curWorld == null) {
            worlds.chunked(2).forEachIndexed { rIdx, pair ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) } }
                pair.forEachIndexed { idx, w ->
                    val cIdx = rIdx * 2 + idx
                    val candy = GlassThemeEngine.candyPalette(cIdx, palette.isDark)
                    val wLessons = LessonsDatabase.getLessonsInWorld(this, w.id)
                    val doneCount = wLessons.count { p.completedLessons.contains(it.id) }
                    val wCard = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.candyCard(cIdx, palette, density, 20f)
                        setPadding(dp(14), dp(14), dp(14), dp(16))
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx == 0 && pair.size == 2) marginEnd = dp(10) }
                        GlassTouchHelper.attachSpring(this)
                        setOnClickListener { selectedWorldId = w.id; postRender() }
                    }
                    wCard.addView(TextView(this).apply { text = w.emoji; textSize = 34f })
                    wCard.addView(TextView(this).apply { text = "Thế giới ${w.worldNo}: ${w.titleVi}"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(candy.titleInk); setPadding(0, dp(4), 0, 0) })
                    wCard.addView(TextView(this).apply { text = "$doneCount / ${wLessons.size} bài hoàn thành"; textSize = 12.5f; setTextColor(candy.subInk); setPadding(0, dp(2), 0, 0) })
                    row.addView(wCard)
                }
                host.addView(row)
            }
            return
        }

        val navCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 18f)
            setPadding(dp(14), dp(12), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        val topRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        topRow.addView(makeSmallBtn("20 Thế giới", palette) { selectedWorldId = null; postRender() })
        topRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        topRow.addView(makeSmallBtn(if (useTreasureMap) "Danh sách 50 bài" else "Đảo Kho Báu", palette) { useTreasureMap = !useTreasureMap; postRender() })
        navCard.addView(topRow)
        navCard.addView(TextView(this).apply { text = "${curWorld.emoji} Thế giới ${curWorld.worldNo}: ${curWorld.titleVi}"; textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); setPadding(0, dp(8), 0, 0) })
        host.addView(navCard)

        val wLessons = LessonsDatabase.getLessonsInWorld(this, curWorld.id)
        if (useTreasureMap) {
            val mapped = wLessons.take(20).mapNotNull { LessonsDatabase.getLessonById(this, it.id) }
            host.addView(TreasureMapView(this).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                bind(mapped, palette.isDark) { chosen -> openLesson(chosen.id) }
            })
        } else {
            host.addView(RecyclerView(this).apply {
                layoutManager = LinearLayoutManager(this@WorldCatalogActivity)
                isNestedScrollingEnabled = false
                adapter = LessonRecyclerAdapter(this@WorldCatalogActivity, wLessons, p, palette) { openLesson(it) }
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            })
        }
    }

    private fun openLesson(lessonId: String) = startActivity(Intent(this, LessonActivity::class.java).putExtra("lesson_id", lessonId))
    private fun makeSmallBtn(t: String, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(p.textPrimary)
        background = GlassThemeEngine.glassCard(p, density, 14f); setPadding(dp(10), dp(10), dp(10), dp(12))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        GlassTouchHelper.attachSpring(this); setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
}
