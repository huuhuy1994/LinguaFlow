package com.linguaflow.app.core.audio

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * LinguaFlow Kids v9.0 — True LPC Source-Filter Singing Synthesizer & Vocoder:
 * - Maps every syllable 1-to-1 onto its exact MIDI melody note & beat duration.
 * - Extracts the vocal-tract spectral envelope (14th-order Levinson-Durbin LPC with bandwidth expansion)
 *   from spoken TTS syllables so English words stay crystal-clear, while replacing 100% of the flat
 *   spoken F0 contour with a warm Rosenberg glottal pulse train locked to the exact target MIDI pitch
 *   with smooth portamento glides and 5.4 Hz singing vibrato!
 * - Includes a built-in Formant-Filtered Singing Synthesizer fallback so even without TTS WAV output,
 *   the app ALWAYS sings true musical pitches locked to the accompaniment (never flat speech!).
 */
object PitchLockedVocalVocoder {

    const val TARGET_SR = 22050
    private const val LPC_ORDER = 14

    data class WavData(val samples: FloatArray, val sampleRate: Int)

    data class SyllableNote(
        val syllable: String,
        val midi: Int,
        val beats: Int,
        val vowel: Char = 'a'
    )

    fun readWavToFloatMono(file: File): WavData? {
        return try {
            val bytes = file.readBytes()
            if (bytes.size < 44) return null
            if (bytes[0] != 'R'.code.toByte() || bytes[1] != 'I'.code.toByte() ||
                bytes[2] != 'F'.code.toByte() || bytes[3] != 'F'.code.toByte()
            ) return null

            var channels = 1
            var sampleRate = 22050
            var bitsPerSample = 16
            var dataStart = -1
            var dataSize = 0

            var pos = 12
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            while (pos + 8 <= bytes.size) {
                val id = String(bytes, pos, 4, Charsets.US_ASCII)
                val chunkSize = bb.getInt(pos + 4).coerceAtLeast(0)
                val body = pos + 8
                if (id == "fmt " && body + 16 <= bytes.size) {
                    channels = bb.getShort(body + 2).toInt().coerceAtLeast(1)
                    sampleRate = bb.getInt(body + 4).coerceIn(8000, 48000)
                    bitsPerSample = bb.getShort(body + 14).toInt().coerceAtLeast(8)
                } else if (id == "data") {
                    dataStart = body
                    dataSize = min(chunkSize, bytes.size - body)
                    break
                }
                pos = body + chunkSize + (chunkSize and 1)
            }
            if (dataStart < 0 || dataSize <= 0 || bitsPerSample != 16) return null

            val frameCount = dataSize / (2 * channels)
            if (frameCount < 64) return null
            val mono = FloatArray(frameCount)
            var idx = dataStart
            for (f in 0 until frameCount) {
                var sum = 0f
                for (c in 0 until channels) {
                    sum += bb.getShort(idx).toFloat() / 32768f
                    idx += 2
                }
                mono[f] = sum / channels
            }

            val resampled = if (sampleRate == TARGET_SR) mono else resampleLinear(mono, sampleRate, TARGET_SR)
            val trimmed = trimSilence(resampled, threshold = 0.015f, padSamples = 440)
            if (trimmed.size < 256) return null
            WavData(trimmed, TARGET_SR)
        } catch (_: Throwable) {
            null
        }
    }

    private fun resampleLinear(src: FloatArray, srcSr: Int, dstSr: Int): FloatArray {
        val dstLen = ((src.size.toLong() * dstSr) / srcSr).toInt().coerceAtLeast(1)
        val out = FloatArray(dstLen)
        val ratio = srcSr.toDouble() / dstSr.toDouble()
        for (i in 0 until dstLen) {
            val pos = i * ratio
            val i0 = pos.toInt().coerceIn(0, src.lastIndex)
            val i1 = (i0 + 1).coerceIn(0, src.lastIndex)
            val frac = (pos - i0).toFloat()
            out[i] = src[i0] * (1f - frac) + src[i1] * frac
        }
        return out
    }

    private fun trimSilence(src: FloatArray, threshold: Float, padSamples: Int): FloatArray {
        var first = 0
        while (first < src.size && abs(src[first]) < threshold) first++
        var last = src.lastIndex
        while (last > first && abs(src[last]) < threshold) last--
        if (last <= first + 128) return src
        val s = (first - padSamples).coerceAtLeast(0)
        val e = (last + padSamples).coerceAtMost(src.size)
        return src.copyOfRange(s, e)
    }

