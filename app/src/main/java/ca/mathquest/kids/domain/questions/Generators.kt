package ca.mathquest.kids.domain.questions

import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.domain.model.InteractiveData
import ca.mathquest.kids.domain.model.Question
import ca.mathquest.kids.domain.model.Skill
import ca.mathquest.kids.domain.model.Visual
import kotlin.random.Random

/**
 * Deterministic, validated question generators. Every generator:
 *  - keeps values inside the age-group + tier bounds,
 *  - produces exactly one correct answer and unique distractors,
 *  - tags the most tempting wrong answer with a misconception tag when one
 *    exists ("off-by-one", "forgot-carry", "swapped-fraction", ...),
 *  - writes an encouraging explanation that shows the reasoning.
 */
object Generators {

    fun generate(skill: Skill, group: AgeGroup, tier: Int, rng: Random): Question =
        when (skill) {
            Skill.COUNTING -> counting(group, tier, rng)
            Skill.COMPARISON -> comparison(group, tier, rng)
            Skill.SEQUENCING -> sequencing(group, tier, rng)
            Skill.SHAPES -> shapes(group, tier, rng)
            Skill.ADDITION -> addition(group, tier, rng)
            Skill.SUBTRACTION -> subtraction(group, tier, rng)
            Skill.MULTIPLICATION -> multiplication(group, tier, rng)
            Skill.DIVISION -> division(group, tier, rng)
            Skill.FRACTIONS -> fractions(group, tier, rng)
            Skill.PLACE_VALUE -> placeValue(group, tier, rng)
            Skill.MONEY -> money(group, tier, rng)
            Skill.TIME -> time(group, tier, rng)
            Skill.PATTERNS -> patterns(group, tier, rng)
            Skill.GEOMETRY -> geometry(group, tier, rng)
            Skill.DECIMALS -> decimals(group, tier, rng)
            Skill.WORD_PROBLEMS -> wordProblems(group, tier, rng)
        }

    // ---------- shared helpers ----------

    private fun choiceCount(group: AgeGroup) = if (group == AgeGroup.A) 3 else 4

    /** Builds a shuffled choice list with exactly one correct entry.
     *  Defensively pads numeric distractors if a generator's pool collides
     *  down below the required count, so the choice-count invariant always
     *  holds (this is verified by GeneratorsTest across all skills). */
    private fun buildChoices(
        correct: String, wrong: List<String>, group: AgeGroup, rng: Random
    ): Pair<List<String>, Int> {
        val need = choiceCount(group) - 1
        val distinctWrong = wrong.filter { it != correct }.distinct().toMutableList()
        correct.toIntOrNull()?.let { v ->
            var delta = 3
            while (distinctWrong.size < need && delta < 200) {
                for (cand in listOf(v + delta, v - delta)) {
                    val s = cand.toString()
                    if (cand >= 0 && s != correct && s !in distinctWrong) distinctWrong.add(s)
                    if (distinctWrong.size >= need) break
                }
                delta += 4
            }
        }
        val all = (distinctWrong.take(need) + correct).shuffled(rng)
        return all to all.indexOf(correct)
    }

    /** Numeric distractors around a correct value: off-by-small amounts first. */
    private fun nearNumbers(correct: Int, rng: Random, min: Int = 0): List<String> {
        val candidates = listOf(correct + 1, correct - 1, correct + 2, correct - 2, correct + 10, correct - 10, correct + 5)
            .filter { it >= min && it != correct }
        return candidates.shuffled(rng).map { it.toString() }
    }

    private fun money(cents: Int): String =
        if (cents < 100) "${cents}¢" else "$${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"

    private val OBJECT_SYMBOLS = listOf("🍎", "⭐", "🐠", "🎈", "🍪", "🦋", "🌸", "🚗")
    private val NAMES = listOf("Mia", "Leo", "Zoe", "Sam", "Ava", "Ben", "Lily", "Noah", "Emma", "Lucas")
    private val ITEMS = listOf("marbles" to "🔮", "stickers" to "🌟", "apples" to "🍎", "seashells" to "🐚", "crayons" to "🖍️", "books" to "📚")

