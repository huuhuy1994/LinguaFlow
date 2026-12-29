package com.linguaflow.app.ui.kids

import com.linguaflow.app.ui.theme.kidsBold
import android.animation.ObjectAnimator
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.PictureNames
import com.linguaflow.app.core.model.VocabItem
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.ArtBitmapCache
import com.linguaflow.app.ui.visual.ConfettiOverlayView
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * LinguaFlow Kids v7.0.1 — Redesigned 2-Player Split-Screen Picture Battle ("Bố Mẹ & Bé Thi"):
 * - 100% kid-friendly vocabulary filtered strictly to lessons (4-6 / 7-10) with REAL 2.5D WebP illustrations!
 *   (Zero adult/abstract words like "headline" or "appointment", zero tiny unreadable badges!)
 * - BOTH sides (Parent rotated 180° on top, Child on bottom) display 4 LARGE 2.5D Picture Cards (2x2)
 *   so even a 4-year-old pre-reader can listen to the English word and race to tap the big picture!
 * - Built-in 1.0s Adult Handicap, gentle wrong-tap shake, crisp Speaker & Slow Turtle buttons, and Confetti Victory!
 */
class SplitBattleActivity : KidsActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var root: LinearLayout
    private var pool: List<VocabItem> = emptyList()
    private var target: VocabItem? = null
    private var options: List<VocabItem> = emptyList()
    private var parentScore = 0
    private var kidScore = 0
    private var round = 1
    private val maxRounds = 8
    private var adultHandicapEnabled = true
    private var parentUnlocked = true
    private var roundLocked = false
    private var roundWinnerSide: Int = 0 // 0=none, 1=kid, 2=parent
    private val kidDismissed = mutableSetOf<String>()
    private val parentDismissed = mutableSetOf<String>()
    private val handler = Handler(Looper.getMainLooper())

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ProfileManager.init(this)
        ArtBitmapCache.preloadPack(this)
        speech = NativeSpeechEngine(this)

        // Strictly use concrete kid-friendly vocabulary that has REAL 2.5D WebP artwork!
        val kidLessons = CurriculumRepository.getAllLessons().filter {
            !it.isAbstractLesson && (it.group == "4-6" || it.group == "7-10")
        }
        // Ưu tiên từ bé đã học để thi cho vui, chưa học đủ thì lấy bài đúng độ tuổi.
        val me = ProfileManager.getActiveProfile()
        val learned = kidLessons.filter { it.id in me.completedLessons }
        val source = if (learned.size >= 3) learned else kidLessons.filter { it.group == me.ageGroup }.ifEmpty { kidLessons }
        val webpOnly = source
            .flatMap { it.vocab }
            .filter { it.visualSpec.startsWith("ART:") && PictureNames.canName(it.visualSpec) }
            .distinctBy { ArtBitmapCache.normalizeKey(it.visualSpec) }

        pool = if (webpOnly.size >= 8) webpOnly else kidLessons.flatMap { it.vocab }.distinctBy { it.en.lowercase() }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
        }
        setContentView(root)
        nextRound()
    }

    override fun onPause() {
        super.onPause()
        speech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        speech.release()
    }

    /** Có đúng thì mới có sao: thắng hoặc hòa được 5, thua được 2, dưới [MIN_RIGHT] câu đúng thì chưa có. */
    private fun battleStars() = if (kidScore < MIN_RIGHT) 0 else if (kidScore >= parentScore) 5 else 2

    /** Bên nào chạm sai thì hết lượt trong câu đó, không chạm lần lượt cho tới khi trúng. */
    private fun revealAndGoOn() {
        if (roundLocked) return
        roundLocked = true
        roundWinnerSide = 0
        target?.let { speech.speakEnglish(it.en) }
        renderBoard()
        round++
        handler.postDelayed({ if (!isFinishing && !isDestroyed) nextRound() }, 1600L)
    }

    private fun nextRound() {
        handler.removeCallbacksAndMessages(null)
        if (round > maxRounds) {
            val p = ProfileManager.getActiveProfile()
            p.starsBank += battleStars()
            if (kidScore >= MIN_RIGHT) ProfileManager.markDailyQuestStep(1)
            ProfileManager.addXp(kidScore * 5)
            ProfileManager.save()
            GlassSoundSynth.play(if (battleStars() > 0) GlassSoundSynth.Kind.FANFARE else GlassSoundSynth.Kind.TICK)
            renderWinner()
            return
        }
        roundLocked = false
        roundWinnerSide = 0
        kidDismissed.clear()
        parentDismissed.clear()

        val picked = pool.shuffled().take(4)
        target = picked.firstOrNull()
        options = picked.shuffled()
        parentUnlocked = !adultHandicapEnabled
        renderBoard()
        target?.let { t ->
            handler.postDelayed({ if (!isFinishing && !isDestroyed) speech.speakEnglish(t.en) }, 160L)
        }

        if (adultHandicapEnabled) {
            handler.postDelayed({
                parentUnlocked = true
                if (!roundLocked && !isFinishing && !isDestroyed) renderBoard()
            }, 1000L)
        }
    }

    private fun handleTap(isKid: Boolean, chosen: VocabItem, tileView: View) {
        if (roundLocked) return
        if (!isKid && !parentUnlocked) return
        if ((if (isKid) kidDismissed else parentDismissed).isNotEmpty()) return
        val ok = chosen.en == target?.en
        if (ok) {
            roundLocked = true
            roundWinnerSide = if (isKid) 1 else 2
            if (isKid) kidScore++ else parentScore++
            GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2)
            renderBoard()
            round++
            handler.postDelayed({ if (!isFinishing && !isDestroyed) nextRound() }, 900L)
        } else {
            val set = if (isKid) kidDismissed else parentDismissed
            set.add(chosen.en)
            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
            ObjectAnimator.ofFloat(tileView, "translationX", 0f, -12f, 12f, -8f, 8f, 0f).setDuration(220L).start()
            tileView.animate().alpha(0.32f).setDuration(180L).start()
            tileView.isEnabled = false
            val at = round
            if (kidDismissed.isNotEmpty() && parentDismissed.isNotEmpty()) handler.postDelayed({ if (!isFinishing && !isDestroyed && at == round) revealAndGoOn() }, 500L)
            else {
                renderBoard()
                // Bên kia có 5 giây để trả lời; bé chơi một mình thì hết giờ sẽ sang câu mới
                handler.postDelayed({ if (!isFinishing && !isDestroyed && at == round) revealAndGoOn() }, 5000L)
            }
        }
    }

    private fun renderBoard() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        root.background = GlassThemeEngine.auroraBackground(palette)
        root.removeAllViews()

        // Responsive picture tile size based on screen height so ALL 8 big 2.5D pictures fit comfortably!
        val screenHdp = resources.displayMetrics.heightPixels / density
        val screenWdp = resources.displayMetrics.widthPixels / density
        val fs = resources.configuration.fontScale
        val byHeight = ((screenHdp - 105f) / 2f - 18f - 21f * fs) / 2f - 32f - 27f * fs
        val byWidth = (screenWdp - 34f) / 2f - 24f
        val artDp = minOf(byHeight, byWidth).toInt().coerceIn(48, 190)

        // TOP HALF: Parent / Sibling (Rotated 180 degrees facing across the phone)
        val topHalf = buildPlayerPanel(isKid = false, artDp = artDp, palette = palette).apply {
            rotation = 180f
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(topHalf)

        // CENTER SHARED CONTROL BAR: Close + Big Target Word + Speaker/Turtle + Score + Handicap
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(10), dp(8), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(10); marginEnd = dp(10)
            }
        }

        center.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(8) }
            setIcon("back", Color.parseColor("#64748B"), Color.WHITE, showBadge = true)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { finish() }
        })

        // Blue Speaker & Green Slow Turtle buttons right in the middle
        center.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(6) }
            setIcon("speaker", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { target?.let { speech.speakEnglish(it.en) } }
        })
        center.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(8) }
            setIcon("turtle", Color.parseColor("#2DBB6F"), Color.WHITE, showBadge = true)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { target?.let { speech.speakSlowTurtle(it.en) } }
        })

        val midCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        midCol.addView(TextView(this).apply {
            text = target?.en ?: ""
            textSize = (target?.en?.length ?: 0).let { if (it > 9) 15f else if (it > 7) 17f else 20f }; kidsBold()
            setTextColor(Color.parseColor(if (palette.isDark) "#7DD3FC" else "#1D4ED8"))
            gravity = Gravity.CENTER; maxLines = 1
        })
        midCol.addView(TextView(this).apply {
            text = "Bé $kidScore - $parentScore Bố/Mẹ"
            textSize = 14.5f; kidsBold()
            setTextColor(palette.textSecondary); gravity = Gravity.CENTER; maxLines = 2
        })
        center.addView(midCol)

        center.addView(TextView(this).apply {
            text = if (adultHandicapEnabled) "Chấp 1s" else "Bằng"
            textSize = 14.5f; kidsBold(); setTextColor(Color.WHITE)
            background = if (adultHandicapEnabled) GlassThemeEngine.warmButton(density, 12f) else GlassThemeEngine.accentButton(palette, density, 12f)
            setPadding(dp(9), dp(7), dp(9), dp(9))
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { adultHandicapEnabled = !adultHandicapEnabled; renderBoard() }
        })
        root.addView(center)

        // BOTTOM HALF: Child (Right-side up)
        val botHalf = buildPlayerPanel(isKid = true, artDp = artDp, palette = palette).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(botHalf)
    }

    private fun buildPlayerPanel(isKid: Boolean, artDp: Int, palette: GlassThemeEngine.Palette): LinearLayout {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }

        val dismissedSet = if (isKid) kidDismissed else parentDismissed
        val bannerText = when {
            roundLocked && ((isKid && roundWinnerSide == 1) || (!isKid && roundWinnerSide == 2)) ->
                if (isKid) "🎉 BÉ NHANH QUÁ! +1 ĐIỂM!" else "👏 BỐ/MẸ NHANH HƠN RỒI!"
            roundLocked && roundWinnerSide == 0 -> "Đáp án đây nhé!"
            dismissedSet.isNotEmpty() -> if (isKid) "Sai mất rồi, chờ câu sau nhé!" else "Bố/Mẹ sai rồi, nhường bé!"
            isKid -> "BÉ NGHE & CHẠM TRANH ĐÚNG!"
            !parentUnlocked -> "Bố/Mẹ chờ bé 1 giây nhé..."
            else -> "BỐ/MẸ CHẠM TRANH ĐÚNG!"
        }
        panel.addView(TextView(this).apply {
            text = bannerText
            textSize = 14.5f; kidsBold()
            setTextColor(if (roundLocked && ((isKid && roundWinnerSide == 1) || (!isKid && roundWinnerSide == 2))) Color.parseColor("#16A34A") else palette.textPrimary)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(6))
        })

        val cardColors = listOf(0, 1, 2, 4) // Sky, Mint, Sunny, Lavender
        var cardIdx = 0

        options.chunked(2).forEach { pair ->
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                }
            }
            pair.forEachIndexed { idx, opt ->
                val cIdx = cardColors[cardIdx++ % cardColors.size]
                val candy = GlassThemeEngine.candyPalette(cIdx, palette.isDark)
                val isTarget = opt.en == target?.en
                val isDismissed = dismissedSet.contains(opt.en)
                val enabled = !roundLocked && dismissedSet.isEmpty() && (isKid || parentUnlocked)

                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    background = when {
                        roundLocked && isTarget -> GlassThemeEngine.greenButton(density, 18f)
                        else -> GlassThemeEngine.candyCard(cIdx, palette, density, 18f)
                    }
                    alpha = when {
                        isDismissed -> 0.32f
                        !roundLocked && dismissedSet.isNotEmpty() -> 0.6f
                        !isKid && !parentUnlocked -> 0.55f
                        else -> 1f
                    }
                    setPadding(dp(8), dp(8), dp(8), dp(10))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (idx == 0 && pair.size == 2) marginEnd = dp(10)
                    }
                    if (enabled) GlassTouchHelper.attachSpring(this)
                }

                // LARGE, crystal-clear 2.5D Storybook Picture!
                tile.addView(SmartVisualCardView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(artDp), dp(artDp)).apply { bottomMargin = dp(4) }
                    bind(opt, palette.isDark)
                })

                // Concise Vietnamese label underneath (turns into "✓ <word>" when won!)
                tile.addView(TextView(this).apply {
                    text = if (roundLocked && isTarget) "✓ ${opt.en}" else opt.vi
                    textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; maxLines = 1
                    setTextColor(if (roundLocked && isTarget) Color.WHITE else candy.titleInk)
                })

                if (enabled) {
                    tile.setOnClickListener { handleTap(isKid, opt, tile) }
                }
                r.addView(tile)
            }
            panel.addView(r)
        }
        return panel
    }

    private fun renderWinner() {
        val palette = GlassThemeEngine.buildPalette(this)
        root.background = GlassThemeEngine.auroraBackground(palette)
        root.removeAllViews()
        root.gravity = Gravity.CENTER
        root.setPadding(dp(20), dp(20), dp(20), dp(20))

        val wrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val confetti = ConfettiOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(380))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = GlassThemeEngine.glassCard(palette, density, 26f)
            setPadding(dp(22), dp(26), dp(22), dp(24))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        }
        card.addView(KidsUiIconView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)).apply { bottomMargin = dp(10) }
            setIcon("trophy", Color.parseColor("#F59E0B"), Color.WHITE, showBadge = true)
        })
        val winMsg = when {
            kidScore < MIN_RIGHT -> "Bé cần đúng ít nhất $MIN_RIGHT câu để có sao. Chơi lại nhé!"
            kidScore > parentScore -> "BÉ CHIẾN THẮNG! Quá siêu luôn! (+${battleStars()} ⭐)"
            kidScore == parentScore -> "HÒA NHAU THẬT VUI! (+${battleStars()} ⭐)"
            else -> "Bố/Mẹ thắng sát nút! Bé cố lên ván sau nhé! (+${battleStars()} ⭐)"
        }
        card.addView(TextView(this).apply { text = winMsg; textSize = 20f; kidsBold(); setTextColor(palette.textPrimary); gravity = Gravity.CENTER })
        card.addView(TextView(this).apply { text = "\nBé: $kidScore điểm   —   Bố/Mẹ: $parentScore điểm\n"; textSize = 16.5f; kidsBold(); setTextColor(palette.textSecondary); gravity = Gravity.CENTER })
        card.addView(TextView(this).apply {
            text = "Đấu thêm ván mới ▶"; textSize = 16.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 18f); setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                parentScore = 0; kidScore = 0; round = 1
                root.gravity = Gravity.NO_GRAVITY; root.setPadding(0, 0, 0, 0)
                nextRound()
            }
        })
        card.addView(TextView(this).apply {
            text = "Quay lại"; textSize = 15f; kidsBold(); gravity = Gravity.CENTER; setTextColor(palette.textPrimary)
            background = GlassThemeEngine.glassCard(palette, density, 16f); setPadding(dp(14), dp(12), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { finish() }
        })
        wrap.addView(card)
        wrap.addView(confetti)
        root.addView(wrap)
        if (battleStars() > 0) confetti.post { confetti.burst() }
    }

    private companion object { const val MIN_RIGHT = 3 }
}
