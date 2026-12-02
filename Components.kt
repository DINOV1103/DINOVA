package uz.dinova.app.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.dinova.app.AppContainer
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.data.AppSettings
import uz.dinova.app.data.Priority
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer yo'q") }
val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

// ---------------------------------------------------------------------
//  Teginish: bosilganda kichrayish va yengil tebranish
// ---------------------------------------------------------------------

/** Tizim sozlamalariga bo'ysunadigan yengil haptik javob. */
class Haptics(private val view: View) {
    fun tick() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun confirm() {
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
        )
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}

/** Bosilganda 3% kichrayish (animatsiyalar o'chirilgan bo'lsa — yo'q). */
fun Modifier.pressScale(source: InteractionSource, enabled: Boolean = true, scale: Float = 0.97f): Modifier =
    if (!enabled) this else composed {
        val pressed by source.collectIsPressedAsState()
        val reduced = LocalReducedMotion.current
        val s by animateFloatAsState(
            if (pressed && !reduced) scale else 1f,
            spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
            label = "press"
        )
        graphicsLayer { scaleX = s; scaleY = s }
    }

/** Bosish effekti + ripple + ixtiyoriy haptik bilan bosiladigan element. */
fun Modifier.dnClickable(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    label: String? = null,
    haptic: Boolean = false,
    shape: Shape? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val haptics = rememberHaptics()
    this
        .pressScale(source, enabled)
        .then(if (shape != null) Modifier.clip(shape) else Modifier)
        .clickable(
            interactionSource = source,
            indication = LocalIndication.current,
            enabled = enabled,
            role = role,
            onClickLabel = label,
        ) {
            if (haptic) haptics.tick()
            onClick()
        }
}

// ---------------------------------------------------------------------
//  Atmosfera foni: chuqur ko'k gradient, yorug'lik to'lqini, ufq va tog'lar
// ---------------------------------------------------------------------

@Composable
fun DinovaBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = Dn.c
    Box(modifier.fillMaxSize().background(c.bg)) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val base = Brush.verticalGradient(
                        0f to c.bg, 0.45f to c.bg2, 1f to c.bg
                    )
                    // Yuqori o'ng burchakdagi yorug'lik yoyi: ekran tashqarisidagi katta aylananing bir qismi
                    val arcCenter = Offset(w * 1.42f, h * 0.60f)
                    val arcStart = Offset(w * 0.58f, h * 0.235f)
                    val arcR = hypot(arcStart.x - arcCenter.x, arcStart.y - arcCenter.y)
                    val arcPath = Path().apply {
                        val steps = 48
                        val a0 = kotlin.math.atan2(arcStart.y - arcCenter.y, arcStart.x - arcCenter.x)
                        val a1 = kotlin.math.atan2(h * 0.0f - arcCenter.y, w * 1.0f - arcCenter.x) + 0.05f
                        for (i in 0..steps) {
                            val a = a0 + (a1 - a0) * i / steps
                            val p = Offset(arcCenter.x + arcR * kotlin.math.cos(a), arcCenter.y + arcR * kotlin.math.sin(a))
                            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                        }
                    }
                    val arcBrush = Brush.linearGradient(
                        listOf(Color.Transparent, c.accent.copy(alpha = if (c.isDark) 0.55f else 0.35f), c.accent.copy(alpha = if (c.isDark) 0.95f else 0.5f)),
                        start = arcStart, end = Offset(w, h * 0.04f)
                    )
                    // Pastki ufq: tepaliklar va nuqtali to'lqin
                    val hillTop = h * 0.865f
                    val hills = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, hillTop + h * 0.025f)
                        cubicTo(w * 0.18f, hillTop - h * 0.012f, w * 0.34f, hillTop + h * 0.02f, w * 0.52f, hillTop + h * 0.004f)
                        cubicTo(w * 0.70f, hillTop - h * 0.012f, w * 0.86f, hillTop + h * 0.01f, w, hillTop - h * 0.006f)
                        lineTo(w, h); close()
                    }
                    val dotStep = 7.dp.toPx()
                    val dotR = 0.9.dp.toPx()
                    val dots = ArrayList<Pair<Offset, Float>>()
                    var x = w * 0.35f
                    while (x <= w) {
                        val t = (x - w * 0.35f) / (w * 0.65f)
                        for (row in 0 until 6) {
                            val y = hillTop + row * dotStep * 0.8f - sin((t * PI * 1.2).toFloat()) * h * 0.018f + h * 0.004f
                            dots += Offset(x, y) to (t * (1f - row / 6f))
                        }
                        x += dotStep
                    }
                    onDrawBehind {
                        drawRect(base)
                        // Yorug'lik yoyi ortidagi yumshoq nur
                        drawCircle(
                            Brush.radialGradient(
                                listOf(c.primary.copy(alpha = if (c.isDark) 0.16f else 0.08f), Color.Transparent),
                                center = Offset(w * 0.95f, h * 0.10f), radius = w * 0.7f
                            ),
                            radius = w * 0.7f, center = Offset(w * 0.95f, h * 0.10f)
                        )
                        drawPath(arcPath, c.accent.copy(alpha = if (c.isDark) 0.06f else 0.05f), style = Stroke(18.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(arcPath, c.accent.copy(alpha = if (c.isDark) 0.10f else 0.06f), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(arcPath, arcBrush, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
                        // Ufq nuri
                        drawRect(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, c.primary.copy(alpha = if (c.isDark) 0.10f else 0.05f), Color.Transparent),
                                startY = hillTop - h * 0.06f, endY = hillTop + h * 0.04f
                            ),
                            topLeft = Offset(0f, hillTop - h * 0.06f), size = Size(w, h * 0.10f)
                        )
                        drawPath(hills, if (c.isDark) Color(0xFF051425) else Color(0xFFE2ECF6))
                        drawPath(hills, c.borderBlue.copy(alpha = if (c.isDark) 0.25f else 0.3f), style = Stroke(1.dp.toPx()))
                        val dotColor = c.accent.copy(alpha = if (c.isDark) 0.55f else 0.35f)
                        dots.forEach { (p, a) -> drawCircle(dotColor.copy(alpha = dotColor.alpha * a), dotR, p) }
                    }
                }
        )
        content()
    }
}

