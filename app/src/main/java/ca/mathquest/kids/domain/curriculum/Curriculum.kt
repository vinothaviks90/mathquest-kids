package ca.mathquest.kids.domain.curriculum

import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.domain.model.GameMode
import ca.mathquest.kids.domain.model.LevelDef
import ca.mathquest.kids.domain.model.Skill
import ca.mathquest.kids.domain.model.World

/** Static curriculum: worlds, which worlds each age group can play, and the
 *  level ladder inside each world. Levels lock sequentially; a world's boss
 *  level unlocks when every earlier level in that world is complete. */
object Curriculum {

    val WORLDS: List<World> = listOf(
        World("jungle", "Number Jungle", "🌿", 0xFF43A047, listOf(Skill.COUNTING, Skill.COMPARISON, Skill.SEQUENCING), "Count, compare and order numbers with the jungle animals."),
        World("addition", "Addition Island", "🏝️", 0xFFFB8C00, listOf(Skill.ADDITION), "Collect treasure by adding numbers together."),
        World("subtraction", "Subtraction Space", "🚀", 0xFF5E35B1, listOf(Skill.SUBTRACTION), "Blast off and take away stars and planets."),
        World("multiplication", "Multiplication City", "🏙️", 0xFF00897B, listOf(Skill.MULTIPLICATION), "Build arrays and master your times tables."),
        World("division", "Division Bakery", "🧁", 0xFFD81B60, listOf(Skill.DIVISION), "Share cupcakes fairly between friends."),
        World("fractions", "Fraction Castle", "🏰", 0xFF6D4C41, listOf(Skill.FRACTIONS), "Slice pizzas and chocolate bars into equal parts."),
        World("geometry", "Geometry Galaxy", "🪐", 0xFF3949AB, listOf(Skill.SHAPES, Skill.GEOMETRY), "Explore shapes, symmetry, perimeter and area."),
        World("money", "Money Market", "🛒", 0xFF7CB342, listOf(Skill.MONEY), "Shop with Canadian coins and make change."),
        World("time", "Time Travel", "⏰", 0xFF00ACC1, listOf(Skill.TIME), "Read clocks and travel through the day."),
        World("logic", "Logic Lab", "🧩", 0xFF8E24AA, listOf(Skill.PATTERNS, Skill.WORD_PROBLEMS, Skill.DECIMALS), "Solve patterns, puzzles and tricky word problems.")
    )

    fun world(id: String): World = WORLDS.first { it.id == id }

    /** Which worlds are on the map for each age group (curriculum mapping). */
    fun worldsFor(group: AgeGroup): List<World> = when (group) {
        AgeGroup.A -> WORLDS.filter { it.id in setOf("jungle", "addition", "subtraction", "geometry", "time", "logic") }
        AgeGroup.B -> WORLDS
        AgeGroup.C -> WORLDS
    }

    /** Skills practised by a group (drives parent dashboard + recommendations). */
    fun skillsFor(group: AgeGroup): List<Skill> = when (group) {
        AgeGroup.A -> listOf(
            Skill.COUNTING, Skill.COMPARISON, Skill.SEQUENCING, Skill.SHAPES,
            Skill.ADDITION, Skill.SUBTRACTION, Skill.PATTERNS, Skill.TIME
        )
        AgeGroup.B -> Skill.entries.filter { it != Skill.DECIMALS }
        AgeGroup.C -> Skill.entries
    }

    /** Level ladder for one world + group. Five levels: skills cycle with
     *  rising tiers; level 5 is the boss (mixed, longer). */
    fun levelsFor(worldId: String, group: AgeGroup): List<LevelDef> {
        val world = world(worldId)
        val baseTier = when (group) { AgeGroup.A -> 1; AgeGroup.B -> 2; AgeGroup.C -> 3 }
        val modes = listOf(GameMode.TAP_ANSWER, GameMode.COUNT_TAP, GameMode.TAP_ANSWER, GameMode.ORDER_TAP, GameMode.CATCH)
        return (1..5).map { n ->
            val skill = world.skills[(n - 1) % world.skills.size]
            val mode = when {
                n == 5 -> GameMode.TAP_ANSWER // boss: mixed multiple choice
                skill == Skill.COUNTING && n == 2 -> GameMode.COUNT_TAP
                skill == Skill.SEQUENCING -> GameMode.ORDER_TAP
                else -> modes[(n - 1) % modes.size]
            }
            LevelDef(
                id = "$worldId-${group.id}-$n",
                worldId = worldId,
                group = group,
                indexInWorld = n,
                title = if (n == 5) "${world.title} Boss" else "Level $n: ${skill.title}",
                skill = skill,
                baseTier = (baseTier + (n - 1) / 2).coerceAtMost(5),
                mode = mode,
                questionCount = if (n == 5) 10 else 8,
                isBoss = n == 5
            )
        }
    }

