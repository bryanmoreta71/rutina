package app.rutina.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.rutina.engine.Kind

object C {
    val Bg = Color(0xFF0B0D12)
    val Surface = Color(0xFF141821)
    val Surface2 = Color(0xFF1C212C)
    val Outline = Color(0xFF2A3140)
    val Text = Color(0xFFF1F3F7)
    val Dim = Color(0xFF8A93A6)
    val Lime = Color(0xFFC6F432)
    val Blue = Color(0xFF7C9CFF)
    val Amber = Color(0xFFFFC24B)
    val Orange = Color(0xFFFF8A5B)
    val Purple = Color(0xFFB68CFF)
    val Pink = Color(0xFFFF6FAE)
    val Indigo = Color(0xFF6C7BFF)
    val Teal = Color(0xFF4FD1C5)
    val Warn = Color(0xFFFFB547)
}

fun Kind.color(): Color = when (this) {
    Kind.WAKE -> C.Amber
    Kind.MEAL, Kind.MEALPREP -> C.Orange
    Kind.WORK -> C.Blue
    Kind.GYM -> C.Lime
    Kind.UBER -> C.Amber
    Kind.READING -> C.Purple
    Kind.CALL -> C.Pink
    Kind.CUSTOM -> C.Teal
    Kind.WINDDOWN, Kind.SLEEP -> C.Indigo
    Kind.FREE, Kind.NOTE -> C.Dim
}

fun Kind.icon(): ImageVector = when (this) {
    Kind.WAKE -> Icons.Rounded.WbSunny
    Kind.MEAL -> Icons.Rounded.Restaurant
    Kind.MEALPREP -> Icons.Rounded.Kitchen
    Kind.WORK -> Icons.Rounded.Work
    Kind.GYM -> Icons.Rounded.FitnessCenter
    Kind.UBER -> Icons.Rounded.DirectionsCar
    Kind.READING -> Icons.Rounded.MenuBook
    Kind.CALL -> Icons.Rounded.Call
    Kind.CUSTOM -> Icons.Rounded.Star
    Kind.WINDDOWN -> Icons.Rounded.NightsStay
    Kind.SLEEP -> Icons.Rounded.Bedtime
    Kind.FREE -> Icons.Rounded.Weekend
    Kind.NOTE -> Icons.Rounded.LunchDining
}

private val scheme = darkColorScheme(
    primary = C.Lime,
    onPrimary = C.Bg,
    primaryContainer = Color(0xFF2B3510),
    onPrimaryContainer = C.Lime,
    secondary = C.Blue,
    onSecondary = C.Bg,
    secondaryContainer = C.Surface2,
    onSecondaryContainer = C.Text,
    tertiary = C.Orange,
    background = C.Bg,
    onBackground = C.Text,
    surface = C.Bg,
    onSurface = C.Text,
    surfaceVariant = C.Surface2,
    onSurfaceVariant = C.Dim,
    surfaceContainer = C.Surface,
    surfaceContainerLow = C.Surface,
    surfaceContainerHigh = C.Surface2,
    surfaceContainerHighest = C.Surface2,
    outline = C.Outline,
    outlineVariant = C.Outline,
)

private val type = Typography(
    headlineLarge = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
)

@Composable
fun RutinaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
}
