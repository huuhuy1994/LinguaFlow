package com.linguaflow.app.ui.kids

import com.linguaflow.app.ui.common.KidsNotice
import com.linguaflow.app.ui.theme.KidsFonts
import com.linguaflow.app.ui.theme.kidsBold
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * LinguaFlow Kids v9.0 — Daily 3D Treasure Lucky Wheel ("Vòng Quay Kho Báu 3D"):
 * - 8 colorful 3D beveled prize wedges (+5 ⭐, +10 ⭐, +15 ⭐, Sữa tươi, Bánh cá, Vương miện, Cánh 3D, +30 XP)
 * - Smooth physics deceleration spin + golden top pointer peg + confetti & star burst!
 */
class LuckyWheelActivity : KidsActivity() {
    override val dockMain = listOf("Quay thêm", "Quay nào")


    private data class WheelPrize(
        val label: String,
        val colorHex: String,
        val stars: Int,
        val petXp: Int,
        val unlockAccId: String? = null
    )

    private val prizes = listOf(
        WheelPrize("+5 ⭐", "#38BDF8", 5, 10),
        WheelPrize("Sữa tươi", "#34D399", 2, 25),
        WheelPrize("+10 ⭐", "#FBBF24", 10, 15),
        WheelPrize("Cánh 3D", "#F472B6", 3, 20, "wings"),
        WheelPrize("+15 ⭐", "#A78BFA", 15, 20),
        WheelPrize("Bánh cá", "#FB923C", 3, 45),
        WheelPrize("Vương miện", "#F59E0B", 5, 30, "crown"),
        WheelPrize("+30 XP", "#60A5FA", 4, 30)
    )

    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var skyBackdrop: ScenicBackdropView? = null
    private var wheelView: WheelCanvasView? = null
    private var confettiView: ConfettiOverlayView? = null
    private var mascotView: RobotMascotView? = null
    private var spinning = false
    private var currentRotation = 0f
    private var activeSpinAnim: ObjectAnimator? = null

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()
    private val ui by lazy { com.linguaflow.app.ui.common.KidsUi(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)

        setContentView(R.layout.activity_scroll_shell)
        skyBackdrop = findViewById(R.id.shell_scenic_bg)

        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply {
            GlassTouchHelper.attachSpring(this)
        }.setOnClickListener { finish() }

        render()
    }

    override fun onDestroy() {
        super.onDestroy()
        activeSpinAnim?.cancel()
        activeSpinAnim = null
    }

