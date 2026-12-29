package com.linguaflow.app.ui.parent

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import com.linguaflow.app.ui.theme.KidsFonts
import kotlin.math.ceil

/** Dải chữ A–Z bên phải danh sách. Chạm hoặc kéo ngón tay dọc dải để nhảy tới vần đó. */
@SuppressLint("ViewConstructor")
class LetterStripView(context: Context, private val dark: Boolean, private val onLetter: (Char, Boolean) -> Unit) : View(context) {

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = KidsFonts.bold(context) }
    private val box = RectF()
    private var touching = false

    var current: Char = 'A'
        set(value) { if (field != value) { field = value; invalidate() } }

    init { contentDescription = "Dải chữ cái, kéo để tới vần khác" }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val inset = 2f * density
        box.set(inset, 0f, width - inset, height.toFloat())
        paint.color = if (dark) Color.argb(if (touching) 235 else 175, 33, 49, 92) else Color.argb(if (touching) 250 else 205, 255, 255, 255)
        val r = box.width() / 2f
        canvas.drawRoundRect(box, r, r, paint)
        val step = stepHeight()
        // Màn hình thấp (đang mở bàn phím) thì ghi cách chữ cho khỏi chen nhau, chỗ trống vẫn chạm được
        val every = ceil(12f * density / step).toInt().coerceAtLeast(1)
        label.textSize = minOf(14f * density, step * every * 0.86f)
        val fm = label.fontMetrics
        LETTERS.forEachIndexed { i, c ->
            val y = box.top + PAD * density + step * (i + 0.5f)
            val on = c == current
            if (!on && i % every != 0) return@forEachIndexed
            if (on) {
                paint.color = Color.parseColor("#2563EB")
                canvas.drawCircle(box.centerX(), y, minOf(r - 1f, 11f * density), paint)
            }
            label.color = if (on) Color.WHITE else if (dark) Color.parseColor("#CFE0FF") else Color.parseColor("#27457F")
            canvas.drawText(c.toString(), box.centerX(), y - (fm.ascent + fm.descent) / 2f, label)
        }
    }

    private fun stepHeight() = (height - 2 * PAD * density) / LETTERS.length

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val at = ((event.y - PAD * density) / stepHeight()).toInt().coerceIn(0, LETTERS.lastIndex)
                val moved = LETTERS[at] != current || !touching
                touching = true
                current = LETTERS[at]
                if (moved) onLetter(current, true)
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { touching = false; onLetter(current, false); invalidate() }
        }
        return true
    }

    companion object {
        const val LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ#"
        private const val PAD = 8f
        fun of(word: String): Char = com.linguaflow.app.core.data.CurriculumRepository.foldVi(word.take(1)).firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'
    }
}
