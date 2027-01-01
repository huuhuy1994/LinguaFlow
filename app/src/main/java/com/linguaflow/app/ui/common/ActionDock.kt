package com.linguaflow.app.ui.common

import android.app.Activity
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.ToyCardDrawable
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.KidsUiIconView

/**
 * Thanh nút nổi ở đáy màn hình, nằm sát ngón tay bé: nút quay lại, việc chính màu nổi, và một hòn bi cho việc phụ.
 *
 * Mỗi màn hình vẫn dựng nút của mình trong nội dung như cũ; thanh này tìm nút theo tên rồi nhấc xuống đáy,
 * nên việc nút làm gì không đổi.
 */
internal class ActionDock(
    private val activity: Activity, private val frame: FrameLayout, private val container: ViewGroup,
    private val mains: List<String>, private val sides: List<String>, private val home: Boolean, private val onBack: () -> Unit
) : ViewTreeObserver.OnPreDrawListener, ViewGroup.OnHierarchyChangeListener {
    private val ui = KidsUi(activity)
    private val row = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; clipChildren = false; clipToPadding = false; visibility = View.GONE }
    private val pill = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private val back = KidsUiIconView(activity)
    private var main: View? = null
    private var side: View? = null
    private var homes = HashMap<View, ViewGroup>()
    private var busy = false
    private var dirty = true
    private var inset = 0
    private val scroll = container.parent as? ScrollView
    private val basePad = scroll?.paddingBottom ?: 0

    init {
        val p = ui.dp(6)
        pill.setPadding(p, p, p, p)
        pill.addView(back, LinearLayout.LayoutParams(ui.dp(50), ui.dp(54)))
        back.contentDescription = "Quay lại"
        back.setOnClickListener { onBack() }
        row.addView(pill, LinearLayout.LayoutParams(0, ui.dp(66), 1f))
        frame.addView(row, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        if (home) {
            val go = TextView(activity).apply {
                text = "Về màn hình của bé"; setTextColor(Color.WHITE); kidsBold(); contentDescription = text
                background = GlassThemeEngine.accentButton(GlassThemeEngine.buildPalette(activity), resources.displayMetrics.density)
                setOnClickListener { activity.startActivity(android.content.Intent(activity, com.linguaflow.app.ui.main.MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)) }
            }
            main = go; homes[go] = pill; dressMain(go); pill.addView(go)
        }
        container.setOnHierarchyChangeListener(this)
        container.viewTreeObserver.addOnPreDrawListener(this)
        frame.setOnApplyWindowInsetsListener { v, i ->
            @Suppress("DEPRECATION")
            inset = i.systemWindowInsetBottom
            place(); v.onApplyWindowInsets(i)
        }
    }

    private fun place() {
        val s = ui.sidePadding(14, 560)
        row.setPadding(s, 0, s, inset + ui.dp(12))
    }

    override fun onChildViewAdded(parent: View?, child: View?) { dirty = true }

    /** Nội dung vừa bị dựng lại thì nút đã nhấc xuống thuộc về nội dung cũ, phải bỏ. */
    override fun onChildViewRemoved(parent: View?, child: View?) {
        dirty = true
        if (busy) return
        for (v in listOfNotNull(main, side)) if (!(home && v === main) && (parent === container || homes[v] === parent)) drop(v)
    }

    private fun drop(v: View) {
        homes.remove(v)
        (v.parent as? ViewGroup)?.removeView(v)
        if (main === v) main = null
        if (side === v) side = null
    }

    override fun onPreDraw(): Boolean {
        if (!container.isAttachedToWindow) return true
        val newMain = find(mains)
        val newSide = find(sides)
        if (newMain != null) { main?.let(::drop); main = newMain; lift(newMain); dressMain(newMain); pill.addView(newMain) }
        if (newSide != null) { side?.let(::drop); side = newSide; lift(newSide); dressSide(newSide); row.addView(newSide) }
        // Nơi dựng nút đã biến mất khỏi màn hình thì nút cũng hết tác dụng
        for (v in listOfNotNull(main, side)) if (homes[v]?.isAttachedToWindow == false) drop(v)
        val show = main != null
        if (show != (row.visibility == View.VISIBLE)) {
            row.visibility = if (show) View.VISIBLE else View.GONE
            scroll?.let { it.setPadding(it.paddingLeft, it.paddingTop, it.paddingRight, if (show) basePad + ui.dp(76) else basePad) }
            place()
        }
        if (show && dirty) {
            dirty = false
            val palette = GlassThemeEngine.buildPalette(activity)
            pill.background = GlassThemeEngine.glassCard(palette, activity.resources.displayMetrics.density, 99f)
            back.setIcon("back", Color.TRANSPARENT, palette.textPrimary, showBadge = false)
        }
        return newMain == null && newSide == null
    }

    /** Tên đứng trước trong danh sách được ưu tiên. */
    private fun find(names: List<String>): View? {
        for (n in names) search(container, n)?.let { return it }
        return null
    }

    private fun label(v: View): String = ((v as? TextView)?.text ?: v.contentDescription ?: "").toString()

    private fun search(g: ViewGroup, name: String): View? {
        for (i in 0 until g.childCount) {
            val v = g.getChildAt(i)
            if (v.visibility != View.VISIBLE) continue
            if (v.hasOnClickListeners() && label(v).startsWith(name)) return v
            if (v is ViewGroup) search(v, name)?.let { return it }
        }
        return null
    }

    private fun lift(v: View) {
        val home = v.parent as ViewGroup
        busy = true
        homes[v] = home
        home.removeView(v)
        busy = false
        if (home !== container) home.setOnHierarchyChangeListener(this)
        // Hàng chỉ còn trống thì ẩn đi, không để lại khoảng hở
        if (home !== container && (0 until home.childCount).none { home.getChildAt(it).visibility == View.VISIBLE }) home.visibility = View.GONE
        dirty = true
    }

    private fun dressMain(v: View) {
        (v.background as? ToyCardDrawable)?.let { v.background = it.round() }
        v.layoutParams = LinearLayout.LayoutParams(0, ui.dp(54), 1f)
        v.minimumHeight = 0
        v.setPadding(ui.dp(14), 0, ui.dp(14), 0)
        if (v is TextView) { v.textSize = 18f; v.maxLines = 1; v.ellipsize = android.text.TextUtils.TruncateAt.END; v.gravity = Gravity.CENTER; v.minHeight = 0 }
        else if (v is LinearLayout) v.orientation = LinearLayout.HORIZONTAL
    }

    private fun dressSide(v: View) {
        val palette = GlassThemeEngine.buildPalette(activity)
        val ink = GlassThemeEngine.lensInk(palette)
        v.background = GlassThemeEngine.glassCard(palette, activity.resources.displayMetrics.density, 99f)
        v.layoutParams = LinearLayout.LayoutParams(ui.dp(66), ui.dp(66)).apply { marginStart = ui.dp(10) }
        v.minimumHeight = 0
        v.setPadding(ui.dp(3), ui.dp(9), ui.dp(3), ui.dp(8))
        if (v is TextView) { v.textSize = 11.5f; v.maxLines = 2; v.minHeight = 0; v.gravity = Gravity.CENTER; v.setTextColor(ink) }
        if (v is LinearLayout) {
            v.orientation = LinearLayout.VERTICAL; v.gravity = Gravity.CENTER
            for (i in 0 until v.childCount) when (val c = v.getChildAt(i)) {
                is KidsUiIconView -> { c.recolor(ink); c.layoutParams = LinearLayout.LayoutParams(ui.dp(26), ui.dp(26)) }
                is TextView -> { c.textSize = 10.5f; c.setTextColor(ink); c.maxLines = 1 }
            }
        }
    }
}
