package com.linguaflow.app.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.linguaflow.app.core.profile.ProfileManager
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * LinguaFlow Kids v8.3 — True Pitch-Locked Singing Mode Engine:
 * - Synthesizes each lyric phrase via TTS to WAV, runs PitchLockedVocalVocoder (TD-PSOLA Auto-Tune)
 *   to lock every sung vowel onto the exact MIDI melody notes with 5.2 Hz vibrato & sustained half-notes,
 *   then mixes the tuned singing voice + Xylophone + Piano/Ukulele Chords + Warm Bass + Light Shaker
 *   into ONE single unified AudioTrack per musical bar -> ZERO ms voice-vs-music drift!
 * - Automatically falls back cleanly to bar-locked live TTS if an OEM TTS cannot write WAV files.
 */
class KidsSingEngine(context: Context) : TextToSpeech.OnInitListener {

    data class SingPhrase(
        val textEn: String,
        val fullLineEn: String,
        val fullLineVi: String,
        val charOffsetInLine: Int,
        val pitchFactor: Float,
        val melodyMidi: IntArray,
        val noteBeats: IntArray = IntArray(melodyMidi.size) { 1 },
        val chordMidi: IntArray = intArrayOf(48, 52, 55)
    ) {
        val totalBeats: Int get() = noteBeats.sum().coerceAtLeast(1)
    }

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false
    @Volatile private var singing = false
    private var slowMode = false
    private var phrases: List<SingPhrase> = emptyList()
    private var phraseIdx = 0

    private val sessionGen = AtomicInteger(0)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val synthExecutor = Executors.newSingleThreadExecutor()
    private val synthLatches = ConcurrentHashMap<String, CountDownLatch>()
    @Volatile private var activeTrack: AudioTrack? = null

    private var onWordRangeChanged: ((lineEn: String, lineVi: String, hlStart: Int, hlEnd: Int, progressPct: Int) -> Unit)? = null
    private var onBeatPulse: ((beatStep: Int) -> Unit)? = null
    private var onSongFinished: (() -> Unit)? = null

    init {
        try {
            tts = TextToSpeech(appContext, this)
        } catch (_: Throwable) {}
    }

    override fun onInit(status: Int) {
        ttsReady = (status == TextToSpeech.SUCCESS)
        if (ttsReady) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    utteranceId?.let { synthLatches.remove(it)?.countDown() }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    utteranceId?.let { synthLatches.remove(it)?.countDown() }
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    utteranceId?.let { synthLatches.remove(it)?.countDown() }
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
        synthExecutor.execute {
            runSingingSession(gen, songPhrases, slow)
        }
    }

    fun stop() {
        singing = false
        sessionGen.incrementAndGet()
        mainHandler.removeCallbacksAndMessages(null)
        synthLatches.values.forEach { it.countDown() }
        synthLatches.clear()
        try { tts?.stop() } catch (_: Throwable) {}
        val tr = activeTrack
        activeTrack = null
        try { tr?.pause(); tr?.flush(); tr?.stop(); tr?.release() } catch (_: Throwable) {}
    }

    fun release() {
        stop()
        try { tts?.shutdown(); tts = null } catch (_: Throwable) {}
        try { synthExecutor.shutdownNow() } catch (_: Throwable) {}
    }

