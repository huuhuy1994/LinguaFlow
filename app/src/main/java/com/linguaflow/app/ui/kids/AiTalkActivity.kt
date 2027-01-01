package com.linguaflow.app.ui.kids

import com.linguaflow.app.ui.common.KidsNotice
import com.linguaflow.app.ui.theme.KidsFonts
import com.linguaflow.app.ui.theme.kidsBold
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.linguaflow.app.ui.common.KidsActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.engine.TalkJudge
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.visual.KidsUiIconView
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.RobotMascotView
import com.linguaflow.app.ui.visual.SmartVisualCardView
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class AiTalkActivity : KidsActivity() {
    override val dockMain = listOf("Chạm rồi nói")
    override val dockSide = listOf("Chủ đề khác")

    private lateinit var speech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var topicIdx = 0; private var turnIdx = 0
    private val chatLog = mutableListOf<Pair<Boolean, String>>()
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurriculumRepository.init(this); ExerciseBankRepository.init(this); ProfileManager.init(this); speech = NativeSpeechEngine(this)
        setContentView(R.layout.activity_scroll_shell)
        rootLayout = findViewById(R.id.shell_root); container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply { GlassTouchHelper.attachSpring(this) }.setOnClickListener { finish() }
        startTopic(0)
    }

    override fun onPause() { super.onPause(); speech.stopSpeaking() }
    override fun onDestroy() { super.onDestroy(); speech.release() }
    private fun postRender() { container.post { if (!isFinishing && !isDestroyed) render() } }

    private fun startTopic(idx: Int) {
        val topics = ExerciseBankRepository.getAllAiTalkTopics(); if (topics.isEmpty()) return
        topicIdx = idx % topics.size; turnIdx = 0; chatLog.clear()
        val firstTurn = topics[topicIdx].turns.first()
        chatLog.add(true to "${firstTurn.robotEn}\n(${firstTurn.robotVi})")
        speech.speakEnglish(firstTurn.robotEn)
        render()
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this); val p = ProfileManager.getActiveProfile()
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !palette.isDark; isAppearanceLightNavigationBars = !palette.isDark }
        findViewById<com.linguaflow.app.ui.visual.ScenicBackdropView?>(R.id.shell_scenic_bg)?.setScenic("bg_home_sky", 0f, palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)
        findViewById<LinearLayout>(R.id.shell_top_bar).background = GlassThemeEngine.topBar(palette, density)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, showBadge = true)
        findViewById<TextView>(R.id.shell_title).apply { kidsBold(); text = "Trò chuyện với Lingua"; setTextColor(palette.textPrimary) }

        container.removeAllViews()
        val topics = ExerciseBankRepository.getAllAiTalkTopics(); if (topics.isEmpty()) return
        val topic = topics[topicIdx]

        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) } }
        topics.forEachIndexed { idx, _ ->
            val sel = idx == topicIdx
            chipRow.addView(TextView(this).apply {
                text = when (idx) { 0 -> "Thú cưng"; 1 -> "Đồ ăn"; 2 -> "Vũ trụ"; else -> "Trường học" }; textSize = 14.5f; kidsBold(); gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else palette.textPrimary); background = GlassThemeEngine.chipBg(palette, sel, density); setPadding(dp(6), dp(8), dp(6), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (idx < topics.lastIndex) marginEnd = dp(4) }
                setOnClickListener { startTopic(idx) }
            })
        }
        container.addView(chipRow)

        val botCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GlassThemeEngine.glassCard(palette, density, 18f); setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        botCard.addView(RobotMascotView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(72), dp(78)); setAccessory(p.equippedAccessory); setRobotColor(p.robotColorId); setShowPedestal(false) })
        val botCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(10) } }
        botCol.addView(TextView(this).apply { text = topic.title; textSize = 16.5f; kidsBold(); setTextColor(palette.textPrimary) })
        botCol.addView(TextView(this).apply { text = if (ProfileManager.geminiApiKey.isNotBlank()) "✨ Chế độ AI thông minh (Gemini) đang bật" else "✨ Chế độ An toàn cho Bé (100% Ngoại tuyến)"; textSize = 14.5f; setTextColor(palette.textSecondary) })
        botCard.addView(botCol); container.addView(botCard)

        val chatCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = GlassThemeEngine.glassCard(palette, density, 20f); setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        for ((isBot, msg) in chatLog) {
            chatCard.addView(TextView(this).apply {
                text = if (isBot) "🤖 $msg" else "${p.avatarEmoji} $msg"; textSize = 14.5f; typeface = if (isBot) KidsFonts.bold(context) else KidsFonts.body(context)
                setTextColor(if (isBot) palette.textPrimary else Color.WHITE)
                background = if (isBot) GlassThemeEngine.glassCard(palette, density, 14f) else GlassThemeEngine.accentButton(palette, density, 14f)
                setPadding(dp(12), dp(9), dp(12), dp(9))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                setOnClickListener { speech.speakEnglish(msg.substringBefore("\n")) }
            })
        }
        container.addView(chatCard)

        val curTurn = topic.turns.getOrNull(turnIdx)
        if (curTurn != null) {
            container.addView(TextView(this).apply { text = "👆 Chạm một tranh để trả lời, hoặc bấm 🎤 rồi nói:"; textSize = 14.5f; kidsBold(); setTextColor(palette.textPrimary); setPadding(0, 0, 0, dp(8)) })
            val ui = com.linguaflow.app.ui.common.KidsUi(this)
            val hintRoom = ui.cellWidth(curTurn.hints.size.coerceAtLeast(1), 6, 18)
            val hintRow = com.linguaflow.app.ui.common.EqualRow(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) } }
            curTurn.hints.forEachIndexed { hIdx, hint ->
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = GlassThemeEngine.glassCard(palette, density, 16f); setPadding(dp(6), dp(8), dp(6), dp(8))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (hIdx < 2) marginEnd = dp(6) }
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener { handleKidReply(hint.en, topic, curTurn) }
                }
                tile.addView(SmartVisualCardView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(82), dp(82)); bindSpec(hint.visualSpec, "💬", palette.isDark) })
                tile.addView(TextView(this).apply { text = hint.en; textSize = ui.fitSp(hint.en, 14.5f, hintRoom); kidsBold(); setTextColor(palette.textPrimary); gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0) })
                tile.addView(TextView(this).apply { text = hint.vi; textSize = 14.5f; setTextColor(palette.textSecondary); gravity = Gravity.CENTER })
                hintRow.addView(tile)
            }
            container.addView(hintRow)

            container.addView(TextView(this).apply {
                text = "Chạm rồi nói"; textSize = 15f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.greenButton(density, 14f); setPadding(dp(14), dp(13), dp(14), dp(13))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (ContextCompat.checkSelfPermission(this@AiTalkActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        ActivityCompat.requestPermissions(this@AiTalkActivity, arrayOf(Manifest.permission.RECORD_AUDIO), 405); return@setOnClickListener
                    }
                    speech.startListening(
                        onStart = { KidsNotice.show(this@AiTalkActivity, "Lingua đang nghe bé nói…", "ART:microphone") },
                        onResult = { spoken ->
                            // Có AI thì Lingua tự đáp lời; không có thì câu nói phải hợp với câu hỏi
                            val fits = ProfileManager.geminiApiKey.isNotBlank() || TalkJudge.match(spoken, curTurn.hints.map { it.en }) { w -> CurriculumRepository.findDictWord(w)?.topic } != null
                            if (fits) handleKidReply(spoken, topic, curTurn)
                            else {
                                KidsNotice.show(this@AiTalkActivity, "Lingua nghe thành “$spoken”. Bé nói theo một tranh nhé!", "ART:hear")
                                speech.speakEnglish(curTurn.robotEn)
                            }
                        },
                        onError = { err -> KidsNotice.show(this@AiTalkActivity, err, "ART:hear") },
                        onEnd = {}
                    )
                }
            })
        } else {
            container.addView(TextView(this).apply { text = "🎉 Hoàn thành hội thoại! +3 ⭐ +25 XP!"; textSize = 16f; kidsBold(); setTextColor(palette.successColor); gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(10)) })
            container.addView(TextView(this).apply { text = "Chủ đề khác"; textSize = 15f; kidsBold(); gravity = Gravity.CENTER; setTextColor(Color.WHITE); background = GlassThemeEngine.accentButton(palette, density, 14f); setPadding(dp(14), dp(13), dp(14), dp(13)); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); setOnClickListener { startTopic(topicIdx + 1) } })
        }
    }

    private fun handleKidReply(kidText: String, topic: ExerciseBankRepository.AiTalkTopic, answering: ExerciseBankRepository.TalkTurn) {
        // Chạm liền hai lần, hay chạm khi đang chờ Lingua đáp, chỉ tính một câu
        if (topic.turns.getOrNull(turnIdx) !== answering) return
        chatLog.add(false to kidText); GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 2); turnIdx++
        val key = ProfileManager.geminiApiKey.trim(); val nextTurn = topic.turns.getOrNull(turnIdx)
        if (nextTurn != null) {
            if (key.isNotEmpty()) askGeminiKidReply(kidText, nextTurn.robotEn, key) { r -> chatLog.add(true to "$r\n(${nextTurn.robotVi})"); speech.speakEnglish(r); postRender() }
            else { chatLog.add(true to "${nextTurn.robotEn}\n(${nextTurn.robotVi})"); speech.speakEnglish(nextTurn.robotEn); postRender() }
        } else {
            ProfileManager.markDailyQuestStep(2); ProfileManager.getActiveProfile().starsBank += 3; ProfileManager.addXp(25); GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
            chatLog.add(true to "Wonderful job! You spoke English so bravely! 🌟\n(Bé nói tiếng Anh thật dũng cảm và tuyệt vời!)")
            speech.speakEnglish("Wonderful job! You spoke English so bravely!"); postRender()
        }
    }

    private fun askGeminiKidReply(kidText: String, fallbackNext: String, apiKey: String, onReply: (String) -> Unit) {
        executor.execute {
            val reply = try {
                val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"; connectTimeout = 8000; readTimeout = 8000; doOutput = true; setRequestProperty("Content-Type", "application/json")
                }
                val prompt = "You are Robot Lingua, a warm friendly English tutor for a young child. The child said: '$kidText'. Praise them in 1 short simple sentence and ask: '$fallbackNext'. Keep total under 22 words, child-safe."
                OutputStreamWriter(conn.outputStream).use { it.write(JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))))).toString()) }
                if (conn.responseCode == 200) JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text").trim()
                else fallbackNext
            } catch (_: Throwable) { fallbackNext }
            mainHandler.post { onReply(reply) }
        }
    }
}