    /**
     * Sings a phrase by aligning each SyllableNote 1-to-1 to its exact musical beat window and MIDI pitch!
     * Uses 14th-order LPC Source-Filter synthesis when `spoken` WAV is available, or pure Formant Singing
     * synthesis if `spoken` is null — guaranteeing 100% melodic singing locked to the beat!
     */
    fun singSyllablesToMelody(
        spoken: FloatArray?,
        syllableNotes: List<SyllableNote>,
        beatSamples: Int
    ): FloatArray {
        val totalBeats = syllableNotes.sumOf { it.beats.coerceAtLeast(1) }.coerceAtLeast(1)
        val totalOut = totalBeats * beatSamples
        if (syllableNotes.isEmpty() || totalOut < 512) return FloatArray(max(512, totalOut))

        if (spoken == null || spoken.size < 400) {
            return synthesizePureFormantSinging(syllableNotes, beatSamples)
        }

        // Normalize spoken waveform
        var peak = 0.001f
        for (v in spoken) {
            val a = abs(v)
            if (a > peak) peak = a
        }
        val normSrc = FloatArray(spoken.size) { spoken[it] / peak }

        // Pre-emphasis filter (1 - 0.93 z^-1) for crisp LPC vocal tract extraction
        val preEmph = FloatArray(normSrc.size)
        preEmph[0] = normSrc[0]
        for (i in 1 until normSrc.size) {
            preEmph[i] = normSrc[i] - 0.93f * normSrc[i - 1]
        }

        val out = FloatArray(totalOut)
        val lpcState = FloatArray(LPC_ORDER)
        val hop = 160 // ~7.25 ms frame step
        val winSize = 440 // ~20 ms analysis window
        val numSyllables = syllableNotes.size

        var glottalPhase = 0.0
        var prevFreq = midiToFreq(syllableNotes.first().midi)
        var beatCursor = 0

        for ((sIdx, sn) in syllableNotes.withIndex()) {
            val sBeats = sn.beats.coerceAtLeast(1)
            val dstStart = beatCursor * beatSamples
            val dstEnd = min(totalOut, (beatCursor + sBeats) * beatSamples)
            val segLen = (dstEnd - dstStart).coerceAtLeast(1)
            val targetFreq = midiToFreq(sn.midi)

            // Corresponding slice in spoken source
            val srcStart = ((sIdx.toLong() * normSrc.size) / numSyllables).toInt().coerceIn(0, normSrc.lastIndex)
            val srcEnd = (((sIdx + 1).toLong() * normSrc.size) / numSyllables).toInt().coerceIn(srcStart + 1, normSrc.size)
            val srcSpan = (srcEnd - srcStart).coerceAtLeast(1)

            // Find the loudest vowel nucleus center inside this syllable so sustained notes hold the pure vowel!
            var bestNucleusPos = srcStart + srcSpan / 2
            var bestEnergy = -1f
            var scan = srcStart
            while (scan + winSize < srcEnd) {
                var e = 0f
                for (k in 0 until winSize step 4) {
                    val v = normSrc[scan + k]
                    e += v * v
                }
                if (e > bestEnergy) {
                    bestEnergy = e
                    bestNucleusPos = scan + winSize / 2
                }
                scan += 80
            }

            var cursor = dstStart
            while (cursor < dstEnd) {
                val frameLen = min(hop, dstEnd - cursor)
                val localProgress = (cursor - dstStart).toFloat() / segLen.toFloat()

                // Map first 32% of syllable linearly (consonant onset -> vowel), then sustain around vowel nucleus!
                val mappedSrcCenter = if (localProgress < 0.32f) {
                    val tOnset = localProgress / 0.32f
                    (srcStart + tOnset * (bestNucleusPos - srcStart)).toInt()
                } else {
                    val wobble = sin((localProgress - 0.32f) * PI).toFloat() * min(180, srcSpan / 5)
                    (bestNucleusPos + wobble.toInt()).coerceIn(srcStart, srcEnd - 1)
                }

                // Measure local RMS & zero-crossing rate to distinguish unvoiced consonant vs voiced sung vowel
                val wStart = (mappedSrcCenter - winSize / 2).coerceIn(0, max(0, preEmph.size - winSize - 1))
                var rms = 0f
                var zcr = 0
                for (k in 0 until winSize) {
                    val v = normSrc[wStart + k]
                    rms += v * v
                    if (k > 0 && ((normSrc[wStart + k] >= 0f) != (normSrc[wStart + k - 1] >= 0f))) zcr++
                }
                rms = sqrt(rms / winSize)
                val zcrRate = zcr.toFloat() / winSize.toFloat()

                // Compute 14th-order LPC coefficients for current vocal tract shape
                val aCoeffs = computeLpc(preEmph, wStart, winSize, LPC_ORDER)

                // Smooth 28ms portamento glide + 5.4 Hz singing vibrato on sustained notes
                val elapsedSec = (cursor - dstStart).toDouble() / TARGET_SR.toDouble()
                val glideT = min(1.0, elapsedSec / 0.028)
                val baseF = prevFreq + (targetFreq - prevFreq) * glideT
                val vibDepth = if (elapsedSec > 0.11) min(0.015, (elapsedSec - 0.11) * 0.04) else 0.0
                val f0 = baseF * (1.0 + vibDepth * sin(2.0 * PI * 5.4 * elapsedSec))
                val phaseInc = f0 / TARGET_SR.toDouble()

                // Syllable amplitude envelope (crisp attack, steady sustain, clean release before next note)
                val envAttack = min(1f, localProgress / 0.06f)
                val envRelease = min(1f, (1f - localProgress) / 0.08f)
                val noteEnv = (envAttack * envRelease).coerceIn(0.08f, 1f)
                val targetGain = max(rms * 1.45f, 0.22f) * noteEnv

                val isUnvoicedConsonant = (zcrRate > 0.34f && localProgress < 0.24f)

                for (i in 0 until frameLen) {
                    val exc: Float
                    if (isUnvoicedConsonant) {
                        // Crisp consonant burst so words like "star", "twinkle", "sky" are super clear
                        val idx = (wStart + i).coerceIn(0, preEmph.lastIndex)
                        exc = preEmph[idx] * 0.85f
                    } else {
                        // Rosenberg glottal pulse train locked 100% to target MIDI frequency f0!
                        glottalPhase += phaseInc
                        if (glottalPhase >= 1.0) glottalPhase -= 1.0
                        val gp = glottalPhase
                        val pulse = when {
                            gp < 0.42 -> 0.5 * (1.0 - cos(PI * gp / 0.42))
                            gp < 0.58 -> cos(PI * (gp - 0.42) / 0.32)
                            else -> 0.0
                        }
                        // Differentiated glottal pulse + slight breathiness
                        exc = ((pulse - 0.28) * targetGain).toFloat()
                    }

                    // All-pole vocal-tract synthesis filter 1 / A(z)
                    var y = exc
                    for (m in 1..LPC_ORDER) {
                        y -= aCoeffs[m] * lpcState[m - 1]
                    }
                    y = y.coerceIn(-1.5f, 1.5f)
                    for (m in LPC_ORDER - 1 downTo 1) {
                        lpcState[m] = lpcState[m - 1]
                    }
                    lpcState[0] = y
                    out[cursor + i] = y
                }
                cursor += frameLen
            }
            prevFreq = targetFreq
            beatCursor += sBeats
        }

        // De-emphasis + gentle brightness presence + peak normalization
        var deEmphState = 0f
        var outPeak = 0.001f
        for (i in 0 until totalOut) {
            deEmphState = out[i] + 0.86f * deEmphState
            // Mix slight direct presence so singing voice cuts warmly through music
            val v = deEmphState * 0.72f + out[i] * 0.28f
            out[i] = v
            val a = abs(v)
            if (a > outPeak) outPeak = a
        }
        val normScale = (0.82f / outPeak).coerceAtMost(3.5f)
        for (i in 0 until totalOut) {
            out[i] = (out[i] * normScale).coerceIn(-0.92f, 0.92f)
        }
        return out
    }

