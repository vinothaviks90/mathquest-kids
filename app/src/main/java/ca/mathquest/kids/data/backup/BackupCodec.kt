package ca.mathquest.kids.data.backup

import ca.mathquest.kids.data.db.AchievementEntity
import ca.mathquest.kids.data.db.AttemptEntity
import ca.mathquest.kids.data.db.ChildProfileEntity
import ca.mathquest.kids.data.db.CosmeticUnlockEntity
import ca.mathquest.kids.data.db.DailyActivityEntity
import ca.mathquest.kids.data.db.LevelProgressEntity
import ca.mathquest.kids.data.db.SkillMasteryEntity
import ca.mathquest.kids.data.db.WalletEntity
import java.security.MessageDigest

/** Snapshot of every progress table, as exported/imported in a backup. */
data class BackupData(
    val exportedAtMillis: Long,
    val profiles: List<ChildProfileEntity>,
    val masteries: List<SkillMasteryEntity>,
    val attempts: List<AttemptEntity>,
    val levelProgress: List<LevelProgressEntity>,
    val wallets: List<WalletEntity>,
    val achievements: List<AchievementEntity>,
    val daily: List<DailyActivityEntity>,
    val cosmetics: List<CosmeticUnlockEntity>
)

/**
 * Versioned, checksummed backup format (UTF-8 text). Structure:
 *
 *   MATHQUEST_BACKUP
 *   version=1
 *   exportedAtMillis=<long>
 *   checksum=<sha-256 hex of the body>
 *   <blank>
 *   [profiles] count rows...
 *   [mastery] ...
 *   [attempts] [levels] [wallets] [achievements] [daily] [cosmetics]
 *
 * Parsing is strict and completes BEFORE anything is written to the
 * database, so an invalid file can never destroy existing progress.
 * Only learning progress is exported — no names beyond the parent-chosen
 * nickname, no device identifiers, nothing personal.
 */
object BackupCodec {
    const val MAGIC = "MATHQUEST_BACKUP"
    const val CURRENT_VERSION = 1

    class BackupFormatException(message: String) : IllegalArgumentException(message)

    fun serialize(data: BackupData): String {
        val body = StringBuilder()
        fun section(name: String, rows: List<String>) {
            body.append('[').append(name).append("] ").append(rows.size).append('\n')
            rows.forEach { body.append(it).append('\n') }
        }
        section("profiles", data.profiles.map { p ->
            row(p.id, p.nickname, p.ageGroup, p.avatarId, p.backgroundId ?: "", p.hatId ?: "", p.createdAtMillis)
        })
        section("mastery", data.masteries.map { m ->
            row(m.profileId, m.skillId, m.attempts, m.correct, m.hintsUsed, m.totalResponseMs, m.recentResults, m.tier, m.masteryLevel, m.lastPracticedEpochDay, m.trapCounts)
        })
        section("attempts", data.attempts.map { a ->
            row(a.id, a.profileId, a.skillId, a.levelId, if (a.correct) 1 else 0, if (a.hintUsed) 1 else 0, a.responseMs, a.trapTag ?: "", a.timestampMillis)
        })
        section("levels", data.levelProgress.map { l ->
            row(l.profileId, l.levelId, l.worldId, l.bestStars, l.completions, l.lastCompletedAtMillis)
        })
        section("wallets", data.wallets.map { w -> row(w.profileId, w.xp, w.coins, w.totalStars) })
        section("achievements", data.achievements.map { a -> row(a.profileId, a.achievementId, a.unlockedAtMillis) })
        section("daily", data.daily.map { d -> row(d.profileId, d.epochDay, d.activeSeconds, d.questionsAnswered, d.sessions) })
        section("cosmetics", data.cosmetics.map { c -> row(c.profileId, c.itemId, c.purchasedAtMillis) })

        val bodyText = body.toString()
        val header = listOf(
            MAGIC, "version=$CURRENT_VERSION", "exportedAtMillis=${data.exportedAtMillis}",
            "checksum=${sha256Hex(bodyText)}", ""
        ).joinToString("\n")
        return header + "\n" + bodyText
    }

