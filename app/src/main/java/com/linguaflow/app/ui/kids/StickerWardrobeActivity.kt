package com.linguaflow.app.ui.kids

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.RobotMascotView

class StickerWardrobeActivity : AppCompatActivity() {

    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ProfileManager.init(this)
        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        render()
    }

    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        rootLayout.background = GlassThemeEngine.auroraBackground(palette)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { text = "🤖 Tủ đồ Robot & Sổ Sticker"; setTextColor(palette.textPrimary) }

        container.removeAllViews()

        // 1. Live Robot Showcase
        val previewCard = makeCard(palette).apply { gravity = Gravity.CENTER_HORIZONTAL }
        val robot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(136), dp(148))
            setAccessory(p.equippedAccessory)
        }
        robot.setOnClickListener { robot.bounceCheer(); GlassSoundSynth.play(GlassSoundSynth.Kind.POP) }
        previewCard.addView(robot)
        previewCard.addView(makeTitle("⭐ Kho sao của bé: ${p.starsBank} sao vàng", palette, 18f).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(2)) })
        previewCard.addView(makeSub("Hoàn thành bài học & trò chơi để nhận thêm sao mở đồ cho Robot Lingua nhé!", palette, 13f).apply { gravity = Gravity.CENTER })
        container.addView(previewCard)

        val petCard = makeCard(palette)
        val pets = listOf(Triple("cloud_cat", "☁️🐱 Mèo Mây", "Thích nghe bé đọc từ"), Triple("moon_rabbit", "🌙🐰 Thỏ Trăng", "Mê nhất Bubble Pop"), Triple("green_dino", "🌿🦖 Khủng Long Xanh", "Chinh phục 1.000 bài"))
        val curPet = pets.firstOrNull { it.first == p.selectedPetId } ?: pets.first()
        petCard.addView(makeTitle("🐾 Thú cưng đồng hành: ${curPet.second}", palette, 16.5f))
        petCard.addView(makeSub("Trạng thái: ${ProfileManager.petEvolutionStage(p.petXp)} · Kinh nghiệm: ${p.petXp} XP", palette, 13.5f))
        val petRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) } }
        pets.forEachIndexed { idx, (pid, pname, _) ->
            val sel = p.selectedPetId == pid
            petRow.addView(TextView(this).apply {
                text = pname.substringBefore(" ") + "\n" + pname.substringAfter(" ").take(9); textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else palette.textPrimary); background = GlassThemeEngine.chipBg(palette, sel, density); setPadding(dp(6), dp(8), dp(6), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 2) marginEnd = dp(6) }
                setOnClickListener { p.selectedPetId = pid; ProfileManager.save(); postRender() }
            })
        }
        petCard.addView(petRow)
        petCard.addView(TextView(this).apply {
            text = "🍎 Cho thú cưng ăn & tiến hóa (-3 ⭐ → +20 XP)"; textSize = 14f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 14f); setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
            setOnClickListener { val (ok, msg) = ProfileManager.feedVirtualPet(3); GlassSoundSynth.play(if (ok) GlassSoundSynth.Kind.FANFARE else GlassSoundSynth.Kind.WRONG); Toast.makeText(this@StickerWardrobeActivity, msg, Toast.LENGTH_SHORT).show(); postRender() }
        })
        container.addView(petCard)

        // 2. Wardrobe Accessories
        val wardCard = makeCard(palette)
        wardCard.addView(makeTitle("👒 Tủ phụ kiện cho Robot Lingua", palette, 16.5f))
        CurriculumRepository.accessories.forEach { acc ->
            val unlocked = p.unlockedAccessories.contains(acc.id)
            val equipped = p.equippedAccessory == acc.id
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            }
            row.addView(TextView(this).apply { text = acc.emoji; textSize = 28f; setPadding(0, 0, dp(10), 0) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(makeTitle(acc.nameVi, palette, 15f))
            col.addView(makeSub(acc.description, palette, 12.5f))
            row.addView(col)
            row.addView(TextView(this).apply {
                text = when {
                    equipped -> "✓ Đang mặc"
                    unlocked -> "Mặc ngay"
                    else -> "Mở (${acc.starCost} ⭐)"
                }
                textSize = 12.5f; setTypeface(null, Typeface.BOLD)
                setTextColor(if (equipped || !unlocked) Color.WHITE else palette.textPrimary)
                background = when {
                    equipped -> GlassThemeEngine.greenButton(density, 12f)
                    unlocked -> GlassThemeEngine.glassCard(palette, density, 12f)
                    else -> GlassThemeEngine.accentButton(palette, density, 12f)
                }
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setOnClickListener {
                    val (ok, msg) = ProfileManager.unlockOrEquipAccessory(acc.id)
                    GlassSoundSynth.play(if (ok) GlassSoundSynth.Kind.BADGE else GlassSoundSynth.Kind.WRONG)
                    Toast.makeText(this@StickerWardrobeActivity, msg, Toast.LENGTH_SHORT).show()
                    postRender()
                }
            })
            wardCard.addView(row)
        }
        container.addView(wardCard)

        // 3. 110-Lesson Sticker Album
        val albumCard = makeCard(palette)
        val allLessons = CurriculumRepository.getAllLessons()
        albumCard.addView(makeTitle("🏷️ Sổ Dán Hình của bé (${p.unlockedStickers.size}/${allLessons.size})", palette, 16.5f))
        albumCard.addView(makeSub("Hoàn thành đủ 4 mục tiêu mỗi bài học để mở khóa nhãn dán sáng màu!", palette, 12.5f))

        allLessons.chunked(5).forEach { rowItems ->
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            }
            rowItems.forEach { l ->
                val got = p.unlockedStickers.contains(l.id)
                r.addView(TextView(this).apply {
                    text = if (got) "${l.emoji}\n${l.title.take(6)}" else "🔒\n#${l.no}"
                    textSize = if (got) 13f else 11.5f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD)
                    setTextColor(if (got) palette.textPrimary else palette.textSecondary)
                    alpha = if (got) 1f else 0.45f
                    background = GlassThemeEngine.glassCard(palette, density, 12f); setPadding(dp(4), dp(8), dp(4), dp(8))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(4) }
                })
            }
            albumCard.addView(r)
        }
        container.addView(albumCard)
    }

    private fun makeCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 20f); setPadding(dp(16), dp(14), dp(16), dp(14))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTypeface(null, Typeface.BOLD); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary) }
}
