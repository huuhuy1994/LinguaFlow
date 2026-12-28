package com.linguaflow.app.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/**
 * Phát trọn một file nhạc. Cả bài chỉ mở loa một lần, nên không còn khoảng lặng giữa các câu như các bản trước 9.4.
 * Mọi hàm gọi từ luồng chính.
 */
class SongPlayer(context: Context) {

    /** Nơi lấy nhạc: file trong bộ cài hoặc file bố mẹ nạp. */
    sealed class Source {
        data class Asset(val path: String) : Source()
        data class LocalFile(val path: String) : Source()
    }

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private var onTick: ((Int) -> Unit)? = null
    private var onEnd: (() -> Unit)? = null
    private var onInterrupted: (() -> Unit)? = null
    private var speed = 1f
    private var stopAtMs = Int.MAX_VALUE
    private val clock = SongClock()

    var isPlaying = false
        private set
    val isLoaded: Boolean get() = player != null

    /**
     * Mở bài và phát từ [fromMs]. Trả về false nếu máy không mở được file.
     * [untilMs] dùng khi chỉ nghe một câu. [interrupted] được gọi khi có cuộc gọi hoặc ứng dụng khác phát tiếng.
     */
    fun play(
        source: Source,
        fromMs: Int = 0,
        untilMs: Int = Int.MAX_VALUE,
        slow: Boolean = false,
        volume: Float = 1f,
        tick: (posMs: Int) -> Unit,
        interrupted: () -> Unit = {},
        ended: () -> Unit
    ): Boolean {
        stop()
        val mp = MediaPlayer()
        return try {
            mp.setAudioAttributes(ATTRIBUTES)
            when (source) {
                is Source.Asset -> appContext.assets.openFd(source.path).use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                is Source.LocalFile -> mp.setDataSource(source.path)
            }
            mp.setOnCompletionListener { if (player === mp) finish() }
            mp.setOnErrorListener { _, _, _ -> if (player === mp) finish(); true }
            mp.prepare()
            mp.setVolume(volume, volume)
            player = mp
            onTick = tick; onEnd = ended; onInterrupted = interrupted
            speed = if (slow) SLOW_SPEED else 1f
            stopAtMs = untilMs
            if (fromMs > 0) mp.seekTo(fromMs.toLong(), MediaPlayer.SEEK_CLOSEST)
            clock.reset(fromMs)
            requestFocus()
            startNow(mp)
            true
        } catch (_: Exception) {
            player = null
            try { mp.release() } catch (_: Exception) {}
            clearCallbacks()
            false
        }
    }

