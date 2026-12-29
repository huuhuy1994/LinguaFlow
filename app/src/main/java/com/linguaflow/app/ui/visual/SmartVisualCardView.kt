package com.linguaflow.app.ui.visual

import com.linguaflow.app.ui.theme.KidsFonts
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.linguaflow.app.core.data.PictureNames
import com.linguaflow.app.core.model.DictEntry
import com.linguaflow.app.core.model.VisualType
import com.linguaflow.app.core.model.VocabItem
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class SmartVisualCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var visualType: VisualType = VisualType.DIRECT
    private var visualSpec: String = "DIRECT:📘"
    private var fallbackEmoji: String = "📘"
    private var darkMode: Boolean = false

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = KidsFonts.bold(context)
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val rect = RectF()
    /** Lọc mịn khi thu nhỏ tranh, để viền không bị răng cưa trên máy thật. */
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    /** 0,2 là ô vuông bo góc; 0,5 là hình tròn. */
    private var cornerShare = 0.20f

    fun setCircle(): SmartVisualCardView { cornerShare = 0.46f; invalidate(); return this }

    fun bind(item: VocabItem, isDark: Boolean = false) { setWord(item.en); bind(item.visualType, item.visualSpec, item.emoji, isDark) }

    fun bind(entry: DictEntry, isDark: Boolean = false) {
        setWord(entry.en)
        bindSpec(entry.visualSpec.takeIf { it.isNotBlank() && !it.startsWith("DIRECT:") } ?: "TOPIC:", entry.emoji, isDark)
    }

    fun bindSpec(spec: String, fallback: String = "📘", isDark: Boolean = false) {
        val inferred = when {
            spec.startsWith("SITUATION:") -> VisualType.SITUATION
            spec.startsWith("CONTRAST:") -> VisualType.CONTRAST
            spec.startsWith("COLOR:") || spec.startsWith("SHAPE:") || spec.startsWith("NUMBER:") ||
                spec.startsWith("CALENDAR:") || spec.startsWith("CLOCK:") || spec.startsWith("DIRECTION:") ||
                spec.startsWith("PLANET:") || spec.startsWith("WEATHER:") || spec.startsWith("COUNT_GROUP:") ||
                spec.startsWith("COLOR_MIX:") -> VisualType.PARAMETRIC
            else -> VisualType.DIRECT
        }
        bind(inferred, spec, fallback, isDark)
    }

    fun bind(type: VisualType, spec: String, emoji: String, isDark: Boolean = false) {
        visualType = type; visualSpec = spec; fallbackEmoji = emoji.ifBlank { "📘" }; darkMode = isDark
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 4f || h <= 4f) return

        val pad = min(w, h) * 0.04f
        rect.set(pad, pad, w - pad, h - pad)
        val r = min(w, h) * cornerShare

        val topC = if (darkMode) Color.parseColor("#2B3D70") else Color.WHITE
        val botC = if (darkMode) Color.parseColor("#22315C") else Color.parseColor("#F0F7FF")
        bgPaint.shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, topC, botC, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, r, r, bgPaint)

        strokePaint.strokeWidth = maxOf(1.5f, min(w, h) * 0.02f)
        strokePaint.color = if (darkMode) Color.argb(90, 255, 255, 255) else Color.argb(225, 255, 255, 255)
        canvas.drawRoundRect(rect, r, r, strokePaint)

        val cx = w / 2f; val cy = h / 2f; val size = min(w, h) * 0.76f

        if (visualSpec.startsWith("PREPOSITION:")) {
            drawPrepositionScene(canvas, rect, visualSpec.removePrefix("PREPOSITION:"))
            return
        }
        if (visualSpec.startsWith("TOPIC:")) {
            drawTopic(canvas, visualSpec.removePrefix("TOPIC:"))
            return
        }
        if (visualSpec.startsWith("ART:") || visualSpec.startsWith("KIN:")) {
            val artKey = visualSpec.substringAfter(':').substringBefore(':')
            // 1. Tranh trong hai gói tranh
            val webpBmp = ArtBitmapCache.getWebpBitmap(context, artKey)
            if (webpBmp != null) {
                val clip = Path().apply { addRoundRect(rect, r, r, Path.Direction.CW) }
                canvas.save()
                canvas.clipPath(clip)
                canvas.drawBitmap(webpBmp, null, rect, bitmapPaint)
                canvas.restore()
                strokePaint.strokeWidth = maxOf(1.5f, min(w, h) * 0.022f)
                strokePaint.color = if (darkMode) Color.argb(110, 255, 255, 255) else Color.argb(235, 255, 255, 255)
                canvas.drawRoundRect(rect, r, r, strokePaint)
                return
            }
            // 2. Từ không có tranh nhưng có biểu tượng thì dùng biểu tượng, dễ hiểu hơn ô chữ cái
            if (!PictureNames.canShow(visualSpec) && fallbackEmoji != "📘" && fallbackEmoji.none { it.isLetterOrDigit() }) {
                drawDirectEmoji(canvas, cx, cy, size)
                return
            }
            // 3. Hình vẽ bằng mã, không có thì ô chữ cái đầu
            val vecBmp = ArtBitmapCache.getOrRenderVectorBitmap(artKey, size.toInt().coerceAtLeast(96))
            if (vecBmp != null) {
                val dst = RectF(cx - size * 0.52f, cy - size * 0.52f, cx + size * 0.52f, cy + size * 0.52f)
                canvas.drawBitmap(vecBmp, null, dst, bitmapPaint)
                return
            }
        }
        if (visualSpec.startsWith("COUNT_GROUP:")) {
            drawCountGroup(canvas, rect, visualSpec.removePrefix("COUNT_GROUP:"))
            return
        }
        if (visualSpec.startsWith("COLOR_MIX:")) {
            drawColorMix(canvas, rect, visualSpec.removePrefix("COLOR_MIX:"))
            return
        }

        when (visualType) {
            VisualType.PARAMETRIC -> drawParametric(canvas, cx, cy, size)
            VisualType.CONTRAST -> drawContrast(canvas, rect)
            VisualType.SITUATION -> drawSituation(canvas, rect)
            VisualType.DIRECT -> drawDirectEmoji(canvas, cx, cy, size)
        }
    }

    /** Chữ cái đầu của từ, để ô "TOPIC:" và ô không tranh hiện đúng chữ của từ đó. */
    private var initial = ""
    fun setWord(en: String): SmartVisualCardView {
        initial = en.firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty(); invalidate(); return this
    }

    /**
     * Từ chưa có tranh riêng: chữ cái đầu thật to và một biểu tượng nhỏ cho biết từ thuộc lĩnh vực nào.
     * Không phóng to biểu tượng lên cả ô, để bé không tưởng đó là nghĩa của từ.
     */
    private fun drawTopic(canvas: Canvas, key: String) {
        val r = min(width, height) * cornerShare
        val hue = NUMBER_COLORS[(initial.firstOrNull()?.code ?: key.length) % NUMBER_COLORS.size]
        fillPaint.shader = null
        fillPaint.color = Color.argb(if (darkMode) 90 else 44, Color.red(hue), Color.green(hue), Color.blue(hue))
        canvas.drawRoundRect(rect, r, r, fillPaint)
        val side = min(rect.width(), rect.height())
        val icon = ArtBitmapCache.getWebpBitmap(context, key)
        textPaint.color = if (darkMode) NumberBlocks.lighten(hue) else hue
        textPaint.textSize = side * 0.62f
        val fm = textPaint.fontMetrics
        val shift = if (icon != null) side * 0.12f else 0f
        canvas.drawText(initial, rect.centerX() - shift, rect.centerY() - shift * 0.7f - (fm.ascent + fm.descent) / 2f, textPaint)
        if (icon == null) return
        val s = side * 0.44f
        val box = RectF(rect.right - s - side * 0.05f, rect.bottom - s - side * 0.05f, rect.right - side * 0.05f, rect.bottom - side * 0.05f)
        val ir = s * 0.28f
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(box, ir, ir, Path.Direction.CW) })
        canvas.drawBitmap(icon, null, box, bitmapPaint)
        canvas.restore()
        strokePaint.strokeWidth = side * 0.022f
        strokePaint.color = Color.WHITE
        canvas.drawRoundRect(box, ir, ir, strokePaint)
    }

    private fun drawPrepositionScene(canvas: Canvas, bounds: RectF, spec: String) {
        val parts = spec.split("|")
        val objKey = parts.getOrNull(0) ?: "cat"; val refKey = parts.getOrNull(1) ?: "box"; val prep = (parts.getOrNull(2) ?: "on").lowercase()
        val cx = bounds.centerX(); val cy = bounds.centerY(); val s = min(bounds.width(), bounds.height()) * 0.42f
        fun drawRef(rx: Float, ry: Float) {
            fillPaint.shader = null
            when (refKey) {
                "box" -> { fillPaint.color = Color.parseColor("#D97706"); canvas.drawRoundRect(rx - s * 0.65f, ry - s * 0.45f, rx + s * 0.65f, ry + s * 0.55f, 12f, 12f, fillPaint); fillPaint.color = Color.parseColor("#B45309"); canvas.drawRect(rx - s * 0.65f, ry - s * 0.45f, rx + s * 0.65f, ry - s * 0.22f, fillPaint) }
                "table" -> { fillPaint.color = Color.parseColor("#92400E"); canvas.drawRoundRect(rx - s * 0.85f, ry - s * 0.22f, rx + s * 0.85f, ry, 8f, 8f, fillPaint); canvas.drawRect(rx - s * 0.70f, ry, rx - s * 0.52f, ry + s * 0.68f, fillPaint); canvas.drawRect(rx + s * 0.52f, ry, rx + s * 0.70f, ry + s * 0.68f, fillPaint) }
                else -> if (!KidsArtRenderer.draw(canvas, refKey, rx, ry, s * 1.4f)) { fillPaint.color = Color.parseColor("#D97706"); canvas.drawRoundRect(rx - s * 0.6f, ry - s * 0.4f, rx + s * 0.6f, ry + s * 0.4f, 10f, 10f, fillPaint) }
            }
        }
        when (prep) {
            "on" -> { drawRef(cx, cy + s * 0.36f); KidsArtRenderer.draw(canvas, objKey, cx, cy - s * 0.38f, s * 1.15f) }
            "in" -> { KidsArtRenderer.draw(canvas, objKey, cx, cy - s * 0.14f, s * 1.05f); fillPaint.shader = null; fillPaint.color = Color.argb(220, 217, 119, 6); canvas.drawRoundRect(cx - s * 0.72f, cy + s * 0.02f, cx + s * 0.72f, cy + s * 0.78f, 12f, 12f, fillPaint) }
            "under" -> { drawRef(cx, cy - s * 0.20f); KidsArtRenderer.draw(canvas, objKey, cx, cy + s * 0.42f, s * 0.96f) }
            else -> { drawRef(cx - s * 0.58f, cy + s * 0.10f); KidsArtRenderer.draw(canvas, objKey, cx + s * 0.58f, cy + s * 0.14f, s * 1.05f) }
        }
    }

    private fun drawCountGroup(canvas: Canvas, bounds: RectF, spec: String) {
        val parts = spec.split("|")
        val count = (parts.getOrNull(0)?.toIntOrNull() ?: 3).coerceIn(1, 10)
        val itemKey = parts.getOrNull(1) ?: "apple"
        val cols = when {
            count <= 3 -> count
            count <= 6 -> 3
            else -> 4
        }
        val rows = (count + cols - 1) / cols
        val cellW = (bounds.width() * 0.86f) / cols
        val cellH = (bounds.height() * 0.82f) / rows
        val itemSize = min(cellW, cellH) * 0.92f
        val startX = bounds.centerX() - (cols * cellW) / 2f
        val startY = bounds.centerY() - (rows * cellH) / 2f

        for (i in 0 until count) {
            val row = i / cols
            val col = i % cols
            val itemsInThisRow = if (row == rows - 1 && count % cols != 0) count % cols else cols
            val rowOffset = ((cols - itemsInThisRow) * cellW) / 2f
            val ix = startX + rowOffset + (col + 0.5f) * cellW
            val iy = startY + (row + 0.5f) * cellH
            if (!KidsArtRenderer.draw(canvas, itemKey, ix, iy, itemSize)) {
                fillPaint.shader = null
                fillPaint.color = Color.parseColor("#3B82F6")
                canvas.drawCircle(ix, iy, itemSize * 0.35f, fillPaint)
            }
        }
    }

    private fun drawColorMix(canvas: Canvas, bounds: RectF, spec: String) {
        val parts = spec.split("|")
        val c1 = try { Color.parseColor(parts.getOrNull(0) ?: "#EF4444") } catch (_: Exception) { Color.RED }
        val c2 = try { Color.parseColor(parts.getOrNull(1) ?: "#2563EB") } catch (_: Exception) { Color.BLUE }
        val cRes = try { Color.parseColor(parts.getOrNull(2) ?: "#9333EA") } catch (_: Exception) { Color.MAGENTA }
        val showRes = parts.getOrNull(3) == "1"

        val cy = bounds.centerY()
        val dropR = min(bounds.width() * 0.13f, bounds.height() * 0.30f)
        val x1 = bounds.left + bounds.width() * 0.19f
        val xPlus = bounds.left + bounds.width() * 0.34f
        val x2 = bounds.left + bounds.width() * 0.49f
        val xEq = bounds.left + bounds.width() * 0.65f
        val x3 = bounds.left + bounds.width() * 0.81f

        fun droplet(x: Float, col: Int) {
            fillPaint.shader = null; fillPaint.color = col
            canvas.drawCircle(x, cy, dropR, fillPaint)
            fillPaint.color = Color.argb(145, 255, 255, 255)
            canvas.drawCircle(x - dropR * 0.30f, cy - dropR * 0.30f, dropR * 0.24f, fillPaint)
            strokePaint.color = if (darkMode) Color.argb(130, 255, 255, 255) else Color.argb(110, 30, 50, 90)
            strokePaint.strokeWidth = 2.5f
            canvas.drawCircle(x, cy, dropR, strokePaint)
        }

        droplet(x1, c1)
        droplet(x2, c2)

        textPaint.color = if (darkMode) Color.WHITE else Color.parseColor("#12224A")
        textPaint.textSize = dropR * 1.15f
        val fm = textPaint.fontMetrics
        val baseY = cy - (fm.ascent + fm.descent) / 2f
        canvas.drawText("+", xPlus, baseY, textPaint)
        canvas.drawText("=", xEq, baseY, textPaint)

        if (showRes) {
            droplet(x3, cRes)
        } else {
            fillPaint.shader = null
            fillPaint.color = if (darkMode) Color.argb(120, 148, 163, 184) else Color.argb(120, 203, 213, 225)
            canvas.drawCircle(x3, cy, dropR, fillPaint)
            canvas.drawText("?", x3, baseY, textPaint)
        }
    }

    private fun drawDirectEmoji(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        fillPaint.shader = null
        fillPaint.color = if (darkMode) Color.argb(48, 96, 165, 250) else Color.argb(40, 59, 130, 246)
        canvas.drawCircle(cx, cy, size * 0.44f, fillPaint)
        val rawSym = visualSpec.removePrefix("DIRECT:").ifBlank { fallbackEmoji }
        val sym = if (rawSym.contains(":")) fallbackEmoji else rawSym
        textPaint.color = if (darkMode) Color.WHITE else Color.parseColor("#12224A")
        textPaint.textSize = size * 0.66f
        val fm = textPaint.fontMetrics
        canvas.drawText(sym, cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    private fun drawParametric(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        val parts = visualSpec.split(":", limit = 2)
        val kind = parts.getOrNull(0)?.uppercase() ?: ""
        val arg = parts.getOrNull(1) ?: ""
        when (kind) {
            "COLOR" -> drawColorDroplet(canvas, cx, cy, size, arg)
            "SHAPE" -> drawGeometricShape(canvas, cx, cy, size, arg)
            "NUMBER" -> drawNumberCard(canvas, cx, cy, size, arg)
            "CALENDAR" -> drawCalendarPage(canvas, cx, cy, size, arg)
            "CLOCK" -> drawClockFace(canvas, cx, cy, size, arg)
            "DIRECTION" -> drawDirectionSign(canvas, cx, cy, size, arg)
            "PLANET" -> drawPlanet(canvas, cx, cy, size, arg)
            "WEATHER" -> drawWeather(canvas, cx, cy, size, arg)
            else -> drawDirectEmoji(canvas, cx, cy, size)
        }
    }

    private fun drawColorDroplet(canvas: Canvas, cx: Float, cy: Float, size: Float, hex: String) {
        val base = try { Color.parseColor(hex) } catch (_: Exception) { Color.parseColor("#3B82F6") }
        val r = size * 0.40f
        fillPaint.shader = LinearGradient(cx - r, cy - r, cx + r, cy + r, lighten(base, 0.10f), darken(base, 0.07f), Shader.TileMode.CLAMP)
        // Chỉ đổ bóng rất nhẹ: đây là mẫu màu, bé phải thấy đúng màu đang học
        canvas.drawCircle(cx, cy, r, fillPaint); fillPaint.shader = null
        fillPaint.color = Color.argb(120, 255, 255, 255)
        canvas.drawOval(cx - r * 0.55f, cy - r * 0.62f, cx - r * 0.05f, cy - r * 0.22f, fillPaint)
        strokePaint.color = if (darkMode) Color.argb(140, 255, 255, 255) else Color.argb(110, 30, 50, 90)
        strokePaint.strokeWidth = size * 0.035f
        canvas.drawCircle(cx, cy, r, strokePaint)
    }

    private fun drawGeometricShape(canvas: Canvas, cx: Float, cy: Float, size: Float, shape: String) {
        val half = size * 0.38f
        val color = when (shape) {
            "CIRCLE" -> Color.parseColor("#3B82F6")
            "SQUARE" -> Color.parseColor("#10B981")
            "TRIANGLE" -> Color.parseColor("#F59E0B")
            "STAR" -> Color.parseColor("#EAB308")
            "HEART" -> Color.parseColor("#EF4444")
            "RECTANGLE" -> Color.parseColor("#6366F1")
            "OVAL" -> Color.parseColor("#EC4899")
            else -> Color.parseColor("#0EA5E9")
        }
        fillPaint.shader = LinearGradient(cx - half, cy - half, cx + half, cy + half, lighten(color, 0.2f), darken(color, 0.18f), Shader.TileMode.CLAMP)
        when (shape) {
            "CIRCLE" -> canvas.drawCircle(cx, cy, half, fillPaint)
            "SQUARE" -> canvas.drawRoundRect(cx - half, cy - half, cx + half, cy + half, half * 0.16f, half * 0.16f, fillPaint)
            "RECTANGLE" -> canvas.drawRoundRect(cx - half * 1.15f, cy - half * 0.72f, cx + half * 1.15f, cy + half * 0.72f, half * 0.15f, half * 0.15f, fillPaint)
            "OVAL" -> canvas.drawOval(cx - half * 1.1f, cy - half * 0.72f, cx + half * 1.1f, cy + half * 0.72f, fillPaint)
            "TRIANGLE" -> canvas.drawPath(Path().apply {
                moveTo(cx, cy - half); lineTo(cx + half, cy + half * 0.85f); lineTo(cx - half, cy + half * 0.85f); close()
            }, fillPaint)
            "STAR" -> KidsArtRenderer.draw(canvas, "star", cx, cy, size)
            "HEART" -> KidsArtRenderer.draw(canvas, "heart", cx, cy, size)
            else -> canvas.drawRoundRect(cx - half * 0.85f, cy - half * 0.85f, cx + half * 0.85f, cy + half * 0.85f, half * 0.2f, half * 0.2f, fillPaint)
        }
        fillPaint.shader = null
    }

    /** Thẻ số: nền màu tươi, chữ số to tô màu theo hàng trăm, chục, đơn vị và khối xếp bên dưới để thấy được số lượng. */
    private fun drawNumberCard(canvas: Canvas, cx: Float, cy: Float, size: Float, numStr: String) {
        val n = numStr.toIntOrNull()
        val hue = NUMBER_COLORS[(if (n != null) n / 10 + n % 10 else numStr.sumOf { it.code }) % NUMBER_COLORS.size]
        val r = min(width, height) * cornerShare
        fillPaint.shader = null
        fillPaint.color = Color.argb(if (darkMode) 70 else 38, Color.red(hue), Color.green(hue), Color.blue(hue))
        canvas.drawRoundRect(rect, r, r, fillPaint)

        val blocks = n != null && n in 1..100
        textPaint.textSize = when { numStr.length <= 2 -> size * (if (blocks) 0.60f else 0.66f); numStr.length == 3 -> size * (if (blocks) 0.48f else 0.44f); else -> size * 0.32f }
        val fm = textPaint.fontMetrics
        val ty = (if (blocks) cy - size * 0.24f else cy) - (fm.ascent + fm.descent) / 2f
        if (n != null && n > 10) {
            var x = cx - textPaint.measureText(numStr) / 2f
            numStr.forEachIndexed { i, ch ->
                val w = textPaint.measureText(ch.toString())
                textPaint.color = NumberBlocks.digitColor(n, i, darkMode)
                canvas.drawText(ch.toString(), x + w / 2f, ty, textPaint)
                x += w
            }
        } else {
            textPaint.color = if (darkMode) NumberBlocks.lighten(hue) else hue
            canvas.drawText(numStr, cx, ty, textPaint)
        }
        if (blocks) {
            val half = size * 0.56f
            NumberBlocks.upTo100(canvas, RectF(cx - half, cy + size * 0.06f, cx + half, cy + size * 0.58f), n!!, hue)
        }
    }

    private fun drawCalendarPage(canvas: Canvas, cx: Float, cy: Float, size: Float, arg: String) {
        val parts = arg.split("|")
        val dayShort = parts.getOrNull(0) ?: "MON"; val dayVi = parts.getOrNull(1) ?: ""
        val halfW = size * 0.44f; val halfH = size * 0.44f; val cr = size * 0.12f
        fillPaint.shader = null; fillPaint.color = if (darkMode) Color.parseColor("#1E293B") else Color.WHITE
        canvas.drawRoundRect(cx - halfW, cy - halfH, cx + halfW, cy + halfH, cr, cr, fillPaint)
        fillPaint.color = if (dayShort == "SAT" || dayShort == "SUN") Color.parseColor("#EF4444") else Color.parseColor("#2563EB")
        canvas.drawRoundRect(cx - halfW, cy - halfH, cx + halfW, cy - halfH + halfH * 0.56f, cr, cr, fillPaint)
        canvas.drawRect(cx - halfW, cy - halfH + halfH * 0.3f, cx + halfW, cy - halfH + halfH * 0.56f, fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawCircle(cx - halfW * 0.5f, cy - halfH * 0.72f, size * 0.04f, fillPaint)
        canvas.drawCircle(cx + halfW * 0.5f, cy - halfH * 0.72f, size * 0.04f, fillPaint)
        textPaint.color = if (darkMode) Color.WHITE else Color.parseColor("#0F172A")
        textPaint.textSize = size * 0.28f; canvas.drawText(dayShort, cx, cy + size * 0.14f, textPaint)
        if (dayVi.isNotEmpty()) {
            subPaint.color = if (darkMode) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")
            subPaint.textSize = size * 0.13f; canvas.drawText(dayVi, cx, cy + size * 0.34f, subPaint)
        }
    }

    private fun drawClockFace(canvas: Canvas, cx: Float, cy: Float, size: Float, timeStr: String) {
        val parts = timeStr.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 7; val minute = parts.getOrNull(1)?.toIntOrNull() ?: 30
        val r = size * 0.42f
        fillPaint.shader = null; fillPaint.color = if (darkMode) Color.parseColor("#1E293B") else Color.WHITE
        canvas.drawCircle(cx, cy, r, fillPaint)
        strokePaint.color = Color.parseColor("#2563EB"); strokePaint.strokeWidth = size * 0.045f; canvas.drawCircle(cx, cy, r, strokePaint)
        strokePaint.strokeWidth = size * 0.025f; strokePaint.color = if (darkMode) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")
        for (i in 0 until 12) {
            val a = i * PI / 6.0; val r1 = if (i % 3 == 0) r * 0.74f else r * 0.82f; val r2 = r * 0.90f
            canvas.drawLine(cx + (r1 * cos(a)).toFloat(), cy + (r1 * sin(a)).toFloat(), cx + (r2 * cos(a)).toFloat(), cy + (r2 * sin(a)).toFloat(), strokePaint)
        }
        val hAngle = ((hour % 12) + minute / 60.0) * (PI / 6.0) - PI / 2.0
        strokePaint.strokeCap = Paint.Cap.ROUND; strokePaint.strokeWidth = size * 0.055f; strokePaint.color = if (darkMode) Color.WHITE else Color.parseColor("#0F172A")
        canvas.drawLine(cx, cy, cx + (r * 0.48f * cos(hAngle)).toFloat(), cy + (r * 0.48f * sin(hAngle)).toFloat(), strokePaint)
        val mAngle = minute * (PI / 30.0) - PI / 2.0
        strokePaint.strokeWidth = size * 0.036f; strokePaint.color = Color.parseColor("#EF4444")
        canvas.drawLine(cx, cy, cx + (r * 0.70f * cos(mAngle)).toFloat(), cy + (r * 0.70f * sin(mAngle)).toFloat(), strokePaint)
        fillPaint.color = Color.parseColor("#2563EB"); canvas.drawCircle(cx, cy, size * 0.05f, fillPaint)
    }

    private fun drawDirectionSign(canvas: Canvas, cx: Float, cy: Float, size: Float, dir: String) {
        val r = size * 0.42f
        fillPaint.shader = LinearGradient(cx - r, cy - r, cx + r, cy + r, Color.parseColor("#3B82F6"), Color.parseColor("#1D4ED8"), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r, fillPaint); fillPaint.shader = null
        textPaint.color = Color.WHITE; textPaint.textSize = size * 0.50f
        val fm = textPaint.fontMetrics
        canvas.drawText(when (dir) { "LEFT" -> "⬅"; "RIGHT" -> "➡"; else -> "⬆" }, cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    private fun drawPlanet(canvas: Canvas, cx: Float, cy: Float, size: Float, planet: String) {
        val r = size * 0.34f
        val (c1, c2) = when (planet) {
            "MARS" -> Color.parseColor("#F97316") to Color.parseColor("#B91C1C")
            "JUPITER" -> Color.parseColor("#FDE68A") to Color.parseColor("#D97706")
            "SATURN" -> Color.parseColor("#FCD34D") to Color.parseColor("#B45309")
            "EARTH" -> Color.parseColor("#38BDF8") to Color.parseColor("#1D4ED8")
            "VENUS" -> Color.parseColor("#FDE047") to Color.parseColor("#EA580C")
            "MERCURY" -> Color.parseColor("#CBD5E1") to Color.parseColor("#64748B")
            "NEPTUNE" -> Color.parseColor("#60A5FA") to Color.parseColor("#1E3A8A")
            "SUN" -> Color.parseColor("#FEF08A") to Color.parseColor("#F97316")
            else -> Color.parseColor("#E2E8F0") to Color.parseColor("#94A3B8")
        }
        fillPaint.shader = LinearGradient(cx - r, cy - r, cx + r, cy + r, c1, c2, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r, fillPaint); fillPaint.shader = null
        if (planet == "SATURN") {
            strokePaint.color = Color.argb(210, 253, 224, 71); strokePaint.strokeWidth = size * 0.055f
            canvas.save(); canvas.rotate(-22f, cx, cy)
            canvas.drawOval(cx - r * 1.55f, cy - r * 0.38f, cx + r * 1.55f, cy + r * 0.38f, strokePaint)
            canvas.restore()
        } else if (planet == "JUPITER") {
            fillPaint.color = Color.argb(120, 180, 83, 9)
            canvas.drawRoundRect(cx - r * 0.85f, cy - r * 0.25f, cx + r * 0.85f, cy - r * 0.05f, 8f, 8f, fillPaint)
            canvas.drawRoundRect(cx - r * 0.80f, cy + r * 0.12f, cx + r * 0.80f, cy + r * 0.30f, 8f, 8f, fillPaint)
        } else if (planet == "EARTH") {
            fillPaint.color = Color.parseColor("#22C55E")
            canvas.drawCircle(cx - r * 0.25f, cy - r * 0.15f, r * 0.32f, fillPaint)
            canvas.drawCircle(cx + r * 0.3f, cy + r * 0.25f, r * 0.24f, fillPaint)
        }
    }

    private fun drawWeather(canvas: Canvas, cx: Float, cy: Float, size: Float, kind: String) {
        val webpKey = when (kind.uppercase()) {
            "RAINY" -> "rain"
            "SUNNY" -> "sunny"
            "CLOUDY" -> "cloudy"
            "WINDY" -> "windy"
            "SNOWY" -> "snowy"
            "RAINBOW" -> "rainbow"
            "EARTHQUAKE" -> "earthquake"
            "FLOOD" -> "flood"
            "DROUGHT" -> "drought"
            "HURRICANE" -> "hurricane"
            "TSUNAMI" -> "tsunami"
            else -> kind.lowercase()
        }
        val bmp = ArtBitmapCache.getWebpBitmap(context, webpKey)
        if (bmp != null) {
            val r = min(width.toFloat(), height.toFloat()) * 0.20f
            val clip = Path().apply { addRoundRect(rect, r, r, Path.Direction.CW) }
            canvas.save(); canvas.clipPath(clip)
            canvas.drawBitmap(bmp, null, rect, null)
            canvas.restore()
            return
        }
        fillPaint.shader = null
        when (kind) {
            "RAINBOW" -> KidsArtRenderer.draw(canvas, "rainbow", cx, cy, size)
            "SUNNY" -> KidsArtRenderer.draw(canvas, "sun", cx, cy, size)
            "CLOUDY" -> KidsArtRenderer.draw(canvas, "cloud", cx, cy, size)
            "EARTHQUAKE" -> {
                fillPaint.color = Color.parseColor("#92400E")
                canvas.drawRoundRect(cx - size * 0.42f, cy + size * 0.05f, cx + size * 0.42f, cy + size * 0.40f, 10f, 10f, fillPaint)
                strokePaint.color = Color.parseColor("#FEF08A"); strokePaint.strokeWidth = size * 0.05f
                canvas.drawPath(Path().apply {
                    moveTo(cx - size * 0.05f, cy + size * 0.05f); lineTo(cx + size * 0.08f, cy + size * 0.18f)
                    lineTo(cx - size * 0.06f, cy + size * 0.30f); lineTo(cx + size * 0.04f, cy + size * 0.40f)
                }, strokePaint)
                strokePaint.color = Color.parseColor("#EF4444")
                canvas.drawPath(Path().apply {
                    moveTo(cx - size * 0.38f, cy - size * 0.15f); lineTo(cx - size * 0.20f, cy - size * 0.15f)
                    lineTo(cx - size * 0.10f, cy - size * 0.36f); lineTo(cx + size * 0.04f, cy)
                    lineTo(cx + size * 0.16f, cy - size * 0.26f); lineTo(cx + size * 0.38f, cy - size * 0.15f)
                }, strokePaint)
            }
            "FLOOD" -> {
                fillPaint.color = Color.parseColor("#DC2626")
                canvas.drawPath(Path().apply { moveTo(cx, cy - size * 0.36f); lineTo(cx + size * 0.28f, cy - size * 0.08f); lineTo(cx - size * 0.28f, cy - size * 0.08f); close() }, fillPaint)
                fillPaint.color = Color.parseColor("#0284C7")
                canvas.drawRoundRect(cx - size * 0.44f, cy - size * 0.02f, cx + size * 0.44f, cy + size * 0.38f, 14f, 14f, fillPaint)
                strokePaint.color = Color.parseColor("#BAE6FD"); strokePaint.strokeWidth = size * 0.045f
                canvas.drawLine(cx - size * 0.30f, cy + size * 0.12f, cx + size * 0.30f, cy + size * 0.12f, strokePaint)
                canvas.drawLine(cx - size * 0.22f, cy + size * 0.25f, cx + size * 0.22f, cy + size * 0.25f, strokePaint)
            }
            "HURRICANE" -> {
                strokePaint.color = Color.parseColor("#0EA5E9"); strokePaint.strokeWidth = size * 0.055f
                for (k in 0..2) {
                    val rr = size * (0.14f + k * 0.12f)
                    canvas.drawArc(cx - rr, cy - rr, cx + rr, cy + rr, k * 60f, 240f, false, strokePaint)
                }
            }
            "TSUNAMI" -> {
                fillPaint.color = Color.parseColor("#0369A1")
                canvas.drawPath(Path().apply {
                    moveTo(cx - size * 0.42f, cy + size * 0.36f)
                    cubicTo(cx - size * 0.30f, cy - size * 0.45f, cx + size * 0.20f, cy - size * 0.45f, cx + size * 0.30f, cy - size * 0.10f)
                    cubicTo(cx + size * 0.10f, cy - size * 0.18f, cx + size * 0.08f, cy + size * 0.15f, cx + size * 0.42f, cy + size * 0.36f)
                    close()
                }, fillPaint)
            }
            "DROUGHT" -> {
                fillPaint.color = Color.parseColor("#F59E0B"); canvas.drawCircle(cx + size * 0.18f, cy - size * 0.20f, size * 0.16f, fillPaint)
                fillPaint.color = Color.parseColor("#D97706")
                canvas.drawRoundRect(cx - size * 0.42f, cy + size * 0.10f, cx + size * 0.42f, cy + size * 0.38f, 10f, 10f, fillPaint)
            }
            else -> drawDirectEmoji(canvas, cx, cy, size)
        }
    }

    private fun drawContrast(canvas: Canvas, bounds: RectF) {
        val parts = visualSpec.removePrefix("CONTRAST:").split("|")
        val target = parts.getOrNull(0) ?: ""; val opp = parts.getOrNull(1) ?: ""
        val cx = bounds.centerX(); val cy = bounds.centerY(); val h = bounds.height()
        fillPaint.shader = LinearGradient(bounds.left, bounds.top, bounds.right, cy, Color.parseColor("#3B82F6"), Color.parseColor("#2563EB"), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(bounds.left + 8f, bounds.top + 8f, bounds.right - 8f, cy - 3f, 14f, 14f, fillPaint)
        fillPaint.shader = null
        textPaint.color = Color.WHITE; textPaint.textSize = (h * 0.22f).coerceIn(18f, 44f)
        canvas.drawText(target.uppercase(), cx, cy - h * 0.16f, textPaint)
        fillPaint.color = if (darkMode) Color.argb(90, 148, 163, 184) else Color.argb(65, 100, 116, 139)
        canvas.drawRoundRect(bounds.left + 8f, cy + 4f, bounds.right - 8f, bounds.bottom - 8f, 14f, 14f, fillPaint)
        subPaint.color = if (darkMode) Color.parseColor("#CBD5E1") else Color.parseColor("#475569")
        subPaint.textSize = (h * 0.16f).coerceIn(14f, 32f)
        canvas.drawText(if (opp.isNotBlank()) "≠ $opp" else fallbackEmoji, cx, cy + h * 0.27f, subPaint)
    }

    private fun drawSituation(canvas: Canvas, bounds: RectF) {
        val parts = visualSpec.removePrefix("SITUATION:").split("|")
        val badge = parts.getOrNull(0) ?: fallbackEmoji; val caption = parts.getOrNull(1) ?: ""
        val cx = bounds.centerX(); val cy = bounds.centerY(); val h = bounds.height()
        fillPaint.shader = LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom, Color.parseColor("#6366F1"), Color.parseColor("#3B82F6"), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(bounds.left + bounds.width() * 0.08f, bounds.top + h * 0.16f, bounds.right - bounds.width() * 0.08f, cy + h * 0.10f, 16f, 16f, fillPaint)
        fillPaint.shader = null
        textPaint.color = Color.WHITE; textPaint.textSize = (if (badge.length > 7) h * 0.16f else h * 0.22f).coerceIn(15f, 42f)
        canvas.drawText(badge, cx, cy - h * 0.02f, textPaint)
        if (caption.isNotEmpty()) {
            subPaint.color = if (darkMode) Color.parseColor("#E2E8F0") else Color.parseColor("#1E3A8A")
            subPaint.textSize = (if (caption.length > 10) h * 0.12f else h * 0.145f).coerceIn(11f, 26f)
            canvas.drawText(caption, cx, bounds.bottom - h * 0.14f, subPaint)
        }
    }

    private fun lighten(c: Int, f: Float) = Color.rgb(
        (Color.red(c) + (255 - Color.red(c)) * f).toInt().coerceIn(0, 255),
        (Color.green(c) + (255 - Color.green(c)) * f).toInt().coerceIn(0, 255),
        (Color.blue(c) + (255 - Color.blue(c)) * f).toInt().coerceIn(0, 255)
    )
    private fun darken(c: Int, f: Float) = Color.rgb(
        (Color.red(c) * (1f - f)).toInt().coerceIn(0, 255),
        (Color.green(c) * (1f - f)).toInt().coerceIn(0, 255),
        (Color.blue(c) * (1f - f)).toInt().coerceIn(0, 255)
    )

    private companion object {
        val NUMBER_COLORS = listOf("#E5484D", "#2F80ED", "#12A150", "#8B5CF6", "#D6409F", "#0E9AA7", "#E8590C", "#3B5BDB", "#C2850C", "#7048E8").map { Color.parseColor(it) }
    }
}
