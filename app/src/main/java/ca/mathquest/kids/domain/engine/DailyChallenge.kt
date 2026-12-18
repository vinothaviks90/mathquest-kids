package ca.mathquest.kids.domain.engine

import ca.mathquest.kids.domain.curriculum.Curriculum
import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.domain.model.GameMode
import ca.mathquest.kids.domain.model.LevelDef
import ca.mathquest.kids.domain.model.Question
import ca.mathquest.kids.domain.questions.Generators
import java.time.LocalDate
import kotlin.random.Random

/**
 * The daily challenge: one mixed-skill mini-adventure per day. Questions are
 * generated deterministically from the date, so the challenge is identical
 * all day, works offline, and needs no server. Completing it grants a coin
 * bonus through the normal (idempotent) completion path — the level id
 * embeds the date, so the bonus can only be earned once per day.
 */
object DailyChallenge {

    fun levelFor(date: LocalDate, group: AgeGroup): LevelDef = LevelDef(
        id = "daily-${group.id}-$date",
        worldId = "daily",
        group = group,
        indexInWorld = 1,
        title = "Daily Challenge ⭐",
        skill = Curriculum.skillsFor(group).first(),
        baseTier = 2,
        mode = GameMode.TAP_ANSWER,
        questionCount = 5,
        isBoss = false
    )

    fun questionsFor(date: LocalDate, group: AgeGroup): List<Question> {
        val rng = Random(date.toEpochDay() * 7919 + group.ordinal * 131)
        val skills = Curriculum.skillsFor(group).shuffled(rng).take(5)
        return skills.map { skill -> Generators.generate(skill, group, 2, rng) }
    }
}