// ---------------------------------------------------------------------
//  Kartalar: shisha sirt, ko'k chegara
// ---------------------------------------------------------------------

private fun DrawScope.drawOuterGlow(color: Color, radius: Float) {
    val layers = floatArrayOf(1.5f, 3.5f, 6.5f, 10f)
    val alphas = floatArrayOf(0.22f, 0.12f, 0.06f, 0.025f)
    for (i in layers.indices) {
        val d = layers[i] * density
        drawRoundRect(
            color = color.copy(alpha = color.alpha * alphas[i]),
            topLeft = Offset(-d, -d),
            size = Size(size.width + 2 * d, size.height + 2 * d),
            cornerRadius = CornerRadius(radius + d, radius + d),
            style = Stroke(2.2f * density)
        )
    }
}

/**
 * Asosiy karta. glow = true — ajratilgan karta (yorqin chegara va tashqi nur), faqat
 * eng muhim bloklar uchun (soat, unumdorlik).
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    glow: Boolean = false,
    corner: Dp = 22.dp,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Dn.c
    val shape = RoundedCornerShape(corner)
    val source = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .pressScale(source, enabled = onClick != null, scale = 0.985f)
            .then(
                if (glow && c.isDark) Modifier.drawBehind { drawOuterGlow(c.accent, corner.toPx()) }
                else if (!c.isDark) Modifier.drawBehind {
                    drawRoundRect(
                        Color(0x140A3A6B), topLeft = Offset(0f, 3.dp.toPx()), size = size,
                        cornerRadius = CornerRadius(corner.toPx(), corner.toPx())
                    )
                } else Modifier
            )
            .clip(shape)
            .background(if (c.isDark) c.card.copy(alpha = if (glow) 0.88f else 0.80f) else c.card)
            .background(
                Brush.verticalGradient(
                    listOf(
                        (if (c.isDark) Color.White else c.primary).copy(alpha = if (c.isDark) 0.045f else 0.025f),
                        Color.Transparent
                    )
                )
            )
            .border(if (glow) 1.3.dp else 1.dp, if (glow) c.glowBorder else c.glassBorder, shape)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = source,
                    indication = LocalIndication.current,
                    onClickLabel = onClickLabel,
                    onClick = onClick
                ) else Modifier
            )
            .padding(padding),
        content = content
    )
}

/** Ajratilgan karta (soat va unumdorlik kabi asosiy bloklar). */
@Composable
fun GlowCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) = GlassCard(modifier = modifier, onClick = onClick, padding = padding, glow = true, corner = 26.dp, content = content)

