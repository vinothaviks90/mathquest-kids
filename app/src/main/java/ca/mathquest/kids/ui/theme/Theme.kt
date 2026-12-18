package ca.mathquest.kids.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Playful, high-contrast palette. Background colours double as the
 *  purchasable "background" cosmetics (id → colour). */
object KidColors {
    val Sunshine = Color(0xFFFFC93C)
    val Coral = Color(0xFFFF6B6B)
    val SkyBlue = Color(0xFF4ECDC4)
    val Grape = Color(0xFF7C4DFF)
    val Leaf = Color(0xFF66BB6A)
    val Berry = Color(0xFFEC407A)
    val DeepText = Color(0xFF263238)
    val CardWhite = Color(0xFFFFFFFF)

    val BACKGROUNDS: Map<String, Color> = mapOf(
        "bg-default" to Color(0xFFFFF8E1),
        "bg-beach" to Color(0xFFE0F7FA),
        "bg-space" to Color(0xFFE8EAF6),
        "bg-candy" to Color(0xFFFCE4EC),
        "bg-underwater" to Color(0xFFE0F2F1)
    )

    fun background(id: String?): Color = BACKGROUNDS[id] ?: BACKGROUNDS.getValue("bg-default")
}

private val KidScheme = lightColorScheme(
    primary = KidColors.Grape,
    onPrimary = Color.White,
    secondary = KidColors.Sunshine,
    onSecondary = KidColors.DeepText,
    tertiary = KidColors.SkyBlue,
    background = Color(0xFFFFF8E1),
    onBackground = KidColors.DeepText,
    surface = KidColors.CardWhite,
    onSurface = KidColors.DeepText,
    error = KidColors.Coral
)

private val KidTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, lineHeight = 42.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 23.sp, lineHeight = 29.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 22.sp)
)

private val KidShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun MathQuestTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = KidScheme, typography = KidTypography, shapes = KidShapes, content = content)
}
