package com.linguaflow.app.ui.kids

import com.linguaflow.app.ui.common.KidsNotice
import com.linguaflow.app.ui.theme.kidsBold
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.graphics.Color
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.KidsTopicCatalog
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.ConfettiOverlayView
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * LinguaFlow Kids v7.1 — Sunny Pet Garden, Robot Wardrobe & Real 2.5D Sticker Album (Matching Sketch 2!)
 */
class StickerWardrobeActivity : KidsActivity() {
    override val dockMain = listOf("Dán hình kể chuyện")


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
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        val topBar = findViewById<LinearLayout>(R.id.shell_top_bar)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Vườn thú cưng"; setTextColor(palette.textPrimary) }
        topBar.findViewWithTag<TextView>("top_star_pill")?.let { topBar.removeView(it) }
        topBar.addView(TextView(this).apply {
            tag = "top_star_pill"
            text = "⭐ ${p.starsBank} · ${p.petXp} XP"
            textSize = 14.5f; kidsBold(); setTextColor(GlassThemeEngine.candyPalette(2, palette.isDark).titleInk)
            background = GlassThemeEngine.candyCard(2, palette, density, 14f)
            setPadding(dp(10), dp(5), dp(10), dp(6))
        })

        container.removeAllViews()

        val pets = listOf(
            Triple("cloud_cat", "Mèo Mây", "ART:cat"),
            Triple("moon_rabbit", "Thỏ Trăng", "ART:rabbit"),
            Triple("green_dino", "Khủng Long", "ART:dinosaur")
        )
        val curPet = pets.firstOrNull { it.first == p.selectedPetId } ?: pets.first()

