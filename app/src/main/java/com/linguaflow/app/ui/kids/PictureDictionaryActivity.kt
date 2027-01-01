package com.linguaflow.app.ui.kids

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.PictureDictionary
import com.linguaflow.app.core.data.PictureGroup
import com.linguaflow.app.core.data.PictureWord
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.core.profile.look
import com.linguaflow.app.ui.common.KidsActivity
import com.linguaflow.app.ui.common.KidsNotice
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.exercise.ExerciseActivity
import com.linguaflow.app.ui.parent.DictionaryActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.ProgressPillView
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * Từ điển tranh của bé: chọn nhóm bằng tranh, chạm tranh nào nghe từ đó, xem to rồi lướt sang từ kế tiếp.
 * Không cần gõ chữ, nên bé chưa biết đọc vẫn dùng được.
 */
class PictureDictionaryActivity : KidsActivity() {
    override val dockMain = listOf("Đố bé!", "Nghe lại")
    override val dockSide = listOf("Đọc chậm")


    private lateinit var speech: NativeSpeechEngine
    private lateinit var ui: KidsUi
    private lateinit var container: LinearLayout
    private var group: PictureGroup? = null
    private var opened = -1
    private var gridScroll = 0

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int) = ui.dp(v)
    private val scroll get() = container.parent as? ScrollView
    private val back = object : OnBackPressedCallback(false) { override fun handleOnBackPressed() = goBack() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        ui = KidsUi(this)
        setContentView(R.layout.activity_scroll_shell)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { goBack() }
        onBackPressedDispatcher.addCallback(this, back)
        group = PictureDictionary.group(savedInstanceState?.getString(KEY_GROUP))
        opened = savedInstanceState?.getInt(KEY_WORD, -1) ?: -1
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_GROUP, group?.id)
        outState.putInt(KEY_WORD, opened)
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }

    private fun goBack() {
        speech.stopSpeaking()
        when {
            opened >= 0 -> { opened = -1; render(); container.post { scroll?.scrollTo(0, gridScroll) } }
            group != null -> { group = null; scroll?.scrollTo(0, 0); render() }
            else -> finish()
        }
    }

    private fun openGroup(g: PictureGroup) {
        GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
        group = g
        opened = -1
        gridScroll = 0
        scroll?.scrollTo(0, 0)
        render()
        speech.speakEnglish(g.titleEn)
    }

    private fun openWord(index: Int) {
        val g = group ?: return
        if (opened < 0) gridScroll = scroll?.scrollY ?: 0
        opened = index
        val w = g.words[index]
        val isNew = PictureProgress.markHeard(this, g.id, w.art)
        render()
        scroll?.scrollTo(0, 0)
        // Nghe tiếng Anh trước, rồi nghĩa tiếng Việt để bé chưa biết đọc cũng hiểu
        speech.speakEnglish(w.en) { if (!isFinishing && !isDestroyed && opened == index) speech.speakKidPromptVi(w.vi) }
        if (isNew && PictureProgress.heard(this, g.id).size == g.words.size) rewardFullGroup(g)
    }

    private fun rewardFullGroup(g: PictureGroup) {
        val p = ProfileManager.getActiveProfile()
        p.starsBank += 5
        ProfileManager.markDailyQuestStep(1)
        ProfileManager.addXp(20)
        ProfileManager.save()
        GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
        KidsNotice.show(this, "Bé đã nghe hết nhóm ${g.titleVi}! +5 ⭐", "ART:treasure")
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val g = group
        back.isEnabled = g != null
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        findViewById<ScenicBackdropView>(R.id.shell_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = g?.titleVi ?: "Từ điển tranh"; setTextColor(palette.textPrimary) }
        container.removeAllViews()
        when {
            g == null -> renderGroups(palette)
            opened in g.words.indices -> renderWord(g, opened, palette)
            else -> renderGrid(g, palette)
        }
    }

    private fun renderGroups(palette: GlassThemeEngine.Palette) {
        val look = ProfileManager.getActiveProfile().look
        container.addView(ui.robotPrompt("Bé muốn xem gì nào?", "${PictureDictionary.totalWords} từ có tranh và tiếng", look, RobotMascotView.Mood.HAPPY, palette) {
            speech.speakKidPromptVi("Bé muốn xem gì nào? Chạm vào tranh nhé!")
        })
        val rows = PictureDictionary.groups.chunked(ui.columns)
        ui.addGradually(container, rows.size + 1, first = 3) { r ->
            // Hàng cuối: lối sang cuốn từ điển đầy đủ, tra được mọi từ
            if (r == rows.size) ui.iconButton("dict", "Tra tất cả các từ", GlassThemeEngine.accentButton(palette, density, 24f), weight = 0f, sp = 20f) {
                startActivity(Intent(this, DictionaryActivity::class.java))
            } else ui.equalRow(bottom = dp(12)).apply {
                rows[r].forEachIndexed { i, g -> addView(groupTile(g, palette), ui.tileLp(isLast = i == ui.columns - 1)) }
                for (i in rows[r].size until ui.columns) addView(ui.emptyTile(isLast = i == ui.columns - 1))
            }
        }
    }

    private fun groupTile(g: PictureGroup, palette: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        val candy = GlassThemeEngine.candyPalette(g.color, palette.isDark)
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        background = GlassThemeEngine.candyCard(g.color, palette, density, 28f)
        setPadding(dp(8), dp(12), dp(8), dp(18))
        contentDescription = "${g.titleVi}, ${g.words.size} từ"
        GlassTouchHelper.attachSpring(this)
        addView(SmartVisualCardView(context).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(104), ui.sized(104)).apply { bottomMargin = dp(6) }
            bindSpec("ART:${g.cover}", "🌟", palette.isDark)
        })
        addView(ui.text(g.titleVi, 18.5f, candy.titleInk).apply { maxLines = 2 })
        addView(ProgressPillView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)).apply { topMargin = dp(6); marginStart = dp(10); marginEnd = dp(10) }
            bind(PictureProgress.heard(context, g.id).size, g.words.size, candy.badgeBg, palette.isDark)
        })
        setOnClickListener { openGroup(g) }
    }

    private fun renderGrid(g: PictureGroup, palette: GlassThemeEngine.Palette) {
        val heard = PictureProgress.heard(this, g.id)
        container.addView(ui.iconButton("start", "Đố bé!", GlassThemeEngine.greenButton(density, 24f), weight = 0f, sp = 21f) {
            startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.PICTURE_HUNT.id).putExtra("picture_group", g.id))
        }.apply { (layoutParams as LinearLayout.LayoutParams).bottomMargin = dp(12) })
        val cols = ui.columns + 1
        val rows = g.words.chunked(cols)
        ui.addGradually(container, rows.size, first = 5, immediately = gridScroll > 0) { r ->
            ui.equalRow(bottom = dp(10)).apply {
                rows[r].forEachIndexed { i, w -> addView(wordTile(w, r * cols + i, w.art in heard, palette), ui.tileLp(isLast = i == cols - 1, gap = dp(9))) }
                for (i in rows[r].size until cols) addView(ui.emptyTile(isLast = i == cols - 1, gap = dp(9)))
            }
        }
    }

    private fun wordTile(w: PictureWord, index: Int, heard: Boolean, palette: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        val color = group?.color ?: 0
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = if (heard) GlassThemeEngine.candyCard(color, palette, density, 20f) else GlassThemeEngine.glassCard(palette, density, 20f)
        setPadding(dp(6), dp(8), dp(6), dp(13))
        contentDescription = "${w.en}, ${w.vi}"
        GlassTouchHelper.attachSpring(this)
        addView(SmartVisualCardView(context).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(92), ui.sized(92))
            bindSpec("ART:${w.art}", "🌟", palette.isDark)
        })
        addView(ui.text(w.en, ui.fitSp(w.en, 16.5f, ui.cellWidth(ui.columns + 1, 9, 18)), palette.textPrimary).apply { maxLines = 2; setPadding(0, dp(4), 0, 0) })
        addView(ui.text(w.vi, 14.5f, palette.textSecondary, bold = false).apply { maxLines = 2 })
        setOnClickListener { openWord(index) }
    }

    private fun renderWord(g: PictureGroup, index: Int, palette: GlassThemeEngine.Palette) {
        val w = g.words[index]
        val size = ui.artSize(330, reservedDp = 470, min = 150)
        container.addView(ui.text("${index + 1} / ${g.words.size}", 17f, palette.textSecondary).apply { setPadding(0, dp(2), 0, dp(6)) })
        container.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette, density, 30f)
            setPadding(dp(14), dp(14), dp(14), dp(20))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
            contentDescription = "Nghe lại ${w.en}"
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { speech.speakEnglish(w.en) }
            addView(SmartVisualCardView(context).apply {
                layoutParams = LinearLayout.LayoutParams(size, size)
                bindSpec("ART:${w.art}", "🌟", palette.isDark)
            })
            addView(ui.text(w.en, ui.fitSp(w.en, if (w.en.length > 13) 32f else 40f, ui.cellWidth(1, 0, 30)), Color.parseColor(if (palette.isDark) "#7DD3FC" else "#1D4ED8")).apply { setPadding(0, dp(8), 0, 0) })
            if (ProfileManager.getActiveProfile().ageGroup != "4-6") addView(ui.text(w.ipa, 17f, palette.textSecondary, bold = false))
            addView(ui.text(w.vi, 23f, palette.textPrimary).apply { setPadding(0, dp(2), 0, 0) })
        })
        val sound = ui.row(bottom = dp(14))
        sound.addView(ui.iconButton("speaker", "Nghe lại", GlassThemeEngine.accentButton(palette, density, 24f)) { speech.speakEnglish(w.en) })
        sound.addView(ui.gap(dp(12)))
        sound.addView(ui.iconButton("turtle", "Đọc chậm", GlassThemeEngine.pinkButton(density, 24f)) { speech.speakSlowTurtle(w.en) })
        container.addView(sound)

        val last = index == g.words.lastIndex
        val nav = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        if (index > 0) nav.addView(navButton("previous", "Từ trước", Gravity.START) { openWord(index - 1) })
        nav.addView(navButton(if (last) "home" else "next", if (last) "Xem cả nhóm" else "Từ sau", Gravity.END) { if (last) goBack() else openWord(index + 1) })
        container.addView(nav)
    }

    private fun navButton(icon: String, label: String, side: Int, onTap: () -> Unit): View = KidsUiIconView(this).apply {
        layoutParams = FrameLayout.LayoutParams(ui.sized(80), ui.sized(80), side)
        setIcon(icon, Color.parseColor("#16A34A"), Color.WHITE, showBadge = true)
        contentDescription = label
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onTap() }
    }

    private companion object {
        const val KEY_GROUP = "group"
        const val KEY_WORD = "word"
    }
}
