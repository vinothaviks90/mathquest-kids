package ca.mathquest.kids

import ca.mathquest.kids.domain.engine.Achievements
import ca.mathquest.kids.domain.engine.AdaptiveEngine
import ca.mathquest.kids.domain.engine.CumulativeStats
import ca.mathquest.kids.domain.engine.LevelOutcome
import ca.mathquest.kids.domain.engine.Placement
import ca.mathquest.kids.domain.engine.RewardCalculator
import ca.mathquest.kids.domain.engine.SkillSnapshot
import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.domain.model.Skill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EngineTest {

    // ---- Adaptive engine ----

    @Test
    fun masteryNeedsVolumeAndAccuracy() {
        assertEquals(0, AdaptiveEngine.masteryLevel(0, 0))
        assertEquals(0, AdaptiveEngine.masteryLevel(4, 4))           // too few attempts
        assertEquals(1, AdaptiveEngine.masteryLevel(5, 3))           // 60%
        assertEquals(2, AdaptiveEngine.masteryLevel(12, 9))          // 75%
        assertEquals(3, AdaptiveEngine.masteryLevel(20, 17))         // 85%
        assertEquals(4, AdaptiveEngine.masteryLevel(30, 27))         // 90%… but rule needs 85% at 30 → 4
        assertEquals(5, AdaptiveEngine.masteryLevel(40, 38))         // 95%
        assertEquals(0, AdaptiveEngine.masteryLevel(40, 10))         // volume without accuracy
    }

    @Test
    fun tierRisesAfterConsistentSuccess() {
        val recent = List(8) { true }
        assertEquals(3, AdaptiveEngine.nextTier(2, recent))
        assertEquals(5, AdaptiveEngine.nextTier(5, recent)) // capped
    }

    @Test
    fun tierFallsAfterStruggle() {
        val recent = listOf(false, true, false, false, true, false) // 2/6 correct
        assertEquals(1, AdaptiveEngine.nextTier(2, recent))
        assertEquals(1, AdaptiveEngine.nextTier(1, recent)) // floored
    }

    @Test
    fun tierStaysWhenMixedOrTooLittleData() {
        val mixed = listOf(true, false, true, true, false, true, false, true) // 5/8
        assertEquals(3, AdaptiveEngine.nextTier(3, mixed))
        assertEquals(3, AdaptiveEngine.nextTier(3, listOf(true, true)))
        assertEquals(3, AdaptiveEngine.nextTier(3, emptyList()))
    }

    @Test
    fun strugglingDetection() {
        assertTrue(AdaptiveEngine.isStruggling(listOf(false, false, true, false)))
        assertFalse(AdaptiveEngine.isStruggling(listOf(true, true, false, true)))
        assertFalse(AdaptiveEngine.isStruggling(listOf(false, false))) // too little data
    }

    @Test
    fun misconceptionNeedsThreeRepeats() {
        assertEquals(
            listOf("forgot-carry"),
            AdaptiveEngine.misconceptions(mapOf("forgot-carry" to 3, "off-by-one" to 2))
        )
        assertTrue(AdaptiveEngine.misconceptions(mapOf("x" to 1)).isEmpty())
    }

    @Test
    fun recommendationPrefersLowMasteryThenLeastRecent() {
        val snapshots = listOf(
            SkillSnapshot(Skill.ADDITION, 20, 18, 0, listOf(true), 2, 3, lastPracticedEpochDay = 100),
            SkillSnapshot(Skill.SUBTRACTION, 20, 10, 0, listOf(false), 1, 1, lastPracticedEpochDay = 90),
            SkillSnapshot(Skill.COUNTING, 20, 10, 0, listOf(false), 1, 1, lastPracticedEpochDay = 80)
        )
        assertEquals(Skill.COUNTING, AdaptiveEngine.recommendNext(snapshots, Skill.entries))
        // Not allowed outside the group's skills.
        assertEquals(Skill.SUBTRACTION, AdaptiveEngine.recommendNext(snapshots, listOf(Skill.SUBTRACTION)))
        // Everything mastered → no recommendation.
        val mastered = snapshots.map { it.copy(masteryLevel = 5) }
        assertNull(AdaptiveEngine.recommendNext(mastered, Skill.entries))
    }

    // ---- Rewards ----

    @Test
    fun starsFollowAccuracyBands() {
        assertEquals(3, RewardCalculator.starsFor(LevelOutcome(10, 9, 0, 60)))
        assertEquals(3, RewardCalculator.starsFor(LevelOutcome(10, 10, 0, 60)))
        assertEquals(2, RewardCalculator.starsFor(LevelOutcome(10, 7, 0, 60)))
        assertEquals(1, RewardCalculator.starsFor(LevelOutcome(10, 5, 0, 60)))
        assertEquals(0, RewardCalculator.starsFor(LevelOutcome(10, 4, 0, 60)))
        assertEquals(0, RewardCalculator.starsFor(LevelOutcome(0, 0, 0, 0)))
    }

    @Test
    fun xpAndCoinsRules() {
        val outcome = LevelOutcome(10, 8, 0, 60)
        assertEquals(8 * 10 + 20 + 10, RewardCalculator.xpFor(outcome)) // no-hint bonus
        val withHints = LevelOutcome(10, 8, 2, 60)
        assertEquals(8 * 10 + 20, RewardCalculator.xpFor(withHints))
        assertEquals(2 * 5 + 15, RewardCalculator.coinsFor(2, firstCompletion = true))
        assertEquals(2 * 5, RewardCalculator.coinsFor(2, firstCompletion = false))
        assertEquals(15, RewardCalculator.coinsFor(0, firstCompletion = true))
    }

    @Test
    fun celebrationMessagesAreNeverNegative() {
        val low = LevelOutcome(10, 0, 0, 60)
        assertTrue(RewardCalculator.celebrationMessage(low).contains("counts"))
    }

    // ---- Achievements ----

    @Test
    fun achievementsUnlockAtThresholds() {
        val base = CumulativeStats(0, 0, 0, 0, 0, 0, 0, 0)
        assertTrue(Achievements.newlyUnlocked(base, emptySet()).isEmpty())
        val afterFirst = base.copy(levelsCompleted = 1, totalStars = 3, perfectLevels = 1, distinctWorldsCompleted = 1)
        val ids = Achievements.newlyUnlocked(afterFirst, emptySet()).map { it.id }
        assertTrue("first-steps" in ids && "perfect-1" in ids)
        assertFalse("star-10" in ids)
        // Already-unlocked achievements are not returned again.
        val again = Achievements.newlyUnlocked(afterFirst, ids.toSet())
        assertTrue(again.isEmpty())
    }

    // ---- Placement ----

    @Test
    fun placementScoring() {
        // No passes → A
        assertEquals(AgeGroup.A, Placement.suggestedGroup(mapOf(
            AgeGroup.A to (1 to 3), AgeGroup.B to (0 to 3), AgeGroup.C to (0 to 2))))
        // Passing A only → B
        assertEquals(AgeGroup.B, Placement.suggestedGroup(mapOf(
            AgeGroup.A to (2 to 3), AgeGroup.B to (1 to 3), AgeGroup.C to (0 to 2))))
        // Passing B → C
        assertEquals(AgeGroup.C, Placement.suggestedGroup(mapOf(
            AgeGroup.A to (3 to 3), AgeGroup.B to (2 to 3), AgeGroup.C to (0 to 2))))
        // Passing C → stays C
        assertEquals(AgeGroup.C, Placement.suggestedGroup(mapOf(
            AgeGroup.A to (3 to 3), AgeGroup.B to (3 to 3), AgeGroup.C to (2 to 2))))
    }

    @Test
    fun placementHasEightQuestionsAcrossBands() {
        val qs = Placement.questions(Random(7))
        assertEquals(8, qs.size)
        assertEquals(AgeGroup.A, Placement.bandOf(0))
        assertEquals(AgeGroup.B, Placement.bandOf(4))
        assertEquals(AgeGroup.C, Placement.bandOf(7))
    }
}
