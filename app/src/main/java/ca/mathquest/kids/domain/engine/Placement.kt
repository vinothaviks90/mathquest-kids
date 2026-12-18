package ca.mathquest.kids.domain.engine

import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.domain.model.Question
import ca.mathquest.kids.domain.model.Skill
import ca.mathquest.kids.domain.questions.Generators
import kotlin.random.Random

/**
 * Short, friendly placement assessment: 8 questions that span the three age
 * bands. The result suggests a starting group — parents can always override
 * it on the age-selection screen.
 */
object Placement {

    private val PLAN: List<Pair<Skill, AgeGroup>> = listOf(
        Skill.COUNTING to AgeGroup.A,
        Skill.ADDITION to AgeGroup.A,
        Skill.COMPARISON to AgeGroup.A,
        Skill.ADDITION to AgeGroup.B,
        Skill.MULTIPLICATION to AgeGroup.B,
        Skill.FRACTIONS to AgeGroup.B,
        Skill.MULTIPLICATION to AgeGroup.C,
        Skill.DECIMALS to AgeGroup.C
    )

    fun questions(rng: Random): List<Question> =
        PLAN.map { (skill, band) -> Generators.generate(skill, band, 2, rng) }

    /**
     * Scoring: each band contributes up to its question count. A child who
     * answers most of a band's questions correctly is placed in the NEXT
     * band (they are ready for more challenge); otherwise in that band.
     * Never places below A or above C.
     */
    fun suggestedGroup(correctByBand: Map<AgeGroup, Pair<Int, Int>>): AgeGroup {
        fun passes(band: AgeGroup): Boolean {
            val (correct, total) = correctByBand[band] ?: return false
            return total > 0 && correct.toDouble() / total >= 0.66
        }
        return when {
            passes(AgeGroup.C) -> AgeGroup.C
            passes(AgeGroup.B) -> AgeGroup.C
            passes(AgeGroup.A) -> AgeGroup.B
            else -> AgeGroup.A
        }
    }

    /** Bands in the order questions are asked (index ranges for scoring). */
    val BAND_ORDER: List<AgeGroup> = listOf(AgeGroup.A, AgeGroup.B, AgeGroup.C)
    fun bandOf(index: Int): AgeGroup = PLAN[index].second
}
