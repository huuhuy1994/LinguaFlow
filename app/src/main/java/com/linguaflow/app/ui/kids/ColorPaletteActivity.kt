package com.linguaflow.app.ui.kids

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.KidColors
import com.linguaflow.app.core.engine.ExerciseEngine
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.common.KidsActivity
import com.linguaflow.app.ui.common.KidsUi
import com.linguaflow.app.ui.exercise.ExerciseActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.theme.kidsBold
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/** Bảng màu: chạm vào màu nào thì nghe tên tiếng Anh của màu đó. */
class ColorPaletteActivity : KidsActivity() {
    override val dockMain = listOf("Chơi nghe và tìm màu")

    private lateinit var speech: NativeSpeechEngine
    private lateinit var ui: KidsUi
    private lateinit var container: LinearLayout
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int) = ui.dp(v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        speech = NativeSpeechEngine(this)
        ui = KidsUi(this)
        setContentView(R.layout.activity_scroll_shell)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        render()
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        findViewById<ScenicBackdropView>(R.id.shell_scenic_bg).setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Bảng màu"; setTextColor(palette.textPrimary) }
        container.removeAllViews()

        container.addView(ui.bigButton("Chơi nghe và tìm màu", GlassThemeEngine.greenButton(density, 24f)) {
            startActivity(Intent(this, ExerciseActivity::class.java).putExtra("mode", ExerciseEngine.Mode.COLOR_HUNT.id))
        }.apply { (layoutParams as LinearLayout.LayoutParams).bottomMargin = dp(12) })

        val cols = if (ui.columns >= 3) 5 else 3
        KidColors.all.chunked(cols).forEach { group ->
            val row = ui.equalRow(bottom = dp(10))
            group.forEachIndexed { i, c ->
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    background = GlassThemeEngine.glassCard(palette, density, 22f)
                    setPadding(dp(4), dp(8), dp(4), dp(13))
                    contentDescription = "${c.en}, màu ${c.vi}"
                    GlassTouchHelper.attachSpring(this)
                }
                val drop = SmartVisualCardView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(ui.sized(88), ui.sized(88))
                    bindSpec("COLOR:${c.hex}", "🎨", palette.isDark)
                }
                tile.addView(drop)
                tile.addView(ui.text(c.en, 18f, palette.textPrimary))
                tile.addView(ui.text(c.vi, 14.5f, palette.textSecondary, bold = false))
                tile.setOnClickListener {
                    GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                    drop.animate().scaleX(1.18f).scaleY(1.18f).setDuration(130L).withEndAction { drop.animate().scaleX(1f).scaleY(1f).setDuration(130L).start() }.start()
                    speech.speakEnglish(c.en)
                }
                row.addView(tile, ui.tileLp(isLast = i == cols - 1, gap = dp(8)))
            }
            for (i in group.size until cols) row.addView(ui.emptyTile(isLast = i == cols - 1, gap = dp(8)))
            container.addView(row)
        }
    }
}
