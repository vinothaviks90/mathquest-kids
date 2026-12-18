package ca.mathquest.kids

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ca.mathquest.kids.data.db.MathQuestDatabase
import ca.mathquest.kids.data.repo.ProgressRepository
import ca.mathquest.kids.domain.curriculum.Curriculum
import ca.mathquest.kids.domain.engine.LevelOutcome
import ca.mathquest.kids.domain.model.AgeGroup
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented repository tests against an in-memory Room database
 * (require an emulator or device).
 */
@RunWith(AndroidJUnit4::class)
class ProgressRepositoryTest {

    private lateinit var db: MathQuestDatabase
    private lateinit var repo: ProgressRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, MathQuestDatabase::class.java).build()
        repo = ProgressRepository(db)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun duplicateCompletionEventGrantsRewardsOnlyOnce() = runBlocking {
        val profileId = db.profileDao().insert(
            ca.mathquest.kids.data.db.ChildProfileEntity(
                nickname = "Test", ageGroup = "B", avatarId = 0, createdAtMillis = 0L
            )
        )
        val level = Curriculum.levelById("jungle-B-1")!!
        val outcome = LevelOutcome(questionsAnswered = 8, correctAnswers = 8, hintsUsed = 0, durationSeconds = 120)

        val first = repo.completeLevel("event-1", profileId, level, outcome)
        val second = repo.completeLevel("event-1", profileId, level, outcome)

        assertEquals(false, first.alreadyProcessed)
        assertEquals(3, first.stars)
        assertTrue(second.alreadyProcessed)
        assertEquals(0, second.xp)
        assertEquals(0, second.coins)

        val wallet = db.walletDao().get(profileId)!!
        assertEquals(first.xp, wallet.xp)
        assertEquals(first.coins, wallet.coins)
        assertEquals(3, wallet.totalStars)

        // A genuinely new completion event pays again (replay), but stars do not double-count.
        val third = repo.completeLevel("event-2", profileId, level, outcome)
        assertEquals(false, third.alreadyProcessed)
        val walletAfter = db.walletDao().get(profileId)!!
        assertEquals(first.xp * 2, walletAfter.xp)
        assertEquals(3, walletAfter.totalStars)
    }

    @Test
    fun attemptsUpdateMasteryAndTier() = runBlocking {
        val profileId = db.profileDao().insert(
            ca.mathquest.kids.data.db.ChildProfileEntity(
                nickname = "Test2", ageGroup = "A", avatarId = 0, createdAtMillis = 0L
            )
        )
        repeat(8) {
            repo.recordAttempt(profileId, ca.mathquest.kids.domain.model.Skill.ADDITION, "addition-A-1",
                correct = true, hintUsed = false, responseMs = 2000, trapTag = null)
        }
        val mastery = repo.masteryFor(profileId, ca.mathquest.kids.domain.model.Skill.ADDITION)
        assertEquals(8, mastery.attempts)
        assertEquals(8, mastery.correct)
        assertTrue("tier should rise after 8/8 correct", mastery.tier >= 2)
        assertTrue(mastery.masteryLevel >= 1)
    }

    @Test
    fun profileResetClearsProgress() = runBlocking {
        val profileId = db.profileDao().insert(
            ca.mathquest.kids.data.db.ChildProfileEntity(
                nickname = "Test3", ageGroup = AgeGroup.A.id, avatarId = 0, createdAtMillis = 0L
            )
        )
        repo.recordAttempt(profileId, ca.mathquest.kids.domain.model.Skill.COUNTING, "jungle-A-1",
            correct = true, hintUsed = false, responseMs = 1000, trapTag = null)
        repo.resetProfile(profileId)
        val mastery = repo.masteryFor(profileId, ca.mathquest.kids.domain.model.Skill.COUNTING)
        assertEquals(0, mastery.attempts)
    }
}