// ---------------------------------------------------------------------
//  Tugmalar
// ---------------------------------------------------------------------

/** Asosiy tugma: elektr ko'k, yumshoq nur bilan. */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val c = Dn.c
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .heightIn(min = 52.dp)
            .then(
                if (enabled && c.isDark) Modifier.drawBehind {
                    drawRoundRect(
                        Brush.radialGradient(listOf(c.primary.copy(alpha = 0.35f), Color.Transparent), center = Offset(size.width / 2, size.height), radius = size.width * 0.6f),
                        topLeft = Offset(0f, size.height * 0.4f), size = Size(size.width, size.height * 0.9f), cornerRadius = CornerRadius(16.dp.toPx())
                    )
                } else Modifier
            )
            .dnClickable(enabled = enabled, haptic = true, shape = shape, onClick = onClick)
            .background(if (enabled) c.primaryBrush else SolidColorBrush(c.textMuted.copy(alpha = 0.3f)))
            .border(1.dp, Color.White.copy(alpha = if (enabled) 0.18f else 0.05f), shape)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Suppress("FunctionName")
private fun SolidColorBrush(color: Color): Brush = Brush.linearGradient(listOf(color, color))

/** Ikkinchi darajali tugma: shisha sirt, rangli chegara. */
@Composable
fun SoftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = Dn.c.accent,
    enabled: Boolean = true,
) {
    val c = Dn.c
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .heightIn(min = 48.dp)
            .dnClickable(enabled = enabled, shape = shape, onClick = onClick)
            .background(if (c.isDark) c.elevated.copy(alpha = 0.7f) else c.card)
            .border(1.dp, color.copy(alpha = 0.40f), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = color, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Kvadrat ko'k tugma (masalan sarlavhadagi "+"). */
@Composable
fun AccentIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val c = Dn.c
    val shape = RoundedCornerShape(size * 0.32f)
    Box(
        modifier
            .size(size)
            .then(
                if (c.isDark) Modifier.drawBehind {
                    drawCircle(Brush.radialGradient(listOf(c.primary.copy(alpha = 0.45f), Color.Transparent)), radius = this.size.minDimension * 0.85f)
                } else Modifier
            )
            .dnClickable(label = contentDescription, haptic = true, shape = shape, onClick = onClick)
            .background(c.primaryBrush)
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(size * 0.55f))
    }
}

/** Suzuvchi asosiy amal tugmasi (yangi element qo'shish). */
@Composable
fun DnFab(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    AccentIconButton(icon, contentDescription, onClick, modifier, size = 58.dp)

/** Dumaloq shisha tugma (orqaga, qo'ng'iroqcha va h.k.). */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Dn.c.text,
    size: Dp = 44.dp,
    badge: Boolean = false,
) {
    val c = Dn.c
    Box(
        modifier
            .size(size)
            .dnClickable(label = contentDescription, shape = CircleShape, onClick = onClick)
            .background(if (c.isDark) c.card.copy(alpha = 0.6f) else c.card)
            .border(1.dp, c.glassBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f))
        if (badge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = size * 0.2f, end = size * 0.22f)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(c.accent)
            )
        }
    }
}

