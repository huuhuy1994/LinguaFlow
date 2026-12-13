package com.linguaflow.app.ui.visual

import android.graphics.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Upgraded 2.5D Storybook Vector Renderer (v5.0) for all remaining curriculum words beyond the 195 WebP assets:
 * - Soft dark-chocolate outlines, warm pastel radial/linear fills, glossy specular dots & semantic visual symbols
 * - Covers flags (Vietnam, Japan, Korea, America, England), science/chemistry/STEM, emergency/health,
 *   circus/chess/sports, senses/body, travel/airport/hotel/bank/restaurant, and semantic action cards!
 * - Guarantees ZERO ugly raw system emojis across all 530 core words & 1,000 lessons.
 */
object KidsVectorFallbackRenderer {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    fun draw(canvas: Canvas, rawKey: String, cx: Float, cy: Float, size: Float): Boolean {
        val k = rawKey.trim().lowercase()
        val r = size * 0.46f
        stroke.color = Color.parseColor("#3B2F2F")
        stroke.strokeWidth = maxOf(2.2f, r * 0.065f)

        return when (k) {
            // ===== FLAGS (Countries) =====
            "vietnam" -> { drawFlagBase(canvas, cx, cy, r, "#DA251D"); drawStar5(canvas, cx, cy, r * 0.42f, Color.parseColor("#FFCD00")); true }
            "japan" -> { drawFlagBase(canvas, cx, cy, r, "#FFFFFF"); fill.color = Color.parseColor("#BC002D"); canvas.drawCircle(cx, cy, r * 0.36f, fill); true }
            "korea" -> {
                drawFlagBase(canvas, cx, cy, r, "#FFFFFF")
                fill.color = Color.parseColor("#CD2E3A"); canvas.drawArc(cx - r * 0.34f, cy - r * 0.34f, cx + r * 0.34f, cy + r * 0.34f, 180f, 180f, true, fill)
                fill.color = Color.parseColor("#0047A0"); canvas.drawArc(cx - r * 0.34f, cy - r * 0.34f, cx + r * 0.34f, cy + r * 0.34f, 0f, 180f, true, fill)
                true
            }
            "america" -> {
                drawFlagBase(canvas, cx, cy, r, "#FFFFFF")
                fill.color = Color.parseColor("#B22234")
                for (i in 0..3) canvas.drawRect(cx - r * 0.85f, cy - r * 0.56f + i * r * 0.30f, cx + r * 0.85f, cy - r * 0.42f + i * r * 0.30f, fill)
                fill.color = Color.parseColor("#3C3B6E"); canvas.drawRect(cx - r * 0.85f, cy - r * 0.56f, cx - r * 0.05f, cy + r * 0.04f, fill)
                drawStar5(canvas, cx - r * 0.45f, cy - r * 0.26f, r * 0.18f, Color.WHITE)
                true
            }
            "england" -> {
                drawFlagBase(canvas, cx, cy, r, "#012169")
                stroke.color = Color.WHITE; stroke.strokeWidth = r * 0.24f
                canvas.drawLine(cx - r * 0.82f, cy, cx + r * 0.82f, cy, stroke); canvas.drawLine(cx, cy - r * 0.55f, cx, cy + r * 0.55f, stroke)
                stroke.color = Color.parseColor("#C8102E"); stroke.strokeWidth = r * 0.13f
                canvas.drawLine(cx - r * 0.82f, cy, cx + r * 0.82f, cy, stroke); canvas.drawLine(cx, cy - r * 0.55f, cx, cy + r * 0.55f, stroke)
                true
            }
            // ===== SCIENCE, CHEMISTRY, STEM & ENERGY =====
            "acid", "beaker", "mixture", "reaction" -> { drawFlask(canvas, cx, cy, r, if (k == "acid") "#84CC16" else if (k == "reaction") "#F97316" else "#38BDF8"); true }
            "electricity", "power", "circuit", "sensor", "motor", "machine", "invention" -> { drawLightningGear(canvas, cx, cy, r, k); true }
            "code", "program", "internet" -> { drawCodeGlobe(canvas, cx, cy, r, k); true }
            "solar panel", "wind turbine", "greenhouse", "carbon", "air", "soil", "seed", "grow" -> { drawEcoScene(canvas, cx, cy, r, k); true }
            // ===== HEALTH, EMERGENCY & RESCUE =====
            "ambulance", "tow truck", "police", "emergency", "rescue", "roadside assistance" -> { drawEmergencyBadge(canvas, cx, cy, r, k); true }
            "bandage", "first aid", "medicine", "ice pack", "wound", "recover" -> { drawHealthKit(canvas, cx, cy, r, k); true }
            // ===== SPORTS, GAMES, CHESS & PLAYGROUND =====
            "chess", "checkmate", "opponent", "board" -> { drawChessCrown(canvas, cx, cy, r); true }
            "olympics", "competition", "athlete", "race", "torch", "record" -> { drawTrophyTorch(canvas, cx, cy, r, k); true }
            "exercise", "workout", "treadmill", "stretch", "trainer", "jump rope", "hopscotch", "tag", "hide and seek" -> { drawActiveKidBadge(canvas, cx, cy, r, k); true }
            // ===== ARTS, MUSIC, CIRCUS & STORYTELLING =====
            "palette", "paintbrush", "paint", "canvas", "color", "sculpture", "exhibition", "style" -> { drawArtPalette(canvas, cx, cy, r); true }
            "trumpet", "microphone", "rhythm", "tune", "clap", "applause", "dance" -> { drawMusicBadge(canvas, cx, cy, r, k); true }
            "acrobat", "juggler", "tightrope", "parade", "festival", "costume", "cape", "mask", "audience" -> { drawCircusStar(canvas, cx, cy, r); true }
            "pyramid", "pharaoh", "mummy", "ancient", "fossil", "landmark", "monument", "statue", "tower", "wonder", "treasure" -> { drawHistoryMonument(canvas, cx, cy, r, k); true }
            // ===== TRAVEL, CITY, SHOPPING & DAILY LIFE =====
            "bus stop", "platform", "flight", "gate", "timetable", "ticket machine", "elevator", "map", "sightseeing", "souvenir", "country" -> { drawTravelBadge(canvas, cx, cy, r, k); true }
            "cash", "bill", "receipt", "tip", "teller", "membership", "cart", "basket", "order", "menu", "waiter", "deliver", "delivery", "package", "stamp", "address", "weigh" -> { drawShopMoneyBadge(canvas, cx, cy, r, k); true }
            "key", "furnished", "landlord", "rental", "license", "wheel", "flat tire", "breakdown", "mechanic" -> { drawKeyCarBadge(canvas, cx, cy, r, k); true }
            "haircut", "trim", "swimsuit", "sand", "sandcastle", "shell", "wave", "fountain", "trash", "bubble", "footprint", "tail", "roar", "parrot" -> { drawPlayfulObjectBadge(canvas, cx, cy, r, k); true }
            "face", "eyebrow", "tongue", "chin", "see", "hear", "smell", "taste", "touch" -> { drawSenseFaceBadge(canvas, cx, cy, r, k); true }
            "article", "author", "headline", "journalist", "photographer", "character", "dream", "future", "discover", "speech", "presentation", "resume", "business card", "colleague", "contact", "deadline", "chat", "message", "phone call", "missed call", "voicemail", "receptionist", "shelf", "stranger", "kindness", "charity", "donate", "volunteer", "help", "tradition", "season", "fire", "melt" -> {
                drawStoryConceptMedallion(canvas, cx, cy, r, k); true
            }
            else -> {
                // Universal warm 2.5D illustrated storybook badge for ANY remaining/abstract word (NEVER ugly dark emoji!)
                drawStoryConceptMedallion(canvas, cx, cy, r, k)
                true
            }
        }
    }

