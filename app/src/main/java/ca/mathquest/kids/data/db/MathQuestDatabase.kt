package ca.mathquest.kids.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM child_profiles ORDER BY createdAtMillis")
    fun observeAll(): Flow<List<ChildProfileEntity>>

    @Query("SELECT * FROM child_profiles WHERE id = :id")
    suspend fun getById(id: Long): ChildProfileEntity?

    @Insert suspend fun insert(profile: ChildProfileEntity): Long
    @Upsert suspend fun upsert(profile: ChildProfileEntity)
    @Query("DELETE FROM child_profiles WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT * FROM child_profiles") suspend fun getAllOnce(): List<ChildProfileEntity>
}

@Dao
interface MasteryDao {
    @Query("SELECT * FROM skill_mastery WHERE profileId = :profileId")
    fun observeForProfile(profileId: Long): Flow<List<SkillMasteryEntity>>

    @Query("SELECT * FROM skill_mastery WHERE profileId = :profileId AND skillId = :skillId")
    suspend fun get(profileId: Long, skillId: String): SkillMasteryEntity?

    @Upsert suspend fun upsert(entity: SkillMasteryEntity)
    @Query("SELECT * FROM skill_mastery") suspend fun getAllOnce(): List<SkillMasteryEntity>
    @Query("DELETE FROM skill_mastery WHERE profileId = :profileId") suspend fun deleteForProfile(profileId: Long)
}

@Dao
interface AttemptDao {
    @Insert suspend fun insert(attempt: AttemptEntity): Long
    @Query("SELECT * FROM attempts WHERE profileId = :profileId ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecent(profileId: Long, limit: Int): Flow<List<AttemptEntity>>
    @Query("SELECT * FROM attempts") suspend fun getAllOnce(): List<AttemptEntity>
    @Query("DELETE FROM attempts WHERE profileId = :profileId") suspend fun deleteForProfile(profileId: Long)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM level_progress WHERE profileId = :profileId")
    fun observeForProfile(profileId: Long): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress WHERE profileId = :profileId AND levelId = :levelId")
    suspend fun get(profileId: Long, levelId: String): LevelProgressEntity?

    @Upsert suspend fun upsert(entity: LevelProgressEntity)
    @Query("SELECT * FROM level_progress") suspend fun getAllOnce(): List<LevelProgressEntity>
    @Query("DELETE FROM level_progress WHERE profileId = :profileId") suspend fun deleteForProfile(profileId: Long)
}

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallets WHERE profileId = :profileId")
    fun observe(profileId: Long): Flow<WalletEntity?>

    @Query("SELECT * FROM wallets WHERE profileId = :profileId")
    suspend fun get(profileId: Long): WalletEntity?

    @Upsert suspend fun upsert(entity: WalletEntity)
    @Query("SELECT * FROM wallets") suspend fun getAllOnce(): List<WalletEntity>
    @Query("DELETE FROM wallets WHERE profileId = :profileId") suspend fun deleteForProfile(profileId: Long)
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements WHERE profileId = :profileId")
    fun observeForProfile(profileId: Long): Flow<List<AchievementEntity>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(entity: AchievementEntity): Long
    @Query("SELECT * FROM achievements") suspend fun getAllOnce(): List<AchievementEntity>
    @Query("DELETE FROM achievements WHERE profileId = :profileId") suspend fun deleteForProfile(profileId: Long)
}

@Dao
interface DailyDao {
    @Query("SELECT * FROM daily_activity WHERE profileId = :profileId AND epochDay BETWEEN :fromDay AND :toDay ORDER BY epochDay")
    fun observeRange(profileId: Long, fromDay: Long, toDay: Long): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE profileId = :profileId AND epochDay = :epochDay")
    suspend fun get(profileId: Long, epochDay: Long): DailyActivityEntity?

    @Upsert suspend fun upsert(entity: DailyActivityEntity)
    @Query("SELECT * FROM daily_activity") suspend fun getAllOnce(): List<DailyActivityEntity>
    @Query("DELETE FROM daily_activity WHERE profileId = :profileId") suspend fun deleteForProfile(profileId: Long)
}

@Dao
interface CosmeticDao {
    @Query("SELECT * FROM cosmetic_unlocks WHERE profileId = :profileId")
    fun observeForProfile(profileId: Long): Flow<List<CosmeticUnlockEntity>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(entity: CosmeticUnlockEntity): Long
    @Query("SELECT * FROM cosmetic_unlocks") suspend fun getAllOnce(): List<CosmeticUnlockEntity>
    @Query("DELETE FROM cosmetic_unlocks WHERE profileId = :profileId") suspend fun deleteForProfile(profileId: Long)
}

@Dao
interface CompletionDao {
    @Query("SELECT * FROM processed_completions WHERE eventId = :eventId")
    suspend fun get(eventId: String): ProcessedCompletionEntity?
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(entity: ProcessedCompletionEntity): Long
    @Query("DELETE FROM processed_completions WHERE profileId = :profileId") suspend fun deleteForProfile(profileId: Long)
}

@Database(
    entities = [
        ChildProfileEntity::class, SkillMasteryEntity::class, AttemptEntity::class,
        LevelProgressEntity::class, WalletEntity::class, AchievementEntity::class,
        DailyActivityEntity::class, CosmeticUnlockEntity::class, ProcessedCompletionEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MathQuestDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun masteryDao(): MasteryDao
    abstract fun attemptDao(): AttemptDao
    abstract fun progressDao(): ProgressDao
    abstract fun walletDao(): WalletDao
    abstract fun achievementDao(): AchievementDao
    abstract fun dailyDao(): DailyDao
    abstract fun cosmeticDao(): CosmeticDao
    abstract fun completionDao(): CompletionDao

    companion object {
        const val NAME = "mathquest.db"
        // Version 1 is the first release schema. Future versions must add a
        // androidx.room.migration.Migration and register it in AppModule —
        // never use destructive migration for children's progress data.
    }
}
