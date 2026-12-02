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

/** DINOVA 2.0 — Obsidian palitrasi. */
object Brand {
    val Background = Color(0xFF080B10)
    val Secondary = Color(0xFF0D131C)
    val Card = Color(0xFF121923)
    val Elevated = Color(0xFF1B2533)
    val Cobalt = Color(0xFF2563EB)
    val Cyan = Color(0xFF00C8FF)
    val TextPrimary = Color(0xFFE8EDF5)
    val TextSecondary = Color(0xFF94A3B8)
    val Success = Color(0xFF10B981)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFEF4444)
}

/**
 * Semantik ranglar. primary — kobalt (asosiy amal), accent — elektr ko'k-havorang (HUD yorug'ligi),
 * elevated — ko'tarilgan "titan" sirt.
 */
@Immutable
data class DinovaColors(
    val isDark: Boolean,
    val bg: Color,
    val bg2: Color,
    val card: Color,
    val elevated: Color,
    val border: Color,
    val borderStrong: Color,
    val text: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val primary: Color,
    val accent: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
) {
    /** Yagona brend gradienti (faqat kichik urg'ular uchun). */
    val gradient: Brush get() = Brush.linearGradient(listOf(primary, accent))
    val successBrush: Brush get() = Brush.linearGradient(listOf(accent, success))
    /** Titan sirt: yuqoridan tushuvchi yorug'lik chizig'i. */
    val sheen: Brush
        get() = if (isDark) Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.02f)))
        else Brush.verticalGradient(listOf(Color(0xFFDDE4EE), Color(0xFFE8EDF4)))
}

val DarkColors = DinovaColors(
    isDark = true,
    bg = Brand.Background,
    bg2 = Brand.Secondary,
    card = Brand.Card,
    elevated = Brand.Elevated,
    border = Color(0x1AFFFFFF),
    borderStrong = Color(0x33FFFFFF),
    text = Brand.TextPrimary,
    textSecondary = Brand.TextSecondary,
    textMuted = Color(0xFF64748B),
    primary = Brand.Cobalt,
    accent = Brand.Cyan,
    success = Brand.Success,
    warning = Brand.Warning,
    error = Brand.Error,
)

val LightColors = DinovaColors(
    isDark = false,
    bg = Color(0xFFF3F6FA),
    bg2 = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    elevated = Color(0xFFEEF2F7),
    border = Color(0xFFE2E8F0),
    borderStrong = Color(0xFFCBD5E1),
    text = Color(0xFF0B1220),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF94A3B8),
    primary = Color(0xFF2563EB),
    accent = Color(0xFF0891B2),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    error = Color(0xFFDC2626),
)

val LocalDinovaColors = staticCompositionLocalOf { DarkColors }

/** Qisqa murojaat: Dn.c.primary */
object Dn {
    val c: DinovaColors
        @Composable @ReadOnlyComposable get() = LocalDinovaColors.current
}

private val Base = FontFamily.Default

/** Raqamlar bir xil kenglikda (soat va hisoblagichlar sakramasligi uchun). */
const val TABULAR = "tnum"

val DinovaTypography = Typography(
    displayLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Light, fontSize = 60.sp, lineHeight = 64.sp, letterSpacing = (-2).sp, fontFeatureSettings = TABULAR),
    displayMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Light, fontSize = 46.sp, lineHeight = 50.sp, letterSpacing = (-1.2).sp, fontFeatureSettings = TABULAR),
    displaySmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.6).sp, fontFeatureSettings = TABULAR),
    headlineLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.1).sp),
    titleMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.6.sp),
)

/** HUD yorlig'i: kichik, katta harfli, keng oraliqli. */
val HudLabel = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 1.6.sp)

@Composable
fun DinovaTheme(dark: Boolean, content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.primary, onPrimary = Color.White,
            primaryContainer = c.primary.copy(alpha = 0.22f), onPrimaryContainer = c.text,
            secondary = c.accent, onSecondary = Color(0xFF00131A),
            secondaryContainer = c.accent.copy(alpha = 0.16f), onSecondaryContainer = c.text,
            tertiary = c.success, onTertiary = Color.Black,
            background = c.bg, onBackground = c.text,
            surface = c.bg2, onSurface = c.text,
            surfaceVariant = c.card, onSurfaceVariant = c.textSecondary,
            surfaceContainerLowest = c.bg, surfaceContainerLow = c.bg2,
            surfaceContainer = c.card, surfaceContainerHigh = c.card, surfaceContainerHighest = c.elevated,
            outline = c.textMuted, outlineVariant = c.border,
            error = c.error, onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = c.primary, onPrimary = Color.White,
            primaryContainer = c.primary.copy(alpha = 0.12f), onPrimaryContainer = c.text,
            secondary = c.accent, onSecondary = Color.White,
            secondaryContainer = c.accent.copy(alpha = 0.12f), onSecondaryContainer = c.text,
            tertiary = c.success, onTertiary = Color.White,
            background = c.bg, onBackground = c.text,
            surface = c.bg2, onSurface = c.text,
            surfaceVariant = c.elevated, onSurfaceVariant = c.textSecondary,
            surfaceContainerLowest = c.bg2, surfaceContainerLow = c.bg2,
            surfaceContainer = c.card, surfaceContainerHigh = c.card, surfaceContainerHighest = c.elevated,
            outline = c.textMuted, outlineVariant = c.border,
            error = c.error, onError = Color.White,
        )
    }
    CompositionLocalProvider(LocalDinovaColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = DinovaTypography, content = content)
    }
}
