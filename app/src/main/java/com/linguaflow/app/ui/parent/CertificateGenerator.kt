package com.linguaflow.app.ui.parent

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.widget.Toast
import androidx.core.content.FileProvider
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.visual.ArtBitmapCache
import com.linguaflow.app.ui.visual.RobotMascotView
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * LinguaFlow Kids v8.0 — Weekly Superstar Milestone Certificate Generator:
 * Renders a high-resolution (1080x1440) storybook PNG certificate with Robot Lingua,
 * the child's active 2.5D pet, learned word count, streak, and golden stars, then shares via FileProvider.
 */
object CertificateGenerator {

    fun generateAndShare(context: Context) {
        try {
            val p = ProfileManager.getActiveProfile()
            val streak = ProfileManager.getStreak(p).coerceAtLeast(1)
            val learnedWords = (p.completedLessons.size * 5 + p.srsDeck.size).coerceAtLeast(10)
            val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())

            val W = 1080
            val H = 1440
            val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
            val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

            // 1. Warm Cream-to-Sky Storybook Background
            paint.shader = LinearGradient(
                0f, 0f, 0f, H.toFloat(),
                Color.parseColor("#FFFBEB"),
                Color.parseColor("#E0F2FE"),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), paint)
            paint.shader = null

            // 2. Ornamental Golden Frame
            val cardRect = RectF(56f, 64f, W - 56f, H - 64f)
            paint.color = Color.WHITE
            canvas.drawRoundRect(cardRect, 54f, 54f, paint)

            stroke.color = Color.parseColor("#F59E0B")
            stroke.strokeWidth = 10f
            canvas.drawRoundRect(cardRect, 54f, 54f, stroke)

            val innerRect = RectF(82f, 90f, W - 82f, H - 90f)
            stroke.color = Color.parseColor("#FDE68A")
            stroke.strokeWidth = 5f
            canvas.drawRoundRect(innerRect, 40f, 40f, stroke)

            // 3. Top Ribbon Header
            val ribbonRect = RectF(160f, 130f, W - 160f, 224f)
            paint.color = Color.parseColor("#FEF3C7")
            canvas.drawRoundRect(ribbonRect, 47f, 47f, paint)
            stroke.color = Color.parseColor("#F59E0B")
            stroke.strokeWidth = 4f
            canvas.drawRoundRect(ribbonRect, 47f, 47f, stroke)

            txt.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            txt.color = Color.parseColor("#D97706")
            txt.textSize = 36f
            canvas.drawText("LINGUAFLOW KIDS · THÀNH TÍCH TUẦN", W / 2f, 190f, txt)

            // 4. Main Title
            txt.color = Color.parseColor("#1E3A8A")
            txt.textSize = 68f
            canvas.drawText("BẰNG KHEN", W / 2f, 325f, txt)
            txt.color = Color.parseColor("#F59E0B")
            txt.textSize = 56f
            canvas.drawText("BÉ SIÊU SAO TIẾNG ANH", W / 2f, 398f, txt)

            // 5. Render Live Robot Lingua + 2.5D Pet Side-by-Side
            val robotView = RobotMascotView(context).apply {
                setAccessory(p.equippedAccessory)
                setMood(RobotMascotView.Mood.STAR_EYES)
                measure(
                    android.view.View.MeasureSpec.makeMeasureSpec(300, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(320, android.view.View.MeasureSpec.EXACTLY)
                )
                layout(0, 0, 300, 320)
            }
            canvas.save()
            canvas.translate(210f, 435f)
            robotView.draw(canvas)
            canvas.restore()

            val petKey = when (p.selectedPetId) {
                "moon_rabbit" -> "rabbit"
                "green_dino" -> "dinosaur"
                else -> "cat"
            }
            val petBmp = ArtBitmapCache.getWebpBitmap(context, petKey)
            if (petBmp != null) {
                val petDst = RectF(560f, 455f, 840f, 735f)
                val clip = Path().apply { addRoundRect(petDst, 44f, 44f, Path.Direction.CW) }
                canvas.save(); canvas.clipPath(clip)
                canvas.drawBitmap(petBmp, null, petDst, null)
                canvas.restore()
                stroke.color = Color.parseColor("#93C5FD")
                stroke.strokeWidth = 6f
                canvas.drawRoundRect(petDst, 44f, 44f, stroke)
            }

            // 6. Child Name Banner
            txt.color = Color.parseColor("#475569")
            txt.textSize = 36f
            canvas.drawText("Trao tặng bạn nhỏ xuất sắc:", W / 2f, 825f, txt)

            txt.color = Color.parseColor("#0F172A")
            txt.textSize = 72f
            canvas.drawText(p.name, W / 2f, 915f, txt)

            // 7. 3 Achievement Stat Pills (Words · Streak · Stars)
            val stats = listOf(
                Triple("$learnedWords+", "Từ vựng", "#DBEAFE" to "#1D4ED8"),
                Triple("$streak ngày", "Chuỗi học 🔥", "#FFEDD5" to "#C2410C"),
                Triple("${p.starsBank} ⭐", "Sao vàng", "#FEF3C7" to "#B45309")
            )
            stats.forEachIndexed { idx, (bigVal, subLbl, colors) ->
                val bx = 130f + idx * 285f
                val box = RectF(bx, 975f, bx + 255f, 1135f)
                paint.color = Color.parseColor(colors.first)
                canvas.drawRoundRect(box, 28f, 28f, paint)
                txt.color = Color.parseColor(colors.second)
                txt.textSize = 42f
                canvas.drawText(bigVal, box.centerX(), 1050f, txt)
                txt.textSize = 28f
                canvas.drawText(subLbl, box.centerX(), 1102f, txt)
            }

            // 8. Footer Seal & Date
            txt.color = Color.parseColor("#334155")
            txt.textSize = 32f
            canvas.drawText("“Chăm chỉ mỗi ngày · Tự tin nói tiếng Anh!”", W / 2f, 1215f, txt)
            txt.color = Color.parseColor("#64748B")
            txt.textSize = 28f
            canvas.drawText("Ngày cấp: $dateStr · LinguaFlow Kids", W / 2f, 1280f, txt)

            // Save to cache & share via FileProvider
            val dir = File(context.cacheDir, "certificates").apply { mkdirs() }
            val outFile = File(dir, "BangKhen_LinguaFlowKids.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            bmp.recycle()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "Bằng khen Siêu Sao Tiếng Anh của ${p.name} trên LinguaFlow Kids! 🌟")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Lưu hoặc Gửi Bằng Khen cho Bé"))
        } catch (e: Exception) {
            Toast.makeText(context, "Không tạo được bằng khen: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }
}
