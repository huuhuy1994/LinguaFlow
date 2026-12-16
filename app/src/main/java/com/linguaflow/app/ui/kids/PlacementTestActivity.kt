package com.linguaflow.app.ui.kids

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.common.DoubleTapGuard
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * Proposal #3: 2-Minute Smart Placement Check (8 adaptive questions across Pre-A1 -> Starters -> Movers -> Flyers).
 * Recommends & unlocks the exact right starting Stage among the 1,000 lessons!
 */
class PlacementTestActivity : AppCompatActivity() {

    private data class PQ(val level: Int, val promptVi: String, val visualSpec: String, val speakWord: String, val answer: String, val opts: List<String>)

    private val items = listOf(
        PQ(1, "Hình này là con vật nào?", "ART:dog", "dog", "dog", listOf("dog", "cat", "duck", "cow")),
        PQ(1, "Đây là màu gì?", "COLOR:#2563EB", "blue", "blue", listOf("red", "blue", "yellow", "green")),
        PQ(2, "Đếm xem có mấy quả táo?", "COUNT_GROUP:4|apple|#EF4444", "four apples", "four", listOf("two", "three", "four", "six")),
        PQ(2, "Đỏ + Xanh dương ra màu gì?", "COLOR_MIX:#EF4444|#2563EB|#9333EA|0", "purple", "purple", listOf("green", "purple", "orange", "pink")),
        PQ(3, "Con mèo đang ở vị trí nào so với hộp?", "PREPOSITION:cat|box|on", "The cat is on the box", "on", listOf("on", "in", "under", "next to")),
        PQ(3, "Hành tinh có vòng nhẫn đẹp là hành tinh nào?", "PLANET:SATURN", "Saturn", "Saturn", listOf("Mars", "Saturn", "Earth", "Venus")),
        PQ(4, "Từ nào dùng khi muốn đổi lịch hẹn sang ngày khác?", "ART:calendar", "reschedule", "reschedule", listOf("reschedule", "breakfast", "umbrella", "rainbow")),
        PQ(4, "Ở sân bay, giấy tờ nào cần xuất trình khi làm thủ tục?", "ART:passport", "passport", "passport", listOf("passport", "pillow", "pencil", "carrot"))
    )

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var idx = 0
    private var score = 0
    private var resultAwarded = false
    private val tapGuard = DoubleTapGuard(300L)
    private val shuffledOpts by lazy { items.map { it.opts.shuffled() } }
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this); speech = NativeSpeechEngine(this)
        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root); container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        render()
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }
    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 16f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { text = "🧭 Kiểm tra Xếp lớp 2 phút"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.glassCard(palette, density, 22f); setPadding(dp(18), dp(18), dp(18), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        if (idx >= items.size) {
            val (recStage, recAgeGroup, recTitle, recDesc) = when {
                score >= 7 -> Quad("10-12", "basic", "Chặng 4: Tự tin (Flyers · Thế giới 16–20)", "Bé có nền tảng rất tốt! Nên bắt đầu từ Thế giới 16 (Bài 751–1000) để luyện phản xạ giao tiếp & tình huống thực tế.")
                score >= 5 -> Quad("7-10", "7-10", "Chặng 3: Khám phá (Movers · Thế giới 11–15)", "Bé đã biết vững từ vựng cơ bản! Khởi động ngay tại Thế giới 11 (Vũ trụ, Khoa học, Thể thao, Hành tinh xanh).")
                score >= 3 -> Quad("5-7", "4-6", "Chặng 2: Khởi động (Starters · Thế giới 6–10)", "Bé nhận diện tốt màu sắc & con vật! Bắt đầu từ Thế giới 6 (Rừng xanh, Đại dương, Ẩm thực, Thành phố).")
                else -> Quad("3-5", "4-6", "Chặng 1: Mầm non (Pre-A1 · Thế giới 1–5)", "Phù hợp nhất để bé làm quen từ đầu với Đảo Chữ Cái A–Z, Nông trại vui vẻ và Sắc màu!")
            }
            if (!resultAwarded) {
                resultAwarded = true
                val p = ProfileManager.getActiveProfile()
                p.placementStage = recStage; p.ageGroup = recAgeGroup; p.starsBank += 5; ProfileManager.save()
                GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
            }

            card.addView(TextView(this).apply { text = "🎯"; textSize = 54f; gravity = Gravity.CENTER })
            card.addView(TextView(this).apply { text = "Kết quả: $score / ${items.size} câu đúng!"; textSize = 22f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(4)) })
            card.addView(TextView(this).apply { text = recTitle; textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(palette.accentStart); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(4)) })
            card.addView(TextView(this).apply { text = "$recDesc\n\n(Đã tự động mở khóa đúng chặng gợi ý + tặng 5 ⭐! Bé vẫn luôn quay lại học các thế giới trước bất kỳ lúc nào.)"; textSize = 14f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(16)) })
            card.addView(TextView(this).apply {
                text = "🚀 Vào ngay chặng học gợi ý!"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.accentButton(palette, density, 14f); setPadding(dp(14), dp(14), dp(14), dp(14))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                setOnClickListener { finish() }
            })
            container.addView(card)
            return
        }

        val q = items[idx]
        card.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = items.size; progress = idx + 1; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)).apply { bottomMargin = dp(8) } })
        card.addView(TextView(this).apply { text = "Câu ${idx + 1} / ${items.size}  ·  ${q.promptVi}"; textSize = 16.5f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary); gravity = Gravity.CENTER })
        card.addView(SmartVisualCardView(this).apply {
            val wide = q.visualSpec.startsWith("COUNT_GROUP:") || q.visualSpec.startsWith("COLOR_MIX:") || q.visualSpec.startsWith("PREPOSITION:")
            layoutParams = LinearLayout.LayoutParams(if (wide) dp(236) else dp(140), dp(140)).apply { topMargin = dp(10); bottomMargin = dp(12) }
            bindSpec(q.visualSpec, "🧭", palette.isDark)
            setOnClickListener { speech.speakEnglish(q.speakWord) }
        })
        shuffledOpts[idx].forEach { opt ->
            card.addView(TextView(this).apply {
                text = opt; textSize = 17f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(palette.textPrimary)
                background = GlassThemeEngine.glassCard(palette, density, 14f); setPadding(dp(14), dp(14), dp(14), dp(14))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (!tapGuard.allow()) return@setOnClickListener
                    if (opt == q.answer) { score++; GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2) }
                    else GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                    idx++; postRender()
                }
            })
        }
        container.addView(card)
    }

    private data class Quad(val a: String, val b: String, val c: String, val d: String)
}