    /**
     * Pure Formant-Filtered Singing Synthesizer fallback (used only if TTS WAV is unavailable).
     * Produces genuine sung vowel notes locked 100% to MIDI pitches and beat durations!
     */
    fun synthesizePureFormantSinging(
        syllableNotes: List<SyllableNote>,
        beatSamples: Int
    ): FloatArray {
        val totalBeats = syllableNotes.sumOf { it.beats.coerceAtLeast(1) }.coerceAtLeast(1)
        val totalOut = totalBeats * beatSamples
        val out = FloatArray(totalOut)
        var phase = 0.0
        var beatCursor = 0

        for (sn in syllableNotes) {
            val sBeats = sn.beats.coerceAtLeast(1)
            val s0 = beatCursor * beatSamples
            val s1 = min(totalOut, (beatCursor + sBeats) * beatSamples)
            val len = (s1 - s0).coerceAtLeast(1)
            val f0Base = midiToFreq(sn.midi)

            // Vowel formant frequencies (F1, F2, F3)
            val (f1, f2, f3) = when (sn.vowel.lowercaseChar()) {
                'i' -> Triple(310.0, 2250.0, 2900.0)
                'e' -> Triple(480.0, 1950.0, 2650.0)
                'o' -> Triple(460.0, 880.0, 2500.0)
                'u' -> Triple(330.0, 920.0, 2350.0)
                else -> Triple(720.0, 1240.0, 2550.0) // 'a' warm open singing vowel
            }

            var y1a = 0.0; var y1b = 0.0
            var y2a = 0.0; var y2b = 0.0
            var y3a = 0.0; var y3b = 0.0

            val r1 = exp(-PI * 75.0 / TARGET_SR); val c1 = 2.0 * r1 * cos(2.0 * PI * f1 / TARGET_SR)
            val r2 = exp(-PI * 95.0 / TARGET_SR); val c2 = 2.0 * r2 * cos(2.0 * PI * f2 / TARGET_SR)
            val r3 = exp(-PI * 120.0 / TARGET_SR); val c3 = 2.0 * r3 * cos(2.0 * PI * f3 / TARGET_SR)

            for (i in 0 until len) {
                val tSec = i.toDouble() / TARGET_SR.toDouble()
                val prog = i.toFloat() / len.toFloat()
                val vib = if (tSec > 0.10) 1.0 + 0.013 * sin(2.0 * PI * 5.4 * tSec) else 1.0
                val f0 = f0Base * vib
                phase += f0 / TARGET_SR.toDouble()
                if (phase >= 1.0) phase -= 1.0

                // Bright glottal pulse
                val glot = if (phase < 0.45) sin(PI * phase / 0.45) - 0.35 else -0.35
                val o1 = glot + c1 * y1a - (r1 * r1) * y1b; y1b = y1a; y1a = o1
                val o2 = glot + c2 * y2a - (r2 * r2) * y2b; y2b = y2a; y2a = o2
                val o3 = glot + c3 * y3a - (r3 * r3) * y3b; y3b = y3a; y3a = o3

                val env = min(1f, prog / 0.07f) * min(1f, (1f - prog) / 0.09f)
                out[s0 + i] = ((o1 * 0.55 + o2 * 0.30 + o3 * 0.15) * 0.24 * env).toFloat().coerceIn(-0.88f, 0.88f)
            }
            beatCursor += sBeats
        }
        return out
    }

