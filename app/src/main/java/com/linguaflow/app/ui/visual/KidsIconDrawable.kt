package com.linguaflow.app.ui.visual

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

/** Hình của [KidsUiIconView] ở dạng drawable, để dock kính vẽ được cả bản thường lẫn bản sáng màu. */
class KidsIconDrawable(context: Context, name: String, badge: Int, glyph: Int) : Drawable() {
    private val view = KidsUiIconView(context).apply { setIcon(name, badge, glyph, showBadge = true) }

    override fun onBoundsChange(bounds: android.graphics.Rect) = view.layout(0, 0, bounds.width(), bounds.height())

    override fun draw(canvas: Canvas) {
        canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        view.draw(canvas)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
