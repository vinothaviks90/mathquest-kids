package ca.mathquest.kids.data.repo

import androidx.room.withTransaction
import ca.mathquest.kids.data.db.AchievementEntity
import ca.mathquest.kids.data.db.AttemptEntity
import ca.mathquest.kids.data.db.CosmeticUnlockEntity
import ca.mathquest.kids.data.db.DailyActivityEntity
import ca.mathquest.kids.data.db.LevelProgressEntity
import ca.mathquest.kids.data.db.MathQuestDatabase
import ca.mathquest.kids.data.db.ProcessedCompletionEntity
import ca.mathquest.kids.data.db.SkillMasteryEntity
import ca.mathquest.kids.data.db.WalletEntity
import ca.mathquest.kids.domain.curriculum.Cosmetics
import ca.mathquest.kids.domain.engine.Achievements
import ca.mathquest.kids.domain.engine.AdaptiveEngine
import ca.mathquest.kids.domain.engine.CumulativeStats
import ca.mathquest.kids.domain.engine.LevelOutcome
import ca.mathquest.kids.domain.engine.RewardCalculator
import ca.mathquest.kids.domain.model.LevelDef
import ca.mathquest.kids.domain.model.Skill
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** What a processed completion actually granted (for the celebration screen). */
data class CompletionGrant(
    val alreadyProcessed: Boolean,
    val stars: Int,
    val xp: Int,
    val coins: Int,
    val firstCompletion: Boolean,
    val newAchievements: List<String> // achievement ids
)

/**
 * Owns all learning-progress state. The key operation, [completeLevel], is
 * idempotent: the completion event id is recorded in the same transaction as
 * the rewards, so re-processing the same event (crash, rotation, replay of a
 * saved state) grants nothing twice.
 */
