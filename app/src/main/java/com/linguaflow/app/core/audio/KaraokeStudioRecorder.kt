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
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.sqrt

/**
 * LinguaFlow Kids v9.1 — Full-Song Karaoke Studio Recorder:
 * - Records the child's voice for the ENTIRE duration of the song (up to 180 seconds, NOT capped at 3s!)
 *   while the background Beat plays simultaneously.
 * - Uses VOICE_COMMUNICATION + hardware AcousticEchoCanceler & NoiseSuppressor when available so the
 *   speaker beat doesn't drown out the child's singing.
 * - Measures real singing voice activity to provide encouraging, honest feedback and streams back the
 *   saved take smoothly alongside the Beat track!
 */
object KaraokeStudioRecorder {

    data class TakeSummary(
        val saved: Boolean,
        val durationSec: Int,
        val sangRatio: Float,
        val scorePoints: Int
    )

    private const val SAMPLE_RATE = 16000
    private const val MAX_RECORD_MS = 180_000L
    private const val DIR_NAME = "kid_song_takes"

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    @Volatile private var recording = false
    @Volatile private var playingBack = false
    @Volatile private var activePlaybackTrack: AudioTrack? = null

    private fun takeFile(context: Context, songId: String): File =
        File(File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }, "take_${songId}.pcm")

    fun hasSavedTake(context: Context, songId: String): Boolean {
        val f = takeFile(context, songId)
        return f.exists() && f.length() > SAMPLE_RATE
    }

    fun isRecording(): Boolean = recording
    fun isPlayingBack(): Boolean = playingBack

    @SuppressLint("MissingPermission")
    fun startFullSongRecording(
        context: Context,
        songId: String,
        onLevel: (Float) -> Unit,
        onStopped: (TakeSummary) -> Unit
    ) {
        stopAll()
        recording = true
        val outFile = takeFile(context, songId)

        executor.execute {
            var recorder: AudioRecord? = null
            var aec: AcousticEchoCanceler? = null
            var ns: NoiseSuppressor? = null
            var totalBytes = 0L
            var activeChunks = 0
            var totalChunks = 0
            val startMs = System.currentTimeMillis()

            try {
                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val rec: AudioRecord = try {
                    AudioRecord(
                        MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                        SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2
                    )
                } catch (_: Throwable) {
                    AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2
                    )
                }
                recorder = rec

                if (rec.state != AudioRecord.STATE_INITIALIZED) {
                    recording = false
                    mainHandler.post { onStopped(TakeSummary(false, 0, 0f, 0)) }
                    return@execute
                }

                try {
                    if (AcousticEchoCanceler.isAvailable()) {
                        aec = AcousticEchoCanceler.create(rec.audioSessionId)?.apply { enabled = true }
                    }
                    if (NoiseSuppressor.isAvailable()) {
                        ns = NoiseSuppressor.create(rec.audioSessionId)?.apply { enabled = true }
                    }
                } catch (_: Throwable) {}

                val tmp = File(outFile.parentFile, "${outFile.name}.tmp")
                val buf = ByteArray(2048)
                rec.startRecording()

                BufferedOutputStream(FileOutputStream(tmp)).use { bos ->
                    while (recording && (System.currentTimeMillis() - startMs) < MAX_RECORD_MS) {
                        val n = rec.read(buf, 0, buf.size)
                        if (n > 0) {
                            bos.write(buf, 0, n)
                            totalBytes += n
                            var sumSq = 0.0
                            var i = 0
                            while (i + 1 < n) {
                                val s = ((buf[i + 1].toInt() shl 8) or (buf[i].toInt() and 0xFF)).toShort().toDouble() / 32768.0
                                sumSq += s * s
                                i += 2
                            }
                            val rms = sqrt(sumSq / maxOf(1, n / 2)).toFloat()
                            totalChunks++
                            if (rms > 0.022f) activeChunks++
                            val level = (rms * 4.5f).coerceIn(0f, 1f)
                            mainHandler.post { if (recording) onLevel(level) }
                        }
                    }
                    bos.flush()
                }
                try { rec.stop() } catch (_: Throwable) {}

                val durSec = ((totalBytes / (SAMPLE_RATE * 2L))).toInt().coerceAtLeast(0)
                val ratio = if (totalChunks > 0) activeChunks.toFloat() / totalChunks.toFloat() else 0f
                val ok = tmp.exists() && totalBytes > SAMPLE_RATE
                if (ok) {
                    if (outFile.exists()) outFile.delete()
                    if (!tmp.renameTo(outFile)) {
                        tmp.copyTo(outFile, overwrite = true)
                        tmp.delete()
                    }
                } else {
                    try { tmp.delete() } catch (_: Throwable) {}
                }

                val pts = when {
                    !ok || durSec < 1 -> 0
                    ratio < 0.06f -> 75
                    else -> (88 + (ratio * 14f).toInt()).coerceIn(88, 100)
                }
                recording = false
                mainHandler.post { onStopped(TakeSummary(ok, durSec, ratio, pts)) }
            } catch (_: Throwable) {
                recording = false
                mainHandler.post { onStopped(TakeSummary(false, 0, 0f, 0)) }
            } finally {
                try { aec?.release() } catch (_: Throwable) {}
                try { ns?.release() } catch (_: Throwable) {}
                try { recorder?.release() } catch (_: Throwable) {}
            }
        }
    }

    fun stopRecording() {
        recording = false
    }

    fun playSavedTake(context: Context, songId: String, onDone: () -> Unit) {
        stopPlayback()
        val f = takeFile(context, songId)
        if (!f.exists() || f.length() < 1024L) {
            mainHandler.post(onDone)
            return
        }
        playingBack = true
        executor.execute {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)
                val builtTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track = builtTrack
                activePlaybackTrack = builtTrack
                builtTrack.play()

                val buf = ByteArray(4096)
                BufferedInputStream(FileInputStream(f)).use { bis ->
                    while (playingBack) {
                        val n = bis.read(buf)
                        if (n <= 0) break
                        var i = 0
                        while (i + 1 < n) {
                            val s = ((buf[i + 1].toInt() shl 8) or (buf[i].toInt() and 0xFF)).toShort().toInt()
                            val boosted = (s * 1.25f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            buf[i] = (boosted and 0xFF).toByte()
                            buf[i + 1] = ((boosted shr 8) and 0xFF).toByte()
                            i += 2
                        }
                        builtTrack.write(buf, 0, n)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                playingBack = false
                try { track?.stop(); track?.release() } catch (_: Throwable) {}
                if (activePlaybackTrack === track) activePlaybackTrack = null
                mainHandler.post(onDone)
            }
        }
    }

    fun stopPlayback() {
        playingBack = false
        val tr = activePlaybackTrack
        activePlaybackTrack = null
        try { tr?.pause(); tr?.flush(); tr?.stop(); tr?.release() } catch (_: Throwable) {}
    }

    fun stopAll() {
        stopRecording()
        stopPlayback()
    }
}
