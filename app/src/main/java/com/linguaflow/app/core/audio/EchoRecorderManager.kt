package com.linguaflow.app.core.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

object EchoRecorderManager {
    private const val SAMPLE_RATE = 16000
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    @Volatile private var recording = false
    private var lastPcm: ByteArray? = null

    fun hasRecording(): Boolean = (lastPcm?.size ?: 0) > 1000

    @SuppressLint("MissingPermission")
    fun record3Seconds(onStart: () -> Unit, onFinished: (Boolean) -> Unit) {
        if (recording) return
        recording = true; mainHandler.post(onStart)
        executor.execute {
            var recorder: AudioRecord? = null
            try {
                val minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
                recorder = AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2)
                if (recorder.state != AudioRecord.STATE_INITIALIZED) { recording = false; mainHandler.post { onFinished(false) }; return@execute }
                val out = ByteArrayOutputStream(); val buf = ByteArray(2048)
                recorder.startRecording()
                val deadline = System.currentTimeMillis() + 3000L
                while (recording && System.currentTimeMillis() < deadline) {
                    val n = recorder.read(buf, 0, buf.size)
                    if (n > 0) out.write(buf, 0, n)
                }
                val cancelled = !recording
                recorder.stop(); recording = false
                if (!cancelled) lastPcm = out.toByteArray()
                mainHandler.post { onFinished(!cancelled && hasRecording()) }
            } catch (_: Throwable) {
                recording = false; mainHandler.post { onFinished(false) }
            } finally { try { recorder?.release() } catch (_: Throwable) {} }
        }
    }

    /** Dừng thu khi bé rời màn hình, không để micro chạy ngầm. */
    fun cancel() { recording = false }

    fun playLastRecording(onDone: () -> Unit = {}) = playInternal(SAMPLE_RATE, onDone)

    /** Plays the child's recorded voice back in a cute, bouncy high-pitched Robot Lingua voice! */
    fun playLastRecordingRobotPitch(onDone: () -> Unit = {}) = playInternal((SAMPLE_RATE * 1.26f).toInt(), onDone)

    private fun playInternal(playbackRate: Int, onDone: () -> Unit) {
        val data = lastPcm ?: run { mainHandler.post(onDone); return }
        executor.execute {
            try {
                val minBuf = AudioTrack.getMinBufferSize(playbackRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(playbackRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(maxOf(minBuf, data.size))
                    .setTransferMode(AudioTrack.MODE_STATIC).build()
                track.write(data, 0, data.size); track.play()
                Thread.sleep((data.size * 1000L) / (playbackRate * 2L) + 120L)
                track.stop(); track.release()
            } catch (_: Throwable) {}
            mainHandler.post(onDone)
        }
    }
}
