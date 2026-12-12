package com.linguaflow.app.ui.kids

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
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
import com.linguaflow.app.ui.visual.SmartVisualCardView

/**
 * LinguaFlow Kids v7.0 — Exciting Winding Storybook Adventure Path per Topic Cluster!
 * Shows large alternating circular/rounded 2.5D illustrated lesson islands with 3-star progress,
 * plus an optional 1-tap Interactive Mini-Lab banner at the top.
 */
class TopicMapActivity : AppCompatActivity() {

    private lateinit var rootLayout: LinearLayout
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
        rootLayout.background = GlassThemeEngine.auroraBackground(palette)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply {
            text = cluster.titleVi
            setTextColor(palette.textPrimary)
        }

        container.removeAllViews()
        val lessons = resolveLessons()
        val doneCount = lessons.count { p.completedLessons.contains(it.id) }
        val firstUncompletedId = lessons.firstOrNull { !p.completedLessons.contains(it.id) }?.id ?: lessons.firstOrNull()?.id

        // 1. Vibrant Cluster Header Banner with 2.5D Cover Art & Progress
        val candy = GlassThemeEngine.candyPalette(cluster.colorIndex, palette.isDark)
        val banner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.candyCard(cluster.colorIndex, palette, density, 24f)
            setPadding(dp(14), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        banner.addView(SmartVisualCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(74), dp(74)).apply { marginEnd = dp(12) }
            bindSpec("ART:${cluster.coverArtKey}", "🌟", palette.isDark)
        })
        val bCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        bCol.addView(TextView(this).apply { text = cluster.titleVi; textSize = 18.5f; setTypeface(null, Typeface.BOLD); setTextColor(candy.titleInk) })
        bCol.addView(TextView(this).apply { text = cluster.subtitleVi; textSize = 12.5f; setTextColor(candy.subInk); setPadding(0, dp(2), 0, dp(4)) })
        bCol.addView(TextView(this).apply {
            text = "Đã hoàn thành: $doneCount / ${lessons.size} bài học ⭐"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(candy.badgeBg)
        })
        banner.addView(bCol)
        container.addView(banner)

        // 2. Optional 1-Tap Interactive Mini-Lab Shortcut!
        val labId = cluster.miniLabId
        val labLbl = cluster.miniLabLabel
        if (labId != null && labLbl != null) {
            container.addView(TextView(this).apply {
                text = labLbl
                textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.warmButton(density, 18f)
                setPadding(dp(14), dp(13), dp(14), dp(15))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (!tapGuard.allow()) return@setOnClickListener
                    GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                    startActivity(Intent(this@TopicMapActivity, InteractiveMiniLabActivity::class.java).putExtra("lab_id", labId))
                }
            })
        }

        // 3. Winding Storybook Island Path (Alternating Left-Center-Right Stepping Stones!)
        lessons.forEachIndexed { idx, lesson ->
            val isDone = p.completedLessons.contains(lesson.id)
            val isNext = lesson.id == firstUncompletedId
            val stars = p.lessonStars[lesson.id] ?: if (isDone) 3 else 0
            val preview = lesson.vocab.firstOrNull()
            val tileColor = (cluster.colorIndex + idx) % 6
            val tileCandy = GlassThemeEngine.candyPalette(tileColor, palette.isDark)

            // Winding offset wrapper
            val rowWrap = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = when (idx % 3) {
                    0 -> Gravity.START
                    1 -> Gravity.CENTER_HORIZONTAL
                    else -> Gravity.END
                }
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                }
            }

            val islandCard = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = when {
                    isNext -> GlassThemeEngine.greenButton(density, 22f)
                    isDone -> GlassThemeEngine.candyCard(2, palette, density, 22f)
                    else -> GlassThemeEngine.candyCard(tileColor, palette, density, 22f)
                }
                setPadding(dp(11), dp(11), dp(14), dp(13))
                layoutParams = LinearLayout.LayoutParams(dp(286), LinearLayout.LayoutParams.WRAP_CONTENT)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (!tapGuard.allow()) return@setOnClickListener
                    GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                    startActivity(Intent(this@TopicMapActivity, LessonActivity::class.java).putExtra("lesson_id", lesson.id))
                }
            }

            if (preview != null) {
                islandCard.addView(SmartVisualCardView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)).apply { marginEnd = dp(12) }
                    bind(preview, palette.isDark)
                })
            }

            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(TextView(this).apply {
                text = "Bài ${idx + 1} · ${lesson.vi}"
                textSize = 15.5f; setTypeface(null, Typeface.BOLD)
                setTextColor(if (isNext) Color.WHITE else tileCandy.titleInk)
                maxLines = 1
            })
            col.addView(TextView(this).apply {
                text = lesson.title + " · ${lesson.vocab.size} từ"
                textSize = 12.5f
                setTextColor(if (isNext) Color.parseColor("#E0F2FE") else tileCandy.subInk)
            })
            col.addView(TextView(this).apply {
                text = if (stars > 0) "★".repeat(stars) + "☆".repeat(3 - stars) else if (isNext) "▶ Bắt đầu ngay!" else "☆☆☆"
                textSize = 13.5f; setTypeface(null, Typeface.BOLD)
                setTextColor(if (isNext) Color.parseColor("#FEF08A") else Color.parseColor("#F59E0B"))
                setPadding(0, dp(2), 0, 0)
            })
            islandCard.addView(col)
            rowWrap.addView(islandCard)
            container.addView(rowWrap)

            // Cute stepping-stone connector dots between islands
            if (idx < lessons.lastIndex) {
                container.addView(TextView(this).apply {
                    text = "•   •"
                    textSize = 14f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                    setTextColor(if (isDone) Color.parseColor("#F59E0B") else Color.parseColor("#CBD5E1"))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                })
            }
        }
    }
}