    private fun drawPastelBackdrop(canvas: Canvas, cx: Float, cy: Float, r: Float, topHex: String, botHex: String) {
        fill.shader = LinearGradient(cx, cy - r, cx, cy + r, Color.parseColor(topHex), Color.parseColor(botHex), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r * 0.96f, fill)
        fill.shader = null
    }

    private fun drawFlagBase(canvas: Canvas, cx: Float, cy: Float, r: Float, hex: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#E0F2FE", "#BAE6FD")
        fill.color = Color.parseColor(hex)
        canvas.drawRoundRect(cx - r * 0.85f, cy - r * 0.56f, cx + r * 0.85f, cy + r * 0.56f, r * 0.14f, r * 0.14f, fill)
        stroke.color = Color.parseColor("#334155"); stroke.strokeWidth = maxOf(2f, r * 0.055f)
        canvas.drawRoundRect(cx - r * 0.85f, cy - r * 0.56f, cx + r * 0.85f, cy + r * 0.56f, r * 0.14f, r * 0.14f, stroke)
    }

    private fun drawStar5(canvas: Canvas, cx: Float, cy: Float, rad: Float, color: Int) {
        fill.color = color
        val p = Path()
        for (i in 0 until 10) {
            val rr = if (i % 2 == 0) rad else rad * 0.42f
            val a = -PI / 2 + i * PI / 5
            val x = cx + (rr * cos(a)).toFloat(); val y = cy + (rr * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close(); canvas.drawPath(p, fill)
    }

    private fun drawFlask(canvas: Canvas, cx: Float, cy: Float, r: Float, liquidHex: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#F3E8FF", "#E0E7FF")
        val body = Path().apply {
            moveTo(cx - r * 0.22f, cy - r * 0.68f); lineTo(cx + r * 0.22f, cy - r * 0.68f)
            lineTo(cx + r * 0.22f, cy - r * 0.24f); lineTo(cx + r * 0.66f, cy + r * 0.62f)
            quadTo(cx + r * 0.70f, cy + r * 0.76f, cx + r * 0.52f, cy + r * 0.76f)
            lineTo(cx - r * 0.52f, cy + r * 0.76f); quadTo(cx - r * 0.70f, cy + r * 0.76f, cx - r * 0.66f, cy + r * 0.62f)
            lineTo(cx - r * 0.22f, cy - r * 0.24f); close()
        }
        fill.color = Color.WHITE; canvas.drawPath(body, fill)
        val liq = Path().apply {
            moveTo(cx - r * 0.42f, cy + r * 0.16f); lineTo(cx + r * 0.42f, cy + r * 0.16f)
            lineTo(cx + r * 0.62f, cy + r * 0.66f); lineTo(cx - r * 0.62f, cy + r * 0.66f); close()
        }
        fill.color = Color.parseColor(liquidHex); canvas.drawPath(liq, fill)
        canvas.drawPath(body, stroke)
        fill.color = Color.parseColor(liquidHex)
        canvas.drawCircle(cx - r * 0.14f, cy - r * 0.84f, r * 0.10f, fill)
        canvas.drawCircle(cx + r * 0.18f, cy - r * 0.78f, r * 0.08f, fill)
    }

    private fun drawLightningGear(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#FEF9C3", "#FFEDD5")
        if (k in listOf("electricity", "power")) {
            val bolt = Path().apply {
                moveTo(cx + r * 0.14f, cy - r * 0.76f); lineTo(cx - r * 0.46f, cy + r * 0.08f)
                lineTo(cx + r * 0.04f, cy + r * 0.08f); lineTo(cx - r * 0.18f, cy + r * 0.78f)
                lineTo(cx + r * 0.48f, cy - r * 0.10f); lineTo(cx - r * 0.02f, cy - r * 0.10f); close()
            }
            fill.color = Color.parseColor("#FACC15"); canvas.drawPath(bolt, fill); canvas.drawPath(bolt, stroke)
        } else {
            fill.color = Color.parseColor("#38BDF8"); canvas.drawCircle(cx, cy, r * 0.56f, fill); canvas.drawCircle(cx, cy, r * 0.56f, stroke)
            fill.color = Color.WHITE; canvas.drawCircle(cx, cy, r * 0.24f, fill); canvas.drawCircle(cx, cy, r * 0.24f, stroke)
            for (i in 0 until 8) {
                val a = i * PI / 4
                fill.color = Color.parseColor("#0284C7")
                canvas.drawCircle(cx + (r * 0.62f * cos(a)).toFloat(), cy + (r * 0.62f * sin(a)).toFloat(), r * 0.13f, fill)
            }
        }
    }

    private fun drawCodeGlobe(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#DBEAFE", "#E0E7FF")
        if (k == "internet") {
            fill.color = Color.parseColor("#38BDF8"); canvas.drawCircle(cx, cy, r * 0.66f, fill); canvas.drawCircle(cx, cy, r * 0.66f, stroke)
            canvas.drawOval(cx - r * 0.34f, cy - r * 0.66f, cx + r * 0.34f, cy + r * 0.66f, stroke)
            canvas.drawLine(cx - r * 0.66f, cy, cx + r * 0.66f, cy, stroke)
        } else {
            fill.color = Color.parseColor("#1E293B"); canvas.drawRoundRect(cx - r * 0.74f, cy - r * 0.54f, cx + r * 0.74f, cy + r * 0.54f, r * 0.18f, r * 0.18f, fill)
            textPaint.color = Color.parseColor("#38BDF8"); textPaint.textSize = r * 0.58f
            canvas.drawText("</>", cx, cy + r * 0.20f, textPaint)
        }
    }

    private fun drawEcoScene(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#DCFCE7", "#BAE6FD")
        if (k == "solar panel") {
            fill.color = Color.parseColor("#FACC15"); canvas.drawCircle(cx - r * 0.44f, cy - r * 0.52f, r * 0.22f, fill)
            fill.color = Color.parseColor("#1D4ED8"); canvas.drawRoundRect(cx - r * 0.62f, cy - r * 0.12f, cx + r * 0.66f, cy + r * 0.58f, 10f, 10f, fill)
            stroke.color = Color.parseColor("#93C5FD"); stroke.strokeWidth = r * 0.045f
            canvas.drawLine(cx - r * 0.20f, cy - r * 0.12f, cx - r * 0.20f, cy + r * 0.58f, stroke)
            canvas.drawLine(cx + r * 0.24f, cy - r * 0.12f, cx + r * 0.24f, cy + r * 0.58f, stroke)
            canvas.drawLine(cx - r * 0.62f, cy + r * 0.22f, cx + r * 0.66f, cy + r * 0.22f, stroke)
        } else {
            // Sprouting green plant in rich soil!
            fill.color = Color.parseColor("#92400E"); canvas.drawArc(cx - r * 0.74f, cy + r * 0.28f, cx + r * 0.74f, cy + r * 0.96f, 180f, 180f, true, fill)
            stroke.color = Color.parseColor("#15803D"); stroke.strokeWidth = r * 0.11f
            canvas.drawLine(cx, cy + r * 0.42f, cx, cy - r * 0.36f, stroke)
            fill.color = Color.parseColor("#4ADE80")
            canvas.drawOval(cx - r * 0.58f, cy - r * 0.54f, cx, cy - r * 0.12f, fill)
            canvas.drawOval(cx, cy - r * 0.62f, cx + r * 0.58f, cy - r * 0.20f, fill)
        }
    }

    private fun drawEmergencyBadge(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#FEE2E2", "#FFEDD5")
        fill.color = Color.WHITE; canvas.drawRoundRect(cx - r * 0.74f, cy - r * 0.34f, cx + r * 0.74f, cy + r * 0.44f, r * 0.20f, r * 0.20f, fill)
        canvas.drawRoundRect(cx - r * 0.74f, cy - r * 0.34f, cx + r * 0.74f, cy + r * 0.44f, r * 0.20f, r * 0.20f, stroke)
        fill.color = if (k == "police") Color.parseColor("#2563EB") else Color.parseColor("#EF4444")
        canvas.drawRoundRect(cx - r * 0.22f, cy - r * 0.56f, cx + r * 0.22f, cy - r * 0.32f, 8f, 8f, fill)
        canvas.drawRect(cx - r * 0.10f, cy - r * 0.18f, cx + r * 0.10f, cy + r * 0.28f, fill)
        canvas.drawRect(cx - r * 0.28f, cy - r * 0.04f, cx + r * 0.28f, cy + r * 0.14f, fill)
        fill.color = Color.parseColor("#1E293B")
        canvas.drawCircle(cx - r * 0.42f, cy + r * 0.48f, r * 0.16f, fill); canvas.drawCircle(cx + r * 0.42f, cy + r * 0.48f, r * 0.16f, fill)
    }

    private fun drawHealthKit(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#CCFBF1", "#DBEAFE")
        fill.color = Color.WHITE; canvas.drawRoundRect(cx - r * 0.68f, cy - r * 0.48f, cx + r * 0.68f, cy + r * 0.58f, r * 0.20f, r * 0.20f, fill)
        canvas.drawRoundRect(cx - r * 0.68f, cy - r * 0.48f, cx + r * 0.68f, cy + r * 0.58f, r * 0.20f, r * 0.20f, stroke)
        fill.color = Color.parseColor("#EF4444")
        canvas.drawRoundRect(cx - r * 0.14f, cy - r * 0.28f, cx + r * 0.14f, cy + r * 0.38f, 8f, 8f, fill)
        canvas.drawRoundRect(cx - r * 0.34f, cy - r * 0.08f, cx + r * 0.34f, cy + r * 0.18f, 8f, 8f, fill)
    }

    private fun drawChessCrown(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        drawPastelBackdrop(canvas, cx, cy, r, "#FEF3C7", "#E0E7FF")
        fill.color = Color.parseColor("#1E293B"); canvas.drawRoundRect(cx - r * 0.52f, cy + r * 0.38f, cx + r * 0.52f, cy + r * 0.66f, 10f, 10f, fill)
        fill.color = Color.parseColor("#FACC15")
        val crown = Path().apply {
            moveTo(cx - r * 0.48f, cy + r * 0.36f); lineTo(cx - r * 0.62f, cy - r * 0.34f); lineTo(cx - r * 0.20f, cy - r * 0.02f)
            lineTo(cx, cy - r * 0.56f); lineTo(cx + r * 0.20f, cy - r * 0.02f); lineTo(cx + r * 0.62f, cy - r * 0.34f)
            lineTo(cx + r * 0.48f, cy + r * 0.36f); close()
        }
        canvas.drawPath(crown, fill); canvas.drawPath(crown, stroke)
    }

    private fun drawTrophyTorch(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#FEF9C3", "#FDE68A")
        fill.color = Color.parseColor("#F59E0B")
        canvas.drawRoundRect(cx - r * 0.48f, cy - r * 0.62f, cx + r * 0.48f, cy + r * 0.14f, r * 0.28f, r * 0.28f, fill)
        canvas.drawRoundRect(cx - r * 0.48f, cy - r * 0.62f, cx + r * 0.48f, cy + r * 0.14f, r * 0.28f, r * 0.28f, stroke)
        canvas.drawRect(cx - r * 0.12f, cy + r * 0.14f, cx + r * 0.12f, cy + r * 0.52f, fill)
        canvas.drawRoundRect(cx - r * 0.42f, cy + r * 0.50f, cx + r * 0.42f, cy + r * 0.72f, 10f, 10f, fill)
        drawStar5(canvas, cx, cy - r * 0.24f, r * 0.24f, Color.WHITE)
    }

    private fun drawActiveKidBadge(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#DCFCE7", "#DBEAFE")
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx, cy - r * 0.42f, r * 0.24f, fill); canvas.drawCircle(cx, cy - r * 0.42f, r * 0.24f, stroke)
        stroke.color = Color.parseColor("#2563EB"); stroke.strokeWidth = r * 0.14f
        canvas.drawLine(cx, cy - r * 0.16f, cx, cy + r * 0.26f, stroke)
        canvas.drawLine(cx - r * 0.46f, cy - r * 0.18f, cx + r * 0.46f, cy - r * 0.18f, stroke)
        canvas.drawLine(cx, cy + r * 0.26f, cx - r * 0.34f, cy + r * 0.68f, stroke)
        canvas.drawLine(cx, cy + r * 0.26f, cx + r * 0.36f, cy + r * 0.62f, stroke)
        drawStar5(canvas, cx + r * 0.54f, cy - r * 0.52f, r * 0.16f, Color.parseColor("#FACC15"))
    }

    private fun drawArtPalette(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        drawPastelBackdrop(canvas, cx, cy, r, "#FCE7F3", "#FEF9C3")
        fill.color = Color.parseColor("#FDE68A"); canvas.drawOval(cx - r * 0.76f, cy - r * 0.58f, cx + r * 0.76f, cy + r * 0.62f, fill)
        canvas.drawOval(cx - r * 0.76f, cy - r * 0.58f, cx + r * 0.76f, cy + r * 0.62f, stroke)
        listOf(Triple(-0.38f, -0.18f, "#EF4444"), Triple(-0.04f, -0.34f, "#F59E0B"), Triple(0.32f, -0.22f, "#22C55E"), Triple(0.40f, 0.16f, "#3B82F6"), Triple(0.02f, 0.30f, "#A855F7")).forEach { (dx, dy, hex) ->
            fill.color = Color.parseColor(hex); canvas.drawCircle(cx + r * dx, cy + r * dy, r * 0.14f, fill)
        }
    }

    private fun drawMusicBadge(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#F3E8FF", "#FCE7F3")
        fill.color = Color.parseColor("#EC4899")
        canvas.drawOval(cx - r * 0.52f, cy + r * 0.24f, cx - r * 0.10f, cy + r * 0.60f, fill)
        canvas.drawOval(cx + r * 0.14f, cy + r * 0.10f, cx + r * 0.56f, cy + r * 0.46f, fill)
        stroke.color = Color.parseColor("#7C3AED"); stroke.strokeWidth = r * 0.11f
        canvas.drawLine(cx - r * 0.14f, cy + r * 0.38f, cx - r * 0.14f, cy - r * 0.46f, stroke)
        canvas.drawLine(cx + r * 0.52f, cy + r * 0.24f, cx + r * 0.52f, cy - r * 0.60f, stroke)
        canvas.drawLine(cx - r * 0.14f, cy - r * 0.46f, cx + r * 0.52f, cy - r * 0.60f, stroke)
    }

    private fun drawCircusStar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        drawPastelBackdrop(canvas, cx, cy, r, "#FFEDD5", "#FCE7F3")
        val tent = Path().apply { moveTo(cx, cy - r * 0.72f); lineTo(cx + r * 0.72f, cy + r * 0.56f); lineTo(cx - r * 0.72f, cy + r * 0.56f); close() }
        fill.color = Color.parseColor("#EF4444"); canvas.drawPath(tent, fill); canvas.drawPath(tent, stroke)
        val stripe = Path().apply { moveTo(cx, cy - r * 0.72f); lineTo(cx + r * 0.26f, cy + r * 0.56f); lineTo(cx - r * 0.26f, cy + r * 0.56f); close() }
        fill.color = Color.parseColor("#FEF08A"); canvas.drawPath(stripe, fill)
        drawStar5(canvas, cx, cy - r * 0.76f, r * 0.18f, Color.parseColor("#FACC15"))
    }

