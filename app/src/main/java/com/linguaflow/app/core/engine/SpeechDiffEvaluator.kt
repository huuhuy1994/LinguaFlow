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

    /** Gõ lại câu: phải đủ và đúng từng từ, chỉ bỏ qua chữ hoa, dấu câu và cách viết tắt. */
    fun sameWords(target: String, typed: String): Boolean = normalize(target).let { it.isNotEmpty() && it == normalize(typed) }

    /**
     * Chấm câu bé vừa nói. Đạt khi nói đủ mọi từ của câu mẫu, đúng thứ tự.
     * Chỉ châm chước: thiếu a, an, the với bé nhỏ; từ đồng âm mà máy nghe ghi khác chữ (see – sea); thêm hoặc thiếu "s" ở cuối.
     * Nói sang từ khác ("car" thay cho "cat"), bỏ sót từ, hay đọc một tràng nhiều từ cho trúng thì chưa đạt.
     */
    fun evaluate(
        targetSentence: String,
        spokenText: String,
        kidFriendly: Boolean = true,
        acceptedAlts: List<String> = emptyList()
    ): EvalResult {
        val target = normalize(targetSentence)
        val spoken = normalize(spokenText)
        if (target.isEmpty()) return EvalResult(0, false, emptyList(), emptyList(), "Bé nói lại nhé!")

        for (alt in acceptedAlts) {
            val wanted = normalize(alt)
            if (wanted.isNotEmpty() && covers(wanted, spoken) && !babbling(wanted, spoken)) {
                return EvalResult(100, true, target.map { WordFeedback(it, it, TokenStatus.CORRECT) }, emptyList(), "Siêu đỉnh luôn bé ơi! 🌟")
            }
        }

        val matched = align(target, spoken)
        val used = matched.filterNotNull().toSet()
        val missed = mutableListOf<String>()
        var heard = 0
        val feedbacks = target.mapIndexed { i, word ->
            val at = matched[i]
            if (at != null) { heard++; WordFeedback(word, spoken[at], TokenStatus.CORRECT) }
            else {
                if (!(kidFriendly && word in ARTICLES)) missed.add(word)
                val near = spoken.indices.filter { it !in used }.maxByOrNull { wordSimilarity(word, spoken[it]) }?.takeIf { wordSimilarity(word, spoken[it]) >= 0.5 }
                WordFeedback(word, near?.let { spoken[it] }, if (near != null) TokenStatus.CLOSE else TokenStatus.MISSING)
            }
        }
        val pct = heard * 100 / target.size
        val tooMuch = babbling(target, spoken)
        val passed = heard > 0 && missed.isEmpty() && !tooMuch
        val msg = when {
            passed && pct == 100 -> "Siêu đỉnh luôn bé ơi! 🌟"
            passed -> "Bé nói hay lắm! 🎉"
            tooMuch && missed.isEmpty() -> "Bé chỉ nói đúng “$targetSentence” thôi nhé!"
            else -> "Chưa nghe thấy: ${missed.joinToString(", ")}. Nghe rùa đọc chậm 🐢 rồi nói lại nhé!"
        }
        return EvalResult(pct, passed, feedbacks, missed, msg)
    }

    private val ARTICLES = setOf("a", "an", "the")
    /** Từ đệm bé hay nói thêm: "It is a cat" khi được hỏi "cat". */
    private val FILLERS = ARTICLES + setOf("it", "is", "this", "that", "i", "see", "say", "um", "uh", "ah", "oh", "yes", "ok", "okay", "and")

    /** Nhóm từ đọc giống nhau, máy nghe có thể ghi ra chữ nào cũng được. */
    private val SOUND_ALIKE: Map<String, Int> = listOf(
        "see sea c", "two to too", "four for", "eight ate", "one won", "red read", "blue blew", "eye i", "ear year", "son sun", "hi high", "buy by bye",
        "flower flour", "hair hare", "bear bare", "pear pair", "meat meet", "tail tale", "deer dear", "knight night", "know no", "write right", "wear where",
        "plane plain", "road rode", "sail sale", "week weak", "whale wail", "witch which", "wood would", "nose knows", "rain reign", "bee be", "tea t", "hour our",
        "hole whole", "mail male", "new knew", "piece peace", "their there", "threw through", "ant aunt", "bored board", "break brake", "cell sell", "heel heal",
        "mum mom mam", "grey gray", "colour color", "favourite favorite", "pyjamas pajamas", "aeroplane airplane", "tyre tire"
    ).flatMapIndexed { i, g -> g.split(' ').map { it to i } }.toMap()

    fun soundsLike(a: String, b: String): Boolean = a == b || a + "s" == b || b + "s" == a || a + "es" == b || b + "es" == a ||
        SOUND_ALIKE[a]?.let { it == SOUND_ALIKE[b] } == true || minOf(a.length, b.length) >= 7 && levenshtein(a, b) <= 1

    /** Ghép từng từ của câu mẫu với từ nghe được, giữ đúng thứ tự và ghép được nhiều nhất. */
    private fun align(target: List<String>, spoken: List<String>): List<Int?> {
        val best = Array(target.size + 1) { IntArray(spoken.size + 1) }
        for (i in target.indices.reversed()) for (j in spoken.indices.reversed()) {
            best[i][j] = maxOf(best[i + 1][j], best[i][j + 1], if (soundsLike(target[i], spoken[j])) best[i + 1][j + 1] + 1 else 0)
        }
        val out = MutableList<Int?>(target.size) { null }
        var i = 0
        var j = 0
        while (i < target.size && j < spoken.size) {
            if (soundsLike(target[i], spoken[j]) && best[i][j] == best[i + 1][j + 1] + 1) { out[i] = j; i++; j++ }
            else if (best[i + 1][j] >= best[i][j + 1]) i++ else j++
        }
        return out
    }

    private fun covers(target: List<String>, spoken: List<String>): Boolean = align(target, spoken).all { it != null }

    /** Đọc thừa quá nhiều từ không liên quan: đoán mò cho trúng chứ không phải nói đúng. */
    private fun babbling(target: List<String>, spoken: List<String>): Boolean {
        val extra = spoken.count { w -> w !in FILLERS && target.none { soundsLike(it, w) } }
        return extra > maxOf(1, target.size / 3)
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
