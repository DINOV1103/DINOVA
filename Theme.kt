package uz.dinova.app.ui

import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import uz.dinova.app.R

/** DINOVA 3.0 — Signature Edition: yagona brend palitrasi. */
object Brand {
    val Background = Color(0xFF030B17)
    val Secondary = Color(0xFF061525)
    val Card = Color(0xFF081C30)
    val Elevated = Color(0xFF10283D)
    val Blue = Color(0xFF007BFF)
    val Cyan = Color(0xFF00C8FF)
    val BorderBlue = Color(0xFF168DCA)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94B0C8)
    val Success = Color(0xFF10B981)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFEF4444)
}

/**
 * Semantik ranglar. Ko'k (primary) va elektr havorang (accent) — yagona brend ranglari.
 * success / warning / error faqat holat ko'rsatkichlari uchun ishlatiladi.
 */
@Immutable
data class DinovaColors(
    val isDark: Boolean,
    val bg: Color,
    val bg2: Color,
    val card: Color,
    val elevated: Color,
    val border: Color,
    val borderBlue: Color,
    val text: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val primary: Color,
    val accent: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    /** Plitka/raqam yuzalari uchun metall to'q rang */
    val metalTop: Color,
    val metalBottom: Color,
) {
    /** Asosiy tugma: ko'k, yuqoridan biroz yorug'roq (yagona, ortiqcha bo'lmagan gradient). */
    val primaryBrush: Brush get() = Brush.verticalGradient(listOf(Color(0xFF1F8FFF), primary))
    /** Progress va grafik urg'usi: ko'kdan havorangga. */
    val gradient: Brush get() = Brush.linearGradient(listOf(primary, accent))
    /** Shisha karta chegarasi: yuqorida yorqinroq ko'k, pastda xira. */
    val glassBorder: Brush
        get() = if (isDark) Brush.verticalGradient(listOf(borderBlue.copy(alpha = 0.55f), borderBlue.copy(alpha = 0.18f)))
        else Brush.verticalGradient(listOf(borderBlue.copy(alpha = 0.40f), borderBlue.copy(alpha = 0.18f)))
    /** Ajratilgan (asosiy) karta chegarasi. */
    val glowBorder: Brush
        get() = Brush.verticalGradient(listOf(accent.copy(alpha = if (isDark) 0.85f else 0.7f), borderBlue.copy(alpha = 0.45f)))
}

val DarkColors = DinovaColors(
    isDark = true,
    bg = Brand.Background,
    bg2 = Brand.Secondary,
    card = Brand.Card,
    elevated = Brand.Elevated,
    border = Color(0x33168DCA),
    borderBlue = Brand.BorderBlue,
    text = Brand.TextPrimary,
    textSecondary = Brand.TextSecondary,
    textMuted = Color(0xFF5F7A93),
    primary = Brand.Blue,
    accent = Brand.Cyan,
    success = Brand.Success,
    warning = Brand.Warning,
    error = Brand.Error,
    metalTop = Color(0xFF1A2C42),
    metalBottom = Color(0xFF0A1727),
)

/** Kunduzgi mavzu: o'sha ko'k brend, yorug' "muz" sirtlar. */
val LightColors = DinovaColors(
    isDark = false,
    bg = Color(0xFFEEF4FA),
    bg2 = Color(0xFFF7FAFD),
    card = Color(0xFFFFFFFF),
    elevated = Color(0xFFE6EEF7),
    border = Color(0xFFD3E1EE),
    borderBlue = Color(0xFF168DCA),
    text = Color(0xFF0A1A2F),
    textSecondary = Color(0xFF46617C),
    textMuted = Color(0xFF8399AF),
    primary = Brand.Blue,
    accent = Color(0xFF0087C2),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    error = Color(0xFFDC2626),
    metalTop = Color(0xFF1A2C42),
    metalBottom = Color(0xFF0A1727),
)

val LocalDinovaColors = staticCompositionLocalOf { DarkColors }

/** Tizimda animatsiyalar o'chirilgan bo'lsa (Accessibility → Remove animations) true. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** Qisqa murojaat: Dn.c.primary */
object Dn {
    val c: DinovaColors
        @Composable @ReadOnlyComposable get() = LocalDinovaColors.current
    val reducedMotion: Boolean
        @Composable @ReadOnlyComposable get() = LocalReducedMotion.current
}

/**
 * Brend shrifti: Montserrat (SIL OFL 1.1), lotin + kirill to'plami. Har bir vazn alohida statik fayl —
 * variable shrift o'qi barcha qurilmalarda ham qo'llanmagani uchun (standart nusxasi Thin 100).
 */
val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
)

/** Raqamlar bir xil kenglikda (soat va hisoblagichlar sakramasligi uchun). */
const val TABULAR = "tnum"

private val F = Montserrat

val DinovaTypography = Typography(
    displayLarge = TextStyle(fontFamily = F, fontWeight = FontWeight.Bold, fontSize = 56.sp, lineHeight = 60.sp, letterSpacing = (-1.5).sp, fontFeatureSettings = TABULAR),
    displayMedium = TextStyle(fontFamily = F, fontWeight = FontWeight.SemiBold, fontSize = 42.sp, lineHeight = 48.sp, letterSpacing = (-1).sp, fontFeatureSettings = TABULAR),
    displaySmall = TextStyle(fontFamily = F, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.5).sp, fontFeatureSettings = TABULAR),
    headlineLarge = TextStyle(fontFamily = F, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.3).sp),
    headlineMedium = TextStyle(fontFamily = F, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.2).sp),
    headlineSmall = TextStyle(fontFamily = F, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp, letterSpacing = (-0.1).sp),
    titleLarge = TextStyle(fontFamily = F, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontFamily = F, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontFamily = F, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = F, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = F, fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = F, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = F, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, lineHeight = 19.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = F, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontFamily = F, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.3.sp),
)

/** Bo'lim yorlig'i: kichik, katta harfli, keng oraliqli (masalan "UNUMDORLIK"). */
val HudLabel = TextStyle(fontFamily = F, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, lineHeight = 15.sp, letterSpacing = 1.4.sp)

/** Katta raqamli qiymatlar (harorat, kurs, foiz). */
val NumberStyle = TextStyle(fontFamily = F, fontWeight = FontWeight.Bold, fontFeatureSettings = TABULAR, letterSpacing = (-0.5).sp)

@Composable
fun DinovaTheme(dark: Boolean, content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val context = LocalContext.current
    val reduced = remember(context) {
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.primary, onPrimary = Color.White,
            primaryContainer = c.primary.copy(alpha = 0.22f), onPrimaryContainer = c.text,
            secondary = c.accent, onSecondary = Color(0xFF001826),
            secondaryContainer = c.accent.copy(alpha = 0.16f), onSecondaryContainer = c.text,
            tertiary = c.accent, onTertiary = Color(0xFF001826),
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
            tertiary = c.accent, onTertiary = Color.White,
            background = c.bg, onBackground = c.text,
            surface = c.bg2, onSurface = c.text,
            surfaceVariant = c.elevated, onSurfaceVariant = c.textSecondary,
            surfaceContainerLowest = c.bg2, surfaceContainerLow = c.bg2,
            surfaceContainer = c.card, surfaceContainerHigh = c.card, surfaceContainerHighest = c.elevated,
            outline = c.textMuted, outlineVariant = c.border,
            error = c.error, onError = Color.White,
        )
    }
    CompositionLocalProvider(LocalDinovaColors provides c, LocalReducedMotion provides reduced) {
        MaterialTheme(colorScheme = scheme, typography = DinovaTypography, content = content)
    }
}
