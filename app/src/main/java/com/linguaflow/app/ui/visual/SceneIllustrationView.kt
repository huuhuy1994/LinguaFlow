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
            val hitR = min(width, height) * 0.25f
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

        val corner = 24f * resources.displayMetrics.density
        rect.set(0f, 0f, w, h)
        clipPath.reset(); clipPath.addRoundRect(rect, corner, corner, Path.Direction.CW)

        canvas.save(); canvas.clipPath(clipPath)
        drawThemeBackdrop(canvas, w, h, l.sceneTheme)

        // Top practice sentence cloud pill
        val pillW = w * 0.78f; val pillH = h * 0.17f; val px = (w - pillW) / 2f; val py = h * 0.055f
        paint.shader = null; paint.color = Color.argb(242, 255, 255, 255)
        canvas.drawRoundRect(px, py, px + pillW, py + pillH, pillH / 2f, pillH / 2f, paint)
        labelPaint.color = Color.parseColor("#1B2B52"); labelPaint.textSize = h * 0.068f
        val fm = labelPaint.fontMetrics
        canvas.drawText(l.practiceSentence, w / 2f, py + pillH / 2f - (fm.ascent + fm.descent) / 2f, labelPaint)

        // Bottom tap-to-hear helper pill
        val badgeH = h * 0.115f
        paint.color = Color.argb(195, 27, 43, 82)
        canvas.drawRoundRect(w * 0.03f, h * 0.85f, w * 0.56f, h * 0.85f + badgeH, badgeH / 2f, badgeH / 2f, paint)
        labelPaint.color = Color.WHITE; labelPaint.textSize = h * 0.052f
        canvas.drawText("Chạm vào từng hình để bé nghe nhé!", w * 0.295f, h * 0.85f + badgeH * 0.68f, labelPaint)

        // 5 Interactive Storybook Medallions (NEVER slices UTF-16 emojis!)
        hotspots.clear()
        val items = l.vocab.take(5)
        val n = items.size.coerceAtLeast(1)
        val radius = min(w / (n * 2.45f), h * 0.185f)
        items.forEachIndexed { i, item ->
            val cx = w * (0.12f + i * (0.76f / (n - 1).coerceAtLeast(1)))
            val cy = if (i % 2 == 0) h * 0.56f else h * 0.43f
            hotspots.add(Triple(cx, cy, item))

            canvas.save()
            val sc = if (i == activeIndex) bounceScale else 1f
            canvas.scale(sc, sc, cx, cy)

            // Soft drop shadow
            paint.shader = null
            paint.color = Color.argb(45, 15, 23, 42)
            canvas.drawCircle(cx, cy + 5f, radius, paint)

            // Pure white medallion
            paint.color = if (i == activeIndex) Color.parseColor("#FEF9C3") else Color.WHITE
            canvas.drawCircle(cx, cy, radius, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = if (i == activeIndex) 6f else 3f
            paint.color = if (i == activeIndex) Color.parseColor("#F59E0B") else Color.parseColor("#BFDBFE")
            canvas.drawCircle(cx, cy, radius, paint)
            paint.style = Paint.Style.FILL

            // Draw 2.5D Storybook WebP first, then cached Vector 2.5D art!
            val artKey = when {
                item.visualSpec.startsWith("ART:") -> item.visualSpec.removePrefix("ART:").substringBefore(":")
                else -> item.en.lowercase().trim()
            }
            val webpBmp = ArtBitmapCache.getWebpBitmap(context, artKey)
            if (webpBmp != null) {
                val cPath = Path().apply { addCircle(cx, cy, radius - 3f, Path.Direction.CW) }
                canvas.save(); canvas.clipPath(cPath)
                canvas.drawBitmap(webpBmp, null, RectF(cx - radius, cy - radius, cx + radius, cy + radius), null)
                canvas.restore()
            } else if (ArtBitmapCache.getOrRenderVectorBitmap(artKey, (radius * 1.7f).toInt().coerceAtLeast(96))?.also { vb ->
                canvas.drawBitmap(vb, null, RectF(cx - radius * 0.85f, cy - radius * 0.85f, cx + radius * 0.85f, cy + radius * 0.85f), null)
            } == null) {
                val displaySym = when {
                    item.visualSpec.startsWith("CALENDAR:") -> item.visualSpec.removePrefix("CALENDAR:").substringBefore("|")
                    item.visualSpec.startsWith("NUMBER:") -> item.visualSpec.removePrefix("NUMBER:")
                    item.visualSpec.startsWith("COLOR:") -> "●"
                    else -> item.emoji.ifBlank { "★" }
                }
                textPaint.color = if (item.visualSpec.startsWith("COLOR:")) {
                    try { Color.parseColor(item.visualSpec.removePrefix("COLOR:")) } catch (_: Exception) { Color.parseColor("#2563EB") }
                } else Color.parseColor("#1B2B52")
                textPaint.textSize = if (displaySym.codePointCount(0, displaySym.length) > 2) radius * 0.52f else radius * 1.05f
                val tfm = textPaint.fontMetrics
                canvas.drawText(displaySym, cx, cy - (tfm.ascent + tfm.descent) / 2f, textPaint)
            }

            // Crisp word pill underneath
            val lw = radius * 2.25f; val lh = radius * 0.58f; val ly = cy + radius * 0.82f
            paint.color = Color.parseColor("#1B2B52")
            canvas.drawRoundRect(cx - lw / 2f, ly, cx + lw / 2f, ly + lh, lh / 2f, lh / 2f, paint)
            labelPaint.color = Color.WHITE; labelPaint.textSize = (lh * 0.56f).coerceAtMost(28f)
            val lfm = labelPaint.fontMetrics
            canvas.drawText(item.en, cx, ly + lh / 2f - (lfm.ascent + lfm.descent) / 2f, labelPaint)
            canvas.restore()
        }
        canvas.restore()
    }

    private fun drawThemeBackdrop(canvas: Canvas, w: Float, h: Float, theme: SceneTheme) {
        val (s1, s2, g1, g2) = when (theme) {
            SceneTheme.FARM_NATURE -> Quad("#7DD3FC", "#E0F2FE", "#4ADE80", "#16A34A")
            SceneTheme.OCEAN_BEACH -> Quad("#38BDF8", "#BAE6FD", "#0EA5E9", "#0369A1")
            SceneTheme.SPACE_COSMOS -> Quad("#1E1B4B", "#312E81", "#4338CA", "#1E1B4B")
            SceneTheme.SCHOOL_STUDY -> Quad("#FEF3C7", "#FFFBEB", "#34D399", "#059669")
            SceneTheme.SCIENCE_TECH -> Quad("#38BDF8", "#E0F2FE", "#6366F1", "#4338CA")
            SceneTheme.HOME_FAMILY -> Quad("#FFEDD5", "#FFF7ED", "#FDBA74", "#FB923C")
            SceneTheme.NIGHT_TIME -> Quad("#1E293B", "#334155", "#475569", "#1E293B")
            SceneTheme.FOOD_DINING -> Quad("#FEF9C3", "#FFEDD5", "#FB923C", "#F97316")
            SceneTheme.CITY_TRANSIT -> Quad("#93C5FD", "#DBEAFE", "#64748B", "#334155")
            SceneTheme.TRAVEL_WORLD -> Quad("#60A5FA", "#E0F2FE", "#38BDF8", "#0284C7")
            SceneTheme.PARK_SPORTS -> Quad("#67E8F9", "#ECFDF5", "#4ADE80", "#16A34A")
            SceneTheme.WEATHER_EARTH -> Quad("#60A5FA", "#DBEAFE", "#34D399", "#10B981")
            SceneTheme.FANTASY_PARTY -> Quad("#E9D5FF", "#FCE7F3", "#A78BFA", "#7C3AED")
            SceneTheme.HEALTH_RESCUE -> Quad("#CCFBF1", "#F0FDFA", "#2DD4BF", "#0D9488")
            SceneTheme.SHOP_STYLE -> Quad("#FBCFE8", "#FCE7F3", "#F472B6", "#DB2777")
            SceneTheme.OFFICE_SOCIAL -> Quad("#BAE6FD", "#EFF6FF", "#60A5FA", "#2563EB")
        }
        paint.shader = LinearGradient(0f, 0f, 0f, h * 0.65f, Color.parseColor(s1), Color.parseColor(s2), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = LinearGradient(0f, h * 0.58f, 0f, h, Color.parseColor(g1), Color.parseColor(g2), Shader.TileMode.CLAMP)
        canvas.drawOval(-w * 0.15f, h * 0.56f, w * 1.15f, h * 1.45f, paint)
        paint.shader = null
        // Fluffy sunlit clouds
        paint.color = Color.argb(140, 255, 255, 255)
        canvas.drawCircle(w * 0.14f, h * 0.24f, h * 0.095f, paint)
        canvas.drawCircle(w * 0.21f, h * 0.22f, h * 0.115f, paint)
        canvas.drawCircle(w * 0.85f, h * 0.25f, h * 0.105f, paint)
    }

    private data class Quad(val a: String, val b: String, val c: String, val d: String)
}