    private fun runSingingSession(gen: Int, songPhrases: List<SingPhrase>, slow: Boolean) {
        val sampleRate = PitchLockedVocalVocoder.TARGET_SR
        val beatMs = if (slow) 540L else 390L
        val beatSec = beatMs / 1000.0
        val cacheDir = File(appContext.cacheDir, "sing_wavs").apply { mkdirs() }

        for ((idx, p) in songPhrases.withIndex()) {
            if (!singing || sessionGen.get() != gen) return
            phraseIdx = idx

            val totalBeats = p.totalBeats
            val barDurationMs = totalBeats * beatMs
            val totalSamples = (totalBeats * beatSec * sampleRate).toInt().coerceAtLeast(1024)

            // 1. Synthesize spoken phrase to WAV & Auto-Tune to EXACT MIDI melody via TD-PSOLA!
            val sungVocal: FloatArray? = synthesizeAndAutoTune(gen, idx, p, totalSamples, cacheDir)

            if (!singing || sessionGen.get() != gen) return

            // 2. Render lush musical accompaniment (Piano/Ukulele Chords + Xylophone Melody + Warm Bass + Shaker)
            val musicBuf = renderBarAccompanimentFloat(p, beatSec, totalSamples, sampleRate)

            // 3. Mix Pitch-Locked Singing Voice + Musical Backing into ONE unified zero-drift PCM track!
            val mixedPcm = ShortArray(totalSamples)
            if (sungVocal != null) {
                for (i in 0 until totalSamples) {
                    val v = (sungVocal[i] * 0.78f) + (musicBuf[i] * 0.56f)
                    mixedPcm[i] = (v.coerceIn(-0.96f, 0.96f) * Short.MAX_VALUE).toInt().toShort()
                }
            } else {
                // Fallback: play music + live calibrated TTS if synthesizeToFile was unavailable
                for (i in 0 until totalSamples) {
                    mixedPcm[i] = (musicBuf[i].coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
                }
                mainHandler.post {
                    if (singing && sessionGen.get() == gen) speakFallbackLive(gen, idx, p, barDurationMs)
                }
            }

            // 4. Schedule exact beat-locked Karaoke word highlights & podium bounce pulses on UI thread
            val wordSpans = computeWordSpans(p.textEn, p.charOffsetInLine)
            for (beat in 0 until totalBeats) {
                val delayMs = beat * beatMs
                mainHandler.postDelayed({
                    if (!singing || sessionGen.get() != gen) return@postDelayed
                    onBeatPulse?.invoke(idx * 4 + beat)
                    if (wordSpans.isNotEmpty()) {
                        val wIdx = ((beat * wordSpans.size) / totalBeats).coerceIn(0, wordSpans.lastIndex)
                        val (ws, we) = wordSpans[wIdx]
                        val barFrac = (beat + 0.5f) / totalBeats.toFloat()
                        val pct = (((idx + barFrac) / songPhrases.size.coerceAtLeast(1)) * 100f)
                            .toInt().coerceIn(2, 99)
                        onWordRangeChanged?.invoke(
                            p.fullLineEn,
                            p.fullLineVi,
                            ws.coerceIn(0, p.fullLineEn.length),
                            we.coerceIn(ws, p.fullLineEn.length),
                            pct
                        )
                    }
                }, delayMs)
            }

            // 5. Play the unified bar synchronously so voice & music NEVER drift by even 1ms!
            playPcmBlocking(gen, mixedPcm, sampleRate)
        }

        if (singing && sessionGen.get() == gen) {
            val last = songPhrases.lastOrNull()
            mainHandler.post {
                if (singing && sessionGen.get() == gen) {
                    if (last != null) {
                        onWordRangeChanged?.invoke(last.fullLineEn, last.fullLineVi, 0, last.fullLineEn.length, 100)
                    }
                    stop()
                    onSongFinished?.invoke()
                }
            }
        }
    }

    private fun synthesizeAndAutoTune(
        gen: Int,
        idx: Int,
        p: SingPhrase,
        totalSamples: Int,
        cacheDir: File
    ): FloatArray? {
        val engine = tts ?: return null
        if (!ttsReady) return null
        val singable = p.textEn.replace(",", " ").replace(Regex("\\s+"), " ").trim()
        if (singable.isBlank()) return null

        val wavFile = File(cacheDir, "phr_${gen}_$idx.wav")
        if (wavFile.exists()) wavFile.delete()

        val uid = "wav_${gen}_$idx"
        val latch = CountDownLatch(1)
        synthLatches[uid] = latch

        try {
            val prof = ProfileManager.getActiveProfile()
            engine.language = if (prof.accentUk) Locale.UK else Locale.US
            engine.setPitch(1.08f)
            engine.setSpeechRate(if (slowMode) 0.80f else 0.96f)
            val rc = engine.synthesizeToFile(singable, Bundle(), wavFile, uid)
            if (rc != TextToSpeech.SUCCESS) {
                synthLatches.remove(uid)
                return null
            }
            val done = latch.await(2600L, TimeUnit.MILLISECONDS)
            synthLatches.remove(uid)
            if (!done || !wavFile.exists() || wavFile.length() < 200L) {
                try { wavFile.delete() } catch (_: Throwable) {}
                return null
            }
            val wav = PitchLockedVocalVocoder.readWavToFloatMono(wavFile)
            try { wavFile.delete() } catch (_: Throwable) {}
            if (wav == null) return null

            return PitchLockedVocalVocoder.tunePhraseToMelody(
                spoken = wav.samples,
                melodyMidi = p.melodyMidi,
                noteBeats = p.noteBeats,
                totalOutputSamples = totalSamples
            )
        } catch (_: Throwable) {
            synthLatches.remove(uid)
            try { wavFile.delete() } catch (_: Throwable) {}
            return null
        }
    }

    private fun renderBarAccompanimentFloat(
        p: SingPhrase,
        beatSec: Double,
        totalSamples: Int,
        sampleRate: Int
    ): FloatArray {
        val buf = FloatArray(totalSamples)
        if (!ProfileManager.soundEnabled) return buf

        // 1. Warm Ukulele / Piano Chords on Beat 1 & Beat 3 + Gentle Bass Root
        for (chordBeat in listOf(0, 2, 4)) {
            if (chordBeat >= p.totalBeats) continue
            val startS = (chordBeat * beatSec * sampleRate).toInt()
            val chordLen = ((p.totalBeats - chordBeat) * beatSec * sampleRate).toInt().coerceAtMost(totalSamples - startS)
            val gain = if (chordBeat == 0) 0.14f else 0.09f
            for (midi in p.chordMidi) {
                val freq = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
                for (i in 0 until chordLen) {
                    val t = i.toDouble() / sampleRate
                    val env = ((1.0 - exp(-t * 60.0)) * exp(-t * 2.6)).toFloat()
                    val tone = (sin(2.0 * PI * freq * t) + 0.22 * sin(4.0 * PI * freq * t)).toFloat()
                    buf[startS + i] += tone * env * gain
                }
            }
        }

        // 2. Cheerful Xylophone / Music-Box Melody Guide Notes (matches sung melody 1:1!)
        var cursorBeats = 0
        for (nIdx in p.melodyMidi.indices) {
            val midi = p.melodyMidi[nIdx]
            val nBeats = p.noteBeats.getOrElse(nIdx) { 1 }.coerceAtLeast(1)
            val startS = (cursorBeats * beatSec * sampleRate).toInt()
            val noteLen = (nBeats * beatSec * sampleRate).toInt().coerceAtMost(totalSamples - startS)
            val freq = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
            val decay = if (nBeats >= 2) 3.0 else 5.0

            for (i in 0 until noteLen) {
                val t = i.toDouble() / sampleRate
                val env = ((1.0 - exp(-t * 110.0)) * exp(-t * decay)).toFloat()
                val bell = (sin(2.0 * PI * freq * t) + 0.28 * sin(4.0 * PI * freq * t) + 0.08 * sin(6.0 * PI * freq * t)).toFloat()
                buf[startS + i] += bell * env * 0.24f
            }

            // Light playful shaker sparkle on off-beats
            if (cursorBeats % 2 == 1) {
                val sparkLen = minOf(900, totalSamples - startS)
                for (i in 0 until sparkLen) {
                    val t = i.toDouble() / sampleRate
                    val sEnv = exp(-t * 65.0).toFloat()
                    buf[startS + i] += (sin(2.0 * PI * 2637.0 * t).toFloat() * sEnv * 0.08f)
                }
            }
            cursorBeats += nBeats
        }
        return buf
    }

    private fun playPcmBlocking(gen: Int, pcm: ShortArray, sampleRate: Int) {
        val prev = activeTrack
        activeTrack = null
        try { prev?.pause(); prev?.flush(); prev?.stop(); prev?.release() } catch (_: Throwable) {}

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
            activeTrack = track
            track.play()

            val durMs = (pcm.size * 1000L / sampleRate)
            var waited = 0L
            while (waited < durMs && singing && sessionGen.get() == gen) {
                val step = minOf(30L, durMs - waited)
                Thread.sleep(step)
                waited += step
            }
        } catch (_: Throwable) {
        } finally {
            try { track?.stop(); track?.release() } catch (_: Throwable) {}
            if (activeTrack === track) activeTrack = null
        }
    }

