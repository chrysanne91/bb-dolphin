package vn.bbdolphin.offline.domain

import kotlin.math.max

enum class SrsReviewRating {
    FORGOT,
    HARD,
    MASTERED
}

data class VocabCard(
    val word: String,
    val meaning: String,
    val example: String = "",
    val source: String = "Kho từ",
    val boxLevel: Int = 0,
    val dueAtMillis: Long = 0L,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val lastReviewedMillis: Long = 0L
) {
    fun isDue(nowMillis: Long): Boolean = dueAtMillis <= nowMillis

    fun priorityScore(nowMillis: Long): Int {
        val dueBonus = if (isDue(nowMillis)) 100 else 0
        val wrongWeight = wrongCount * 25
        val masteryPenalty = (4 - boxLevel.coerceIn(0, 4)) * 12
        return dueBonus + wrongWeight + masteryPenalty
    }
}

data class AiFeedbackRecord(
    val inputSentence: String,
    val correctedSentence: String,
    val errorCount: Int,
    val suggestionCount: Int,
    val tipVi: String,
    val timestampMillis: Long
)

data class WeakPromptStat(
    val prompt: String,
    val target: String,
    val source: String,
    val attempts: Int,
    val failures: Int,
    val lastScore: Int,
    val lastSeenMillis: Long
) {
    fun priorityScore(): Int {
        val scoreDeficit = (100 - lastScore.coerceIn(0, 100))
        val failureBoost = failures * 20
        return scoreDeficit + failureBoost
    }
}

object LearningHelpers {
    private const val ONE_MINUTE_MS = 60_000L
    private const val ONE_DAY_MS = 86_400_000L

    fun nextSrsState(card: VocabCard, rating: SrsReviewRating, nowMillis: Long): VocabCard {
        return when (rating) {
            SrsReviewRating.FORGOT -> card.copy(
                boxLevel = 0,
                dueAtMillis = nowMillis + 10 * ONE_MINUTE_MS,
                wrongCount = card.wrongCount + 1,
                lastReviewedMillis = nowMillis
            )
            SrsReviewRating.HARD -> {
                val nextBox = max(1, card.boxLevel)
                card.copy(
                    boxLevel = nextBox,
                    dueAtMillis = nowMillis + ONE_DAY_MS,
                    correctCount = card.correctCount + 1,
                    lastReviewedMillis = nowMillis
                )
            }
            SrsReviewRating.MASTERED -> {
                val nextBox = (card.boxLevel + 1).coerceAtMost(4)
                val intervalDays = when (nextBox) {
                    1 -> 1L
                    2 -> 3L
                    3 -> 7L
                    else -> 21L
                }
                card.copy(
                    boxLevel = nextBox,
                    dueAtMillis = nowMillis + intervalDays * ONE_DAY_MS,
                    correctCount = card.correctCount + 1,
                    lastReviewedMillis = nowMillis
                )
            }
        }
    }

    fun tokenizeForTiles(sentence: String): List<String> {
        return sentence
            .trim()
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    fun normalizeTilesAnswer(tokens: List<String>): String =
        tokens.joinToString(" ").replace(Regex("\\s+"), " ").trim()
}
