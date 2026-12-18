package ca.mathquest.kids.ui.game

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.mathquest.kids.ui.gameViewModel
import ca.mathquest.kids.domain.engine.Achievements
import ca.mathquest.kids.domain.engine.RewardCalculator
import ca.mathquest.kids.domain.model.GameMode
import ca.mathquest.kids.domain.model.InteractiveData
import ca.mathquest.kids.domain.model.Skill
import ca.mathquest.kids.ui.AppViewModel
import ca.mathquest.kids.ui.components.BigButton
import ca.mathquest.kids.ui.components.ChoiceButton
import ca.mathquest.kids.ui.components.ChoiceState
import ca.mathquest.kids.ui.components.StarRow
import ca.mathquest.kids.ui.components.VisualRenderer
import ca.mathquest.kids.ui.theme.KidColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val ENCOURAGEMENTS = listOf(
    "Let's try another way! 💡",
    "You're getting closer! 🌈",
    "Good thinking — try once more! 💪",
    "Almost! Look carefully! 🔍"
)

private val DISCOVER: Map<Skill, Pair<String, String>> = mapOf(
    Skill.COUNTING to ("Counting Quest" to "Touch each thing one time and say the numbers out loud: 1, 2, 3… The last number you say tells you how many there are!"),
    Skill.COMPARISON to ("Which is More?" to "To compare numbers, look at how big they are. 7 is more than 4 because 7 comes later when we count."),
    Skill.SEQUENCING to ("Number Stairs" to "Numbers climb like stairs — each step is a little bigger. Find the pattern and climb in order!"),
    Skill.SHAPES to ("Shape Safari" to "Shapes are all around us! Count the sides: a triangle has 3, a square has 4, and a circle has none — it just rolls!"),
    Skill.ADDITION to ("Adding Means Together" to "Adding puts groups together. 3 apples + 2 apples = 5 apples. Count them all to check!"),
    Skill.SUBTRACTION to ("Taking Away" to "Subtraction takes some away. If you have 7 balloons and 2 fly away, count what's left: 5!"),
    Skill.MULTIPLICATION to ("Groups of Things" to "Multiplication is adding equal groups fast! 3 groups of 4 stars = 4 + 4 + 4 = 12 stars."),
    Skill.DIVISION to ("Sharing Fairly" to "Division shares things equally. 12 cupcakes for 3 friends means 4 each — everyone gets the same!"),
    Skill.FRACTIONS to ("Equal Pieces" to "A fraction is a piece of a whole cut into EQUAL parts. 1/2 means one of two equal pieces."),
    Skill.PLACE_VALUE to ("Place Value Power" to "Where a digit sits changes its value! In 347, the 4 is in the tens place, so it means 40."),
    Skill.MONEY to ("Coin Quest" to "Canadian coins: nickel 5¢, dime 10¢, quarter 25¢, loonie $1, toonie $2. Add them from biggest to smallest!"),
    Skill.TIME to ("Clock Explorer" to "The short hand tells the hour, the long hand tells the minutes. Count the long hand by 5s!"),
    Skill.PATTERNS to ("Pattern Detective" to "Patterns repeat! 🔴🔵🔴🔵 — red, blue, red, blue. Find what repeats and you can predict what's next."),
    Skill.GEOMETRY to ("Geometry Galaxy" to "Perimeter walks AROUND a shape (add all sides). Area covers the INSIDE (length × width)."),
    Skill.DECIMALS to ("Decimal Discovery" to "Decimals are pieces of a whole: 0.5 is half — the same as 1/2! Compare them place by place."),
    Skill.WORD_PROBLEMS to ("Story Solver" to "Word problems hide math in stories! 'In all' means add. 'Left' means subtract. Read slowly and find the numbers.")
)

