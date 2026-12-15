package com.linguaflow.app.core.audio

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * LinguaFlow Kids v8.3 — Pure-Kotlin TD-PSOLA Pitch-Locked Singing Auto-Tuner:
 * 1. Parses any 16-bit PCM WAV file synthesized by Android TTS (robust RIFF/fmt/data scanner).
 * 2. Resamples cleanly to 22,050 Hz mono float and trims leading/trailing silence.
 * 3. Maps the phrase timeline onto the exact musical bar's MIDI melody notes (quarter & half notes).
 * 4. Estimates local fundamental pitch period (F0) per voiced vowel frame via normalized autocorrelation,
 *    and uses Hann-windowed TD-PSOLA (Time-Domain Pitch-Synchronous Overlap-Add) with gentle 5.2 Hz
 *    vibrato to lock every sung vowel directly onto the exact target MIDI note frequency while keeping
 *    unvoiced consonants crisp and intelligible!
 */
object PitchLockedVocalVocoder {

    const val TARGET_SR = 22050

    data class WavData(val samples: FloatArray, val sampleRate: Int)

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
                    val s = bb.getShort(idx).toFloat() / 32768f
                    sum += s
                    idx += 2
                }
                mono[f] = sum / channels
            }

            // Resample to TARGET_SR via linear interpolation if needed
            val resampled = if (sampleRate == TARGET_SR) mono else resampleLinear(mono, sampleRate, TARGET_SR)
            val trimmed = trimSilence(resampled, threshold = 0.015f, padSamples = 660)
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
     * Pitch-locks and rhythm-maps a spoken vocal phrase to the exact target melody notes & durations!
     * Returns a float PCM buffer of exact length `totalOutputSamples` ready to mix at 0ms offset.
     */
    fun tunePhraseToMelody(
        spoken: FloatArray,
        melodyMidi: IntArray,
        noteBeats: IntArray,
        totalOutputSamples: Int
    ): FloatArray {
        if (spoken.size < 256 || totalOutputSamples < 512 || melodyMidi.isEmpty()) {
            return FloatArray(totalOutputSamples)
        }

        // Normalize spoken amplitude cleanly
        var peak = 0.001f
        for (v in spoken) {
            val a = abs(v)
            if (a > peak) peak = a
        }
        val normSrc = FloatArray(spoken.size) { spoken[it] / peak }

        // Build per-output-sample target frequency curve from melodyMidi + noteBeats
        val totalBeats = noteBeats.sum().coerceAtLeast(1)
        val targetFreqAt = FloatArray(totalOutputSamples)
        var beatCursor = 0
        for (nIdx in melodyMidi.indices) {
            val nBeats = noteBeats.getOrElse(nIdx) { 1 }.coerceAtLeast(1)
            val s0 = ((beatCursor.toLong() * totalOutputSamples) / totalBeats).toInt().coerceIn(0, totalOutputSamples)
            val s1 = (((beatCursor + nBeats).toLong() * totalOutputSamples) / totalBeats).toInt().coerceIn(s0, totalOutputSamples)
            // Keep kids singing voice in warm treble singing register (C4=261Hz .. E5=659Hz)
            var midi = melodyMidi[nIdx]
            while (midi < 60) midi += 12
            while (midi > 76) midi -= 12
            val baseFreq = (440.0 * 2.0.pow((midi - 69) / 12.0)).toFloat()
            for (i in s0 until s1) {
                targetFreqAt[i] = baseFreq
            }
            beatCursor += nBeats
        }
        // Fill any tail sample
        val lastFreq = targetFreqAt.lastOrNull { it > 1f } ?: 330f
        for (i in 0 until totalOutputSamples) {
            if (targetFreqAt[i] < 1f) targetFreqAt[i] = lastFreq
        }

        // TD-PSOLA Synthesis across the full musical bar (occupying 88% of bar so phrases breathe cleanly!)
        val activeOutLen = (totalOutputSamples * 0.90f).toInt().coerceIn(512, totalOutputSamples)
        val out = FloatArray(totalOutputSamples)
        val weight = FloatArray(totalOutputSamples)

        val minLag = TARGET_SR / 440 // ~50 samples (440 Hz)
        val maxLag = TARGET_SR / 95  // ~232 samples (95 Hz)

        var outPos = 0.0
        while (outPos < activeOutLen - 64) {
            val outIdx = outPos.toInt().coerceIn(0, activeOutLen - 1)
            val progress = outPos / activeOutLen.toDouble()
            val srcCenter = (progress * (normSrc.size - 1)).toInt().coerceIn(0, normSrc.lastIndex)

            // Subtle natural singing vibrato (5.2 Hz, +/- 1.0% frequency)
            val sec = outPos / TARGET_SR.toDouble()
            val vibrato = 1.0 + 0.011 * sin(2.0 * PI * 5.2 * sec)
            val targetFreq = (targetFreqAt[outIdx] * vibrato).toFloat()
            val targetPeriod = (TARGET_SR / targetFreq).coerceIn(36f, 220f)

            // Detect whether current source region is a voiced vowel or unvoiced consonant
            val (srcPeriod, voicedConf) = estimatePitchPeriod(normSrc, srcCenter, minLag, maxLag)

            val halfWin = if (voicedConf >= 0.42f) {
                // Voiced vowel: use Hann window spanning 2 pitch periods and place at targetPeriod!
                srcPeriod.coerceIn(48, 220)
            } else {
                // Unvoiced consonant: preserve natural texture without tonal buzz
                110
            }

            // Overlap-add Hann-windowed grain centered at outIdx
            val startOff = -halfWin
            val endOff = halfWin
            val invSpan = 1f / (2f * halfWin)
            for (k in startOff..endOff) {
                val dst = outIdx + k
                val src = srcCenter + k
                if (dst in 0 until totalOutputSamples && src in normSrc.indices) {
                    val hann = 0.5f * (1f - cos(2.0 * PI * (k + halfWin) * invSpan).toFloat())
                    out[dst] += normSrc[src] * hann
                    weight[dst] += hann
                }
            }

            // Advance synthesis pointer by EXACT target MIDI pitch period when voiced (this locks the sung pitch!)
            outPos += if (voicedConf >= 0.42f) targetPeriod.toDouble() else (halfWin * 0.52)
        }

        // Normalize overlap-add envelope + gentle fade-in/out + warm musical vocal presence
        var outPeak = 0.001f
        for (i in 0 until totalOutputSamples) {
            val w = weight[i]
            if (w > 0.05f) out[i] /= w
            // Smooth 25ms fade-in & 60ms fade-out
            if (i < 550) out[i] *= (i / 550f)
            if (i > activeOutLen - 1100 && i < activeOutLen) {
                out[i] *= ((activeOutLen - i) / 1100f).coerceIn(0f, 1f)
            } else if (i >= activeOutLen) {
                out[i] = 0f
            }
            val a = abs(out[i])
            if (a > outPeak) outPeak = a
        }

        val scale = (0.76f / outPeak).coerceAtMost(2.2f)
        for (i in 0 until totalOutputSamples) {
            out[i] = (out[i] * scale).coerceIn(-0.92f, 0.92f)
        }
        return out
    }

    /**
     * Fast normalized autocorrelation pitch detector returning (periodSamples, voicedConfidence 0..1).
     */
    private fun estimatePitchPeriod(src: FloatArray, center: Int, minLag: Int, maxLag: Int): Pair<Int, Float> {
        val win = 240
        val start = (center - win / 2).coerceIn(0, max(0, src.size - win - maxLag - 1))
        if (start + win + maxLag >= src.size) return 110 to 0f

        var energy0 = 0f
        for (i in 0 until win step 2) {
            val v = src[start + i]
            energy0 += v * v
        }
        if (energy0 < 0.015f) return 110 to 0f

        var bestLag = 110
        var bestCorr = 0f
        for (lag in minLag..maxLag step 2) {
            var num = 0f
            var energyLag = 0f
            for (i in 0 until win step 2) {
                val a = src[start + i]
                val b = src[start + i + lag]
                num += a * b
                energyLag += b * b
            }
            val denom = sqrt(energy0 * energyLag + 1e-6f)
            val corr = num / denom
            if (corr > bestCorr) {
                bestCorr = corr
                bestLag = lag
            }
        }
        return bestLag to bestCorr
    }
}
