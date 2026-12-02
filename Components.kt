package uz.dinova.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.dinova.app.AppContainer
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.data.AppSettings
import uz.dinova.app.data.Priority
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer yo'q") }
val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

// ---------------------------------------------------------------------
//  Fon va kartalar (Obsidian + titan sirtlar)
// ---------------------------------------------------------------------

@Composable
fun DinovaBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = Dn.c
    Box(
        modifier
            .fillMaxSize()
            .background(c.bg)
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(c.bg, c.bg2)))
                // Yuqoridan tushuvchi yumshoq kobalt yorug'lik
                val r = size.width * 1.1f
                val p = Offset(size.width * 0.5f, -size.width * 0.35f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(c.primary.copy(alpha = if (c.isDark) 0.16f else 0.07f), Color.Transparent),
                        center = p, radius = r
                    ),
                    radius = r, center = p
                )
                // HUD nuqtali to'r (juda xira)
                val step = 28.dp.toPx()
                val dot = 0.9.dp.toPx()
                val dotColor = (if (c.isDark) Color.White else Color(0xFF0B1220)).copy(alpha = if (c.isDark) 0.035f else 0.05f)
                var y = step / 2
                val limit = size.height * 0.45f
                while (y < limit) {
                    var x = step / 2
                    val fade = 1f - y / limit
                    while (x < size.width) {
                        drawCircle(dotColor.copy(alpha = dotColor.alpha * fade), dot, Offset(x, y))
                        x += step
                    }
                    y += step
                }
            },
        content = content
    )
}

/** HUD burchak qavslari (karta chetlarida). */
fun Modifier.hudCorners(color: Color, length: Dp = 14.dp, stroke: Dp = 1.5.dp, inset: Dp = 8.dp): Modifier = drawWithContent {
    drawContent()
    val l = length.toPx()
    val w = stroke.toPx()
    val i = inset.toPx()
    val W = size.width
    val H = size.height
    // chap-yuqori
    drawLine(color, Offset(i, i), Offset(i + l, i), w, StrokeCap.Round)
    drawLine(color, Offset(i, i), Offset(i, i + l), w, StrokeCap.Round)
    // o'ng-yuqori
    drawLine(color, Offset(W - i, i), Offset(W - i - l, i), w, StrokeCap.Round)
    drawLine(color, Offset(W - i, i), Offset(W - i, i + l), w, StrokeCap.Round)
    // chap-past
    drawLine(color, Offset(i, H - i), Offset(i + l, H - i), w, StrokeCap.Round)
    drawLine(color, Offset(i, H - i), Offset(i, H - i - l), w, StrokeCap.Round)
    // o'ng-past
    drawLine(color, Offset(W - i, H - i), Offset(W - i - l, H - i), w, StrokeCap.Round)
    drawLine(color, Offset(W - i, H - i), Offset(W - i, H - i - l), w, StrokeCap.Round)
}

/**
 * Titan karta. glow = true bo'lsa ko'tarilgan (elevated) sirt, yuqori chetda nozik havorang chiziq
 * va yumshoq kobalt soya bilan — faqat asosiy kartalar uchun.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    glow: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Dn.c
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .fillMaxWidth()
            .then(
                when {
                    glow -> Modifier.shadow(18.dp, shape, ambientColor = c.primary.copy(alpha = 0.22f), spotColor = c.primary.copy(alpha = 0.30f))
                    !c.isDark -> Modifier.shadow(3.dp, shape, ambientColor = Color(0x140B1220), spotColor = Color(0x1A0B1220))
                    else -> Modifier
                }
            )
            .clip(shape)
            .background(if (glow) c.elevated.copy(alpha = if (c.isDark) 0.92f else 1f) else c.card)
            .then(
                if (glow && c.isDark) Modifier.drawBehind {
                    drawRect(Brush.verticalGradient(listOf(c.accent.copy(alpha = 0.06f), Color.Transparent), endY = size.height * 0.6f))
                } else Modifier
            )
            .border(1.dp, c.sheen, shape)
            .then(
                if (glow) Modifier.drawWithContent {
                    drawContent()
                    val inset = 24.dp.toPx()
                    drawLine(
                        Brush.horizontalGradient(listOf(Color.Transparent, c.accent.copy(alpha = 0.7f), Color.Transparent), startX = inset, endX = size.width - inset),
                        Offset(inset, 0.6f), Offset(size.width - inset, 0.6f), 1.2.dp.toPx()
                    )
                } else Modifier
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

/** HUD karta: titan sirt + burchak qavslari. */
@Composable
fun HudCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Dn.c
    GlassCard(
        modifier = modifier.hudCorners(c.accent.copy(alpha = if (c.isDark) 0.45f else 0.55f)),
        onClick = onClick,
        padding = padding,
        glow = true,
        content = content
    )
}

// ---------------------------------------------------------------------
//  Tugmalar
// ---------------------------------------------------------------------

