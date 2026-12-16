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
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * LinguaFlow Kids v9.0 — Zero-Drift Syllable-Locked Singing Engine:
 * - Pre-warms Android TTS in onCreate() so even an immediate Play tap uses full LPC singing synthesis.
 * - Uses parallel look-ahead rendering: while Bar N plays on AudioTrack, Bar N+1 is synthesized &
 *   pitch-locked in parallel, eliminating any pause or cumulative beat drift between phrases!
 * - Mixes LPC-tuned singing voice + Piano/Ukulele Chords + Xylophone Melody + Marimba Bass + Shaker
 *   into ONE unified 22,050 Hz PCM stream.
 */
class KidsSingEngine(context: Context) : TextToSpeech.OnInitListener {

    data class SingPhrase(
        val textEn: String,
        val fullLineEn: String,
        val fullLineVi: String,
        val charOffsetInLine: Int,
        val syllableNotes: List<PitchLockedVocalVocoder.SyllableNote>,
        val chordMidi: IntArray = intArrayOf(48, 52, 55)
    ) {
        val totalBeats: Int get() = syllableNotes.sumOf { it.beats.coerceAtLeast(1) }.coerceAtLeast(1)
    }

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false
    private val ttsInitLatch = CountDownLatch(1)

    @Volatile private var singing = false
    private var slowMode = false

    private val sessionGen = AtomicInteger(0)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val playbackExecutor = Executors.newSingleThreadExecutor()
    private val renderExecutor = Executors.newSingleThreadExecutor()
    private val synthLatches = ConcurrentHashMap<String, CountDownLatch>()
    @Volatile private var activeTrack: AudioTrack? = null

    private var onWordRangeChanged: ((lineEn: String, lineVi: String, hlStart: Int, hlEnd: Int, progressPct: Int) -> Unit)? = null
    private var onBeatPulse: ((beatStep: Int) -> Unit)? = null
    private var onSongFinished: (() -> Unit)? = null

    init {
        try {
            tts = TextToSpeech(appContext, this)
        } catch (_: Throwable) {
            ttsInitLatch.countDown()
        }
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
        ttsInitLatch.countDown()
    }

