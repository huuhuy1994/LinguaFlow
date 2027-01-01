package com.linguaflow.app.ui.common

import com.linguaflow.app.ui.theme.kidsBold
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.LiquidScene
import com.linguaflow.app.ui.theme.SkyDrawable
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView

/**
 * Unified 3D Pastel Storybook Dialog replacing every plain gray Android AlertDialog across the app.
 */
object StorybookDialog {

    /** Bé bấm nhanh hai lần có thể gọi hộp thoại đúng lúc màn hình đang đóng: bỏ qua thay vì văng ứng dụng. */
    internal fun canShow(context: Context): Boolean {
        val a = context as? Activity ?: return true
        return !a.isFinishing && !a.isDestroyed
    }

    /** Hộp thoại là một tấm kính: trang phía sau mờ đi, và tấm kính bẻ cong nền trời của chính nó. */
    internal fun glass(context: Context, card: View, dark: Boolean) {
        LiquidScene.attach(card, SkyDrawable(dark), paintBackground = false)
        if (android.os.Build.VERSION.SDK_INT < 31) return
        val page = (context as? Activity)?.findViewById<View>(android.R.id.content) ?: return
        card.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                val r = 18f * v.resources.displayMetrics.density
                page.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(r, r, android.graphics.Shader.TileMode.CLAMP))
            }
            override fun onViewDetachedFromWindow(v: View) = page.setRenderEffect(null)
        })
    }

    fun showListPicker(
        context: Context,
        title: String,
        iconName: String,
        badgeColorHex: String,
        items: List<Pair<String, String>>,
        extraActionLabel: String? = null,
        onExtraAction: (() -> Unit)? = null,
        onPick: (Int) -> Unit
    ) {
        if (!canShow(context)) return
        val d = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val palette = GlassThemeEngine.buildPalette(context)

        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.dialogCard(palette, d)
            setPadding(dp(18), dp(20), dp(18), dp(18))
            minimumWidth = dp(316)
        }

        card.addView(KidsUiIconView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
            setIcon(iconName, Color.parseColor(badgeColorHex), Color.WHITE, showBadge = true)
        })
        card.addView(TextView(context).apply {
            text = title; textSize = 18.5f; kidsBold(); setTextColor(palette.textPrimary)
            gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(12))
        })

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(310))
        }
        val listCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        items.forEachIndexed { idx, (head, sub) ->
            val candy = GlassThemeEngine.candyPalette(idx, palette.isDark)
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = GlassThemeEngine.candyCard(idx, palette, d, 16f)
                setPadding(dp(14), dp(11), dp(14), dp(13))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                    dialog.dismiss()
                    onPick(idx)
                }
            }
            row.addView(TextView(context).apply { text = head; textSize = 15f; kidsBold(); setTextColor(candy.titleInk) })
            if (sub.isNotBlank()) row.addView(TextView(context).apply { text = sub; textSize = 14.5f; setTextColor(candy.subInk) })
            listCol.addView(row)
        }
        scroll.addView(listCol)
        card.addView(scroll)

        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        if (extraActionLabel != null && onExtraAction != null) {
            btnRow.addView(TextView(context).apply {
                text = extraActionLabel; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.greenButton(d, 14f); setPadding(dp(10), dp(12), dp(10), dp(14))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { dialog.dismiss(); onExtraAction() }
            })
        }
        btnRow.addView(TextView(context).apply {
            text = "Đóng"; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(palette.textPrimary)
            background = GlassThemeEngine.glassCard(palette, d, 14f); setPadding(dp(10), dp(12), dp(10), dp(14))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { dialog.dismiss() }
        })
        card.addView(btnRow)
        glass(context, card, palette.isDark)
        dialog.setContentView(card)
        dialog.show()
        fixWidth(dialog)
    }

    fun showCustom(
        context: Context,
        title: String,
        iconName: String,
        badgeColorHex: String,
        bodyView: View,
        primaryLabel: String,
        secondaryLabel: String? = "Đóng",
        neutralLabel: String? = null,
        onNeutral: (() -> Unit)? = null,
        onPrimary: () -> Unit
    ): Dialog? {
        if (!canShow(context)) return null
        val d = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val palette = GlassThemeEngine.buildPalette(context)

        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GlassThemeEngine.dialogCard(palette, d)
            setPadding(dp(20), dp(20), dp(20), dp(18))
            minimumWidth = dp(316)
        }
        card.addView(KidsUiIconView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
            setIcon(iconName, Color.parseColor(badgeColorHex), Color.WHITE, showBadge = true)
        })
        card.addView(TextView(context).apply {
            text = title; textSize = 18.5f; kidsBold(); setTextColor(palette.textPrimary)
            gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(10))
        })
        // Nội dung dài thì cuộn trong hộp thoại, còn các nút bên dưới luôn hiện đủ, kể cả trên máy nhỏ hoặc chữ to.
        if (bodyView is ScrollView) card.addView(bodyView)
        else card.addView(ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            addView(bodyView)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })

        if (neutralLabel != null && onNeutral != null) {
            card.addView(TextView(context).apply {
                text = neutralLabel; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.accentButton(palette, d, 14f); setPadding(dp(12), dp(12), dp(12), dp(14))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { dialog.dismiss(); onNeutral() }
            })
        }

        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
        }
        if (secondaryLabel != null) {
            btnRow.addView(TextView(context).apply {
                text = secondaryLabel; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(palette.textPrimary)
                background = GlassThemeEngine.glassCard(palette, d, 14f); setPadding(dp(12), dp(12), dp(12), dp(14))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { dialog.dismiss() }
            })
        }
        btnRow.addView(TextView(context).apply {
            text = primaryLabel; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = if (badgeColorHex == "#EF4444") GlassThemeEngine.warmButton(d, 14f) else GlassThemeEngine.greenButton(d, 14f); setPadding(dp(12), dp(12), dp(12), dp(14))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { dialog.dismiss(); onPrimary() }
        })
        card.addView(btnRow)
        glass(context, card, palette.isDark)
        dialog.setContentView(card)
        dialog.show()
        fixWidth(dialog)
        return dialog
    }

    /**
     * Chốt bề ngang hộp thoại. Nếu để tự co theo nội dung, Android đo chữ ở bề ngang lớn rồi mới bóp hẹp lại
     * mà không đo lại chiều cao, nên dòng cuối của tiêu đề dài bị cắt mất.
     */
    internal fun fixWidth(dialog: Dialog) {
        dialog.window?.setDimAmount(0.22f)
        val m = dialog.context.resources.displayMetrics
        val width = minOf(m.widthPixels - (32 * m.density).toInt(), (400 * m.density).toInt())
        dialog.window?.setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT)
    }
}
