package com.linguaflow.app.ui.main

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.linguaflow.app.core.data.LessonSummary
import com.linguaflow.app.core.model.DictEntry
import com.linguaflow.app.core.model.UserProfile
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.SmartVisualCardView

class LessonRecyclerAdapter(
    private val context: Context,
    private var items: List<LessonSummary>,
    private val profile: UserProfile,
    private val palette: GlassThemeEngine.Palette,
    private val onClickLesson: (String) -> Unit
) : RecyclerView.Adapter<LessonRecyclerAdapter.VH>() {

    private val density = context.resources.displayMetrics.density
    private fun dp(v: Int) = (v * density).toInt()

    class VH(
        val root: LinearLayout,
        val icon: KidsUiIconView,
        val title: TextView,
        val sub: TextView
    ) : RecyclerView.ViewHolder(root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(14))
            layoutParams = RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(9) }
            GlassTouchHelper.attachSpring(this)
        }
        val icon = KidsUiIconView(context).apply { layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(12) } }
        val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        val title = TextView(context).apply { textSize = 15.5f; setTypeface(null, Typeface.BOLD) }
        val sub = TextView(context).apply { textSize = 12.5f }
        col.addView(title); col.addView(sub)
        root.addView(icon); root.addView(col)
        return VH(root, icon, title, sub)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(h: VH, position: Int) {
        val ls = items[position]
        val pct = ProfileManager.getLessonPct(ls.id, profile)
        val stars = profile.lessonStars[ls.id] ?: 0
        val candy = GlassThemeEngine.candyPalette(position, palette.isDark)
        h.root.background = GlassThemeEngine.candyCard(position, palette, density, 18f)
        h.icon.setIcon(if (pct == 100) "star" else "book", candy.badgeBg, Color.WHITE, showBadge = true)
        h.title.text = "#${ls.globalNo} · Đảo ${ls.islandNo} · ${ls.title}"
        h.title.setTextColor(candy.titleInk)
        h.sub.text = "${ls.vi} · ${ls.sceneTheme.titleVi} · $pct%${if (stars > 0) " · ${"★".repeat(stars)}" else ""}"
        h.sub.setTextColor(candy.subInk)
        h.root.setOnClickListener { onClickLesson(ls.id) }
    }
}

class DictRecyclerAdapter(
    private val context: Context,
    private var items: List<DictEntry>,
    private val palette: GlassThemeEngine.Palette,
    private val onSpeak: (String) -> Unit,
    private val onClickEntry: (DictEntry) -> Unit
) : RecyclerView.Adapter<DictRecyclerAdapter.VH>() {

    private val density = context.resources.displayMetrics.density
    private fun dp(v: Int) = (v * density).toInt()

    class VH(
        val root: LinearLayout,
        val art: SmartVisualCardView,
        val title: TextView,
        val sub: TextView,
        val btnSpeak: KidsUiIconView
    ) : RecyclerView.ViewHolder(root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            layoutParams = RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(9) }
            GlassTouchHelper.attachSpring(this)
        }
        val art = SmartVisualCardView(context).apply { layoutParams = LinearLayout.LayoutParams(dp(62), dp(62)) }
        val col = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12); marginEnd = dp(8) }
        }
        val title = TextView(context).apply { textSize = 16f; setTypeface(null, Typeface.BOLD) }
        val sub = TextView(context).apply { textSize = 13f }
        col.addView(title); col.addView(sub)
        val btnSpeak = KidsUiIconView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            setIcon("speaker", Color.parseColor("#2563EB"), Color.WHITE, showBadge = true)
            GlassTouchHelper.attachSpring(this)
        }
        root.addView(art); root.addView(col); root.addView(btnSpeak)
        return VH(root, art, title, sub, btnSpeak)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(h: VH, position: Int) {
        val entry = items[position]
        val candy = GlassThemeEngine.candyPalette(position, palette.isDark)
        h.root.background = GlassThemeEngine.candyCard(position, palette, density, 18f)
        h.art.bind(entry.visualType, entry.visualSpec, entry.emoji, palette.isDark)
        h.title.text = "${entry.en}  ${entry.ipa}"
        h.title.setTextColor(candy.titleInk)
        h.sub.text = "${entry.vi} · ${entry.topic}"
        h.sub.setTextColor(candy.subInk)
        h.btnSpeak.setOnClickListener { onSpeak(entry.en) }
        h.root.setOnClickListener { onClickEntry(entry) }
    }
}