@Composable
fun GameScreen(
    levelId: String,
    appVm: AppViewModel,
    onExit: () -> Unit,
    onReplay: () -> Unit,
    vm: GameViewModel = gameViewModel()
) {
    val state by vm.state.collectAsState()
    val settings by appVm.settings.collectAsState()

    when (state.phase) {
        GamePhase.LOADING -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text("Loading your adventure…", style = MaterialTheme.typography.bodyLarge)
            }
        }

        GamePhase.DISCOVER -> {
            val skill = state.level?.skill ?: Skill.COUNTING
            val (title, text) = DISCOVER[skill] ?: ("Let's Learn!" to "Watch carefully, then try it yourself!")
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(24.dp))
                Text("🔍 Discover", style = MaterialTheme.typography.titleMedium, color = KidColors.Grape)
                Text(title, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(14.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Text(text, Modifier.padding(22.dp), style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "First we'll practise together, then you play. Mistakes are welcome — they help your brain grow! 🌱",
                    style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                BigButton("Let's play! 🎮", onClick = { vm.beginQuestions() }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                BigButton("Back to map", onClick = onExit, modifier = Modifier.fillMaxWidth(), color = KidColors.Coral)
            }
        }

        GamePhase.ANSWERING, GamePhase.FEEDBACK -> {
            val q = state.question
            Column(
                Modifier.fillMaxSize().background(Color(0xFFFFF8E1))
                    .verticalScroll(rememberScrollState()).padding(20.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White)
                            .clickable { onExit() }.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) { Text("✖ Quit", fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Question ${state.index + 1} of ${state.total}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.weight(1f))
                    if (state.secondsLeft != null) {
                        Text("⏱ ${state.secondsLeft}s", fontWeight = FontWeight.Bold, color = KidColors.Coral)
                    }
                }
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { (state.index) / state.total.coerceAtLeast(1).toFloat() },
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                    color = KidColors.Leaf, trackColor = Color(0xFFE0E0E0)
                )
                if (q == null) return@Column
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(q.prompt, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    Box(
                        Modifier.clip(CircleShape).background(KidColors.SkyBlue)
                            .clickable { vm.narrateCurrent() }.padding(10.dp)
                    ) { Text("🔊", fontSize = 20.sp) }
                }
                Spacer(Modifier.height(10.dp))
                VisualRenderer(q.visual, Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))

                if (state.phase == GamePhase.FEEDBACK) {
                    FeedbackCard(state.lastCorrect, q.explanation, q.correctAnswer)
                    Spacer(Modifier.height(14.dp))
                    BigButton(
                        if (state.index + 1 >= state.total) "Finish 🏁" else "Next ➜",
                        onClick = { vm.next() }, modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    if (state.wrongPicks.isNotEmpty()) {
                        Text(
                            ENCOURAGEMENTS[state.index % ENCOURAGEMENTS.size],
                            style = MaterialTheme.typography.titleMedium, color = KidColors.Coral
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    when {
                        q.interactive is InteractiveData.OrderTap -> OrderTapBody(state, vm)
                        q.interactive is InteractiveData.CountTap -> {
                            CountTapBody(q.interactive, state.countTaps) { vm.toggleCount(it) }
                            Spacer(Modifier.height(10.dp))
                            Text("Counted: ${state.countTaps.size}", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            ChoicesGrid(q.choices, q.correctIndex, state.wrongPicks, state.revealedCorrect) { vm.choose(it) }
                        }
                        state.level?.mode == GameMode.CATCH && !settings.reducedMotion -> CatchBody(q.choices, state.wrongPicks) { vm.choose(it) }
                        else -> ChoicesGrid(q.choices, q.correctIndex, state.wrongPicks, state.revealedCorrect) { vm.choose(it) }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (state.hintShown) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF59D)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("💡 ${q.hint}", Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
                        }
                    } else {
                        BigButton("💡 I need a hint", onClick = { vm.showHint() }, modifier = Modifier.fillMaxWidth(), color = KidColors.Sunshine)
                    }
                }
            }
        }

        GamePhase.FINISHED -> {
            if (state.error != null) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("🛠️", fontSize = 56.sp)
                    Text(state.error!!, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    BigButton("Back to map", onClick = onExit, modifier = Modifier.fillMaxWidth())
                }
                return
            }
            val outcome = state.outcome
            val grant = state.grant
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(20.dp))
                Text("🎉", fontSize = 72.sp)
                Text("Adventure complete!", style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                if (outcome != null) {
                    Text(
                        RewardCalculator.celebrationMessage(outcome),
                        style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    StarRow(grant?.stars ?: RewardCalculator.starsFor(outcome), size = 48)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "You got ${outcome.correctAnswers} of ${outcome.questionsAnswered} right!",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                if (grant != null && !grant.alreadyProcessed) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Text("⚡ +${grant.xp} XP", Modifier.padding(14.dp), fontWeight = FontWeight.Bold)
                        }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Text("🪙 +${grant.coins} coins", Modifier.padding(14.dp), fontWeight = FontWeight.Bold)
                        }
                    }
                    if (grant.newAchievements.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Text("New badges!", style = MaterialTheme.typography.headlineSmall)
                        grant.newAchievements.forEach { id ->
                            val def = Achievements.ALL.firstOrNull { it.id == id }
                            if (def != null) Text("${def.symbol} ${def.title} — ${def.description}", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                if (state.level?.worldId != "daily") {
                    BigButton("Play again 🔁", onClick = onReplay, modifier = Modifier.fillMaxWidth(), color = KidColors.SkyBlue)
                    Spacer(Modifier.height(10.dp))
                }
                BigButton("Back to map 🗺️", onClick = onExit, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun FeedbackCard(correct: Boolean, explanation: String, correctAnswer: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = if (correct) Color(0xFFC8E6C9) else Color(0xFFFFF59D)),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (correct) "✅ Great thinking!" else "💪 Good try — let's learn!", style = MaterialTheme.typography.headlineSmall)
            if (!correct && correctAnswer.isNotBlank()) {
                Text("The answer is: $correctAnswer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(6.dp))
            Text(explanation, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ChoicesGrid(
    choices: List<String>, correctIndex: Int,
    wrongPicks: Set<Int>, revealed: Boolean,
    onChoose: (Int) -> Unit
) {
    choices.chunked(2).forEach { rowChoices ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            rowChoices.forEach { choice ->
                val idx = choices.indexOf(choice)
                ChoiceButton(
                    choice,
                    when {
                        revealed && idx == correctIndex -> ChoiceState.CORRECT
                        idx in wrongPicks -> ChoiceState.WRONG
                        revealed -> ChoiceState.DIMMED
                        else -> ChoiceState.NORMAL
                    },
                    onClick = { onChoose(idx) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (rowChoices.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CountTapBody(data: InteractiveData.CountTap, tapped: Set<Int>, onToggle: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        val perRow = 5
        val rows = (data.count + perRow - 1) / perRow
        for (r in 0 until rows) {
            Row(horizontalArrangement = Arrangement.Center) {
                for (i in 0 until minOf(perRow, data.count - r * perRow)) {
                    val index = r * perRow + i
                    val counted = index in tapped
                    Box(
                        Modifier.padding(3.dp).size(56.dp).clip(CircleShape)
                            .background(if (counted) Color(0xFFC8E6C9) else Color.White)
                            .border(2.dp, if (counted) KidColors.Leaf else KidColors.SkyBlue, CircleShape)
                            .clickable { onToggle(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(data.symbol, fontSize = 28.sp)
                        if (counted) Text("✓", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = KidColors.Leaf)
                    }
                }
            }
        }
        Text("Tap each ${data.symbol} as you count it!", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun OrderTapBody(state: GameUiState, vm: GameViewModel) {
    val data = state.question?.interactive as? InteractiveData.OrderTap ?: return
    val pool = remember(data.numbers) { data.numbers.shuffled() }
    val remaining = pool.filter { it !in state.orderTapped }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.orderTapped.forEach { n ->
                Box(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(KidColors.Leaf).padding(horizontal = 14.dp, vertical = 10.dp)
                ) { Text("$n", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp) }
            }
            if (state.orderTapped.size < data.numbers.size) {
                Box(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF59D)).padding(horizontal = 14.dp, vertical = 10.dp)
                ) { Text("?", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp) }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            remaining.forEach { n ->
                Box(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White)
                        .border(3.dp, KidColors.SkyBlue, RoundedCornerShape(14.dp))
                        .clickable { vm.tapOrdered(n) }
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) { Text("$n", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp) }
            }
        }
        if (state.orderMistakes > 0) {
            Text("Oops — start from the smallest number!", color = KidColors.Coral, fontWeight = FontWeight.Bold)
        }
    }
}

/** Catch-the-answer game: answer chips fall; tap the right one before it lands. */
@Composable
private fun CatchBody(choices: List<String>, wrongPicks: Set<Int>, onChoose: (Int) -> Unit) {
    val areaHeight = 360f
    val offsets = remember(choices) { mutableStateListOf(0f, -140f, -280f, -200f) }
    val speeds = remember(choices) { listOf(1.5f, 1.1f, 1.8f, 1.3f) }
    LaunchedEffect(choices) {
        var last = withFrameMillisCompat()
        while (isActive) {
            val now = withFrameMillisCompat()
            val dt = (now - last).coerceAtMost(50)
            last = now
            for (i in offsets.indices) {
                var y = offsets[i] + speeds.getOrElse(i) { 1.2f } * dt * 0.16f
                if (y > areaHeight) y = -70f
                offsets[i] = y
            }
        }
    }
    val screenWidth = LocalConfiguration.current.screenWidthDp
    Box(Modifier.fillMaxWidth().height(areaHeight.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFFE3F2FD))) {
        choices.forEachIndexed { idx, choice ->
            if (idx in wrongPicks) return@forEachIndexed
            val x = (40 + idx * ((screenWidth - 140) / maxOf(1, choices.size - 1).coerceAtLeast(1))).coerceAtMost(screenWidth - 120)
            Box(
                Modifier.offset(x = x.dp, y = offsets.getOrElse(idx) { 0f }.dp)
                    .clip(CircleShape).background(KidColors.Sunshine)
                    .border(3.dp, KidColors.Coral, CircleShape)
                    .clickable { onChoose(idx) }
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) { Text(choice, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp) }
        }
        Text("🎯 Catch the right answer!", Modifier.align(Alignment.BottomCenter).padding(6.dp), fontWeight = FontWeight.Bold)
    }
}

private suspend fun withFrameMillisCompat(): Long {
    var result = 0L
    androidx.compose.runtime.withFrameMillis { result = it }
    return result
}
