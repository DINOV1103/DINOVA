package uz.dinova.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** DINOVA brend ranglari (Dark Neon + Glassmorphism). */
object Brand {
    val Background = Color(0xFF080713)
    val Secondary = Color(0xFF100D20)
    val Card = Color(0xFF171329)
    val NeonPurple = Color(0xFF8B35FF)
    val ElectricBlue = Color(0xFF387BFF)
    val NeonGreen = Color(0xFF00E5A0)
    val White = Color(0xFFFFFFFF)
    val SecondaryText = Color(0xFFA8A2BB)
}

@Immutable
data class DinovaColors(
    val isDark: Boolean,
    val bg: Color,
    val bg2: Color,
    val card: Color,
    val cardHigh: Color,
    val border: Color,
    val text: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val purple: Color,
    val blue: Color,
    val green: Color,
    val red: Color,
    val amber: Color,
) {
    val gradient: Brush get() = Brush.linearGradient(listOf(purple, blue))
    val gradientGreen: Brush get() = Brush.linearGradient(listOf(blue, green))
}

val DarkColors = DinovaColors(
    isDark = true,
    bg = Brand.Background,
    bg2 = Brand.Secondary,
    card = Brand.Card,
    cardHigh = Color(0xFF211B3A),
    border = Color(0x24FFFFFF),
    text = Brand.White,
    textSecondary = Brand.SecondaryText,
    textMuted = Color(0xFF6F6889),
    purple = Brand.NeonPurple,
    blue = Brand.ElectricBlue,
    green = Brand.NeonGreen,
    red = Color(0xFFFF4D6D),
    amber = Color(0xFFFFB547),
)

val LightColors = DinovaColors(
    isDark = false,
    bg = Color(0xFFF4F2FB),
    bg2 = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    cardHigh = Color(0xFFF0ECFB),
    border = Color(0x1F2A1F5C),
    text = Color(0xFF14112A),
    textSecondary = Color(0xFF5F5978),
    textMuted = Color(0xFF9A94B0),
    purple = Color(0xFF7A2BF0),
    blue = Color(0xFF2F6BEF),
    green = Color(0xFF00A877),
    red = Color(0xFFE5364F),
    amber = Color(0xFFE09400),
)

val LocalDinovaColors = staticCompositionLocalOf { DarkColors }

/** Qisqa murojaat: Dn.c.purple */
object Dn {
    val c: DinovaColors
        @Composable @ReadOnlyComposable get() = LocalDinovaColors.current
}

private val Base = FontFamily.Default

val DinovaTypography = Typography(
    displayLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Bold, fontSize = 56.sp, lineHeight = 60.sp, letterSpacing = (-1.5).sp),
    displayMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-1).sp),
    displaySmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp),
    titleSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.4.sp),
)

@Composable
fun DinovaTheme(dark: Boolean, content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.purple, onPrimary = Color.White,
            primaryContainer = c.purple.copy(alpha = 0.25f), onPrimaryContainer = c.text,
            secondary = c.blue, onSecondary = Color.White,
            secondaryContainer = c.blue.copy(alpha = 0.22f), onSecondaryContainer = c.text,
            tertiary = c.green, onTertiary = Color.Black,
            background = c.bg, onBackground = c.text,
            surface = c.bg2, onSurface = c.text,
            surfaceVariant = c.card, onSurfaceVariant = c.textSecondary,
            surfaceContainerLowest = c.bg, surfaceContainerLow = c.bg2,
            surfaceContainer = c.card, surfaceContainerHigh = c.card, surfaceContainerHighest = c.cardHigh,
            outline = c.textMuted, outlineVariant = c.border,
            error = c.red, onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = c.purple, onPrimary = Color.White,
            primaryContainer = c.purple.copy(alpha = 0.14f), onPrimaryContainer = c.text,
            secondary = c.blue, onSecondary = Color.White,
            secondaryContainer = c.blue.copy(alpha = 0.14f), onSecondaryContainer = c.text,
            tertiary = c.green, onTertiary = Color.White,
            background = c.bg, onBackground = c.text,
            surface = c.bg2, onSurface = c.text,
            surfaceVariant = c.cardHigh, onSurfaceVariant = c.textSecondary,
            surfaceContainerLowest = c.bg2, surfaceContainerLow = c.bg2,
            surfaceContainer = c.card, surfaceContainerHigh = c.card, surfaceContainerHighest = c.cardHigh,
            outline = c.textMuted, outlineVariant = c.border,
            error = c.red, onError = Color.White,
        )
    }
    CompositionLocalProvider(LocalDinovaColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = DinovaTypography, content = content)
    }
}
