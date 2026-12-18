package ca.mathquest.kids.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.mathquest.kids.domain.model.Visual
import ca.mathquest.kids.ui.theme.KidColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Renders every question visual. All artwork is drawn at runtime — the app
 *  ships no image assets. */
@Composable
fun VisualRenderer(visual: Visual, modifier: Modifier = Modifier) {
    when (visual) {
        Visual.None -> Unit
        is Visual.Objects -> ObjectsGrid(visual.symbol, visual.count, visual.perRow, modifier)
        is Visual.TwoGroups -> Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ObjectsGrid(visual.symbolA, visual.countA, 4, Modifier)
                Text("Group 1", fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ObjectsGrid(visual.symbolB, visual.countB, 4, Modifier)
                Text("Group 2", fontWeight = FontWeight.Bold)
            }
        }
        is Visual.NumberLine -> NumberLineView(visual, modifier)
        is Visual.FractionPie -> FractionPieView(visual.numerator, visual.denominator, modifier)
        is Visual.ClockFace -> ClockView(visual.hour, visual.minute, modifier)
        is Visual.CoinSet -> CoinSetView(visual.coinsCents, modifier)
        is Visual.ArrayGrid -> ArrayGridView(visual.rows, visual.cols, modifier)
        is Visual.ShapeShow -> ShapeView(visual.shape, modifier)
        is Visual.Sharing -> SharingView(visual, modifier)
        is Visual.PatternRow -> Row(
            modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center
        ) {
            visual.items.forEach { item ->
                Box(
                    Modifier.size(52.dp).padding(3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (item == "?") Color(0xFFFFF59D) else Color.White)
                        .border(2.dp, KidColors.SkyBlue, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) { Text(item, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
            }
        }
        is Visual.GridRect -> GridRectView(visual.width, visual.height, modifier)
    }
}

@Composable
fun ObjectsGrid(symbol: String, count: Int, perRow: Int, modifier: Modifier = Modifier) {
    val rows = (count + perRow - 1) / perRow
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        for (r in 0 until rows) {
            Row(horizontalArrangement = Arrangement.Center) {
                val inRow = minOf(perRow, count - r * perRow)
                for (i in 0 until inRow) {
                    Text(symbol, fontSize = 34.sp, modifier = Modifier.padding(2.dp))
                }
            }
        }
    }
}

@Composable
private fun NumberLineView(visual: Visual.NumberLine, modifier: Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("${visual.min}", fontWeight = FontWeight.Bold)
            Box(
                Modifier.clip(CircleShape).background(KidColors.Sunshine).padding(horizontal = 14.dp, vertical = 6.dp)
            ) { Text("${visual.marker}", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp) }
            Text("${visual.max}", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
            drawLine(KidColors.Grape, Offset(8f, size.height / 2), Offset(size.width - 8f, size.height / 2), strokeWidth = 5f)
        }
        Text("The glowing number is ${visual.marker}. What comes next?", fontSize = 15.sp, color = Color(0xFF607D8B))
    }
}

@Composable
private fun FractionPieView(numerator: Int, denominator: Int, modifier: Modifier) {
    Canvas(modifier.size(190.dp)) {
        val rect = androidx.compose.ui.geometry.Rect(Offset(6f, 6f), Size(size.width - 12f, size.height - 12f))
        val sweep = 360f / denominator
        for (i in 0 until denominator) {
            if (i < numerator) {
                drawArc(KidColors.Coral, startAngle = -90f + i * sweep, sweepAngle = sweep, useCenter = true, topLeft = rect.topLeft, size = rect.size)
            } else {
                drawArc(Color(0xFFFFECB3), startAngle = -90f + i * sweep, sweepAngle = sweep, useCenter = true, topLeft = rect.topLeft, size = rect.size)
            }
            drawArc(Color.White, startAngle = -90f + i * sweep, sweepAngle = sweep, useCenter = true, topLeft = rect.topLeft, size = rect.size, style = Stroke(width = 4f))
        }
    }
}

@Composable
private fun ClockView(hour: Int, minute: Int, modifier: Modifier) {
    Canvas(modifier.size(200.dp)) {
        val cx = size.width / 2; val cy = size.height / 2
        val r = size.minDimension / 2 - 8f
        drawCircle(Color.White, r, Offset(cx, cy))
        drawCircle(KidColors.DeepText, r, Offset(cx, cy), style = Stroke(width = 6f))
        for (h in 0 until 12) {
            val a = h * 30.0 * PI / 180.0
            val inner = r * 0.82f
            drawLine(
                KidColors.DeepText,
                Offset(cx + (inner * sin(a)).toFloat(), cy - (inner * cos(a)).toFloat()),
                Offset(cx + (r * 0.95f * sin(a)).toFloat(), cy - (r * 0.95f * cos(a)).toFloat()),
                strokeWidth = 4f
            )
        }
        val hourAngle = ((hour % 12) + minute / 60.0) * 30.0 * PI / 180.0
        val minAngle = minute * 6.0 * PI / 180.0
        drawLine(KidColors.DeepText, Offset(cx, cy), Offset(cx + (r * 0.5f * sin(hourAngle)).toFloat(), cy - (r * 0.5f * cos(hourAngle)).toFloat()), strokeWidth = 10f)
        drawLine(KidColors.Coral, Offset(cx, cy), Offset(cx + (r * 0.78f * sin(minAngle)).toFloat(), cy - (r * 0.78f * cos(minAngle)).toFloat()), strokeWidth = 6f)
        drawCircle(KidColors.DeepText, 9f, Offset(cx, cy))
    }
}

