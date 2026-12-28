package com.linguaflow.app.core.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.linguaflow.app.core.data.SongBook
import com.linguaflow.app.core.data.SongLine
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.sqrt

/**
 * Thu giọng bé trong lúc nhạc nền đang phát, rồi phát lại khớp với nhạc.
 * Bản thu chỉ nằm trong máy, thu bài nào thì đè lên bản cũ của bài đó.
 */
object KaraokeStudioRecorder {

    /** [levels] là độ to của từng đoạn [CHUNK_MS], [songStartMs] là lúc nhạc bắt đầu tính từ đầu bản thu. */
    data class Take(val saved: Boolean, val levels: FloatArray, val songStartMs: Int, val slow: Boolean)

    const val CHUNK_MS = 64
    private const val SAMPLE_RATE = 16000
    private const val CHUNK_BYTES = SAMPLE_RATE * 2 * CHUNK_MS / 1000
    private const val MAX_RECORD_MS = 240_000L
    private const val DIR_NAME = "kid_song_takes"

    private val executor = Executors.newCachedThreadPool()
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    /** Mỗi lần thu hoặc phát là một phiên riêng. Dừng phiên cũ không ảnh hưởng tới phiên vừa mở. */
    private class Session { @Volatile var running = true; @Volatile var startedAt = 0L; @Volatile var songStartedAt = 0L }
    @Volatile private var recording: Session? = null
    @Volatile private var playback: Session? = null