/** Asosiy tugma: to'q kobalt, yuqorida nozik yorug'lik (ortiqcha gradientsiz). */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val c = Dn.c
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .heightIn(min = 52.dp)
            .then(if (enabled) Modifier.shadow(10.dp, shape, ambientColor = c.primary.copy(alpha = 0.35f), spotColor = c.primary.copy(alpha = 0.45f)) else Modifier)
            .clip(shape)
            .background(if (enabled) c.primary else c.textMuted.copy(alpha = 0.3f))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)))
            .border(1.dp, Color.White.copy(alpha = if (enabled) 0.12f else 0.05f), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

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
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(c.elevated)
            .border(1.dp, color.copy(alpha = 0.30f), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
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
    val bg by animateColorAsState(if (selected) accent.copy(alpha = if (c.isDark) 0.14f else 0.10f) else c.elevated.copy(alpha = if (c.isDark) 0.7f else 1f), label = "chipBg")
    val fg by animateColorAsState(if (selected) (if (c.isDark) c.text else accent) else c.textSecondary, label = "chipFg")
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (selected) accent.copy(alpha = 0.65f) else c.border, shape)
            .clickable(role = Role.Tab, onClick = onClick)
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
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = LocalStrings.current.back, tint = c.text)
            }
        } else {
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        actions()
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    val c = Dn.c
    Row(modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 3.dp, height = 12.dp).clip(RoundedCornerShape(2.dp)).background(c.accent))
        Spacer(Modifier.width(8.dp))
        Text(
            title.uppercase(),
            style = HudLabel,
            color = c.textSecondary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = c.accent,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Dp = 40.dp, contentDescription: String? = null) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.30f))
            .background(Dn.c.elevated)
            .background(tint.copy(alpha = 0.10f))
            .border(1.dp, tint.copy(alpha = 0.18f), RoundedCornerShape(size * 0.30f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.55f))
    }
}

// ---------------------------------------------------------------------
//  Progress
// ---------------------------------------------------------------------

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
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(900), label = "ring")
    val b = brush ?: Brush.sweepGradient(listOf(c.primary, c.accent, c.primary))
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - sw, this.size.height - sw)
            drawArc(
                color = c.textMuted.copy(alpha = if (c.isDark) 0.16f else 0.20f), startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize, style = Stroke(sw)
            )
            if (animated > 0f) {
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
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(800), label = "bar")
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(c.textMuted.copy(alpha = if (c.isDark) 0.16f else 0.20f))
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
//  Holatlar
// ---------------------------------------------------------------------

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    val c = Dn.c
    Column(
        modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(c.elevated).border(1.dp, c.accent.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.text, textAlign = TextAlign.Center)
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun InfoBanner(text: String, modifier: Modifier = Modifier, icon: ImageVector = Icons.Rounded.CloudOff, color: Color = Dn.c.warning) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color.copy(alpha = 0.12f))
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
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.accent,
            unfocusedBorderColor = c.border,
            focusedLabelColor = c.accent,
            unfocusedLabelColor = c.textSecondary,
            cursorColor = c.accent,
            focusedTextColor = c.text,
            unfocusedTextColor = c.text,
            focusedContainerColor = c.elevated.copy(alpha = if (c.isDark) 0.6f else 1f),
            unfocusedContainerColor = c.card,
            focusedLeadingIconColor = c.accent,
            unfocusedLeadingIconColor = c.textSecondary,
        )
    )
}

@Composable
fun DnSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val c = Dn.c
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = c.primary,
            uncheckedThumbColor = c.textSecondary,
            uncheckedTrackColor = c.elevated,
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
        title = { Text(title) },
        text = { Text(text, color = c.textSecondary) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(confirm, color = if (destructive) c.error else c.primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(LocalStrings.current.cancel, color = c.textSecondary) }
        },
        containerColor = c.card,
        shape = RoundedCornerShape(24.dp),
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
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val ms = state.selectedDateMillis
                if (ms != null) onPick(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                else onDismiss()
            }) { Text(s.ok, color = c.primary, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = c.textSecondary) } },
    ) {
        DatePicker(state = state, showModeToggle = false)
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
        containerColor = c.card,
        shape = RoundedCornerShape(28.dp),
        title = { Text(s.chooseTime) },
        text = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = c.elevated,
                        selectorColor = c.primary,
                        timeSelectorSelectedContainerColor = c.primary.copy(alpha = 0.3f),
                        timeSelectorUnselectedContainerColor = c.elevated,
                        periodSelectorSelectedContainerColor = c.primary.copy(alpha = 0.3f),
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(state.hour * 60 + state.minute) }) {
                Text(s.ok, color = c.primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = c.textSecondary) } },
    )
}

// ---------------------------------------------------------------------
//  Yordamchilar
// ---------------------------------------------------------------------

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

@Composable
fun OutlineBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = Dn.c
    Box(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .border(BorderStroke(1.dp, c.border), RoundedCornerShape(16.dp))
            .background(c.card.copy(alpha = 0.4f)),
        content = content
    )
}