    // ---------- Group A foundations ----------

    private fun counting(group: AgeGroup, tier: Int, rng: Random): Question {
        val max = when (group) { AgeGroup.A -> 5 + tier * 3; AgeGroup.B -> 20 + tier * 10; AgeGroup.C -> 50 + tier * 10 }
        if (rng.nextBoolean()) {
            val count = rng.nextInt(2, max + 1)
            val symbol = OBJECT_SYMBOLS.random(rng)
            val (choices, idx) = buildChoices(count.toString(), nearNumbers(count, rng, 1), group, rng)
            return Question(
                Skill.COUNTING, "Tap each one and count! How many $symbol do you see?",
                Visual.Objects(symbol, count), choices, idx,
                "Let's count together: there are $count. Great counting!",
                "Tap each $symbol one time as you count: 1, 2, 3…",
                interactive = InteractiveData.CountTap(symbol, count)
            )
        }
        val start = rng.nextInt(1, max)
        val (choices, idx) = buildChoices((start + 1).toString(), nearNumbers(start + 1, rng, 1), group, rng)
        return Question(
            Skill.COUNTING, "What number comes right after $start?",
            Visual.NumberLine(0, max + 2, start), choices, idx,
            "Numbers go in order: …$start, ${start + 1}… So the next number is ${start + 1}.",
            "Say the numbers in order and stop right after $start."
        )
    }

    private fun comparison(group: AgeGroup, tier: Int, rng: Random): Question {
        val max = when (group) { AgeGroup.A -> 10 + tier * 2; AgeGroup.B -> 100 * tier; AgeGroup.C -> 1000 * tier }
        val a = rng.nextInt(1, max + 1)
        var b = rng.nextInt(1, max + 1)
        if (rng.nextInt(4) == 0) b = a // sometimes equal
        val askBigger = rng.nextBoolean()
        val correct = when {
            a == b -> "They are the same"
            askBigger -> maxOf(a, b).toString()
            else -> minOf(a, b).toString()
        }
        val visual = if (group == AgeGroup.A) {
            Visual.TwoGroups("🍎", a.coerceAtMost(12), "🍊", b.coerceAtMost(12))
        } else Visual.None
        val (choices, idx) = buildChoices(
            correct,
            listOf(a.toString(), b.toString(), (a + 1).toString(), (b + 2).toString(), "They are the same")
                .filter { it != correct },
            group, rng
        )
        val biggerWord = if (askBigger) "bigger" else "smaller"
        return Question(
            Skill.COMPARISON,
            if (group == AgeGroup.A) "Which group has ${if (askBigger) "MORE" else "FEWER"} things?" else "Which number is $biggerWord: $a or $b?",
            visual, choices, idx,
            if (a == b) "$a and $b are exactly the same amount." else "Between $a and $b, the $biggerWord number is $correct.",
            "Compare the numbers digit by digit, starting from the left."
        )
    }

    private fun sequencing(group: AgeGroup, tier: Int, rng: Random): Question {
        val step = when {
            group == AgeGroup.A -> listOf(1, 1, 2).random(rng)
            group == AgeGroup.B -> listOf(1, 2, 5, 10).random(rng)
            else -> listOf(2, 3, 5, 10, 25).random(rng)
        }
        val startMax = when (group) { AgeGroup.A -> 12; AgeGroup.B -> 60; AgeGroup.C -> 200 }
        val start = rng.nextInt(1, startMax)
        val seq = (0..4).map { start + it * step }
        if (rng.nextBoolean()) {
            // Interactive ordering game.
            val subset = seq.take(if (group == AgeGroup.A) 4 else 5)
            return Question(
                Skill.SEQUENCING, "Tap the numbers in order, from smallest to biggest!",
                Visual.None, emptyList(), -1,
                "The order is ${subset.joinToString(", ")}. Counting by ${step}s helps!",
                "Start with the smallest number: ${subset.first()}.",
                interactive = InteractiveData.OrderTap(subset)
            )
        }
        val missingPos = rng.nextInt(1, 4)
        val missing = seq[missingPos]
        val shown = seq.mapIndexed { i, v -> if (i == missingPos) "?" else v.toString() }
        val (choices, idx) = buildChoices(missing.toString(), nearNumbers(missing, rng, 0), group, rng)
        return Question(
            Skill.SEQUENCING, "What number is missing? ${shown.joinToString(", ")}",
            Visual.None, choices, idx,
            "The numbers grow by $step each time, so the missing number is $missing.",
            "Look at how much the numbers jump each time: +$step."
        )
    }

