package com.linguaflow.app.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.linguaflow.app.core.profile.ProfileManager
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * LinguaFlow Kids v8.1 — Melodic Sing-Along Engine:
 * - Plays authentic, upbeat Music-Box / Xylophone + Bass accompaniment for each nursery rhyme
 *   simultaneously via AudioTrack while singing short rhythmic phrases with melodic pitch contours
 *   (0.92f .. 1.32f) so it sounds bright, bouncy, and musical rather than flat monotone reading!
 * - Synchronizes exact word-by-word karaoke highlights via UtteranceProgressListener.onRangeStart().
 */
class KidsSingEngine(context: Context) : TextToSpeech.OnInitListener {

    data class SingPhrase(
        val textEn: String,
        val fullLineEn: String,
        val fullLineVi: String,
        val charOffsetInLine: Int,
        val pitchFactor: Float,
        val melodyMidi: IntArray
    )

    private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false
    @Volatile private var singing = false
    private var slowMode = false
    private var phrases: List<SingPhrase> = emptyList()
    private var phraseIdx = 0

    private val sessionGen = AtomicInteger(0)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val musicExecutor = Executors.newSingleThreadExecutor()
    @Volatile private var activeTrack: AudioTrack? = null

    private var onWordRangeChanged: ((lineEn: String, lineVi: String, hlStart: Int, hlEnd: Int, progressPct: Int) -> Unit)? = null
    private var onBeatPulse: ((beatStep: Int) -> Unit)? = null
    private var onSongFinished: (() -> Unit)? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (_: Throwable) {}
    }

    override fun onInit(status: Int) {
        ttsReady = (status == TextToSpeech.SUCCESS)
        if (ttsReady) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    val uid = utteranceId ?: return
                    if (!uid.startsWith("sing_")) return
                    mainHandler.post {
                        if (!singing) return@post
                        val p = phrases.getOrNull(phraseIdx) ?: return@post
                        val absStart = (p.charOffsetInLine + start).coerceIn(0, p.fullLineEn.length)
                        val absEnd = (p.charOffsetInLine + end).coerceIn(absStart, p.fullLineEn.length)
                        val pct = (((phraseIdx + (start.toFloat() / p.textEn.length.coerceAtLeast(1))) / phrases.size.coerceAtLeast(1)) * 100f)
                            .toInt().coerceIn(2, 99)
                        onWordRangeChanged?.invoke(p.fullLineEn, p.fullLineVi, absStart, absEnd, pct)
                    }
                }

                override fun onDone(utteranceId: String?) {
                    val uid = utteranceId ?: return
                    if (!uid.startsWith("sing_")) return
                    mainHandler.post {
                        if (!singing) return@post
                        advanceToNextPhrase()
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post {
                        if (singing) advanceToNextPhrase()
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    mainHandler.post {
                        if (singing) advanceToNextPhrase()
                    }
                }
            })
        }
    }

    fun startSong(
        songPhrases: List<SingPhrase>,
        slow: Boolean,
        onRange: (lineEn: String, lineVi: String, hlStart: Int, hlEnd: Int, progressPct: Int) -> Unit,
        onBeat: (beatStep: Int) -> Unit,
        onComplete: () -> Unit
    ) {
        stop()
        if (songPhrases.isEmpty()) return
        phrases = songPhrases
        slowMode = slow
        phraseIdx = 0
        singing = true
        onWordRangeChanged = onRange
        onBeatPulse = onBeat
        onSongFinished = onComplete

        val gen = sessionGen.incrementAndGet()
        startAccompanimentLoop(gen, songPhrases, slow)
        singCurrentPhrase(gen)
    }

    fun stop() {
        singing = false
        sessionGen.incrementAndGet()
        mainHandler.removeCallbacksAndMessages(null)
        try { tts?.stop() } catch (_: Throwable) {}
        val tr = activeTrack
        activeTrack = null
        try { tr?.pause(); tr?.flush(); tr?.stop(); tr?.release() } catch (_: Throwable) {}
    }

    fun release() {
        stop()
        try { tts?.shutdown(); tts = null } catch (_: Throwable) {}
        try { musicExecutor.shutdownNow() } catch (_: Throwable) {}
    }

    private fun advanceToNextPhrase() {
        val gen = sessionGen.get()
        phraseIdx++
        if (phraseIdx >= phrases.size) {
            val last = phrases.lastOrNull()
            if (last != null) {
                onWordRangeChanged?.invoke(last.fullLineEn, last.fullLineVi, 0, last.fullLineEn.length, 100)
            }
            stop()
            onSongFinished?.invoke()
            return
        }
        mainHandler.postDelayed({
            if (singing && sessionGen.get() == gen) {
                singCurrentPhrase(gen)
            }
        }, if (slowMode) 180L else 110L)
    }

    private fun singCurrentPhrase(gen: Int) {
        if (!singing || sessionGen.get() != gen) return
        val p = phrases.getOrNull(phraseIdx) ?: return

        // Highlight first word of phrase immediately
        val firstSpace = p.textEn.indexOf(' ')
        val firstEnd = p.charOffsetInLine + (if (firstSpace > 0) firstSpace else p.textEn.length)
        val basePct = ((phraseIdx.toFloat() / phrases.size.coerceAtLeast(1)) * 100f).toInt().coerceIn(2, 98)
        onWordRangeChanged?.invoke(p.fullLineEn, p.fullLineVi, p.charOffsetInLine, firstEnd.coerceAtMost(p.fullLineEn.length), basePct)

        val engine = tts
        if (engine == null || !ttsReady) {
            // Graceful fallback timer synchronized with melody if TTS is unavailable
            val fallbackMs = if (slowMode) 2200L else 1550L
            mainHandler.postDelayed({
                if (singing && sessionGen.get() == gen) advanceToNextPhrase()
            }, fallbackMs)
            return
        }

        try {
            val prof = ProfileManager.getActiveProfile()
            engine.language = if (prof.accentUk) Locale.UK else Locale.US
            // Lively musical pitch modulation & upbeat singing cadence!
            val melodicPitch = p.pitchFactor.coerceIn(0.85f, 1.42f)
            val rate = if (slowMode) 0.72f else 1.06f
            engine.setPitch(melodicPitch)
            engine.setSpeechRate(rate)

            val uid = "sing_${gen}_$phraseIdx"
            val params = Bundle()
            engine.speak(p.textEn, TextToSpeech.QUEUE_FLUSH, params, uid)

            // Safety timeout guard in case an OEM TTS skips onDone
            val safetyMs = ((p.textEn.length * 115f / rate).toLong() + 1900L).coerceIn(2200L, 6500L)
            mainHandler.postDelayed({
                if (singing && sessionGen.get() == gen && phrases.getOrNull(phraseIdx) == p) {
                    advanceToNextPhrase()
                }
            }, safetyMs)
        } catch (_: Throwable) {
            mainHandler.postDelayed({
                if (singing && sessionGen.get() == gen) advanceToNextPhrase()
            }, 1600L)
        }
    }

    /**
     * Synthesizes a bright, cheerful Music-Box + Xylophone + Warm Bass accompaniment loop
     * using the exact melody MIDI notes of the active nursery rhyme!
     */
    private fun startAccompanimentLoop(gen: Int, songPhrases: List<SingPhrase>, slow: Boolean) {
        if (!ProfileManager.soundEnabled) return
        musicExecutor.execute {
            val sampleRate = 22050
            val noteDurSec = if (slow) 0.44 else 0.31
            val allNotes = songPhrases.flatMap { it.melodyMidi.toList() }.ifEmpty { listOf(60, 64, 67, 72) }
            val samplesPerNote = (noteDurSec * sampleRate).toInt()
            val totalSamples = allNotes.size * samplesPerNote
            val pcm = ShortArray(totalSamples)

            for ((idx, midi) in allNotes.withIndex()) {
                val freq = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
                val bassFreq = freq * 0.5 // warm octave-lower accompaniment
                val startSample = idx * samplesPerNote
                for (i in 0 until samplesPerNote) {
                    val t = i.toDouble() / sampleRate
                    // Bright xylophone/music-box bell envelope
                    val env = (1.0 - exp(-t * 95.0)) * exp(-t * 5.2)
                    val bell = sin(2.0 * PI * freq * t) +
                        0.32 * sin(4.0 * PI * freq * t) +
                        0.12 * sin(6.0 * PI * freq * t)
                    // Gentle rhythmic bass pluck on even beats
                    val bass = if (idx % 2 == 0) {
                        val bEnv = (1.0 - exp(-t * 60.0)) * exp(-t * 4.0)
                        0.45 * sin(2.0 * PI * bassFreq * t) * bEnv
                    } else 0.0
                    // Light shaker/triangle sparkle on off-beats
                    val sparkle = if (idx % 2 == 1 && t < 0.045) {
                        0.14 * sin(2.0 * PI * 2637.0 * t) * exp(-t * 70.0)
                    } else 0.0

                    val mixed = (bell * env * 0.16) + (bass * 0.12) + sparkle
                    pcm[startSample + i] = (mixed.coerceIn(-0.85, 0.85) * Short.MAX_VALUE).toInt().toShort()
                }
            }

            if (!singing || sessionGen.get() != gen) return@execute

            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    track.setLoopPoints(0, pcm.size, -1)
                }
                activeTrack = track
                track.play()

                var beat = 0
                val beatMs = (noteDurSec * 1000.0).toLong()
                while (singing && sessionGen.get() == gen) {
                    val b = beat++
                    mainHandler.post {
                        if (singing && sessionGen.get() == gen) onBeatPulse?.invoke(b)
                    }
                    Thread.sleep(beatMs)
                }
            } catch (_: Throwable) {
            } finally {
                try { track?.pause(); track?.flush(); track?.stop(); track?.release() } catch (_: Throwable) {}
                if (activeTrack === track) activeTrack = null
            }
        }
    }
}
