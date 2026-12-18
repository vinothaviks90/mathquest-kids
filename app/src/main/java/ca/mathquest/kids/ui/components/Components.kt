package ca.mathquest.kids.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.mathquest.kids.domain.curriculum.AvatarDef
import ca.mathquest.kids.ui.theme.KidColors

/** Large, thumb-friendly primary button (min 60dp tall). */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(60.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}

@Composable
fun ChoiceButton(
    text: String,
    state: ChoiceState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, borderColor) = when (state) {
        ChoiceState.NORMAL -> Color.White to KidColors.SkyBlue
        ChoiceState.CORRECT -> Color(0xFFC8E6C9) to KidColors.Leaf
        ChoiceState.WRONG -> Color(0xFFFFCDD2) to KidColors.Coral
        ChoiceState.DIMMED -> Color(0xFFF5F5F5) to Color(0xFFBDBDBD)
    }
    val scale by animateFloatAsState(
        targetValue = if (state == ChoiceState.CORRECT) 1.06f else 1f,
        animationSpec = tween(200), label = "choice-scale"
    )
    Box(
        modifier = modifier
            .scale(scale)
            .height(72.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(3.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(enabled = state == ChoiceState.NORMAL || state == ChoiceState.DIMMED, onClick = onClick)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text, style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center, color = KidColors.DeepText
        )
    }
}

enum class ChoiceState { NORMAL, CORRECT, WRONG, DIMMED }

@Composable
fun StarRow(stars: Int, modifier: Modifier = Modifier, size: Int = 34) {
    Row(modifier, horizontalArrangement = Arrangement.Center) {
        for (i in 1..3) {
            Text(if (i <= stars) "⭐" else "☆", fontSize = size.sp)
        }
    }
}

@Composable
fun StatChip(symbol: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(symbol, fontSize = 20.sp)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun MasteryBar(label: String, level: Int, accuracyText: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(accuracyText, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF607D8B))
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { level / 5f },
            modifier = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)),
            color = KidColors.Leaf, trackColor = Color(0xFFE0E0E0)
        )
        Text("Mastery level $level of 5", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF607D8B))
    }
}

/** Friendly avatar face drawn with Canvas — original, asset-free artwork. */
@Composable
fun AvatarView(avatar: AvatarDef, modifier: Modifier = Modifier, hatSymbol: String? = null) {
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.size(96.dp)) {
            val skin = Color(avatar.skinHex)
            val hair = Color(avatar.hairHex)
            val cx = size.width / 2
            val cy = size.height / 2
            val r = size.minDimension / 2.4f
            if (avatar.kind == "robot") {
                drawRoundRect(
                    color = skin,
                    topLeft = Offset(cx - r, cy - r),
                    size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(18f, 18f)
                )
                drawLine(hair, Offset(cx, cy - r), Offset(cx, cy - r - 16f), strokeWidth = 6f)
                drawCircle(hair, 8f, Offset(cx, cy - r - 22f))
            } else {
                drawCircle(skin, r, Offset(cx, cy))
                // hair cap
                val hairPath = Path().apply {
                    moveTo(cx - r, cy - r * 0.15f)
                    arcTo(
                        androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r),
                        180f, 180f, false
                    )
                    close()
                }
                drawPath(hairPath, hair)
                if (avatar.kind == "cat") {
                    val earL = Path().apply { moveTo(cx - r * 0.8f, cy - r * 0.6f); lineTo(cx - r * 0.45f, cy - r * 1.15f); lineTo(cx - r * 0.15f, cy - r * 0.7f); close() }
                    val earR = Path().apply { moveTo(cx + r * 0.8f, cy - r * 0.6f); lineTo(cx + r * 0.45f, cy - r * 1.15f); lineTo(cx + r * 0.15f, cy - r * 0.7f); close() }
                    drawPath(earL, skin); drawPath(earR, skin)
                }
            }
            // eyes + smile
            drawCircle(Color(0xFF263238), r * 0.09f, Offset(cx - r * 0.35f, cy + r * 0.05f))
            drawCircle(Color(0xFF263238), r * 0.09f, Offset(cx + r * 0.35f, cy + r * 0.05f))
            val smile = Path().apply {
                moveTo(cx - r * 0.35f, cy + r * 0.35f)
                quadraticTo(cx, cy + r * 0.65f, cx + r * 0.35f, cy + r * 0.35f)
            }
            drawPath(smile, Color(0xFF263238), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f))
        }
        if (hatSymbol != null) {
            Text(hatSymbol, fontSize = 30.sp, modifier = Modifier.padding(top = 0.dp))
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = modifier.padding(vertical = 8.dp))
}

@Composable
fun EmptyState(symbol: String, message: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(symbol, fontSize = 52.sp)
        Spacer(Modifier.height(8.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}