@Composable
private fun CoinSetView(coinsCents: List<Int>, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        coinsCents.forEach { cents ->
            val (label, d) = when (cents) {
                5 -> "5¢" to 52.dp
                10 -> "10¢" to 46.dp
                25 -> "25¢" to 58.dp
                100 -> "$1" to 56.dp
                else -> "$2" to 56.dp
            }
            Box(
                Modifier.padding(4.dp).size(d).clip(CircleShape)
                    .background(if (cents >= 100) Color(0xFFFFD54F) else Color(0xFFCFD8DC))
                    .border(3.dp, Color(0xFF90A4AE), CircleShape),
                contentAlignment = Alignment.Center
            ) { Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) }
        }
    }
}

@Composable
private fun ArrayGridView(rows: Int, cols: Int, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        for (r in 0 until rows) {
            Row {
                for (c in 0 until cols) {
                    Box(
                        Modifier.padding(3.dp).size(26.dp).clip(CircleShape).background(KidColors.SkyBlue)
                    ) {}
                }
            }
        }
        Text("$rows rows of $cols", fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ShapeView(shape: String, modifier: Modifier = Modifier, color: Color = KidColors.Grape) {
    Canvas(modifier.size(170.dp)) {
        val cx = size.width / 2; val cy = size.height / 2
        val r = size.minDimension / 2.3f
        fun polygon(sides: Int, rotationDeg: Double = -90.0): Path {
            val path = Path()
            for (i in 0 until sides) {
                val a = (rotationDeg + i * 360.0 / sides) * PI / 180.0
                val x = cx + (r * cos(a)).toFloat()
                val y = cy + (r * sin(a)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            return path
        }
        when (shape) {
            "CIRCLE" -> drawCircle(color, r, Offset(cx, cy))
            "OVAL" -> drawOval(color, topLeft = Offset(cx - r, cy - r * 0.68f), size = Size(r * 2, r * 1.36f))
            "SQUARE" -> drawRect(color, Offset(cx - r * 0.85f, cy - r * 0.85f), Size(r * 1.7f, r * 1.7f))
            "RECTANGLE" -> drawRect(color, Offset(cx - r, cy - r * 0.6f), Size(r * 2f, r * 1.2f))
            "TRIANGLE" -> drawPath(polygon(3), color)
            "PENTAGON" -> drawPath(polygon(5), color)
            "HEXAGON" -> drawPath(polygon(6, 0.0), color)
            "DIAMOND" -> drawPath(polygon(4), color)
            "STAR" -> {
                val path = Path()
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) r else r * 0.45f
                    val a = (-90.0 + i * 36.0) * PI / 180.0
                    val x = cx + (rad * cos(a)).toFloat()
                    val y = cy + (rad * sin(a)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close(); drawPath(path, color)
            }
            "HEART" -> {
                val path = Path().apply {
                    moveTo(cx, cy + r * 0.85f)
                    cubicTo(cx - r * 1.5f, cy, cx - r * 0.7f, cy - r * 1.1f, cx, cy - r * 0.35f)
                    cubicTo(cx + r * 0.7f, cy - r * 1.1f, cx + r * 1.5f, cy, cx, cy + r * 0.85f)
                    close()
                }
                drawPath(path, KidColors.Berry)
            }
            else -> drawCircle(color, r, Offset(cx, cy))
        }
    }
}

@Composable
private fun SharingView(visual: Visual.Sharing, modifier: Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ObjectsGrid(visual.symbol, visual.totalItems, 6, Modifier)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.Center) {
            repeat(visual.groups) {
                Text("🧺", fontSize = 40.sp, modifier = Modifier.padding(horizontal = 6.dp))
            }
        }
        Text("Share them into ${visual.groups} baskets", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GridRectView(width: Int, height: Int, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("⬆ $height", fontWeight = FontWeight.Bold)
        LazyVerticalGrid(
            columns = GridCells.Fixed(width),
            modifier = Modifier.fillMaxWidth().height((height * 30).dp).padding(horizontal = 24.dp),
            userScrollEnabled = false
        ) {
            items(width * height) {
                Box(
                    Modifier.padding(1.dp).size(28.dp)
                        .background(Color(0xFFB3E5FC))
                        .border(1.dp, KidColors.SkyBlue)
                ) {}
            }
        }
        Text("⬌ $width", fontWeight = FontWeight.Bold)
    }
}
