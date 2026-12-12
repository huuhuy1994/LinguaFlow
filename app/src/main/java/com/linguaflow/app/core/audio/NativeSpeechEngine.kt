package com.linguaflow.app.core.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import com.linguaflow.app.core.profile.ProfileManager
import java.util.Locale

class NativeSpeechEngine(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var lastSpeakMs = 0L
    private var pendingText: Pair<String, Float>? = null
    private var recognizer: SpeechRecognizer? = null

    init {
        try { tts = TextToSpeech(context.applicationContext, this) } catch (_: Throwable) {}
    }

    override fun onInit(status: Int) {
        ttsReady = (status == TextToSpeech.SUCCESS)
        if (ttsReady) {
            pendingText?.let { (text, rate) -> pendingText = null; speakEnglish(text, rate) }
        }
    }

    fun speakEnglish(text: String, rateOverride: Float? = null) {
        val engine = tts ?: return
        val p = ProfileManager.getActiveProfile()
        val rate = rateOverride ?: p.speechRate
        if (!ttsReady) { pendingText = text to rate; return }
        try {
            engine.language = if (p.accentUk) Locale.UK else Locale.US
            engine.setSpeechRate(rate.coerceIn(0.45f, 1.4f))
            engine.setPitch(1.04f)
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lf_en_${System.nanoTime()}")
            ProfileManager.touchToday()
        } catch (_: Throwable) {}
    }

    fun speakSlowTurtle(text: String) = speakEnglish(text, 0.58f)

    fun speakKidPromptVi(viText: String) {
        if (!ProfileManager.kidVoiceGuideEnabled) return
        val engine = tts ?: return
        if (!ttsReady) return
        try {
            val res = engine.setLanguage(Locale("vi", "VN"))
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) return
            engine.setSpeechRate(0.95f)
            engine.setPitch(1.08f)
            engine.speak(viText, TextToSpeech.QUEUE_FLUSH, null, "lf_vi_${System.nanoTime()}")
        } catch (_: Throwable) {}
    }

    fun stopSpeaking() { try { tts?.stop() } catch (_: Throwable) {} }

    fun isSpeechRecognitionAvailable(): Boolean = try {
        SpeechRecognizer.isRecognitionAvailable(context)
    } catch (_: Throwable) { false }

    fun startListening(onStart: () -> Unit, onResult: (String) -> Unit, onError: (String) -> Unit, onEnd: () -> Unit) {
        if (!isSpeechRecognitionAvailable()) {
            onError("Thiết bị chưa cài dịch vụ nhận giọng nói (Google Speech)."); return
        }
        stopSpeaking(); stopListening()
        try {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) = onStart()
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) {
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Bé cần bố mẹ cấp quyền Micro để luyện nói nhé."
                            SpeechRecognizer.ERROR_NO_MATCH -> "Chưa nghe rõ bé nói. Hãy nói to hơn một chút nhé!"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Hết giờ chờ rồi. Bấm Micro nói lại nhé!"
                            else -> "Chưa nhận diện được giọng nói. Bé thử lại nhé!"
                        }
                        onError(msg); onEnd()
                    }
                    override fun onResults(results: Bundle?) {
                        val best = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                        if (best.isNotBlank()) onResult(best) else onError("Chưa nghe rõ, thử lại nhé!")
                        onEnd()
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
            val p = ProfileManager.getActiveProfile()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (p.accentUk) "en-GB" else "en-US")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer?.startListening(intent)
        } catch (_: Throwable) { onError("Không mở được Micro."); onEnd() }
    }

    fun stopListening() {
        try { recognizer?.stopListening(); recognizer?.destroy(); recognizer = null } catch (_: Throwable) {}
    }

    fun release() {
        stopListening()
        try { tts?.stop(); tts?.shutdown(); tts = null } catch (_: Throwable) {}
    }
}