    private fun shapes(group: AgeGroup, tier: Int, rng: Random): Question {
        val pool = when (group) {
            AgeGroup.A -> listOf("CIRCLE" to "circle", "SQUARE" to "square", "TRIANGLE" to "triangle", "RECTANGLE" to "rectangle")
            else -> listOf(
                "CIRCLE" to "circle", "SQUARE" to "square", "TRIANGLE" to "triangle",
                "RECTANGLE" to "rectangle", "PENTAGON" to "pentagon", "HEXAGON" to "hexagon",
                "STAR" to "star", "HEART" to "heart", "DIAMOND" to "diamond", "OVAL" to "oval"
            )
        }
        if (group != AgeGroup.A && rng.nextBoolean()) {
            val sides = mapOf("triangle" to 3, "square" to 4, "rectangle" to 4, "pentagon" to 5, "hexagon" to 6)
            val (shapeKey, shapeName) = sides.entries.random(rng)
            val (choices, idx) = buildChoices(sides[shapeKey].toString(), nearNumbers(sides[shapeKey]!!, rng, 0), group, rng)
            return Question(
                Skill.SHAPES, "How many sides does a $shapeName have?",
                Visual.ShapeShow(shapeKey.uppercase()), choices, idx,
                "Count the straight edges of a $shapeName: it has ${sides[shapeKey]} sides.",
                "Trace the shape in the air and count each straight edge."
            )
        }
        val (key, name) = pool.random(rng)
        val wrong = pool.filter { it.second != name }.map { it.second.replaceFirstChar { c -> c.uppercase() } }
        val (choices, idx) = buildChoices(name.replaceFirstChar { it.uppercase() }, wrong, group, rng)
        return Question(
            Skill.SHAPES, "What shape is this?",
            Visual.ShapeShow(key), choices, idx,
            "That is a $name. Look at its sides and corners to recognise it.",
            "Count the sides: does it have 3, 4, or no straight sides at all?"
        )
    }

    // ---------- Arithmetic ----------

    private fun addition(group: AgeGroup, tier: Int, rng: Random): Question {
        val (a, b) = when (group) {
            AgeGroup.A -> rng.nextInt(1, 6 + tier) to rng.nextInt(1, 6 + tier)
            AgeGroup.B -> if (tier >= 3) rng.nextInt(15, 60 + tier * 10) to rng.nextInt(15, 60)
                          else rng.nextInt(2, 20 + tier * 10) to rng.nextInt(2, 20 + tier * 5)
            AgeGroup.C -> if (tier >= 4) rng.nextInt(120, 900) to rng.nextInt(120, 900)
                          else rng.nextInt(25, 250) to rng.nextInt(25, 250)
        }
        val sum = a + b
        val carryTrap = (a % 10) + (b % 10) >= 10
        val wrong = nearNumbers(sum, rng).toMutableList()
        // Digit-swap / forgot-carry style distractor where meaningful.
        val swapped = (sum / 10) + (sum % 10) * 10
        if (swapped != sum && swapped > 0) wrong.add(0, swapped.toString())
        val (choices, idx) = buildChoices(sum.toString(), wrong, group, rng)
        val useObjects = group == AgeGroup.A
        return Question(
            Skill.ADDITION, "What is $a + $b?",
            if (useObjects) Visual.Objects("🍎", a) else Visual.None,
            choices, idx,
            "Add the ones first, then the tens: $a + $b = $sum." +
                if (carryTrap) " The ones made more than 9, so we carried 1 to the tens." else "",
            "Try adding the ones column first: ${a % 10} + ${b % 10}.",
            trapTag = if (carryTrap) "forgot-carry" else null
        )
    }

