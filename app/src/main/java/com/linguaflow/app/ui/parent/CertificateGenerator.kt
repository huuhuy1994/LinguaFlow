package com.linguaflow.app.ui.parent

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.view.View
import android.widget.Toast
import androidx.core.content.FileProvider
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.core.profile.displayName
import com.linguaflow.app.ui.visual.ArtBitmapCache
import com.linguaflow.app.ui.visual.RobotMascotView
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * LinguaFlow Kids v8.3 — Weekly Superstar Certificate Renderer using real 2.5D `bg_certificate_frame.webp`!
 * Supports both live in-app preview (`renderCertificateBitmap`) and PNG export/sharing (`generateAndShare`).
 */
object CertificateGenerator {

    fun renderCertificateBitmap(context: Context): Bitmap {
        val p = ProfileManager.getActiveProfile()
        val streak = ProfileManager.getStreak(p)
        // Đếm từ thật: từ trong các bài đã qua và thẻ ôn đã trả lời đúng ít nhất một lần
        val learnedWords = (p.completedLessons.flatMap { id ->
            (com.linguaflow.app.core.data.CurriculumRepository.getLesson(id) ?: com.linguaflow.app.core.data.LessonsDatabase.getLessonById(context, id))?.vocab.orEmpty().map { it.en.lowercase() }
        } + p.srsDeck.filterValues { it.repetitions > 0 }.keys.map { it.lowercase() }).toSet().size
        val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())

        val W = 1080
        val H = 1440
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        // 1. Draw the ornate 2.5D Golden Scrollwork Certificate Frame Artwork!
        val frameBmp = ArtBitmapCache.getScenicBitmap(context, "bg_certificate_frame")
        if (frameBmp != null) {
            canvas.drawBitmap(frameBmp, null, RectF(0f, 0f, W.toFloat(), H.toFloat()), paint)
        } else {
            paint.color = Color.parseColor("#FFFBEB")
            canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), paint)
            stroke.color = Color.parseColor("#F59E0B"); stroke.strokeWidth = 14f
            canvas.drawRoundRect(RectF(48f, 48f, W - 48f, H - 48f), 42f, 42f, stroke)
        }

        // 2. Festive Golden Storybook Ribbon Banner + Title ("BẰNG KHEN · BÉ SIÊU SAO")
        val ribPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        ribPaint.shader = LinearGradient(200f, 195f, 880f, 375f, Color.parseColor("#FEF08A"), Color.parseColor("#F59E0B"), Shader.TileMode.CLAMP)
        val ribPath = Path().apply {
            moveTo(190f, 220f)
            quadTo(W / 2f, 185f, W - 190f, 220f)
            lineTo(W - 210f, 368f)
            quadTo(W / 2f, 336f, 210f, 368f)
            close()
        }
        canvas.drawPath(ribPath, ribPaint)
        stroke.color = Color.parseColor("#B45309"); stroke.strokeWidth = 5f
        canvas.drawPath(ribPath, stroke)

        txt.color = Color.parseColor("#78350F")
        txt.textSize = 48f
        canvas.drawText("★ BẰNG KHEN ★", W / 2f, 272f, txt)
        txt.color = Color.parseColor("#92400E")
        txt.textSize = 58f
        canvas.drawText("BÉ SIÊU SAO", W / 2f, 338f, txt)

        // 3. Render Expressive Crowned Robot Lingua + Active 2.5D Pet Side-by-Side
        val robotView = RobotMascotView(context).apply {
            setAccessory(if (p.equippedAccessory == "none") "crown" else p.equippedAccessory)
            setRobotColor(p.robotColorId)
            setShowPedestal(false)
            setMood(RobotMascotView.Mood.STAR_EYES)
            measure(
                View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY)
            )
            layout(0, 0, 300, 320)
        }
        canvas.save()
        canvas.translate(215f, 395f)
        robotView.draw(canvas)
        canvas.restore()

        val petKey = when (p.selectedPetId) {
            "moon_rabbit" -> "rabbit"
            "green_dino" -> "dinosaur"
            else -> "cat"
        }
        val petBmp = ArtBitmapCache.getWebpBitmap(context, petKey)
        if (petBmp != null) {
            val petDst = RectF(555f, 420f, 825f, 690f)
            val clip = Path().apply { addRoundRect(petDst, 44f, 44f, Path.Direction.CW) }
            canvas.save(); canvas.clipPath(clip)
            canvas.drawBitmap(petBmp, null, petDst, paint)
            canvas.restore()
            stroke.color = Color.parseColor("#F59E0B"); stroke.strokeWidth = 6f
            canvas.drawRoundRect(petDst, 44f, 44f, stroke)
        }

        // 4. Child Name & Subtitle
        txt.color = Color.parseColor("#78350F")
        txt.textSize = 36f
        canvas.drawText("Chúc mừng bạn nhỏ xuất sắc:", W / 2f, 790f, txt)

        txt.color = Color.parseColor("#1E3A8A")
        txt.textSize = 66f
        canvas.drawText(p.displayName, W / 2f, 875f, txt)

        // 5. 3 Achievement Stat Pills
        val stats = listOf(
            Triple("$learnedWords", "Từ vựng", "#DBEAFE" to "#1D4ED8"),
            Triple("$streak ngày", "Chuỗi học 🔥", "#FFEDD5" to "#C2410C"),
            Triple("${p.starsBank} ⭐", "Sao vàng", "#FEF3C7" to "#B45309")
        )
        stats.forEachIndexed { idx, (bigVal, subLbl, colors) ->
            val bx = 148f + idx * 270f
            val box = RectF(bx, 930f, bx + 244f, 1075f)
            paint.color = Color.parseColor(colors.first)
            canvas.drawRoundRect(box, 26f, 26f, paint)
            txt.color = Color.parseColor(colors.second)
            txt.textSize = 38f
            canvas.drawText(bigVal, box.centerX(), 998f, txt)
            txt.textSize = 26f
            canvas.drawText(subLbl, box.centerX(), 1044f, txt)
        }

        // 6. Footer Date
        txt.color = Color.parseColor("#78350F")
        txt.textSize = 28f
        canvas.drawText("Ngày cấp: $dateStr · LinguaFlow Kids", W / 2f, 1145f, txt)
        return bmp
    }

    fun generateAndShare(context: Context) {
        try {
            val p = ProfileManager.getActiveProfile()
            val bmp = renderCertificateBitmap(context)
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
                putExtra(Intent.EXTRA_TEXT, "Bằng khen Siêu Sao Tiếng Anh của ${p.displayName} trên LinguaFlow Kids! 🌟")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Lưu hoặc Gửi Bằng Khen cho Bé"))
        } catch (e: Exception) {
            Toast.makeText(context, "Không tạo được bằng khen: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }
}
