package com.linguaflow.app.ui.theme

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable

/**
 * Mặt kính của LinguaFlow. Thẻ thường trong suốt và bẻ cong nền trời; nút màu là giọt kính nhuộm màu, sáng ở mép trên.
 */
class ToyCardDrawable(
    private val faceTop: Int,
    private val faceBottom: Int,
    private val cornerRadiusPx: Float,
    private val density: Float,
    /** Hộp thoại nằm đè lên nội dung khác nên phải gần đặc thì chữ mới rõ. */
    private val solid: Boolean = false,
    val kind: Kind = Kind.TINT
) : Drawable() {
    /** PLAIN: thẻ thường, gộp được thành lưới liền khối. ACCENT: mục đang chọn. TINT: nút và thẻ có màu riêng. LENS: giọt kính trong. */
    enum class Kind { PLAIN, ACCENT, TINT, LENS }

    private val box = RectF()
    private val pale = Color.luminance(faceBottom) > 0.62f
    private val deep = Color.luminance(faceBottom) < 0.06f

    fun round(): ToyCardDrawable = ToyCardDrawable(faceTop, faceBottom, 99f * density, density, solid, kind)

    override fun onBoundsChange(b: Rect) { box.set(b) }

    override fun draw(canvas: Canvas) {
        if (box.width() < 2f || box.height() < 2f) return
        val host = LiquidScene.hostOf(this)
        when {
            kind == Kind.LENS -> lens(canvas, host, box, cornerRadiusPx, density, deep)
            solid -> LiquidGlass.draw(canvas, host, box, cornerRadiusPx, LiquidStyle.alpha(faceTop, 0.985f), LiquidStyle.alpha(faceBottom, 0.97f), LiquidStyle.alpha(Color.WHITE, 0.2f), density, !pale)
            kind == Kind.PLAIN -> card(canvas, host, box, cornerRadiusPx, density, deep)
            pale -> LiquidGlass.draw(canvas, host, box, cornerRadiusPx, LiquidStyle.alpha(faceTop, 0.78f), LiquidStyle.alpha(faceBottom, 0.74f), LiquidStyle.alpha(Color.WHITE, 0.5f), density, false)
            deep -> LiquidGlass.draw(canvas, host, box, cornerRadiusPx, LiquidStyle.alpha(faceTop, 0.62f), LiquidStyle.alpha(faceBottom, 0.66f), LiquidStyle.alpha(Color.WHITE, 0.2f), density, true)
            else -> LiquidGlass.draw(canvas, host, box, cornerRadiusPx, LiquidStyle.alpha(faceTop, 1f), LiquidStyle.alpha(faceBottom, 1f), LiquidStyle.alpha(Color.WHITE, 0.42f), density, true)
        }
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        /** Tấm kính thường của thẻ và lưới. */
        fun card(canvas: Canvas, host: android.view.View?, box: RectF, radius: Float, density: Float, dark: Boolean) =
            if (dark) LiquidGlass.draw(canvas, host, box, radius, 0x3D86A4F5, 0x4D2E4590, 0x668FB2FF, density, true)
            else LiquidGlass.draw(canvas, host, box, radius, 0x8FFFFFFF.toInt(), 0x66FFFFFF, 0x80FFFFFF.toInt(), density, false)

        fun lens(canvas: Canvas, host: android.view.View?, box: RectF, radius: Float, density: Float, dark: Boolean) =
            if (dark) LiquidGlass.draw(canvas, host, box, radius, 0x59B9CCFF, 0x26B9CCFF, 0x809CBBFF.toInt(), density, true, bend = 1.5f)
            else LiquidGlass.draw(canvas, host, box, radius, 0xDBFFFFFF.toInt(), 0x99FFFFFF.toInt(), 0x99B8D2FF.toInt(), density, false, bend = 1.5f)
    }
}