    private fun subtraction(group: AgeGroup, tier: Int, rng: Random): Question {
        val (a, b) = when (group) {
            AgeGroup.A -> { val x = rng.nextInt(3, 10 + tier * 2); x to rng.nextInt(1, x) }
            AgeGroup.B -> if (tier >= 3) { val x = rng.nextInt(30, 99); x to rng.nextInt(15, x) }
                          else { val x = rng.nextInt(5, 30 + tier * 5); x to rng.nextInt(1, x) }
            AgeGroup.C -> if (tier >= 4) { val x = rng.nextInt(200, 1500); x to rng.nextInt(100, x) }
                          else { val x = rng.nextInt(40, 400); x to rng.nextInt(20, x) }
        }
        val diff = a - b
        val borrowTrap = (a % 10) < (b % 10)
        val (choices, idx) = buildChoices(diff.toString(), nearNumbers(diff, rng), group, rng)
        return Question(
            Skill.SUBTRACTION, "What is $a − $b?",
            if (group == AgeGroup.A) Visual.Objects("🚀", a) else Visual.None,
            choices, idx,
            "Start with $a and take away $b: $a − $b = $diff." +
                if (borrowTrap) " The ones were too small, so we borrowed 1 ten." else "",
            "Count back from $a, or think: $b + ? = $a.",
            trapTag = if (borrowTrap) "forgot-borrow" else null
        )
    }

    private fun multiplication(group: AgeGroup, tier: Int, rng: Random): Question {
        val tables = when (group) {
            AgeGroup.A -> listOf(2, 5, 10)
            AgeGroup.B -> if (tier >= 3) (2..9).toList() else listOf(2, 3, 4, 5, 10)
            AgeGroup.C -> (3..12).toList()
        }
        val t = tables.random(rng)
        val n = rng.nextInt(2, if (group == AgeGroup.C) 13 else 11)
        val product = t * n
        val wrong = listOf(t * (n + 1), t * (n - 1), product + t, product - 1, product + 10)
            .filter { it > 0 && it != product }.map { it.toString() }
        val (choices, idx) = buildChoices(product.toString(), wrong, group, rng)
        val showArray = group != AgeGroup.C || tier <= 2
        return Question(
            Skill.MULTIPLICATION, "What is $t × $n?",
            if (showArray) Visual.ArrayGrid(t.coerceAtMost(6), n.coerceAtMost(6)) else Visual.None,
            choices, idx,
            "$t × $n means $n groups of $t. Count by ${t}s: it makes $product.",
            "Skip-count by ${t}s, $n times."
        )
    }

    private fun division(group: AgeGroup, tier: Int, rng: Random): Question {
        val divisor = when (group) { AgeGroup.A -> listOf(2).random(rng); AgeGroup.B -> rng.nextInt(2, 6); AgeGroup.C -> rng.nextInt(2, 10) }
        val quotient = rng.nextInt(2, if (group == AgeGroup.C) 13 else 10)
        val total = divisor * quotient
        if (group == AgeGroup.C && tier >= 4 && rng.nextBoolean()) {
            val remainder = rng.nextInt(1, divisor)
            val totalR = total + remainder
            val (choices, idx) = buildChoices(
                remainder.toString(), nearNumbers(remainder, rng), group, rng
            )
            return Question(
                Skill.DIVISION, "$totalR candies are shared equally into $divisor bags. How many are LEFT OVER?",
                Visual.Sharing("🍬", totalR.coerceAtMost(30), divisor), choices, idx,
                "$divisor × $quotient = $total, and $totalR − $total = $remainder left over.",
                "Find the biggest multiple of $divisor that fits in $totalR."
            )
        }
        val (choices, idx) = buildChoices(quotient.toString(), nearNumbers(quotient, rng, 1), group, rng)
        return Question(
            Skill.DIVISION, "$total cupcakes are shared equally between $divisor friends. How many does each friend get?",
            Visual.Sharing("🧁", total.coerceAtMost(30), divisor), choices, idx,
            "Sharing $total things into $divisor equal groups gives $quotient in each group. Check: $divisor × $quotient = $total.",
            "Think of the times table: $divisor × ? = $total."
        )
    }

