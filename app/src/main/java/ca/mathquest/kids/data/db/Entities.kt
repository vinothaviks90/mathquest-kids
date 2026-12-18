package ca.mathquest.kids.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A child profile. Stores a parent-chosen nickname only — never a real
 *  name, email, or any contact information (child-privacy by design). */
@Entity(tableName = "child_profiles")
data class ChildProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nickname: String,
    val ageGroup: String, // AgeGroup.id
    val avatarId: Int = 0,
    val backgroundId: String? = null,
    val hatId: String? = null,
    val createdAtMillis: Long
)

@Entity(tableName = "skill_mastery", primaryKeys = ["profileId", "skillId"])
data class SkillMasteryEntity(
    val profileId: Long,
    val skillId: String,
    val attempts: Int = 0,
    val correct: Int = 0,
    val hintsUsed: Int = 0,
    val totalResponseMs: Long = 0,
    val recentResults: String = "", // comma-separated 0/1, oldest first, capped at 12
    val tier: Int = 1,
    val masteryLevel: Int = 0,
    val lastPracticedEpochDay: Long = 0,
    val trapCounts: String = "" // "tag=count;tag=count"
)

@Entity(tableName = "attempts")
data class AttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val skillId: String,
    val levelId: String,
    val correct: Boolean,
    val hintUsed: Boolean,
    val responseMs: Long,
    val trapTag: String? = null,
    val timestampMillis: Long
)

@Entity(tableName = "level_progress", primaryKeys = ["profileId", "levelId"])
data class LevelProgressEntity(
    val profileId: Long,
    val levelId: String,
    val worldId: String,
    val bestStars: Int = 0,
    val completions: Int = 0,
    val lastCompletedAtMillis: Long = 0
)

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey val profileId: Long,
    val xp: Int = 0,
    val coins: Int = 0,
    val totalStars: Int = 0
)

@Entity(tableName = "achievements", primaryKeys = ["profileId", "achievementId"])
data class AchievementEntity(
    val profileId: Long,
    val achievementId: String,
    val unlockedAtMillis: Long
)

@Entity(tableName = "daily_activity", primaryKeys = ["profileId", "epochDay"])
data class DailyActivityEntity(
    val profileId: Long,
    val epochDay: Long,
    val activeSeconds: Int = 0,
    val questionsAnswered: Int = 0,
    val sessions: Int = 0
)

@Entity(tableName = "cosmetic_unlocks", primaryKeys = ["profileId", "itemId"])
data class CosmeticUnlockEntity(
    val profileId: Long,
    val itemId: String,
    val purchasedAtMillis: Long
)

/** One row per processed level-completion event. Rewards are applied inside
 *  the same transaction that inserts this row, so a completion event can
 *  never pay out twice (duplicate-event protection). */
@Entity(tableName = "processed_completions")
data class ProcessedCompletionEntity(
    @PrimaryKey val eventId: String,
    val profileId: Long,
    val levelId: String,
    val processedAtMillis: Long
)