    fun levelById(levelId: String): LevelDef? {
        // ids look like "jungle-A-3"
        val parts = levelId.split("-")
        if (parts.size != 3) return null
        val group = AgeGroup.fromId(parts[1])
        return levelsFor(parts[0], group).firstOrNull { it.id == levelId }
    }

    fun allLevels(group: AgeGroup): List<LevelDef> =
        worldsFor(group).flatMap { levelsFor(it.id, group) }

    /** Unlock rule: level 1 always open; level n opens when n-1 is complete.
     *  Boss (5) additionally requires every earlier level complete — the same
     *  sequential rule already guarantees that. */
    fun isUnlocked(level: LevelDef, completedLevelIds: Set<String>): Boolean {
        if (level.indexInWorld == 1) return true
        val previousId = "${level.worldId}-${level.group.id}-${level.indexInWorld - 1}"
        return previousId in completedLevelIds
    }
}

/** Collectible cosmetic items bought with coins (no real money, ever). */
data class CosmeticItem(val id: String, val name: String, val symbol: String, val costCoins: Int, val kind: String)

object Cosmetics {
    val ITEMS: List<CosmeticItem> = listOf(
        CosmeticItem("pet-cat", "Whiskers the Cat", "🐱", 30, "pet"),
        CosmeticItem("pet-dog", "Buddy the Dog", "🐶", 30, "pet"),
        CosmeticItem("pet-owl", "Professor Hoot", "🦉", 50, "pet"),
        CosmeticItem("pet-fox", "Rusty the Fox", "🦊", 50, "pet"),
        CosmeticItem("pet-panda", "Bamboo the Panda", "🐼", 80, "pet"),
        CosmeticItem("pet-dragon", "Ember the Dragon", "🐲", 150, "pet"),
        CosmeticItem("bg-beach", "Beach Background", "🏖️", 40, "background"),
        CosmeticItem("bg-space", "Space Background", "🌌", 40, "background"),
        CosmeticItem("bg-candy", "Candy Background", "🍭", 60, "background"),
        CosmeticItem("bg-underwater", "Underwater Background", "🐠", 60, "background"),
        CosmeticItem("hat-party", "Party Hat", "🎉", 25, "hat"),
        CosmeticItem("hat-crown", "Golden Crown", "👑", 120, "hat")
    )
    fun item(id: String): CosmeticItem? = ITEMS.firstOrNull { it.id == id }
}

/** Avatars are drawn in Compose from palette + face parameters. */
data class AvatarDef(val id: Int, val name: String, val skinHex: Long, val hairHex: Long, val kind: String)

object Avatars {
    val ALL: List<AvatarDef> = listOf(
        AvatarDef(0, "Sunny", 0xFFFFDBB4, 0xFF6D4C41, "kid"),
        AvatarDef(1, "River", 0xFFC68642, 0xFF212121, "kid"),
        AvatarDef(2, "Sky", 0xFFF1C27D, 0xFFF9A825, "kid"),
        AvatarDef(3, "Forest", 0xFF8D5524, 0xFF000000, "kid"),
        AvatarDef(4, "Berry", 0xFFFFDBB4, 0xFFAD1457, "kid"),
        AvatarDef(5, "Ocean", 0xFFE0AC69, 0xFF00838F, "kid"),
        AvatarDef(6, "Kitty", 0xFFFFAB91, 0xFFFF7043, "cat"),
        AvatarDef(7, "Robo", 0xFFB0BEC5, 0xFF546E7A, "robot")
    )
    fun byId(id: Int): AvatarDef = ALL.firstOrNull { it.id == id } ?: ALL[0]
}