    private fun fractions(group: AgeGroup, tier: Int, rng: Random): Question {
        val denominators = when (group) { AgeGroup.A -> listOf(2, 4); AgeGroup.B -> listOf(2, 3, 4, 6, 8); AgeGroup.C -> listOf(2, 3, 4, 5, 6, 8, 10, 12) }
        val d = denominators.random(rng)
        if (group == AgeGroup.C && tier >= 3 && rng.nextBoolean()) {
            // Equivalent fractions.
            val baseN = rng.nextInt(1, d)
            val k = rng.nextInt(2, 4)
            val correct = "${baseN * k}/${d * k}"
            val wrong = listOf("$baseN/${d * k}", "${baseN * k}/$d", "${baseN + 1}/${d * k}", "$baseN/$d", "${baseN * k + 1}/${d * k}")
            val (choices, idx) = buildChoices(correct, wrong, group, rng)
            return Question(
                Skill.FRACTIONS, "Which fraction is EQUAL to $baseN/$d?",
                Visual.FractionPie(baseN, d), choices, idx,
                "Multiply the top and bottom by $k: $baseN/$d = $correct. Same amount, smaller pieces.",
                "Whatever you do to the bottom, do the same to the top.",
                trapTag = "unequal-scaling"
            )
        }
        val n = rng.nextInt(1, d)
        val (choices, idx) = buildChoices(
            "$n/$d",
            listOf("$d/$n", "${(n + 1).coerceAtMost(d)}/$d", "$n/${d + 1}", "${maxOf(1, n - 1)}/$d"),
            group, rng
        )
        return Question(
            Skill.FRACTIONS, "What fraction of the pizza is shaded?",
            Visual.FractionPie(n, d), choices, idx,
            "There are $d equal slices and $n are shaded, so the fraction is $n/$d. The bottom number counts all the slices; the top counts the shaded ones.",
            "Bottom number = all the slices. Top number = shaded slices.",
            trapTag = "swapped-fraction"
        )
    }

    // ---------- Group B/C topics ----------

    private fun placeValue(group: AgeGroup, tier: Int, rng: Random): Question {
        val number = when (group) {
            AgeGroup.A -> rng.nextInt(11, 100)
            AgeGroup.B -> rng.nextInt(101, 1000)
            AgeGroup.C -> rng.nextInt(1001, 100_000)
        }
        val digits = number.toString().map { it.digitToInt() }
        val places = listOf("ones", "tens", "hundreds", "thousands", "ten-thousands")
        val posFromRight = rng.nextInt(0, digits.size)
        val digit = digits[digits.size - 1 - posFromRight]
        val placeName = places[posFromRight]
        if (rng.nextBoolean()) {
            val value = digit * pow10(posFromRight)
            val pow = pow10(posFromRight)
            val candidates = listOf(
                value + pow, value - pow, value * 10, value / 10,
                digit * pow10(posFromRight + 1), value + 10, value + 1, value + 100
            ).filter { it >= 0 }
            val (choices, idx) = buildChoices(
                value.toString(), candidates.map { it.toString() }, group, rng
            )
            return Question(
                Skill.PLACE_VALUE, "In $number, what is the VALUE of the digit $digit in the $placeName place?",
                Visual.None, choices, idx,
                "The digit $digit sits in the $placeName place, so it is worth $value.",
                "Find the digit's place first: ones, tens, hundreds…"
            )
        }
        val (choices, idx) = buildChoices(placeName, places.filter { it != placeName }, group, rng)
        return Question(
            Skill.PLACE_VALUE, "In $number, which place is the digit $digit in?",
            Visual.None, choices, idx,
            "Reading $number from the right: ones, tens, hundreds… the $digit is in the $placeName place.",
            "Point to each digit from the right and say its place name."
        )
    }

    private fun pow10(n: Int): Int { var r = 1; repeat(n) { r *= 10 }; return r }

