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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.mathquest.kids.ui.homeViewModel
import ca.mathquest.kids.domain.curriculum.Avatars
import ca.mathquest.kids.domain.curriculum.Cosmetics
import ca.mathquest.kids.domain.curriculum.Curriculum
import ca.mathquest.kids.domain.engine.Achievements
import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.domain.model.Skill
import ca.mathquest.kids.ui.AppViewModel
import ca.mathquest.kids.ui.components.AvatarView
import ca.mathquest.kids.ui.components.BigButton
import ca.mathquest.kids.ui.components.EmptyState
import ca.mathquest.kids.ui.components.MasteryBar
import ca.mathquest.kids.ui.components.SectionTitle
import ca.mathquest.kids.ui.components.StatChip
import ca.mathquest.kids.ui.theme.KidColors

@Composable
fun ProgressScreen(
    appVm: AppViewModel,
    onBack: () -> Unit,
    homeVm: HomeViewModel = homeViewModel()
) {
    val profile by appVm.currentProfile.collectAsState()
    val wallet by homeVm.wallet.collectAsState()
    val masteries by homeVm.masteries.collectAsState()
    val owned by homeVm.cosmetics.collectAsState()
    val unlockedAchievements by homeVm.achievements.collectAsState()
    var shopMessage by remember { mutableStateOf<String?>(null) }

    val current = profile ?: run { EmptyState("📈", "No explorer selected."); return }
    val group = AgeGroup.fromId(current.ageGroup)
    val ownedIds = owned.map { it.itemId }.toSet()
    val achievementIds = unlockedAchievements.map { it.achievementId }.toSet()
    val masteryBySkill = masteries.associateBy { it.skillId }

    Column(
        Modifier.fillMaxSize().background(KidColors.background(current.backgroundId))
            .verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White)
                    .clickable { onBack() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) { Text("⬅ Map", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.size(10.dp))
            Text("My Progress 📈", style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AvatarView(Avatars.byId(current.avatarId), Modifier.size(84.dp), hatSymbol = current.hatId?.let { Cosmetics.item(it)?.symbol })
            Spacer(Modifier.size(12.dp))
            Column {
                Text(current.nickname, style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatChip("⭐", "${wallet?.totalStars ?: 0}")
                    StatChip("🪙", "${wallet?.coins ?: 0}")
                    StatChip("⚡", "${wallet?.xp ?: 0}")
                }
            }
        }

        SectionTitle("My skills 🌱➜🌟")
        Curriculum.skillsFor(group).forEach { skill: Skill ->
            val m = masteryBySkill[skill.id]
            val accuracy = if (m == null || m.attempts == 0) "Not started yet"
                else "${(m.correct * 100 / m.attempts)}% right · ${m.attempts} questions"
            Card(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(Modifier.padding(14.dp)) {
                    MasteryBar(skill.title, m?.masteryLevel ?: 0, accuracy)
                }
            }
        }

        SectionTitle("My badges 🏅")
        Achievements.ALL.chunked(3).forEach { rowDefs ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowDefs.forEach { def ->
                    val has = def.id in achievementIds
                    Card(
                        Modifier.weight(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = if (has) Color(0xFFFFF59D) else Color(0xFFF5F5F5)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (has) def.symbol else "🔒", fontSize = 26.sp)
                            Text(def.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(def.description, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF607D8B))
                        }
                    }
                }
                if (rowDefs.size < 3) repeat(3 - rowDefs.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(8.dp))
        }

        SectionTitle("Treasure shop 🛍️ (coins only — never real money)")
        if (shopMessage != null) {
            Text(shopMessage!!, fontWeight = FontWeight.Bold, color = KidColors.Grape)
            Spacer(Modifier.height(6.dp))
        }
        Cosmetics.ITEMS.forEach { item ->
            val has = item.id in ownedIds
            val equipped = when (item.kind) {
                "background" -> current.backgroundId == item.id
                "hat" -> current.hatId == item.id
                else -> false
            }
            Card(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.symbol, fontSize = 34.sp)
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            when {
                                equipped -> "Equipped ✓"
                                has -> "Yours!"
                                else -> "${item.costCoins} 🪙"
                            },
                            style = MaterialTheme.typography.bodyMedium, color = Color(0xFF607D8B)
                        )
                    }
                    when {
                        equipped -> Text("✓", fontSize = 22.sp)
                        has && item.kind == "background" -> BigButton("Use", onClick = { homeVm.equipBackground(current.id, item.id) })
                        has && item.kind == "hat" -> BigButton("Wear", onClick = { homeVm.equipHat(current.id, item.id) })
                        has -> Text("🐾", fontSize = 22.sp)
                        else -> BigButton("Buy", onClick = {
                            homeVm.buyCosmetic(current.id, item.id) { ok ->
                                shopMessage = if (ok) "You got ${item.name}! 🎉" else "Not enough coins yet — finish more levels! 🪙"
                            }
                        })
                    }
                }
            }
        }
        if (current.backgroundId != null) {
            BigButton("Remove background", onClick = { homeVm.equipBackground(current.id, null) }, modifier = Modifier.fillMaxWidth(), color = KidColors.Coral)
        }
        Spacer(Modifier.height(16.dp))
    }
}