        // 1. Sunny Pastel Pet Garden Hero (Robot Lingua + Active 2.5D Pet Side-by-Side!)
        val gardenWrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        val confetti = ConfettiOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(240))
        }
        val gardenCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.candyCard(1, palette, density, 24f)
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        }

        val evoStageIdx = ProfileManager.petStage(p.petXp)
        val petArtSpec = if (evoStageIdx == 0) "ART:easter_egg" else curPet.third
        val petArtSize = when (evoStageIdx) {
            0 -> dp(80)
            1 -> dp(88)
            2 -> dp(104)
            else -> dp(116)
        }

        // Lush 2.5D Painted Pet Garden Lawn Stage (`bg_pet_garden.webp` with trees, wooden fence & treasure chest!)
        val scenicStage = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(224)).apply { bottomMargin = dp(10) }
        }
        scenicStage.addView(ScenicBackdropView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setScenic("bg_pet_garden", cornerRadiusDp = 22f, isDark = palette.isDark)
        })
        val stageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(12), dp(12), dp(22))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        val robot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(112), dp(124)).apply { marginEnd = dp(14) }
            setAccessory(p.equippedAccessory)
            setRobotColor(p.robotColorId)
            setShowPedestal(false)
            setMood(RobotMascotView.Mood.HAPPY)
        }
        val petArt = SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(petArtSize, petArtSize)
            setCircle()
            bindSpec(petArtSpec, "🐱", false)
        }
        robot.setOnClickListener { robot.bounceCheer(); GlassSoundSynth.play(GlassSoundSynth.Kind.POP) }
        petArt.setOnClickListener { bounce(petArt); GlassSoundSynth.play(GlassSoundSynth.Kind.POP) }
        stageRow.addView(robot); stageRow.addView(petArt)
        scenicStage.addView(stageRow)
        gardenCard.addView(scenicStage)

        val gardenCandy = GlassThemeEngine.candyPalette(1, palette.isDark)
        gardenCard.addView(TextView(this).apply {
            text = "${curPet.second} · ${ProfileManager.petEvolutionStage(p.petXp)}"
            textSize = 17.5f; kidsBold(); setTextColor(gardenCandy.titleInk); gravity = Gravity.CENTER
        })
        gardenCard.addView(TextView(this).apply {
            text = "⭐ ${p.starsBank} sao vàng   ·   ${p.petXp} XP"
            textSize = 14.5f; kidsBold(); setTextColor(Color.parseColor("#D97706")); gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, dp(8))
        })

        // 4-Stage Visual Pet Evolution Bar (Trứng Thần -> Bé Sơ Sinh -> Bạn Đồng Hành -> Siêu Thú Cưng 👑)
        val evoRow = com.linguaflow.app.ui.common.EqualRow(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        val stages = listOf(
            Triple(0, ProfileManager.PET_STAGES[0], "ART:easter_egg"),
            Triple(1, ProfileManager.PET_STAGES[1], curPet.third),
            Triple(2, ProfileManager.PET_STAGES[2], curPet.third),
            Triple(3, ProfileManager.PET_STAGES[3], curPet.third)
        )
        stages.forEachIndexed { idx, (stIdx, stLbl, stArt) ->
            val reached = evoStageIdx >= stIdx
            val isCur = evoStageIdx == stIdx
            val stBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = if (isCur) GlassThemeEngine.greenButton(density, 14f)
                else if (reached) GlassThemeEngine.candyCard(2, palette, density, 14f)
                else GlassThemeEngine.glassCard(palette, density, 14f)
                alpha = if (reached) 1f else 0.50f
                setPadding(dp(4), dp(6), dp(4), dp(7))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 3) marginEnd = dp(5) }
            }
            stBox.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)); bindSpec(stArt, "🥚", palette.isDark) })
            stBox.addView(TextView(this).apply {
                text = stLbl; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; maxLines = 2
                setTextColor(if (isCur) Color.WHITE else palette.textPrimary)
                setPadding(0, dp(2), 0, 0)
            })
            evoRow.addView(stBox)
            if (idx < 3) {
                evoRow.addView(TextView(this).apply {
                    text = "→"; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER
                    setTextColor(Color.parseColor("#64748B"))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        marginEnd = dp(3)
                    }
                })
            }
        }
        gardenCard.addView(evoRow)

        // Pet Switcher Chips (Unclipped Vietnamese names!)
        val petRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        pets.forEachIndexed { idx, (pid, pname, _) ->
            val sel = p.selectedPetId == pid
            petRow.addView(TextView(this).apply {
                text = pname; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density)
                setPadding(dp(6), dp(9), dp(6), dp(11))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 2) marginEnd = dp(6) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { p.selectedPetId = pid; ProfileManager.save(); GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); postRender() }
            })
        }
        gardenCard.addView(petRow)

        // 3 Vibrant Food & Toy Reward Cards (Matching Sketch 2: Sữa 5⭐ · Bánh cá 8⭐ · Vương miện 15⭐!)
        val treatRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        data class Treat(val art: String, val label: String, val cost: Int, val xp: Int, val cIdx: Int, val unlockCrown: Boolean = false)
        val treats = listOf(
            Treat("ART:milk", "Sữa tươi", 5, 25, 0),
            Treat("ART:fish", "Bánh cá", 8, 45, 2),
            Treat("ART:crown", "Vương miện", 15, 100, 3, unlockCrown = true)
        )
        treats.forEachIndexed { idx, tr ->
            val tc = GlassThemeEngine.candyPalette(tr.cIdx, palette.isDark)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = GlassThemeEngine.candyCard(tr.cIdx, palette, density, 18f)
                setPadding(dp(6), dp(10), dp(6), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 2) marginEnd = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (p.starsBank < tr.cost) {
                        GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                        KidsNotice.show(this@StickerWardrobeActivity, "Cần ${tr.cost} ⭐, bé có ${p.starsBank} ⭐. Học thêm một bài nhé!")
                        return@setOnClickListener
                    }
                    p.starsBank -= tr.cost
                    p.petXp += tr.xp
                    if (tr.unlockCrown) {
                        p.unlockedAccessories.add("crown")
                        p.equippedAccessory = "crown"
                    }
                    ProfileManager.save()
                    confetti.burst()
                    GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
                    KidsNotice.show(this@StickerWardrobeActivity, "${curPet.second} thích ${tr.label} lắm!", "ART:happy")
                    postRender()
                }
            }
            card.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(58), dp(58)); bindSpec(tr.art, "⭐", palette.isDark) })
            card.addView(TextView(this).apply { text = tr.label; textSize = 14.5f; kidsBold(); setTextColor(tc.titleInk); gravity = Gravity.CENTER; setPadding(0, dp(4), 0, dp(4)) })
            card.addView(TextView(this).apply {
                text = "${tr.cost} ⭐"; textSize = 14.5f; kidsBold(); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                background = GlassThemeEngine.greenButton(density, 10f); setPadding(dp(10), dp(4), dp(10), dp(5))
            })
            treatRow.addView(card)
        }
        gardenCard.addView(treatRow)

        gardenWrap.addView(gardenCard)
        gardenWrap.addView(confetti)
        container.addView(gardenWrap)

        // Launch Creative Sticker Scene Storyteller!
        container.addView(TextView(this).apply {
            text = "Dán hình kể chuyện"
            textSize = 16f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.pinkButton(density, 20f)
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                startActivity(Intent(this@StickerWardrobeActivity, StickerSceneActivity::class.java))
            }
        })

        // 2. Robot 3D Porcelain Color Customizer + 3D Accessories
        val wardCard = makeCard(palette)
        wardCard.addView(makeTitle("Tủ đồ của Lingua", palette, 16.5f))
        wardCard.addView(makeSub("Chạm một màu để đổi màu cho Lingua", palette, 14.5f))

        val colorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8); bottomMargin = dp(10) }
        }
        val robotColors = listOf(
            Triple("sky_white", "Trắng Sứ", 0),
            Triple("cotton_pink", "Hồng Kẹo", 3),
            Triple("mint_aqua", "Xanh Bạc Hà", 1),
            Triple("honey_gold", "Vàng Ong", 2)
        )
        robotColors.forEachIndexed { idx, (cid, cname, cIdx) ->
            val sel = p.robotColorId == cid
            colorRow.addView(TextView(this).apply {
                text = if (sel) "✓ $cname" else cname
                textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; maxLines = 2
                setTextColor(if (sel) Color.WHITE else GlassThemeEngine.candyPalette(cIdx, palette.isDark).titleInk)
                background = if (sel) GlassThemeEngine.greenButton(density, 14f) else GlassThemeEngine.candyCard(cIdx, palette, density, 14f)
                setPadding(dp(4), dp(8), dp(4), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < 3) marginEnd = dp(5) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    p.robotColorId = cid; ProfileManager.save()
                    GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                    postRender()
                }
            })
        }
        wardCard.addView(colorRow)
        CurriculumRepository.accessories.forEach { acc ->
            val unlocked = p.unlockedAccessories.contains(acc.id)
            val equipped = p.equippedAccessory == acc.id
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = GlassThemeEngine.glassCard(palette, density, 16f); setPadding(dp(12), dp(10), dp(12), dp(12))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            }
            // Xem trước chính robot đang mặc món đồ, bé nhìn là biết chọn gì
            row.addView(RobotMascotView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(72), dp(76)).apply { marginEnd = dp(10) }
                setShowPedestal(false); setRobotColor(p.robotColorId); setAccessory(acc.id); setStill()
            })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(makeTitle(acc.nameVi, palette, 15f))
            col.addView(makeSub(acc.description, palette, 14.5f))
            row.addView(col)
            row.addView(TextView(this).apply {
                text = when {
                    equipped -> "✓ Đang mặc"
                    unlocked -> "Mặc ngay"
                    else -> "${acc.starCost} ⭐"
                }
                textSize = 14.5f; kidsBold()
                setTextColor(if (equipped || !unlocked) Color.WHITE else palette.textPrimary)
                background = when {
                    equipped -> GlassThemeEngine.greenButton(density, 12f)
                    unlocked -> GlassThemeEngine.glassCard(palette, density, 12f)
                    else -> GlassThemeEngine.accentButton(palette, density, 12f)
                }
                setPadding(dp(12), dp(8), dp(12), dp(10))
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    val (ok, msg) = ProfileManager.unlockOrEquipAccessory(acc.id)
                    GlassSoundSynth.play(if (ok) GlassSoundSynth.Kind.BADGE else GlassSoundSynth.Kind.WRONG)
                    KidsNotice.show(this@StickerWardrobeActivity, msg, if (ok) "ART:crown" else "ART:star")
                    postRender()
                }
            })
            wardCard.addView(row)
        }
        container.addView(wardCard)

        // 3. Real 2.5D Storybook Sticker Album (120 Kids Lessons!)
        val albumCard = makeCard(palette)
        val kidLessons = KidsTopicCatalog.clusters.flatMap { it.lessonIds }.distinct().mapNotNull { CurriculumRepository.getLesson(it) }
        val unlockedCount = kidLessons.count { p.unlockedStickers.contains(it.id) || p.completedLessons.contains(it.id) }
        albumCard.addView(makeTitle("Nhãn dán của bé: $unlockedCount trên ${kidLessons.size}", palette, 16.5f))
        albumCard.addView(makeSub("Học xong một bài là được thêm một nhãn dán", palette, 14.5f))

        kidLessons.chunked(3).forEach { rowItems ->
            val r = com.linguaflow.app.ui.common.EqualRow(this).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            }
            rowItems.forEachIndexed { cIdx, l ->
                val got = p.unlockedStickers.contains(l.id) || p.completedLessons.contains(l.id)
                val firstV = l.vocab.firstOrNull()
                val slot = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    background = if (got) GlassThemeEngine.candyCard(2, palette, density, 14f) else GlassThemeEngine.glassCard(palette, density, 14f)
                    setPadding(dp(4), dp(8), dp(4), dp(8))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (cIdx < 2) marginEnd = dp(8) }
                }
                if (got && firstV != null) {
                    slot.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(76), dp(76)); bind(firstV, palette.isDark) })
                } else {
                    // Chưa có thì vẫn hé tranh mờ sau ổ khóa, để bé biết học bài nào sẽ được nhãn dán gì
                    slot.addView(FrameLayout(this).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(76), dp(76))
                        if (firstV != null) addView(SmartVisualCardView(this@StickerWardrobeActivity).apply {
                            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                            alpha = 0.30f
                            bind(firstV, palette.isDark)
                        })
                        addView(KidsUiIconView(this@StickerWardrobeActivity).apply {
                            layoutParams = FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER)
                            setIcon("lock", Color.parseColor("#94A3B8"), Color.WHITE, true)
                        })
                    })
                }
                slot.addView(TextView(this).apply {
                    text = l.vi.replace("–", " – "); textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; maxLines = 5
                    setTextColor(if (got) palette.textPrimary else palette.textSecondary)
                    setPadding(0, dp(3), 0, 0)
                })
                r.addView(slot)
            }
            // Pad incomplete final row
            repeat(3 - rowItems.size) { r.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) }) }
            albumCard.addView(r)
        }
        container.addView(albumCard)
    }

    private fun bounce(v: View) {
        val sx = ObjectAnimator.ofFloat(v, "scaleX", 1f, 1.12f, 1f).setDuration(240L)
        val sy = ObjectAnimator.ofFloat(v, "scaleY", 1f, 1.12f, 1f).setDuration(240L)
        AnimatorSet().apply { playTogether(sx, sy); start() }
    }

    private fun makeCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 22f); setPadding(dp(16), dp(14), dp(16), dp(16))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; kidsBold(); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary) }
}
