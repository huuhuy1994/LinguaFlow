package com.linguaflow.app.ui.visual

import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.LiquidStyle
import com.linguaflow.app.ui.theme.ToyCardDrawable
import com.linguaflow.app.ui.theme.KidsFonts
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Crisp, joyful custom vector icons for EVERY UI action, navigation tab, and feature tile.
 * Completely eliminates muddy, dark, or inconsistent system emojis in UI chrome!
 */
class KidsUiIconView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var iconName: String = "star"
    private var badgeBgColor: Int = Color.parseColor("#3B82F6")
    private var glyphColor: Int = Color.WHITE
    private var drawBadgeCircle: Boolean = true

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = KidsFonts.bold(context)
    }

    private val orb = android.graphics.RectF()

    /** Đổi màu nét vẽ, bỏ hòn bi phía sau. */
    fun recolor(color: Int) { glyphColor = color; drawBadgeCircle = false; invalidate() }

    fun setIcon(name: String, badgeBg: Int = Color.parseColor("#3B82F6"), fgColor: Int = Color.WHITE, showBadge: Boolean = true) {
        iconName = name.lowercase()
        badgeBgColor = badgeBg
        glyphColor = fgColor
        drawBadgeCircle = showBadge
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 2f || h <= 2f) return
        val cx = w / 2f; val cy = h / 2f
        val size = min(w, h)

        val dark = GlassThemeEngine.isDarkEffective(context)
        // Hòn bi kính trong, biểu tượng mang màu riêng của nó
        val ink = if (!drawBadgeCircle) glyphColor else when {
            iconName == "back" || iconName == "close" || iconName == "lock" -> Color.parseColor(if (dark) "#F7F9FF" else "#1B2B52")
            dark -> LiquidStyle.mix(badgeBgColor or (0xFF shl 24), Color.WHITE, 0.48f)
            Color.luminance(badgeBgColor) > 0.30f -> LiquidStyle.mix(badgeBgColor or (0xFF shl 24), Color.BLACK, 0.26f)
            else -> badgeBgColor or (0xFF shl 24)
        }
        if (drawBadgeCircle) {
            val br = size * 0.49f
            orb.set(cx - br, cy - br, cx + br, cy + br)
            ToyCardDrawable.lens(canvas, this, orb, br, resources.displayMetrics.density, dark)
        }

        val hole = Color.parseColor(if (dark) "#31457F" else "#F4F9FF")
        val r = if (drawBadgeCircle) size * 0.27f else size * 0.40f
        fill.color = ink
        stroke.color = ink
        stroke.strokeWidth = maxOf(2.4f, r * 0.24f)

        when (iconName) {
            "speaker" -> {
                // Crisp speaker horn + 2 sound arcs
                canvas.drawPath(Path().apply {
                    moveTo(cx - r * 0.85f, cy - r * 0.34f)
                    lineTo(cx - r * 0.35f, cy - r * 0.34f)
                    lineTo(cx + r * 0.18f, cy - r * 0.78f)
                    lineTo(cx + r * 0.18f, cy + r * 0.78f)
                    lineTo(cx - r * 0.35f, cy + r * 0.34f)
                    lineTo(cx - r * 0.85f, cy + r * 0.34f)
                    close()
                }, fill)
                canvas.drawArc(cx - r * 0.10f, cy - r * 0.45f, cx + r * 0.62f, cy + r * 0.45f, -48f, 96f, false, stroke)
                canvas.drawArc(cx - r * 0.05f, cy - r * 0.76f, cx + r * 0.96f, cy + r * 0.76f, -48f, 96f, false, stroke)
            }
            "turtle" -> {
                // Cute friendly slow turtle!
                val shellC = if (drawBadgeCircle) ink else Color.parseColor("#16A34A")
                val bodyC = if (drawBadgeCircle) LiquidStyle.mix(ink, Color.WHITE, 0.35f) else Color.parseColor("#4ADE80")
                fill.color = bodyC
                canvas.drawCircle(cx + r * 0.72f, cy + r * 0.05f, r * 0.34f, fill)
                canvas.drawCircle(cx - r * 0.42f, cy + r * 0.56f, r * 0.20f, fill)
                canvas.drawCircle(cx + r * 0.36f, cy + r * 0.56f, r * 0.20f, fill)
                fill.color = shellC
                canvas.drawArc(cx - r * 0.85f, cy - r * 0.62f, cx + r * 0.58f, cy + r * 0.82f, 180f, 180f, true, fill)
                fill.color = Color.parseColor("#1E293B")
                canvas.drawCircle(cx + r * 0.82f, cy - r * 0.02f, r * 0.09f, fill)
            }
            "mic" -> {
                canvas.drawRoundRect(cx - r * 0.34f, cy - r * 0.85f, cx + r * 0.34f, cy + r * 0.16f, r * 0.34f, r * 0.34f, fill)
                canvas.drawArc(cx - r * 0.62f, cy - r * 0.30f, cx + r * 0.62f, cy + r * 0.48f, 0f, 180f, false, stroke)
                canvas.drawLine(cx, cy + r * 0.48f, cx, cy + r * 0.84f, stroke)
                canvas.drawLine(cx - r * 0.38f, cy + r * 0.84f, cx + r * 0.38f, cy + r * 0.84f, stroke)
            }
            "headphones" -> {
                canvas.drawArc(cx - r * 0.76f, cy - r * 0.76f, cx + r * 0.76f, cy + r * 0.68f, 180f, 180f, false, stroke)
                canvas.drawRoundRect(cx - r * 0.90f, cy - r * 0.04f, cx - r * 0.48f, cy + r * 0.68f, r * 0.22f, r * 0.22f, fill)
                canvas.drawRoundRect(cx + r * 0.48f, cy - r * 0.04f, cx + r * 0.90f, cy + r * 0.68f, r * 0.22f, r * 0.22f, fill)
            }
            "home" -> {
                canvas.drawPath(Path().apply {
                    moveTo(cx, cy - r * 0.86f); lineTo(cx + r * 0.88f, cy - r * 0.06f); lineTo(cx + r * 0.62f, cy - r * 0.06f)
                    lineTo(cx + r * 0.62f, cy + r * 0.78f); lineTo(cx - r * 0.62f, cy + r * 0.78f); lineTo(cx - r * 0.62f, cy - r * 0.06f)
                    lineTo(cx - r * 0.88f, cy - r * 0.06f); close()
                }, fill)
                fill.color = if (drawBadgeCircle) hole else Color.WHITE
                canvas.drawRoundRect(cx - r * 0.22f, cy + r * 0.20f, cx + r * 0.22f, cy + r * 0.78f, r * 0.14f, r * 0.14f, fill)
            }
            "map" -> {
                canvas.drawPath(Path().apply {
                    moveTo(cx - r * 0.82f, cy - r * 0.56f); lineTo(cx - r * 0.28f, cy - r * 0.78f); lineTo(cx + r * 0.28f, cy - r * 0.50f); lineTo(cx + r * 0.82f, cy - r * 0.74f)
                    lineTo(cx + r * 0.82f, cy + r * 0.58f); lineTo(cx + r * 0.28f, cy + r * 0.80f); lineTo(cx - r * 0.28f, cy + r * 0.52f); lineTo(cx - r * 0.82f, cy + r * 0.74f); close()
                }, stroke)
                canvas.drawLine(cx - r * 0.28f, cy - r * 0.74f, cx - r * 0.28f, cy + r * 0.50f, stroke)
                canvas.drawLine(cx + r * 0.28f, cy - r * 0.48f, cx + r * 0.28f, cy + r * 0.76f, stroke)
            }
            "play", "gamepad" -> {
                canvas.drawRoundRect(cx - r * 0.88f, cy - r * 0.48f, cx + r * 0.88f, cy + r * 0.52f, r * 0.48f, r * 0.48f, fill)
                fill.color = if (drawBadgeCircle) hole else Color.WHITE
                canvas.drawRect(cx - r * 0.54f, cy - r * 0.08f, cx - r * 0.18f, cy + r * 0.10f, fill)
                canvas.drawRect(cx - r * 0.44f, cy - r * 0.20f, cx - r * 0.28f, cy + r * 0.22f, fill)
                canvas.drawCircle(cx + r * 0.34f, cy - r * 0.12f, r * 0.12f, fill)
                canvas.drawCircle(cx + r * 0.56f, cy + r * 0.12f, r * 0.12f, fill)
            }
            "dict", "story", "book" -> {
                canvas.drawPath(Path().apply {
                    moveTo(cx, cy - r * 0.58f); quadTo(cx - r * 0.45f, cy - r * 0.82f, cx - r * 0.86f, cy - r * 0.56f)
                    lineTo(cx - r * 0.86f, cy + r * 0.64f); quadTo(cx - r * 0.45f, cy + r * 0.40f, cx, cy + r * 0.66f)
                    quadTo(cx + r * 0.45f, cy + r * 0.40f, cx + r * 0.86f, cy + r * 0.64f)
                    lineTo(cx + r * 0.86f, cy - r * 0.56f); quadTo(cx + r * 0.45f, cy - r * 0.82f, cx, cy - r * 0.58f); close()
                }, stroke)
                canvas.drawLine(cx, cy - r * 0.56f, cx, cy + r * 0.64f, stroke)
            }
            "battle" -> {
                // Crossed friendly lightning / swords star
                canvas.drawLine(cx - r * 0.72f, cy - r * 0.72f, cx + r * 0.72f, cy + r * 0.72f, stroke)
                canvas.drawLine(cx + r * 0.72f, cy - r * 0.72f, cx - r * 0.72f, cy + r * 0.72f, stroke)
                canvas.drawCircle(cx, cy, r * 0.26f, fill)
            }
            "trace" -> {
                // Magic pencil + letter A
                textPaint.color = glyphColor; textPaint.textSize = r * 1.45f
                val fm = textPaint.fontMetrics
                canvas.drawText("A", cx - r * 0.18f, cy - (fm.ascent + fm.descent) / 2f, textPaint)
                canvas.drawLine(cx + r * 0.36f, cy + r * 0.52f, cx + r * 0.82f, cy - r * 0.48f, stroke)
            }
            "cvc", "phonics", "spell" -> {
                textPaint.color = glyphColor; textPaint.textSize = r * 1.15f
                val fm = textPaint.fontMetrics
                canvas.drawText(if (iconName == "phonics") "AZ" else "ABC", cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
            }
            "ai_robot" -> {
                canvas.drawRoundRect(cx - r * 0.74f, cy - r * 0.52f, cx + r * 0.74f, cy + r * 0.58f, r * 0.32f, r * 0.32f, fill)
                canvas.drawLine(cx, cy - r * 0.52f, cx, cy - r * 0.86f, stroke)
                canvas.drawCircle(cx, cy - r * 0.88f, r * 0.14f, fill)
                fill.color = if (drawBadgeCircle) hole else Color.parseColor("#0F172A")
                canvas.drawCircle(cx - r * 0.26f, cy - r * 0.04f, r * 0.14f, fill)
                canvas.drawCircle(cx + r * 0.26f, cy - r * 0.04f, r * 0.14f, fill)
            }
            "placement" -> {
                canvas.drawCircle(cx, cy, r * 0.78f, stroke)
                canvas.drawPath(Path().apply { moveTo(cx, cy - r * 0.48f); lineTo(cx + r * 0.28f, cy); lineTo(cx, cy + r * 0.48f); lineTo(cx - r * 0.28f, cy); close() }, fill)
            }
            "bubble" -> {
                canvas.drawCircle(cx - r * 0.28f, cy + r * 0.14f, r * 0.52f, stroke)
                canvas.drawCircle(cx + r * 0.44f, cy - r * 0.38f, r * 0.32f, stroke)
                canvas.drawCircle(cx + r * 0.48f, cy + r * 0.48f, r * 0.20f, fill)
            }
            "memory", "flashcard" -> {
                canvas.drawRoundRect(cx - r * 0.76f, cy - r * 0.64f, cx + r * 0.26f, cy + r * 0.52f, r * 0.18f, r * 0.18f, stroke)
                canvas.drawRoundRect(cx - r * 0.22f, cy - r * 0.34f, cx + r * 0.78f, cy + r * 0.72f, r * 0.18f, r * 0.18f, fill)
            }
            "count_color" -> {
                canvas.drawCircle(cx - r * 0.34f, cy - r * 0.24f, r * 0.36f, fill)
                canvas.drawCircle(cx + r * 0.36f, cy - r * 0.24f, r * 0.36f, stroke)
                canvas.drawCircle(cx, cy + r * 0.36f, r * 0.36f, fill)
            }
            "sort", "preposition" -> {
                canvas.drawRoundRect(cx - r * 0.80f, cy - r * 0.12f, cx + r * 0.80f, cy + r * 0.72f, r * 0.18f, r * 0.18f, stroke)
                canvas.drawCircle(cx, cy - r * 0.46f, r * 0.30f, fill)
            }
            "sequence" -> {
                for (i in -1..1) {
                    canvas.drawRoundRect(cx + i * r * 0.62f - r * 0.22f, cy - r * 0.46f, cx + i * r * 0.62f + r * 0.22f, cy + r * 0.46f, 8f, 8f, if (i == 0) fill else stroke)
                }
            }
            "pet" -> {
                // Cute paw print!
                canvas.drawOval(cx - r * 0.42f, cy - r * 0.04f, cx + r * 0.42f, cy + r * 0.68f, fill)
                canvas.drawCircle(cx - r * 0.54f, cy - r * 0.22f, r * 0.20f, fill)
                canvas.drawCircle(cx - r * 0.18f, cy - r * 0.54f, r * 0.20f, fill)
                canvas.drawCircle(cx + r * 0.18f, cy - r * 0.54f, r * 0.20f, fill)
                canvas.drawCircle(cx + r * 0.54f, cy - r * 0.22f, r * 0.20f, fill)
            }
            "lock" -> {
                canvas.drawArc(cx - r * 0.46f, cy - r * 0.84f, cx + r * 0.46f, cy + r * 0.04f, 180f, 180f, false, stroke)
                canvas.drawRoundRect(cx - r * 0.68f, cy - r * 0.18f, cx + r * 0.68f, cy + r * 0.78f, r * 0.22f, r * 0.22f, fill)
                fill.color = if (drawBadgeCircle) hole else Color.WHITE
                canvas.drawCircle(cx, cy + r * 0.28f, r * 0.16f, fill)
            }
            "settings" -> {
                canvas.drawCircle(cx, cy, r * 0.48f, stroke)
                for (i in 0 until 6) {
                    val a = i * PI / 3.0
                    canvas.drawLine(cx + (r * 0.54f * cos(a)).toFloat(), cy + (r * 0.54f * sin(a)).toFloat(), cx + (r * 0.84f * cos(a)).toFloat(), cy + (r * 0.84f * sin(a)).toFloat(), stroke)
                }
            }
            "back" -> {
                canvas.drawPath(Path().apply { moveTo(cx + r * 0.30f, cy - r * 0.62f); lineTo(cx - r * 0.38f, cy); lineTo(cx + r * 0.30f, cy + r * 0.62f) }, stroke)
            }
            "close" -> {
                canvas.drawLine(cx - r * 0.46f, cy - r * 0.46f, cx + r * 0.46f, cy + r * 0.46f, stroke)
                canvas.drawLine(cx + r * 0.46f, cy - r * 0.46f, cx - r * 0.46f, cy + r * 0.46f, stroke)
            }
            "start" -> canvas.drawPath(triangle(cx - r * 0.50f, cx + r * 0.80f, cy, r * 0.78f), fill)
            "pause" -> {
                canvas.drawRoundRect(cx - r * 0.62f, cy - r * 0.72f, cx - r * 0.16f, cy + r * 0.72f, r * 0.14f, r * 0.14f, fill)
                canvas.drawRoundRect(cx + r * 0.16f, cy - r * 0.72f, cx + r * 0.62f, cy + r * 0.72f, r * 0.14f, r * 0.14f, fill)
            }
            "stop" -> canvas.drawRoundRect(cx - r * 0.62f, cy - r * 0.62f, cx + r * 0.62f, cy + r * 0.62f, r * 0.18f, r * 0.18f, fill)
            "next" -> {
                canvas.drawPath(triangle(cx - r * 0.72f, cx + r * 0.42f, cy, r * 0.68f), fill)
                canvas.drawRoundRect(cx + r * 0.46f, cy - r * 0.68f, cx + r * 0.72f, cy + r * 0.68f, r * 0.10f, r * 0.10f, fill)
            }
            "previous" -> {
                canvas.drawPath(triangle(cx + r * 0.72f, cx - r * 0.42f, cy, r * 0.68f), fill)
                canvas.drawRoundRect(cx - r * 0.72f, cy - r * 0.68f, cx - r * 0.46f, cy + r * 0.68f, r * 0.10f, r * 0.10f, fill)
            }
            "sing" -> {
                // Musical eighth notes
                canvas.drawCircle(cx - r * 0.34f, cy + r * 0.44f, r * 0.24f, fill)
                canvas.drawCircle(cx + r * 0.30f, cy + r * 0.32f, r * 0.24f, fill)
                canvas.drawLine(cx - r * 0.14f, cy + r * 0.44f, cx - r * 0.14f, cy - r * 0.52f, stroke)
                canvas.drawLine(cx + r * 0.50f, cy + r * 0.32f, cx + r * 0.50f, cy - r * 0.64f, stroke)
                canvas.drawLine(cx - r * 0.14f, cy - r * 0.52f, cx + r * 0.50f, cy - r * 0.64f, stroke)
            }
            "hunt" -> {
                // Magnifying glass + sparkle star
                canvas.drawCircle(cx - r * 0.12f, cy - r * 0.12f, r * 0.52f, stroke)
                canvas.drawLine(cx + r * 0.26f, cy + r * 0.26f, cx + r * 0.72f, cy + r * 0.72f, stroke)
                canvas.drawCircle(cx - r * 0.12f, cy - r * 0.12f, r * 0.18f, fill)
            }
            "sticker" -> {
                // Sparkle magic wand / heart sticker
                canvas.drawLine(cx - r * 0.58f, cy + r * 0.58f, cx + r * 0.32f, cy - r * 0.32f, stroke)
                canvas.drawCircle(cx + r * 0.36f, cy - r * 0.36f, r * 0.28f, fill)
            }
            "arena", "trophy", "certificate" -> {
                canvas.drawRoundRect(cx - r * 0.56f, cy - r * 0.74f, cx + r * 0.56f, cy + r * 0.16f, r * 0.28f, r * 0.28f, fill)
                canvas.drawLine(cx, cy + r * 0.16f, cx, cy + r * 0.66f, stroke)
                canvas.drawLine(cx - r * 0.44f, cy + r * 0.68f, cx + r * 0.44f, cy + r * 0.68f, stroke)
            }
            else -> { // star
                val p = Path()
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) r * 0.90f else r * 0.42f
                    val a = -PI / 2 + i * PI / 5
                    val x = cx + (rad * cos(a)).toFloat(); val y = cy + (rad * sin(a)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close(); canvas.drawPath(p, fill)
            }
        }
    }

    private fun triangle(baseX: Float, tipX: Float, cy: Float, half: Float) = Path().apply {
        moveTo(baseX, cy - half); lineTo(tipX, cy); lineTo(baseX, cy + half); close()
    }
}