    private fun drawHistoryMonument(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#FEF3C7", "#FDE68A")
        val pyr = Path().apply { moveTo(cx, cy - r * 0.66f); lineTo(cx + r * 0.76f, cy + r * 0.58f); lineTo(cx - r * 0.76f, cy + r * 0.58f); close() }
        fill.color = Color.parseColor("#F59E0B"); canvas.drawPath(pyr, fill); canvas.drawPath(pyr, stroke)
        fill.color = Color.parseColor("#FACC15"); canvas.drawCircle(cx + r * 0.52f, cy - r * 0.52f, r * 0.18f, fill)
    }

    private fun drawTravelBadge(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#E0F2FE", "#DCFCE7")
        fill.color = Color.parseColor("#3B82F6"); canvas.drawCircle(cx, cy - r * 0.16f, r * 0.42f, fill); canvas.drawCircle(cx, cy - r * 0.16f, r * 0.42f, stroke)
        val pin = Path().apply { moveTo(cx - r * 0.34f, cy + r * 0.04f); lineTo(cx + r * 0.34f, cy + r * 0.04f); lineTo(cx, cy + r * 0.72f); close() }
        canvas.drawPath(pin, fill)
        fill.color = Color.WHITE; canvas.drawCircle(cx, cy - r * 0.16f, r * 0.18f, fill)
    }

