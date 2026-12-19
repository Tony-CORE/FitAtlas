package com.fitatlas.app.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Brand
private val Lime = Color(0xFFC6F432)
private val LimeDeep = Color(0xFF4A7300)

// Category accents — each training type gets its own colour across the whole app.
object Accents {
    val Strength = Color(0xFFFF7A45)
    val Cardio = Color(0xFFFF4D6D)
    val Mobility = Color(0xFF2EC4B6)
    val Warmup = Color(0xFFFFB627)
    val Cooldown = Color(0xFF5B8CFF)
    val Race = Color(0xFFA78BFA)
    val Nutrition = Color(0xFF3DDC84)
}

fun accentFor(categoryId: String): Color = when (categoryId) {
    "strength" -> Accents.Strength
    "cardio" -> Accents.Cardio
    "mobility" -> Accents.Mobility
    "warmup" -> Accents.Warmup
    "cooldown" -> Accents.Cooldown
    "race" -> Accents.Race
    else -> Lime
}

fun iconFor(categoryId: String): ImageVector = when (categoryId) {
    "strength" -> Icons.Rounded.FitnessCenter
    "cardio" -> Icons.Rounded.MonitorHeart
    "mobility" -> Icons.Rounded.SelfImprovement
    "warmup" -> Icons.Rounded.LocalFireDepartment
    "cooldown" -> Icons.Rounded.AcUnit
    "race" -> Icons.Rounded.EmojiEvents
    else -> Icons.Rounded.FitnessCenter
}

@Immutable
data class ExtraColors(val muted: Color, val card: Color, val cardBorder: Color, val brand: Color)

val LocalExtraColors = staticCompositionLocalOf {
    ExtraColors(Color.Gray, Color.DarkGray, Color.DarkGray, Lime)
}

private val DarkScheme = darkColorScheme(
    primary = Lime,
    onPrimary = Color(0xFF0B0E13),
    primaryContainer = Color(0xFF2A3A06),
    onPrimaryContainer = Lime,
    secondary = Color(0xFF9DB0C8),
    background = Color(0xFF0B0E13),
    onBackground = Color(0xFFE9EDF2),
    surface = Color(0xFF0B0E13),
    onSurface = Color(0xFFE9EDF2),
    surfaceVariant = Color(0xFF1A2029),
    onSurfaceVariant = Color(0xFF9AA4B2),
    surfaceContainer = Color(0xFF12161D),
    surfaceContainerHigh = Color(0xFF1A2029),
    surfaceContainerHighest = Color(0xFF222A35),
    outline = Color(0xFF2B3440),
    outlineVariant = Color(0xFF222A35),
    error = Color(0xFFFF6B6B),
)

private val LightScheme = lightColorScheme(
    primary = LimeDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3F7A8),
    onPrimaryContainer = Color(0xFF1F3000),
    secondary = Color(0xFF4F5D70),
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF12161D),
    surface = Color(0xFFF5F6F8),
    onSurface = Color(0xFF12161D),
    surfaceVariant = Color(0xFFE9ECF1),
    onSurfaceVariant = Color(0xFF5A6474),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF0F2F5),
    surfaceContainerHighest = Color(0xFFE6E9EE),
    outline = Color(0xFFD5DAE1),
    outlineVariant = Color(0xFFE3E7EC),
    error = Color(0xFFD32F2F),
)

private val AppTypography = Typography().let { t ->
    t.copy(
        displaySmall = t.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineLarge = t.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = t.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = t.labelMedium.copy(fontWeight = FontWeight.Medium),
    )
}

val EyebrowStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun FitAtlasTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val scheme = if (darkTheme) DarkScheme else LightScheme
    val extra = if (darkTheme) {
        ExtraColors(muted = Color(0xFF8A94A3), card = Color(0xFF141922), cardBorder = Color(0xFF1F2630), brand = Lime)
    } else {
        ExtraColors(muted = Color(0xFF6B7585), card = Color.White, cardBorder = Color(0xFFE3E7EC), brand = LimeDeep)
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalExtraColors provides extra) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}

object FitTheme {
    val extra: ExtraColors
        @Composable get() = LocalExtraColors.current
}
