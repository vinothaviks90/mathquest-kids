package ca.mathquest.kids.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.mathquest.kids.ui.homeViewModel
import ca.mathquest.kids.domain.curriculum.Avatars
import ca.mathquest.kids.domain.curriculum.Curriculum
import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.ui.AppViewModel
import ca.mathquest.kids.ui.components.AvatarView
import ca.mathquest.kids.ui.components.BigButton
import ca.mathquest.kids.ui.components.EmptyState
import ca.mathquest.kids.ui.components.SectionTitle
import ca.mathquest.kids.ui.components.StatChip
import ca.mathquest.kids.ui.theme.KidColors
import java.time.LocalDate

@Composable
fun MapScreen(
    appVm: AppViewModel,
    onWorld: (String) -> Unit,
    onDaily: () -> Unit,
    onProgress: () -> Unit,
    onParent: () -> Unit,
    onSettings: () -> Unit,
    homeVm: HomeViewModel = homeViewModel()
) {
    val profile by appVm.currentProfile.collectAsState()
    val settings by appVm.settings.collectAsState()
    val wallet by homeVm.wallet.collectAsState()
    val progress by homeVm.levelProgress.collectAsState()
    val today by homeVm.todayActivity.collectAsState()

    val current = profile
    if (current == null) {
        EmptyState("🗺️", "No explorer yet — let's create one!")
        return
    }
    val group = AgeGroup.fromId(current.ageGroup)
    val completedIds = progress.map { it.levelId }.toSet()
    val dailyId = "daily-${group.id}-${LocalDate.now()}"
    val dailyDone = dailyId in completedIds
    val minutesToday = (today?.activeSeconds ?: 0) / 60
    val overLimit = settings.enforceDailyLimit && minutesToday >= settings.dailyLimitMinutes

    Column(
        Modifier.fillMaxSize().background(KidColors.background(current.backgroundId))
            .verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AvatarView(
                Avatars.byId(current.avatarId), Modifier.size(72.dp),
                hatSymbol = current.hatId?.let { id ->
                    ca.mathquest.kids.domain.curriculum.Cosmetics.item(id)?.symbol
                }
            )
            Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Hi, ${current.nickname}!", style = MaterialTheme.typography.headlineSmall)
                Text(group.title, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF607D8B))
            }
            Box(
                Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White)
                    .clickable { onParent() }.padding(horizontal = 12.dp, vertical = 10.dp)
            ) { Text("👨‍👩‍👧 Grown-ups", fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatChip("⭐", "${wallet?.totalStars ?: 0}")
            StatChip("🪙", "${wallet?.coins ?: 0}")
            StatChip("⚡", "${wallet?.xp ?: 0} XP")
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BigButton("My progress 📈", onClick = onProgress, modifier = Modifier.weight(1f), color = KidColors.SkyBlue)
            BigButton("Settings ⚙️", onClick = onSettings, modifier = Modifier.weight(1f), color = KidColors.Leaf)
        }
        if (overLimit) {
            Card(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF59D)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(
                    "🌙 You've learned for $minutesToday minutes today — time for a rest! Great work, explorer.",
                    Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Card(
            Modifier.fillMaxWidth().clickable(enabled = !overLimit) { onDaily() },
            colors = CardDefaults.cardColors(containerColor = if (dailyDone) Color(0xFFC8E6C9) else KidColors.Sunshine),
            shape = RoundedCornerShape(22.dp)
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("⭐", fontSize = 40.sp)
                Spacer(Modifier.size(12.dp))
                Column {
                    Text("Daily Challenge", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        if (dailyDone) "Done for today — see you tomorrow!" else "Five mixed questions. A new adventure every day!",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
        SectionTitle("Choose your world 🌍")
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth().height(560.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false
        ) {
            items(Curriculum.worldsFor(group)) { world ->
                val worldLevels = Curriculum.levelsFor(world.id, group)
                val worldStars = progress.filter { it.worldId == world.id }.sumOf { it.bestStars }
                val worldDone = progress.count { it.worldId == world.id }
                Card(
                    Modifier.clickable(enabled = !overLimit) { onWorld(world.id) },
                    colors = CardDefaults.cardColors(containerColor = Color(world.colorHex)),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(world.symbol, fontSize = 44.sp)
                        Text(world.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(
                            "$worldDone/${worldLevels.size} levels · $worldStars ⭐",
                            style = MaterialTheme.typography.bodyMedium, color = Color.White
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Tip for grown-ups: difficulty adapts automatically to your child's answers.",
            style = MaterialTheme.typography.bodyMedium, color = Color(0xFF607D8B), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun WorldScreen(
    worldId: String,
    appVm: AppViewModel,
    onLevel: (String) -> Unit,
    onBack: () -> Unit,
    homeVm: HomeViewModel = homeViewModel()
) {
    val profile by appVm.currentProfile.collectAsState()
    val progress by homeVm.levelProgress.collectAsState()
    val current = profile ?: run { EmptyState("🧭", "No explorer selected."); return }
    val group = AgeGroup.fromId(current.ageGroup)
    val world = Curriculum.world(worldId)
    val levels = Curriculum.levelsFor(worldId, group)
    val completedIds = progress.map { it.levelId }.toSet()
    val starsByLevel = progress.associate { it.levelId to it.bestStars }

    Column(
        Modifier.fillMaxSize().background(Color(world.colorHex).copy(alpha = 0.12f))
            .verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White)
                    .clickable { onBack() }.padding(horizontal = 14.dp, vertical = 8.dp)
            ) { Text("⬅ Map", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.size(10.dp))
            Text(world.symbol, fontSize = 36.sp)
            Text(world.title, style = MaterialTheme.typography.headlineSmall)
        }
        Text(world.blurb, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 10.dp))
        levels.forEach { level ->
            val unlocked = Curriculum.isUnlocked(level, completedIds)
            val stars = starsByLevel[level.id] ?: 0
            Card(
                Modifier.fillMaxWidth().padding(vertical = 5.dp)
                    .clickable(enabled = unlocked) { onLevel(level.id) },
                colors = CardDefaults.cardColors(
                    containerColor = if (unlocked) Color.White else Color(0xFFEEEEEE)
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(if (unlocked) 3.dp else 0.dp)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (level.isBoss) "👑" else if (unlocked) "🎮" else "🔒", fontSize = 30.sp)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(level.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${level.skill.title} · ${level.questionCount} questions",
                            style = MaterialTheme.typography.bodyMedium, color = Color(0xFF607D8B)
                        )
                    }
                    if (stars > 0) Text("⭐".repeat(stars), fontSize = 18.sp)
                }
            }
        }
    }
}