    private fun money(group: AgeGroup, tier: Int, rng: Random): Question {
        if (group == AgeGroup.A) {
            // Recognise a coin's value.
            val coins = listOf(5 to "nickel (5¢)", 10 to "dime (10¢)", 25 to "quarter (25¢)", 100 to "loonie ($1)")
            val (value, name) = coins.random(rng)
            val (choices, idx) = buildChoices(money(value), coins.filter { it.first != value }.map { money(it.first) }, group, rng)
            return Question(
                Skill.MONEY, "How much is a $name worth?",
                Visual.CoinSet(listOf(value)), choices, idx,
                "A $name is worth ${money(value)}.",
                "Canadian coins: nickel 5¢, dime 10¢, quarter 25¢, loonie $1, toonie $2."
            )
        }
        if (rng.nextBoolean() && tier >= 2) {
            // Making change.
            val price = rng.nextInt(15, if (group == AgeGroup.C) 480 else 180)
            val paidOptions = listOf(100, 200, 500).filter { it > price }
            val paid = paidOptions.random(rng)
            val change = paid - price
            val (choices, idx) = buildChoices(money(change), nearNumbers(change, rng, 1).map { money(it.toIntOrNull() ?: 0) }, group, rng)
            return Question(
                Skill.MONEY, "A toy costs ${money(price)}. You pay with ${money(paid)}. How much change do you get?",
                Visual.None, choices, idx,
                "Change = ${money(paid)} − ${money(price)} = ${money(change)}.",
                "Count up from the price to the amount you paid."
            )
        }
        val coinPool = listOf(5, 10, 25, 100, 200)
        val count = rng.nextInt(2, 3 + tier)
        val coins = List(count) { coinPool.random(rng) }
        val total = coins.sum()
        val (choices, idx) = buildChoices(money(total), nearNumbers(total, rng, 1).map { money(it.toIntOrNull() ?: 0) }, group, rng)
        return Question(
            Skill.MONEY, "How much money is this altogether?",
            Visual.CoinSet(coins), choices, idx,
            "Add the coins from biggest to smallest: ${coins.sortedDescending().joinToString(" + ") { money(it) }} = ${money(total)}.",
            "Start with the biggest coin and add the rest."
        )
    }

    private fun time(group: AgeGroup, tier: Int, rng: Random): Question {
        if (group == AgeGroup.C && tier >= 3 && rng.nextBoolean()) {
            val startH = rng.nextInt(1, 11)
            val durH = rng.nextInt(1, 4)
            val endH = ((startH + durH - 1) % 12) + 1
            val (choices, idx) = buildChoices("$endH:00", nearNumbers(endH, rng, 1).map { "$it:00" }, group, rng)
            return Question(
                Skill.TIME, "A movie starts at $startH:00 and lasts $durH hours. What time does it end?",
                Visual.ClockFace(startH, 0), choices, idx,
                "Count forward $durH hours from $startH:00 → $endH:00.",
                "Count the hours on the clock: ${startH} → ${startH + 1} → …"
            )
        }
        val hour = rng.nextInt(1, 13)
        val minute = when (group) {
            AgeGroup.A -> if (rng.nextBoolean()) 0 else 30
            AgeGroup.B -> listOf(0, 15, 30, 45).random(rng)
            AgeGroup.C -> rng.nextInt(0, 12) * 5
        }
        val correct = "$hour:${minute.toString().padStart(2, '0')}"
        val prevHour = if (hour == 1) 12 else hour - 1
        val wrong = listOf(
            "$minute:${hour.toString().padStart(2, '0')}",
            "${(hour % 12) + 1}:${minute.toString().padStart(2, '0')}",
            "$hour:${((minute + 30) % 60).toString().padStart(2, '0')}",
            "$hour:${((minute + 15) % 60).toString().padStart(2, '0')}",
            "$prevHour:${minute.toString().padStart(2, '0')}"
        )
        val (choices, idx) = buildChoices(correct, wrong, group, rng)
        return Question(
            Skill.TIME, "What time does the clock show?",
            Visual.ClockFace(hour, minute), choices, idx,
            "The short hand points at the hour ($hour) and the long hand shows $minute minutes. The time is $correct.",
            "Short hand = hours. Long hand = minutes (count by 5s).",
            trapTag = "swapped-hands"
        )
    }

