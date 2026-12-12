package com.linguaflow.app.ui.visual

import android.graphics.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Storybook-style Custom Vector Canvas Illustrator for Kids (80+ bespoke objects).
 * Renders crisp, colorful, unmistakable illustrations at any screen DPI without relying on inconsistent OEM emojis.
 */
object KidsArtRenderer {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun hasArt(key: String): Boolean = key.lowercase().trim() in supportedKeys

    private val supportedKeys = setOf(
        "dog","cat","rabbit","cow","duck","fish","dolphin","whale","bee","butterfly","lion","elephant",
        "frog","turtle","pig","sheep","monkey","dinosaur","bird",
        "apple","banana","orange","grapes","strawberry","carrot","tomato","watermelon","cake","pizza",
        "milk","egg","bread","ice cream","soup","water",
        "car","bus","bike","train","plane","boat","rocket","ship",
        "sun","moon","cloud","rainbow","tree","flower","sunflower","mountain","volcano","island","forest","lake",
        "house","castle","tent","book","pencil","bag","backpack","ball","balloon","robot","kite","umbrella",
        "hat","shirt","shoes","crown","gift","present","guitar","piano","drum","lamp","bed","chair","sofa",
        "eye","hand","happy","sad","angry","scared","sleepy","smile","star","heart",
        "hello","hi","goodbye","thank you","sorry",
        "mom","dad","brother","sister","baby","teacher","friend",
        "doctor","nurse","chef","pilot","firefighter","singer","astronaut",
        "pirate","princess","prince","witch","clown","hero",
        "hug","share","team","together","bear","juice","crab","shark",
        "ladybug","ant","horse","hen","candle","ear","nose","mouth"
    )

    fun draw(canvas: Canvas, keyRaw: String, cx: Float, cy: Float, size: Float): Boolean {
        val key = keyRaw.lowercase().trim()
        if (key !in supportedKeys) return false
        val r = size * 0.44f
        fill.shader = null
        stroke.shader = null

        when (key) {
            // ===== ANIMALS =====
            "dog" -> drawDog(canvas, cx, cy, r)
            "cat" -> drawCat(canvas, cx, cy, r)
            "rabbit" -> drawRabbit(canvas, cx, cy, r)
            "cow" -> drawCow(canvas, cx, cy, r)
            "duck" -> drawDuck(canvas, cx, cy, r)
            "fish" -> drawFish(canvas, cx, cy, r, Color.parseColor("#38BDF8"))
            "dolphin" -> drawFish(canvas, cx, cy, r, Color.parseColor("#0284C7"))
            "whale" -> drawWhale(canvas, cx, cy, r)
            "bee" -> drawBee(canvas, cx, cy, r)
            "butterfly" -> drawButterfly(canvas, cx, cy, r)
            "lion" -> drawLion(canvas, cx, cy, r)
            "elephant" -> drawElephant(canvas, cx, cy, r)
            "frog" -> drawFrog(canvas, cx, cy, r)
            "turtle" -> drawTurtle(canvas, cx, cy, r)
            "pig" -> drawPig(canvas, cx, cy, r)
            "sheep" -> drawSheep(canvas, cx, cy, r)
            "monkey" -> drawMonkey(canvas, cx, cy, r)
            "dinosaur" -> drawDinosaur(canvas, cx, cy, r)
            "bird" -> drawBird(canvas, cx, cy, r)
            // ===== FRUITS & FOOD =====
            "apple" -> drawApple(canvas, cx, cy, r)
            "banana" -> drawBanana(canvas, cx, cy, r)
            "orange" -> drawOrange(canvas, cx, cy, r)
            "grapes" -> drawGrapes(canvas, cx, cy, r)
            "strawberry" -> drawStrawberry(canvas, cx, cy, r)
            "carrot" -> drawCarrot(canvas, cx, cy, r)
            "tomato" -> drawTomato(canvas, cx, cy, r)
            "watermelon" -> drawWatermelon(canvas, cx, cy, r)
            "cake" -> drawCake(canvas, cx, cy, r)
            "pizza" -> drawPizza(canvas, cx, cy, r)
            "milk" -> drawMilk(canvas, cx, cy, r)
            "egg" -> drawEgg(canvas, cx, cy, r)
            "bread" -> drawBread(canvas, cx, cy, r)
            "ice cream" -> drawIceCream(canvas, cx, cy, r)
            "soup" -> drawSoup(canvas, cx, cy, r)
            "water" -> drawWaterDrop(canvas, cx, cy, r)
            // ===== VEHICLES =====
            "car" -> drawCar(canvas, cx, cy, r)
            "bus" -> drawBus(canvas, cx, cy, r)
            "bike" -> drawBike(canvas, cx, cy, r)
            "train" -> drawTrain(canvas, cx, cy, r)
            "plane" -> drawPlane(canvas, cx, cy, r)
            "boat", "ship" -> drawBoat(canvas, cx, cy, r)
            "rocket" -> drawRocket(canvas, cx, cy, r)
            // ===== NATURE =====
            "sun" -> drawSun(canvas, cx, cy, r)
            "moon" -> drawMoon(canvas, cx, cy, r)
            "cloud" -> drawCloud(canvas, cx, cy, r)
            "rainbow" -> drawRainbow(canvas, cx, cy, r)
            "tree", "forest" -> drawTree(canvas, cx, cy, r)
            "flower" -> drawFlower(canvas, cx, cy, r, Color.parseColor("#F472B6"), Color.parseColor("#FDE047"))
            "sunflower" -> drawFlower(canvas, cx, cy, r, Color.parseColor("#FACC15"), Color.parseColor("#78350F"))
            "mountain" -> drawMountain(canvas, cx, cy, r)
            "volcano" -> drawVolcano(canvas, cx, cy, r)
            "island" -> drawIsland(canvas, cx, cy, r)
            "lake" -> drawLake(canvas, cx, cy, r)
            // ===== HOME, SCHOOL & TOYS =====
            "house" -> drawHouse(canvas, cx, cy, r)
            "castle" -> drawCastle(canvas, cx, cy, r)
            "tent" -> drawTent(canvas, cx, cy, r)
            "book" -> drawBook(canvas, cx, cy, r)
            "pencil" -> drawPencil(canvas, cx, cy, r)
            "bag", "backpack" -> drawBackpack(canvas, cx, cy, r)
            "ball" -> drawBall(canvas, cx, cy, r)
            "balloon" -> drawBalloon(canvas, cx, cy, r)
            "robot" -> drawMiniRobot(canvas, cx, cy, r)
            "kite" -> drawKite(canvas, cx, cy, r)
            "umbrella" -> drawUmbrella(canvas, cx, cy, r)
            "hat" -> drawHat(canvas, cx, cy, r)
            "shirt" -> drawShirt(canvas, cx, cy, r)
            "shoes" -> drawShoe(canvas, cx, cy, r)
            "crown" -> drawCrown(canvas, cx, cy, r)
            "gift", "present" -> drawGift(canvas, cx, cy, r)
            "guitar" -> drawGuitar(canvas, cx, cy, r)
            "piano" -> drawPiano(canvas, cx, cy, r)
            "drum" -> drawDrum(canvas, cx, cy, r)
            "lamp" -> drawLamp(canvas, cx, cy, r)
            "bed" -> drawBed(canvas, cx, cy, r)
            "chair" -> drawChair(canvas, cx, cy, r)
            "sofa" -> drawSofa(canvas, cx, cy, r)
            // ===== BODY & EMOTIONS =====
            "eye" -> drawEye(canvas, cx, cy, r)
            "hand" -> drawHand(canvas, cx, cy, r)
            "happy", "smile" -> drawEmotion(canvas, cx, cy, r, "happy")
            "sad" -> drawEmotion(canvas, cx, cy, r, "sad")
            "angry" -> drawEmotion(canvas, cx, cy, r, "angry")
            "scared" -> drawEmotion(canvas, cx, cy, r, "scared")
            "sleepy" -> drawEmotion(canvas, cx, cy, r, "sleepy")
            "star" -> drawStar(canvas, cx, cy, r, Color.parseColor("#FACC15"))
            "heart" -> drawHeart(canvas, cx, cy, r, Color.parseColor("#EF4444"))
            // ===== GREETINGS & POLITE EXPRESSIONS (Distinct Storybook Art!) =====
            "hello" -> drawHelloWave(canvas, cx, cy, r)
            "hi" -> drawHiFriends(canvas, cx, cy, r)
            "goodbye" -> drawGoodbyeSunset(canvas, cx, cy, r)
            "thank you" -> drawThankYouHeart(canvas, cx, cy, r)
            "sorry" -> drawSorryBlush(canvas, cx, cy, r)
            // ===== FAMILY & PEOPLE CHARACTERS =====
            "mom" -> drawCharacter(canvas, cx, cy, r, "#92400E", "#EC4899", "bun")
            "dad" -> drawCharacter(canvas, cx, cy, r, "#1E293B", "#2563EB", "short")
            "brother" -> drawCharacter(canvas, cx, cy, r, "#78350F", "#38BDF8", "cap")
            "sister" -> drawCharacter(canvas, cx, cy, r, "#92400E", "#F472B6", "pigtails")
            "baby" -> drawBaby(canvas, cx, cy, r)
            "teacher" -> drawCharacter(canvas, cx, cy, r, "#78350F", "#10B981", "glasses")
            "friend" -> drawHiFriends(canvas, cx, cy, r)
            "doctor" -> drawCharacter(canvas, cx, cy, r, "#1E293B", "#0EA5E9", "doctor")
            "nurse" -> drawCharacter(canvas, cx, cy, r, "#92400E", "#F43F5E", "nurse")
            "chef" -> drawCharacter(canvas, cx, cy, r, "#78350F", "#F97316", "chef")
            "pilot" -> drawCharacter(canvas, cx, cy, r, "#1E293B", "#1D4ED8", "pilot")
            "firefighter" -> drawCharacter(canvas, cx, cy, r, "#78350F", "#DC2626", "fire")
            "singer" -> drawCharacter(canvas, cx, cy, r, "#7C3AED", "#EC4899", "singer")
            "astronaut" -> drawAstronaut(canvas, cx, cy, r)
            "pirate" -> drawCharacter(canvas, cx, cy, r, "#1E293B", "#B91C1C", "pirate")
            "princess" -> drawCharacter(canvas, cx, cy, r, "#F59E0B", "#EC4899", "crown")
            "prince" -> drawCharacter(canvas, cx, cy, r, "#78350F", "#3B82F6", "crown")
            "witch" -> drawCharacter(canvas, cx, cy, r, "#4C1D95", "#7C3AED", "witch")
            "clown" -> drawClown(canvas, cx, cy, r)
            "hero" -> drawCharacter(canvas, cx, cy, r, "#1E293B", "#EF4444", "mask")
            // ===== SOCIAL ACTIONS, ANIMALS & EVERYDAY KIDS ART (v4.1) =====
            "hug" -> drawHug(canvas, cx, cy, r)
            "share" -> drawShare(canvas, cx, cy, r)
            "team", "together" -> drawTeamTogether(canvas, cx, cy, r)
            "bear" -> drawTeddyBear(canvas, cx, cy, r)
            "juice" -> drawJuiceBox(canvas, cx, cy, r)
            "crab" -> drawCrab(canvas, cx, cy, r)
            "shark" -> drawShark(canvas, cx, cy, r)
            "ladybug" -> drawLadybug(canvas, cx, cy, r)
            "ant" -> drawAnt(canvas, cx, cy, r)
            "horse" -> drawHorse(canvas, cx, cy, r)
            "hen" -> drawHen(canvas, cx, cy, r)
            "candle" -> drawCandle(canvas, cx, cy, r)
            "ear" -> drawEar(canvas, cx, cy, r)
            "nose" -> drawNose(canvas, cx, cy, r)
            "mouth" -> drawMouth(canvas, cx, cy, r)
            else -> return false
        }
        return true
    }

    private fun cuteEyesAndSmile(canvas: Canvas, cx: Float, cy: Float, r: Float, eyeColor: Int = Color.parseColor("#1E293B")) {
        // Warm rosy picture-book cheeks
        fill.color = Color.argb(120, 251, 113, 133)
        canvas.drawOval(cx - r * 0.56f, cy + r * 0.04f, cx - r * 0.28f, cy + r * 0.22f, fill)
        canvas.drawOval(cx + r * 0.28f, cy + r * 0.04f, cx + r * 0.56f, cy + r * 0.22f, fill)
        // Bright expressive eyes with double catchlights
        fill.color = eyeColor
        canvas.drawCircle(cx - r * 0.28f, cy - r * 0.10f, r * 0.125f, fill)
        canvas.drawCircle(cx + r * 0.28f, cy - r * 0.10f, r * 0.125f, fill)
        fill.color = Color.WHITE
        canvas.drawCircle(cx - r * 0.24f, cy - r * 0.14f, r * 0.048f, fill)
        canvas.drawCircle(cx + r * 0.32f, cy - r * 0.14f, r * 0.048f, fill)
        canvas.drawCircle(cx - r * 0.31f, cy - r * 0.06f, r * 0.022f, fill)
        canvas.drawCircle(cx + r * 0.25f, cy - r * 0.06f, r * 0.022f, fill)
        // Happy smile
        stroke.color = eyeColor; stroke.strokeWidth = r * 0.075f
        canvas.drawArc(cx - r * 0.22f, cy + r * 0.04f, cx + r * 0.22f, cy + r * 0.34f, 15f, 150f, false, stroke)
    }

