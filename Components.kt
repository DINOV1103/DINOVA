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
//  Fon va kartalar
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
                val r1 = size.width * 0.95f
                val p1 = Offset(size.width * 0.05f, size.height * 0.02f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(c.purple.copy(alpha = if (c.isDark) 0.22f else 0.10f), Color.Transparent),
                        center = p1, radius = r1
                    ),
                    radius = r1, center = p1
                )
                val r2 = size.width * 0.8f
                val p2 = Offset(size.width * 1.0f, size.height * 0.18f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(c.blue.copy(alpha = if (c.isDark) 0.14f else 0.07f), Color.Transparent),
                        center = p2, radius = r2
                    ),
                    radius = r2, center = p2
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    glow: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Dn.c
    val shape = RoundedCornerShape(24.dp)
    val borderBrush = if (c.isDark) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f)))
    } else SolidColor(c.border)
    Column(
        modifier
            .fillMaxWidth()
            .then(
                if (glow) Modifier.shadow(20.dp, shape, ambientColor = c.purple.copy(alpha = 0.35f), spotColor = c.purple.copy(alpha = 0.5f))
                else if (!c.isDark) Modifier.shadow(6.dp, shape, ambientColor = c.purple.copy(alpha = 0.10f), spotColor = c.purple.copy(alpha = 0.12f))
                else Modifier
            )
            .clip(shape)
            .background(if (c.isDark) c.card.copy(alpha = 0.82f) else c.card)
            .border(1.dp, borderBrush, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

// ---------------------------------------------------------------------
//  Tugmalar
// ---------------------------------------------------------------------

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
            .then(if (enabled) Modifier.shadow(12.dp, shape, ambientColor = c.purple.copy(alpha = 0.4f), spotColor = c.purple.copy(alpha = 0.5f)) else Modifier)
            .clip(shape)
            .background(if (enabled) c.gradient else SolidColor(c.textMuted.copy(alpha = 0.3f)))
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
    color: Color = Dn.c.purple,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), shape)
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
    accent: Color = Dn.c.purple,
) {
    val c = Dn.c
    val bg by animateColorAsState(if (selected) accent.copy(alpha = 0.22f) else c.card.copy(alpha = 0.6f), label = "chipBg")
    val fg by animateColorAsState(if (selected) (if (c.isDark) Color.White else accent) else c.textSecondary, label = "chipFg")
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (selected) accent.copy(alpha = 0.7f) else c.border, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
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
    Row(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = c.purple,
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
            .clip(RoundedCornerShape(size * 0.32f))
            .background(tint.copy(alpha = 0.16f)),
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
    val b = brush ?: Brush.sweepGradient(listOf(c.purple, c.blue, c.green, c.purple))
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - sw, this.size.height - sw)
            drawArc(
                color = c.textMuted.copy(alpha = 0.18f), startAngle = 0f, sweepAngle = 360f, useCenter = false,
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
            .background(c.textMuted.copy(alpha = 0.18f))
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
            Modifier.size(64.dp).clip(CircleShape).background(c.purple.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = c.purple, modifier = Modifier.size(30.dp))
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
fun InfoBanner(text: String, modifier: Modifier = Modifier, icon: ImageVector = Icons.Rounded.CloudOff, color: Color = Dn.c.amber) {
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
            focusedBorderColor = c.purple,
            unfocusedBorderColor = c.border,
            focusedLabelColor = c.purple,
            unfocusedLabelColor = c.textSecondary,
            cursorColor = c.purple,
            focusedTextColor = c.text,
            unfocusedTextColor = c.text,
            focusedContainerColor = c.card.copy(alpha = 0.5f),
            unfocusedContainerColor = c.card.copy(alpha = 0.35f),
            focusedLeadingIconColor = c.purple,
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
            checkedTrackColor = c.purple,
            uncheckedThumbColor = c.textSecondary,
            uncheckedTrackColor = c.card,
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
                Text(confirm, color = if (destructive) c.red else c.purple, fontWeight = FontWeight.SemiBold)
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
            }) { Text(s.ok, color = c.purple, fontWeight = FontWeight.SemiBold) }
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
                        clockDialColor = c.cardHigh,
                        selectorColor = c.purple,
                        timeSelectorSelectedContainerColor = c.purple.copy(alpha = 0.3f),
                        timeSelectorUnselectedContainerColor = c.cardHigh,
                        periodSelectorSelectedContainerColor = c.purple.copy(alpha = 0.3f),
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(state.hour * 60 + state.minute) }) {
                Text(s.ok, color = c.purple, fontWeight = FontWeight.SemiBold)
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
    Priority.LOW -> Dn.c.green
    Priority.MEDIUM -> Dn.c.amber
    Priority.HIGH -> Dn.c.red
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
