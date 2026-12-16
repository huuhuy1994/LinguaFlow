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
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.DictionaryDatabase
import com.linguaflow.app.core.model.DictEntry
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.common.StorybookDialog
import com.linguaflow.app.ui.lesson.LessonActivity
import com.linguaflow.app.ui.main.DictRecyclerAdapter
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.SmartVisualCardView

class DictionaryActivity : AppCompatActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var dictSearchQuery = ""
    private var dictKidsTierOnly = false
    private var dictSavedOnly = false

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this); ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        render()
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }
    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        val totalWords = DictionaryDatabase.getTotalWordCount(this) + p.customCards.size

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { text = "Từ điển ${"%,d".format(totalWords)} từ"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val searchCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        searchCard.addView(TextView(this).apply { text = "Tra cứu Anh ↔ Việt (100% Ngoại tuyến FTS4)"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary) })
        val etDict = EditText(this).apply {
            hint = "Nhập từ tiếng Anh hoặc tiếng Việt (vd: rabbit, cầu vồng)..."
            setText(dictSearchQuery); setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            setPadding(dp(14), dp(11), dp(14), dp(11)); background = GlassThemeEngine.glassCard(palette, density, 14f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        }
        etDict.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { dictSearchQuery = s?.toString().orEmpty(); renderResults(palette) }
        })
        searchCard.addView(etDict)

        val filterRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) } }
        filterRow.addView(makeChipBtn(if (dictKidsTierOnly) "Chỉ từ có tranh" else "Toàn bộ 100K+", dictKidsTierOnly, palette) { dictKidsTierOnly = !dictKidsTierOnly; postRender() })
        filterRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        filterRow.addView(makeChipBtn("Đã lưu (${p.savedDictWords.size})", dictSavedOnly, palette) { dictSavedOnly = !dictSavedOnly; postRender() })
        searchCard.addView(filterRow)
        container.addView(searchCard)

        container.addView(LinearLayout(this).apply { id = R.id.dynamic_dict_list; orientation = LinearLayout.VERTICAL })
        renderResults(palette)
    }

    private fun renderResults(palette: GlassThemeEngine.Palette) {
        val host = container.findViewById<LinearLayout>(R.id.dynamic_dict_list) ?: return
        host.removeAllViews()
        val p = ProfileManager.getActiveProfile()
        var results = DictionaryDatabase.search(this, dictSearchQuery, "", dictKidsTierOnly, limit = 50)
        if (dictSavedOnly) results = results.filter { p.savedDictWords.contains(it.en) }
        if (results.isEmpty()) {
            host.addView(TextView(this).apply {
                text = "Không tìm thấy từ phù hợp. Thử nhập từ khác nhé!"
                textSize = 14.5f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER; setPadding(dp(16), dp(20), dp(16), dp(20))
            }); return
        }
        host.addView(RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@DictionaryActivity)
            isNestedScrollingEnabled = false
            adapter = DictRecyclerAdapter(this@DictionaryActivity, results, palette,
                onSpeak = { speech.speakEnglish(it) },
                onClickEntry = { showDetail(it, palette) }
            )
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        })
    }

    private fun showDetail(entry: DictEntry, palette: GlassThemeEngine.Palette) {
        val p = ProfileManager.getActiveProfile()
        p.lookedUpWords.add(entry.en); ProfileManager.checkBadges(p); ProfileManager.save()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(4), dp(6), dp(4), dp(4)) }
        box.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(136), dp(136)); bind(entry.visualType, entry.visualSpec, entry.emoji, palette.isDark) })
        box.addView(TextView(this).apply { text = "${entry.en}  ${entry.ipa}"; textSize = 21f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(2)) })
        box.addView(TextView(this).apply { text = entry.vi; textSize = 17f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER })
        if (entry.exampleEn.isNotBlank()) box.addView(TextView(this).apply { text = "\n“${entry.exampleEn}”\n${entry.exampleVi}"; textSize = 13.5f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER })
        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0) }
        btnRow.addView(KidsUiIconView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply { marginEnd = dp(14) }; setIcon("speaker", Color.parseColor("#2563EB"), Color.WHITE, true); GlassTouchHelper.attachSpring(this); setOnClickListener { speech.speakEnglish(entry.en) } })
        btnRow.addView(KidsUiIconView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)); setIcon("turtle", Color.parseColor("#16A34A"), Color.WHITE, true); GlassTouchHelper.attachSpring(this); setOnClickListener { speech.speakSlowTurtle(entry.en) } })
        box.addView(btnRow)
        val saved = p.savedDictWords.contains(entry.en)
        StorybookDialog.showCustom(
            this, entry.topic.ifBlank { "Từ điển 2.5D" }, "dict", "#8B5CF6", box,
            primaryLabel = if (saved) "Bỏ lưu" else "Lưu & Thêm SRS",
            neutralLabel = if (entry.lessonId.isNotBlank()) "Mở bài học chứa từ này" else null,
            onNeutral = if (entry.lessonId.isNotBlank()) ({ startActivity(Intent(this, LessonActivity::class.java).putExtra("lesson_id", entry.lessonId)) }) else null
        ) {
            if (saved) p.savedDictWords.remove(entry.en)
            else { p.savedDictWords.add(entry.en); ProfileManager.enrollWordToSrs(VocabItem(entry.en, entry.ipa, entry.vi, entry.emoji, visualType = entry.visualType, visualSpec = entry.visualSpec), entry.exampleEn) }
            ProfileManager.save(); postRender()
        }
    }

    private fun makeChipBtn(label: String, sel: Boolean, p: GlassThemeEngine.Palette, onClick: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
        setTextColor(if (sel) Color.WHITE else p.textPrimary); background = GlassThemeEngine.chipBg(p, sel, density)
        setPadding(dp(10), dp(10), dp(10), dp(12)); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        GlassTouchHelper.attachSpring(this); setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
}