    private fun drawDog(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        // Floppy ears
        fill.color = Color.parseColor("#92400E")
        canvas.drawOval(cx - r * 1.02f, cy - r * 0.45f, cx - r * 0.45f, cy + r * 0.45f, fill)
        canvas.drawOval(cx + r * 0.45f, cy - r * 0.45f, cx + r * 1.02f, cy + r * 0.45f, fill)
        // Face
        fill.color = Color.parseColor("#D97706")
        canvas.drawCircle(cx, cy, r * 0.78f, fill)
        // Snout
        fill.color = Color.parseColor("#FEF3C7")
        canvas.drawOval(cx - r * 0.36f, cy + r * 0.05f, cx + r * 0.36f, cy + r * 0.56f, fill)
        cuteEyesAndSmile(canvas, cx, cy, r)
        // Nose
        fill.color = Color.parseColor("#1E293B")
        canvas.drawOval(cx - r * 0.15f, cy + r * 0.06f, cx + r * 0.15f, cy + r * 0.24f, fill)
    }

    private fun drawCat(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        // Pointed ears
        fill.color = Color.parseColor("#F59E0B")
        val earL = Path().apply { moveTo(cx - r * 0.68f, cy - r * 0.18f); lineTo(cx - r * 0.55f, cy - r * 0.92f); lineTo(cx - r * 0.10f, cy - r * 0.58f); close() }
        val earR = Path().apply { moveTo(cx + r * 0.68f, cy - r * 0.18f); lineTo(cx + r * 0.55f, cy - r * 0.92f); lineTo(cx + r * 0.10f, cy - r * 0.58f); close() }
        canvas.drawPath(earL, fill); canvas.drawPath(earR, fill)
        fill.color = Color.parseColor("#FBBF24")
        canvas.drawCircle(cx, cy + r * 0.06f, r * 0.74f, fill)
        cuteEyesAndSmile(canvas, cx, cy + r * 0.06f, r)
        // Pink nose & whiskers
        fill.color = Color.parseColor("#F472B6")
        canvas.drawCircle(cx, cy + r * 0.18f, r * 0.09f, fill)
        stroke.color = Color.parseColor("#78350F"); stroke.strokeWidth = r * 0.05f
        canvas.drawLine(cx - r * 0.88f, cy + r * 0.14f, cx - r * 0.42f, cy + r * 0.18f, stroke)
        canvas.drawLine(cx - r * 0.85f, cy + r * 0.32f, cx - r * 0.42f, cy + r * 0.26f, stroke)
        canvas.drawLine(cx + r * 0.42f, cy + r * 0.18f, cx + r * 0.88f, cy + r * 0.14f, stroke)
        canvas.drawLine(cx + r * 0.42f, cy + r * 0.26f, cx + r * 0.85f, cy + r * 0.32f, stroke)
    }

    private fun drawRabbit(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        // Long tall ears
        fill.color = Color.parseColor("#F8FAFC")
        canvas.drawOval(cx - r * 0.52f, cy - r * 1.05f, cx - r * 0.12f, cy - r * 0.05f, fill)
        canvas.drawOval(cx + r * 0.12f, cy - r * 1.05f, cx + r * 0.52f, cy - r * 0.05f, fill)
        fill.color = Color.parseColor("#FBCFE8")
        canvas.drawOval(cx - r * 0.42f, cy - r * 0.90f, cx - r * 0.22f, cy - r * 0.18f, fill)
        canvas.drawOval(cx + r * 0.22f, cy - r * 0.90f, cx + r * 0.42f, cy - r * 0.18f, fill)
        // Face
        fill.color = Color.WHITE
        canvas.drawCircle(cx, cy + r * 0.22f, r * 0.66f, fill)
        stroke.color = Color.parseColor("#CBD5E1"); stroke.strokeWidth = r * 0.05f
        canvas.drawCircle(cx, cy + r * 0.22f, r * 0.66f, stroke)
        cuteEyesAndSmile(canvas, cx, cy + r * 0.22f, r * 0.88f)
        fill.color = Color.parseColor("#F472B6")
        canvas.drawCircle(cx, cy + r * 0.30f, r * 0.09f, fill)
    }

    private fun drawCow(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FDE68A")
        canvas.drawOval(cx - r * 0.68f, cy - r * 0.88f, cx - r * 0.34f, cy - r * 0.44f, fill)
        canvas.drawOval(cx + r * 0.34f, cy - r * 0.88f, cx + r * 0.68f, cy - r * 0.44f, fill)
        fill.color = Color.WHITE
        canvas.drawCircle(cx, cy, r * 0.75f, fill)
        fill.color = Color.parseColor("#1E293B")
        canvas.drawCircle(cx - r * 0.34f, cy - r * 0.34f, r * 0.26f, fill)
        fill.color = Color.parseColor("#FBCFE8")
        canvas.drawOval(cx - r * 0.55f, cy + r * 0.05f, cx + r * 0.55f, cy + r * 0.66f, fill)
        cuteEyesAndSmile(canvas, cx, cy - r * 0.06f, r * 0.9f)
        fill.color = Color.parseColor("#BE185D")
        canvas.drawCircle(cx - r * 0.18f, cy + r * 0.28f, r * 0.07f, fill)
        canvas.drawCircle(cx + r * 0.18f, cy + r * 0.28f, r * 0.07f, fill)
    }

    private fun drawDuck(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FACC15")
        canvas.drawOval(cx - r * 0.72f, cy + r * 0.02f, cx + r * 0.72f, cy + r * 0.76f, fill)
        canvas.drawCircle(cx - r * 0.18f, cy - r * 0.25f, r * 0.46f, fill)
        // Orange beak
        fill.color = Color.parseColor("#F97316")
        canvas.drawOval(cx - r * 0.88f, cy - r * 0.32f, cx - r * 0.42f, cy - r * 0.06f, fill)
        fill.color = Color.parseColor("#1E293B")
        canvas.drawCircle(cx - r * 0.30f, cy - r * 0.34f, r * 0.09f, fill)
    }

    private fun drawFish(canvas: Canvas, cx: Float, cy: Float, r: Float, bodyColor: Int) {
        // Tail
        fill.color = bodyColor
        canvas.drawPath(Path().apply {
            moveTo(cx + r * 0.38f, cy); lineTo(cx + r * 0.96f, cy - r * 0.48f); lineTo(cx + r * 0.96f, cy + r * 0.48f); close()
        }, fill)
        // Body
        canvas.drawOval(cx - r * 0.82f, cy - r * 0.52f, cx + r * 0.55f, cy + r * 0.52f, fill)
        // Fin
        fill.color = Color.parseColor("#FDE047")
        canvas.drawOval(cx - r * 0.15f, cy - r * 0.70f, cx + r * 0.25f, cy - r * 0.32f, fill)
        // Eye
        fill.color = Color.WHITE; canvas.drawCircle(cx - r * 0.44f, cy - r * 0.10f, r * 0.14f, fill)
        fill.color = Color.parseColor("#0F172A"); canvas.drawCircle(cx - r * 0.47f, cy - r * 0.10f, r * 0.08f, fill)
    }

    private fun drawWhale(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#1D4ED8")
        canvas.drawOval(cx - r * 0.88f, cy - r * 0.42f, cx + r * 0.65f, cy + r * 0.62f, fill)
        canvas.drawPath(Path().apply {
            moveTo(cx + r * 0.48f, cy + r * 0.10f); lineTo(cx + r * 0.96f, cy - r * 0.34f); lineTo(cx + r * 0.96f, cy + r * 0.34f); close()
        }, fill)
        // Water spout
        stroke.color = Color.parseColor("#38BDF8"); stroke.strokeWidth = r * 0.09f
        canvas.drawLine(cx - r * 0.20f, cy - r * 0.42f, cx - r * 0.20f, cy - r * 0.86f, stroke)
        canvas.drawCircle(cx - r * 0.36f, cy - r * 0.84f, r * 0.10f, fill.apply { color = Color.parseColor("#38BDF8") })
        canvas.drawCircle(cx - r * 0.04f, cy - r * 0.84f, r * 0.10f, fill)
        fill.color = Color.WHITE; canvas.drawCircle(cx - r * 0.50f, cy, r * 0.11f, fill)
        fill.color = Color.parseColor("#0F172A"); canvas.drawCircle(cx - r * 0.52f, cy, r * 0.06f, fill)
    }

    private fun drawBee(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        // Wings
        fill.color = Color.argb(200, 186, 230, 253)
        canvas.drawOval(cx - r * 0.42f, cy - r * 0.88f, cx + r * 0.04f, cy - r * 0.12f, fill)
        canvas.drawOval(cx - r * 0.04f, cy - r * 0.88f, cx + r * 0.42f, cy - r * 0.12f, fill)
        // Body
        fill.color = Color.parseColor("#FACC15")
        canvas.drawOval(cx - r * 0.78f, cy - r * 0.36f, cx + r * 0.78f, cy + r * 0.54f, fill)
        fill.color = Color.parseColor("#1E293B")
        canvas.drawRect(cx - r * 0.25f, cy - r * 0.34f, cx - r * 0.05f, cy + r * 0.52f, fill)
        canvas.drawRect(cx + r * 0.12f, cy - r * 0.34f, cx + r * 0.32f, cy + r * 0.52f, fill)
        canvas.drawCircle(cx - r * 0.48f, cy + r * 0.02f, r * 0.09f, fill)
    }

    private fun drawButterfly(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EC4899")
        canvas.drawCircle(cx - r * 0.45f, cy - r * 0.25f, r * 0.46f, fill)
        canvas.drawCircle(cx + r * 0.45f, cy - r * 0.25f, r * 0.46f, fill)
        fill.color = Color.parseColor("#A855F7")
        canvas.drawCircle(cx - r * 0.36f, cy + r * 0.32f, r * 0.36f, fill)
        canvas.drawCircle(cx + r * 0.36f, cy + r * 0.32f, r * 0.36f, fill)
        fill.color = Color.parseColor("#FDE047")
        canvas.drawCircle(cx - r * 0.45f, cy - r * 0.25f, r * 0.18f, fill)
        canvas.drawCircle(cx + r * 0.45f, cy - r * 0.25f, r * 0.18f, fill)
        fill.color = Color.parseColor("#1E293B")
        canvas.drawRoundRect(cx - r * 0.12f, cy - r * 0.55f, cx + r * 0.12f, cy + r * 0.62f, r * 0.1f, r * 0.1f, fill)
    }

    private fun drawLion(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        // Scalloped mane
        fill.color = Color.parseColor("#B45309")
        for (i in 0 until 10) {
            val a = i * PI * 2.0 / 10.0
            canvas.drawCircle(cx + (r * 0.62f * cos(a)).toFloat(), cy + (r * 0.62f * sin(a)).toFloat(), r * 0.30f, fill)
        }
        fill.color = Color.parseColor("#FBBF24")
        canvas.drawCircle(cx, cy, r * 0.60f, fill)
        cuteEyesAndSmile(canvas, cx, cy, r * 0.80f)
    }

    private fun drawElephant(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#94A3B8")
        canvas.drawCircle(cx - r * 0.62f, cy - r * 0.08f, r * 0.44f, fill)
        canvas.drawCircle(cx + r * 0.62f, cy - r * 0.08f, r * 0.44f, fill)
        fill.color = Color.parseColor("#64748B")
        canvas.drawCircle(cx, cy - r * 0.04f, r * 0.62f, fill)
        // Cute trunk
        stroke.color = Color.parseColor("#64748B"); stroke.strokeWidth = r * 0.24f
        canvas.drawLine(cx, cy + r * 0.15f, cx + r * 0.18f, cy + r * 0.78f, stroke)
        cuteEyesAndSmile(canvas, cx, cy - r * 0.14f, r * 0.76f)
    }

    private fun drawFrog(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#22C55E")
        canvas.drawCircle(cx - r * 0.40f, cy - r * 0.50f, r * 0.28f, fill)
        canvas.drawCircle(cx + r * 0.40f, cy - r * 0.50f, r * 0.28f, fill)
        canvas.drawOval(cx - r * 0.80f, cy - r * 0.42f, cx + r * 0.80f, cy + r * 0.65f, fill)
        fill.color = Color.WHITE
        canvas.drawCircle(cx - r * 0.40f, cy - r * 0.50f, r * 0.16f, fill)
        canvas.drawCircle(cx + r * 0.40f, cy - r * 0.50f, r * 0.16f, fill)
        fill.color = Color.parseColor("#0F172A")
        canvas.drawCircle(cx - r * 0.40f, cy - r * 0.50f, r * 0.08f, fill)
        canvas.drawCircle(cx + r * 0.40f, cy - r * 0.50f, r * 0.08f, fill)
        stroke.color = Color.parseColor("#14532D"); stroke.strokeWidth = r * 0.08f
        canvas.drawArc(cx - r * 0.42f, cy - r * 0.05f, cx + r * 0.42f, cy + r * 0.45f, 15f, 150f, false, stroke)
    }