/** Tanlanadigan "pill" chip. */
@Composable
fun PillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = Dn.c.accent,
) {
    val c = Dn.c
    val bg by animateColorAsState(
        if (selected) c.primary.copy(alpha = if (c.isDark) 0.22f else 0.12f)
        else if (c.isDark) c.card.copy(alpha = 0.7f) else c.card,
        label = "chipBg"
    )
    val fg by animateColorAsState(if (selected) (if (c.isDark) c.text else c.primary) else c.textSecondary, label = "chipFg")
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .heightIn(min = 40.dp)
            .dnClickable(role = Role.Tab, shape = shape, onClick = onClick)
            .background(bg)
            .border(1.dp, if (selected) accent.copy(alpha = 0.75f) else c.border, shape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (selected) accent else c.textSecondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        } else if (selected) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(7.dp))
        }
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

// ---------------------------------------------------------------------
//  Sarlavhalar
// ---------------------------------------------------------------------

@Composable
fun DnTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = Dn.c
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, LocalStrings.current.back, onBack, size = 42.dp)
            Spacer(Modifier.width(12.dp))
        } else {
            Spacer(Modifier.width(4.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        actions()
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector? = null,
) {
    val c = Dn.c
    Row(modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = c.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = c.accent,
                modifier = Modifier
                    .dnClickable(shape = RoundedCornerShape(10.dp), onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

/** Karta ichidagi kichik sarlavha: ikonka + KATTA HARFLI yorliq. */
@Composable
fun CardLabel(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Dn.c.textSecondary) {
    val c = Dn.c
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        // Uzun yorliqlar (masalan, "ПРОДУКТИВНОСТЬ") kesilmasligi uchun shrift o'lchami moslashadi
        FitText(text.uppercase(), HudLabel, color)
    }
}

/**
 * Bir qatorli matn: joyga sig'masa shrift o'lchami bosqichma-bosqich kichrayadi (kesilmaydi).
 * Uzun tarjimalar (rus, o'zbek) uchun — pastki menyu va karta yorliqlari.
 */
@Composable
fun FitText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier, minFontSize: Float = 8.5f) {
    var st by remember(text, style) { mutableStateOf(style) }
    Text(
        text,
        style = st,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        modifier = modifier,
        onTextLayout = { r ->
            if (r.hasVisualOverflow && st.fontSize.isSp && st.fontSize.value > minFontSize) {
                val ls = st.letterSpacing
                st = st.copy(
                    fontSize = (st.fontSize.value - 0.5f).sp,
                    letterSpacing = if (ls.isSp && ls.value > 0f) (ls.value * 0.85f).sp else ls
                )
            }
        }
    )
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Dp = 40.dp, contentDescription: String? = null) {
    val c = Dn.c
    val shape = RoundedCornerShape(size * 0.30f)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(if (c.isDark) c.elevated.copy(alpha = 0.8f) else c.elevated)
            .background(tint.copy(alpha = 0.10f))
            .border(1.dp, tint.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

// ---------------------------------------------------------------------
//  Progress
// ---------------------------------------------------------------------

/** Doiraviy progress. 0% bo'lsa faqat iz chiziladi — soxta yoy ko'rsatilmaydi. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    stroke: Dp = 10.dp,
    brush: Brush? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val c = Dn.c
    val reduced = Dn.reducedMotion
    val animated by animateFloatAsState(
        progress.coerceIn(0f, 1f),
        if (reduced) snap() else tween(900),
        label = "ring"
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            // Ichki to'q disk (chuqurlik)
            if (c.isDark) {
                drawCircle(
                    Brush.radialGradient(listOf(c.bg2, c.bg)),
                    radius = this.size.minDimension / 2 - sw
                )
            }
            drawArc(
                color = (if (c.isDark) c.borderBlue else c.primary).copy(alpha = if (c.isDark) 0.18f else 0.12f),
                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize, style = Stroke(sw)
            )
            if (animated > 0f) {
                val b = brush ?: Brush.sweepGradient(
                    0f to c.primary, 0.5f to c.accent, 1f to c.primary,
                    center = center
                )
                drawArc(
                    brush = b, startAngle = -90f, sweepAngle = 360f * animated, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize, style = Stroke(sw, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

@Composable
fun GradientProgressBar(progress: Float, modifier: Modifier = Modifier, height: Dp = 8.dp, brush: Brush? = null) {
    val c = Dn.c
    val reduced = Dn.reducedMotion
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), if (reduced) snap() else tween(800), label = "bar")
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background((if (c.isDark) c.borderBlue else c.primary).copy(alpha = if (c.isDark) 0.16f else 0.12f))
    ) {
        if (animated > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(animated)
                    .height(height)
                    .clip(RoundedCornerShape(50))
                    .background(brush ?: c.gradient)
            )
        }
    }
}

// ---------------------------------------------------------------------
//  Holatlar: bo'sh holat, yuklanish skeleti, ma'lumot yangiligi
// ---------------------------------------------------------------------

/** To'rt qirrali uchqun (bo'sh holat illyustratsiyalari uchun). */
fun DrawScope.drawSparkle(center: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticTo(center.x + r * 0.16f, center.y - r * 0.16f, center.x + r, center.y)
        quadraticTo(center.x + r * 0.16f, center.y + r * 0.16f, center.x, center.y + r)
        quadraticTo(center.x - r * 0.16f, center.y + r * 0.16f, center.x - r, center.y)
        quadraticTo(center.x - r * 0.16f, center.y - r * 0.16f, center.x, center.y - r)
        close()
    }
    drawPath(p, color)
}

/** Illyustratsiya: shisha plitka ichida ikonka va ikki uchqun. */
@Composable
fun EmptyIllustration(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = 76.dp) {
    val c = Dn.c
    val shape = RoundedCornerShape(size * 0.28f)
    Box(
        modifier
            .size(size * 1.5f)
            .drawBehind {
                drawCircle(Brush.radialGradient(listOf(c.primary.copy(alpha = if (c.isDark) 0.22f else 0.10f), Color.Transparent)), radius = this.size.minDimension / 2)
                drawSparkle(Offset(this.size.width * 0.86f, this.size.height * 0.16f), 6.dp.toPx(), c.accent)
                drawSparkle(Offset(this.size.width * 0.12f, this.size.height * 0.58f), 4.dp.toPx(), c.accent.copy(alpha = 0.8f))
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(size)
                .clip(shape)
                .background(if (c.isDark) c.elevated else c.card)
                .background(Brush.verticalGradient(listOf(c.accent.copy(alpha = 0.10f), Color.Transparent)))
                .border(1.3.dp, c.glowBorder, shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(size * 0.46f))
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String?, modifier: Modifier = Modifier) {
    val c = Dn.c
    Column(
        modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EmptyIllustration(icon, size = 64.dp)
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.text, textAlign = TextAlign.Center)
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, textAlign = TextAlign.Center)
        }
    }
}

/** Yuklanish skeleti: animatsiya faqat ko'rinib turganda va tizimda ruxsat bo'lsa ishlaydi. */
@Composable
fun SkeletonBox(modifier: Modifier = Modifier, corner: Dp = 10.dp) {
    val c = Dn.c
    val reduced = Dn.reducedMotion
    val base = (if (c.isDark) c.borderBlue else c.primary).copy(alpha = if (c.isDark) 0.14f else 0.08f)
    val shift = if (reduced) 0.5f else {
        val t by rememberInfiniteTransition(label = "sk").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "skT"
        )
        t
    }
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(base)
            .drawBehind {
                val w = size.width
                val x = -w + shift * 3 * w
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = if (c.isDark) 0.07f else 0.35f), Color.Transparent),
                        startX = x, endX = x + w
                    )
                )
            }
    )
}

