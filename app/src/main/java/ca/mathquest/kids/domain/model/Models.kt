package ca.mathquest.kids.domain.model

/** Age groups from the curriculum spec. Age informs, but does not solely
 *  determine, difficulty — the placement assessment and the adaptive engine
 *  adjust the starting tier per skill. */
enum class AgeGroup(val id: String, val title: String, val minAge: Int, val maxAge: Int) {
    A("A", "Little Explorers", 5, 6),
    B("B", "Math Adventurers", 7, 8),
    C("C", "Math Champions", 9, 10);

    companion object {
        fun fromId(id: String): AgeGroup = entries.firstOrNull { it.id == id } ?: A
        fun forAge(age: Int): AgeGroup = when {
            age <= 6 -> A
            age <= 8 -> B
            else -> C
        }
    }
}

enum class Skill(val id: String, val title: String) {
    COUNTING("counting", "Counting"),
    COMPARISON("comparison", "Comparing Numbers"),
    SEQUENCING("sequencing", "Number Sequences"),
    SHAPES("shapes", "Shapes"),
    ADDITION("addition", "Addition"),
    SUBTRACTION("subtraction", "Subtraction"),
    MULTIPLICATION("multiplication", "Multiplication"),
    DIVISION("division", "Division"),
    FRACTIONS("fractions", "Fractions"),
    PLACE_VALUE("place_value", "Place Value"),
    MONEY("money", "Money"),
    TIME("time", "Time"),
    PATTERNS("patterns", "Patterns"),
    GEOMETRY("geometry", "Geometry"),
    DECIMALS("decimals", "Decimals"),
    WORD_PROBLEMS("word_problems", "Word Problems");

    companion object {
        fun fromId(id: String): Skill = entries.firstOrNull { it.id == id } ?: COUNTING
    }
}

enum class GameMode { TAP_ANSWER, COUNT_TAP, ORDER_TAP, CATCH }

/** Visual payload rendered by the game screen. Pure data — no UI types. */
sealed interface Visual {
    data object None : Visual

    /** A set of identical symbols to look at / count. */
    data class Objects(val symbol: String, val count: Int, val perRow: Int = 5) : Visual

    /** Two groups to compare (comparison questions). */
    data class TwoGroups(val symbolA: String, val countA: Int, val symbolB: String, val countB: Int) : Visual

    data class NumberLine(val min: Int, val max: Int, val marker: Int) : Visual

    /** Shaded fraction of a circle, numerator of denominator parts shaded. */
    data class FractionPie(val numerator: Int, val denominator: Int) : Visual

    data class ClockFace(val hour: Int, val minute: Int) : Visual

    /** Canadian coins by value in cents: 5, 10, 25, 100 (loonie), 200 (toonie). */
    data class CoinSet(val coinsCents: List<Int>) : Visual

    /** Multiplication array: rows x cols dots (filled cells shown). */
    data class ArrayGrid(val rows: Int, val cols: Int) : Visual

    /** A single shape to identify: CIRCLE, SQUARE, TRIANGLE, RECTANGLE,
     *  PENTAGON, HEXAGON, STAR, HEART, DIAMOND, OVAL. */
    data class ShapeShow(val shape: String) : Visual

    /** Items shared into [groups] baskets (division). */
    data class Sharing(val symbol: String, val totalItems: Int, val groups: Int) : Visual

    /** A pattern row; the missing slot is shown as "?" by the renderer. */
    data class PatternRow(val items: List<String>) : Visual

    /** Rectangle on a grid for perimeter/area questions. */
    data class GridRect(val width: Int, val height: Int) : Visual
}

/** Extra payload for interactive (non multiple-choice) game modes. */
sealed interface InteractiveData {
    /** COUNT_TAP: tap each object once, then choose how many you counted. */
    data class CountTap(val symbol: String, val count: Int) : InteractiveData

    /** ORDER_TAP: tap the numbers in ascending order. */
    data class OrderTap(val numbers: List<Int>) : InteractiveData
}

data class Question(
    val skill: Skill,
    val prompt: String,
    val visual: Visual = Visual.None,
    val choices: List<String> = emptyList(),
    val correctIndex: Int = -1,
    val explanation: String,
    val hint: String,
    /** Tag for a known misconception the most tempting wrong answer represents
     *  (e.g. "off-by-one", "forgot-to-carry"). Null when not applicable. */
    val trapTag: String? = null,
    val interactive: InteractiveData? = null
) {
    val correctAnswer: String get() = choices.getOrElse(correctIndex) { "" }
}

data class World(
    val id: String,
    val title: String,
    val symbol: String,
    val colorHex: Long,
    val skills: List<Skill>,
    val blurb: String
)

data class LevelDef(
    val id: String,
    val worldId: String,
    val group: AgeGroup,
    val indexInWorld: Int,
    val title: String,
    val skill: Skill,
    val baseTier: Int,
    val mode: GameMode,
    val questionCount: Int = 8,
    val isBoss: Boolean = false
)

/** A generated level session: fixed level metadata + generated questions. */
data class LevelSession(
    val level: LevelDef,
    val questions: List<Question>
)