    private fun dir(context: Context) = File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }
    private fun takeFile(context: Context, songId: String) = File(dir(context), "take_$songId.pcm")
    private fun infoFile(context: Context, songId: String) = File(dir(context), "take_$songId.json")

    fun hasSavedTake(context: Context, songId: String): Boolean = takeFile(context, songId).length() > SAMPLE_RATE

    /** Bản thu theo nhạc của bản cài cũ không khớp với nhạc bây giờ, nên chỉ phát lại riêng giọng bé. */
    fun matchesMusic(context: Context, songId: String): Boolean = info(context, songId)?.optInt("music", 1) == SongBook.MUSIC_VERSION

    /** Bản thu được hát ở tốc độ chậm thì nhạc nền lúc nghe lại cũng phải chậm. */
    fun wasSlow(context: Context, songId: String): Boolean = info(context, songId)?.optBoolean("slow") ?: false

    private fun info(context: Context, songId: String): JSONObject? = try {
        infoFile(context, songId).takeIf { it.exists() }?.let { JSONObject(it.readText()) }
    } catch (_: Exception) { null }

    /**
     * [onReady] được gọi khi micro đã thật sự thu, lúc đó mới nên bật nhạc. [onStopped] luôn được gọi đúng một lần.
     */
    @SuppressLint("MissingPermission")
    fun start(context: Context, songId: String, slow: Boolean, onReady: () -> Unit, onLevel: (Float) -> Unit, onStopped: (Take) -> Unit) {
        stopAll()
        val session = Session()
        recording = session
        val app = context.applicationContext
        executor.execute {
            val levels = ArrayList<Float>()
            val tmp = File(dir(app), "take_$songId.tmp")
            var recorder: AudioRecord? = null
            var echo: AcousticEchoCanceler? = null
            var noise: NoiseSuppressor? = null
            var saved = false
            try {
                recorder = openRecorder() ?: throw IllegalStateException("micro")
                try {
                    if (AcousticEchoCanceler.isAvailable()) echo = AcousticEchoCanceler.create(recorder.audioSessionId)?.apply { enabled = true }
                    if (NoiseSuppressor.isAvailable()) noise = NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true }
                } catch (_: Exception) {}
                recorder.startRecording()
                val buffer = ByteArray(CHUNK_BYTES)
                BufferedOutputStream(FileOutputStream(tmp)).use { out ->
                    while (session.running) {
                        if (session.startedAt > 0 && SystemClock.elapsedRealtime() - session.startedAt > MAX_RECORD_MS) break
                        var filled = 0
                        while (filled < buffer.size) {
                            val n = recorder.read(buffer, filled, buffer.size - filled)
                            if (n <= 0) throw IllegalStateException("micro $n")
                            filled += n
                        }
                        if (session.startedAt == 0L) {
                            session.startedAt = SystemClock.elapsedRealtime() - CHUNK_MS
                            mainHandler.post { if (session.running) onReady() }
                        }
                        out.write(buffer)
                        val level = rms(buffer)
                        levels.add(level)
                        mainHandler.post { if (session.running) onLevel((level * 5f).coerceIn(0f, 1f)) }
                    }
                }
                saved = session.songStartedAt > 0L && levels.size * CHUNK_MS > 1000
            } catch (_: Exception) {
                saved = false
            } finally {
                session.running = false
                try { recorder?.stop() } catch (_: Exception) {}
                try { echo?.release() } catch (_: Exception) {}
                try { noise?.release() } catch (_: Exception) {}
                try { recorder?.release() } catch (_: Exception) {}
            }
            val songStart = (session.songStartedAt - session.startedAt).toInt().coerceAtLeast(0)
            if (saved) saved = store(app, songId, tmp, songStart, slow, levels) else tmp.delete()
            val take = Take(saved, levels.toFloatArray(), songStart, slow)
            mainHandler.post { if (recording === session) recording = null; onStopped(take) }
        }
    }

    /** Gọi ngay khi nhạc nền bắt đầu kêu, để sau này phát lại khớp nhau. */
    fun markSongStarted() { recording?.let { if (it.songStartedAt == 0L) it.songStartedAt = SystemClock.elapsedRealtime() } }

    fun stopRecording() { recording?.running = false }

    @SuppressLint("MissingPermission")
    private fun openRecorder(): AudioRecord? {
        val size = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(CHUNK_BYTES * 2) * 2
        for (source in intArrayOf(MediaRecorder.AudioSource.VOICE_COMMUNICATION, MediaRecorder.AudioSource.MIC)) {
            val r = try { AudioRecord(source, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size) } catch (_: Exception) { continue }
            if (r.state == AudioRecord.STATE_INITIALIZED) return r
            r.release()
        }
        return null
    }

    private fun store(context: Context, songId: String, tmp: File, songStart: Int, slow: Boolean, levels: List<Float>): Boolean = try {
        val target = takeFile(context, songId)
        target.delete()
        if (!tmp.renameTo(target)) { tmp.copyTo(target, overwrite = true); tmp.delete() }
        infoFile(context, songId).writeText(JSONObject().put("songStartMs", songStart).put("slow", slow).put("music", SongBook.MUSIC_VERSION).put("gain", playbackGain(levels).toDouble()).toString())
        true
    } catch (_: Exception) { tmp.delete(); false }

    /**
     * Phát lại giọng bé từ đúng chỗ ứng với [songPosMs] của bài hát. Nhạc nền do màn hình tự phát song song.
     */
    fun playTake(context: Context, songId: String, songPosMs: Int, onDone: () -> Unit) {
        stopPlayback()
        val file = takeFile(context, songId)
        if (file.length() < SAMPLE_RATE) { mainHandler.post(onDone); return }
        val info = info(context, songId)
        val speed = if (info?.optBoolean("slow") == true) SongPlayer.SLOW_SPEED else 1f
        val skipMs = (info?.optInt("songStartMs") ?: 0) + (songPosMs / speed).toInt()
        val gain = (info?.optDouble("gain", DEFAULT_GAIN) ?: DEFAULT_GAIN).toFloat()
        val session = Session()
        playback = session
        executor.execute {
            var track: AudioTrack? = null
            try {
                val min = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(CHUNK_BYTES)
                track = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(SAMPLE_RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(min * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track.play()
                file.inputStream().buffered().use { input ->
                    var toSkip = skipMs.toLong() * SAMPLE_RATE * 2 / 1000
                    while (toSkip > 0) { val n = input.skip(toSkip); if (n <= 0) break; toSkip -= n }
                    val buffer = ByteArray(CHUNK_BYTES)
                    while (session.running) {
                        val n = input.read(buffer)
                        if (n <= 0) break
                        amplify(buffer, n, gain)
                        if (track.write(buffer, 0, n) < 0) break
                    }
                }
            } catch (_: Exception) {
            } finally {
                try { if (!session.running) { track?.pause(); track?.flush() } else track?.stop() } catch (_: Exception) {}
                try { track?.release() } catch (_: Exception) {}
                mainHandler.post { if (playback === session) { playback = null; if (session.running) onDone() } }
            }
        }
    }

    fun stopPlayback() { playback?.running = false; playback = null }

    fun stopAll() { stopRecording(); stopPlayback() }

    private const val DEFAULT_GAIN = 1.25

    /** Trẻ nhỏ hát khá khẽ: tăng tiếng cho vừa nghe, nhưng không quá 4 lần để không làm to cả tiếng ồn. */
    internal fun playbackGain(levels: List<Float>): Float {
        if (levels.isEmpty()) return DEFAULT_GAIN.toFloat()
        val loud = levels.sorted()[(levels.size * 9 / 10).coerceAtMost(levels.size - 1)]
        return (0.16f / loud.coerceAtLeast(0.001f)).coerceIn(1f, 4f)
    }

    private fun rms(pcm: ByteArray): Float {
        var sum = 0.0
        for (i in 0 until pcm.size - 1 step 2) { val s = sample(pcm, i) / 32768.0; sum += s * s }
        return sqrt(sum / (pcm.size / 2)).toFloat()
    }

    private fun sample(pcm: ByteArray, i: Int): Int = ((pcm[i + 1].toInt() shl 8) or (pcm[i].toInt() and 0xFF)).toShort().toInt()

    private fun amplify(pcm: ByteArray, length: Int, gain: Float) {
        for (i in 0 until length - 1 step 2) {
            val v = (sample(pcm, i) * gain).toInt().coerceIn(-32768, 32767)
            pcm[i] = v.toByte()
            pcm[i + 1] = (v shr 8).toByte()
        }
    }

    /**
     * Đếm số câu bé có hát theo: trong khoảng thời gian của câu, ít nhất một phần ba thời gian có tiếng rõ hơn nền.
     * Đây không phải chấm cao độ, chỉ ghi nhận bé có mở miệng hát.
     */
    fun sungLines(take: Take, lines: List<SongLine>): Int {
        if (take.levels.isEmpty()) return 0
        val quiet = take.levels.sorted()[take.levels.size / 5]
        val threshold = (quiet * 2.2f).coerceIn(0.012f, 0.06f)
        val speed = if (take.slow) SongPlayer.SLOW_SPEED else 1f
        return lines.count { line ->
            val from = ((take.songStartMs + line.startMs / speed) / CHUNK_MS).toInt()
            val to = ((take.songStartMs + line.endMs / speed) / CHUNK_MS).toInt()
            // Bé dừng giữa câu thì phần chưa thu vẫn tính vào độ dài câu
            to > from && (from until minOf(to, take.levels.size)).count { take.levels[it] > threshold } * 3 >= to - from
        }
    }
}
