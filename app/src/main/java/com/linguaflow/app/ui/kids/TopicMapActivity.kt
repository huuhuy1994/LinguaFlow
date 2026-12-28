package com.linguaflow.app.ui.kids

import com.linguaflow.app.ui.theme.kidsBold
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.KidsTopicCatalog
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.model.Lesson
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.common.DoubleTapGuard
import com.linguaflow.app.ui.lesson.LessonActivity
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.visual.ProgressPillView
import com.linguaflow.app.ui.visual.ScenicBackdropView
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * LinguaFlow Kids v8.4 — Winding Storybook Island Path with Circular 2.5D Lesson Medals (Matches Sketch!):
 * - Full-screen painted `bg_topic_map.webp` adventure island backdrop.
 * - Large circular 2.5D illustrated lesson medals winding in an S-curve with active golden glow halo,
 *   crisp floating white label pill, and 3 golden stars underneath!
 */
class TopicMapActivity : KidsActivity() {

    private lateinit var rootLayout: LinearLayout
    private var mapBackdrop: ScenicBackdropView? = null
    private lateinit var container: LinearLayout
    private lateinit var cluster: KidsTopicCatalog.TopicCluster
    private val tapGuard = DoubleTapGuard(300L)

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this)
        ProfileManager.init(this)

        val cid = intent.getStringExtra("cluster_id") ?: "math_start"
        cluster = KidsTopicCatalog.findCluster(cid)

        setContentView(R.layout.activity_scroll_shell)
        mapBackdrop = findViewById(R.id.shell_scenic_bg)

        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply {
            GlassTouchHelper.attachSpring(this)
        }.setOnClickListener { finish() }

        render()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun resolveLessons(): List<Lesson> {
        return cluster.lessonIds.mapNotNull { id ->
            CurriculumRepository.getLesson(id) ?: LessonsDatabase.getLessonById(this, id)
        }
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        mapBackdrop?.setScenic("bg_topic_map", cornerRadiusDp = 0f, isDark = palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold();
            text = cluster.titleVi
            setTextColor(palette.textPrimary)
        }

        container.removeAllViews()
        val lessons = resolveLessons()
        val doneCount = lessons.count { p.completedLessons.contains(it.id) }
        val firstUncompletedId = lessons.firstOrNull { !p.completedLessons.contains(it.id) }?.id ?: lessons.firstOrNull()?.id

        // 1. Compact Floating Progress Pill + Optional Mini-Lab Button
        val topPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.glassCard(palette, density, 20f)
            setPadding(dp(12), dp(10), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        topPill.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)).apply { marginEnd = dp(12) }
            bindSpec("ART:${cluster.coverArtKey}", "🌟", palette.isDark)
        })
        val pCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        pCol.addView(TextView(this).apply {
            text = "Đã học $doneCount trên ${lessons.size} bài"
            textSize = 18f; kidsBold(); setTextColor(Color.parseColor(if (palette.isDark) "#FDE68A" else "#A34A00"))
        })
        pCol.addView(ProgressPillView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)).apply { topMargin = dp(4) }
            bind(doneCount, lessons.size, Color.parseColor("#F59E0B"), palette.isDark)
        })
        topPill.addView(pCol)
        container.addView(topPill)

        val labId = cluster.miniLabId
        val labLbl = cluster.miniLabLabel
        if (labId != null && labLbl != null) {
            container.addView(TextView(this).apply {
                text = labLbl
                textSize = 18f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.warmButton(density, 22f)
                setPadding(dp(14), dp(12), dp(14), dp(14))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (!tapGuard.allow()) return@setOnClickListener
                    GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                    startActivity(Intent(this@TopicMapActivity, InteractiveMiniLabActivity::class.java).putExtra("lab_id", labId))
                }
            })
        }

        // 2. Winding S-Curve Path of Large Circular 2.5D Illustrated Lesson Medals (Matches Sketch!)
        val sCurveGravities = listOf(Gravity.START, Gravity.CENTER_HORIZONTAL, Gravity.END, Gravity.CENTER_HORIZONTAL)

        lessons.forEachIndexed { idx, lesson ->
            val isDone = p.completedLessons.contains(lesson.id)
            val isNext = lesson.id == firstUncompletedId
            val stars = p.lessonStars[lesson.id] ?: if (isDone) 3 else 0
            val preview = lesson.vocab.firstOrNull()

            val rowWrap = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = sCurveGravities[idx % sCurveGravities.size]
                setPadding(dp(16), 0, dp(16), 0)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                }
            }

            val medalCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(dp(200), LinearLayout.LayoutParams.WRAP_CONTENT)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (!tapGuard.allow()) return@setOnClickListener
                    GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                    startActivity(Intent(this@TopicMapActivity, LessonActivity::class.java).putExtra("lesson_id", lesson.id))
                }
            }

            // Circular 2.5D Medal with Glowing Ring (Gold for active next, Mint for completed, Sky for upcoming)
            val ringSize = if (isNext) dp(136) else dp(116)
            val ringColor = when {
                isNext -> Color.parseColor("#F59E0B")
                isDone -> Color.parseColor("#22C55E")
                else -> Color.parseColor("#38BDF8")
            }
            val medalFrame = FrameLayout(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.WHITE)
                    setStroke(dp(if (isNext) 6 else 5), ringColor)
                }
                elevation = dp(if (isNext) 8 else 5).toFloat()
                setPadding(dp(4), dp(4), dp(4), dp(4))
                layoutParams = LinearLayout.LayoutParams(ringSize, ringSize).apply { bottomMargin = dp(6) }
            }
            if (preview != null) {
                medalFrame.addView(SmartVisualCardView(this).apply {
                    layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                    setCircle()
                    bind(preview, isDark = false)
                })
            }
            medalCol.addView(medalFrame)

            // Floating White Label Pill underneath the circular medal
            val pillCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = 14f * density
                    setColor(if (isNext) Color.parseColor("#FEF9C3") else Color.argb(242, 255, 255, 255))
                    setStroke(dp(2), if (isNext) Color.parseColor("#F59E0B") else Color.parseColor("#CBD5E1"))
                }
                setPadding(dp(10), dp(5), dp(10), dp(6))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            pillCard.addView(TextView(this).apply {
                text = lesson.vi
                textSize = 17f; kidsBold(); gravity = Gravity.CENTER; maxLines = 3
                setTextColor(Color.parseColor("#1E293B"))
            })
            pillCard.addView(TextView(this).apply {
                text = if (stars > 0) "★".repeat(stars) + "☆".repeat(3 - stars) else if (isNext) "Học ngay!" else "☆☆☆"
                textSize = 18f; kidsBold(); gravity = Gravity.CENTER
                setTextColor(if (isNext && stars == 0) Color.parseColor("#A34A00") else if (stars > 0) Color.parseColor("#E08700") else Color.parseColor("#94A3B8"))
            })
            medalCol.addView(pillCard)

            rowWrap.addView(medalCol)
            container.addView(rowWrap)
        }
    }
}
