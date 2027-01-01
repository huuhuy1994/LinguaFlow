package com.linguaflow.app.ui.parent

import com.linguaflow.app.ui.theme.kidsBold
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.ArtBitmapCache
import com.linguaflow.app.ui.visual.KidsUiIconView

/**
 * LinguaFlow Kids v8.3 — Full-Screen In-App Weekly Superstar Certificate Preview (Matches Sketch 3!):
 * Shows the child's personalized golden storybook certificate live on screen with 1-tap Share/Save.
 */
class CertificatePreviewActivity : KidsActivity() {
    override val dockMain = listOf("Gửi bằng khen")


    private var previewBitmap: Bitmap? = null
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        ArtBitmapCache.preloadPack(this)
        setContentView(R.layout.activity_scroll_shell)

        val palette = GlassThemeEngine.buildPalette(this)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        findViewById<LinearLayout>(R.id.shell_root).setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply {
            setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { finish() }
        }
        findViewById<TextView>(R.id.shell_title).apply { kidsBold();
            text = "Bằng Khen Tuần"
            setTextColor(palette.textPrimary)
        }

        val container = findViewById<LinearLayout>(R.id.shell_container)
        container.removeAllViews()

        val bmp = CertificateGenerator.renderCertificateBitmap(this)
        previewBitmap = bmp

        val iv = ImageView(this).apply {
            setImageBitmap(bmp)
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(14)
            }
        }
        container.addView(iv)

        container.addView(TextView(this).apply {
            text = "Gửi bằng khen"
            textSize = 17.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GlassThemeEngine.greenButton(density, 20f)
            setPadding(dp(18), dp(15), dp(18), dp(18))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
                CertificateGenerator.generateAndShare(this@CertificatePreviewActivity)
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        previewBitmap?.recycle()
        previewBitmap = null
    }
}
