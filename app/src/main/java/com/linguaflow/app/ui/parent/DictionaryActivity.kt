package com.linguaflow.app.ui.parent

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.DictionaryDatabase
import com.linguaflow.app.core.data.shortMeaning
import com.linguaflow.app.core.model.DictEntry
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.common.KidsActivity
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.common.StorybookDialog
import com.linguaflow.app.ui.lesson.LessonActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView
import java.util.concurrent.Executors

/**
 * Tra từ Anh – Việt không cần mạng.
 * Danh sách có đủ mọi từ, cuộn tới đâu đọc tới đó; kéo dải chữ bên phải để nhảy tới vần khác.
 */
class DictionaryActivity : KidsActivity() {

    private enum class Tab(val label: String) { PICTURES("Có tranh"), ALL("Tất cả"), SAVED("Đã lưu") }

    private lateinit var speech: NativeSpeechEngine
    private lateinit var ui: KidsUi
    private lateinit var palette: GlassThemeEngine.Palette
    private lateinit var list: ListView
    private lateinit var search: EditText
    private lateinit var clearButton: KidsUiIconView
    private lateinit var tabRow: ViewGroup
    private lateinit var status: TextView
    private lateinit var strip: LetterStripView
    private lateinit var bigLetter: TextView
    private val words = WordAdapter()

    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = ui.dp(v)

