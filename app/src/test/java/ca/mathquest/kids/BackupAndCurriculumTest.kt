package ca.mathquest.kids

import ca.mathquest.kids.data.backup.BackupCodec
import ca.mathquest.kids.data.backup.BackupData
import ca.mathquest.kids.data.db.AchievementEntity
import ca.mathquest.kids.data.db.AttemptEntity
import ca.mathquest.kids.data.db.ChildProfileEntity
import ca.mathquest.kids.data.db.CosmeticUnlockEntity
import ca.mathquest.kids.data.db.DailyActivityEntity
import ca.mathquest.kids.data.db.LevelProgressEntity
import ca.mathquest.kids.data.db.SkillMasteryEntity
import ca.mathquest.kids.data.db.WalletEntity
import ca.mathquest.kids.domain.curriculum.Curriculum
import ca.mathquest.kids.domain.engine.DailyChallenge
import ca.mathquest.kids.domain.model.AgeGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupAndCurriculumTest {

    private fun sampleData(): BackupData = BackupData(
        exportedAtMillis = 123456789L,
        profiles = listOf(
            ChildProfileEntity(7, "Captain | Nova \\ ⭐", "B", 3, "bg-beach", "hat-party", 1000L),
            ChildProfileEntity(9, "Pip", "A", 0, null, null, 2000L)
        ),
        masteries = listOf(
            SkillMasteryEntity(7, "addition", 20, 17, 2, 45000, "1,0,1,1", 3, 3, 19000, "forgot-carry=4")
        ),
        attempts = listOf(
            AttemptEntity(1, 7, "addition", "addition-B-1", true, false, 3200, null, 5000L),
            AttemptEntity(2, 7, "addition", "addition-B-1", false, true, 9100, "forgot-carry", 6000L)
        ),
        levelProgress = listOf(LevelProgressEntity(7, "addition-B-1", "addition", 3, 2, 7000L)),
        wallets = listOf(WalletEntity(7, 340, 55, 12), WalletEntity(9, 0, 0, 0)),
        achievements = listOf(AchievementEntity(7, "first-steps", 7000L)),
        daily = listOf(DailyActivityEntity(7, 19000, 600, 25, 2)),
        cosmetics = listOf(CosmeticUnlockEntity(7, "pet-cat", 8000L))
    )

    @Test
    fun backupRoundTripsExactly() {
        val original = sampleData()
        val restored = BackupCodec.parse(BackupCodec.serialize(original))
        assertEquals(original, restored)
    }

    @Test
    fun tamperedBackupIsRejected() {
        val text = BackupCodec.serialize(sampleData())
        val tampered = text.replaceFirst("340", "999")
        assertThrows(BackupCodec.BackupFormatException::class.java) { BackupCodec.parse(tampered) }
    }

    @Test
    fun nonBackupFileIsRejected() {
        assertThrows(BackupCodec.BackupFormatException::class.java) {
            BackupCodec.parse("hello world\n\nthis is not a backup")
        }
        assertThrows(BackupCodec.BackupFormatException::class.java) { BackupCodec.parse("") }
    }

    @Test
    fun truncatedBackupIsRejected() {
        val text = BackupCodec.serialize(sampleData())
        val truncated = text.lines().dropLast(3).joinToString("\n")
        assertThrows(BackupCodec.BackupFormatException::class.java) { BackupCodec.parse(truncated) }
    }

    @Test
    fun orphanProgressIsRejected() {
        val data = sampleData().copy(
            wallets = listOf(WalletEntity(999, 10, 10, 10))
        )
        assertThrows(BackupCodec.BackupFormatException::class.java) {
            BackupCodec.parse(BackupCodec.serialize(data))
        }
    }

    @Test
    fun backupWithNoProfilesIsRejected() {
        val data = sampleData().copy(
            profiles = emptyList(), masteries = emptyList(), attempts = emptyList(),
            levelProgress = emptyList(), wallets = emptyList(), achievements = emptyList(),
            daily = emptyList(), cosmetics = emptyList()
        )
        assertThrows(BackupCodec.BackupFormatException::class.java) {
            BackupCodec.parse(BackupCodec.serialize(data))
        }
    }

    // ---- Curriculum ----

    @Test
    fun levelLaddersAreConsistent() {
        for (group in AgeGroup.entries) {
            val allIds = mutableSetOf<String>()
            for (world in Curriculum.worldsFor(group)) {
                val levels = Curriculum.levelsFor(world.id, group)
                assertEquals(5, levels.size)
                assertEquals(listOf(1, 2, 3, 4, 5), levels.map { it.indexInWorld })
                assertTrue(levels.last().isBoss)
                levels.forEach { level ->
                    assertTrue("duplicate level id ${level.id}", allIds.add(level.id))
                    // Every level id must round-trip through the parser.
                    assertEquals(level.id, Curriculum.levelById(level.id)?.id)
                }
            }
        }
    }

    @Test
    fun unlockChainIsSequential() {
        val levels = Curriculum.levelsFor("jungle", AgeGroup.A)
        assertTrue(Curriculum.isUnlocked(levels[0], emptySet()))
        assertEquals(false, Curriculum.isUnlocked(levels[1], emptySet()))
        assertTrue(Curriculum.isUnlocked(levels[1], setOf(levels[0].id)))
        assertEquals(false, Curriculum.isUnlocked(levels[4], setOf(levels[0].id, levels[1].id, levels[2].id)))
        assertTrue(Curriculum.isUnlocked(levels[4], setOf(levels[0].id, levels[1].id, levels[2].id, levels[3].id)))
    }

    @Test
    fun groupASeesFewerWorldsThanOlderGroups() {
        val a = Curriculum.worldsFor(AgeGroup.A).size
        val b = Curriculum.worldsFor(AgeGroup.B).size
        assertTrue(a < b)
        assertEquals(10, b)
    }

    @Test
    fun dailyChallengeIsDeterministicPerDate() {
        val date = LocalDate.of(2026, 10, 22)
        val first = DailyChallenge.questionsFor(date, AgeGroup.B)
        val second = DailyChallenge.questionsFor(date, AgeGroup.B)
        assertEquals(first.map { it.prompt }, second.map { it.prompt })
        assertEquals(5, first.size)
        assertEquals("daily-B-2026-10-22", DailyChallenge.levelFor(date, AgeGroup.B).id)
        val nextDay = DailyChallenge.questionsFor(date.plusDays(1), AgeGroup.B)
        assertTrue(first.map { it.prompt } != nextDay.map { it.prompt })
    }
}
