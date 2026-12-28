package com.linguaflow.app.ui.welcome

import android.graphics.Color
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.core.profile.UserProfileLook
import com.linguaflow.app.ui.common.KidsActivity
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.JourneyProgressView
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * Lần mở đầu tiên (hoặc khi thêm hồ sơ): chọn bạn đồng hành, tuổi và tên.
 * Tuổi quyết định dạng bài: bé 4–6 học bằng tranh và tiếng, lớn hơn mới có đọc, đánh vần và ghép câu.
 */
class WelcomeActivity : KidsActivity() {

    private lateinit var speech: NativeSpeechEngine
    private lateinit var ui: KidsUi
    private lateinit var container: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var sheet: FrameLayout

    private var step = 0
    private var avatar = "🐱"
    private var ageGroup = "4-6"
    private var childName = ""
    private var newProfile = false

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int) = ui.dp(v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        ui = KidsUi(this)
        newProfile = intent.getBooleanExtra("new_profile", false)

        setContentView(R.layout.activity_exercise)
        container = findViewById(R.id.ex_container)
        scroll = findViewById(R.id.ex_scroll)
        sheet = findViewById(R.id.ex_sheet)
        val side = ui.sidePadding(18)
        scroll.setPadding(side, dp(4), side, dp(12))
        findViewById<KidsUiIconView>(R.id.ex_btn_back).apply {
            contentDescription = "Quay lại"
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { goBack() }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goBack()
        })
        render()
        say()
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }

    private fun goBack() {
        when {
            step > 0 -> goTo(step - 1)
            newProfile -> finish()
            else -> { ProfileManager.finishOnboarding("", "4-6", "🐣"); finish() } // Bé bấm thoát: dùng thiết lập mặc định, đổi được sau
        }
    }

    private fun goTo(target: Int) {
        step = target
        GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
        container.post { if (!isFinishing && !isDestroyed) { render(); say() } }
    }

    private fun question() = when (step) {
        0 -> "Chào bé! Tớ là Lingua. Bé thích bạn nào nhất?"
        1 -> "Bé mấy tuổi rồi?"
        else -> "Bé tên là gì nhỉ?"
    }

    private fun say() { speech.speakKidPromptVi(question()) }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<ScenicBackdropView>(R.id.ex_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<KidsUiIconView>(R.id.ex_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<JourneyProgressView>(R.id.ex_progress).bind(step + 1, 4, 0, palette.isDark)
        container.removeAllViews()
        sheet.removeAllViews()
        scroll.scrollTo(0, 0)

        container.addView(ui.robotPrompt(question(), "", UserProfileLook("none", "sky_white"), RobotMascotView.Mood.HAPPY, palette) { say() })
        when (step) {
            0 -> renderFriends(palette)
            1 -> renderAges(palette)
            else -> renderName(palette)
        }
    }

    private fun renderFriends(palette: GlassThemeEngine.Palette) {
        FRIENDS.withIndex().chunked(2).forEach { pair ->
            val row = ui.row(bottom = dp(12))
            pair.forEachIndexed { i, (idx, f) ->
                row.addView(LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    background = GlassThemeEngine.candyCard(idx, palette, density, 28f)
                    setPadding(dp(8), dp(12), dp(8), dp(18))
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    contentDescription = f.nameVi
                    GlassTouchHelper.attachSpring(this)
                    addView(SmartVisualCardView(this@WelcomeActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(ui.sized(124), ui.sized(124)).apply { bottomMargin = dp(6) }
                        bindSpec("ART:${f.art}", f.emoji, palette.isDark)
                    })
                    addView(ui.text(f.nameVi, 21f, GlassThemeEngine.candyPalette(idx, palette.isDark).titleInk))
                    setOnClickListener { avatar = f.emoji; goTo(1) }
                })
                if (i == 0) row.addView(ui.gap(dp(12)))
            }
            container.addView(row)
        }
    }

    private fun renderAges(palette: GlassThemeEngine.Palette) {
        AGES.forEachIndexed { idx, a ->
            val candy = GlassThemeEngine.candyPalette(a.color, palette.isDark)
            container.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = GlassThemeEngine.candyCard(a.color, palette, density, 28f)
                setPadding(dp(14), dp(12), dp(14), dp(18))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
                contentDescription = a.title
                GlassTouchHelper.attachSpring(this)
                addView(SmartVisualCardView(this@WelcomeActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(ui.sized(104), ui.sized(104)).apply { marginEnd = dp(16) }
                    bindSpec("ART:${a.art}", "🌟", palette.isDark)
                })
                addView(LinearLayout(this@WelcomeActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    addView(TextView(this@WelcomeActivity).apply { text = a.title; textSize = 27f; kidsBold(); setTextColor(candy.titleInk) })
                    addView(TextView(this@WelcomeActivity).apply { text = a.note; textSize = 16.5f; setTextColor(candy.subInk) })
                })
                setOnClickListener { ageGroup = a.group; goTo(2) }
            })
            if (idx == AGES.lastIndex) return@forEachIndexed
        }
    }

    private fun renderName(palette: GlassThemeEngine.Palette) {
        container.addView(ui.text(avatar, 76f, palette.textPrimary))
        val input = EditText(this).apply {
            setText(childName)
            hint = "Nhờ bố mẹ gõ tên bé"
            textSize = 25f; kidsBold(); gravity = Gravity.CENTER; maxLines = 1
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            filters = arrayOf(InputFilter.LengthFilter(18))
            setTextColor(palette.textPrimary); setHintTextColor(palette.textSecondary)
            background = GlassThemeEngine.glassCard(palette, density, 24f)
            setPadding(dp(16), dp(18), dp(16), dp(23))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        container.addView(input)
        container.addView(ui.text("Bỏ trống cũng được. Tên chỉ lưu trên máy này.", 16f, palette.textSecondary, bold = false).apply { setPadding(0, dp(12), 0, 0) })

        val bar = LinearLayout(this).apply {
            val side = ui.sidePadding(18)
            setPadding(side, dp(6), side, dp(14))
        }
        bar.addView(ui.bigButton("Bắt đầu học!", GlassThemeEngine.greenButton(density, 26f), sp = 25f) {
            childName = input.text.toString()
            if (newProfile) ProfileManager.createProfile(childName.trim().ifBlank { "Bé yêu" }, ageGroup, avatar)
            else ProfileManager.finishOnboarding(childName, ageGroup, avatar)
            GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
            finish()
        })
        sheet.addView(bar)
    }

    private class Friend(val art: String, val emoji: String, val nameVi: String)
    private class Age(val group: String, val title: String, val note: String, val art: String, val color: Int)

    private companion object {
        val FRIENDS = listOf(
            Friend("cat", "🐱", "Mèo"), Friend("dog", "🐶", "Cún"),
            Friend("rabbit", "🐰", "Thỏ"), Friend("panda", "🐼", "Gấu trúc"),
            Friend("dinosaur", "🦖", "Khủng long"), Friend("unicorn", "🦄", "Kỳ lân")
        )
        val AGES = listOf(
            Age("4-6", "4–6 tuổi", "Học bằng tranh và tiếng", "blocks", 2),
            Age("7-10", "7–10 tuổi", "Thêm đọc, đánh vần, ghép câu", "backpack", 0),
            Age("basic", "Trên 10 tuổi", "Giao tiếp hằng ngày", "plane", 4)
        )
    }
}