    private fun drawTurtle(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#4ADE80")
        canvas.drawCircle(cx - r * 0.68f, cy + r * 0.06f, r * 0.28f, fill)
        canvas.drawCircle(cx - r * 0.32f, cy + r * 0.55f, r * 0.16f, fill)
        canvas.drawCircle(cx + r * 0.42f, cy + r * 0.55f, r * 0.16f, fill)
        // Shell
        fill.color = Color.parseColor("#15803D")
        canvas.drawArc(cx - r * 0.58f, cy - r * 0.52f, cx + r * 0.85f, cy + r * 0.88f, 180f, 180f, true, fill)
        fill.color = Color.parseColor("#0F172A"); canvas.drawCircle(cx - r * 0.74f, cy, r * 0.06f, fill)
    }

    private fun drawPig(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#F472B6")
        canvas.drawCircle(cx - r * 0.55f, cy - r * 0.55f, r * 0.28f, fill)
        canvas.drawCircle(cx + r * 0.55f, cy - r * 0.55f, r * 0.28f, fill)
        fill.color = Color.parseColor("#FBCFE8")
        canvas.drawCircle(cx, cy, r * 0.74f, fill)
        fill.color = Color.parseColor("#F472B6")
        canvas.drawOval(cx - r * 0.34f, cy + r * 0.02f, cx + r * 0.34f, cy + r * 0.44f, fill)
        cuteEyesAndSmile(canvas, cx, cy - r * 0.10f, r * 0.85f)
        fill.color = Color.parseColor("#9D174D")
        canvas.drawCircle(cx - r * 0.12f, cy + r * 0.22f, r * 0.06f, fill)
        canvas.drawCircle(cx + r * 0.12f, cy + r * 0.22f, r * 0.06f, fill)
    }

    private fun drawSheep(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.WHITE
        for (i in 0 until 8) {
            val a = i * PI * 2.0 / 8.0
            canvas.drawCircle(cx + (r * 0.52f * cos(a)).toFloat(), cy + (r * 0.52f * sin(a)).toFloat(), r * 0.34f, fill)
        }
        fill.color = Color.parseColor("#FDE68A")
        canvas.drawCircle(cx, cy + r * 0.06f, r * 0.48f, fill)
        cuteEyesAndSmile(canvas, cx, cy + r * 0.06f, r * 0.70f)
    }

    private fun drawMonkey(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#92400E")
        canvas.drawCircle(cx - r * 0.74f, cy, r * 0.26f, fill)
        canvas.drawCircle(cx + r * 0.74f, cy, r * 0.26f, fill)
        canvas.drawCircle(cx, cy, r * 0.72f, fill)
        fill.color = Color.parseColor("#FDE68A")
        canvas.drawOval(cx - r * 0.52f, cy - r * 0.28f, cx + r * 0.52f, cy + r * 0.58f, fill)
        cuteEyesAndSmile(canvas, cx, cy, r * 0.84f)
    }

    private fun drawDinosaur(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#16A34A")
        // Long neck + head + body + tail
        canvas.drawOval(cx - r * 0.40f, cy + r * 0.02f, cx + r * 0.72f, cy + r * 0.72f, fill)
        canvas.drawRoundRect(cx - r * 0.44f, cy - r * 0.74f, cx - r * 0.08f, cy + r * 0.30f, r * 0.16f, r * 0.16f, fill)
        canvas.drawOval(cx - r * 0.80f, cy - r * 0.82f, cx - r * 0.08f, cy - r * 0.36f, fill)
        // Spikes
        fill.color = Color.parseColor("#FACC15")
        canvas.drawCircle(cx + r * 0.02f, cy - r * 0.35f, r * 0.12f, fill)
        canvas.drawCircle(cx + r * 0.18f, cy - r * 0.06f, r * 0.12f, fill)
        fill.color = Color.WHITE; canvas.drawCircle(cx - r * 0.48f, cy - r * 0.62f, r * 0.10f, fill)
        fill.color = Color.parseColor("#0F172A"); canvas.drawCircle(cx - r * 0.50f, cy - r * 0.62f, r * 0.05f, fill)
    }

