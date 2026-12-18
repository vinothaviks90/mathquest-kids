package ca.mathquest.kids.domain.engine

import ca.mathquest.kids.domain.model.Skill

/** Snapshot of one skill's tracked performance (mirrors the Room entity but
 *  lives in the domain layer so the engine stays unit-testable). */
data class SkillSnapshot(
    val skill: Skill,
    val attempts: Int,
    val correct: Int,
    val hintsUsed: Int,
    val recentResults: List<Boolean>, // oldest first, most recent last
    val tier: Int,
    val masteryLevel: Int,
    val lastPracticedEpochDay: Long,
    val trapCounts: Map<String, Int> = emptyMap()
) {
    val accuracy: Double get() = if (attempts == 0) 0.0 else correct.toDouble() / attempts
}

/**
 * Transparent rule-based adaptive engine (no AI, no network).
 * Rules, applied per skill:
 *  - mastery level 0..5 from volume + accuracy,
 *  - difficulty tier rises after consistent success, falls after struggle,
 *  - visual hints are offered when recent accuracy drops,
 *  - recommendations prefer low-mastery, least-recently-practised skills
 *    (spaced practice).
 */
object AdaptiveEngine {

    const val MIN_TIER = 1
    const val MAX_TIER = 5

    /** Mastery: needs both enough attempts and high accuracy. */
    fun masteryLevel(attempts: Int, correct: Int): Int {
        if (attempts <= 0) return 0
        val acc = correct.toDouble() / attempts
        return when {
            attempts >= 40 && acc >= 0.90 -> 5
            attempts >= 30 && acc >= 0.85 -> 4
            attempts >= 20 && acc >= 0.80 -> 3
            attempts >= 12 && acc >= 0.70 -> 2
            attempts >= 5 && acc >= 0.50 -> 1
            else -> 0
        }
    }

    /**
     * Tier adjustment from the recent window:
     *  - last 8+ answers with >= 87.5% correct → tier + 1
     *  - last 6 answers with < 50% correct → tier − 1
     *  - otherwise unchanged (mixed performance maintains the level).
     */
    fun nextTier(currentTier: Int, recentResults: List<Boolean>): Int {
        val recent8 = recentResults.takeLast(8)
        if (recent8.size == 8 && recent8.count { it } >= 7) {
            return (currentTier + 1).coerceAtMost(MAX_TIER)
        }
        val recent6 = recentResults.takeLast(6)
        if (recent6.size == 6 && recent6.count { it } < 3) {
            return (currentTier - 1).coerceAtLeast(MIN_TIER)
        }
        return currentTier
    }

    /** Struggling if the last 6 answers are below 60% correct. */
    fun isStruggling(recentResults: List<Boolean>): Boolean {
        val recent = recentResults.takeLast(6)
        if (recent.size < 4) return false
        return recent.count { it }.toDouble() / recent.size < 0.6
    }

    /** A trap repeated 3+ times is treated as a misconception, not a slip. */
    fun misconceptions(trapCounts: Map<String, Int>): List<String> =
        trapCounts.filterValues { it >= 3 }.keys.sorted()

    /**
     * Spaced-practice recommendation: among the group's skills, pick the one
     * with the lowest mastery; break ties by least recently practised.
     * Returns null only when every skill is mastered (level 5).
     */
    fun recommendNext(snapshots: List<SkillSnapshot>, allowedSkills: List<Skill>): Skill? {
        val candidates = snapshots.filter { it.skill in allowedSkills && it.masteryLevel < 5 }
        if (candidates.isEmpty()) return null
        return candidates.minWithOrNull(
            compareBy({ it.masteryLevel }, { it.lastPracticedEpochDay }, { -it.attempts })
        )?.skill
    }

    /** Friendly per-skill status line for the parent dashboard. */
    fun statusLabel(snapshot: SkillSnapshot): String = when {
        snapshot.attempts == 0 -> "Not started yet"
        snapshot.masteryLevel >= 4 -> "Mastered 🌟"
        snapshot.masteryLevel >= 2 -> "Doing well"
        isStruggling(snapshot.recentResults) -> "Needs practice"
        snapshot.accuracy >= 0.7 -> "Learning steadily"
        else -> "Needs practice"
    }
}
