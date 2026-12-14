package com.linguaflow.app.core.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.linguaflow.app.core.profile.ProfileManager
import java.util.Locale

class NativeSpeechEngine(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingText: Triple<String, Float, (() -> Unit)?>? = null
    private var recognizer: SpeechRecognizer? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var activeUtteranceId: String? = null
    private var activeOnDone: (() -> Unit)? = null
    private var safetyFallbackRunnable: Runnable? = null

    init {
        try { tts = TextToSpeech(context.applicationContext, this) } catch (_: Throwable) {}
    }

    override fun onInit(status: Int) {
        ttsReady = (status == TextToSpeech.SUCCESS)
        if (ttsReady) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}

                override fun onDone(utteranceId: String?) {
                    handleUtteranceFinished(utteranceId)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    handleUtteranceFinished(utteranceId)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    handleUtteranceFinished(utteranceId)
                }
            })
            pendingText?.let { (text, rate, onDone) ->
                pendingText = null
                speakEnglish(text, rate, onDone)
            }
        }
    }

    private fun handleUtteranceFinished(utteranceId: String?) {
        mainHandler.post {
            if (utteranceId == null || utteranceId != activeUtteranceId) return@post
            val cb = activeOnDone
            clearPendingChain()
            cb?.invoke()
        }
    }

    private fun clearPendingChain() {
        activeUtteranceId = null
        activeOnDone = null
        safetyFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
        safetyFallbackRunnable = null
    }

    private fun armCompletionCallback(utteranceId: String, estimatedSafetyMs: Long, onDone: (() -> Unit)?) {
        clearPendingChain()
        if (onDone == null) return
        activeUtteranceId = utteranceId
        activeOnDone = onDone
        val fallback = Runnable {
            if (activeUtteranceId == utteranceId) {
                val cb = activeOnDone
                clearPendingChain()
                cb?.invoke()
            }
        }
        safetyFallbackRunnable = fallback
        mainHandler.postDelayed(fallback, estimatedSafetyMs)
    }

    fun speakEnglish(text: String, rateOverride: Float? = null, onDone: (() -> Unit)? = null) {
        clearPendingChain()
        val engine = tts ?: run { onDone?.invoke(); return }
        val p = ProfileManager.getActiveProfile()
        val rate = rateOverride ?: p.speechRate
        if (!ttsReady) {
            pendingText = Triple(text, rate, onDone)
            return
        }
        try {
            val uid = "lf_en_${System.nanoTime()}"
            val safeRate = rate.coerceIn(0.45f, 1.4f)
            val estMs = ((text.length * 145f / safeRate).toLong() + 2600L).coerceIn(3800L, 14000L)
            armCompletionCallback(uid, estMs, onDone)
            engine.language = if (p.accentUk) Locale.UK else Locale.US
            engine.setSpeechRate(safeRate)
            engine.setPitch(1.04f)
            val rc = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, uid)
            if (rc != TextToSpeech.SUCCESS) {
                val cb = activeOnDone
                clearPendingChain()
                cb?.invoke()
            }
            ProfileManager.touchToday()
        } catch (_: Throwable) {
            val cb = activeOnDone
            clearPendingChain()
            cb?.invoke()
        }
    }

    fun speakSlowTurtle(text: String, onDone: (() -> Unit)? = null) = speakEnglish(text, 0.58f, onDone)

    fun speakKidPromptVi(viText: String, onDone: (() -> Unit)? = null): Boolean {
        clearPendingChain()
        if (!ProfileManager.kidVoiceGuideEnabled) {
            onDone?.invoke()
            return false
        }
        val engine = tts ?: run { onDone?.invoke(); return false }
        if (!ttsReady) {
            onDone?.invoke()
            return false
        }
        return try {
            val res = engine.setLanguage(Locale("vi", "VN"))
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                onDone?.invoke()
                return false
            }
            val uid = "lf_vi_${System.nanoTime()}"
            // Generous fallback ONLY if an OEM TTS never fires onDone (never cuts off real Vietnamese speech!)
            val estMs = (viText.length * 165L + 3200L).coerceIn(5500L, 16000L)
            armCompletionCallback(uid, estMs, onDone)
            engine.setSpeechRate(0.95f)
            engine.setPitch(1.06f)
            val rc = engine.speak(viText, TextToSpeech.QUEUE_FLUSH, null, uid)
            if (rc != TextToSpeech.SUCCESS) {
                val cb = activeOnDone
                clearPendingChain()
                cb?.invoke()
                false
            } else {
                true
            }
        } catch (_: Throwable) {
            val cb = activeOnDone
            clearPendingChain()
            cb?.invoke()
            false
        }
    }

    /**
     * Speaks a full Vietnamese hint sentence to 100% completion via UtteranceProgressListener,
     * pauses naturally for [pauseAfterViMs], and ONLY THEN speaks the English target word.
     * Prevents QUEUE_FLUSH from ever cutting off Vietnamese speech mid-sentence!
     */
    fun speakKidPromptViThenEnglish(
        viText: String,
        enText: String,
        slowEnglish: Boolean = true,
        pauseAfterViMs: Long = 320L
    ) {
        val startedVi = speakKidPromptVi(viText) {
            val delayedEn = Runnable {
                if (slowEnglish) speakSlowTurtle(enText) else speakEnglish(enText)
            }
            safetyFallbackRunnable = delayedEn
            mainHandler.postDelayed(delayedEn, pauseAfterViMs)
        }
        if (!startedVi) {
            if (slowEnglish) speakSlowTurtle(enText) else speakEnglish(enText)
        }
    }

    fun stopSpeaking() {
        clearPendingChain()
        mainHandler.removeCallbacksAndMessages(null)
        try { tts?.stop() } catch (_: Throwable) {}
    }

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
        stopSpeaking()
        stopListening()
        try { tts?.shutdown(); tts = null } catch (_: Throwable) {}
    }
}