/** Ma'lumot holati: yangi (ko'k nuqta) yoki keshdan (sariq nuqta + vaqt). */
@Composable
fun FreshnessBadge(text: String, cached: Boolean, modifier: Modifier = Modifier) {
    val c = Dn.c
    val color = if (cached) c.warning else c.accent
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.30f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = if (cached) color else c.textSecondary, maxLines = 1)
    }
}

@Composable
fun InfoBanner(text: String, modifier: Modifier = Modifier, icon: ImageVector = Icons.Rounded.CloudOff, color: Color = Dn.c.warning) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.35f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Dn.c.text)
    }
}

// ---------------------------------------------------------------------
//  Kiritish
// ---------------------------------------------------------------------

@Composable
fun DnTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    leadingIcon: ImageVector? = null,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = Dn.c
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = minLines,
        shape = RoundedCornerShape(16.dp),
        leadingIcon = leadingIcon?.let { ic -> { Icon(ic, contentDescription = null) } },
        trailingIcon = trailing,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.accent,
            unfocusedBorderColor = c.border,
            focusedLabelColor = c.accent,
            unfocusedLabelColor = c.textSecondary,
            cursorColor = c.accent,
            focusedTextColor = c.text,
            unfocusedTextColor = c.text,
            focusedContainerColor = if (c.isDark) c.card.copy(alpha = 0.9f) else c.card,
            unfocusedContainerColor = if (c.isDark) c.card.copy(alpha = 0.7f) else c.card,
            focusedLeadingIconColor = c.accent,
            unfocusedLeadingIconColor = c.textSecondary,
        )
    )
}