    private fun speakFallbackLive(gen: Int, idx: Int, p: SingPhrase, barDurationMs: Long) {
        val engine = tts ?: return
        if (!ttsReady) return
        try {
            val prof = ProfileManager.getActiveProfile()
            engine.language = if (prof.accentUk) Locale.UK else Locale.US
            val singable = p.textEn.replace(",", " ").replace(Regex("\\s+"), " ").trim()
            val targetSec = (barDurationMs * 0.78f) / 1000f
            val naturalSec = (singable.length * 0.068f).coerceAtLeast(0.55f)
            engine.setPitch(p.pitchFactor.coerceIn(0.88f, 1.38f))
            engine.setSpeechRate((naturalSec / targetSec).coerceIn(0.68f, 1.28f))
            engine.speak(singable, TextToSpeech.QUEUE_FLUSH, null, "fb_${gen}_$idx")
        } catch (_: Throwable) {}
    }

    private fun computeWordSpans(phraseText: String, baseOffset: Int): List<Pair<Int, Int>> {
        val spans = mutableListOf<Pair<Int, Int>>()
        var i = 0
        val n = phraseText.length
        while (i < n) {
            while (i < n && phraseText[i].isWhitespace()) i++
            if (i >= n) break
            val start = i
            while (i < n && !phraseText[i].isWhitespace()) i++
            spans.add((baseOffset + start) to (baseOffset + i))
        }
        return spans
    }
}
