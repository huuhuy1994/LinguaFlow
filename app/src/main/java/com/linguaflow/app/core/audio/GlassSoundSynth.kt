package com.linguaflow.app.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import com.linguaflow.app.core.profile.ProfileManager
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

object GlassSoundSynth {
    enum class Kind { CORRECT, WRONG, POP, TICK, BADGE, LEVEL_UP, FANFARE }

    private const val SAMPLE_RATE = 22050
    private val executor = Executors.newSingleThreadExecutor()
    private val playSeq = AtomicLong(0L)
    @Volatile private var lastPlayMs = 0L

    fun play(kind: Kind, combo: Int = 1) {
        if (!ProfileManager.soundEnabled) return
        val now = SystemClock.uptimeMillis()
        // Prevent sound flood on rapid tapping while always allowing major celebration sounds
        if (kind == Kind.TICK && now - lastPlayMs < 75L) return
        lastPlayMs = now
        val mySeq = playSeq.incrementAndGet()

        executor.execute {
            // Drop stale queued effects if a newer sound was already triggered
            if (mySeq != playSeq.get() && kind != Kind.FANFARE && kind != Kind.LEVEL_UP) return@execute
            var track: AudioTrack? = null
            try {
                val samples = synthesize(kind, combo)
                val minBuf = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
                track = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(SAMPLE_RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(maxOf(minBuf, samples.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                val durMs = (samples.size * 1000L / SAMPLE_RATE) + 25L
                var elapsed = 0L
                while (elapsed < durMs) {
                    if (mySeq != playSeq.get() && kind != Kind.FANFARE && kind != Kind.LEVEL_UP) break
                    val step = minOf(30L, durMs - elapsed)
                    Thread.sleep(step)
                    elapsed += step
                }
            } catch (_: Throwable) {
            } finally {
                try { track?.stop() } catch (_: Throwable) {}
                try { track?.release() } catch (_: Throwable) {}
            }
        }
    }

    private fun synthesize(kind: Kind, combo: Int): ShortArray = when (kind) {
        Kind.TICK -> toneSeq(listOf(Triple(1180.0, 0.0, 0.045)), 0.22)
        Kind.POP -> chirp(580.0, 1080.0, 0.11, 0.30)
        Kind.WRONG -> toneSeq(listOf(Triple(320.0, 0.0, 0.14), Triple(240.0, 0.12, 0.22)), 0.26)
        Kind.CORRECT -> {
            val mult = 2.0.pow((combo.coerceIn(1, 6) - 1) * 2.0 / 12.0)
            toneSeq(listOf(Triple(523.25 * mult, 0.0, 0.12), Triple(659.25 * mult, 0.07, 0.12), Triple(783.99 * mult, 0.14, 0.24)), 0.26)
        }
        Kind.BADGE -> toneSeq(listOf(Triple(1046.5, 0.0, 0.11), Triple(1318.5, 0.08, 0.11), Triple(1568.0, 0.16, 0.28)), 0.24)
        Kind.LEVEL_UP, Kind.FANFARE -> toneSeq(listOf(Triple(523.25, 0.0, 0.12), Triple(659.25, 0.09, 0.12), Triple(783.99, 0.18, 0.12), Triple(1046.5, 0.27, 0.34)), 0.28)
    }

    private fun toneSeq(notes: List<Triple<Double, Double, Double>>, vol: Double): ShortArray {
        val len = ((notes.maxOf { it.second + it.third } + 0.03) * SAMPLE_RATE).toInt()
        val buf = DoubleArray(len)
        for ((freq, startSec, durSec) in notes) {
            val s0 = (startSec * SAMPLE_RATE).toInt()
            val n = (durSec * SAMPLE_RATE).toInt()
            for (i in 0 until n) {
                val idx = s0 + i
                if (idx >= len) break
                val t = i.toDouble() / SAMPLE_RATE
                val env = (1.0 - exp(-t * 90.0)) * exp(-t * (4.5 / durSec))
                buf[idx] += (sin(2.0 * PI * freq * t) + 0.25 * sin(4.0 * PI * freq * t)) * env * vol
            }
        }
        return ShortArray(len) { i -> (buf[i].coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort() }
    }

    private fun chirp(fStart: Double, fEnd: Double, durSec: Double, vol: Double): ShortArray {
        val len = (durSec * SAMPLE_RATE).toInt()
        var phase = 0.0
        return ShortArray(len) { i ->
            val ratio = i.toDouble() / len
            phase += 2.0 * PI * (fStart + (fEnd - fStart) * ratio) / SAMPLE_RATE
            (sin(phase) * sin(PI * ratio) * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