@Composable
fun DnSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val c = Dn.c
    val haptics = rememberHaptics()
    Switch(
        checked = checked,
        onCheckedChange = { haptics.tick(); onCheckedChange(it) },
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = c.primary,
            checkedBorderColor = c.accent.copy(alpha = 0.6f),
            uncheckedThumbColor = c.textSecondary,
            uncheckedTrackColor = if (c.isDark) c.card else c.elevated,
            uncheckedBorderColor = c.border,
        )
    )
}

// ---------------------------------------------------------------------
//  Dialoglar
// ---------------------------------------------------------------------

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    val c = Dn.c
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text, color = c.textSecondary) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(confirm, color = if (destructive) c.error else c.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(LocalStrings.current.cancel, color = c.textSecondary) }
        },
        containerColor = if (c.isDark) c.elevated else c.card,
        shape = RoundedCornerShape(26.dp),
    )
}

/** Material 3 sana tanlagich (UTC millis <-> LocalDate). onPick chaqirilganda dialogni chaqiruvchi yopadi. */
@Composable
fun DnDatePickerDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    val colors = DatePickerDefaults.colors(
        containerColor = if (c.isDark) c.elevated else c.card,
        selectedDayContainerColor = c.primary,
        todayDateBorderColor = c.accent,
        todayContentColor = c.accent,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = colors,
        confirmButton = {
            TextButton(onClick = {
                val ms = state.selectedDateMillis
                if (ms != null) onPick(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                else onDismiss()
            }) { Text(s.ok, color = c.accent, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = c.textSecondary) } },
    ) {
        DatePicker(state = state, showModeToggle = false, colors = colors)
    }
}

@Composable
fun DnTimePickerDialog(initialMinutes: Int, is24: Boolean, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    val state = rememberTimePickerState(
        initialHour = (initialMinutes / 60).coerceIn(0, 23),
        initialMinute = (initialMinutes % 60).coerceIn(0, 59),
        is24Hour = is24
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (c.isDark) c.elevated else c.card,
        shape = RoundedCornerShape(28.dp),
        title = { Text(s.chooseTime, style = MaterialTheme.typography.titleLarge) },
        text = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = if (c.isDark) c.card else c.elevated,
                        selectorColor = c.primary,
                        timeSelectorSelectedContainerColor = c.primary.copy(alpha = 0.3f),
                        timeSelectorUnselectedContainerColor = if (c.isDark) c.card else c.elevated,
                        periodSelectorSelectedContainerColor = c.primary.copy(alpha = 0.3f),
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(state.hour * 60 + state.minute) }) {
                Text(s.ok, color = c.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = c.textSecondary) } },
    )
}

// ---------------------------------------------------------------------
//  Yordamchilar
// ---------------------------------------------------------------------

/** Muhimlik — holat ko'rsatkichi, shuning uchun yashil/sariq/qizil ishlatiladi. */
@Composable
fun priorityColor(p: Priority): Color = when (p) {
    Priority.LOW -> Dn.c.success
    Priority.MEDIUM -> Dn.c.warning
    Priority.HIGH -> Dn.c.error
}

@Composable
fun Dot(color: Color, size: Dp = 6.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}