    private fun drawShopMoneyBadge(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#ECFDF5", "#FEF9C3")
        fill.color = Color.parseColor("#22C55E"); canvas.drawRoundRect(cx - r * 0.72f, cy - r * 0.44f, cx + r * 0.72f, cy + r * 0.44f, r * 0.16f, r * 0.16f, fill)
        canvas.drawRoundRect(cx - r * 0.72f, cy - r * 0.44f, cx + r * 0.72f, cy + r * 0.44f, r * 0.16f, r * 0.16f, stroke)
        fill.color = Color.parseColor("#FEF08A"); canvas.drawCircle(cx, cy, r * 0.28f, fill)
        textPaint.color = Color.parseColor("#15803D"); textPaint.textSize = r * 0.38f; canvas.drawText("$", cx, cy + r * 0.14f, textPaint)
    }

    private fun drawKeyCarBadge(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#FEF3C7", "#E0F2FE")
        fill.color = Color.parseColor("#F59E0B"); canvas.drawCircle(cx - r * 0.36f, cy, r * 0.34f, fill); canvas.drawCircle(cx - r * 0.36f, cy, r * 0.34f, stroke)
        fill.color = Color.WHITE; canvas.drawCircle(cx - r * 0.36f, cy, r * 0.14f, fill)
        stroke.color = Color.parseColor("#D97706"); stroke.strokeWidth = r * 0.14f
        canvas.drawLine(cx - r * 0.02f, cy, cx + r * 0.72f, cy, stroke)
        canvas.drawLine(cx + r * 0.44f, cy, cx + r * 0.44f, cy + r * 0.28f, stroke)
        canvas.drawLine(cx + r * 0.66f, cy, cx + r * 0.66f, cy + r * 0.24f, stroke)
    }

