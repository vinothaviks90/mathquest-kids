package ca.mathquest.kids.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.mathquest.kids.domain.curriculum.Avatars
import ca.mathquest.kids.domain.engine.Placement
import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.ui.AppViewModel
import ca.mathquest.kids.ui.components.AvatarView
import ca.mathquest.kids.ui.components.BigButton
import ca.mathquest.kids.ui.components.ChoiceButton
import ca.mathquest.kids.ui.components.ChoiceState
import ca.mathquest.kids.ui.components.VisualRenderer
import ca.mathquest.kids.ui.theme.KidColors
import kotlin.random.Random

@Composable
fun SplashScreen() {
    Box(
        Modifier.fillMaxSize().background(KidColors.Sunshine),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🧮", fontSize = 84.sp)
            Text("MathQuest Kids", style = MaterialTheme.typography.displaySmall, color = KidColors.DeepText)
            Text("Learn math through adventure!", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun WelcomeScreen(appVm: AppViewModel, onStart: () -> Unit, onPickProfile: (Long) -> Unit) {
    val profileList by appVm.profiles.collectAsState()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Text("🧮", fontSize = 72.sp)
        Text("MathQuest Kids", style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
        Text(
            "A math adventure for ages 5–10: explore 10 worlds, play games, earn stars and grow your brain — all offline, no ads, no purchases.",
            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        listOf(
            "🌿" to "Discover: every world starts with a friendly example",
            "🎮" to "Play: counting, sharing, fractions, money, time and more",
            "⭐" to "Grow: the game gently adapts to your child's level"
        ).forEach { (symbol, text) ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(symbol, fontSize = 30.sp)
                    Spacer(Modifier.size(12.dp))
                    Text(text, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        if (profileList.isNotEmpty()) {
            Text("Who is playing today?", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            profileList.forEach { profile ->
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onPickProfile(profile.id) },
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        AvatarView(Avatars.byId(profile.avatarId), Modifier.size(64.dp))
                        Spacer(Modifier.size(12.dp))
                        Column {
                            Text(profile.nickname, style = MaterialTheme.typography.titleLarge)
                            Text(AgeGroup.fromId(profile.ageGroup).title, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        BigButton(
            if (profileList.isEmpty()) "Start the adventure!" else "Add a new explorer",
            onClick = onStart, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "For grown-ups: progress details live behind the parent gate on the map screen. No accounts, no ads, no tracking.",
            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = Color(0xFF607D8B)
        )
    }
}

@Composable
fun AgeSelectScreen(onChosen: (AgeGroup) -> Unit, onPlacement: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        Text("How old is your explorer?", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(
            "Pick an age to start. The game adapts from there — or take the friendly quiz and let it suggest a level.",
            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        AgeGroup.entries.forEach { group ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable { onChosen(group) },
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(3.dp)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text("${group.title}", style = MaterialTheme.typography.headlineSmall)
                    Text("Ages ${group.minAge}–${group.maxAge}", style = MaterialTheme.typography.bodyLarge, color = Color(0xFF607D8B))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        BigButton("🎯 Take the friendly quiz instead", onClick = onPlacement, modifier = Modifier.fillMaxWidth(), color = KidColors.SkyBlue)
    }
}

@Composable
fun PlacementScreen(onDone: (AgeGroup) -> Unit) {
    val questions = remember { Placement.questions(Random(System.nanoTime())) }
    var index by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<Int?>(null) }
    val correctByBand = remember { mutableStateMapOf<AgeGroup, Pair<Int, Int>>() }

    if (index >= questions.size) {
        val suggestion = remember { Placement.suggestedGroup(correctByBand) }
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("🎉", fontSize = 64.sp)
            Text("Great job, explorer!", style = MaterialTheme.typography.headlineMedium)
            Text(
                "We suggest starting as: ${suggestion.title} (ages ${suggestion.minAge}–${suggestion.maxAge}). A grown-up can change this later in the parent area.",
                style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            BigButton("Let's go!", onClick = { onDone(suggestion) }, modifier = Modifier.fillMaxWidth())
        }
        return
    }

    val q = questions[index]
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Question ${index + 1} of ${questions.size}", style = MaterialTheme.typography.titleMedium, color = Color(0xFF607D8B))
        Spacer(Modifier.height(10.dp))
        Text(q.prompt, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        VisualRenderer(q.visual)
        Spacer(Modifier.height(16.dp))
        q.choices.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { choice ->
                    val ci = q.choices.indexOf(choice)
                    ChoiceButton(
                        choice,
                        when {
                            picked == null -> ChoiceState.NORMAL
                            ci == q.correctIndex -> ChoiceState.CORRECT
                            ci == picked -> ChoiceState.WRONG
                            else -> ChoiceState.DIMMED
                        },
                        onClick = { if (picked == null) picked = ci },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }
        if (picked != null) {
            BigButton("Next ➜", onClick = {
                val band = Placement.bandOf(index)
                val (c, t) = correctByBand[band] ?: (0 to 0)
                correctByBand[band] = (c + if (picked == q.correctIndex) 1 else 0) to (t + 1)
                picked = null
                index++
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun AvatarScreen(suggestedGroup: AgeGroup, appVm: AppViewModel, onCreated: () -> Unit) {
    var nickname by remember { mutableStateOf("") }
    var avatarId by remember { mutableIntStateOf(0) }
    var group by remember { mutableStateOf(suggestedGroup) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Create your explorer!", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Use a fun nickname — please don't use a real full name.",
            style = MaterialTheme.typography.bodyLarge, color = Color(0xFF607D8B), textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = nickname, onValueChange = { nickname = it.take(20) },
            label = { Text("Nickname") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        Text("Pick your explorer face:", style = MaterialTheme.typography.titleLarge)
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxWidth().height(230.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            userScrollEnabled = false
        ) {
            items(Avatars.ALL) { avatar ->
                Box(
                    Modifier.clip(RoundedCornerShape(18.dp))
                        .background(if (avatarId == avatar.id) Color(0xFFFFF59D) else Color.White)
                        .border(3.dp, if (avatarId == avatar.id) KidColors.Sunshine else Color.Transparent, RoundedCornerShape(18.dp))
                        .clickable { avatarId = avatar.id }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) { AvatarView(avatar, Modifier.size(72.dp)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Adventure level: ${group.title} (ages ${group.minAge}–${group.maxAge})", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AgeGroup.entries.forEach { g ->
                Box(
                    Modifier.clip(RoundedCornerShape(14.dp))
                        .background(if (g == group) KidColors.Grape else Color.White)
                        .clickable { group = g }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(g.id, fontWeight = FontWeight.ExtraBold, color = if (g == group) Color.White else KidColors.DeepText)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        BigButton("Start exploring! 🚀", onClick = {
            appVm.createProfile(nickname, group.id, avatarId) { onCreated() }
        }, modifier = Modifier.fillMaxWidth())
    }
}