    private fun patterns(group: AgeGroup, tier: Int, rng: Random): Question {
        if (rng.nextBoolean()) {
            // Shape pattern.
            val shapes = listOf("●", "▲", "■", "★", "♥")
            val a = shapes.random(rng)
            var b = shapes.random(rng); if (b == a) b = shapes.first { it != a }
            val pattern = listOf(a, b, a, b, a)
            val (choices, idx) = buildChoices(b, shapes.filter { it != b }, group, rng)
            return Question(
                Skill.PATTERNS, "What comes next in the pattern?",
                Visual.PatternRow(pattern + "?"), choices, idx,
                "The pattern repeats $a, $b, $a, $b… so next is $b.",
                "Say the pattern out loud: what repeats?"
            )
        }
        val step = when (group) { AgeGroup.A -> listOf(1, 2).random(rng); AgeGroup.B -> listOf(2, 3, 5, 10).random(rng); AgeGroup.C -> listOf(3, 4, 6, 9, 15).random(rng) }
        val multiplier = group == AgeGroup.C && tier >= 4 && rng.nextBoolean()
        if (multiplier) {
            val start = rng.nextInt(2, 4)
            val factor = listOf(2, 3).random(rng)
            val seq = generateSequence(start) { it * factor }.take(4).toList()
            val next = seq.last() * factor
            val (choices, idx) = buildChoices(next.toString(), nearNumbers(next, rng, 1), group, rng)
            return Question(
                Skill.PATTERNS, "What comes next? ${seq.joinToString(", ")}, ?",
                Visual.None, choices, idx,
                "Each number is multiplied by $factor: the next is ${seq.last()} × $factor = $next.",
                "Look at how each number changes from the one before."
            )
        }
        val start = rng.nextInt(1, 40)
        val seq = (0..3).map { start + it * step }
        val next = start + 4 * step
        val (choices, idx) = buildChoices(next.toString(), nearNumbers(next, rng, 0), group, rng)
        return Question(
            Skill.PATTERNS, "What comes next? ${seq.joinToString(", ")}, ?",
            Visual.None, choices, idx,
            "The numbers increase by $step each time, so next is ${seq.last()} + $step = $next.",
            "Find the jump between numbers: it is +$step every time."
        )
    }

    private fun geometry(group: AgeGroup, tier: Int, rng: Random): Question {
        val kind = rng.nextInt(3)
        return when {
            kind == 0 -> {
                val w = rng.nextInt(2, 9); val h = rng.nextInt(2, 9)
                val perimeter = 2 * (w + h)
                val (choices, idx) = buildChoices(perimeter.toString(), listOf((w * h).toString(), (w + h).toString(), (perimeter + 2).toString(), (perimeter - 2).toString(), (perimeter + 4).toString()), group, rng)
                Question(
                    Skill.GEOMETRY, "What is the PERIMETER of this rectangle? (Add all the sides)",
                    Visual.GridRect(w, h), choices, idx,
                    "Perimeter goes all the way around: $w + $h + $w + $h = $perimeter.",
                    "Add every side: top + side + bottom + side.",
                    trapTag = "area-vs-perimeter"
                )
            }
            kind == 1 && group != AgeGroup.A -> {
                val w = rng.nextInt(2, 9); val h = rng.nextInt(2, 9)
                val area = w * h
                val (choices, idx) = buildChoices(area.toString(), listOf((2 * (w + h)).toString(), (area + w).toString(), (w + h).toString(), (area + 1).toString(), (area - 1).toString()), group, rng)
                Question(
                    Skill.GEOMETRY, "What is the AREA of this rectangle? (Count the squares inside)",
                    Visual.GridRect(w, h), choices, idx,
                    "Area = length × width = $w × $h = $area squares.",
                    "Multiply the two sides: $w × $h.",
                    trapTag = "area-vs-perimeter"
                )
            }
            else -> {
                val (choices, idx) = buildChoices("90 degrees", listOf("45 degrees", "180 degrees", "360 degrees"), group, rng)
                Question(
                    Skill.GEOMETRY, "The corner of a book makes a square corner. How big is that angle?",
                    Visual.None, choices, idx,
                    "A square corner is a right angle, and a right angle is 90 degrees.",
                    "Think of the corner of a piece of paper — that is the special angle."
                )
            }
        }
    }

