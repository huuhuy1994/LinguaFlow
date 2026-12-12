package com.linguaflow.app.core.engine

import kotlin.math.max
import kotlin.math.min

object SpeechDiffEvaluator {

    enum class TokenStatus { CORRECT, CLOSE, MISSING }

    data class WordFeedback(val targetWord: String, val spokenMatch: String?, val status: TokenStatus)

    data class EvalResult(
        val accuracyPercent: Int,
        val passed: Boolean,
        val tokens: List<WordFeedback>,
        val missedWords: List<String>,
        val encouragementVi: String
    )

    private val digitMap = mapOf(
        "0" to "zero", "1" to "one", "2" to "two", "3" to "three", "4" to "four",
        "5" to "five", "6" to "six", "7" to "seven", "8" to "eight", "9" to "nine", "10" to "ten"
    )

    fun normalize(raw: String): List<String> {
        val cleaned = raw.lowercase()
            .replace("’", "'")
            .replace("i'm", "i am")
            .replace("it's", "it is")
            .replace("what's", "what is")
            .replace("don't", "do not")
            .replace("let's", "let us")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .trim()
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split(Regex("\\s+")).map { digitMap[it] ?: it }
    }

    fun evaluate(
        targetSentence: String,
        spokenText: String,
        kidFriendly: Boolean = true,
        acceptedAlts: List<String> = emptyList()
    ): EvalResult {
        val targetTokens = normalize(targetSentence)
        val spokenTokens = normalize(spokenText)
        if (targetTokens.isEmpty()) {
            return EvalResult(100, true, emptyList(), emptyList(), "Giỏi lắm bé ơi! 🌟")
        }

        val spokenJoined = spokenTokens.joinToString(" ")
        for (alt in acceptedAlts) {
            val altNorm = normalize(alt).joinToString(" ")
            if (altNorm.isNotEmpty() && spokenJoined.contains(altNorm)) {
                val allOk = targetTokens.map { WordFeedback(it, it, TokenStatus.CORRECT) }
                return EvalResult(100, true, allOk, emptyList(), "Siêu đỉnh luôn bé ơi! 🌟")
            }
        }

        val usedSpoken = BooleanArray(spokenTokens.size)
        val feedbacks = mutableListOf<WordFeedback>()
        var weightedScore = 0.0
        val missed = mutableListOf<String>()

        for (target in targetTokens) {
            var bestIdx = -1
            var bestSim = 0.0
            for (i in spokenTokens.indices) {
                if (usedSpoken[i]) continue
                val sim = wordSimilarity(target, spokenTokens[i])
                if (sim > bestSim) {
                    bestSim = sim
                    bestIdx = i
                }
            }
            val exactThreshold = if (kidFriendly) 0.78 else 0.92
            val closeThreshold = if (kidFriendly) 0.52 else 0.65

            if (bestIdx >= 0 && bestSim >= exactThreshold) {
                usedSpoken[bestIdx] = true
                feedbacks.add(WordFeedback(target, spokenTokens[bestIdx], TokenStatus.CORRECT))
                weightedScore += 1.0
            } else if (bestIdx >= 0 && bestSim >= closeThreshold) {
                usedSpoken[bestIdx] = true
                feedbacks.add(WordFeedback(target, spokenTokens[bestIdx], TokenStatus.CLOSE))
                weightedScore += if (kidFriendly) 0.82 else 0.6
                if (!kidFriendly) missed.add(target)
            } else {
                feedbacks.add(WordFeedback(target, null, TokenStatus.MISSING))
                missed.add(target)
            }
        }

        val pct = ((weightedScore / targetTokens.size) * 100.0).toInt().coerceIn(0, 100)
        val passThreshold = if (kidFriendly) 60 else 75
        val passed = pct >= passThreshold

        val msg = when {
            pct >= 95 -> if (kidFriendly) "Siêu đỉnh luôn bé ơi! Phát âm chuẩn 100%! 🌟" else "Phát âm chuẩn xác tuyệt vời!"
            passed -> if (kidFriendly) "Bé nói hay lắm ($pct%)! Nghe thêm 1 lần là tròn điểm nhé! 🎉" else "Khá tốt ($pct%)! Chú ý các từ tô màu."
            kidFriendly -> "Gần đúng rồi bé ơi! Nghe Rùa chậm 🐢 rồi nói lại cùng Robot Lingua nhé!"
            else -> "Chưa đạt ($pct%). Hãy nghe chậm lại các từ tô đỏ và thử lại."
        }
        return EvalResult(pct, passed, feedbacks, missed, msg)
    }

    fun wordSimilarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a + "s" == b || b + "s" == a) return 0.94
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1.0
        return 1.0 - (levenshtein(a, b).toDouble() / maxLen.toDouble())
    }

    fun levenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        val dp = IntArray(n + 1) { it }
        for (i in 1..m) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..n) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[n]
    }
}
