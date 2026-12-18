package ca.mathquest.kids.domain.engine

/** Result of one finished level session, before rewards are applied. */
data class LevelOutcome(
    val questionsAnswered: Int,
    val correctAnswers: Int,
    val hintsUsed: Int,
    val durationSeconds: Int
) {
    val accuracy: Double
        get() = if (questionsAnswered == 0) 0.0 else correctAnswers.toDouble() / questionsAnswered
}

/** Pure reward rules. Applying them idempotently (once per completion event)
 *  is the repository's job — see ProcessedCompletionEntity. */
object RewardCalculator {

    /** Stars reward demonstrated understanding; every finisher gets at least
     *  the completion XP below, so effort is always recognised. */
    fun starsFor(outcome: LevelOutcome): Int = when {
        outcome.questionsAnswered == 0 -> 0
        outcome.accuracy >= 0.90 -> 3
        outcome.accuracy >= 0.70 -> 2
        outcome.accuracy >= 0.50 -> 1
        else -> 0
    }

    /** XP: 10 per correct answer + 20 for finishing + up to 10 no-hint bonus. */
    fun xpFor(outcome: LevelOutcome): Int {
        val base = outcome.correctAnswers * 10 + 20
        val hintBonus = if (outcome.hintsUsed == 0 && outcome.questionsAnswered > 0) 10 else 0
        return base + hintBonus
    }

    /** Coins: 5 per star + 15 bonus the first time a level is completed. */
    fun coinsFor(stars: Int, firstCompletion: Boolean): Int =
        stars * 5 + if (firstCompletion) 15 else 0

    /** Encouragement copy keyed to performance — never shaming. */
    fun celebrationMessage(outcome: LevelOutcome): String = when {
        outcome.accuracy >= 0.90 -> "Amazing! You're a math superstar! 🌟"
        outcome.accuracy >= 0.70 -> "Great thinking! You worked hard! 🎉"
        outcome.accuracy >= 0.50 -> "Good job finishing! Practise makes progress! 💪"
        else -> "You finished the adventure — that's what counts! Let's practise a little more together. 🌱"
    }
}
