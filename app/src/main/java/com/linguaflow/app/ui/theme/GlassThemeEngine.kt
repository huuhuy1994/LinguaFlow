package com.linguaflow.app.ui.theme

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.PowerManager
import com.linguaflow.app.core.profile.ProfileManager

object GlassThemeEngine {

    data class Palette(
        val isDark: Boolean,
        val isAcrylicFallback: Boolean,
        val bgStart: Int,
        val bgMid: Int,
        val bgEnd: Int,
        val cardTop: Int,
        val cardBottom: Int,
        val rimTopLeft: Int,
        val rimBottomRight: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val accentStart: Int,
        val accentEnd: Int,
        val successColor: Int,
        val dangerColor: Int,
        val warnColor: Int,
        val navBarBg: Int
    )

    val presetNames = listOf("Aurora Crystal", "Porcelain Ice", "Glacier Blue", "Obsidian Smoke", "Aurora Lavender")

    fun isDarkEffective(context: Context): Boolean {
        if (ProfileManager.glassPreset == 3) return true
        return when (ProfileManager.themeMode) {
            1 -> false
            2 -> true
            else -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
    }

    fun isPowerSaveAcrylic(context: Context): Boolean = try {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
    } catch (_: Throwable) { false }

    fun buildPalette(context: Context): Palette {
        val dark = isDarkEffective(context)
        val acrylic = isPowerSaveAcrylic(context)
        val opacityScale = ProfileManager.glassOpacityPct.coerceIn(45, 96) / 100f
        val effectiveAlpha = if (acrylic) (opacityScale + 0.16f).coerceAtMost(0.95f) else opacityScale
        val rimGlow = ProfileManager.borderGlowPct.coerceIn(25, 100) / 100f

        val alphaTop = (effectiveAlpha * 255).toInt().coerceIn(90, 245)
        val alphaBot = ((effectiveAlpha - 0.14f).coerceAtLeast(0.32f) * 255).toInt().coerceIn(70, 230)

        return if (dark) {
            val (bg1, bg2, bg3, acc1, acc2) = when (ProfileManager.glassPreset) {
                3 -> Quint(Color.parseColor("#080B14"), Color.parseColor("#111726"), Color.parseColor("#0B101D"), Color.parseColor("#3B82F6"), Color.parseColor("#1D4ED8"))
                4 -> Quint(Color.parseColor("#130E2C"), Color.parseColor("#1E1647"), Color.parseColor("#0F1738"), Color.parseColor("#8B5CF6"), Color.parseColor("#4F46E5"))
                else -> Quint(Color.parseColor("#0A122E"), Color.parseColor("#121E4A"), Color.parseColor("#0A1D3D"), Color.parseColor("#3B82F6"), Color.parseColor("#2563EB"))
            }
            Palette(
                true, acrylic, bg1, bg2, bg3,
                Color.argb(alphaTop, 36, 52, 108), Color.argb(alphaBot, 20, 30, 72),
                Color.argb((120 * rimGlow).toInt().coerceIn(30, 170), 255, 255, 255),
                Color.argb((28 * rimGlow).toInt().coerceIn(10, 60), 170, 200, 255),
                Color.parseColor("#F1F5FF"), Color.parseColor("#A7B6DB"), acc1, acc2,
                Color.parseColor("#22C55E"), Color.parseColor("#F87171"), Color.parseColor("#FBBF24"),
                Color.argb(230, 17, 26, 58)
            )
        } else {
            val (bg1, bg2, bg3, acc1, acc2) = when (ProfileManager.glassPreset) {
                1 -> Quint(Color.parseColor("#F1F5FB"), Color.parseColor("#E6EFFA"), Color.parseColor("#EDF4FC"), Color.parseColor("#2563EB"), Color.parseColor("#1D4ED8"))
                2 -> Quint(Color.parseColor("#D8ECFF"), Color.parseColor("#E7F4FF"), Color.parseColor("#D4F2F0"), Color.parseColor("#0EA5E9"), Color.parseColor("#0284C7"))
                4 -> Quint(Color.parseColor("#EFE8FF"), Color.parseColor("#E6EEFF"), Color.parseColor("#F4E7FA"), Color.parseColor("#7C3AED"), Color.parseColor("#4F46E5"))
                else -> Quint(Color.parseColor("#DCEAFF"), Color.parseColor("#EEE8FF"), Color.parseColor("#D6F6FF"), Color.parseColor("#3B82F6"), Color.parseColor("#1D4ED8"))
            }
            Palette(
                false, acrylic, bg1, bg2, bg3,
                Color.argb(alphaTop, 255, 255, 255), Color.argb(alphaBot, 240, 247, 255),
                Color.argb((235 * rimGlow).toInt().coerceIn(80, 255), 255, 255, 255),
                Color.argb((95 * rimGlow).toInt().coerceIn(30, 140), 175, 200, 245),
                Color.parseColor("#12224A"), Color.parseColor("#4E6089"), acc1, acc2,
                Color.parseColor("#16A34A"), Color.parseColor("#DC2626"), Color.parseColor("#D97706"),
                Color.argb(235, 248, 251, 255)
            )
        }
    }

    fun auroraBackground(palette: Palette): Drawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR, intArrayOf(palette.bgStart, palette.bgMid, palette.bgEnd)
    )

    fun glassCard(palette: Palette, density: Float, cornerDp: Float = 20f): Drawable = FrostedGlassDrawable(
        palette.cardTop, palette.cardBottom, palette.rimTopLeft, palette.rimBottomRight,
        cornerDp * density, (1.3f * density).coerceAtLeast(1.5f)
    )

    fun accentButton(palette: Palette, density: Float, cornerDp: Float = 14f): Drawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(palette.accentStart, palette.accentEnd)
    ).apply {
        cornerRadius = cornerDp * density
        setStroke((1f * density).toInt().coerceAtLeast(1), Color.argb(120, 255, 255, 255))
    }

    fun greenButton(density: Float, cornerDp: Float = 14f): Drawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.parseColor("#34D399"), Color.parseColor("#16A34A"))
    ).apply {
        cornerRadius = cornerDp * density
        setStroke((1f * density).toInt().coerceAtLeast(1), Color.argb(120, 255, 255, 255))
    }

    fun warmButton(density: Float, cornerDp: Float = 14f): Drawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.parseColor("#FB923C"), Color.parseColor("#EA580C"))
    ).apply {
        cornerRadius = cornerDp * density
        setStroke((1f * density).toInt().coerceAtLeast(1), Color.argb(120, 255, 255, 255))
    }

    fun chipBg(palette: Palette, selected: Boolean, density: Float): Drawable =
        if (selected) accentButton(palette, density, 22f) else glassCard(palette, density, 22f)

    private data class Quint(val a: Int, val b: Int, val c: Int, val d: Int, val e: Int)
}
