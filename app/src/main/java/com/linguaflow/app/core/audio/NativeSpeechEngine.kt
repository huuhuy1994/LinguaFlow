package com.linguaflow.app.core.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.linguaflow.app.core.profile.ProfileManager
import java.util.Locale

class NativeSpeechEngine(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeUtteranceId: String? = null
    private var activeOnDone: (() -> Unit)? = null
    private var safetyFallbackRunnable: Runnable? = null
    private var released = false

    init {
        TtsHub.attach(context, this) { id -> handleUtteranceFinished(id) }
    }

    private fun handleUtteranceFinished(utteranceId: String?) {
        if (utteranceId == null || utteranceId != activeUtteranceId) return
        val cb = activeOnDone
        clearPendingChain()
        cb?.invoke()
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
        val fallback = Runnable { handleUtteranceFinished(utteranceId) }
        safetyFallbackRunnable = fallback
        mainHandler.postDelayed(fallback, estimatedSafetyMs)
    }

    private fun finishNow() {
        val cb = activeOnDone
        clearPendingChain()
        cb?.invoke()
    }

    fun speakEnglish(text: String, rateOverride: Float? = null, onDone: (() -> Unit)? = null) {
        clearPendingChain()
        if (released || text.isBlank()) { onDone?.invoke(); return }
        TtsHub.whenReady(context, this) {
            if (released) return@whenReady
            if (!TtsHub.isReady()) { onDone?.invoke(); return@whenReady }
            val p = ProfileManager.getActiveProfile()
            val safeRate = (rateOverride ?: p.speechRate).coerceIn(0.45f, 1.4f)
            val uid = "lf_en_${System.nanoTime()}"
            // Bù thời gian theo độ dài thật để truyện dài không bị báo "đọc xong" quá sớm.
            val estMs = ((text.length * 145f / safeRate).toLong() + 2600L).coerceIn(3800L, 180_000L)
            armCompletionCallback(uid, estMs, onDone)
            val ok = TtsHub.speak(this, text, if (p.accentUk) Locale.UK else Locale.US, safeRate, 1.04f, uid)
            if (!ok) finishNow()
            ProfileManager.touchToday()
        }
    }

    fun speakSlowTurtle(text: String, onDone: (() -> Unit)? = null) = speakEnglish(text, 0.58f, onDone)

    /** Đọc lời nhắc tiếng Việt. Trả về false nếu chắc chắn không đọc được (đã tắt hoặc máy thiếu giọng Việt). */
    fun speakKidPromptVi(viText: String, onDone: (() -> Unit)? = null): Boolean {
        clearPendingChain()
        if (released || !ProfileManager.kidVoiceGuideEnabled || TtsHub.vietnameseAvailable == false) {
            onDone?.invoke()
            return false
        }
        TtsHub.whenReady(context, this) {
            if (released) return@whenReady
            if (!TtsHub.isReady() || TtsHub.vietnameseAvailable == false) { onDone?.invoke(); return@whenReady }
            val uid = "lf_vi_${System.nanoTime()}"
            // Chỉ dùng khi bộ đọc của hãng máy không báo đọc xong.
            val estMs = (viText.length * 165L + 3200L).coerceIn(5500L, 30_000L)
            armCompletionCallback(uid, estMs, onDone)
            if (!TtsHub.speak(this, viText, TtsHub.VIETNAMESE, 0.95f, 1.06f, uid)) finishNow()
        }
        return true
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
        // speakKidPromptVi luôn gọi lại đúng một lần, kể cả khi không đọc được tiếng Việt.
        speakKidPromptVi(viText) {
            val delayedEn = Runnable {
                if (slowEnglish) speakSlowTurtle(enText) else speakEnglish(enText)
            }
            safetyFallbackRunnable = delayedEn
            mainHandler.postDelayed(delayedEn, pauseAfterViMs)
        }
    }

    fun stopSpeaking() {
        clearPendingChain()
        mainHandler.removeCallbacksAndMessages(null)
        TtsHub.stop(this)
    }

    fun isSpeechRecognitionAvailable(): Boolean = try {
        SpeechRecognizer.isRecognitionAvailable(context)
    } catch (_: Throwable) { false }

    /**
     * [pickBest]: máy trả về tối đa 3 cách hiểu giọng bé; hàm này chọn cách khớp với từ mẫu nhất.
     */
    fun startListening(
        onStart: () -> Unit,
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onEnd: () -> Unit,
        pickBest: ((List<String>) -> String)? = null
    ) {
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
                        val all = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty().filter { it.isNotBlank() }
                        val best = if (all.isEmpty()) "" else pickBest?.invoke(all) ?: all.first()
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
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            }
            recognizer?.startListening(intent)
        } catch (_: Throwable) { onError("Không mở được Micro."); onEnd() }
    }

    fun stopListening() {
        val r = recognizer ?: return
        recognizer = null
        try { r.cancel() } catch (_: Throwable) {}
        try { r.destroy() } catch (_: Throwable) {}
    }

    fun release() {
        if (released) return
        stopSpeaking()
        stopListening()
        released = true
        TtsHub.detach(this)
    }

    companion object {
        /** true khi chắc chắn máy không có giọng đọc tiếng Việt. */
        fun isVietnameseVoiceMissing(): Boolean = TtsHub.vietnameseAvailable == false
    }
}
