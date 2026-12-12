package com.linguaflow.app.core.engine

import com.linguaflow.app.core.model.SrsCard
import kotlin.math.max
import kotlin.math.roundToInt

object SrsSm2Engine {

    enum class Rating(val quality: Int, val labelVi: String) {
        AGAIN(1, "Quên"),
        HARD(3, "Khó"),
        GOOD(4, "Nhớ"),
        EASY(5, "Dễ")
    }

    private const val DAY_MS = 86_400_000L
    private const val TEN_MIN_MS = 600_000L

    fun review(card: SrsCard, rating: Rating, nowMs: Long = System.currentTimeMillis()): SrsCard {
        val q = rating.quality
        val newEf = max(1.3, card.easeFactor + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))

        if (rating == Rating.AGAIN) {
            return card.copy(
                repetitions = 0,
                intervalDays = 0,
                easeFactor = newEf,
                nextReviewEpochMs = nowMs + TEN_MIN_MS,
                lapses = card.lapses + 1
            )
        }

        val nextReps = card.repetitions + 1
        val nextIntervalDays = when (rating) {
            Rating.HARD -> when (card.repetitions) {
                0 -> 1
                1 -> 2
                else -> max(card.intervalDays + 1, (card.intervalDays * 1.2).roundToInt())
            }
            Rating.GOOD -> when (card.repetitions) {
                0 -> 1
                1 -> 3
                2 -> 7
                else -> max(card.intervalDays + 1, (card.intervalDays * newEf).roundToInt())
            }
            Rating.EASY -> when (card.repetitions) {
                0 -> 4
                1 -> 7
                else -> max(card.intervalDays + 2, (card.intervalDays * newEf * 1.3).roundToInt())
            }
            Rating.AGAIN -> 0
        }

        return card.copy(
            repetitions = nextReps,
            intervalDays = nextIntervalDays,
            easeFactor = newEf,
            nextReviewEpochMs = nowMs + nextIntervalDays * DAY_MS
        )
    }

    fun getDueCards(deck: Collection<SrsCard>, nowMs: Long = System.currentTimeMillis()): List<SrsCard> {
        return deck.filter { it.nextReviewEpochMs <= nowMs }
            .sortedWith(compareBy<SrsCard> { it.nextReviewEpochMs }.thenByDescending { it.lapses })
    }

    fun previewIntervalLabel(card: SrsCard, rating: Rating): String {
        val simulated = review(card, rating, 0L)
        return if (simulated.intervalDays <= 0) "10 phút" else "${simulated.intervalDays} ngày"
    }
}
