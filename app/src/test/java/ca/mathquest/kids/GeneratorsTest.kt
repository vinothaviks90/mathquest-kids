package ca.mathquest.kids

import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.domain.model.Skill
import ca.mathquest.kids.domain.model.Visual
import ca.mathquest.kids.domain.questions.Generators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GeneratorsTest {

    private fun gen(skill: Skill, group: AgeGroup, tier: Int, seed: Int) =
        Generators.generate(skill, group, tier, Random(seed))

    @Test
    fun additionAnswersAreAlwaysCorrect() {
        val pattern = Regex("""What is (\d+) \+ (\d+)\?""")
        for (group in AgeGroup.entries) for (tier in 1..5) for (seed in 0 until 60) {
            val q = gen(Skill.ADDITION, group, tier, seed * 31 + tier)
            val m = pattern.find(q.prompt) ?: throw AssertionError("Unexpected addition prompt: ${q.prompt}")
            val a = m!!.groupValues[1].toInt(); val b = m.groupValues[2].toInt()
            assertEquals("seed=$seed group=$group tier=$tier", (a + b).toString(), q.correctAnswer)
        }
    }

    @Test
    fun subtractionNeverGoesNegativeAndIsCorrect() {
        val pattern = Regex("""What is (\d+) − (\d+)\?""")
        for (group in AgeGroup.entries) for (tier in 1..5) for (seed in 0 until 60) {
            val q = gen(Skill.SUBTRACTION, group, tier, seed * 17 + tier)
            val m = pattern.find(q.prompt) ?: throw AssertionError("Unexpected subtraction prompt: ${q.prompt}")
            val a = m!!.groupValues[1].toInt(); val b = m.groupValues[2].toInt()
            assertTrue("subtrahend larger than minuend: $a - $b", a >= b)
            assertEquals((a - b).toString(), q.correctAnswer)
        }
    }

    @Test
    fun multiplicationAnswersAreAlwaysCorrect() {
        val pattern = Regex("""What is (\d+) × (\d+)\?""")
        for (group in AgeGroup.entries) for (tier in 1..5) for (seed in 0 until 60) {
            val q = gen(Skill.MULTIPLICATION, group, tier, seed * 13 + tier)
            val m = pattern.find(q.prompt) ?: throw AssertionError("Unexpected multiplication prompt: ${q.prompt}")
            val a = m!!.groupValues[1].toInt(); val b = m.groupValues[2].toInt()
            assertEquals((a * b).toString(), q.correctAnswer)
        }
    }

    @Test
    fun divisionIsExactOrRemainderIsValid() {
        val sharePattern = Regex("""(\d+) cupcakes are shared equally between (\d+) friends""")
        val leftPattern = Regex("""(\d+) candies are shared equally into (\d+) bags""")
        var sawShare = false; var sawRemainder = false
        for (seed in 0 until 300) {
            val q = gen(Skill.DIVISION, AgeGroup.C, 5, seed)
            sharePattern.find(q.prompt)?.let { m ->
                sawShare = true
                val total = m.groupValues[1].toInt(); val friends = m.groupValues[2].toInt()
                assertTrue("division must be exact: $total / $friends", total % friends == 0)
                assertEquals((total / friends).toString(), q.correctAnswer)
            }
            leftPattern.find(q.prompt)?.let { m ->
                sawRemainder = true
                val total = m.groupValues[1].toInt(); val bags = m.groupValues[2].toInt()
                val remainder = q.correctAnswer.toInt()
                assertTrue("remainder must be smaller than divisor", remainder in 1 until bags)
                assertTrue("quotient must fit", (total - remainder) % bags == 0)
            }
        }
        assertTrue("expected both division variants to appear", sawShare && sawRemainder)
    }

    @Test
    fun everyGeneratorProducesValidQuestions() {
        for (skill in Skill.entries) for (group in AgeGroup.entries) for (tier in 1..5) {
            for (seed in 0 until 120) {
                val q = gen(skill, group, tier, seed * 101 + tier * 7)
                assertTrue("blank prompt for $skill", q.prompt.isNotBlank())
                assertTrue("blank explanation for $skill", q.explanation.isNotBlank())
                assertTrue("blank hint for $skill", q.hint.isNotBlank())
                if (q.interactive == null) {
                    val expectedChoices = if (group == AgeGroup.A) 3 else 4
                    assertEquals("choice count for $skill/$group", expectedChoices, q.choices.size)
                    assertEquals("choices must be unique for $skill: ${q.choices}", q.choices.size, q.choices.distinct().size)
                    assertTrue("correct index in range for $skill", q.correctIndex in q.choices.indices)
                }
            }
        }
    }

    @Test
    fun fractionAnswersAreProperFractions() {
        val pattern = Regex("""(\d+)/(\d+)""")
        for (group in AgeGroup.entries) for (seed in 0 until 120) {
            val q = gen(Skill.FRACTIONS, group, 2, seed)
            val m = pattern.matchEntire(q.correctAnswer) ?: throw AssertionError("Not a fraction: ${q.correctAnswer}")
            val n = m!!.groupValues[1].toInt(); val d = m.groupValues[2].toInt()
            assertTrue("fraction must be proper: $n/$d", n in 1 until d)
        }
    }

    @Test
    fun clockQuestionsMatchTheClockVisual() {
        var checked = 0
        for (seed in 0 until 200) {
            val q = gen(Skill.TIME, AgeGroup.B, 2, seed)
            val clock = q.visual as? Visual.ClockFace ?: continue
            if (!q.prompt.contains("What time does the clock show")) continue
            val expected = "${clock.hour}:${clock.minute.toString().padStart(2, '0')}"
            assertEquals("seed=$seed", expected, q.correctAnswer)
            checked++
        }
        assertTrue("expected to check clock questions", checked > 20)
    }

    @Test
    fun groupABoundsStaySmall() {
        val pattern = Regex("""What is (\d+) \+ (\d+)\?""")
        for (seed in 0 until 120) {
            val q = gen(Skill.ADDITION, AgeGroup.A, 5, seed)
            val m = pattern.find(q.prompt)!!
            assertTrue("Group A addition too big", m.groupValues[1].toInt() + m.groupValues[2].toInt() <= 24)
        }
    }

    @Test
    fun questionGenerationIsDeterministicForASeed() {
        val a = gen(Skill.FRACTIONS, AgeGroup.B, 3, 42)
        val b = gen(Skill.FRACTIONS, AgeGroup.B, 3, 42)
        assertEquals(a.prompt, b.prompt)
        assertEquals(a.choices, b.choices)
        assertEquals(a.correctIndex, b.correctIndex)
    }
}
