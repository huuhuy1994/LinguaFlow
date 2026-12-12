package com.linguaflow.app.ui.visual

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import com.linguaflow.app.core.model.Lesson
import com.linguaflow.app.core.model.SceneTheme
import com.linguaflow.app.core.model.VocabItem
import kotlin.math.hypot
import kotlin.math.min

class SceneIllustrationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var lesson: Lesson? = null
    private var onItemTapListener: ((VocabItem) -> Unit)? = null
    private val hotspots = mutableListOf<Triple<Float, Float, VocabItem>>()
    private var activeIndex = -1
    private var bounceScale = 1f

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val clipPath = Path()
    private val rect = RectF()

    fun bindLesson(l: Lesson, onTapItem: (VocabItem) -> Unit) {
        lesson = l; onItemTapListener = onTapItem; activeIndex = -1; invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val hitR = min(width, height) * 0.24f
            hotspots.forEachIndexed { idx, (hx, hy, item) ->
                if (hypot(event.x - hx, event.y - hy) <= hitR) {
                    activeIndex = idx
                    ValueAnimator.ofFloat(1.26f, 1.0f).apply {
                        duration = 380L; interpolator = OvershootInterpolator(2.2f)
                        addUpdateListener { bounceScale = it.animatedValue as Float; invalidate() }
                        start()
                    }
                    onItemTapListener?.invoke(item)
                    performClick()
                    return true
                }
            }
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val l = lesson ?: return
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val corner = 22f * resources.displayMetrics.density
        rect.set(0f, 0f, w, h)
        clipPath.reset(); clipPath.addRoundRect(rect, corner, corner, Path.Direction.CW)

        canvas.save(); canvas.clipPath(clipPath)
        drawThemeBackdrop(canvas, w, h, l.sceneTheme)

        val pillW = w * 0.72f; val pillH = h * 0.17f; val px = (w - pillW) / 2f; val py = h * 0.06f
        paint.shader = null; paint.color = Color.argb(220, 255, 255, 255)
        canvas.drawRoundRect(px, py, px + pillW, py + pillH, pillH / 2f, pillH / 2f, paint)
        labelPaint.color = Color.parseColor("#12224A"); labelPaint.textSize = h * 0.066f
        val fm = labelPaint.fontMetrics
        canvas.drawText(l.practiceSentence, w / 2f, py + pillH / 2f - (fm.ascent + fm.descent) / 2f, labelPaint)

        val badgeH = h * 0.11f
        paint.color = Color.argb(145, 15, 23, 42)
        canvas.drawRoundRect(w * 0.03f, h * 0.85f, w * 0.48f, h * 0.85f + badgeH, badgeH / 2f, badgeH / 2f, paint)
        labelPaint.color = Color.WHITE; labelPaint.textSize = h * 0.052f
        canvas.drawText("✨ Bé chạm vào hình để nghe", w * 0.255f, h * 0.85f + badgeH * 0.70f, labelPaint)

        hotspots.clear()
        val items = l.vocab.take(5)
        val n = items.size.coerceAtLeast(1)
        val radius = min(w / (n * 2.5f), h * 0.175f)
        items.forEachIndexed { i, item ->
            val cx = w * (0.12f + i * (0.76f / (n - 1).coerceAtLeast(1)))
            val cy = if (i % 2 == 0) h * 0.56f else h * 0.44f
            hotspots.add(Triple(cx, cy, item))

            canvas.save()
            val sc = if (i == activeIndex) bounceScale else 1f
            canvas.scale(sc, sc, cx, cy)

            paint.shader = null
            paint.color = if (i == activeIndex) Color.argb(245, 254, 249, 195) else Color.argb(220, 255, 255, 255)
            canvas.drawCircle(cx, cy, radius, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = if (i == activeIndex) 5f else 2.5f
            paint.color = if (i == activeIndex) Color.parseColor("#2563EB") else Color.WHITE
            canvas.drawCircle(cx, cy, radius, paint)
            paint.style = Paint.Style.FILL

            val artKey = if (item.visualSpec.startsWith("ART:")) item.visualSpec.removePrefix("ART:") else item.en.lowercase()
            if (!KidsArtRenderer.draw(canvas, artKey, cx, cy, radius * 1.55f)) {
                val displaySym = when {
                    item.visualSpec.startsWith("CALENDAR:") -> item.visualSpec.removePrefix("CALENDAR:").substringBefore("|")
                    item.visualSpec.startsWith("NUMBER:") -> item.visualSpec.removePrefix("NUMBER:")
                    item.visualSpec.startsWith("SITUATION:") -> item.visualSpec.removePrefix("SITUATION:").substringBefore("|").take(6)
                    else -> item.emoji
                }
                textPaint.color = Color.parseColor("#12224A")
                textPaint.textSize = if (displaySym.length > 3) radius * 0.52f else radius * 1.02f
                val tfm = textPaint.fontMetrics
                canvas.drawText(displaySym, cx, cy - (tfm.ascent + tfm.descent) / 2f, textPaint)
            }

            val lw = radius * 2.15f; val lh = radius * 0.56f; val ly = cy + radius * 0.85f
            paint.color = Color.argb(232, 18, 34, 74)
            canvas.drawRoundRect(cx - lw / 2f, ly, cx + lw / 2f, ly + lh, lh / 2f, lh / 2f, paint)
            labelPaint.color = Color.WHITE; labelPaint.textSize = (lh * 0.58f).coerceAtMost(28f)
            val lfm = labelPaint.fontMetrics
            canvas.drawText(item.en, cx, ly + lh / 2f - (lfm.ascent + lfm.descent) / 2f, labelPaint)
            canvas.restore()
        }

        paint.shader = LinearGradient(0f, 0f, w * 0.5f, h * 0.4f, Color.argb(65, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint); paint.shader = null
        canvas.restore()
    }

    private fun drawThemeBackdrop(canvas: Canvas, w: Float, h: Float, theme: SceneTheme) {
        val (s1, s2, g1, g2) = when (theme) {
            SceneTheme.FARM_NATURE -> Quad("#7DD3FC", "#E0F2FE", "#4ADE80", "#16A34A")
            SceneTheme.OCEAN_BEACH -> Quad("#38BDF8", "#BAE6FD", "#0284C7", "#0369A1")
            SceneTheme.SPACE_COSMOS -> Quad("#090D24", "#1E1B4B", "#312E81", "#0F172A")
            SceneTheme.SCHOOL_STUDY -> Quad("#FEF3C7", "#FFFBEB", "#166534", "#14532D")
            SceneTheme.SCIENCE_TECH -> Quad("#0F172A", "#1E3A8A", "#1D4ED8", "#0F172A")
            SceneTheme.HOME_FAMILY -> Quad("#FFEDD5", "#FFF7ED", "#FDBA74", "#EA580C")
            SceneTheme.NIGHT_TIME -> Quad("#0B1120", "#1E293B", "#334155", "#0F172A")
            SceneTheme.FOOD_DINING -> Quad("#FEF9C3", "#FFEDD5", "#FB923C", "#EA580C")
            SceneTheme.CITY_TRANSIT -> Quad("#93C5FD", "#DBEAFE", "#475569", "#1E293B")
            SceneTheme.TRAVEL_WORLD -> Quad("#60A5FA", "#E0F2FE", "#38BDF8", "#0284C7")
            SceneTheme.PARK_SPORTS -> Quad("#67E8F9", "#ECFDF5", "#22C55E", "#15803D")
            SceneTheme.WEATHER_EARTH -> Quad("#60A5FA", "#CBD5E1", "#34D399", "#059669")
            SceneTheme.FANTASY_PARTY -> Quad("#C084FC", "#FBCFE8", "#818CF8", "#4F46E5")
            SceneTheme.HEALTH_RESCUE -> Quad("#CCFBF1", "#F0FDFA", "#14B8A6", "#0D9488")
            SceneTheme.SHOP_STYLE -> Quad("#FBCFE8", "#FCE7F3", "#EC4899", "#BE185D")
            SceneTheme.OFFICE_SOCIAL -> Quad("#BFDBFE", "#EFF6FF", "#3B82F6", "#1E40AF")
        }
        paint.shader = LinearGradient(0f, 0f, 0f, h * 0.65f, Color.parseColor(s1), Color.parseColor(s2), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = LinearGradient(0f, h * 0.58f, 0f, h, Color.parseColor(g1), Color.parseColor(g2), Shader.TileMode.CLAMP)
        canvas.drawOval(-w * 0.15f, h * 0.56f, w * 1.15f, h * 1.45f, paint)
        paint.shader = null
        when (theme) {
            SceneTheme.SPACE_COSMOS, SceneTheme.NIGHT_TIME -> {
                paint.color = Color.argb(210, 255, 255, 255)
                listOf(0.08f to 0.18f, 0.22f to 0.28f, 0.85f to 0.20f, 0.74f to 0.34f, 0.92f to 0.42f).forEach { (sx, sy) ->
                    canvas.drawCircle(w * sx, h * sy, 4.5f, paint)
                }
                paint.color = Color.parseColor("#FDE047"); canvas.drawCircle(w * 0.88f, h * 0.20f, h * 0.09f, paint)
            }
            SceneTheme.OCEAN_BEACH -> {
                paint.color = Color.argb(90, 255, 255, 255)
                for (i in 0..4) canvas.drawOval(w * (0.05f + i * 0.22f), h * 0.64f, w * (0.28f + i * 0.22f), h * 0.72f, paint)
            }
            SceneTheme.CITY_TRANSIT -> {
                paint.color = Color.argb(120, 30, 41, 59)
                canvas.drawRect(w * 0.04f, h * 0.30f, w * 0.16f, h * 0.65f, paint)
                canvas.drawRect(w * 0.82f, h * 0.25f, w * 0.96f, h * 0.65f, paint)
            }
            else -> {
                paint.color = Color.argb(115, 255, 255, 255)
                canvas.drawCircle(w * 0.15f, h * 0.24f, h * 0.10f, paint)
                canvas.drawCircle(w * 0.22f, h * 0.22f, h * 0.12f, paint)
                canvas.drawCircle(w * 0.84f, h * 0.26f, h * 0.11f, paint)
            }
        }
    }

    private data class Quad(val a: String, val b: String, val c: String, val d: String)
}