class ProgressRepository(
    private val db: MathQuestDatabase
) {
    private val masteryDao get() = db.masteryDao()
    private val attemptDao get() = db.attemptDao()
    private val progressDao get() = db.progressDao()
    private val walletDao get() = db.walletDao()
    private val achievementDao get() = db.achievementDao()
    private val dailyDao get() = db.dailyDao()
    private val cosmeticDao get() = db.cosmeticDao()
    private val completionDao get() = db.completionDao()

    fun masteries(profileId: Long): Flow<List<SkillMasteryEntity>> = masteryDao.observeForProfile(profileId)
    fun levelProgress(profileId: Long): Flow<List<LevelProgressEntity>> = progressDao.observeForProfile(profileId)
    fun wallet(profileId: Long): Flow<WalletEntity?> = walletDao.observe(profileId)
    fun achievements(profileId: Long): Flow<List<AchievementEntity>> = achievementDao.observeForProfile(profileId)
    fun cosmetics(profileId: Long): Flow<List<CosmeticUnlockEntity>> = cosmeticDao.observeForProfile(profileId)
    fun recentAttempts(profileId: Long, limit: Int = 10): Flow<List<AttemptEntity>> = attemptDao.observeRecent(profileId, limit)
    fun dailyRange(profileId: Long, fromDay: Long, toDay: Long): Flow<List<DailyActivityEntity>> =
        dailyDao.observeRange(profileId, fromDay, toDay)

    suspend fun masteryFor(profileId: Long, skill: Skill): SkillMasteryEntity =
        masteryDao.get(profileId, skill.id) ?: SkillMasteryEntity(profileId, skill.id)

    /** Records one answered question and updates the skill's adaptive state. */
    suspend fun recordAttempt(
        profileId: Long, skill: Skill, levelId: String,
        correct: Boolean, hintUsed: Boolean, responseMs: Long, trapTag: String?
    ) {
        val today = LocalDate.now().toEpochDay()
        db.withTransaction {
            attemptDao.insert(
                AttemptEntity(
                    profileId = profileId, skillId = skill.id, levelId = levelId,
                    correct = correct, hintUsed = hintUsed, responseMs = responseMs,
                    trapTag = trapTag, timestampMillis = System.currentTimeMillis()
                )
            )
            val current = masteryFor(profileId, skill)
            val recent = (parseRecent(current.recentResults) + correct).takeLast(12)
            val traps = parseTraps(current.trapCounts).toMutableMap()
            if (!correct && trapTag != null) traps[trapTag] = (traps[trapTag] ?: 0) + 1
            val attempts = current.attempts + 1
            val correctCount = current.correct + if (correct) 1 else 0
            masteryDao.upsert(
                current.copy(
                    attempts = attempts,
                    correct = correctCount,
                    hintsUsed = current.hintsUsed + if (hintUsed) 1 else 0,
                    totalResponseMs = current.totalResponseMs + responseMs,
                    recentResults = recent.joinToString(",") { if (it) "1" else "0" },
                    tier = AdaptiveEngine.nextTier(current.tier, recent),
                    masteryLevel = AdaptiveEngine.masteryLevel(attempts, correctCount),
                    lastPracticedEpochDay = today,
                    trapCounts = traps.entries.joinToString(";") { "${it.key}=${it.value}" }
                )
            )
            val daily = dailyDao.get(profileId, today) ?: DailyActivityEntity(profileId, today)
            dailyDao.upsert(daily.copy(questionsAnswered = daily.questionsAnswered + 1))
        }
    }

    /**
     * Applies a level completion exactly once per [eventId].
     * Returns what was granted (zeros + alreadyProcessed=true for duplicates).
     */
    suspend fun completeLevel(
        eventId: String, profileId: Long, level: LevelDef,
        outcome: LevelOutcome, nowMillis: Long = System.currentTimeMillis()
    ): CompletionGrant {
        var grant = CompletionGrant(true, 0, 0, 0, false, emptyList())
        db.withTransaction {
            if (completionDao.get(eventId) != null) return@withTransaction // duplicate event — grant nothing
            completionDao.insert(ProcessedCompletionEntity(eventId, profileId, level.id, nowMillis))

            val existing = progressDao.get(profileId, level.id)
            val firstCompletion = existing == null
            val stars = RewardCalculator.starsFor(outcome)
            val xp = RewardCalculator.xpFor(outcome)
            val coins = RewardCalculator.coinsFor(stars, firstCompletion)
            val bestStars = maxOf(existing?.bestStars ?: 0, stars)

            progressDao.upsert(
                LevelProgressEntity(
                    profileId = profileId, levelId = level.id, worldId = level.worldId,
                    bestStars = bestStars,
                    completions = (existing?.completions ?: 0) + 1,
                    lastCompletedAtMillis = nowMillis
                )
            )
            val wallet = walletDao.get(profileId) ?: WalletEntity(profileId)
            val starDelta = bestStars - (existing?.bestStars ?: 0)
            walletDao.upsert(
                wallet.copy(
                    xp = wallet.xp + xp,
                    coins = wallet.coins + coins,
                    totalStars = wallet.totalStars + starDelta
                )
            )
            val today = LocalDate.now().toEpochDay()
            val daily = dailyDao.get(profileId, today) ?: DailyActivityEntity(profileId, today)
            dailyDao.upsert(daily.copy(activeSeconds = daily.activeSeconds + outcome.durationSeconds, sessions = daily.sessions + 1))

            val newAchievements = evaluateAchievements(profileId)
            grant = CompletionGrant(false, stars, xp, coins, firstCompletion, newAchievements)
        }
        return grant
    }

    /** Records time spent (called when a game session ends or is paused). */
    suspend fun recordActiveTime(profileId: Long, seconds: Int) {
        if (seconds <= 0) return
        val today = LocalDate.now().toEpochDay()
        val daily = dailyDao.get(profileId, today) ?: DailyActivityEntity(profileId, today)
        dailyDao.upsert(daily.copy(activeSeconds = daily.activeSeconds + seconds))
    }

    /** Buys a cosmetic with coins. Returns false if unaffordable/owned. */
    suspend fun buyCosmetic(profileId: Long, itemId: String): Boolean {
        val item = Cosmetics.item(itemId) ?: return false
        var bought = false
        db.withTransaction {
            val alreadyOwned = cosmeticDao.getAllOnce()
                .any { it.profileId == profileId && it.itemId == itemId }
            if (alreadyOwned) return@withTransaction
            val wallet = walletDao.get(profileId) ?: WalletEntity(profileId)
            if (wallet.coins < item.costCoins) return@withTransaction
            cosmeticDao.insert(CosmeticUnlockEntity(profileId, itemId, System.currentTimeMillis()))
            walletDao.upsert(wallet.copy(coins = wallet.coins - item.costCoins))
            bought = true
        }
        return bought
    }

    /** Deletes ALL progress rows for a profile (parent-controlled reset). */
    suspend fun resetProfile(profileId: Long) {
        db.withTransaction {
            masteryDao.deleteForProfile(profileId)
            attemptDao.deleteForProfile(profileId)
            progressDao.deleteForProfile(profileId)
            walletDao.deleteForProfile(profileId)
            achievementDao.deleteForProfile(profileId)
            dailyDao.deleteForProfile(profileId)
            cosmeticDao.deleteForProfile(profileId)
            completionDao.deleteForProfile(profileId)
        }
    }

    private suspend fun evaluateAchievements(profileId: Long): List<String> {
        val existingIds = achievementDao.getAllOnce()
            .filter { it.profileId == profileId }.map { it.achievementId }.toSet()
        val progressList = progressDao.getAllOnce().filter { it.profileId == profileId }
        val wallet = walletDao.get(profileId) ?: WalletEntity(profileId)
        val dailyList = dailyDao.getAllOnce().filter { it.profileId == profileId }
        val spentOnCosmetics = cosmeticDao.getAllOnce()
            .filter { it.profileId == profileId }
            .sumOf { Cosmetics.item(it.itemId)?.costCoins ?: 0 }
        val stats = CumulativeStats(
            totalStars = progressList.sumOf { it.bestStars },
            levelsCompleted = progressList.size,
            distinctWorldsCompleted = progressList.map { it.worldId }.distinct().size,
            totalXp = wallet.xp,
            // Coins ever earned = coins on hand + coins spent on cosmetics.
            totalCoinsEarned = wallet.coins + spentOnCosmetics,
            daysPlayed = dailyList.map { it.epochDay }.distinct().size,
            perfectLevels = progressList.count { it.bestStars >= 3 },
            questionsAnswered = dailyList.sumOf { it.questionsAnswered }
        )
        val new = Achievements.newlyUnlocked(stats, existingIds)
        val now = System.currentTimeMillis()
        new.forEach { achievementDao.insert(AchievementEntity(profileId, it.id, now)) }
        return new.map { it.id }
    }

    companion object {
        fun parseRecent(raw: String): List<Boolean> =
            if (raw.isBlank()) emptyList() else raw.split(",").map { it == "1" }

        fun parseTraps(raw: String): Map<String, Int> =
            if (raw.isBlank()) emptyMap()
            else raw.split(";").mapNotNull { part ->
                val eq = part.lastIndexOf('=')
                if (eq <= 0) null else part.substring(0, eq) to (part.substring(eq + 1).toIntOrNull() ?: 0)
            }.toMap()
    }
}
