package ca.mathquest.kids.domain.engine

/** Achievement definitions. Unlock rules are evaluated against a child's
 *  cumulative stats after every level completion. */
data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val symbol: String
)

data class CumulativeStats(
    val totalStars: Int,
    val levelsCompleted: Int,
    val distinctWorldsCompleted: Int,
    val totalXp: Int,
    val totalCoinsEarned: Int,
    val daysPlayed: Int,
    val perfectLevels: Int,
    val questionsAnswered: Int
)

object Achievements {
    val ALL: List<AchievementDef> = listOf(
        AchievementDef("first-steps", "First Steps", "Finish your first level", "👣"),
        AchievementDef("star-10", "Star Collector", "Earn 10 stars", "⭐"),
        AchievementDef("star-30", "Superstar", "Earn 30 stars", "🌟"),
        AchievementDef("explorer-3", "Math Explorer", "Finish levels in 3 different worlds", "🧭"),
        AchievementDef("explorer-6", "World Traveller", "Finish levels in 6 different worlds", "🗺️"),
        AchievementDef("perfect-1", "Perfect Level", "Finish a level with 3 stars", "💎"),
        AchievementDef("perfect-5", "Perfectionist", "Finish 5 levels with 3 stars", "👑"),
        AchievementDef("xp-500", "XP Hero", "Earn 500 XP", "⚡"),
        AchievementDef("coins-100", "Coin Saver", "Earn 100 coins in total", "🪙"),
        AchievementDef("days-3", "Learning Habit", "Learn on 3 different days", "📅"),
        AchievementDef("questions-100", "Brain Builder", "Answer 100 questions", "🧠")
    )

    fun newlyUnlocked(stats: CumulativeStats, alreadyUnlocked: Set<String>): List<AchievementDef> =
        ALL.filter { it.id !in alreadyUnlocked && isEarned(it.id, stats) }

    fun isEarned(id: String, s: CumulativeStats): Boolean = when (id) {
        "first-steps" -> s.levelsCompleted >= 1
        "star-10" -> s.totalStars >= 10
        "star-30" -> s.totalStars >= 30
        "explorer-3" -> s.distinctWorldsCompleted >= 3
        "explorer-6" -> s.distinctWorldsCompleted >= 6
        "perfect-1" -> s.perfectLevels >= 1
        "perfect-5" -> s.perfectLevels >= 5
        "xp-500" -> s.totalXp >= 500
        "coins-100" -> s.totalCoinsEarned >= 100
        "days-3" -> s.daysPlayed >= 3
        "questions-100" -> s.questionsAnswered >= 100
        else -> false
    }
}