    private fun startNow(mp: MediaPlayer) {
        mp.start()
        // Đặt tốc độ sau khi phát: một số máy tự phát ngay khi đổi tốc độ lúc chưa bắt đầu
        if (speed != 1f) try { mp.playbackParams = mp.playbackParams.setSpeed(speed).setPitch(1f) } catch (_: Exception) { speed = 1f }
        isPlaying = true
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    fun pause() {
        val mp = player ?: return
        if (!isPlaying) return
        isPlaying = false
        handler.removeCallbacks(ticker)
        try { mp.pause() } catch (_: Exception) {}
    }

    fun resume() {
        val mp = player ?: return
        if (isPlaying) return
        try {
            clock.reset(mp.currentPosition)
            requestFocus()
            startNow(mp)
        } catch (_: Exception) { finish() }
    }

    fun seekTo(ms: Int) {
        val mp = player ?: return
        try {
            mp.seekTo(ms.coerceAtLeast(0).toLong(), MediaPlayer.SEEK_CLOSEST)
            clock.reset(ms.coerceAtLeast(0))
            onTick?.invoke(ms.coerceAtLeast(0))
        } catch (_: Exception) {}
    }

    fun setSlow(slow: Boolean) {
        speed = if (slow) SLOW_SPEED else 1f
        val mp = player ?: return
        // Đổi tốc độ lúc đang tạm dừng sẽ làm nhạc tự chạy lại, nên để lần phát tiếp theo áp dụng
        if (isPlaying) try { mp.playbackParams = mp.playbackParams.setSpeed(speed).setPitch(1f) } catch (_: Exception) { speed = 1f }
    }

    /** Vị trí nhạc hiện tại, đã làm mượt. */
    fun positionMs(): Int {
        val mp = player ?: return 0
        val raw = try { mp.currentPosition } catch (_: Exception) { return clock.last }
        return if (isPlaying) clock.update(raw, SystemClock.elapsedRealtime(), speed) else raw
    }

    fun durationMs(): Int = try { player?.duration ?: 0 } catch (_: Exception) { 0 }

    fun stop() {
        isPlaying = false
        handler.removeCallbacks(ticker)
        clearCallbacks()
        val mp = player
        player = null
        abandonFocus()
        try { mp?.setOnCompletionListener(null); mp?.release() } catch (_: Exception) {}
    }

    private fun finish() {
        val done = onEnd
        stop()
        done?.invoke()
    }

    private fun clearCallbacks() { onTick = null; onEnd = null; onInterrupted = null }

    private val ticker = object : Runnable {
        override fun run() {
            if (!isPlaying || player == null) return
            val pos = positionMs()
            onTick?.invoke(pos)
            if (pos >= stopAtMs) { finish(); return }
            if (isPlaying) handler.postDelayed(this, TICK_MS)
        }
    }

    private fun requestFocus() {
        val am = audioManager ?: return
        if (focus != null) return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(ATTRIBUTES)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener({ change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                    val told = onInterrupted
                    pause()
                    abandonFocus() // để lần bấm phát tiếp theo xin lại quyền phát tiếng
                    told?.invoke()
                }
            }, handler)
            .build()
        focus = request
        try { am.requestAudioFocus(request) } catch (_: Exception) {}
    }

    private fun abandonFocus() {
        val request = focus ?: return
        focus = null
        try { audioManager?.abandonAudioFocusRequest(request) } catch (_: Exception) {}
    }

    companion object {
        const val SLOW_SPEED = 0.8f
        private const val TICK_MS = 33L
        private val ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
    }
}

/**
 * Nhiều máy chỉ cập nhật vị trí nhạc vài lần mỗi giây, làm chữ sáng bị giật. Đồng hồ này tự tính tiếp giữa hai lần
 * cập nhật và không bao giờ chạy lùi, trừ khi nhạc thật sự được tua.
 */
class SongClock {
    var last = 0
        private set
    private var anchorPos = 0
    private var anchorTime = 0L
    private var lastRaw = -1
    private var justMoved = false
    private var settleUntil = 0L

    /** Gọi khi bắt đầu phát hoặc tua tới [posMs]. */
    fun reset(posMs: Int) { last = posMs; lastRaw = -1; anchorPos = posMs; anchorTime = 0L; justMoved = true }

    fun update(raw: Int, nowMs: Long, speed: Float): Int {
        if (justMoved) { justMoved = false; settleUntil = nowMs + SETTLE_MS }
        // Ngay sau khi tua, máy còn báo vị trí cũ trong chốc lát
        if (nowMs < settleUntil && kotlin.math.abs(raw - last) > JITTER_MS) return last
        if (raw != lastRaw) { lastRaw = raw; anchorPos = raw; anchorTime = nowMs }
        val ahead = ((nowMs - anchorTime) * speed).toInt().coerceIn(0, MAX_GUESS_MS)
        val guess = anchorPos + ahead
        // Lùi một chút là do máy báo chậm: đứng yên chờ. Lùi nhiều là do tua.
        last = if (guess < last && last - guess < JITTER_MS) last else guess
        return last
    }

    private companion object { const val MAX_GUESS_MS = 400; const val JITTER_MS = 350; const val SETTLE_MS = 700L }
}
