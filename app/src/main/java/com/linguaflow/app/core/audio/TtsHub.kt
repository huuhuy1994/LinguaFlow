package com.linguaflow.app.core.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Một bộ đọc (TextToSpeech) dùng chung cho cả ứng dụng.
 * Trước đây mỗi màn hình tự khởi động bộ đọc riêng nên câu đầu tiên luôn bị trễ hoặc mất tiếng.
 * Mọi hàm chỉ gọi từ luồng chính.
 */
internal object TtsHub {
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private var engine: TextToSpeech? = null
    private var ready = false
    private var users = 0
    private var generation = 0
    private var currentOwner: Any? = null
    private val onReady = LinkedHashMap<Any, () -> Unit>()
    private val onFinished = HashMap<Any, (String?) -> Unit>()

    /** null = chưa biết, true/false = máy có/không có giọng đọc tiếng Việt. */
    var vietnameseAvailable: Boolean? = null
        private set

    fun attach(context: Context, owner: Any, finished: (String?) -> Unit) {
        users++
        onFinished[owner] = finished
        ensureStarted(context)
    }

    fun detach(owner: Any) {
        stop(owner)
        onReady.remove(owner)
        if (onFinished.remove(owner) != null) users--
        if (users <= 0) { users = 0; shutdown() }
    }

    fun ensureStarted(context: Context) {
        if (engine != null) return
        val gen = ++generation
        ready = false
        try {
            engine = TextToSpeech(context.applicationContext) { status ->
                mainHandler.post { handleInit(gen, status) }
            }
        } catch (_: Throwable) { engine = null }
    }

    private fun handleInit(gen: Int, status: Int) {
        if (gen != generation) return
        val e = engine ?: return
        if (status != TextToSpeech.SUCCESS) {
            shutdown()
            val waiting = onReady.values.toList(); onReady.clear()
            waiting.forEach { it() }
            return
        }
        ready = true
        e.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) = notifyFinished(utteranceId)
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = notifyFinished(utteranceId)
            override fun onError(utteranceId: String?, errorCode: Int) = notifyFinished(utteranceId)
        })
        vietnameseAvailable = try { e.isLanguageAvailable(VIETNAMESE) >= TextToSpeech.LANG_AVAILABLE } catch (_: Throwable) { null }
        val waiting = onReady.values.toList(); onReady.clear()
        waiting.forEach { it() }
    }

    private fun notifyFinished(utteranceId: String?) {
        mainHandler.post { onFinished.values.toList().forEach { it(utteranceId) } }
    }

    fun isReady(): Boolean = ready && engine != null

    /** Chạy [action] khi bộ đọc sẵn sàng. Mỗi màn hình chỉ giữ câu chờ mới nhất. */
    fun whenReady(context: Context, owner: Any, action: () -> Unit) {
        if (isReady()) { action(); return }
        onReady.remove(owner)
        onReady[owner] = action
        ensureStarted(context)
        // Máy không có bộ đọc nào: chạy luôn để màn hình không phải chờ mãi.
        if (engine == null) onReady.remove(owner)?.invoke()
    }

    fun speak(owner: Any, text: String, locale: Locale, rate: Float, pitch: Float, utteranceId: String): Boolean {
        val e = engine ?: return false
        if (!ready) return false
        return try {
            val langResult = e.setLanguage(locale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                if (locale.language == VIETNAMESE.language) vietnameseAvailable = false
                return false
            }
            e.setSpeechRate(rate)
            e.setPitch(pitch)
            currentOwner = owner
            val ok = e.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId) == TextToSpeech.SUCCESS
            if (!ok) shutdown() // Dịch vụ đọc đã bị hệ thống tắt: lần gọi sau sẽ khởi động lại.
            ok
        } catch (_: Throwable) { shutdown(); false }
    }

    /** Chỉ dừng khi chính màn hình này đang đọc, để màn hình cũ đóng lại không cắt lời màn hình mới. */
    fun stop(owner: Any) {
        onReady.remove(owner)
        if (currentOwner !== owner) return
        currentOwner = null
        try { engine?.stop() } catch (_: Throwable) {}
    }

    private fun shutdown() {
        generation++
        ready = false
        currentOwner = null
        try { engine?.stop(); engine?.shutdown() } catch (_: Throwable) {}
        engine = null
    }

    val VIETNAMESE: Locale = Locale("vi", "VN")
}