    fun parse(text: String): BackupData {
        val normalized = text.replace("\r\n", "\n")
        val sep = normalized.indexOf("\n\n")
        if (sep < 0) throw BackupFormatException("Not a MathQuest backup file")
        val headerLines = normalized.substring(0, sep).split("\n")
        val body = normalized.substring(sep + 2)
        if (headerLines.firstOrNull() != MAGIC) throw BackupFormatException("Not a MathQuest backup file")
        val header = headerLines.drop(1).associate { line ->
            val eq = line.indexOf('=')
            if (eq <= 0) throw BackupFormatException("Corrupt header line: '$line'")
            line.substring(0, eq) to line.substring(eq + 1)
        }
        val version = header["version"]?.toIntOrNull() ?: throw BackupFormatException("Missing backup version")
        if (version != CURRENT_VERSION) throw BackupFormatException("Unsupported backup version: $version")
        val exportedAt = header["exportedAtMillis"]?.toLongOrNull() ?: throw BackupFormatException("Missing export timestamp")
        val checksum = header["checksum"] ?: throw BackupFormatException("Missing integrity checksum")
        if (!sha256Hex(body).equals(checksum, ignoreCase = true)) {
            throw BackupFormatException("Backup failed its integrity check — the file may be corrupt or modified")
        }

        val sections = linkedMapOf<String, List<List<String>>>()
        var currentName: String? = null
        var currentRows = mutableListOf<List<String>>()
        var expectedCount = -1
        fun closeSection() {
            val name = currentName ?: return
            if (expectedCount >= 0 && currentRows.size != expectedCount) {
                throw BackupFormatException("Section [$name] is incomplete: expected $expectedCount rows, found ${currentRows.size}")
            }
            sections[name] = currentRows
        }
        for (rawLine in body.split("\n")) {
            val line = rawLine.trimEnd('\r')
            if (line.isBlank()) continue
            if (line.startsWith("[")) {
                closeSection()
                val match = Regex("""\[(\w+)] (\d+)""").matchEntire(line)
                    ?: throw BackupFormatException("Corrupt section header: '$line'")
                currentName = match.groupValues[1]
                expectedCount = match.groupValues[2].toInt()
                currentRows = mutableListOf()
            } else {
                currentRows.add(splitEscaped(line))
            }
        }
        closeSection()

        fun rows(name: String): List<List<String>> = sections[name] ?: emptyList()
        fun f(fields: List<String>, i: Int, section: String): String =
            fields.getOrNull(i) ?: throw BackupFormatException("Row in [$section] is missing field ${i + 1}")
        fun longF(fields: List<String>, i: Int, section: String): Long =
            f(fields, i, section).toLongOrNull() ?: throw BackupFormatException("Row in [$section] has an invalid number")
        fun intF(fields: List<String>, i: Int, section: String): Int = longF(fields, i, section).toInt()

        val profiles = rows("profiles").map { r ->
            ChildProfileEntity(
                id = longF(r, 0, "profiles"), nickname = f(r, 1, "profiles"),
                ageGroup = f(r, 2, "profiles"), avatarId = intF(r, 3, "profiles"),
                backgroundId = f(r, 4, "profiles").ifBlank { null },
                hatId = f(r, 5, "profiles").ifBlank { null },
                createdAtMillis = longF(r, 6, "profiles")
            )
        }
        if (profiles.isEmpty()) throw BackupFormatException("Backup contains no child profiles")
        val profileIds = profiles.map { it.id }.toSet()

        val masteries = rows("mastery").map { r ->
            SkillMasteryEntity(
                profileId = longF(r, 0, "mastery"), skillId = f(r, 1, "mastery"),
                attempts = intF(r, 2, "mastery"), correct = intF(r, 3, "mastery"),
                hintsUsed = intF(r, 4, "mastery"), totalResponseMs = longF(r, 5, "mastery"),
                recentResults = f(r, 6, "mastery"), tier = intF(r, 7, "mastery"),
                masteryLevel = intF(r, 8, "mastery"), lastPracticedEpochDay = longF(r, 9, "mastery"),
                trapCounts = f(r, 10, "mastery")
            )
        }
        val attempts = rows("attempts").map { r ->
            AttemptEntity(
                id = longF(r, 0, "attempts"), profileId = longF(r, 1, "attempts"),
                skillId = f(r, 2, "attempts"), levelId = f(r, 3, "attempts"),
                correct = intF(r, 4, "attempts") == 1, hintUsed = intF(r, 5, "attempts") == 1,
                responseMs = longF(r, 6, "attempts"), trapTag = f(r, 7, "attempts").ifBlank { null },
                timestampMillis = longF(r, 8, "attempts")
            )
        }
        val levels = rows("levels").map { r ->
            LevelProgressEntity(
                profileId = longF(r, 0, "levels"), levelId = f(r, 1, "levels"),
                worldId = f(r, 2, "levels"), bestStars = intF(r, 3, "levels"),
                completions = intF(r, 4, "levels"), lastCompletedAtMillis = longF(r, 5, "levels")
            )
        }
        val wallets = rows("wallets").map { r ->
            WalletEntity(longF(r, 0, "wallets"), intF(r, 1, "wallets"), intF(r, 2, "wallets"), intF(r, 3, "wallets"))
        }
        val achievements = rows("achievements").map { r ->
            AchievementEntity(longF(r, 0, "achievements"), f(r, 1, "achievements"), longF(r, 2, "achievements"))
        }
        val daily = rows("daily").map { r ->
            DailyActivityEntity(
                longF(r, 0, "daily"), longF(r, 1, "daily"), intF(r, 2, "daily"),
                intF(r, 3, "daily"), intF(r, 4, "daily")
            )
        }
        val cosmetics = rows("cosmetics").map { r ->
            CosmeticUnlockEntity(longF(r, 0, "cosmetics"), f(r, 1, "cosmetics"), longF(r, 2, "cosmetics"))
        }

        // Referential sanity: every child row must belong to an exported profile.
        val orphan = masteries.any { it.profileId !in profileIds } ||
            attempts.any { it.profileId !in profileIds } ||
            levels.any { it.profileId !in profileIds } ||
            wallets.any { it.profileId !in profileIds } ||
            achievements.any { it.profileId !in profileIds } ||
            daily.any { it.profileId !in profileIds } ||
            cosmetics.any { it.profileId !in profileIds }
        if (orphan) throw BackupFormatException("Backup contains progress for a missing profile")

        return BackupData(exportedAt, profiles, masteries, attempts, levels, wallets, achievements, daily, cosmetics)
    }

    private fun row(vararg fields: Any): String = fields.joinToString("|") { escape(it.toString()) }

    private fun escape(raw: String): String = buildString {
        for (c in raw) {
            when (c) {
                '\\' -> append("\\\\")
                '|' -> append("\\|")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(c)
            }
        }
    }

    private fun splitEscaped(line: String): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '\\' && i + 1 < line.length -> {
                    when (line[i + 1]) {
                        'n' -> current.append('\n')
                        'r' -> current.append('\r')
                        '|' -> current.append('|')
                        '\\' -> current.append('\\')
                        else -> { current.append(c); current.append(line[i + 1]) }
                    }
                    i += 2
                }
                c == '|' -> { fields.add(current.toString()); current.clear(); i++ }
                else -> { current.append(c); i++ }
            }
        }
        fields.add(current.toString())
        return fields
    }

    private fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