    private fun decimals(group: AgeGroup, tier: Int, rng: Random): Question {
        if (rng.nextBoolean()) {
            val pairs = listOf("1/2" to "0.5", "1/4" to "0.25", "3/4" to "0.75", "1/10" to "0.1", "1/5" to "0.2", "2/5" to "0.4")
            val (frac, dec) = pairs.random(rng)
            val (choices, idx) = buildChoices(dec, pairs.filter { it.second != dec }.map { it.second }, group, rng)
            return Question(
                Skill.DECIMALS, "Which decimal is the same as $frac?",
                Visual.FractionPie(frac.substringBefore("/").toInt(), frac.substringAfter("/").toInt()), choices, idx,
                "$frac is $dec as a decimal. Think of money: ${dec.removePrefix("0")} of a dollar.",
                "Picture the fraction as slices of a pie."
            )
        }
        val a = (rng.nextInt(1, 99)) / 10.0
        var b = (rng.nextInt(1, 99)) / 10.0
        if (b == a) b += 0.1
        val bigger = maxOf(a, b)
        val fmt = { v: Double -> if (v % 1.0 == 0.0) v.toInt().toString() else v.toString() }
        val (choices, idx) = buildChoices(fmt(bigger), listOf(fmt(minOf(a, b)), fmt(bigger + 1.0), fmt(bigger - 0.5), fmt(bigger + 0.3), fmt(bigger - 1.0)), group, rng)
        return Question(
            Skill.DECIMALS, "Which number is BIGGER: ${fmt(a)} or ${fmt(b)}?",
            Visual.None, choices, idx,
            "Compare the whole numbers first, then the tenths. ${fmt(bigger)} is bigger.",
            "Decimals compare place by place, just like whole numbers.",
            trapTag = "decimal-length"
        )
    }

    private fun wordProblems(group: AgeGroup, tier: Int, rng: Random): Question {
        val name = NAMES.random(rng)
        val (item, symbol) = ITEMS.random(rng)
        val twoStep = group != AgeGroup.A && rng.nextBoolean()
        if (twoStep) {
            val start = rng.nextInt(10, 40)
            val got = rng.nextInt(5, 20)
            val gave = rng.nextInt(3, 12)
            val answer = start + got - gave
            val (choices, idx) = buildChoices(
                answer.toString(),
                listOf((start + got).toString(), (start - gave).toString(), (start + got + gave).toString()),
                group, rng
            )
            return Question(
                Skill.WORD_PROBLEMS,
                "$name had $start $item. $name found $got more, then gave $gave to a friend. How many $item does $name have now?",
                Visual.Objects(symbol, minOf(start, 12)), choices, idx,
                "Step 1: $start + $got = ${start + got}. Step 2: ${start + got} − $gave = $answer.",
                "Do it in two steps: first add, then take away."
            )
        }
        val a = rng.nextInt(3, if (group == AgeGroup.A) 12 else 60)
        val b = rng.nextInt(2, if (group == AgeGroup.A) 10 else 40)
        val add = rng.nextBoolean()
        val answer = if (add) a + b else maxOf(a, b) - minOf(a, b)
        val big = maxOf(a, b); val small = minOf(a, b)
        val (choices, idx) = buildChoices(answer.toString(), nearNumbers(answer, rng), group, rng)
        val prompt = if (add)
            "$name has $a $item and buys $b more. How many $item does $name have in all?"
        else
            "$name has $big $item and gives $small to a friend. How many $item are left?"
        return Question(
            Skill.WORD_PROBLEMS, prompt,
            Visual.Objects(symbol, minOf(if (add) a else big, 12)), choices, idx,
            if (add) "In all means add: $a + $b = $answer." else "Left means subtract: $big − $small = $answer.",
            "Listen for clue words: 'in all' means add, 'left' means take away."
        )
    }
}