    fun midiToFreq(midi: Int): Double {
        var m = midi
        while (m < 60) m += 12
        while (m > 76) m -= 12
        return 440.0 * 2.0.pow((m - 69) / 12.0)
    }

    /**
     * 14th-order Levinson-Durbin LPC solver with Hann windowing and bandwidth expansion (gamma = 0.96).
     */
    private fun computeLpc(src: FloatArray, start: Int, winSize: Int, order: Int): FloatArray {
        val r = DoubleArray(order + 1)
        val invN = 1.0 / (winSize - 1).coerceAtLeast(1)
        val windowed = DoubleArray(winSize)
        for (i in 0 until winSize) {
            val idx = (start + i).coerceIn(0, src.lastIndex)
            val w = 0.5 * (1.0 - cos(2.0 * PI * i * invN))
            windowed[i] = src[idx] * w
        }
        for (lag in 0..order) {
            var sum = 0.0
            for (i in 0 until winSize - lag) {
                sum += windowed[i] * windowed[i + lag]
            }
            r[lag] = sum
        }
        val a = FloatArray(order + 1)
        a[0] = 1f
        if (r[0] < 1e-8) return a

        // White-noise floor stabilization
        r[0] *= 1.002

        val ak = DoubleArray(order + 1)
        var err = r[0]
        for (k in 1..order) {
            var lambda = r[k]
            for (j in 1 until k) {
                lambda += ak[j] * r[k - j]
            }
            val refl = (-lambda / err).coerceIn(-0.96, 0.96)
            val prev = ak.copyOf()
            ak[k] = refl
            for (j in 1 until k) {
                ak[j] = prev[j] + refl * prev[k - j]
            }
            err *= (1.0 - refl * refl)
            if (err <= 1e-9) break
        }

        // Apply gentle bandwidth expansion (0.96^k) so LPC formants never ring harshly
        var gamma = 0.96
        for (k in 1..order) {
            a[k] = (ak[k] * gamma).toFloat()
            gamma *= 0.96
        }
        return a
    }
}