    private fun drawPlayfulObjectBadge(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#E0F2FE", "#FCE7F3")
        fill.color = Color.parseColor("#38BDF8"); canvas.drawCircle(cx - r * 0.22f, cy + r * 0.10f, r * 0.42f, fill)
        fill.color = Color.parseColor("#F472B6"); canvas.drawCircle(cx + r * 0.34f, cy - r * 0.24f, r * 0.28f, fill)
        fill.color = Color.argb(170, 255, 255, 255); canvas.drawCircle(cx - r * 0.34f, cy - r * 0.04f, r * 0.12f, fill)
    }

    private fun drawSenseFaceBadge(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        drawPastelBackdrop(canvas, cx, cy, r, "#FFEDD5", "#FCE7F3")
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx, cy, r * 0.62f, fill); canvas.drawCircle(cx, cy, r * 0.62f, stroke)
        fill.color = Color.parseColor("#1E293B")
        canvas.drawCircle(cx - r * 0.22f, cy - r * 0.12f, r * 0.09f, fill); canvas.drawCircle(cx + r * 0.22f, cy - r * 0.12f, r * 0.09f, fill)
        stroke.color = Color.parseColor("#1E293B"); stroke.strokeWidth = r * 0.07f
        canvas.drawArc(cx - r * 0.24f, cy + r * 0.04f, cx + r * 0.24f, cy + r * 0.34f, 15f, 150f, false, stroke)
        drawStar5(canvas, cx + r * 0.58f, cy - r * 0.50f, r * 0.18f, Color.parseColor("#FACC15"))
    }

    private fun drawStoryConceptMedallion(canvas: Canvas, cx: Float, cy: Float, r: Float, @Suppress("UNUSED_PARAMETER") k: String) {
        val pal = listOf(
            "#DBEAFE" to "#3B82F6", "#DCFCE7" to "#16A34A", "#FEF3C7" to "#EA580C",
            "#FCE7F3" to "#DB2777", "#EDE9FE" to "#7C3AED", "#CFFAFE" to "#0891B2"
        )
        val (bgHex, accHex) = pal[(k.hashCode().and(0x7FFFFFFF)) % pal.size]
        drawPastelBackdrop(canvas, cx, cy, r, "#FFFFFF", bgHex)
        // Cute open storybook mini card + golden star + crisp initial/short badge
        fill.color = Color.parseColor(accHex)
        canvas.drawRoundRect(cx - r * 0.64f, cy - r * 0.44f, cx + r * 0.64f, cy + r * 0.48f, r * 0.22f, r * 0.22f, fill)
        fill.color = Color.argb(60, 255, 255, 255)
        canvas.drawRoundRect(cx - r * 0.54f, cy - r * 0.36f, cx + r * 0.54f, cy - r * 0.12f, r * 0.12f, r * 0.12f, fill)
        drawStar5(canvas, cx + r * 0.48f, cy - r * 0.48f, r * 0.22f, Color.parseColor("#FACC15"))
        val badge = k.split(" ").firstOrNull().orEmpty().take(5).uppercase()
        textPaint.color = Color.WHITE
        textPaint.textSize = (if (badge.length <= 3) r * 0.46f else r * 0.34f).coerceAtLeast(16f)
        val fm = textPaint.fontMetrics
        canvas.drawText(badge, cx, cy + r * 0.04f - (fm.ascent + fm.descent) / 2f, textPaint)
    }
}