    private fun spinWheel() {
        if (spinning) return
        val p = ProfileManager.getActiveProfile()
        val spunToday = p.lastLuckyWheelDate == ProfileManager.todayKey()
        if (spunToday) {
            if (p.starsBank < 3) {
                GlassSoundSynth.play(GlassSoundSynth.Kind.WRONG)
                KidsNotice.show(this, "Bé quay rồi. Cần 3 ⭐ để quay thêm nhé!")
                return
            }
            p.starsBank -= 3
            ProfileManager.save()
        }
        val wv = wheelView ?: return
        spinning = true
        val targetSlice = (0 until prizes.size).random()
        // Ghi phần thưởng ngay lúc bắt đầu quay: bé thoát ra giữa chừng cũng không mất sao đã trả
        grant(prizes[targetSlice])
        val sliceDeg = 360f / prizes.size
        // Pointer is at top (-90 deg -> 270 deg). Calculate angle so targetSlice lands under top pointer!
        val desiredAngle = (270f - (targetSlice + 0.5f) * sliceDeg + 360f) % 360f
        val delta = ((desiredAngle - (currentRotation % 360f)) + 360f) % 360f + 360f * 5f
        val endRot = currentRotation + delta

        GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
        var lastPeg = -1
        activeSpinAnim = ObjectAnimator.ofFloat(wv, "rotation", currentRotation, endRot).apply {
            duration = 3200L
            interpolator = DecelerateInterpolator(2.4f)
            addUpdateListener { anim ->
                val deg = anim.animatedValue as Float
                val peg = (deg / sliceDeg).toInt()
                if (peg != lastPeg) {
                    lastPeg = peg
                    GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    currentRotation = endRot % 360f
                    spinning = false
                    if (!isFinishing && !isDestroyed) showPrize(prizes[targetSlice])
                }
            })
            start()
        }
    }

    private fun grant(prize: WheelPrize) {
        val p = ProfileManager.getActiveProfile()
        p.starsBank += prize.stars
        p.petXp += prize.petXp
        p.lastLuckyWheelDate = ProfileManager.todayKey()
        if (prize.unlockAccId != null) {
            p.unlockedAccessories.add(prize.unlockAccId)
            p.equippedAccessory = prize.unlockAccId
        }
        ProfileManager.addXp(prize.petXp)
        ProfileManager.save()
    }

    private fun showPrize(prize: WheelPrize) {
        GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
        confettiView?.burst()
        mascotView?.bounceCheer()
        render()
        KidsNotice.show(this, "Bé trúng ${prize.label}! +${prize.stars} ⭐", "ART:gift")
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        val spunToday = p.lastLuckyWheelDate == ProfileManager.todayKey()

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        skyBackdrop?.setScenic("bg_home_sky", cornerRadiusDp = 0f, isDark = palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)

        val topBar = findViewById<LinearLayout>(R.id.shell_top_bar)
        topBar.background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Vòng quay kho báu"; setTextColor(palette.textPrimary) }
        topBar.findViewWithTag<TextView>("lw_star_pill")?.let { topBar.removeView(it) }
        topBar.addView(TextView(this).apply {
            tag = "lw_star_pill"
            text = "⭐ ${p.starsBank}"
            textSize = 14.5f; kidsBold(); setTextColor(Color.parseColor(if (palette.isDark) "#FFE08A" else "#92400E"))
            background = GlassThemeEngine.candyCard(2, palette, density, 14f)
            setPadding(dp(10), dp(5), dp(10), dp(6))
        })

        container.removeAllViews()

        val wrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        val cf = ConfettiOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(400))
        }
        confettiView = cf

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        // 3D Wheel Stage with Golden Top Pointer
        val wheelStage = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(352), ui.sized(368)).apply { bottomMargin = dp(8) }
        }
        val wv = WheelCanvasView(this, prizes.map { it.label to Color.parseColor(it.colorHex) }).apply {
            rotation = currentRotation
            layoutParams = FrameLayout.LayoutParams(ui.sized(336), ui.sized(336)).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            }
        }
        wheelView = wv
        wheelStage.addView(wv)

        // Top Golden Pointer Pin
        wheelStage.addView(PointerPinView(this).apply {
            layoutParams = FrameLayout.LayoutParams(dp(42), dp(46)).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            }
        })
        col.addView(wheelStage)

        // Cheering 3D Robot
        val bot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ui.sized(140), ui.sized(150)).apply { bottomMargin = dp(6) }
            setAccessory(p.equippedAccessory)
            setRobotColor(p.robotColorId)
            setMood(RobotMascotView.Mood.STAR_EYES)
        }
        mascotView = bot
        col.addView(bot)

        wrap.addView(col)
        wrap.addView(cf)
        container.addView(wrap)

        // Giant 3D Spin Button
        container.addView(TextView(this).apply {
            text = if (spunToday) "Quay thêm (3 ⭐)" else "Quay nào!"
            textSize = 26f; minimumHeight = ui.sized(78); kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = if (spunToday) GlassThemeEngine.accentButton(palette, density, 22f) else GlassThemeEngine.greenButton(density, 22f)
            setPadding(dp(18), dp(16), dp(18), dp(19))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { spinWheel() }
        })
    }

    private class PointerPinView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = Color.parseColor("#92400E") }
        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            val p = Path().apply {
                moveTo(w * 0.18f, h * 0.12f); lineTo(w * 0.82f, h * 0.12f); lineTo(w * 0.5f, h * 0.92f); close()
            }
            paint.color = Color.parseColor("#FACC15")
            canvas.drawPath(p, paint)
            canvas.drawPath(p, stroke)
        }
    }

    private class WheelCanvasView(context: Context, private val slices: List<Pair<String, Int>>) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = KidsFonts.bold(context)
            color = Color.WHITE
        }
        private val oval = RectF()

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            val d = resources.displayMetrics.density
            val cx = w * 0.5f; val cy = h * 0.5f
            val r = min(w, h) * 0.46f

            // 3D Extruded Outer Golden Rim
            paint.color = Color.parseColor("#B45309")
            canvas.drawCircle(cx, cy + 5f * d, r + 6f * d, paint)
            paint.color = Color.parseColor("#FACC15")
            canvas.drawCircle(cx, cy, r + 6f * d, paint)

            oval.set(cx - r, cy - r, cx + r, cy + r)
            val sweep = 360f / slices.size
            slices.forEachIndexed { idx, (lbl, col) ->
                val startAng = idx * sweep
                paint.color = col
                canvas.drawArc(oval, startAng, sweep, true, paint)
                stroke.color = Color.WHITE; stroke.strokeWidth = 2.5f * d
                canvas.drawArc(oval, startAng, sweep, true, stroke)

                val midRad = Math.toRadians((startAng + sweep * 0.5f).toDouble())
                val tx = cx + (r * 0.62f * cos(midRad)).toFloat()
                val ty = cy + (r * 0.62f * sin(midRad)).toFloat()
                canvas.save()
                canvas.rotate(startAng + sweep * 0.5f + 90f, tx, ty)
                // Chữ tự thu nhỏ cho vừa lát bánh, không tràn sang lát bên cạnh
                txt.textSize = 17f * d
                val room = r * 0.46f
                val need = txt.measureText(lbl)
                if (need > room) txt.textSize = txt.textSize * room / need
                canvas.drawText(lbl, tx, ty, txt)
                canvas.restore()
            }

            // Center 3D Star Hub
            paint.color = Color.WHITE
            canvas.drawCircle(cx, cy, r * 0.22f, paint)
            stroke.color = Color.parseColor("#F59E0B"); stroke.strokeWidth = 4f * d
            canvas.drawCircle(cx, cy, r * 0.22f, stroke)
        }
    }
}