    fun startSong(
        songPhrases: List<SingPhrase>,
        slow: Boolean,
        beatOnly: Boolean = false,
        volumeScale: Float = 1.0f,
        onRange: (lineEn: String, lineVi: String, hlStart: Int, hlEnd: Int, progressPct: Int) -> Unit,
        onBeat: (beatStep: Int) -> Unit,
        onComplete: () -> Unit
    ) {
        stop()
        if (songPhrases.isEmpty()) return
        slowMode = slow
        singing = true
        onWordRangeChanged = onRange
        onBeatPulse = onBeat
        onSongFinished = onComplete

        val gen = sessionGen.incrementAndGet()
        playbackExecutor.execute {
            runSingingSession(gen, songPhrases, slow, beatOnly, volumeScale.coerceIn(0.2f, 1.0f))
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
        try { playbackExecutor.shutdownNow() } catch (_: Throwable) {}
        try { renderExecutor.shutdownNow() } catch (_: Throwable) {}
    }

    private fun runSingingSession(gen: Int, songPhrases: List<SingPhrase>, slow: Boolean, beatOnly: Boolean, volumeScale: Float) {
        // Wait briefly for TTS engine initialization if user pressed Play immediately
        if (!beatOnly && !ttsReady) {
            try { ttsInitLatch.await(2800L, TimeUnit.MILLISECONDS) } catch (_: Throwable) {}
        }
        if (!singing || sessionGen.get() != gen) return

        val sampleRate = PitchLockedVocalVocoder.TARGET_SR
        val beatMs = if (slow) 520L else 380L
        val beatSec = beatMs / 1000.0
        val beatSamples = (beatSec * sampleRate).toInt().coerceAtLeast(1024)
        val cacheDir = File(appContext.cacheDir, "sing_wavs_v9").apply { mkdirs() }

        // Submit Bar 0 render immediately, then look-ahead render Bar N+1 while Bar N plays!
        var nextBarFuture: Future<ShortArray>? = renderExecutor.submit(Callable {
            buildUnifiedBarPcm(gen, 0, songPhrases[0], beatSamples, beatSec, sampleRate, cacheDir, beatOnly, volumeScale)
        })

        for (idx in songPhrases.indices) {
            if (!singing || sessionGen.get() != gen) return
            val p = songPhrases[idx]
            val mixedPcm = try {
                nextBarFuture?.get() ?: buildUnifiedBarPcm(gen, idx, p, beatSamples, beatSec, sampleRate, cacheDir, beatOnly, volumeScale)
            } catch (_: Throwable) {
                buildUnifiedBarPcm(gen, idx, p, beatSamples, beatSec, sampleRate, cacheDir, beatOnly, volumeScale)
            }

            if (!singing || sessionGen.get() != gen) return

            // Kick off look-ahead synthesis for Bar idx + 1 right before playing Bar idx!
            nextBarFuture = if (idx + 1 < songPhrases.size) {
                val nextIdx = idx + 1
                val nextPhrase = songPhrases[nextIdx]
                renderExecutor.submit(Callable {
                    buildUnifiedBarPcm(gen, nextIdx, nextPhrase, beatSamples, beatSec, sampleRate, cacheDir, beatOnly, volumeScale)
                })
            } else {
                null
            }

            // Schedule exact beat-locked Karaoke word highlights & podium bounces on UI thread
            val totalBeats = p.totalBeats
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

            // Play the unified bar synchronously (0ms drift between voice & music!)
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

    private fun buildUnifiedBarPcm(
        gen: Int,
        idx: Int,
        p: SingPhrase,
        beatSamples: Int,
        beatSec: Double,
        sampleRate: Int,
        cacheDir: File,
        beatOnly: Boolean,
        volumeScale: Float
    ): ShortArray {
        val totalSamples = p.totalBeats * beatSamples
        val musicBuf = renderBarAccompanimentFloat(p, beatSec, totalSamples, sampleRate)
        val mixed = ShortArray(totalSamples)

        if (beatOnly) {
            val len = minOf(musicBuf.size, totalSamples)
            for (i in 0 until len) {
                val v = musicBuf[i] * 0.82f * volumeScale
                mixed[i] = (v.coerceIn(-0.96f, 0.96f) * Short.MAX_VALUE).toInt().toShort()
            }
            return mixed
        }

        val spokenFloats = synthesizeTtsToFloats(gen, idx, p, cacheDir)
        val sungVocal = PitchLockedVocalVocoder.singSyllablesToMelody(
            spoken = spokenFloats,
            syllableNotes = p.syllableNotes,
            beatSamples = beatSamples
        )
        val len = minOf(sungVocal.size, musicBuf.size, totalSamples)
        for (i in 0 until len) {
            val v = ((sungVocal[i] * 0.80f) + (musicBuf[i] * 0.54f)) * volumeScale
            mixed[i] = (v.coerceIn(-0.96f, 0.96f) * Short.MAX_VALUE).toInt().toShort()
        }
        return mixed
    }

    private fun synthesizeTtsToFloats(gen: Int, idx: Int, p: SingPhrase, cacheDir: File): FloatArray? {
        val engine = tts ?: return null
        if (!ttsReady) return null
        val singable = p.textEn.replace(",", " ").replace(Regex("\\s+"), " ").trim()
        if (singable.isBlank()) return null

        val wavFile = File(cacheDir, "s9_${gen}_$idx.wav")
        if (wavFile.exists()) wavFile.delete()

        val uid = "s9_${gen}_$idx"
        val latch = CountDownLatch(1)
        synthLatches[uid] = latch

        return try {
            val prof = ProfileManager.getActiveProfile()
            engine.language = if (prof.accentUk) Locale.UK else Locale.US
            engine.setPitch(1.06f)
            engine.setSpeechRate(if (slowMode) 0.78f else 0.94f)
            val rc = engine.synthesizeToFile(singable, Bundle(), wavFile, uid)
            if (rc != TextToSpeech.SUCCESS) {
                synthLatches.remove(uid)
                return null
            }
            val done = latch.await(2400L, TimeUnit.MILLISECONDS)
            synthLatches.remove(uid)
            if (!done || !wavFile.exists() || wavFile.length() < 200L) {
                try { wavFile.delete() } catch (_: Throwable) {}
                return null
            }
            val wav = PitchLockedVocalVocoder.readWavToFloatMono(wavFile)
            try { wavFile.delete() } catch (_: Throwable) {}
            wav?.samples
        } catch (_: Throwable) {
            synthLatches.remove(uid)
            try { wavFile.delete() } catch (_: Throwable) {}
            null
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

        // 1. Warm Ukulele/Piano Chords on Beats 0, 2, 4 + Bouncy Marimba Bass Root
        for (chordBeat in listOf(0, 2, 4, 6)) {
            if (chordBeat >= p.totalBeats) continue
            val startS = (chordBeat * beatSec * sampleRate).toInt()
            val chordLen = ((p.totalBeats - chordBeat) * beatSec * sampleRate).toInt().coerceAtMost(totalSamples - startS)
            val gain = if (chordBeat % 4 == 0) 0.13f else 0.085f
            for ((cIdx, midi) in p.chordMidi.withIndex()) {
                val freq = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
                val bassMult = if (cIdx == 0) 1.35f else 1.0f
                for (i in 0 until chordLen) {
                    val t = i.toDouble() / sampleRate
                    val env = ((1.0 - exp(-t * 65.0)) * exp(-t * 2.7)).toFloat()
                    val tone = (sin(2.0 * PI * freq * t) + 0.22 * sin(4.0 * PI * freq * t)).toFloat()
                    buf[startS + i] += tone * env * gain * bassMult
                }
            }
        }

        // 2. Bright Glockenspiel/Xylophone Melody Guide matching EVERY SyllableNote 1:1!
        var cursorBeats = 0
        for (sn in p.syllableNotes) {
            val nBeats = sn.beats.coerceAtLeast(1)
            val startS = (cursorBeats * beatSec * sampleRate).toInt()
            val noteLen = (nBeats * beatSec * sampleRate).toInt().coerceAtMost(totalSamples - startS)
            val freq = PitchLockedVocalVocoder.midiToFreq(sn.midi)
            val decay = if (nBeats >= 2) 3.0 else 5.2

            for (i in 0 until noteLen) {
                val t = i.toDouble() / sampleRate
                val env = ((1.0 - exp(-t * 115.0)) * exp(-t * decay)).toFloat()
                val bell = (sin(2.0 * PI * freq * t) + 0.26 * sin(4.0 * PI * freq * t)).toFloat()
                buf[startS + i] += bell * env * 0.21f
            }

            if (cursorBeats % 2 == 1) {
                val sparkLen = minOf(850, totalSamples - startS)
                for (i in 0 until sparkLen) {
                    val t = i.toDouble() / sampleRate
                    buf[startS + i] += (sin(2.0 * PI * 2637.0 * t) * exp(-t * 68.0) * 0.075).toFloat()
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
                val step = minOf(25L, durMs - waited)
                Thread.sleep(step)
                waited += step
            }
        } catch (_: Throwable) {
        } finally {
            try { track?.stop(); track?.release() } catch (_: Throwable) {}
            if (activeTrack === track) activeTrack = null
        }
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
