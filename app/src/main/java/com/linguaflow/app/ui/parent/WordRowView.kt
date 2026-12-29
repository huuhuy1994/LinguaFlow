package com.linguaflow.app.ui.parent

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.AbsListView
import android.widget.LinearLayout
import com.linguaflow.app.core.model.DictEntry
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/** Một hàng trong từ điển. Hàng cuộn khuất được dùng lại cho từ khác, nên cuộn cả trăm nghìn từ vẫn nhẹ. */
@SuppressLint("ViewConstructor")
class WordRowView(
    context: Context,
    private val ui: KidsUi,
    private val palette: GlassThemeEngine.Palette,
    onSpeak: (String) -> Unit,
    onOpen: (DictEntry) -> Unit
) : LinearLayout(context) {

    private var word: DictEntry? = null
    private var color = -1
    private val picture = SmartVisualCardView(context)
    private val title = ui.text("", 18f, Color.BLACK).apply { gravity = Gravity.START; maxLines = 2; ellipsize = TextUtils.TruncateAt.END }
    private val sound = ui.text("", 14.5f, Color.BLACK, bold = false).apply { gravity = Gravity.START; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
    private val meaning = ui.text("", 15.5f, Color.BLACK, bold = false).apply { gravity = Gravity.START; maxLines = 2; ellipsize = TextUtils.TruncateAt.END }
    private val speaker = KidsUiIconView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = AbsListView.LayoutParams(AbsListView.LayoutParams.MATCH_PARENT, AbsListView.LayoutParams.WRAP_CONTENT)
        addView(picture, LayoutParams(ui.dp(66), ui.dp(66)).apply { marginEnd = ui.dp(12) })
        addView(LinearLayout(context).apply {
            orientation = VERTICAL
            addView(title); addView(sound); addView(meaning)
        }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = ui.dp(8) })
        speaker.setIcon("speaker", Color.parseColor("#2563EB"), Color.WHITE, showBadge = true)
        speaker.setOnClickListener { word?.let { onSpeak(it.en) } }
        GlassTouchHelper.attachSpring(speaker)
        addView(speaker, LayoutParams(ui.dp(48), ui.dp(48)))
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { word?.let(onOpen) }
    }

    fun bind(entry: DictEntry?, position: Int) {
        word = entry
        // Danh sách có thể lấy lại hàng này khi hiệu ứng nhấn chưa chạy xong
        animate().cancel(); translationY = 0f; scaleX = 1f; scaleY = 1f
        if (position % COLORS != color) {
            color = position % COLORS
            val candy = GlassThemeEngine.candyPalette(color, palette.isDark)
            background = GlassThemeEngine.candyCard(color, palette, resources.displayMetrics.density, 20f)
            setPadding(ui.dp(10), ui.dp(8), ui.dp(12), ui.dp(13))
            title.setTextColor(candy.titleInk); sound.setTextColor(candy.subInk); meaning.setTextColor(candy.subInk)
        }
        title.text = entry?.en.orEmpty()
        sound.text = entry?.ipa.orEmpty()
        sound.visibility = if (entry?.ipa.isNullOrBlank()) View.GONE else View.VISIBLE
        meaning.text = entry?.vi.orEmpty()
        speaker.contentDescription = "Nghe ${entry?.en.orEmpty()}"
        contentDescription = if (entry == null) null else "${entry.en}, ${entry.vi}"
        if (entry != null) picture.bind(entry, palette.isDark)
    }

    private companion object { const val COLORS = 8 }
}
