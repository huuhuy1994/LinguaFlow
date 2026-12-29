package com.linguaflow.app.ui.common

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.profile.UserProfileLook
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.SpeechBubbleDrawable
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.RobotMascotView

/**
 * Các mảnh ghép giao diện dùng chung, cùng một quy tắc cho trẻ em:
 * nút cao từ 60dp, chữ từ 15sp, luôn có hình đi kèm chữ và lời nhắc nào cũng nghe được.
 */
class KidsUi(private val context: Context) {

    companion object {
        /** Viết số kiểu Việt Nam: 102.694. Không phụ thuộc ngôn ngữ của máy. */
        fun number(n: Int): String = "%,d".format(java.util.Locale.US, n).replace(',', '.')
    }

    private val metrics = context.resources.displayMetrics
    private val density = metrics.density
    private val widthDp = metrics.widthPixels / density
    private val heightDp = metrics.heightPixels / density

    /** Tỉ lệ phóng theo cỡ máy: máy nhỏ thu lại để không phải cuộn, máy tính bảng phóng to cho đầy màn hình. */
    val scale: Float = minOf(widthDp / 400f, heightDp / 800f).coerceIn(0.78f, 1.55f)

    /** Số cột cho lưới ô lớn: điện thoại 2 cột, máy tính bảng 3 hoặc 4 cột. */
    val columns: Int = when { widthDp >= 840f -> 4; widthDp >= 600f -> 3; else -> 2 }

    fun dp(v: Int): Int = (v * density).toInt()
    fun dp(v: Float): Int = (v * density).toInt()
    fun sized(v: Int): Int = (v * density * scale).toInt()

    /** Trên máy tính bảng, chừa hai bên để nội dung không bị kéo dài hết màn hình. */
    fun sidePadding(base: Int = 14, maxContentDp: Int = 640): Int = maxOf(dp(base), ((widthDp - maxContentDp) / 2f * density).toInt())

    /** Cỡ tranh lớn nhất mà vẫn còn đủ chỗ cho [reservedDp] nội dung khác trên cùng màn hình. */
    fun artSize(want: Int, reservedDp: Int, min: Int = 130): Int = minOf(sized(want), dp((heightDp - reservedDp).toInt().coerceAtLeast(min)))

