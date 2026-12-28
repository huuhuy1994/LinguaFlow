package com.linguaflow.app.ui.visual

import com.linguaflow.app.ui.theme.KidsFonts
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class SkillRadarView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) : View(context, attrs, defStyleAttr) {
    private var listenPct = 50; private var speakPct = 40; private var readPct = 45; private var vocabPct = 60; private var darkMode = false
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 5f }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = KidsFonts.bold(context) }

    fun bind(listen: Int, speak: Int, read: Int, vocab: Int, isDark: Boolean) {
        listenPct = listen.coerceIn(10, 100); speakPct = speak.coerceIn(10, 100); readPct = read.coerceIn(10, 100); vocabPct = vocab.coerceIn(10, 100); darkMode = isDark; invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f || h <= 0f) return
        val cx = w / 2f; val cy = h / 2f; val maxR = min(w, h) * 0.34f
        gridPaint.color = if (darkMode) Color.argb(90, 148, 163, 184) else Color.argb(95, 100, 116, 139)
        for (step in listOf(0.33f, 0.66f, 1f)) {
            val r = maxR * step
            canvas.drawPath(Path().apply { moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close() }, gridPaint)
        }
        canvas.drawLine(cx, cy - maxR, cx, cy + maxR, gridPaint); canvas.drawLine(cx - maxR, cy, cx + maxR, cy, gridPaint)
        val dataPath = Path().apply {
            moveTo(cx, cy - maxR * (listenPct / 100f)); lineTo(cx + maxR * (speakPct / 100f), cy)
            lineTo(cx, cy + maxR * (readPct / 100f)); lineTo(cx - maxR * (vocabPct / 100f), cy); close()
        }
        fillPaint.color = Color.argb(105, 59, 130, 246); canvas.drawPath(dataPath, fillPaint)
        borderPaint.color = Color.parseColor("#2563EB"); canvas.drawPath(dataPath, borderPaint)
        val d = resources.displayMetrics.density
        textPaint.textSize = 12.5f * d; textPaint.color = if (darkMode) Color.parseColor("#F1F5FF") else Color.parseColor("#12224A")
        canvas.drawText("🎧 Nghe $listenPct%", cx, cy - maxR - 10f * d, textPaint)
        canvas.drawText("📖 Đọc $readPct%", cx, cy + maxR + 20f * d, textPaint)
        canvas.drawText("🎤 Nói $speakPct%", cx + maxR + 34f * d, cy + 4f * d, textPaint)
        canvas.drawText("📘 Từ $vocabPct%", cx - maxR - 34f * d, cy + 4f * d, textPaint)
    }
}
