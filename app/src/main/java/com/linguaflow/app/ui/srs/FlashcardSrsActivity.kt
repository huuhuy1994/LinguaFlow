package com.linguaflow.app.ui.srs

import com.linguaflow.app.ui.theme.kidsBold
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.engine.SrsSm2Engine
import com.linguaflow.app.core.model.SrsCard
import com.linguaflow.app.core.model.VisualType
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.ArtBitmapCache
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.SmartVisualCardView

class FlashcardSrsActivity : KidsActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var queue = mutableListOf<SrsCard>()
    private var flipped = false
    private var reviewedCount = 0

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this); ProfileManager.init(this); speech = NativeSpeechEngine(this)

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }

        val p = ProfileManager.getActiveProfile()
        if (p.srsDeck.isEmpty()) {
            CurriculumRepository.getLessonsByGroup(p.ageGroup).take(3).forEach { ProfileManager.enrollLessonVocabToSrs(it) }
        }
        // Auto-migrate any stale saved v2/v3 SrsCard visuals to our crisp v5.1 2.5D WebP / ART illustrations!
        var migrated = false
        for ((k, c) in p.srsDeck.entries.toList()) {
            val fresh = resolveUpgradedCard(c)
            if (fresh != c) { p.srsDeck[k] = fresh; migrated = true }
        }
        if (migrated) ProfileManager.save()

        val due = SrsSm2Engine.getDueCards(p.srsDeck.values)
        queue = (if (due.isNotEmpty()) due else p.srsDeck.values.shuffled().take(10)).toMutableList()
        render()
    }

    private fun resolveUpgradedCard(c: SrsCard): SrsCard {
        if (ArtBitmapCache.hasWebp(c.word)) {
            return c.copy(visualType = VisualType.DIRECT, visualSpec = "ART:${c.word.trim().lowercase()}")
        }
        val dictHit = CurriculumRepository.findDictWord(c.word)
        if (dictHit != null && dictHit.visualSpec != c.visualSpec) {
            return c.copy(visualType = dictHit.visualType, visualSpec = dictHit.visualSpec)
        }
        if (c.visualType == VisualType.DIRECT && !c.visualSpec.startsWith("ART:")) {
            return c.copy(visualSpec = "ART:${c.word.trim().lowercase()}")
        }
        return c
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }
    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Thẻ ôn tập"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        if (queue.isEmpty()) {
            val doneCard = makeCard(palette).apply { gravity = Gravity.CENTER_HORIZONTAL }
            doneCard.addView(KidsUiIconView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)); setIcon("trophy", Color.parseColor("#F59E0B"), Color.WHITE, true) })
            doneCard.addView(makeTitle("Xuất sắc! Bé đã ôn hết thẻ hôm nay!", palette, 20f).apply { gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(4)) })
            doneCard.addView(makeSub("Đã ôn $reviewedCount thẻ. Ứng dụng sẽ tự nhắc ôn lại đúng lúc sắp quên.", palette, 14f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(14)) })
            doneCard.addView(makeBtn("Về trang chủ", GlassThemeEngine.accentButton(palette, density, 14f), Color.WHITE) { finish() }.apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            })
            container.addView(doneCard)
            return
        }

        val card = queue.first()
        container.addView(makeSub("Còn ${queue.size} thẻ. Chạm vào thẻ để lật", palette, 14f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(10)) })

        val flashCard = makeCard(palette).apply {
            gravity = Gravity.CENTER
            minimumHeight = dp(300)
            cameraDistance = 8000f * density
        }
        if (!flipped) {
            flashCard.addView(SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(156), dp(156)).apply { bottomMargin = dp(14) }
                bind(card.visualType, card.visualSpec, card.emoji, palette.isDark)
            })
            flashCard.addView(makeTitle(card.word, palette, 30f).apply { gravity = Gravity.CENTER })
            if (card.ipa.isNotBlank()) flashCard.addView(makeSub(card.ipa, palette, 16f).apply { gravity = Gravity.CENTER })
            flashCard.addView(makeSub("\nChạm vào thẻ để lật xem nghĩa tiếng Việt", palette, 14.5f).apply { gravity = Gravity.CENTER })
        } else {
            flashCard.addView(SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(96), dp(96)).apply { bottomMargin = dp(8) }
                bind(card.visualType, card.visualSpec, card.emoji, palette.isDark)
            })
            flashCard.addView(makeTitle(card.word, palette, 22f).apply { gravity = Gravity.CENTER })
            flashCard.addView(makeTitle(card.vi, palette, 26f).apply { gravity = Gravity.CENTER; setTextColor(palette.accentStart); setPadding(0, dp(6), 0, dp(8)) })
            if (card.exampleEn.isNotBlank()) flashCard.addView(makeSub("Ví dụ: ${card.exampleEn}", palette, 14.5f).apply { gravity = Gravity.CENTER })
            flashCard.addView(makeSub("\nLặp lại: ${card.repetitions} lần · Chu kỳ hiện tại: ${card.intervalDays} ngày", palette, 14.5f).apply { gravity = Gravity.CENTER })
        }

        flashCard.setOnClickListener {
            GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
            val half1 = ObjectAnimator.ofFloat(flashCard, "rotationY", 0f, 90f).setDuration(150L)
            half1.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    flipped = !flipped
                    if (!flipped) speech.speakEnglish(card.word)
                    render()
                }
            })
            half1.start()
        }
        container.addView(flashCard)

        // Crisp Blue Speaker & Green Turtle Audio Buttons
        val audioRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) } }
        audioRow.addView(makeIconActionBtn("speaker", "Nghe chuẩn", GlassThemeEngine.accentButton(palette, density, 14f)) { speech.speakEnglish(card.word) })
        audioRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(10), 1) })
        audioRow.addView(makeIconActionBtn("turtle", "Đọc chậm", GlassThemeEngine.pinkButton(density, 14f)) { speech.speakSlowTurtle(card.word) })
        container.addView(audioRow)

        if (flipped) {
            val rateRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            SrsSm2Engine.Rating.entries.forEachIndexed { idx, rating ->
                val intervalTxt = SrsSm2Engine.previewIntervalLabel(card, rating)
                val bg = when (rating) {
                    SrsSm2Engine.Rating.AGAIN -> GlassThemeEngine.warmButton(density, 12f)
                    SrsSm2Engine.Rating.HARD -> GlassThemeEngine.glassCard(palette, density, 12f)
                    SrsSm2Engine.Rating.GOOD -> GlassThemeEngine.accentButton(palette, density, 12f)
                    SrsSm2Engine.Rating.EASY -> GlassThemeEngine.greenButton(density, 12f)
                }
                val txtC = if (rating == SrsSm2Engine.Rating.HARD) palette.textPrimary else Color.WHITE
                val btn = makeBtn("${rating.labelVi}\n($intervalTxt)", bg, txtC) {
                    // Bé bấm đôi: lần bấm thứ hai rơi vào thẻ đã chấm xong, bỏ qua
                    if (queue.firstOrNull() !== card) return@makeBtn
                    val updated = SrsSm2Engine.review(card, rating)
                    val p = ProfileManager.getActiveProfile()
                    p.srsDeck[card.word.lowercase()] = updated
                    queue.removeAt(0)
                    if (rating == SrsSm2Engine.Rating.AGAIN) {
                        queue.add(updated); GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                    } else {
                        reviewedCount++
                        ProfileManager.addXp(8); ProfileManager.markDailyQuestStep(1); ProfileManager.recordSkillProgress(vocab = 2)
                        GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2)
                    }
                    ProfileManager.save(); flipped = false; postRender()
                }
                if (idx < 3) (btn.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(6)
                rateRow.addView(btn)
            }
            container.addView(rateRow)
        }
    }

    private fun makeIconActionBtn(icon: String, label: String, bg: android.graphics.drawable.Drawable, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = bg; setPadding(dp(10), dp(11), dp(12), dp(13))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        GlassTouchHelper.attachSpring(this)
        addView(KidsUiIconView(this@FlashcardSrsActivity).apply { layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(8) }; setIcon(icon, Color.TRANSPARENT, Color.WHITE, false) })
        addView(TextView(this@FlashcardSrsActivity).apply { text = label; textSize = 14.5f; kidsBold(); setTextColor(Color.WHITE) })
        setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onClick() }
    }
    private fun makeCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 22f); setPadding(dp(18), dp(18), dp(18), dp(20))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; kidsBold(); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary) }
    private fun makeBtn(t: String, bg: android.graphics.drawable.Drawable, txtColor: Int, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(txtColor)
        background = bg; setPadding(dp(8), dp(12), dp(8), dp(14))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        GlassTouchHelper.attachSpring(this); setOnClickListener { onClick() }
    }
}
