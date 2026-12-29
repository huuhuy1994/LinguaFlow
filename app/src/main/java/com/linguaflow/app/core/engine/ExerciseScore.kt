package com.linguaflow.app.core.engine

import kotlin.math.ceil

/**
 * Điểm của một buổi luyện. Một nguyên tắc: chỉ tính những gì bé làm đúng.
 * - Đúng ngay lần đầu: trọn điểm. Sai rồi mới chọn đúng: không có điểm.
 * - Câu sai được hỏi lại cuối buổi, đúng lúc đó thì gỡ được nửa điểm.
 * - Dưới mức đạt thì buổi luyện chưa được tính: không sao, không qua bài, không tính nhiệm vụ trong ngày.
 */
class ExerciseScore(private val passMark: Double = PASS) {

    /** Số câu đúng ngay lần đầu. */
    var right = 0
        private set
    /** Số câu gỡ lại được ở lượt hỏi lại. */
    var fixed = 0
        private set

    /** [weight]: câu nối từ tính theo số cặp, câu khác là 1. [mistakes]: số lần chọn sai trong câu. */
    fun add(ok: Boolean, weight: Int = 1, mistakes: Int = 0, retry: Boolean = false): Int {
        val got = if (!ok) 0 else if (weight > 1) (weight - mistakes).coerceAtLeast(0) else if (mistakes == 0) 1 else 0
        if (retry) { if (got == weight) fixed++ } else right += got
        return got
    }

    fun ratio(total: Int): Double = if (total <= 0) 0.0 else ((right + fixed * 0.5) / total).coerceAtMost(1.0)

    fun passed(total: Int): Boolean = ratio(total) >= passMark - 1e-9

    /** 0 sao nghĩa là chưa đạt. */
    fun stars(total: Int): Int {
        if (!passed(total)) return 0
        val r = ratio(total) + 1e-9
        return if (r >= 0.85) 3 else if (r >= 0.7) 2 else 1
    }

    /** Số câu cần đúng để đạt. */
    fun needed(total: Int): Int = ceil(total * passMark - 1e-9).toInt()

    companion object {
        const val PASS = 0.6
        const val PATH_TEST_PASS = 0.7
    }
}
