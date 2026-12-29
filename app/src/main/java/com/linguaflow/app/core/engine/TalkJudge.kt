package com.linguaflow.app.core.engine

/**
 * Lingua hỏi, bé trả lời bằng giọng nói: câu trả lời phải hợp với câu hỏi thì mới sang câu sau.
 * Nhận ba kiểu: đúng một câu gợi ý; chỉ nói từ chính ("Dogs!"); hoặc cùng mẫu câu với một từ khác
 * cùng nhóm ("I like elephants" khi gợi ý là chó, mèo, thỏ).
 */
object TalkJudge {

    /** [topicOf]: nhóm của một từ trong từ điển, ví dụ "dog" thuộc "Động vật". Trả về câu gợi ý khớp, null nếu chưa hợp. */
    fun match(spoken: String, hints: List<String>, topicOf: (String) -> String? = { null }): String? {
        val said = SpeechDiffEvaluator.normalize(spoken)
        if (said.isEmpty()) return null
        hints.firstOrNull { SpeechDiffEvaluator.evaluate(it, spoken, kidFriendly = true).passed }?.let { return it }

        val keys = hints.associateWith { h -> SpeechDiffEvaluator.normalize(h).filter { it !in COMMON } }
        val content = said.filter { it !in COMMON }
        if (content.isEmpty() || content.size > 4) return null
        // Chỉ nói từ chính của một gợi ý
        keys.entries.firstOrNull { (_, k) -> k.isNotEmpty() && k.all { w -> content.any { SpeechDiffEvaluator.soundsLike(w, it) } } }?.let { return it.key }
        // Cùng nhóm với từ chính của gợi ý
        for ((hint, k) in keys) {
            val wanted = k.mapNotNull { topicOf(it) ?: topicOf(it.removeSuffix("s")) }.toSet()
            if (wanted.isNotEmpty() && content.any { (topicOf(it) ?: topicOf(it.removeSuffix("s"))) in wanted }) return hint
        }
        return null
    }

    private val COMMON = setOf(
        "i", "am", "is", "are", "it", "a", "an", "the", "my", "me", "you", "to", "in", "on", "of", "and", "do", "by", "for", "with", "that", "this", "so",
        "like", "love", "want", "have", "see", "go", "ride", "play", "please", "let", "us", "very", "yes", "no", "not"
    )
}
