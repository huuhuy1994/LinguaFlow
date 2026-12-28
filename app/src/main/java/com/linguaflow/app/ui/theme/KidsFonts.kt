package com.linguaflow.app.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.widget.TextView
import com.linguaflow.app.R

/**
 * Bộ chữ tròn dành cho trẻ em (Baloo 2 + Nunito, giấy phép SIL OFL, đủ dấu tiếng Việt).
 * Ký hiệu phiên âm IPA và emoji không có trong hai bộ chữ này sẽ tự lấy từ font hệ thống.
 */
object KidsFonts {
    @Volatile private var boldFace: Typeface? = null
    @Volatile private var bodyFace: Typeface? = null

    fun bold(context: Context): Typeface = boldFace ?: load(context, R.font.kids_bold, Typeface.DEFAULT_BOLD).also { boldFace = it }

    fun body(context: Context): Typeface = bodyFace ?: load(context, R.font.kids_body, Typeface.DEFAULT).also { bodyFace = it }

    private fun load(context: Context, id: Int, fallback: Typeface): Typeface = try {
        context.resources.getFont(id)
    } catch (_: Throwable) { fallback }
}

/** Chữ đậm, tròn cho tiêu đề và nút bấm. */
fun TextView.kidsBold() { typeface = KidsFonts.bold(context) }
