package com.linguaflow.app.ui.srs

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.engine.SrsSm2Engine
import com.linguaflow.app.core.model.SrsCard
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.SmartVisualCardView

class FlashcardSrsActivity : AppCompatActivity() {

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
        CurriculumRepository.init(this)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)

        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }

        val p = ProfileManager.getActiveProfile()
        if (p.srsDeck.isEmpty()) {
            // Auto-seed starter lesson words so Flashcard 3D is immediately rewarding!
            CurriculumRepository.getLessonsByGroup(p.ageGroup).take(3).forEach { ProfileManager.enrollLessonVocabToSrs(it) }
        }
        val due = SrsSm2Engine.getDueCards(p.srsDeck.values)
        queue = (if (due.isNotEmpty()) due else p.srsDeck.values.shuffled().take(10)).toMutableList()
        render()
    }

    override fun onDestroy() { super.onDestroy(); speech.release() }
    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        rootLayout.background = GlassThemeEngine.auroraBackground(palette)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { text = "🧠 Flashcard 3D · Ôn tập SRS"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        if (queue.isEmpty()) {
            val doneCard = makeCard(palette).apply { gravity = Gravity.CENTER_HORIZONTAL }
            doneCard.addView(TextView(this).apply { text = "🎉"; textSize = 56f; gravity = Gravity.CENTER })
            doneCard.addView(makeTitle("Xuất sắc! Bé đã ôn hết thẻ hôm nay!", palette, 20f).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(4)) })
            doneCard.addView(makeSub("Đã ôn $reviewedCount thẻ · Thuật toán SM-2 đã tự lên lịch nhắc ôn tối ưu cho trí nhớ dài hạn.", palette, 14f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(14)) })
            doneCard.addView(makeBtn("⬅ Về trang chủ", palette, GlassThemeEngine.accentButton(palette, density, 14f), Color.WHITE) { finish() })
            container.addView(doneCard)
            return
        }

        val card = queue.first()
        container.addView(makeSub("Còn lại: ${queue.size} thẻ · Chạm vào thẻ để lật 3D!", palette, 13.5f).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(10)) })

        // 3D Flippable Glass Card
        val flashCard = makeCard(palette).apply {
            gravity = Gravity.CENTER
            minimumHeight = dp(290)
            cameraDistance = 8000f * density
        }
        if (!flipped) {
            flashCard.addView(SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(130), dp(130)).apply { bottomMargin = dp(12) }
                bind(card.visualType, card.visualSpec, card.emoji, palette.isDark)
            })
            flashCard.addView(makeTitle(card.word, palette, 30f).apply { gravity = Gravity.CENTER })
            if (card.ipa.isNotBlank()) flashCard.addView(makeSub(card.ipa, palette, 16f).apply { gravity = Gravity.CENTER })
            flashCard.addView(makeSub("\n👆 Chạm để lật xem nghĩa tiếng Việt", palette, 13f).apply { gravity = Gravity.CENTER })
        } else {
            flashCard.addView(makeTitle(card.word, palette, 22f).apply { gravity = Gravity.CENTER })
            flashCard.addView(makeTitle(card.vi, palette, 28f).apply { gravity = Gravity.CENTER; setTextColor(palette.accentStart); setPadding(0, dp(10), 0, dp(8)) })
            if (card.exampleEn.isNotBlank()) flashCard.addView(makeSub("Ví dụ: ${card.exampleEn}", palette, 14.5f).apply { gravity = Gravity.CENTER })
            flashCard.addView(makeSub("\nLặp lại: ${card.repetitions} lần · Chu kỳ hiện tại: ${card.intervalDays} ngày", palette, 12.5f).apply { gravity = Gravity.CENTER })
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

        // Audio controls
        val audioRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) } }
        audioRow.addView(makeBtn("🔊 Nghe chuẩn", palette, GlassThemeEngine.glassCard(palette, density, 12f), palette.textPrimary) { speech.speakEnglish(card.word) })
        audioRow.addView(LinearLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        audioRow.addView(makeBtn("🐢 Rùa chậm 0.6x", palette, GlassThemeEngine.glassCard(palette, density, 12f), palette.textPrimary) { speech.speakSlowTurtle(card.word) })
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
                val btn = makeBtn("${rating.labelVi}\n($intervalTxt)", palette, bg, txtC) {
                    val updated = SrsSm2Engine.review(card, rating)
                    val p = ProfileManager.getActiveProfile()
                    p.srsDeck[card.word.lowercase()] = updated
                    queue.removeAt(0)
                    if (rating == SrsSm2Engine.Rating.AGAIN) {
                        queue.add(updated)
                        GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                    } else {
                        reviewedCount++
                        ProfileManager.addXp(8); ProfileManager.markDailyQuestStep(1); ProfileManager.recordSkillProgress(vocab = 2)
                        GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2)
                    }
                    ProfileManager.save()
                    flipped = false
                    postRender()
                }
                if (idx < 3) (btn.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(6)
                rateRow.addView(btn)
            }
            container.addView(rateRow)
        }
    }

    private fun makeCard(p: GlassThemeEngine.Palette) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(p, density, 22f); setPadding(dp(18), dp(18), dp(18), dp(18))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
    }
    private fun makeTitle(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTypeface(null, Typeface.BOLD); setTextColor(p.textPrimary) }
    private fun makeSub(t: String, p: GlassThemeEngine.Palette, sp: Float) = TextView(this).apply { text = t; textSize = sp; setTextColor(p.textSecondary) }
    private fun makeBtn(t: String, p: GlassThemeEngine.Palette, bg: android.graphics.drawable.Drawable, txtColor: Int, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(txtColor)
        background = bg; setPadding(dp(8), dp(12), dp(8), dp(12))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        setOnClickListener { onClick() }
    }
}
