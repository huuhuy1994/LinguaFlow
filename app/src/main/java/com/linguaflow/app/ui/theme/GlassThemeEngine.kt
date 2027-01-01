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
        val warnColor: Int
    )

    data class CandyTilePalette(
        val fillTop: Int,
        val fillBottom: Int,
        val lip: Int,
        val border: Int,
        val badgeBg: Int,
        val titleInk: Int,
        val subInk: Int
    )

    val presetNames = listOf(
        "Truyện tranh",
        "Trắng sứ",
        "Xanh trời",
        "Đêm",
        "Tím nhạt"
    )

    /**
     * Kids-first theme rule:
     * When active profile is in Kids Mode and themeMode == 0 (Auto), ALWAYS use bright,
     * joyful Storybook Daylight so the app never looks gloomy/corporate on Dark-Mode phones.
     * Parents/adults can still explicitly pick Dark Mode (themeMode = 2) or Obsidian preset (3).
     */
    fun isDarkEffective(context: Context): Boolean {
        return when (ProfileManager.themeMode) {
            1 -> false
            2 -> true
            else -> {
                if (ProfileManager.glassPreset == 3) true
                else if (ProfileManager.getActiveProfile().kidsUiEnabled) false
                else (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    fun isPowerSaveAcrylic(context: Context): Boolean = try {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
    } catch (_: Throwable) { false }

    fun buildPalette(context: Context): Palette {
        val dark = isDarkEffective(context)
        val acrylic = isPowerSaveAcrylic(context)

        return if (dark) {
            Palette(
                isDark = true,
                isAcrylicFallback = acrylic,
                bgStart = Color.parseColor("#0A1219"),
                bgMid = Color.parseColor("#12262E"),
                bgEnd = Color.parseColor("#0B121B"),
                cardTop = Color.parseColor("#1E363C"),
                cardBottom = Color.parseColor("#122A30"),
                rimTopLeft = Color.parseColor("#5EEAD4"),
                rimBottomRight = Color.parseColor("#0E1B22"),
                textPrimary = Color.parseColor("#F8FAFC"),
                textSecondary = Color.parseColor("#9DB0C4"),
                accentStart = Color.parseColor("#1ED396"),
                accentEnd = Color.parseColor("#0E9F6E"),
                successColor = Color.parseColor("#1ED396"),
                dangerColor = Color.parseColor("#F05252"),
                warnColor = Color.parseColor("#F59E0B")
            )
        } else {
            val (bg1, bg2, bg3, acc1, acc2) = when (ProfileManager.glassPreset) {
                1 -> Quint(Color.parseColor("#F7FAFF"), Color.parseColor("#EEF5FF"), Color.parseColor("#F4F8FF"), Color.parseColor("#3B82F6"), Color.parseColor("#2563EB"))
                2 -> Quint(Color.parseColor("#E0F4FF"), Color.parseColor("#EDF9FF"), Color.parseColor("#E3FAF5"), Color.parseColor("#0EA5E9"), Color.parseColor("#0284C7"))
                4 -> Quint(Color.parseColor("#F7EEFF"), Color.parseColor("#EFF4FF"), Color.parseColor("#FFF0FA"), Color.parseColor("#8B5CF6"), Color.parseColor("#6D28D9"))
                else -> Quint(Color.parseColor("#FFFBF0"), Color.parseColor("#F4FAFF"), Color.parseColor("#EAF6FF"), Color.parseColor("#4DA6FF"), Color.parseColor("#2563EB"))
            }
            Palette(
                isDark = false,
                isAcrylicFallback = acrylic,
                bgStart = bg1, bgMid = bg2, bgEnd = bg3,
                cardTop = Color.WHITE,
                cardBottom = Color.parseColor("#F8FBFF"),
                rimTopLeft = Color.parseColor("#D5E5FA"),
                rimBottomRight = Color.parseColor("#C5D9F5"),
                textPrimary = Color.parseColor("#1B2B52"),
                textSecondary = Color.parseColor("#546891"),
                accentStart = acc1,
                accentEnd = acc2,
                successColor = Color.parseColor("#16A34A"),
                dangerColor = Color.parseColor("#E11D48"),
                warnColor = Color.parseColor("#EA580C")
            )
        }
    }

    fun candyPalette(index: Int, isDark: Boolean): CandyTilePalette {
        val idx = ((index % 8) + 8) % 8
        if (isDark) {
            return when (idx) {
                0 -> CandyTilePalette(Color.parseColor("#253966"), Color.parseColor("#1E2F54"), Color.parseColor("#14203B"), Color.parseColor("#3B82F6"), Color.parseColor("#38BDF8"), Color.WHITE, Color.parseColor("#CBD5E1"))
                1 -> CandyTilePalette(Color.parseColor("#1D4438"), Color.parseColor("#17362D"), Color.parseColor("#0F261F"), Color.parseColor("#22C55E"), Color.parseColor("#34D399"), Color.WHITE, Color.parseColor("#BBF7D0"))
                2 -> CandyTilePalette(Color.parseColor("#4A3519"), Color.parseColor("#3B2A14"), Color.parseColor("#291C0D"), Color.parseColor("#F59E0B"), Color.parseColor("#FBBF24"), Color.WHITE, Color.parseColor("#FDE68A"))
                3 -> CandyTilePalette(Color.parseColor("#4C2335"), Color.parseColor("#3D1B2A"), Color.parseColor("#29111C"), Color.parseColor("#EC4899"), Color.parseColor("#F472B6"), Color.WHITE, Color.parseColor("#FBCFE8"))
                4 -> CandyTilePalette(Color.parseColor("#332559"), Color.parseColor("#291E47"), Color.parseColor("#1C1433"), Color.parseColor("#8B5CF6"), Color.parseColor("#A78BFA"), Color.WHITE, Color.parseColor("#DDD6FE"))
                5 -> CandyTilePalette(Color.parseColor("#183E4C"), Color.parseColor("#13323D"), Color.parseColor("#0C222A"), Color.parseColor("#06B6D4"), Color.parseColor("#22D3EE"), Color.WHITE, Color.parseColor("#A5F3FC"))
                6 -> CandyTilePalette(Color.parseColor("#4D2B1F"), Color.parseColor("#3D2218"), Color.parseColor("#2A1710"), Color.parseColor("#F97316"), Color.parseColor("#FB923C"), Color.WHITE, Color.parseColor("#FED7AA"))
                else -> CandyTilePalette(Color.parseColor("#283459"), Color.parseColor("#202A47"), Color.parseColor("#151C33"), Color.parseColor("#6366F1"), Color.parseColor("#818CF8"), Color.WHITE, Color.parseColor("#C7D2FE"))
            }
        }
        return when (idx) {
            0 -> CandyTilePalette(Color.parseColor("#FFFFFF"), Color.parseColor("#EDF7FF"), Color.parseColor("#60A5FA"), Color.parseColor("#93C5FD"), Color.parseColor("#2563EB"), Color.parseColor("#153168"), Color.parseColor("#3B5D95")) // Storybook Sky
            1 -> CandyTilePalette(Color.parseColor("#FFFFFF"), Color.parseColor("#EEFEF4"), Color.parseColor("#34D399"), Color.parseColor("#6EE7B7"), Color.parseColor("#059669"), Color.parseColor("#0E4A34"), Color.parseColor("#2E7358")) // Storybook Mint
            2 -> CandyTilePalette(Color.parseColor("#FFFFFF"), Color.parseColor("#FFFBEB"), Color.parseColor("#F59E0B"), Color.parseColor("#FCD34D"), Color.parseColor("#D97706"), Color.parseColor("#78350F"), Color.parseColor("#92400E")) // Storybook Sunny
            3 -> CandyTilePalette(Color.parseColor("#FFFFFF"), Color.parseColor("#FFF0F7"), Color.parseColor("#F472B6"), Color.parseColor("#F9A8D4"), Color.parseColor("#DB2777"), Color.parseColor("#831843"), Color.parseColor("#9D174D")) // Storybook Berry
            4 -> CandyTilePalette(Color.parseColor("#FFFFFF"), Color.parseColor("#F5F0FF"), Color.parseColor("#A78BFA"), Color.parseColor("#C4B5FD"), Color.parseColor("#7C3AED"), Color.parseColor("#4C1D95"), Color.parseColor("#62459E")) // Storybook Lavender
            5 -> CandyTilePalette(Color.parseColor("#FFFFFF"), Color.parseColor("#ECFEFF"), Color.parseColor("#22D3EE"), Color.parseColor("#67E8F9"), Color.parseColor("#0891B2"), Color.parseColor("#164E63"), Color.parseColor("#2D7485")) // Storybook Aqua
            6 -> CandyTilePalette(Color.parseColor("#FFFFFF"), Color.parseColor("#FFF4ED"), Color.parseColor("#FB923C"), Color.parseColor("#FDBA74"), Color.parseColor("#EA580C"), Color.parseColor("#7C2D12"), Color.parseColor("#9E5327")) // Storybook Peach
            else -> CandyTilePalette(Color.parseColor("#FFFFFF"), Color.parseColor("#EEF2FF"), Color.parseColor("#818CF8"), Color.parseColor("#A5B4FC"), Color.parseColor("#4F46E5"), Color.parseColor("#252878"), Color.parseColor("#4F529E")) // Storybook Indigo
        }
    }

    fun auroraBackground(palette: Palette): Drawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(palette.bgStart, palette.bgMid, palette.bgEnd)
    )

    /** Mặt hộp thoại: cùng viền kính, nhưng gần đặc. */
    fun dialogCard(palette: Palette, density: Float): Drawable = glassCard(palette, density, 34f, solid = true)

    fun glassCard(palette: Palette, density: Float, cornerDp: Float = 22f, solid: Boolean = false): Drawable {
        val lip = if (palette.isDark) Color.parseColor("#0A1219") else Color.parseColor("#C8DCF7")
        val border = if (palette.isDark) Color.parseColor("#2DD4BF") else Color.parseColor("#DCE9FA")
        return ToyCardDrawable(
            faceTop = palette.cardTop,
            faceBottom = palette.cardBottom,
            lipColor = lip,
            borderColor = border,
            cornerRadiusPx = cornerDp * density,
            depthPx = 5.0f * density,
            strokePx = 1.5f * density,
            solid = solid
        )
    }

    /** Thanh tiêu đề: viên kính dài, cùng dáng với dock. */
    fun topBar(palette: Palette, density: Float): Drawable = glassCard(palette, density, 40f)

    /** Viên màu mờ đặt trong một mặt kính khác, không vẽ thêm viền để không thành hộp trong hộp. */
    fun softPill(index: Int, palette: Palette, density: Float): Drawable = GradientDrawable().apply {
        cornerRadius = 40f * density
        setColor(LiquidStyle.alpha(candyPalette(index, palette.isDark).badgeBg, if (palette.isDark) 0.26f else 0.16f))
    }

    /** Hòn bi kính tròn, cùng chất với giọt kính của dock. */
    fun orb(index: Int, palette: Palette, density: Float): Drawable = candyCard(index, palette, density, 60f)

    fun liquidStyle(palette: Palette): LiquidStyle =
        LiquidStyle.of(palette.isDark, if (palette.isDark) palette.accentStart else palette.accentEnd, palette.textPrimary, Color.parseColor(if (palette.isDark) "#2A5560" else "#BFDBFE"))

    fun candyCard(index: Int, palette: Palette, density: Float, cornerDp: Float = 20f, solid: Boolean = false): Drawable {
        val c = candyPalette(index, palette.isDark)
        return ToyCardDrawable(
            faceTop = c.fillTop,
            faceBottom = c.fillBottom,
            lipColor = c.lip,
            borderColor = c.border,
            cornerRadiusPx = cornerDp * density,
            depthPx = 6.0f * density,
            strokePx = 1.6f * density,
            solid = solid
        )
    }

    fun accentButton(@Suppress("UNUSED_PARAMETER") palette: Palette, density: Float, cornerDp: Float = 16f): Drawable = ToyCardDrawable(
        faceTop = Color.parseColor("#4A9DF5"),
        faceBottom = Color.parseColor("#2563EB"),
        lipColor = Color.parseColor("#1D4ED8"),
        borderColor = Color.parseColor("#60A5FA"),
        cornerRadiusPx = cornerDp * density,
        depthPx = 6.0f * density,
        strokePx = 1.4f * density
    )

    fun greenButton(density: Float, cornerDp: Float = 18f): Drawable = ToyCardDrawable(
        faceTop = Color.parseColor("#2FBF71"),
        faceBottom = Color.parseColor("#12934B"),
        lipColor = Color.parseColor("#0C7038"),
        borderColor = Color.parseColor("#86EFAC"),
        cornerRadiusPx = cornerDp * density,
        depthPx = 6.0f * density,
        strokePx = 1.4f * density
    )

    fun warmButton(density: Float, cornerDp: Float = 16f): Drawable = ToyCardDrawable(
        faceTop = Color.parseColor("#FB8B2E"),
        faceBottom = Color.parseColor("#DB5206"),
        lipColor = Color.parseColor("#A83C04"),
        borderColor = Color.parseColor("#FDE68A"),
        cornerRadiusPx = cornerDp * density,
        depthPx = 6.0f * density,
        strokePx = 1.4f * density
    )

    fun pinkButton(density: Float, cornerDp: Float = 16f): Drawable = ToyCardDrawable(
        faceTop = Color.parseColor("#F472B6"),
        faceBottom = Color.parseColor("#DB2777"),
        lipColor = Color.parseColor("#BE185D"),
        borderColor = Color.parseColor("#FBCFE8"),
        cornerRadiusPx = cornerDp * density,
        depthPx = 6.0f * density,
        strokePx = 1.4f * density
    )

    /** Thẻ màu tùy chọn (dùng để tô nhẹ đáp án bé chọn nhầm). */
    fun softCard(top: String, bottom: String, lip: String, density: Float, cornerDp: Float): Drawable = ToyCardDrawable(
        faceTop = Color.parseColor(top),
        faceBottom = Color.parseColor(bottom),
        lipColor = Color.parseColor(lip),
        borderColor = Color.parseColor(lip),
        cornerRadiusPx = cornerDp * density,
        depthPx = 6.0f * density,
        strokePx = 1.4f * density
    )

    fun chipBg(palette: Palette, selected: Boolean, density: Float): Drawable =
        if (selected) accentButton(palette, density, 30f) else glassCard(palette, density, 30f)

    private data class Quint(val a: Int, val b: Int, val c: Int, val d: Int, val e: Int)
}
