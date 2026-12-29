package com.linguaflow.app.ui.parent

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.LessonSummary
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.data.WorldInfo
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.common.KidsActivity
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.common.LessonPath
import com.linguaflow.app.ui.kids.PlacementTestActivity
import com.linguaflow.app.ui.lesson.LessonActivity
import com.linguaflow.app.ui.main.LessonRows
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.ProgressPillView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/** Kho bài học: chọn độ tuổi, chọn thế giới bằng tranh, rồi chọn bài theo danh sách hoặc theo đường đi. */
class WorldCatalogActivity : KidsActivity() {

    private lateinit var ui: KidsUi
    private lateinit var container: LinearLayout
    private var selectedStage = "3-5"
    private var recommendedStage = "3-5"
    private var world: WorldInfo? = null
    private var asPath = false
    private var query = ""
    private var worldsScroll = 0

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = ui.dp(v)
    private val scroll get() = container.parent as? ScrollView
    private val back = object : OnBackPressedCallback(false) { override fun handleOnBackPressed() = goBack() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this); ProfileManager.init(this)
        ui = KidsUi(this)
        recommendedStage = stageFor(ProfileManager.getActiveProfile().placementStage, ProfileManager.getActiveProfile().ageGroup)
        selectedStage = savedInstanceState?.getString(KEY_STAGE) ?: recommendedStage
        asPath = savedInstanceState?.getBoolean(KEY_PATH) ?: false
        setContentView(R.layout.activity_scroll_shell)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { goBack() }
        onBackPressedDispatcher.addCallback(this, back)
        savedInstanceState?.getString(KEY_WORLD)?.let { id -> world = LessonsDatabase.getAllWorlds(this).firstOrNull { it.id == id } }
        // Chuẩn bị sẵn cho ô tìm kiếm, để gõ chữ đầu tiên không bị khựng
        val app = applicationContext
        Thread { LessonsDatabase.prepareSearch(app) }.start()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_STAGE, selectedStage)
        outState.putString(KEY_WORLD, world?.id)
        outState.putBoolean(KEY_PATH, asPath)
    }

    override fun onResume() { super.onResume(); render() }

    private fun goBack() {
        when {
            world != null -> { world = null; render(); container.post { scroll?.scrollTo(0, worldsScroll) } }
            query.isNotBlank() -> { query = ""; render() }
            else -> finish()
        }
    }

    private fun openWorld(w: WorldInfo) {
        GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
        worldsScroll = scroll?.scrollY ?: 0
        world = w
        scroll?.scrollTo(0, 0)
        render()
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val w = world
        back.isEnabled = w != null || query.isNotBlank()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<ScenicBackdropView>(R.id.shell_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply {
            kidsBold(); setTextColor(palette.textPrimary)
            text = w?.titleVi ?: "Kho ${com.linguaflow.app.ui.common.KidsUi.number(LessonsDatabase.getTotalLessonCount(context))} bài học"
        }
        container.removeAllViews()
        if (w != null) renderWorld(w, palette) else renderHome(palette)
    }

    private fun renderHome(palette: GlassThemeEngine.Palette) {
        container.addView(EditText(this).apply {
            hint = "Tìm bài: con mèo, animals…"
            textSize = 17f; maxLines = 1; setSingleLine(true)
            setText(query); setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            setPadding(dp(16), dp(13), dp(16), dp(17)); background = GlassThemeEngine.glassCard(palette, density, 18f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    query = s?.toString().orEmpty()
                    back.isEnabled = query.isNotBlank()
                    renderBody(palette)
                }
            })
        })
        container.addView(LinearLayout(this).apply { id = R.id.dynamic_lesson_list; orientation = LinearLayout.VERTICAL })
        renderBody(palette)
    }

    private fun renderBody(palette: GlassThemeEngine.Palette) {
        val host = container.findViewById<LinearLayout>(R.id.dynamic_lesson_list) ?: return
        host.removeAllViews()
        if (query.isNotBlank()) {
            val hits = LessonsDatabase.searchLessons(this, query, 40)
            if (hits.isEmpty()) host.addView(note("Chưa có bài nào khớp với “${query.trim()}”.", palette))
            else addLessonRows(host, hits, palette)
            return
        }
        val stages = ui.equalRow(bottom = dp(6))
        STAGES.forEachIndexed { i, (id, age, level) ->
            val sel = selectedStage == id
            stages.addView(ui.text("$age\n$level", 15f, if (sel) Color.WHITE else palette.textPrimary).apply {
                background = GlassThemeEngine.chipBg(palette, sel, density)
                minimumHeight = dp(60)
                setPadding(dp(3), dp(8), dp(3), dp(12))
                contentDescription = "Bé $age tuổi, trình độ $level"
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); selectedStage = id; renderBody(palette) }
            }, ui.tileLp(isLast = i == STAGES.lastIndex, gap = dp(6)))
        }
        host.addView(stages)
        host.addView(ui.text(if (selectedStage == recommendedStage) "Hợp với bé ⭐" else "Mức hợp với bé là ${STAGES.first { it.first == recommendedStage }.second} tuổi", 15f, palette.textSecondary).apply { setPadding(0, 0, 0, dp(10)) })

        val done = ProfileManager.getActiveProfile().completedLessons
        LessonsDatabase.getWorldsForStage(this, selectedStage).chunked(ui.columns).forEachIndexed { r, group ->
            val row = ui.equalRow(bottom = dp(12))
            group.forEachIndexed { i, w -> row.addView(worldTile(w, r * ui.columns + i, LessonsDatabase.countProgress(this, w.id, done), palette), ui.tileLp(isLast = i == ui.columns - 1)) }
            for (i in group.size until ui.columns) row.addView(ui.emptyTile(isLast = i == ui.columns - 1))
            host.addView(row)
        }
        host.addView(ui.text("Kiểm tra trình độ của bé trong 2 phút", 16.5f, palette.textPrimary).apply {
            background = GlassThemeEngine.glassCard(palette, density, 18f)
            minimumHeight = dp(56)
            setPadding(dp(14), dp(10), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { startActivity(Intent(context, PlacementTestActivity::class.java)) }
        })
    }

    private fun worldTile(w: WorldInfo, index: Int, progress: Pair<Int, Int>, palette: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        val candy = GlassThemeEngine.candyPalette(index, palette.isDark)
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        background = GlassThemeEngine.candyCard(index, palette, density, 26f)
        setPadding(dp(8), dp(12), dp(8), dp(17))
        contentDescription = "${w.titleVi}, đã học ${progress.first} trên ${progress.second} bài"
        GlassTouchHelper.attachSpring(this)
        addView(SmartVisualCardView(context).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(96), ui.sized(96)).apply { bottomMargin = dp(6) }
            bindSpec("ART:${COVERS[w.id] ?: "book"}", w.emoji, palette.isDark)
        })
        addView(ui.text(w.titleVi, 17.5f, candy.titleInk).apply { maxLines = 2 })
        addView(ui.text("${progress.first}/${progress.second} bài", 14.5f, candy.subInk, bold = false))
        addView(ProgressPillView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(12)).apply { topMargin = dp(5); marginStart = dp(12); marginEnd = dp(12) }
            bind(progress.first, progress.second, candy.badgeBg, palette.isDark)
        })
        setOnClickListener { openWorld(w) }
    }

    private fun renderWorld(w: WorldInfo, palette: GlassThemeEngine.Palette) {
        val lessons = LessonsDatabase.getLessonsInWorld(this, w.id)
        val switch = ui.equalRow(bottom = dp(12))
        listOf("Danh sách" to false, "Đường đi" to true).forEachIndexed { i, (label, path) ->
            switch.addView(ui.text(label, 17f, if (asPath == path) Color.WHITE else palette.textPrimary).apply {
                background = GlassThemeEngine.chipBg(palette, asPath == path, density)
                minimumHeight = dp(54)
                setPadding(dp(8), dp(8), dp(8), dp(12))
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { if (asPath != path) { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); asPath = path; scroll?.scrollTo(0, 0); render() } }
            }, ui.tileLp(isLast = i == 1, gap = dp(10)))
        }
        container.addView(switch)
        if (!asPath) { addLessonRows(container, lessons, palette); return }

        val p = ProfileManager.getActiveProfile()
        val next = lessons.firstOrNull { it.id !in p.completedLessons }?.id
        val path = LessonPath(this, ui)
        ui.addGradually(container, lessons.size, first = 6) { i ->
            val l = lessons[i]
            val done = l.id in p.completedLessons
            path.row(i, LessonPath.Stop(l.id, "${l.title}\n${l.vi}", l.cover, l.emoji, done, l.id == next, p.lessonStars[l.id] ?: if (done) 3 else 0)) { openLesson(it) }
        }
    }

    private fun addLessonRows(host: LinearLayout, lessons: List<LessonSummary>, palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        ui.addGradually(host, lessons.size, first = 8) { i -> LessonRows.lesson(this, ui, lessons[i], i, p, palette) { openLesson(it) } }
    }

    private fun note(message: String, palette: GlassThemeEngine.Palette) = ui.text(message, 16f, palette.textSecondary, bold = false).apply { setPadding(dp(16), dp(24), dp(16), dp(24)) }

    private fun openLesson(lessonId: String) = startActivity(Intent(this, LessonActivity::class.java).putExtra("lesson_id", lessonId))

    private companion object {
        const val KEY_STAGE = "stage"
        const val KEY_WORLD = "world"
        const val KEY_PATH = "path"

        val STAGES = listOf(
            Triple("3-5", "3–5", "Pre-A1"), Triple("5-7", "5–7", "Starters"), Triple("7-10", "7–10", "Movers"), Triple("10-12", "10–12", "Flyers")
        )

        fun stageFor(placement: String, ageGroup: String): String = when {
            STAGES.any { it.first == placement } -> placement
            ageGroup == "4-6" || ageGroup == "3-5" -> "3-5"
            ageGroup == "5-7" -> "5-7"
            ageGroup == "7-10" -> "7-10"
            else -> "10-12"
        }

        /** Mỗi thế giới một tranh, thay cho biểu tượng nhỏ mờ. */
        val COVERS = mapOf(
            "w01" to "blocks", "w02" to "cow", "w03" to "palette", "w04" to "house", "w05" to "bear",
            "w06" to "dinosaur", "w07" to "dolphin", "w08" to "strawberry", "w09" to "bus", "w10" to "rainbow",
            "w11" to "rocket", "w12" to "beaker", "w13" to "classroom", "w14" to "football", "w15" to "earth",
            "w16" to "alarm_clock", "w17" to "plane", "w18" to "supermarket", "w19" to "doctor", "w20" to "friend"
        )
    }
}