    private fun drawBird(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#38BDF8")
        canvas.drawCircle(cx, cy, r * 0.64f, fill)
        fill.color = Color.parseColor("#0284C7")
        canvas.drawOval(cx - r * 0.10f, cy - r * 0.10f, cx + r * 0.78f, cy + r * 0.42f, fill)
        fill.color = Color.parseColor("#F97316")
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.56f, cy - r * 0.12f); lineTo(cx - r * 0.94f, cy + r * 0.02f); lineTo(cx - r * 0.56f, cy + r * 0.18f); close() }, fill)
        fill.color = Color.parseColor("#0F172A"); canvas.drawCircle(cx - r * 0.28f, cy - r * 0.16f, r * 0.09f, fill)
    }

    // ===== FRUITS & FOOD =====
    private fun drawApple(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EF4444")
        canvas.drawCircle(cx - r * 0.22f, cy + r * 0.10f, r * 0.56f, fill)
        canvas.drawCircle(cx + r * 0.22f, cy + r * 0.10f, r * 0.56f, fill)
        // Stem & green leaf
        stroke.color = Color.parseColor("#78350F"); stroke.strokeWidth = r * 0.10f
        canvas.drawLine(cx, cy - r * 0.42f, cx + r * 0.08f, cy - r * 0.80f, stroke)
        fill.color = Color.parseColor("#22C55E")
        canvas.drawOval(cx + r * 0.04f, cy - r * 0.82f, cx + r * 0.54f, cy - r * 0.48f, fill)
        fill.color = Color.argb(140, 255, 255, 255)
        canvas.drawOval(cx - r * 0.52f, cy - r * 0.22f, cx - r * 0.26f, cy + r * 0.10f, fill)
    }

    private fun drawBanana(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        stroke.color = Color.parseColor("#FACC15"); stroke.strokeWidth = r * 0.34f
        canvas.drawArc(cx - r * 0.88f, cy - r * 0.88f, cx + r * 0.78f, cy + r * 0.72f, 22f, 118f, false, stroke)
        fill.color = Color.parseColor("#78350F")
        canvas.drawCircle(cx + r * 0.58f, cy - r * 0.42f, r * 0.10f, fill)
    }

    private fun drawOrange(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#F97316"); canvas.drawCircle(cx, cy + r * 0.08f, r * 0.72f, fill)
        fill.color = Color.parseColor("#22C55E"); canvas.drawOval(cx - r * 0.04f, cy - r * 0.88f, cx + r * 0.48f, cy - r * 0.52f, fill)
        fill.color = Color.argb(120, 255, 255, 255); canvas.drawCircle(cx - r * 0.26f, cy - r * 0.18f, r * 0.16f, fill)
    }

    private fun drawGrapes(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#22C55E"); canvas.drawOval(cx - r * 0.10f, cy - r * 0.90f, cx + r * 0.44f, cy - r * 0.58f, fill)
        fill.color = Color.parseColor("#9333EA")
        val pts = listOf(-0.32f to -0.25f, 0f to -0.25f, 0.32f to -0.25f, -0.18f to 0.08f, 0.18f to 0.08f, 0f to 0.42f)
        for ((px, py) in pts) canvas.drawCircle(cx + r * px, cy + r * py, r * 0.24f, fill)
    }

    private fun drawStrawberry(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EF4444")
        canvas.drawPath(Path().apply {
            moveTo(cx - r * 0.62f, cy - r * 0.28f)
            quadTo(cx, cy - r * 0.52f, cx + r * 0.62f, cy - r * 0.28f)
            quadTo(cx + r * 0.58f, cy + r * 0.52f, cx, cy + r * 0.82f)
            quadTo(cx - r * 0.58f, cy + r * 0.52f, cx - r * 0.62f, cy - r * 0.28f)
            close()
        }, fill)
        fill.color = Color.parseColor("#22C55E")
        canvas.drawOval(cx - r * 0.48f, cy - r * 0.64f, cx + r * 0.48f, cy - r * 0.22f, fill)
        fill.color = Color.parseColor("#FEF08A")
        listOf(-0.22f to 0.02f, 0.22f to 0.02f, 0f to 0.28f, -0.18f to 0.42f, 0.18f to 0.42f).forEach { (sx, sy) ->
            canvas.drawCircle(cx + r * sx, cy + r * sy, r * 0.055f, fill)
        }
    }

    private fun drawCarrot(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#22C55E")
        canvas.drawOval(cx - r * 0.34f, cy - r * 0.94f, cx + r * 0.34f, cy - r * 0.38f, fill)
        fill.color = Color.parseColor("#F97316")
        canvas.drawPath(Path().apply {
            moveTo(cx - r * 0.42f, cy - r * 0.42f); lineTo(cx + r * 0.42f, cy - r * 0.42f); lineTo(cx, cy + r * 0.88f); close()
        }, fill)
    }

    private fun drawTomato(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#DC2626"); canvas.drawCircle(cx, cy + r * 0.10f, r * 0.70f, fill)
        fill.color = Color.parseColor("#16A34A"); canvas.drawOval(cx - r * 0.36f, cy - r * 0.68f, cx + r * 0.36f, cy - r * 0.40f, fill)
    }

    private fun drawWatermelon(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#16A34A")
        canvas.drawArc(cx - r * 0.88f, cy - r * 0.44f, cx + r * 0.88f, cy + r * 0.88f, 0f, 180f, true, fill)
        fill.color = Color.parseColor("#EF4444")
        canvas.drawArc(cx - r * 0.74f, cy - r * 0.30f, cx + r * 0.74f, cy + r * 0.74f, 0f, 180f, true, fill)
        fill.color = Color.parseColor("#1E293B")
        listOf(-0.30f to 0.34f, 0f to 0.46f, 0.30f to 0.34f).forEach { (x, y) -> canvas.drawCircle(cx + r * x, cy + r * y, r * 0.06f, fill) }
    }

    private fun drawCake(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#F472B6")
        canvas.drawRoundRect(cx - r * 0.74f, cy - r * 0.06f, cx + r * 0.74f, cy + r * 0.74f, r * 0.14f, r * 0.14f, fill)
        fill.color = Color.parseColor("#FEF3C7")
        canvas.drawRoundRect(cx - r * 0.74f, cy - r * 0.10f, cx + r * 0.74f, cy + r * 0.22f, r * 0.14f, r * 0.14f, fill)
        // Candle & flame
        fill.color = Color.parseColor("#3B82F6"); canvas.drawRect(cx - r * 0.10f, cy - r * 0.56f, cx + r * 0.10f, cy - r * 0.08f, fill)
        fill.color = Color.parseColor("#FACC15"); canvas.drawOval(cx - r * 0.14f, cy - r * 0.88f, cx + r * 0.14f, cy - r * 0.54f, fill)
    }

    private fun drawPizza(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#D97706")
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.76f, cy - r * 0.58f); lineTo(cx + r * 0.76f, cy - r * 0.58f); lineTo(cx, cy + r * 0.84f); close() }, fill)
        fill.color = Color.parseColor("#FACC15")
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.62f, cy - r * 0.38f); lineTo(cx + r * 0.62f, cy - r * 0.38f); lineTo(cx, cy + r * 0.78f); close() }, fill)
        fill.color = Color.parseColor("#DC2626")
        canvas.drawCircle(cx - r * 0.18f, cy - r * 0.12f, r * 0.14f, fill)
        canvas.drawCircle(cx + r * 0.20f, cy - r * 0.04f, r * 0.14f, fill)
        canvas.drawCircle(cx, cy + r * 0.32f, r * 0.12f, fill)
    }

    private fun drawMilk(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.WHITE
        canvas.drawRoundRect(cx - r * 0.48f, cy - r * 0.42f, cx + r * 0.48f, cy + r * 0.80f, r * 0.12f, r * 0.12f, fill)
        fill.color = Color.parseColor("#3B82F6")
        canvas.drawRect(cx - r * 0.48f, cy - r * 0.02f, cx + r * 0.48f, cy + r * 0.42f, fill)
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.48f, cy - r * 0.42f); lineTo(cx, cy - r * 0.82f); lineTo(cx + r * 0.48f, cy - r * 0.42f); close() }, fill)
    }

    private fun drawEgg(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FEF3C7")
        canvas.drawOval(cx - r * 0.58f, cy - r * 0.76f, cx + r * 0.58f, cy + r * 0.76f, fill)
        stroke.color = Color.parseColor("#F59E0B"); stroke.strokeWidth = r * 0.06f
        canvas.drawOval(cx - r * 0.58f, cy - r * 0.76f, cx + r * 0.58f, cy + r * 0.76f, stroke)
    }

    private fun drawBread(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#D97706")
        canvas.drawRoundRect(cx - r * 0.74f, cy - r * 0.48f, cx + r * 0.74f, cy + r * 0.62f, r * 0.28f, r * 0.28f, fill)
        fill.color = Color.parseColor("#FEF3C7")
        canvas.drawRoundRect(cx - r * 0.56f, cy - r * 0.30f, cx + r * 0.56f, cy + r * 0.46f, r * 0.18f, r * 0.18f, fill)
    }

    private fun drawIceCream(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#D97706")
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.46f, cy - r * 0.04f); lineTo(cx + r * 0.46f, cy - r * 0.04f); lineTo(cx, cy + r * 0.88f); close() }, fill)
        fill.color = Color.parseColor("#F472B6"); canvas.drawCircle(cx, cy - r * 0.32f, r * 0.48f, fill)
        fill.color = Color.parseColor("#EF4444"); canvas.drawCircle(cx, cy - r * 0.82f, r * 0.14f, fill)
    }

    private fun drawSoup(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EA580C")
        canvas.drawArc(cx - r * 0.78f, cy - r * 0.30f, cx + r * 0.78f, cy + r * 0.80f, 0f, 180f, true, fill)
        fill.color = Color.parseColor("#FACC15")
        canvas.drawOval(cx - r * 0.66f, cy + r * 0.08f, cx + r * 0.66f, cy + r * 0.36f, fill)
    }

    private fun drawWaterDrop(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#38BDF8")
        canvas.drawPath(Path().apply {
            moveTo(cx, cy - r * 0.84f)
            cubicTo(cx + r * 0.75f, cy + r * 0.10f, cx + r * 0.65f, cy + r * 0.82f, cx, cy + r * 0.82f)
            cubicTo(cx - r * 0.65f, cy + r * 0.82f, cx - r * 0.75f, cy + r * 0.10f, cx, cy - r * 0.84f)
            close()
        }, fill)
    }

    // ===== VEHICLES =====
    private fun drawCar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EF4444")
        canvas.drawRoundRect(cx - r * 0.86f, cy - r * 0.06f, cx + r * 0.86f, cy + r * 0.48f, r * 0.22f, r * 0.22f, fill)
        canvas.drawRoundRect(cx - r * 0.52f, cy - r * 0.52f, cx + r * 0.48f, cy + r * 0.08f, r * 0.22f, r * 0.22f, fill)
        fill.color = Color.parseColor("#BAE6FD")
        canvas.drawRoundRect(cx - r * 0.38f, cy - r * 0.40f, cx + r * 0.34f, cy - r * 0.04f, r * 0.10f, r * 0.10f, fill)
        fill.color = Color.parseColor("#1E293B")
        canvas.drawCircle(cx - r * 0.48f, cy + r * 0.48f, r * 0.24f, fill)
        canvas.drawCircle(cx + r * 0.48f, cy + r * 0.48f, r * 0.24f, fill)
    }

    private fun drawBus(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FACC15")
        canvas.drawRoundRect(cx - r * 0.86f, cy - r * 0.48f, cx + r * 0.86f, cy + r * 0.48f, r * 0.18f, r * 0.18f, fill)
        fill.color = Color.parseColor("#38BDF8")
        for (i in -1..1) canvas.drawRoundRect(cx + i * r * 0.50f - r * 0.20f, cy - r * 0.34f, cx + i * r * 0.50f + r * 0.20f, cy + r * 0.04f, 8f, 8f, fill)
        fill.color = Color.parseColor("#1E293B")
        canvas.drawCircle(cx - r * 0.48f, cy + r * 0.50f, r * 0.22f, fill)
        canvas.drawCircle(cx + r * 0.48f, cy + r * 0.50f, r * 0.22f, fill)
    }

    private fun drawBike(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        stroke.color = Color.parseColor("#1E293B"); stroke.strokeWidth = r * 0.10f
        canvas.drawCircle(cx - r * 0.52f, cy + r * 0.34f, r * 0.32f, stroke)
        canvas.drawCircle(cx + r * 0.52f, cy + r * 0.34f, r * 0.32f, stroke)
        stroke.color = Color.parseColor("#2563EB")
        canvas.drawLine(cx - r * 0.52f, cy + r * 0.34f, cx - r * 0.04f, cy - r * 0.24f, stroke)
        canvas.drawLine(cx - r * 0.04f, cy - r * 0.24f, cx + r * 0.52f, cy + r * 0.34f, stroke)
        canvas.drawLine(cx - r * 0.52f, cy + r * 0.34f, cx + r * 0.10f, cy + r * 0.34f, stroke)
    }

    private fun drawTrain(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#2563EB")
        canvas.drawRoundRect(cx - r * 0.58f, cy - r * 0.72f, cx + r * 0.58f, cy + r * 0.54f, r * 0.20f, r * 0.20f, fill)
        fill.color = Color.parseColor("#BAE6FD")
        canvas.drawRoundRect(cx - r * 0.42f, cy - r * 0.54f, cx + r * 0.42f, cy - r * 0.04f, r * 0.10f, r * 0.10f, fill)
        fill.color = Color.parseColor("#FACC15")
        canvas.drawCircle(cx - r * 0.28f, cy + r * 0.26f, r * 0.12f, fill)
        canvas.drawCircle(cx + r * 0.28f, cy + r * 0.26f, r * 0.12f, fill)
    }

    private fun drawPlane(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#2563EB")
        canvas.drawOval(cx - r * 0.86f, cy - r * 0.22f, cx + r * 0.86f, cy + r * 0.22f, fill)
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.12f, cy - r * 0.14f); lineTo(cx + r * 0.28f, cy - r * 0.78f); lineTo(cx + r * 0.44f, cy - r * 0.14f); close() }, fill)
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.12f, cy + r * 0.14f); lineTo(cx + r * 0.28f, cy + r * 0.78f); lineTo(cx + r * 0.44f, cy + r * 0.14f); close() }, fill)
    }

    private fun drawBoat(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EF4444")
        canvas.drawPath(Path().apply { moveTo(cx, cy - r * 0.84f); lineTo(cx + r * 0.62f, cy + r * 0.14f); lineTo(cx, cy + r * 0.14f); close() }, fill)
        fill.color = Color.parseColor("#92400E")
        canvas.drawPath(Path().apply {
            moveTo(cx - r * 0.82f, cy + r * 0.22f); lineTo(cx + r * 0.82f, cy + r * 0.22f)
            lineTo(cx + r * 0.56f, cy + r * 0.72f); lineTo(cx - r * 0.56f, cy + r * 0.72f); close()
        }, fill)
    }

    private fun drawRocket(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EF4444")
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.34f, cy + r * 0.16f); lineTo(cx - r * 0.74f, cy + r * 0.66f); lineTo(cx - r * 0.22f, cy + r * 0.54f); close() }, fill)
        canvas.drawPath(Path().apply { moveTo(cx + r * 0.34f, cy + r * 0.16f); lineTo(cx + r * 0.74f, cy + r * 0.66f); lineTo(cx + r * 0.22f, cy + r * 0.54f); close() }, fill)
        fill.color = Color.parseColor("#F8FAFC")
        canvas.drawOval(cx - r * 0.38f, cy - r * 0.86f, cx + r * 0.38f, cy + r * 0.58f, fill)
        fill.color = Color.parseColor("#38BDF8"); canvas.drawCircle(cx, cy - r * 0.18f, r * 0.20f, fill)
        fill.color = Color.parseColor("#F97316"); canvas.drawCircle(cx, cy + r * 0.72f, r * 0.20f, fill)
    }

    // ===== NATURE =====
    private fun drawSun(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        stroke.color = Color.parseColor("#F59E0B"); stroke.strokeWidth = r * 0.12f
        for (i in 0 until 8) {
            val a = i * PI / 4.0
            canvas.drawLine(cx + (r * 0.56f * cos(a)).toFloat(), cy + (r * 0.56f * sin(a)).toFloat(), cx + (r * 0.90f * cos(a)).toFloat(), cy + (r * 0.90f * sin(a)).toFloat(), stroke)
        }
        fill.color = Color.parseColor("#FACC15"); canvas.drawCircle(cx, cy, r * 0.48f, fill)
    }

    private fun drawMoon(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FDE047"); canvas.drawCircle(cx, cy, r * 0.68f, fill)
        fill.color = Color.parseColor("#1E293B"); canvas.drawCircle(cx + r * 0.28f, cy - r * 0.14f, r * 0.56f, fill)
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#E0F2FE")
        canvas.drawCircle(cx - r * 0.38f, cy + r * 0.14f, r * 0.38f, fill)
        canvas.drawCircle(cx, cy - r * 0.10f, r * 0.46f, fill)
        canvas.drawCircle(cx + r * 0.40f, cy + r * 0.14f, r * 0.36f, fill)
    }

    private fun drawRainbow(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val cols = listOf("#EF4444", "#F97316", "#FACC15", "#22C55E", "#3B82F6")
        stroke.strokeWidth = r * 0.14f
        cols.forEachIndexed { i, hex ->
            stroke.color = Color.parseColor(hex)
            val rad = r * (0.86f - i * 0.13f)
            canvas.drawArc(cx - rad, cy - rad + r * 0.25f, cx + rad, cy + rad + r * 0.25f, 180f, 180f, false, stroke)
        }
    }

    private fun drawTree(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#92400E"); canvas.drawRoundRect(cx - r * 0.16f, cy + r * 0.10f, cx + r * 0.16f, cy + r * 0.86f, 8f, 8f, fill)
        fill.color = Color.parseColor("#22C55E")
        canvas.drawCircle(cx, cy - r * 0.30f, r * 0.48f, fill)
        canvas.drawCircle(cx - r * 0.36f, cy + r * 0.04f, r * 0.36f, fill)
        canvas.drawCircle(cx + r * 0.36f, cy + r * 0.04f, r * 0.36f, fill)
    }

    private fun drawFlower(canvas: Canvas, cx: Float, cy: Float, r: Float, petalColor: Int, centerColor: Int) {
        fill.color = petalColor
        for (i in 0 until 6) {
            val a = i * PI / 3.0
            canvas.drawCircle(cx + (r * 0.46f * cos(a)).toFloat(), cy + (r * 0.46f * sin(a)).toFloat(), r * 0.32f, fill)
        }
        fill.color = centerColor; canvas.drawCircle(cx, cy, r * 0.32f, fill)
    }

    private fun drawMountain(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#64748B")
        canvas.drawPath(Path().apply { moveTo(cx, cy - r * 0.78f); lineTo(cx + r * 0.86f, cy + r * 0.72f); lineTo(cx - r * 0.86f, cy + r * 0.72f); close() }, fill)
        fill.color = Color.WHITE
        canvas.drawPath(Path().apply { moveTo(cx, cy - r * 0.78f); lineTo(cx + r * 0.28f, cy - r * 0.28f); lineTo(cx - r * 0.28f, cy - r * 0.28f); close() }, fill)
    }

    private fun drawVolcano(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#78350F")
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.26f, cy - r * 0.42f); lineTo(cx + r * 0.26f, cy - r * 0.42f); lineTo(cx + r * 0.86f, cy + r * 0.74f); lineTo(cx - r * 0.86f, cy + r * 0.74f); close() }, fill)
        fill.color = Color.parseColor("#EF4444"); canvas.drawCircle(cx, cy - r * 0.56f, r * 0.24f, fill)
        fill.color = Color.parseColor("#F97316"); canvas.drawCircle(cx - r * 0.22f, cy - r * 0.72f, r * 0.14f, fill)
        canvas.drawCircle(cx + r * 0.22f, cy - r * 0.72f, r * 0.14f, fill)
    }

    private fun drawIsland(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#38BDF8"); canvas.drawRoundRect(cx - r * 0.90f, cy + r * 0.36f, cx + r * 0.90f, cy + r * 0.76f, r * 0.2f, r * 0.2f, fill)
        fill.color = Color.parseColor("#FDE047"); canvas.drawArc(cx - r * 0.74f, cy - r * 0.10f, cx + r * 0.74f, cy + r * 0.82f, 180f, 180f, true, fill)
        drawTree(canvas, cx, cy - r * 0.15f, r * 0.62f)
    }

    private fun drawLake(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#0EA5E9"); canvas.drawOval(cx - r * 0.88f, cy - r * 0.22f, cx + r * 0.88f, cy + r * 0.66f, fill)
        fill.color = Color.parseColor("#BAE6FD"); canvas.drawOval(cx - r * 0.44f, cy + r * 0.06f, cx + r * 0.28f, cy + r * 0.22f, fill)
    }

    // ===== HOME, SCHOOL & TOYS =====
    private fun drawHouse(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FEF3C7"); canvas.drawRect(cx - r * 0.60f, cy - r * 0.06f, cx + r * 0.60f, cy + r * 0.76f, fill)
        fill.color = Color.parseColor("#EF4444")
        canvas.drawPath(Path().apply { moveTo(cx, cy - r * 0.82f); lineTo(cx + r * 0.82f, cy - r * 0.02f); lineTo(cx - r * 0.82f, cy - r * 0.02f); close() }, fill)
        fill.color = Color.parseColor("#92400E"); canvas.drawRoundRect(cx - r * 0.18f, cy + r * 0.26f, cx + r * 0.18f, cy + r * 0.76f, 6f, 6f, fill)
    }

    private fun drawCastle(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#A78BFA")
        canvas.drawRect(cx - r * 0.68f, cy - r * 0.22f, cx + r * 0.68f, cy + r * 0.76f, fill)
        canvas.drawRect(cx - r * 0.74f, cy - r * 0.62f, cx - r * 0.34f, cy + r * 0.76f, fill)
        canvas.drawRect(cx + r * 0.34f, cy - r * 0.62f, cx + r * 0.74f, cy + r * 0.76f, fill)
        fill.color = Color.parseColor("#EC4899")
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.54f, cy - r * 0.92f); lineTo(cx - r * 0.30f, cy - r * 0.58f); lineTo(cx - r * 0.78f, cy - r * 0.58f); close() }, fill)
        canvas.drawPath(Path().apply { moveTo(cx + r * 0.54f, cy - r * 0.92f); lineTo(cx + r * 0.78f, cy - r * 0.58f); lineTo(cx + r * 0.30f, cy - r * 0.58f); close() }, fill)
        fill.color = Color.parseColor("#4C1D95"); canvas.drawRoundRect(cx - r * 0.20f, cy + r * 0.24f, cx + r * 0.20f, cy + r * 0.76f, r * 0.2f, r * 0.2f, fill)
    }

    private fun drawTent(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#10B981")
        canvas.drawPath(Path().apply { moveTo(cx, cy - r * 0.78f); lineTo(cx + r * 0.84f, cy + r * 0.74f); lineTo(cx - r * 0.84f, cy + r * 0.74f); close() }, fill)
        fill.color = Color.parseColor("#064E3B")
        canvas.drawPath(Path().apply { moveTo(cx, cy + r * 0.02f); lineTo(cx + r * 0.28f, cy + r * 0.74f); lineTo(cx - r * 0.28f, cy + r * 0.74f); close() }, fill)
    }

    private fun drawBook(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#2563EB"); canvas.drawRoundRect(cx - r * 0.64f, cy - r * 0.74f, cx + r * 0.64f, cy + r * 0.74f, r * 0.14f, r * 0.14f, fill)
        fill.color = Color.WHITE; canvas.drawRect(cx - r * 0.42f, cy - r * 0.52f, cx + r * 0.46f, cy - r * 0.24f, fill)
        fill.color = Color.parseColor("#93C5FD"); canvas.drawRect(cx - r * 0.42f, cy - r * 0.06f, cx + r * 0.42f, cy + r * 0.08f, fill)
    }

    private fun drawPencil(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        canvas.save(); canvas.rotate(-38f, cx, cy)
        fill.color = Color.parseColor("#FACC15"); canvas.drawRect(cx - r * 0.22f, cy - r * 0.60f, cx + r * 0.22f, cy + r * 0.46f, fill)
        fill.color = Color.parseColor("#F472B6"); canvas.drawRoundRect(cx - r * 0.22f, cy - r * 0.84f, cx + r * 0.22f, cy - r * 0.58f, 6f, 6f, fill)
        fill.color = Color.parseColor("#FDE68A"); canvas.drawPath(Path().apply { moveTo(cx - r * 0.22f, cy + r * 0.46f); lineTo(cx + r * 0.22f, cy + r * 0.46f); lineTo(cx, cy + r * 0.88f); close() }, fill)
        canvas.restore()
    }

    private fun drawBackpack(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#3B82F6"); canvas.drawRoundRect(cx - r * 0.64f, cy - r * 0.56f, cx + r * 0.64f, cy + r * 0.76f, r * 0.30f, r * 0.30f, fill)
        fill.color = Color.parseColor("#1D4ED8"); canvas.drawRoundRect(cx - r * 0.42f, cy + r * 0.08f, cx + r * 0.42f, cy + r * 0.62f, r * 0.14f, r * 0.14f, fill)
        stroke.color = Color.parseColor("#1D4ED8"); stroke.strokeWidth = r * 0.12f
        canvas.drawArc(cx - r * 0.28f, cy - r * 0.86f, cx + r * 0.28f, cy - r * 0.34f, 180f, 180f, false, stroke)
    }

    private fun drawBall(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.WHITE; canvas.drawCircle(cx, cy, r * 0.74f, fill)
        stroke.color = Color.parseColor("#1E293B"); stroke.strokeWidth = r * 0.06f; canvas.drawCircle(cx, cy, r * 0.74f, stroke)
        fill.color = Color.parseColor("#1E293B"); canvas.drawCircle(cx, cy, r * 0.24f, fill)
        for (i in 0 until 5) {
            val a = i * PI * 2.0 / 5.0
            canvas.drawCircle(cx + (r * 0.62f * cos(a)).toFloat(), cy + (r * 0.62f * sin(a)).toFloat(), r * 0.14f, fill)
        }
    }

    private fun drawBalloon(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EC4899"); canvas.drawOval(cx - r * 0.56f, cy - r * 0.84f, cx + r * 0.56f, cy + r * 0.38f, fill)
        fill.color = Color.argb(140, 255, 255, 255); canvas.drawOval(cx - r * 0.34f, cy - r * 0.62f, cx - r * 0.12f, cy - r * 0.26f, fill)
        stroke.color = Color.parseColor("#64748B"); stroke.strokeWidth = r * 0.06f
        canvas.drawLine(cx, cy + r * 0.38f, cx, cy + r * 0.88f, stroke)
    }

    private fun drawMiniRobot(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#60A5FA"); canvas.drawRoundRect(cx - r * 0.62f, cy - r * 0.52f, cx + r * 0.62f, cy + r * 0.42f, r * 0.24f, r * 0.24f, fill)
        fill.color = Color.parseColor("#0F172A"); canvas.drawRoundRect(cx - r * 0.46f, cy - r * 0.36f, cx + r * 0.46f, cy + r * 0.24f, r * 0.14f, r * 0.14f, fill)
        fill.color = Color.parseColor("#38BDF8")
        canvas.drawCircle(cx - r * 0.18f, cy - r * 0.08f, r * 0.10f, fill)
        canvas.drawCircle(cx + r * 0.18f, cy - r * 0.08f, r * 0.10f, fill)
        stroke.color = Color.parseColor("#2563EB"); stroke.strokeWidth = r * 0.08f
        canvas.drawLine(cx, cy - r * 0.52f, cx, cy - r * 0.82f, stroke)
        fill.color = Color.parseColor("#FACC15"); canvas.drawCircle(cx, cy - r * 0.84f, r * 0.12f, fill)
    }

    private fun drawKite(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#8B5CF6")
        canvas.drawPath(Path().apply { moveTo(cx, cy - r * 0.82f); lineTo(cx + r * 0.62f, cy - r * 0.08f); lineTo(cx, cy + r * 0.54f); lineTo(cx - r * 0.62f, cy - r * 0.08f); close() }, fill)
        stroke.color = Color.parseColor("#FACC15"); stroke.strokeWidth = r * 0.07f
        canvas.drawLine(cx, cy + r * 0.54f, cx + r * 0.34f, cy + r * 0.90f, stroke)
    }

    private fun drawUmbrella(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#3B82F6")
        canvas.drawArc(cx - r * 0.84f, cy - r * 0.72f, cx + r * 0.84f, cy + r * 0.58f, 180f, 180f, true, fill)
        stroke.color = Color.parseColor("#1E293B"); stroke.strokeWidth = r * 0.09f
        canvas.drawLine(cx, cy - r * 0.06f, cx, cy + r * 0.74f, stroke)
        canvas.drawArc(cx - r * 0.24f, cy + r * 0.58f, cx, cy + r * 0.84f, 0f, 180f, false, stroke)
    }

    private fun drawHat(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#2563EB")
        canvas.drawArc(cx - r * 0.66f, cy - r * 0.56f, cx + r * 0.66f, cy + r * 0.68f, 180f, 180f, true, fill)
        canvas.drawRoundRect(cx - r * 0.86f, cy + r * 0.02f, cx + r * 0.86f, cy + r * 0.26f, r * 0.12f, r * 0.12f, fill)
    }

    private fun drawShirt(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EF4444")
        canvas.drawPath(Path().apply {
            moveTo(cx - r * 0.44f, cy - r * 0.64f); lineTo(cx + r * 0.44f, cy - r * 0.64f)
            lineTo(cx + r * 0.86f, cy - r * 0.16f); lineTo(cx + r * 0.62f, cy + r * 0.06f)
            lineTo(cx + r * 0.46f, cy - r * 0.12f); lineTo(cx + r * 0.46f, cy + r * 0.74f)
            lineTo(cx - r * 0.46f, cy + r * 0.74f); lineTo(cx - r * 0.46f, cy - r * 0.12f)
            lineTo(cx - r * 0.62f, cy + r * 0.06f); lineTo(cx - r * 0.86f, cy - r * 0.16f); close()
        }, fill)
    }

    private fun drawShoe(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#3B82F6")
        canvas.drawRoundRect(cx - r * 0.78f, cy + r * 0.02f, cx + r * 0.82f, cy + r * 0.54f, r * 0.22f, r * 0.22f, fill)
        canvas.drawRoundRect(cx - r * 0.74f, cy - r * 0.42f, cx + r * 0.08f, cy + r * 0.34f, r * 0.18f, r * 0.18f, fill)
        fill.color = Color.WHITE; canvas.drawRoundRect(cx - r * 0.78f, cy + r * 0.38f, cx + r * 0.82f, cy + r * 0.56f, 8f, 8f, fill)
    }

    private fun drawCrown(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FACC15")
        canvas.drawPath(Path().apply {
            moveTo(cx - r * 0.74f, cy + r * 0.54f); lineTo(cx - r * 0.82f, cy - r * 0.46f)
            lineTo(cx - r * 0.32f, cy); lineTo(cx, cy - r * 0.68f); lineTo(cx + r * 0.32f, cy)
            lineTo(cx + r * 0.82f, cy - r * 0.46f); lineTo(cx + r * 0.74f, cy + r * 0.54f); close()
        }, fill)
    }

    private fun drawGift(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EC4899"); canvas.drawRoundRect(cx - r * 0.68f, cy - r * 0.32f, cx + r * 0.68f, cy + r * 0.76f, r * 0.14f, r * 0.14f, fill)
        fill.color = Color.parseColor("#FACC15")
        canvas.drawRect(cx - r * 0.14f, cy - r * 0.32f, cx + r * 0.14f, cy + r * 0.76f, fill)
        canvas.drawRect(cx - r * 0.68f, cy + r * 0.08f, cx + r * 0.68f, cy + r * 0.34f, fill)
        canvas.drawCircle(cx - r * 0.24f, cy - r * 0.50f, r * 0.22f, fill)
        canvas.drawCircle(cx + r * 0.24f, cy - r * 0.50f, r * 0.22f, fill)
    }

    private fun drawGuitar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        canvas.save(); canvas.rotate(-35f, cx, cy)
        fill.color = Color.parseColor("#D97706")
        canvas.drawCircle(cx, cy + r * 0.34f, r * 0.44f, fill)
        canvas.drawCircle(cx, cy - r * 0.02f, r * 0.30f, fill)
        fill.color = Color.parseColor("#78350F")
        canvas.drawRect(cx - r * 0.10f, cy - r * 0.86f, cx + r * 0.10f, cy - r * 0.10f, fill)
        canvas.drawCircle(cx, cy + r * 0.24f, r * 0.14f, fill)
        canvas.restore()
    }

    private fun drawPiano(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.WHITE; canvas.drawRoundRect(cx - r * 0.80f, cy - r * 0.48f, cx + r * 0.80f, cy + r * 0.56f, 10f, 10f, fill)
        stroke.color = Color.parseColor("#1E293B"); stroke.strokeWidth = r * 0.06f
        canvas.drawRoundRect(cx - r * 0.80f, cy - r * 0.48f, cx + r * 0.80f, cy + r * 0.56f, 10f, 10f, stroke)
        fill.color = Color.parseColor("#0F172A")
        for (i in listOf(-0.46f, -0.14f, 0.18f, 0.48f)) canvas.drawRect(cx + r * i - r * 0.10f, cy - r * 0.46f, cx + r * i + r * 0.10f, cy + r * 0.12f, fill)
    }

    private fun drawDrum(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EF4444"); canvas.drawRoundRect(cx - r * 0.74f, cy - r * 0.34f, cx + r * 0.74f, cy + r * 0.62f, r * 0.16f, r * 0.16f, fill)
        fill.color = Color.parseColor("#FEF3C7"); canvas.drawOval(cx - r * 0.74f, cy - r * 0.54f, cx + r * 0.74f, cy - r * 0.14f, fill)
        stroke.color = Color.parseColor("#FACC15"); stroke.strokeWidth = r * 0.08f
        canvas.drawLine(cx - r * 0.50f, cy - r * 0.20f, cx, cy + r * 0.56f, stroke)
        canvas.drawLine(cx, cy + r * 0.56f, cx + r * 0.50f, cy - r * 0.20f, stroke)
    }

    private fun drawLamp(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FACC15")
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.42f, cy - r * 0.72f); lineTo(cx + r * 0.42f, cy - r * 0.72f); lineTo(cx + r * 0.72f, cy + r * 0.02f); lineTo(cx - r * 0.72f, cy + r * 0.02f); close() }, fill)
        stroke.color = Color.parseColor("#475569"); stroke.strokeWidth = r * 0.12f
        canvas.drawLine(cx, cy + r * 0.02f, cx, cy + r * 0.74f, stroke)
        canvas.drawLine(cx - r * 0.36f, cy + r * 0.74f, cx + r * 0.36f, cy + r * 0.74f, stroke)
    }

    private fun drawBed(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#92400E")
        canvas.drawRect(cx - r * 0.82f, cy - r * 0.34f, cx - r * 0.66f, cy + r * 0.68f, fill)
        canvas.drawRect(cx + r * 0.66f, cy + r * 0.06f, cx + r * 0.82f, cy + r * 0.68f, fill)
        fill.color = Color.parseColor("#3B82F6"); canvas.drawRoundRect(cx - r * 0.68f, cy - r * 0.02f, cx + r * 0.72f, cy + r * 0.46f, 10f, 10f, fill)
        fill.color = Color.WHITE; canvas.drawRoundRect(cx - r * 0.62f, cy - r * 0.24f, cx - r * 0.18f, cy + r * 0.02f, 8f, 8f, fill)
    }

    private fun drawChair(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        stroke.color = Color.parseColor("#92400E"); stroke.strokeWidth = r * 0.14f
        canvas.drawLine(cx - r * 0.46f, cy - r * 0.74f, cx - r * 0.46f, cy + r * 0.76f, stroke)
        canvas.drawLine(cx - r * 0.46f, cy + r * 0.08f, cx + r * 0.50f, cy + r * 0.08f, stroke)
        canvas.drawLine(cx + r * 0.46f, cy + r * 0.08f, cx + r * 0.46f, cy + r * 0.76f, stroke)
    }

    private fun drawSofa(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#8B5CF6")
        canvas.drawRoundRect(cx - r * 0.78f, cy - r * 0.44f, cx + r * 0.78f, cy + r * 0.44f, r * 0.22f, r * 0.22f, fill)
        fill.color = Color.parseColor("#7C3AED")
        canvas.drawRoundRect(cx - r * 0.88f, cy - r * 0.04f, cx - r * 0.56f, cy + r * 0.54f, r * 0.16f, r * 0.16f, fill)
        canvas.drawRoundRect(cx + r * 0.56f, cy - r * 0.04f, cx + r * 0.88f, cy + r * 0.54f, r * 0.16f, r * 0.16f, fill)
    }

    // ===== BODY & EMOTIONS =====
    private fun drawEye(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.WHITE; canvas.drawOval(cx - r * 0.86f, cy - r * 0.48f, cx + r * 0.86f, cy + r * 0.48f, fill)
        stroke.color = Color.parseColor("#1E293B"); stroke.strokeWidth = r * 0.07f; canvas.drawOval(cx - r * 0.86f, cy - r * 0.48f, cx + r * 0.86f, cy + r * 0.48f, stroke)
        fill.color = Color.parseColor("#2563EB"); canvas.drawCircle(cx, cy, r * 0.36f, fill)
        fill.color = Color.parseColor("#0F172A"); canvas.drawCircle(cx, cy, r * 0.18f, fill)
        fill.color = Color.WHITE; canvas.drawCircle(cx + r * 0.10f, cy - r * 0.10f, r * 0.07f, fill)
    }

    private fun drawHand(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FDBA74")
        canvas.drawRoundRect(cx - r * 0.48f, cy - r * 0.06f, cx + r * 0.48f, cy + r * 0.74f, r * 0.24f, r * 0.24f, fill)
        for (i in -1..2) {
            val fx = cx + (i - 0.5f) * r * 0.28f
            canvas.drawRoundRect(fx - r * 0.10f, cy - r * 0.72f, fx + r * 0.10f, cy + r * 0.12f, r * 0.10f, r * 0.10f, fill)
        }
    }

    private fun drawEmotion(canvas: Canvas, cx: Float, cy: Float, r: Float, kind: String) {
        fill.color = when (kind) {
            "angry" -> Color.parseColor("#FCA5A5")
            "sad" -> Color.parseColor("#BAE6FD")
            else -> Color.parseColor("#FDE047")
        }
        canvas.drawCircle(cx, cy, r * 0.78f, fill)
        val ink = Color.parseColor("#1E293B")
        fill.color = ink; stroke.color = ink; stroke.strokeWidth = r * 0.09f
        when (kind) {
            "happy" -> cuteEyesAndSmile(canvas, cx, cy, r)
            "sad" -> {
                canvas.drawCircle(cx - r * 0.26f, cy - r * 0.12f, r * 0.10f, fill)
                canvas.drawCircle(cx + r * 0.26f, cy - r * 0.12f, r * 0.10f, fill)
                canvas.drawArc(cx - r * 0.28f, cy + r * 0.18f, cx + r * 0.28f, cy + r * 0.54f, 200f, 140f, false, stroke)
            }
            "angry" -> {
                canvas.drawLine(cx - r * 0.40f, cy - r * 0.30f, cx - r * 0.12f, cy - r * 0.16f, stroke)
                canvas.drawLine(cx + r * 0.40f, cy - r * 0.30f, cx + r * 0.12f, cy - r * 0.16f, stroke)
                canvas.drawCircle(cx - r * 0.24f, cy - r * 0.04f, r * 0.09f, fill)
                canvas.drawCircle(cx + r * 0.24f, cy - r * 0.04f, r * 0.09f, fill)
                canvas.drawArc(cx - r * 0.26f, cy + r * 0.24f, cx + r * 0.26f, cy + r * 0.52f, 200f, 140f, false, stroke)
            }
            "scared" -> {
                canvas.drawCircle(cx - r * 0.26f, cy - r * 0.14f, r * 0.12f, fill)
                canvas.drawCircle(cx + r * 0.26f, cy - r * 0.14f, r * 0.12f, fill)
                canvas.drawOval(cx - r * 0.16f, cy + r * 0.14f, cx + r * 0.16f, cy + r * 0.48f, stroke)
            }
            else -> { // sleepy
                canvas.drawLine(cx - r * 0.40f, cy - r * 0.10f, cx - r * 0.12f, cy - r * 0.10f, stroke)
                canvas.drawLine(cx + r * 0.12f, cy - r * 0.10f, cx + r * 0.40f, cy - r * 0.10f, stroke)
                canvas.drawCircle(cx, cy + r * 0.28f, r * 0.14f, stroke)
            }
        }
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        fill.color = color
        val p = Path()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r * 0.85f else r * 0.38f
            val a = -PI / 2 + i * PI / 5
            val x = cx + (rad * cos(a)).toFloat(); val y = cy + (rad * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close(); canvas.drawPath(p, fill)
    }

    private fun drawHeart(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        fill.color = color
        canvas.drawPath(Path().apply {
            moveTo(cx, cy + r * 0.76f)
            cubicTo(cx - r * 1.15f, cy + r * 0.08f, cx - r * 0.80f, cy - r * 0.86f, cx, cy - r * 0.22f)
            cubicTo(cx + r * 0.80f, cy - r * 0.86f, cx + r * 1.15f, cy + r * 0.08f, cx, cy + r * 0.76f)
            close()
        }, fill)
    }

    // ===== GREETING & SOCIAL STORYBOOK ILLUSTRATIONS (v4.1 Crystal-Clear Semantics) =====
    private fun drawHelloWave(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        // 1. Sunny park backdrop + warm wooden WELCOME archway
        fill.color = Color.parseColor("#DBEAFE"); canvas.drawCircle(cx, cy, r * 0.94f, fill)
        fill.color = Color.parseColor("#86EFAC")
        canvas.drawArc(cx - r * 0.94f, cy + r * 0.16f, cx + r * 0.94f, cy + r * 1.12f, 180f, 180f, true, fill)
        // Little sun top-left
        fill.color = Color.parseColor("#FACC15"); canvas.drawCircle(cx - r * 0.62f, cy - r * 0.56f, r * 0.16f, fill)
        // Wooden Welcome Archway behind child
        stroke.color = Color.parseColor("#B45309"); stroke.strokeWidth = r * 0.12f
        canvas.drawLine(cx - r * 0.58f, cy + r * 0.52f, cx - r * 0.58f, cy - r * 0.44f, stroke)
        canvas.drawLine(cx + r * 0.46f, cy + r * 0.52f, cx + r * 0.46f, cy - r * 0.44f, stroke)
        canvas.drawArc(cx - r * 0.62f, cy - r * 0.78f, cx + r * 0.50f, cy - r * 0.14f, 180f, 180f, false, stroke)
        // Raised waving arm
        stroke.color = Color.parseColor("#3B82F6"); stroke.strokeWidth = r * 0.20f
        canvas.drawLine(cx + r * 0.22f, cy + r * 0.42f, cx + r * 0.58f, cy + r * 0.04f, stroke)
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx + r * 0.62f, cy - r * 0.04f, r * 0.15f, fill)
        // Smiling child at doorway
        fill.color = Color.parseColor("#3B82F6")
        canvas.drawArc(cx - r * 0.46f, cy + r * 0.28f, cx + r * 0.34f, cy + r * 0.96f, 180f, 180f, true, fill)
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx - r * 0.06f, cy + r * 0.02f, r * 0.42f, fill)
        fill.color = Color.parseColor("#78350F")
        canvas.drawArc(cx - r * 0.48f, cy - r * 0.44f, cx + r * 0.36f, cy + r * 0.22f, 185f, 170f, true, fill)
        cuteEyesAndSmile(canvas, cx - r * 0.06f, cy + r * 0.05f, r * 0.56f)
        // Crisp white speech bubble "Hi!" on top-right
        fill.color = Color.WHITE
        canvas.drawOval(cx + r * 0.26f, cy - r * 0.72f, cx + r * 0.90f, cy - r * 0.26f, fill)
        stroke.color = Color.parseColor("#3B82F6"); stroke.strokeWidth = r * 0.045f
        canvas.drawOval(cx + r * 0.26f, cy - r * 0.72f, cx + r * 0.90f, cy - r * 0.26f, stroke)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4ED8"); textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textSize = r * 0.24f
        }
        canvas.drawText("Hello!", cx + r * 0.58f, cy - r * 0.41f, tp)
    }

    private fun drawHiFriends(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        // Two cheerful friends giving a joyful HIGH-FIVE with golden spark stars!
        fill.color = Color.parseColor("#FEF3C7"); canvas.drawCircle(cx, cy, r * 0.94f, fill)
        // High-five raised arms meeting in center top!
        stroke.color = Color.parseColor("#3B82F6"); stroke.strokeWidth = r * 0.16f
        canvas.drawLine(cx - r * 0.24f, cy + r * 0.28f, cx - r * 0.04f, cy - r * 0.36f, stroke)
        stroke.color = Color.parseColor("#EC4899"); stroke.strokeWidth = r * 0.16f
        canvas.drawLine(cx + r * 0.24f, cy + r * 0.28f, cx + r * 0.04f, cy - r * 0.36f, stroke)
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx, cy - r * 0.42f, r * 0.14f, fill)
        // Golden high-five spark burst above hands
        drawStar(canvas, cx, cy - r * 0.70f, r * 0.20f, Color.parseColor("#F59E0B"))
        stroke.color = Color.parseColor("#F59E0B"); stroke.strokeWidth = r * 0.06f
        canvas.drawLine(cx - r * 0.32f, cy - r * 0.58f, cx - r * 0.18f, cy - r * 0.48f, stroke)
        canvas.drawLine(cx + r * 0.32f, cy - r * 0.58f, cx + r * 0.18f, cy - r * 0.48f, stroke)
        // Left kid (boy in blue)
        fill.color = Color.parseColor("#3B82F6"); canvas.drawArc(cx - r * 0.80f, cy + r * 0.24f, cx - r * 0.08f, cy + r * 0.92f, 180f, 180f, true, fill)
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx - r * 0.44f, cy + r * 0.04f, r * 0.32f, fill)
        fill.color = Color.parseColor("#78350F"); canvas.drawArc(cx - r * 0.78f, cy - r * 0.30f, cx - r * 0.10f, cy + r * 0.14f, 180f, 180f, true, fill)
        cuteEyesAndSmile(canvas, cx - r * 0.44f, cy + r * 0.06f, r * 0.42f)
        // Right kid (girl in pink with pigtails)
        fill.color = Color.parseColor("#92400E")
        canvas.drawCircle(cx + r * 0.74f, cy - r * 0.02f, r * 0.14f, fill)
        fill.color = Color.parseColor("#EC4899"); canvas.drawArc(cx + r * 0.08f, cy + r * 0.24f, cx + r * 0.80f, cy + r * 0.92f, 180f, 180f, true, fill)
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx + r * 0.44f, cy + r * 0.04f, r * 0.32f, fill)
        fill.color = Color.parseColor("#92400E"); canvas.drawArc(cx + r * 0.10f, cy - r * 0.30f, cx + r * 0.78f, cy + r * 0.14f, 180f, 180f, true, fill)
        cuteEyesAndSmile(canvas, cx + r * 0.44f, cy + r * 0.06f, r * 0.42f)
    }

    private fun drawGoodbyeSunset(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        // Child with backpack walking toward yellow school bus & waving goodbye!
        fill.color = Color.parseColor("#E0F2FE"); canvas.drawCircle(cx, cy, r * 0.94f, fill)
        fill.color = Color.parseColor("#86EFAC")
        canvas.drawArc(cx - r * 0.94f, cy + r * 0.14f, cx + r * 0.94f, cy + r * 1.12f, 180f, 180f, true, fill)
        // Winding cream path
        fill.color = Color.parseColor("#FEF3C7")
        canvas.drawPath(Path().apply {
            moveTo(cx - r * 0.42f, cy + r * 0.86f); quadTo(cx, cy + r * 0.44f, cx + r * 0.48f, cy + r * 0.26f)
            lineTo(cx + r * 0.68f, cy + r * 0.36f); quadTo(cx + r * 0.18f, cy + r * 0.56f, cx + r * 0.06f, cy + r * 0.88f); close()
        }, fill)
        // Yellow school bus on right!
        fill.color = Color.parseColor("#FACC15")
        canvas.drawRoundRect(cx + r * 0.16f, cy - r * 0.22f, cx + r * 0.82f, cy + r * 0.28f, r * 0.12f, r * 0.12f, fill)
        fill.color = Color.parseColor("#BAE6FD")
        canvas.drawRoundRect(cx + r * 0.24f, cy - r * 0.14f, cx + r * 0.74f, cy + r * 0.06f, 6f, 6f, fill)
        fill.color = Color.parseColor("#1E293B")
        canvas.drawCircle(cx + r * 0.32f, cy + r * 0.28f, r * 0.10f, fill)
        canvas.drawCircle(cx + r * 0.66f, cy + r * 0.28f, r * 0.10f, fill)
        // Little kid with blue backpack on left, turning back to wave!
        fill.color = Color.parseColor("#2563EB")
        canvas.drawRoundRect(cx - r * 0.66f, cy + r * 0.18f, cx - r * 0.32f, cy + r * 0.62f, r * 0.12f, r * 0.12f, fill)
        fill.color = Color.parseColor("#F97316")
        canvas.drawRoundRect(cx - r * 0.44f, cy + r * 0.22f, cx - r * 0.10f, cy + r * 0.64f, r * 0.12f, r * 0.12f, fill)
        // Waving arm raised
        stroke.color = Color.parseColor("#F97316"); stroke.strokeWidth = r * 0.14f
        canvas.drawLine(cx - r * 0.14f, cy + r * 0.32f, cx + r * 0.12f, cy + r * 0.02f, stroke)
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx + r * 0.14f, cy - r * 0.04f, r * 0.10f, fill)
        // Kid head
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx - r * 0.28f, cy - r * 0.04f, r * 0.32f, fill)
        fill.color = Color.parseColor("#78350F"); canvas.drawArc(cx - r * 0.62f, cy - r * 0.38f, cx + r * 0.06f, cy + r * 0.08f, 180f, 180f, true, fill)
        cuteEyesAndSmile(canvas, cx - r * 0.28f, cy - r * 0.02f, r * 0.42f)
    }

    private fun drawThankYouHeart(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        // Two smiling kids exchanging a wrapped GIFT BOX with bow + floating pink heart!
        fill.color = Color.parseColor("#FCE7F3"); canvas.drawCircle(cx, cy, r * 0.94f, fill)
        // Floating pink heart on top center
        drawHeart(canvas, cx, cy - r * 0.56f, r * 0.26f, Color.parseColor("#F43F5E"))
        // Left friend (girl smiling gratefully)
        fill.color = Color.parseColor("#EC4899"); canvas.drawArc(cx - r * 0.84f, cy + r * 0.20f, cx - r * 0.12f, cy + r * 0.92f, 180f, 180f, true, fill)
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx - r * 0.48f, cy - r * 0.02f, r * 0.31f, fill)
        fill.color = Color.parseColor("#92400E"); canvas.drawArc(cx - r * 0.80f, cy - r * 0.36f, cx - r * 0.16f, cy + r * 0.08f, 180f, 180f, true, fill)
        cuteEyesAndSmile(canvas, cx - r * 0.48f, cy, r * 0.40f)
        // Right friend (boy giving gift)
        fill.color = Color.parseColor("#F97316"); canvas.drawArc(cx + r * 0.12f, cy + r * 0.20f, cx + r * 0.84f, cy + r * 0.92f, 180f, 180f, true, fill)
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx + r * 0.48f, cy - r * 0.02f, r * 0.31f, fill)
        fill.color = Color.parseColor("#78350F"); canvas.drawArc(cx + r * 0.16f, cy - r * 0.36f, cx + r * 0.80f, cy + r * 0.08f, 180f, 180f, true, fill)
        cuteEyesAndSmile(canvas, cx + r * 0.48f, cy, r * 0.40f)
        // Wrapped Gift Box held right between them!
        fill.color = Color.parseColor("#38BDF8")
        canvas.drawRoundRect(cx - r * 0.28f, cy + r * 0.18f, cx + r * 0.28f, cy + r * 0.72f, r * 0.10f, r * 0.10f, fill)
        fill.color = Color.parseColor("#F43F5E")
        canvas.drawRect(cx - r * 0.06f, cy + r * 0.18f, cx + r * 0.06f, cy + r * 0.72f, fill)
        canvas.drawRect(cx - r * 0.28f, cy + r * 0.39f, cx + r * 0.28f, cy + r * 0.51f, fill)
        // Gift bow loops
        canvas.drawCircle(cx - r * 0.10f, cy + r * 0.14f, r * 0.10f, fill)
        canvas.drawCircle(cx + r * 0.10f, cy + r * 0.14f, r * 0.10f, fill)
    }

    private fun drawSorryBlush(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        // Apologetic child bowing with palms pressed together next to a SPILLED JUICE CUP!
        fill.color = Color.parseColor("#FEF9C3"); canvas.drawCircle(cx, cy, r * 0.94f, fill)
        // Spilled orange juice puddle + tipped cup on bottom-right!
        fill.color = Color.parseColor("#FB923C")
        canvas.drawOval(cx + r * 0.04f, cy + r * 0.58f, cx + r * 0.76f, cy + r * 0.82f, fill)
        fill.color = Color.parseColor("#BAE6FD")
        canvas.save(); canvas.rotate(62f, cx + r * 0.42f, cy + r * 0.50f)
        canvas.drawRoundRect(cx + r * 0.28f, cy + r * 0.30f, cx + r * 0.56f, cy + r * 0.66f, 8f, 8f, fill)
        stroke.color = Color.parseColor("#0284C7"); stroke.strokeWidth = r * 0.045f
        canvas.drawRoundRect(cx + r * 0.28f, cy + r * 0.30f, cx + r * 0.56f, cy + r * 0.66f, 8f, 8f, stroke)
        canvas.restore()
        // Apologetic child on left bowing slightly with palms together
        fill.color = Color.parseColor("#FDE047")
        canvas.drawRoundRect(cx - r * 0.56f, cy + r * 0.16f, cx + r * 0.04f, cy + r * 0.68f, r * 0.18f, r * 0.18f, fill)
        // Palms pressed together in front of chest (clear apology gesture!)
        fill.color = Color.parseColor("#FFD7B5")
        canvas.drawOval(cx - r * 0.36f, cy + r * 0.20f, cx - r * 0.14f, cy + r * 0.50f, fill)
        stroke.color = Color.parseColor("#D97706"); stroke.strokeWidth = r * 0.04f
        canvas.drawLine(cx - r * 0.25f, cy + r * 0.22f, cx - r * 0.25f, cy + r * 0.48f, stroke)
        // Head bowed slightly down
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx - r * 0.24f, cy - r * 0.14f, r * 0.38f, fill)
        fill.color = Color.parseColor("#78350F"); canvas.drawArc(cx - r * 0.64f, cy - r * 0.56f, cx + r * 0.16f, cy + r * 0.02f, 180f, 180f, true, fill)
        // Worried apologetic brows + closed sad eyes + tiny sad mouth + blue sweat drop
        val ink = Color.parseColor("#1E293B")
        stroke.color = ink; stroke.strokeWidth = r * 0.055f
        canvas.drawArc(cx - r * 0.42f, cy - r * 0.18f, cx - r * 0.26f, cy - r * 0.04f, 0f, 180f, false, stroke)
        canvas.drawArc(cx - r * 0.20f, cy - r * 0.18f, cx - r * 0.04f, cy - r * 0.04f, 0f, 180f, false, stroke)
        canvas.drawArc(cx - r * 0.34f, cy + r * 0.02f, cx - r * 0.12f, cy + r * 0.16f, 200f, 140f, false, stroke)
        fill.color = Color.parseColor("#38BDF8")
        canvas.drawOval(cx - r * 0.72f, cy - r * 0.22f, cx - r * 0.58f, cy - r * 0.02f, fill)
    }

    private fun drawCharacter(canvas: Canvas, cx: Float, cy: Float, r: Float, hairHex: String, shirtHex: String, trait: String) {
        fill.color = Color.parseColor("#EFF6FF"); canvas.drawCircle(cx, cy, r * 0.90f, fill)
        // Shoulders
        fill.color = Color.parseColor(shirtHex)
        canvas.drawArc(cx - r * 0.62f, cy + r * 0.24f, cx + r * 0.62f, cy + r * 1.02f, 180f, 180f, true, fill)
        // Extra hair behind for mom/sister
        if (trait == "bun") {
            fill.color = Color.parseColor(hairHex); canvas.drawCircle(cx, cy - r * 0.68f, r * 0.24f, fill)
        } else if (trait == "pigtails") {
            fill.color = Color.parseColor(hairHex)
            canvas.drawCircle(cx - r * 0.60f, cy - r * 0.06f, r * 0.22f, fill)
            canvas.drawCircle(cx + r * 0.60f, cy - r * 0.06f, r * 0.22f, fill)
        }
        // Head
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx, cy - r * 0.06f, r * 0.50f, fill)
        // Hair fringe
        fill.color = Color.parseColor(hairHex)
        canvas.drawArc(cx - r * 0.52f, cy - r * 0.60f, cx + r * 0.52f, cy + r * 0.16f, 185f, 170f, true, fill)
        cuteEyesAndSmile(canvas, cx, cy - r * 0.02f, r * 0.68f)

        when (trait) {
            "glasses" -> {
                stroke.color = Color.parseColor("#1E293B"); stroke.strokeWidth = r * 0.06f
                canvas.drawCircle(cx - r * 0.20f, cy - r * 0.08f, r * 0.16f, stroke)
                canvas.drawCircle(cx + r * 0.20f, cy - r * 0.08f, r * 0.16f, stroke)
                canvas.drawLine(cx - r * 0.04f, cy - r * 0.08f, cx + r * 0.04f, cy - r * 0.08f, stroke)
            }
            "cap" -> {
                fill.color = Color.parseColor("#2563EB")
                canvas.drawArc(cx - r * 0.54f, cy - r * 0.64f, cx + r * 0.54f, cy - r * 0.10f, 180f, 180f, true, fill)
                canvas.drawRoundRect(cx - r * 0.66f, cy - r * 0.42f, cx + r * 0.66f, cy - r * 0.26f, 8f, 8f, fill)
            }
            "chef" -> {
                fill.color = Color.WHITE
                canvas.drawCircle(cx - r * 0.24f, cy - r * 0.68f, r * 0.24f, fill)
                canvas.drawCircle(cx, cy - r * 0.76f, r * 0.26f, fill)
                canvas.drawCircle(cx + r * 0.24f, cy - r * 0.68f, r * 0.24f, fill)
                canvas.drawRect(cx - r * 0.40f, cy - r * 0.64f, cx + r * 0.40f, cy - r * 0.42f, fill)
            }
            "nurse", "doctor" -> {
                fill.color = Color.WHITE; canvas.drawRoundRect(cx - r * 0.36f, cy - r * 0.74f, cx + r * 0.36f, cy - r * 0.42f, 8f, 8f, fill)
                fill.color = Color.parseColor("#EF4444")
                canvas.drawRect(cx - r * 0.06f, cy - r * 0.68f, cx + r * 0.06f, cy - r * 0.48f, fill)
                canvas.drawRect(cx - r * 0.16f, cy - r * 0.62f, cx + r * 0.16f, cy - r * 0.54f, fill)
            }
            "crown" -> drawCrown(canvas, cx, cy - r * 0.64f, r * 0.42f)
            "witch" -> {
                fill.color = Color.parseColor("#6D28D9")
                canvas.drawPath(Path().apply { moveTo(cx - r * 0.58f, cy - r * 0.42f); lineTo(cx + r * 0.58f, cy - r * 0.42f); lineTo(cx, cy - r * 0.96f); close() }, fill)
            }
            "pirate" -> {
                fill.color = Color.parseColor("#1E293B"); canvas.drawCircle(cx - r * 0.20f, cy - r * 0.08f, r * 0.15f, fill)
                stroke.color = Color.parseColor("#1E293B"); stroke.strokeWidth = r * 0.06f
                canvas.drawLine(cx - r * 0.48f, cy - r * 0.24f, cx + r * 0.46f, cy + r * 0.04f, stroke)
            }
            "mask" -> {
                fill.color = Color.parseColor("#EF4444")
                canvas.drawRoundRect(cx - r * 0.46f, cy - r * 0.22f, cx + r * 0.46f, cy + r * 0.04f, r * 0.12f, r * 0.12f, fill)
                fill.color = Color.WHITE
                canvas.drawCircle(cx - r * 0.20f, cy - r * 0.09f, r * 0.09f, fill)
                canvas.drawCircle(cx + r * 0.20f, cy - r * 0.09f, r * 0.09f, fill)
            }
            "fire", "pilot" -> {
                fill.color = Color.parseColor(shirtHex)
                canvas.drawArc(cx - r * 0.56f, cy - r * 0.72f, cx + r * 0.56f, cy - r * 0.16f, 180f, 180f, true, fill)
                fill.color = Color.parseColor("#FACC15"); canvas.drawCircle(cx, cy - r * 0.56f, r * 0.12f, fill)
            }
            "singer" -> {
                fill.color = Color.parseColor("#1E293B"); canvas.drawCircle(cx + r * 0.52f, cy + r * 0.26f, r * 0.16f, fill)
                stroke.color = Color.parseColor("#475569"); stroke.strokeWidth = r * 0.08f
                canvas.drawLine(cx + r * 0.52f, cy + r * 0.36f, cx + r * 0.38f, cy + r * 0.76f, stroke)
            }
        }
    }

    private fun drawBaby(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FEF3C7"); canvas.drawCircle(cx, cy, r * 0.90f, fill)
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx, cy + r * 0.04f, r * 0.62f, fill)
        // Little curly hair swirl on top
        stroke.color = Color.parseColor("#92400E"); stroke.strokeWidth = r * 0.09f
        canvas.drawArc(cx - r * 0.18f, cy - r * 0.74f, cx + r * 0.18f, cy - r * 0.38f, 180f, 240f, false, stroke)
        cuteEyesAndSmile(canvas, cx, cy + r * 0.04f, r * 0.80f)
        // Cute blue pacifier
        fill.color = Color.parseColor("#38BDF8"); canvas.drawCircle(cx, cy + r * 0.32f, r * 0.16f, fill)
    }

    private fun drawAstronaut(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#1E1B4B"); canvas.drawCircle(cx, cy, r * 0.92f, fill)
        fill.color = Color.WHITE; canvas.drawCircle(cx, cy, r * 0.66f, fill)
        fill.color = Color.parseColor("#0EA5E9"); canvas.drawRoundRect(cx - r * 0.46f, cy - r * 0.36f, cx + r * 0.46f, cy + r * 0.30f, r * 0.28f, r * 0.28f, fill)
        fill.color = Color.argb(140, 255, 255, 255); canvas.drawOval(cx - r * 0.34f, cy - r * 0.28f, cx - r * 0.02f, cy - r * 0.06f, fill)
    }

    private fun drawClown(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#F97316")
        canvas.drawCircle(cx - r * 0.60f, cy - r * 0.16f, r * 0.28f, fill)
        canvas.drawCircle(cx + r * 0.60f, cy - r * 0.16f, r * 0.28f, fill)
        fill.color = Color.WHITE; canvas.drawCircle(cx, cy + r * 0.04f, r * 0.60f, fill)
        cuteEyesAndSmile(canvas, cx, cy + r * 0.02f, r * 0.78f)
        fill.color = Color.parseColor("#EF4444"); canvas.drawCircle(cx, cy + r * 0.06f, r * 0.16f, fill)
    }

    // ===== EXTRA v4.1 KIDS STORYBOOK ART =====
    private fun drawHug(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FCE7F3"); canvas.drawCircle(cx, cy, r * 0.92f, fill)
        drawHeart(canvas, cx, cy - r * 0.58f, r * 0.26f, Color.parseColor("#EC4899"))
        fill.color = Color.parseColor("#3B82F6"); canvas.drawArc(cx - r * 0.68f, cy + r * 0.16f, cx + r * 0.16f, cy + r * 0.92f, 180f, 180f, true, fill)
        fill.color = Color.parseColor("#F472B6"); canvas.drawArc(cx - r * 0.16f, cy + r * 0.16f, cx + r * 0.68f, cy + r * 0.92f, 180f, 180f, true, fill)
        fill.color = Color.parseColor("#FFD7B5")
        canvas.drawCircle(cx - r * 0.26f, cy - r * 0.04f, r * 0.32f, fill)
        canvas.drawCircle(cx + r * 0.26f, cy - r * 0.04f, r * 0.32f, fill)
        cuteEyesAndSmile(canvas, cx - r * 0.26f, cy - r * 0.02f, r * 0.38f)
        cuteEyesAndSmile(canvas, cx + r * 0.26f, cy - r * 0.02f, r * 0.38f)
    }

    private fun drawShare(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#ECFDF5"); canvas.drawCircle(cx, cy, r * 0.92f, fill)
        fill.color = Color.parseColor("#3B82F6"); canvas.drawArc(cx - r * 0.82f, cy + r * 0.24f, cx - r * 0.18f, cy + r * 0.90f, 180f, 180f, true, fill)
        fill.color = Color.parseColor("#10B981"); canvas.drawArc(cx + r * 0.18f, cy + r * 0.24f, cx + r * 0.82f, cy + r * 0.90f, 180f, 180f, true, fill)
        fill.color = Color.parseColor("#FFD7B5")
        canvas.drawCircle(cx - r * 0.50f, cy - r * 0.02f, r * 0.28f, fill)
        canvas.drawCircle(cx + r * 0.50f, cy - r * 0.02f, r * 0.28f, fill)
        cuteEyesAndSmile(canvas, cx - r * 0.50f, cy, r * 0.34f)
        cuteEyesAndSmile(canvas, cx + r * 0.50f, cy, r * 0.34f)
        drawApple(canvas, cx, cy + r * 0.36f, r * 0.34f)
    }

    private fun drawTeamTogether(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EFF6FF"); canvas.drawCircle(cx, cy, r * 0.92f, fill)
        val cols = listOf("#3B82F6", "#10B981", "#F59E0B")
        val xs = listOf(cx - r * 0.48f, cx, cx + r * 0.48f)
        for (i in 0..2) {
            fill.color = Color.parseColor(cols[i])
            canvas.drawArc(xs[i] - r * 0.28f, cy + r * 0.18f, xs[i] + r * 0.28f, cy + r * 0.84f, 180f, 180f, true, fill)
            fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(xs[i], cy - r * 0.04f, r * 0.24f, fill)
            cuteEyesAndSmile(canvas, xs[i], cy - r * 0.02f, r * 0.30f)
        }
    }

    private fun drawTeddyBear(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#B45309")
        canvas.drawCircle(cx - r * 0.48f, cy - r * 0.50f, r * 0.24f, fill)
        canvas.drawCircle(cx + r * 0.48f, cy - r * 0.50f, r * 0.24f, fill)
        canvas.drawCircle(cx, cy + r * 0.06f, r * 0.68f, fill)
        fill.color = Color.parseColor("#FDE68A")
        canvas.drawCircle(cx - r * 0.48f, cy - r * 0.50f, r * 0.12f, fill)
        canvas.drawCircle(cx + r * 0.48f, cy - r * 0.50f, r * 0.12f, fill)
        canvas.drawOval(cx - r * 0.34f, cy + r * 0.02f, cx + r * 0.34f, cy + r * 0.50f, fill)
        cuteEyesAndSmile(canvas, cx, cy, r * 0.80f)
        fill.color = Color.parseColor("#451A03"); canvas.drawOval(cx - r * 0.14f, cy + r * 0.04f, cx + r * 0.14f, cy + r * 0.22f, fill)
    }

    private fun drawJuiceBox(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        stroke.color = Color.parseColor("#EF4444"); stroke.strokeWidth = r * 0.09f
        canvas.drawLine(cx + r * 0.14f, cy - r * 0.46f, cx + r * 0.14f, cy - r * 0.78f, stroke)
        canvas.drawLine(cx + r * 0.14f, cy - r * 0.78f, cx + r * 0.44f, cy - r * 0.86f, stroke)
        fill.color = Color.parseColor("#FB923C")
        canvas.drawRoundRect(cx - r * 0.46f, cy - r * 0.46f, cx + r * 0.46f, cy + r * 0.76f, r * 0.16f, r * 0.16f, fill)
        fill.color = Color.parseColor("#FEF08A")
        canvas.drawCircle(cx, cy + r * 0.14f, r * 0.28f, fill)
    }

    private fun drawCrab(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EF4444")
        canvas.drawCircle(cx - r * 0.68f, cy - r * 0.38f, r * 0.24f, fill)
        canvas.drawCircle(cx + r * 0.68f, cy - r * 0.38f, r * 0.24f, fill)
        canvas.drawOval(cx - r * 0.68f, cy - r * 0.18f, cx + r * 0.68f, cy + r * 0.64f, fill)
        cuteEyesAndSmile(canvas, cx, cy + r * 0.22f, r * 0.68f)
    }

    private fun drawShark(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#3B82F6")
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.10f, cy - r * 0.34f); lineTo(cx + r * 0.14f, cy - r * 0.82f); lineTo(cx + r * 0.28f, cy - r * 0.26f); close() }, fill)
        canvas.drawOval(cx - r * 0.82f, cy - r * 0.36f, cx + r * 0.72f, cy + r * 0.56f, fill)
        fill.color = Color.WHITE; canvas.drawArc(cx - r * 0.68f, cy + r * 0.04f, cx + r * 0.58f, cy + r * 0.56f, 0f, 180f, true, fill)
        cuteEyesAndSmile(canvas, cx - r * 0.14f, cy + r * 0.02f, r * 0.62f)
    }

    private fun drawLadybug(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#1E293B"); canvas.drawCircle(cx, cy - r * 0.44f, r * 0.30f, fill)
        fill.color = Color.parseColor("#EF4444"); canvas.drawCircle(cx, cy + r * 0.10f, r * 0.62f, fill)
        stroke.color = Color.parseColor("#1E293B"); stroke.strokeWidth = r * 0.07f
        canvas.drawLine(cx, cy - r * 0.50f, cx, cy + r * 0.72f, stroke)
        fill.color = Color.parseColor("#1E293B")
        canvas.drawCircle(cx - r * 0.28f, cy - r * 0.04f, r * 0.11f, fill); canvas.drawCircle(cx + r * 0.28f, cy - r * 0.04f, r * 0.11f, fill)
        canvas.drawCircle(cx - r * 0.24f, cy + r * 0.34f, r * 0.10f, fill); canvas.drawCircle(cx + r * 0.24f, cy + r * 0.34f, r * 0.10f, fill)
    }

    private fun drawAnt(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#92400E")
        canvas.drawCircle(cx - r * 0.46f, cy + r * 0.16f, r * 0.28f, fill)
        canvas.drawCircle(cx, cy + r * 0.12f, r * 0.24f, fill)
        canvas.drawCircle(cx + r * 0.44f, cy, r * 0.30f, fill)
        cuteEyesAndSmile(canvas, cx + r * 0.44f, cy, r * 0.34f)
    }

    private fun drawHorse(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#92400E")
        canvas.drawOval(cx - r * 0.56f, cy - r * 0.58f, cx + r * 0.56f, cy + r * 0.74f, fill)
        fill.color = Color.parseColor("#FDE68A"); canvas.drawOval(cx - r * 0.38f, cy + r * 0.14f, cx + r * 0.38f, cy + r * 0.70f, fill)
        cuteEyesAndSmile(canvas, cx, cy - r * 0.04f, r * 0.72f)
    }

    private fun drawHen(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#EF4444"); canvas.drawCircle(cx, cy - r * 0.62f, r * 0.18f, fill)
        fill.color = Color.parseColor("#FEF3C7"); canvas.drawCircle(cx, cy + r * 0.08f, r * 0.62f, fill)
        cuteEyesAndSmile(canvas, cx, cy + r * 0.02f, r * 0.74f)
        fill.color = Color.parseColor("#F97316")
        canvas.drawPath(Path().apply { moveTo(cx - r * 0.16f, cy + r * 0.08f); lineTo(cx + r * 0.16f, cy + r * 0.08f); lineTo(cx, cy + r * 0.32f); close() }, fill)
    }

    private fun drawCandle(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#F59E0B"); canvas.drawOval(cx - r * 0.18f, cy - r * 0.86f, cx + r * 0.18f, cy - r * 0.36f, fill)
        fill.color = Color.parseColor("#FEF08A"); canvas.drawOval(cx - r * 0.09f, cy - r * 0.72f, cx + r * 0.09f, cy - r * 0.42f, fill)
        fill.color = Color.parseColor("#F472B6"); canvas.drawRoundRect(cx - r * 0.26f, cy - r * 0.34f, cx + r * 0.26f, cy + r * 0.78f, r * 0.10f, r * 0.10f, fill)
    }

    private fun drawEar(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawOval(cx - r * 0.44f, cy - r * 0.66f, cx + r * 0.44f, cy + r * 0.66f, fill)
        stroke.color = Color.parseColor("#D97706"); stroke.strokeWidth = r * 0.08f
        canvas.drawArc(cx - r * 0.26f, cy - r * 0.42f, cx + r * 0.24f, cy + r * 0.40f, -90f, 210f, false, stroke)
    }

    private fun drawNose(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#FFD7B5"); canvas.drawCircle(cx, cy + r * 0.10f, r * 0.44f, fill)
        stroke.color = Color.parseColor("#D97706"); stroke.strokeWidth = r * 0.08f
        canvas.drawPath(Path().apply { moveTo(cx, cy - r * 0.56f); lineTo(cx + r * 0.26f, cy + r * 0.24f); quadTo(cx, cy + r * 0.44f, cx - r * 0.24f, cy + r * 0.24f) }, stroke)
    }

    private fun drawMouth(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = Color.parseColor("#F43F5E"); canvas.drawArc(cx - r * 0.68f, cy - r * 0.32f, cx + r * 0.68f, cy + r * 0.68f, 0f, 180f, true, fill)
        fill.color = Color.WHITE; canvas.drawRect(cx - r * 0.46f, cy + r * 0.16f, cx + r * 0.46f, cy + r * 0.32f, fill)
        fill.color = Color.parseColor("#FB7185"); canvas.drawOval(cx - r * 0.30f, cy + r * 0.42f, cx + r * 0.30f, cy + r * 0.64f, fill)
    }
}
