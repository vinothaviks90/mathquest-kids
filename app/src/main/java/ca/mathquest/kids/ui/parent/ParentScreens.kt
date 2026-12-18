package ca.mathquest.kids.ui.parent

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.mathquest.kids.ui.homeViewModel
import ca.mathquest.kids.ui.parentViewModel
import ca.mathquest.kids.data.backup.BackupCodec
import ca.mathquest.kids.data.repo.ProgressRepository
import ca.mathquest.kids.domain.curriculum.Curriculum
import ca.mathquest.kids.domain.engine.AdaptiveEngine
import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.domain.model.Skill
import ca.mathquest.kids.ui.AppViewModel
import ca.mathquest.kids.ui.components.BigButton
import ca.mathquest.kids.ui.components.EmptyState
import ca.mathquest.kids.ui.components.SectionTitle
import ca.mathquest.kids.ui.home.HomeViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.random.Random

/** Simple parent verification: an arithmetic question a grown-up can answer.
 *  Keeps children out of settings/reset areas without accounts or passwords. */
@Composable
fun ParentGateScreen(onPassed: () -> Unit, onBack: () -> Unit) {
    val challenge = remember { val a = Random.nextInt(6, 14); val b = Random.nextInt(6, 9); val c = Random.nextInt(11, 30); Triple(a, b, c) }
    val expected = challenge.first * challenge.second + challenge.third
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("👨‍👩‍👧", fontSize = 60.sp)
        Text("Grown-ups only", style = MaterialTheme.typography.headlineMedium)
        Text(
            "To open the parent area, please solve this:",
            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "${challenge.first} × ${challenge.second} + ${challenge.third} = ?",
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = input, onValueChange = { input = it.filter { ch -> ch.isDigit() || ch == '-' } },
            label = { Text("Answer") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        BigButton("Open parent area", onClick = {
            if (input.toIntOrNull() == expected) onPassed()
            else error = "Not quite — try again."
        }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onBack) { Text("Back") }
    }
}

@Composable
fun ParentDashboardScreen(
    appVm: AppViewModel,
    onBack: () -> Unit,
    onBackup: () -> Unit,
    parentVm: ParentViewModel = parentViewModel(),
    homeVm: HomeViewModel = homeViewModel()
) {
    val profile by appVm.currentProfile.collectAsState()
    val masteries by homeVm.masteries.collectAsState()
    val week by homeVm.weekActivity.collectAsState()
    val recent by parentVm.recentAttempts.collectAsState()
    val wallet by homeVm.wallet.collectAsState()
    var confirmReset by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    val current = profile ?: run { EmptyState("👨‍👩‍👧", "No profile selected."); return }
    val group = AgeGroup.fromId(current.ageGroup)
    val masteryBySkill = masteries.associateBy { it.skillId }
    val weekMinutes = week.sumOf { it.activeSeconds } / 60
    val weekQuestions = week.sumOf { it.questionsAnswered }
    val todayMinutes = (week.firstOrNull { it.epochDay == LocalDate.now().toEpochDay() }?.activeSeconds ?: 0) / 60
    val snapshots = Curriculum.skillsFor(group).map { skill ->
        val m = masteryBySkill[skill.id]
        ca.mathquest.kids.domain.engine.SkillSnapshot(
            skill = skill,
            attempts = m?.attempts ?: 0, correct = m?.correct ?: 0,
            hintsUsed = m?.hintsUsed ?: 0,
            recentResults = ProgressRepository.parseRecent(m?.recentResults ?: ""),
            tier = m?.tier ?: 1, masteryLevel = m?.masteryLevel ?: 0,
            lastPracticedEpochDay = m?.lastPracticedEpochDay ?: 0,
            trapCounts = ProgressRepository.parseTraps(m?.trapCounts ?: "")
        )
    }
    val recommended = AdaptiveEngine.recommendNext(snapshots, Curriculum.skillsFor(group))

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("⬅ Back") }
            Text("Parent Dashboard", style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            "${current.nickname} · ${group.title} (ages ${group.minAge}–${group.maxAge})",
            style = MaterialTheme.typography.bodyLarge, color = Color(0xFF607D8B)
        )
        if (notice != null) {
            Text(notice!!, fontWeight = FontWeight.Bold, color = ca.mathquest.kids.ui.theme.KidColors.Grape)
        }
        SectionTitle("This week")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "⏱️" to "$weekMinutes min learning",
                "❓" to "$weekQuestions questions",
                "📅" to "Today: $todayMinutes min",
                "⚡" to "${wallet?.xp ?: 0} XP total"
            ).forEach { (symbol, text) ->
                Card(
                    Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(symbol, fontSize = 22.sp)
                        Text(text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        SectionTitle("Skills")
        snapshots.forEach { snap ->
            val misconceptions = AdaptiveEngine.misconceptions(snap.trapCounts)
            Card(
                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snap.skill.title, fontWeight = FontWeight.Bold)
                        Text(AdaptiveEngine.statusLabel(snap), color = Color(0xFF607D8B))
                    }
                    Text(
                        if (snap.attempts == 0) "No questions yet"
                        else "${snap.correct}/${snap.attempts} correct (${(snap.accuracy * 100).toInt()}%) · mastery ${snap.masteryLevel}/5 · difficulty tier ${snap.tier}/5",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (misconceptions.isNotEmpty()) {
                        Text(
                            "Watch for: ${misconceptions.joinToString(", ") { humanTrap(it) }}",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
        SectionTitle("Recommended next")
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF59D)), modifier = Modifier.fillMaxWidth()) {
            Text(
                if (recommended == null) "Every skill is mastered — amazing! Try a boss level or the daily challenge."
                else "Practise ${recommended.title} next — it balances new learning with revisiting older skills (spaced practice).",
                Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge
            )
        }
        SectionTitle("Recent activity")
        if (recent.isEmpty()) {
            Text("No questions answered yet.", style = MaterialTheme.typography.bodyLarge)
        } else {
            recent.take(8).forEach { attempt ->
                val skillTitle = Skill.fromId(attempt.skillId).title
                Text(
                    "${if (attempt.correct) "✅" else "💡"} $skillTitle — ${if (attempt.correct) "correct" else "needed the explanation"}${if (attempt.hintUsed) " (used a hint)" else ""}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        SectionTitle("Adventure level")
        Text("Age suggests the starting point; the adaptive engine adjusts difficulty per skill. You can move the starting level here:", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AgeGroup.entries.forEach { g ->
                TextButton(onClick = { parentVm.changeGroup(current.id, g.id) }) {
                    Text("${g.title}${if (g == group) " ✓" else ""}")
                }
            }
        }
        SectionTitle("Data controls")
        BigButton("Backup, restore & export 💾", onClick = onBackup, modifier = Modifier.fillMaxWidth(), color = ca.mathquest.kids.ui.theme.KidColors.SkyBlue)
        Spacer(Modifier.height(8.dp))
        BigButton("Reset this child's progress", onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth(), color = ca.mathquest.kids.ui.theme.KidColors.Coral)
        Spacer(Modifier.height(8.dp))
        BigButton("Delete this profile", onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth(), color = ca.mathquest.kids.ui.theme.KidColors.Coral)
        Spacer(Modifier.height(8.dp))
        Text(
            "Privacy: all data stays on this device. No accounts, no ads, no trackers, no in-app purchases. The only name stored is the nickname you chose.",
            style = MaterialTheme.typography.bodyMedium, color = Color(0xFF607D8B)
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset progress?") },
            text = { Text("This erases ${current.nickname}'s stars, XP, mastery and history. The profile itself stays. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    parentVm.resetProgress(current.id) { notice = "Progress reset." }
                    confirmReset = false
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } }
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete profile?") },
            text = { Text("This permanently deletes ${current.nickname}'s profile and all progress. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    parentVm.deleteProfile(current.id) { onBack() }
                    confirmDelete = false
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

private fun humanTrap(tag: String): String = when (tag) {
    "forgot-carry" -> "forgetting to carry when adding"
    "forgot-borrow" -> "forgetting to borrow when subtracting"
    "swapped-fraction" -> "mixing up the top and bottom of fractions"
    "unequal-scaling" -> "scaling only one part of a fraction"
    "swapped-hands" -> "mixing up the clock hands"
    "area-vs-perimeter" -> "mixing up area and perimeter"
    "decimal-length" -> "thinking longer decimals are always bigger"
    else -> tag
}

@Composable
fun SettingsScreen(appVm: AppViewModel, onBack: () -> Unit) {
    val settings by appVm.settings.collectAsState()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("⬅ Back") }
            Text("Settings ⚙️", style = MaterialTheme.typography.headlineSmall)
        }
        SettingToggle("Sound effects 🔊", settings.soundEffects) { v -> appVm.updateSettings { it.copy(soundEffects = v) } }
        SettingToggle("Gentle music 🎵 (synthesized, off by default)", settings.music) { v -> appVm.updateSettings { it.copy(music = v) } }
        SettingToggle("Spoken instructions 🗣️", settings.narration) { v -> appVm.updateSettings { it.copy(narration = v) } }
        SettingToggle("Reduced motion 🕊️ (calmer animations)", settings.reducedMotion) { v -> appVm.updateSettings { it.copy(reducedMotion = v) } }
        SettingToggle("Relaxed mode 😌 (no countdown timers)", settings.relaxedMode) { v -> appVm.updateSettings { it.copy(relaxedMode = v) } }
        Spacer(Modifier.height(8.dp))
        Text("Daily learning goal: ${settings.dailyLimitMinutes} minutes", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = settings.dailyLimitMinutes.toFloat(),
            onValueChange = { v -> appVm.updateSettings { it.copy(dailyLimitMinutes = v.toInt()) } },
            valueRange = 5f..120f, steps = 22
        )
        SettingToggle("Stop new adventures when the daily goal is reached", settings.enforceDailyLimit) { v ->
            appVm.updateSettings { it.copy(enforceDailyLimit = v) }
        }
        Text(
            "The daily goal is a gentle guide, never a punishment — finished adventures always complete and celebrate.",
            style = MaterialTheme.typography.bodyMedium, color = Color(0xFF607D8B)
        )
    }
}

@Composable
private fun SettingToggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = onChange)
    }
}

@Composable
fun BackupScreen(
    appVm: AppViewModel,
    onBack: () -> Unit,
    parentVm: ParentViewModel = parentViewModel()
) {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { parentVm.backup.exportTo(uri) }
                    .onSuccess { message = "Backup saved! Keep it somewhere safe. 💾" }
                    .onFailure { message = "Export failed: ${it.message}" }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pendingImport = uri }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("⬅ Back") }
            Text("Backup & Restore", style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            "Backups contain learning progress only (nickname, stars, mastery, history). The file is checked for damage or changes before anything is restored — a bad file never erases current progress.",
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(14.dp))
        if (message != null) {
            Text(message!!, fontWeight = FontWeight.Bold, color = ca.mathquest.kids.ui.theme.KidColors.Grape)
            Spacer(Modifier.height(10.dp))
        }
        BigButton("Save a backup 💾", onClick = {
            exportLauncher.launch("mathquest-backup-${LocalDate.now()}.txt")
        }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        BigButton("Restore from a backup 📂", onClick = {
            importLauncher.launch(arrayOf("text/plain", "*/*"))
        }, modifier = Modifier.fillMaxWidth(), color = ca.mathquest.kids.ui.theme.KidColors.SkyBlue)
    }

    if (pendingImport != null) {
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Replace all progress?") },
            text = { Text("Restoring replaces ALL current profiles and progress with the backup's contents. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    val uri = pendingImport!!
                    pendingImport = null
                    scope.launch {
                        runCatching { parentVm.backup.importFrom(uri) }
                            .onSuccess { count -> message = "Restored $count profile(s) from backup. ✅" }
                            .onFailure { e ->
                                message = when (e) {
                                    is BackupCodec.BackupFormatException -> "That file isn't a valid MathQuest backup: ${e.message}"
                                    else -> "Restore failed: ${e.message}"
                                }
                            }
                    }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancel") } }
        )
    }
}