    fun row(gravity: Int = Gravity.CENTER, bottom: Int = 0): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        this.gravity = gravity
        clipChildren = false
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = bottom }
    }

    /** Hàng các ô cao bằng nhau. Ô con để chiều cao WRAP_CONTENT, khoảng cách dùng [tileLp]. */
    fun equalRow(bottom: Int = 0): EqualRow = EqualRow(context).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = bottom }
    }

    fun tileLp(isLast: Boolean, gap: Int = dp(12)) = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (!isLast) marginEnd = gap }

    /** Ô trống giữ chỗ để hàng cuối thiếu ô vẫn thẳng cột. */
    fun emptyTile(isLast: Boolean, gap: Int = dp(12)): View = View(context).apply { layoutParams = tileLp(isLast, gap); visibility = View.INVISIBLE }

    /**
     * Danh sách dài thì dựng vài hàng đầu trước rồi thêm dần, để màn hình mở ra ngay, không khựng vì phải nạp hết tranh.
     * Nếu [host] bị xóa để vẽ lại thì tự dừng. Khi đang cuộn dở thì dựng hết ngay, để bé quay lại đúng chỗ cũ.
     */
    fun addGradually(host: ViewGroup, count: Int, first: Int, perStep: Int = 2, immediately: Boolean = false, make: (Int) -> View) {
        val base = host.childCount
        var next = 0
        var parent: Any? = host
        while (parent is View && parent !is ScrollView) parent = parent.parent
        val atOnce = immediately || ((parent as? ScrollView)?.scrollY ?: 0) > 0
        var last: View? = null
        fun add() { last = make(next++).also { host.addView(it) } }
        while (next < count && (atOnce || next < first)) add()
        fun step() {
            // Hàng vừa thêm không còn ở đây nghĩa là màn hình đã được vẽ lại với nội dung khác
            if (next >= count || host.childCount != base + next || last?.let { it.parent !== host } == true) return
            repeat(perStep) { if (next < count) add() }
            host.post { step() }
        }
        if (next < count) host.post { step() }
    }

    fun gap(w: Int, h: Int = 1): View = View(context).apply { layoutParams = LinearLayout.LayoutParams(w, h) }

    /** Bề rộng dành cho chữ trong một ô, khi chia nội dung thành [cols] cột cách nhau [gapDp], mỗi ô bớt [insetDp] cho lề. */
    fun cellWidth(cols: Int, gapDp: Int, insetDp: Int, outerDp: Int = 0): Int =
        (metrics.widthPixels - 2 * sidePadding(12, 720) - dp(outerDp) - dp(gapDp) * (cols - 1)) / cols - dp(insetDp)

    /** Cỡ chữ (sp) để từ dài nhất trong [value] nằm gọn trong [room] điểm ảnh, không bị bẻ đôi như "microsco-pe". */
    fun fitSp(value: String, sp: Float, room: Int): Float {
        val paint = android.text.TextPaint().apply {
            typeface = com.linguaflow.app.ui.theme.KidsFonts.bold(context)
            textSize = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, sp, metrics)
        }
        val longest = value.split(' ', '\n').maxOf { paint.measureText(it) }
        return if (longest <= room) sp else (sp * room / longest * 0.97f).coerceAtLeast(10f)
    }

    fun text(value: String, sp: Float, color: Int, bold: Boolean = true): TextView = TextView(context).apply {
        text = value
        textSize = sp
        if (bold) kidsBold()
        setTextColor(color)
        gravity = Gravity.CENTER
    }

    /** Nút to có hình + chữ. [weight] > 0 khi đặt nhiều nút trên một hàng. */
    fun iconButton(icon: String, label: String, background: Drawable, weight: Float = 1f, sp: Float = 17f, onTap: () -> Unit): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            this.background = background
            minimumHeight = dp(60)
            setPadding(dp(12), dp(8), dp(14), dp(12))
            layoutParams = if (weight > 0f) LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
            else LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            contentDescription = label
            addView(KidsUiIconView(context).apply {
                layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply { marginEnd = dp(8) }
                setIcon(icon, Color.TRANSPARENT, Color.WHITE, showBadge = false)
            })
            addView(TextView(context).apply { text = label; textSize = sp; kidsBold(); setTextColor(Color.WHITE); maxLines = 1 })
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onTap() }
        }

    fun bigButton(label: String, background: Drawable, textColor: Int = Color.WHITE, sp: Float = 21f, onTap: () -> Unit): TextView = TextView(context).apply {
        text = label
        textSize = sp
        kidsBold()
        gravity = Gravity.CENTER
        setTextColor(textColor)
        this.background = background
        minimumHeight = dp(66)
        setPadding(dp(18), dp(10), dp(18), dp(14))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        GlassTouchHelper.attachSpring(this)
        setOnClickListener { onTap() }
    }

    /**
     * Robot Lingua đọc đề bài. Bé chưa biết chữ chỉ cần chạm vào bong bóng để nghe lại.
     */
    fun robotPrompt(
        prompt: String,
        sub: String,
        look: UserProfileLook,
        mood: RobotMascotView.Mood,
        palette: GlassThemeEngine.Palette,
        onHear: () -> Unit
    ): LinearLayout = row(Gravity.CENTER_VERTICAL, bottom = dp(10)).apply {
        val bot = RobotMascotView(context).apply {
            layoutParams = LinearLayout.LayoutParams(sized(84), sized(92)).apply { marginEnd = dp(4) }
            setAccessory(look.accessory)
            setRobotColor(look.color)
            setShowPedestal(false)
            setMood(mood)
        }
        addView(bot)
        val bubble = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = SpeechBubbleDrawable(
                if (palette.isDark) Color.parseColor("#21476B") else Color.WHITE,
                if (palette.isDark) Color.parseColor("#5EEAD4") else Color.parseColor("#93C5FD"),
                20f * density, tailOnLeft = true
            )
            setPadding(dp(24), dp(10), dp(10), dp(10))
            minimumHeight = dp(68)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            GlassTouchHelper.attachSpring(this)
            contentDescription = prompt
            setOnClickListener { bot.bounceCheer(); onHear() }
        }
        val col = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        col.addView(TextView(context).apply { text = prompt; textSize = 18.5f; kidsBold(); setTextColor(palette.textPrimary) })
        if (sub.isNotBlank()) col.addView(TextView(context).apply { text = sub; textSize = 15f; setTextColor(palette.textSecondary) })
        bubble.addView(col)
        bubble.addView(KidsUiIconView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { marginStart = dp(6) }
            setIcon("speaker", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        })
        addView(bubble)
    }
}