    private var total = 0
    private var pictured = IntArray(0)
    private var saved = IntArray(0)
    /** Kết quả của từ đang gõ, null khi ô tìm kiếm trống. */
    private var hits: IntArray? = null
    private var tab = Tab.PICTURES
    /** Trang bé đang xem trước khi gõ chữ, để xóa chữ đi thì quay về đúng chỗ. */
    private var tabBeforeSearch = Tab.PICTURES
    private var ready = false
    @Volatile private var searchTurn = 0
    private val letterStarts = HashMap<Char, Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this); ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        ui = KidsUi(this)
        palette = GlassThemeEngine.buildPalette(this)
        setContentView(R.layout.activity_scroll_shell)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<ScenicBackdropView>(R.id.shell_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply {
            setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
            GlassTouchHelper.attachSpring(this); setOnClickListener { finish() }
        }
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Từ điển Anh – Việt"; setTextColor(palette.textPrimary) }
        // Danh sách trăm nghìn từ tự cuộn lấy, nên thay hẳn khung cuộn chung
        val shell = findViewById<LinearLayout>(R.id.shell_root)
        shell.removeView(findViewById<View>(R.id.shell_container).parent as View)
        shell.addView(body().apply { addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ -> fitTopBar(bottom - top) } }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        load()
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() {
        super.onDestroy()
        main.removeCallbacksAndMessages(null); worker.shutdownNow(); speech.release()
    }

    /** Máy nhỏ mở bàn phím thì cất thanh tiêu đề đi, nhường chỗ cho kết quả. */
    private fun fitTopBar(bodyHeight: Int) {
        val bar = findViewById<View>(R.id.shell_top_bar)
        val hide = if (bar.visibility == View.VISIBLE) bodyHeight in 1 until dp(330) else bodyHeight < dp(430)
        val wanted = if (hide) View.GONE else View.VISIBLE
        if (bar.visibility != wanted) main.post { bar.visibility = wanted }
    }

    private fun body(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val side = ui.sidePadding(12, 720)
        setPadding(side, dp(4), side, 0)
        addView(searchBox())
        tabRow = ui.equalRow(bottom = dp(8))
        addView(tabRow)
        status = ui.text("Đang mở từ điển…", 15f, palette.textSecondary, bold = false).apply {
            gravity = Gravity.START; setPadding(dp(6), 0, dp(6), dp(7))
        }
        addView(status)
        addView(FrameLayout(context).apply {
            // Dựng dải chữ và ô chữ lớn trước: ListView gọi onScroll ngay lúc gắn bộ nghe
            strip = LetterStripView(context, palette.isDark) { letter, touching -> jumpTo(letter, touching) }.apply { visibility = View.GONE }
            bigLetter = ui.text("", 54f, Color.WHITE).apply {
                background = GlassThemeEngine.accentButton(palette, density, 26f)
                visibility = View.GONE
            }
            list = ListView(context).apply {
                divider = ColorDrawable(Color.TRANSPARENT); dividerHeight = dp(9)
                selector = ColorDrawable(Color.TRANSPARENT); cacheColorHint = Color.TRANSPARENT
                isVerticalScrollBarEnabled = false
                clipToPadding = false
                adapter = words
                setOnScrollListener(object : AbsListView.OnScrollListener {
                    override fun onScrollStateChanged(view: AbsListView, state: Int) {
                        if (state == AbsListView.OnScrollListener.SCROLL_STATE_TOUCH_SCROLL) hideKeyboard()
                    }
                    override fun onScroll(view: AbsListView, first: Int, visible: Int, count: Int) {
                        if (strip.visibility == View.VISIBLE && bigLetter.visibility != View.VISIBLE) words.getItem(first)?.let { strip.current = LetterStripView.of(it.en) }
                    }
                })
            }
            addView(list, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            addView(strip, FrameLayout.LayoutParams(dp(STRIP), FrameLayout.LayoutParams.MATCH_PARENT, Gravity.END).apply { bottomMargin = dp(6) })
            addView(bigLetter, FrameLayout.LayoutParams(dp(112), dp(104), Gravity.CENTER))
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
    }

    private fun searchBox(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = GlassThemeEngine.glassCard(palette, density, 18f)
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        search = EditText(context).apply {
            hint = "Gõ từ: rabbit, cầu vồng…"
            textSize = 17f; setSingleLine(true); background = null
            setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            setPadding(dp(16), dp(13), dp(8), dp(17))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) = onQuery()
            })
        }
        addView(search, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        clearButton = KidsUiIconView(context).apply {
            setIcon("close", Color.parseColor("#94A3B8"), Color.WHITE, showBadge = true)
            contentDescription = "Xóa chữ đang tìm"
            visibility = View.GONE
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { search.setText("") }
        }
        addView(clearButton, LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(8); bottomMargin = dp(4) })
    }

    /** Mở từ điển ở luồng nền: lần đầu sau khi cài, máy phải bung dữ liệu nên có thể mất một, hai giây. */
    private fun load() {
        renderTabs()
        inBackground({
            val n = DictionaryDatabase.getTotalWordCount(this)
            Triple(n, DictionaryDatabase.picturedIds(this), savedIds())
        }) { (n, withPicture, kept) ->
            total = n; pictured = withPicture; saved = kept; ready = true
            findViewById<TextView>(R.id.shell_title).text = "Từ điển ${number(total)} từ"
            if (query().isBlank()) show(fromTop = true) else onQuery()
            // Lập danh mục tìm kiếm ngay trong lúc bé đang xem, để gõ chữ là có kết quả
            if (!worker.isShutdown) worker.execute { try { DictionaryDatabase.prepareIndex(this) } catch (_: Throwable) {} }
        }
    }

    private fun <T> inBackground(work: () -> T, done: (T) -> Unit) {
        if (worker.isShutdown) return
        worker.execute {
            val result = try { work() } catch (_: Throwable) { null } ?: return@execute
            main.post { if (!isFinishing && !isDestroyed) done(result) }
        }
    }

    private fun savedIds(): IntArray =
        ProfileManager.getActiveProfile().savedDictWords.toList().mapNotNull { DictionaryDatabase.exactId(this, it) }.distinct().sorted().toIntArray()

    private fun query() = search.text.toString().trim()
    private fun number(n: Int) = KidsUi.number(n)

    private fun onQuery() {
        val typed = query()
        clearButton.visibility = if (search.text.isNullOrEmpty()) View.GONE else View.VISIBLE
        val turn = ++searchTurn
        main.removeCallbacks(searchLater)
        if (typed.isEmpty()) {
            if (hits != null) { hits = null; tab = tabBeforeSearch; if (ready) show(fromTop = true) }
            return
        }
        // Vừa gõ chữ đầu tiên là muốn tra từ, nên tìm trong cả cuốn. Vẫn bấm "Có tranh" hay "Đã lưu" để lọc lại được.
        if (hits == null) { tabBeforeSearch = tab; tab = Tab.ALL; hits = IntArray(0) }
        searchLater = Runnable {
            inBackground({ if (turn == searchTurn) DictionaryDatabase.search(this, typed) else null }) { found ->
                if (turn == searchTurn && found != null) {
                    hits = found
                    // Trang đang lọc không có từ này mà cả cuốn thì có: chuyển sang "Tất cả" luôn
                    if (found.isNotEmpty() && idsOf(tab)?.isEmpty() == true) tab = Tab.ALL
                    show(fromTop = true)
                }
            }
        }
        main.postDelayed(searchLater, TYPING_PAUSE_MS)
    }

    private var searchLater = Runnable {}

    /** Id các từ của một trang; null nghĩa là toàn bộ từ điển theo thứ tự. */
    private fun idsOf(t: Tab): IntArray? {
        val found = hits
        return when (t) {
            Tab.ALL -> found
            Tab.PICTURES -> if (found == null) pictured else pictured.toHashSet().let { set -> found.filter { it in set }.toIntArray() }
            Tab.SAVED -> if (found == null) saved else saved.toHashSet().let { set -> found.filter { it in set }.toIntArray() }
        }
    }

    private fun show(fromTop: Boolean) {
        val ids = idsOf(tab)
        words.show(ids)
        if (fromTop) list.setSelection(0)
        renderTabs()
        val count = ids?.size ?: total
        val searching = hits != null
        status.text = when {
            tab == Tab.SAVED && count == 0 && !searching -> "Chưa lưu từ nào. Chạm vào một từ rồi bấm “Lưu để ôn” nhé!"
            count == 0 && tab == Tab.ALL -> "Không tìm thấy từ này. Thử gõ từ khác nhé!"
            count == 0 -> "Trang này không có từ đang tìm. Bấm “Tất cả” để xem thêm."
            searching -> "Tìm thấy ${number(count)} từ"
            tab == Tab.ALL -> "Đủ ${number(count)} từ, xếp từ A đến Z"
            tab == Tab.PICTURES -> "${number(count)} từ có tranh, xếp từ A đến Z"
            else -> "${number(count)} từ đã lưu để ôn"
        }
        val lettered = !searching && tab != Tab.SAVED && count > 60
        strip.visibility = if (lettered) View.VISIBLE else View.GONE
        list.setPadding(0, 0, if (lettered) dp(STRIP + 4) else 0, dp(18))
        letterStarts.clear()
    }

    private fun renderTabs() {
        tabRow.removeAllViews()
        Tab.entries.forEachIndexed { i, t ->
            val on = t == tab
            val count = if (!ready) "" else "\n" + number(idsOf(t)?.size ?: total)
            tabRow.addView(ui.text(t.label + count, 15.5f, if (on) Color.WHITE else palette.textPrimary).apply {
                background = GlassThemeEngine.chipBg(palette, on, density)
                minimumHeight = dp(54); maxLines = 2
                setPadding(dp(4), dp(6), dp(4), dp(11))
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { if (tab != t) { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); tab = t; if (ready) show(fromTop = true) else renderTabs() } }
            }, ui.tileLp(isLast = i == Tab.entries.lastIndex, gap = dp(8)))
        }
    }

    private fun jumpTo(letter: Char, touching: Boolean) {
        if (!touching) { bigLetter.visibility = View.GONE; return }
        hideKeyboard()
        bigLetter.text = letter.toString(); bigLetter.visibility = View.VISIBLE
        val at = letterStarts.getOrPut(letter) {
            val start = DictionaryDatabase.letterStart(this, letter)
            val ids = idsOf(tab)
            if (ids == null) start else java.util.Arrays.binarySearch(ids, start + 1).let { if (it < 0) -it - 1 else it }
        }
        if (words.count > 0) list.setSelection(at.coerceIn(0, words.count - 1))
    }

    private fun hideKeyboard() {
        if (!search.hasFocus()) return
        search.clearFocus()
        (getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.hideSoftInputFromWindow(search.windowToken, 0)
    }

    /** Đọc từ điển theo từng trang nhỏ quanh chỗ đang xem. */
    private inner class WordAdapter : BaseAdapter() {
        private var ids: IntArray? = IntArray(0)
        private val pages = LruCache<Int, List<DictEntry>>(12)

        fun show(newIds: IntArray?) { ids = newIds; pages.evictAll(); notifyDataSetChanged() }

        override fun getCount(): Int = ids?.size ?: total
        override fun getItemId(position: Int): Long = (ids?.get(position) ?: (position + 1)).toLong()

        override fun getItem(position: Int): DictEntry? {
            if (position !in 0 until count) return null
            val page = position / PAGE
            val rows = pages.get(page) ?: run {
                val from = page * PAGE
                val size = minOf(PAGE, count - from)
                val pageIds = ids?.copyOfRange(from, from + size) ?: IntArray(size) { from + it + 1 }
                DictionaryDatabase.entries(this@DictionaryActivity, pageIds).also { pages.put(page, it) }
            }
            return rows.getOrNull(position - page * PAGE)
        }

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val row = convertView as? WordRowView
                ?: WordRowView(this@DictionaryActivity, ui, palette, onSpeak = { speech.speakEnglish(it) }) { hideKeyboard(); showDetail(it) }
            row.bind(getItem(position), position)
            return row
        }
    }

    private fun showDetail(entry: DictEntry) {
        val p = ProfileManager.getActiveProfile()
        p.lookedUpWords.add(entry.en); ProfileManager.checkBadges(p); ProfileManager.save()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(4), dp(6), dp(4), dp(4)) }
        // Nút nghe nằm cạnh tranh, để máy nhỏ không phải cuộn mới thấy
        box.addView(ui.row().apply {
            addView(SmartVisualCardView(context).apply { layoutParams = LinearLayout.LayoutParams(dp(150), dp(150)); bind(entry, palette.isDark) })
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(16) }
                addView(soundButton("speaker", "Nghe", "#2563EB") { speech.speakEnglish(entry.en) }.apply { (layoutParams as LinearLayout.LayoutParams).bottomMargin = dp(14) })
                addView(soundButton("turtle", "Đọc chậm", "#16A34A") { speech.speakSlowTurtle(entry.en) })
            })
        })
        kindCaption(entry)?.let { box.addView(ui.text(it, 14.5f, palette.textSecondary, bold = false).apply { setPadding(0, dp(4), 0, 0) }) }
        box.addView(ui.text(entry.en, 27f, palette.textPrimary).apply { setPadding(0, dp(8), 0, 0) })
        if (entry.ipa.isNotBlank()) box.addView(ui.text(entry.ipa, 16f, palette.textSecondary, bold = false))
        box.addView(ui.text(entry.vi, 18f, palette.textPrimary, bold = false).apply { setPadding(0, dp(2), 0, 0) })
        if (entry.exampleEn.isNotBlank()) box.addView(ui.text("“${entry.exampleEn}”\n${entry.exampleVi}", 15f, palette.textSecondary, bold = false).apply { setPadding(0, dp(12), 0, 0) })
        speech.speakEnglish(entry.en)
        val isSaved = p.savedDictWords.contains(entry.en)
        StorybookDialog.showCustom(
            this, entry.topic.ifBlank { "Từ điển" }, "dict", "#8B5CF6", box,
            primaryLabel = if (isSaved) "Bỏ lưu" else "Lưu để ôn",
            neutralLabel = if (entry.lessonId.isNotBlank()) "Mở bài học có từ này" else null,
            onNeutral = if (entry.lessonId.isNotBlank()) ({ startActivity(Intent(this, LessonActivity::class.java).putExtra("lesson_id", entry.lessonId)) }) else null
        ) {
            if (isSaved) p.savedDictWords.remove(entry.en)
            else {
                p.savedDictWords.add(entry.en)
                ProfileManager.enrollWordToSrs(VocabItem(entry.en, entry.ipa, shortMeaning(entry.vi), entry.emoji.ifBlank { "📘" }, visualType = entry.visualType, visualSpec = entry.visualSpec), entry.exampleEn)
            }
            ProfileManager.save()
            inBackground({ savedIds() }) { saved = it; if (tab == Tab.SAVED) show(fromTop = false) else renderTabs() }
        }
    }

    /** Tranh mượn của từ cùng loại thì nói rõ, để bé không nhầm "beagle" với mọi chú chó. */
    private fun kindCaption(entry: DictEntry): String? {
        if (!entry.visualSpec.startsWith("KIN:")) return null
        val name = entry.visualSpec.removePrefix("KIN:").replace('_', ' ')
        val meaning = DictionaryDatabase.findExactWord(this, name)?.vi?.let { shortMeaning(it) }
        return "Tranh cùng loại: $name" + if (meaning.isNullOrBlank()) "" else " ($meaning)"
    }

    private fun soundButton(icon: String, label: String, color: String, onTap: () -> Unit) = KidsUiIconView(this).apply {
        layoutParams = LinearLayout.LayoutParams(dp(56), dp(56))
        setIcon(icon, Color.parseColor(color), Color.WHITE, showBadge = true)
        contentDescription = label
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { onTap() }
    }

    private companion object {
        const val PAGE = 40
        const val STRIP = 30
        const val TYPING_PAUSE_MS = 140L
    }
}
