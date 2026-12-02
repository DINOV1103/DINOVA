package uz.dinova.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.dinova.app.core.Days
import uz.dinova.app.core.Fmt
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.data.Priority
import uz.dinova.app.data.Recurrence
import uz.dinova.app.data.TaskEntity
import java.time.LocalDate
import java.time.LocalTime

enum class TaskAction { EDIT, POSTPONE_HOUR, TOMORROW, MOVE, DELETE }

// ---------------------------------------------------------------------
//  Vazifa kartasi
// ---------------------------------------------------------------------

@Composable
fun CheckCircle(checked: Boolean, color: Color, onToggle: () -> Unit, description: String) {
    val c = Dn.c
    val haptics = rememberHaptics()
    val reduced = Dn.reducedMotion
    val scale by animateFloatAsState(
        if (checked) 1f else 0.9f,
        if (reduced) androidx.compose.animation.core.snap() else spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "chk"
    )
    val border by animateColorAsState(if (checked) Color.Transparent else color, label = "chkB")
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Checkbox) {
                if (!checked) haptics.confirm() else haptics.tick()
                onToggle()
            }
            .semantics {
                contentDescription = description
                stateDescription = if (checked) "✓" else ""
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(26.dp)
                .scale(scale)
                .clip(CircleShape)
                .then(if (checked) Modifier.background(c.success) else Modifier.background(color.copy(alpha = 0.08f)))
                .border(2.dp, border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(checked) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Kichik amal tugmasi (48dp teginish maydoni). */
@Composable
private fun CardAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    val c = Dn.c
    Box(
        Modifier
            .size(44.dp)
            .dnClickable(label = label, shape = CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (c.isDark) c.elevated.copy(alpha = 0.7f) else c.elevated)
                .border(1.dp, c.border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(17.dp))
        }
    }
}

/**
 * Vazifa kartasi: chapda bajarish tugmasi, sarlavha va meta-ma'lumot, pastki qatorda
 * muhimlik belgisi hamda "Kechiktirish" va "Tahrirlash" amallari.
 */
@Composable
fun TaskCard(
    task: TaskEntity,
    today: LocalDate,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onAction: (TaskAction) -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
    showTime: Boolean = true,
) {
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    val pColor = priorityColor(task.priority)
    val overdue = !task.completed && task.dateEpochDay < today.toEpochDay()
    var menu by remember { mutableStateOf(false) }

    GlassCard(modifier.fillMaxWidth(), onClick = onClick, onClickLabel = s.edit, padding = 4.dp, corner = 18.dp) {
        Row(verticalAlignment = Alignment.Top) {
            CheckCircle(task.completed, pColor, onToggle, s.markDone)
            Column(Modifier.weight(1f).padding(top = 12.dp, end = 10.dp)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (task.completed) c.textMuted else c.text,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.description.isNotBlank()) {
                    Text(
                        task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dot(pColor, 7.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(s.priorityName(task.priority), style = MaterialTheme.typography.labelSmall, color = c.textSecondary, maxLines = 1)
                }
                if (showDate || overdue) {
                    MetaText(Icons.Rounded.Event, s.shortDate(LocalDate.ofEpochDay(task.dateEpochDay)), if (overdue) c.error else c.textSecondary)
                }
                if (showTime) task.timeMinutes?.let { MetaText(Icons.Rounded.Schedule, Fmt.time(it, settings.use24h), if (overdue) c.error else c.textSecondary) }
                if (task.reminderEnabled && !task.completed) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = s.reminder, tint = c.accent, modifier = Modifier.size(14.dp))
                }
                if (task.recurrence != Recurrence.NONE) {
                    Icon(Icons.Rounded.Repeat, contentDescription = s.repeat, tint = c.accent, modifier = Modifier.size(14.dp))
                }
            }
            if (!task.completed) {
                Box {
                    CardAction(Icons.Rounded.Snooze, s.postpone, c.accent) { menu = true }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = c.elevated) {
                        DropdownMenuItem(
                            text = { Text(s.postponeHour) },
                            leadingIcon = { Icon(Icons.Rounded.Snooze, null) },
                            onClick = { menu = false; onAction(TaskAction.POSTPONE_HOUR) }
                        )
                        DropdownMenuItem(
                            text = { Text(s.moveTomorrow) },
                            leadingIcon = { Icon(Icons.Rounded.Today, null) },
                            onClick = { menu = false; onAction(TaskAction.TOMORROW) }
                        )
                        DropdownMenuItem(
                            text = { Text(s.moveToDate) },
                            leadingIcon = { Icon(Icons.Rounded.EventRepeat, null) },
                            onClick = { menu = false; onAction(TaskAction.MOVE) }
                        )
                    }
                }
            }
            CardAction(Icons.Rounded.Edit, s.edit, c.textSecondary) { onAction(TaskAction.EDIT) }
        }
        if (overdue) {
            Text(
                s.overdue,
                style = MaterialTheme.typography.labelSmall,
                color = c.error,
                modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
            )
        }
    }
}

@Composable
private fun MetaText(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(3.dp))
        Text(text, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR), color = color, maxLines = 1)
    }
}

// ---------------------------------------------------------------------
//  Vazifa muharriri (bottom sheet)
// ---------------------------------------------------------------------

@Composable
fun TaskEditorSheet(
    initial: TaskEntity?,
    presetDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onDelete: ((TaskEntity) -> Unit)? = null,
) {
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by rememberSaveable { mutableStateOf(initial?.title ?: "") }
    var description by rememberSaveable { mutableStateOf(initial?.description ?: "") }
    var dateDay by rememberSaveable { mutableLongStateOf(initial?.dateEpochDay ?: presetDate.toEpochDay()) }
    var time by rememberSaveable { mutableStateOf(initial?.timeMinutes) }
    var priority by rememberSaveable { mutableStateOf(initial?.priority ?: Priority.MEDIUM) }
    var reminder by rememberSaveable { mutableStateOf(initial?.reminderEnabled ?: false) }
    var offset by rememberSaveable { mutableIntStateOf(initial?.reminderOffsetMin ?: 0) }
    var recurrence by rememberSaveable { mutableStateOf(initial?.recurrence ?: Recurrence.NONE) }
    var days by rememberSaveable { mutableIntStateOf(initial?.recurrenceDays ?: 0) }
    var showError by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val date = LocalDate.ofEpochDay(dateDay)
    val today = LocalDate.now(settings.zone)

    fun defaultTime(): Int {
        val now = LocalTime.now(settings.zone)
        return ((now.hour + 1) % 24) * 60
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.bg2,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (initial == null) s.newTask else s.editTask,
                style = MaterialTheme.typography.headlineSmall,
                color = c.text
            )
            DnTextField(
                value = title,
                onValueChange = { title = it; showError = false },
                label = s.taskTitle,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            if (showError) Text(s.titleRequired, color = c.error, style = MaterialTheme.typography.bodySmall)
            DnTextField(
                value = description,
                onValueChange = { description = it },
                label = s.description,
                singleLine = false,
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            // Sana
            Label(s.date)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(s.today, date == today, { dateDay = today.toEpochDay() })
                PillChip(s.tomorrow, date == today.plusDays(1), { dateDay = today.plusDays(1).toEpochDay() })
                PillChip(
                    if (date != today && date != today.plusDays(1)) s.shortDate(date) else s.chooseDate,
                    date != today && date != today.plusDays(1),
                    { pickDate = true },
                    icon = Icons.Rounded.Event
                )
            }

            // Vaqt
            Label(s.time)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(s.noTime, time == null, { time = null; reminder = false })
                PillChip(
                    time?.let { Fmt.time(it, settings.use24h) } ?: s.chooseTime,
                    time != null,
                    { pickTime = true },
                    icon = Icons.Rounded.Schedule
                )
            }

            // Muhimlik
            Label(s.priority)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Priority.values().forEach { p ->
                    PillChip(s.priorityName(p), priority == p, { priority = p }, accent = priorityColor(p))
                }
            }

            // Eslatma
            GlassCard(padding = 14.dp) {
                Row(
                    Modifier.toggleable(value = reminder, role = Role.Switch) {
                        reminder = it
                        if (it && time == null) time = defaultTime()
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconIconBadge(Icons.Rounded.Notifications, c.accent)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.reminder, style = MaterialTheme.typography.titleSmall, color = c.text)
                        Text(s.reminderHint, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                    DnSwitch(reminder, {
                        reminder = it
                        if (it && time == null) time = defaultTime()
                    })
                }
                AnimatedVisibility(reminder) {
                    FlowRow(
                        Modifier.padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 5, 15, 30, 60).forEach { m ->
                            PillChip(s.reminderOffset(m), offset == m, { offset = m }, accent = c.accent)
                        }
                    }
                }
            }

            // Takrorlash
            Label(s.repeat)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Recurrence.values().forEach { r ->
                    PillChip(s.recurrenceName(r), recurrence == r, {
                        recurrence = r
                        if (r == Recurrence.CUSTOM && days == 0) days = Days.bit(date.dayOfWeek)
                    })
                }
            }
            AnimatedVisibility(recurrence == Recurrence.CUSTOM) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Days.ordered(settings.weekStartsMonday).forEach { d ->
                        val on = Days.has(days, d)
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .then(if (on) Modifier.background(c.primary) else Modifier.background(c.elevated))
                                .border(1.dp, if (on) Color.Transparent else c.border, CircleShape)
                                .clickable(role = Role.Checkbox) { days = Days.toggle(days, d) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                s.weekdayShort(d),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (on) Color.White else c.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (initial != null && onDelete != null) {
                    SoftButton(s.delete, { confirmDelete = true }, icon = Icons.Rounded.Delete, color = c.error)
                }
                GradientButton(
                    text = s.save,
                    icon = Icons.Rounded.Check,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (title.isBlank()) {
                            showError = true
                        } else {
                            val base = initial ?: TaskEntity(title = "", dateEpochDay = dateDay)
                            onSave(
                                base.copy(
                                    title = title.trim(),
                                    description = description.trim(),
                                    dateEpochDay = dateDay,
                                    timeMinutes = time,
                                    priority = priority,
                                    reminderEnabled = reminder && time != null,
                                    reminderOffsetMin = offset,
                                    recurrence = recurrence,
                                    recurrenceDays = if (recurrence == Recurrence.CUSTOM) days else 0,
                                )
                            )
                            onDismiss()
                        }
                    }
                )
            }
        }
    }

    if (pickDate) {
        DnDatePickerDialog(date, onDismiss = { pickDate = false }) { dateDay = it.toEpochDay(); pickDate = false }
    }
    if (pickTime) {
        DnTimePickerDialog(time ?: defaultTime(), settings.use24h, onDismiss = { pickTime = false }) {
            time = it
            pickTime = false
        }
    }
    if (confirmDelete && initial != null && onDelete != null) {
        ConfirmDialog(
            title = s.deleteTaskTitle,
            text = s.deleteTaskText,
            confirm = s.delete,
            destructive = true,
            onConfirm = { onDelete(initial); onDismiss() },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = Dn.c.textSecondary)
}

@Composable
private fun IconIconBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color) =
    IconBadge(icon, tint, size = 36.dp)

// ---------------------------------------------------------------------
//  Boshqa vaqtga ko'chirish dialogi (menyu va bildirishnomadan)
// ---------------------------------------------------------------------

@Composable
fun RescheduleDialog(
    task: TaskEntity,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, Int?) -> Unit,
) {
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    val today = LocalDate.now(settings.zone)
    var date by remember { mutableStateOf(maxOf(LocalDate.ofEpochDay(task.dateEpochDay), today)) }
    var time by remember { mutableStateOf(task.timeMinutes) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        shape = RoundedCornerShape(28.dp),
        title = { Text(s.chooseAnotherTime) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(task.title, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip(s.inOneHour, false, {
                        val n = java.time.LocalDateTime.now(settings.zone).plusHours(1)
                        date = n.toLocalDate(); time = n.hour * 60 + n.minute
                    })
                    PillChip(s.thisEvening, false, { date = today; time = 19 * 60 })
                    PillChip(s.tomorrowMorning, false, { date = today.plusDays(1); time = 9 * 60 })
                }
                GlassCard(onClick = { pickDate = true }, padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Event, null, tint = c.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(s.date, color = c.textSecondary, modifier = Modifier.weight(1f))
                        Text(s.longDate(date), color = c.text, style = MaterialTheme.typography.titleSmall)
                    }
                }
                GlassCard(onClick = { pickTime = true }, padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, null, tint = c.accent)
                        Spacer(Modifier.width(10.dp))
                        Text(s.time, color = c.textSecondary, modifier = Modifier.weight(1f))
                        Text(time?.let { Fmt.time(it, settings.use24h) } ?: s.noTime, color = c.text, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(date, time); onDismiss() }) {
                Text(s.save, color = c.primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = c.textSecondary) } },
    )

    if (pickDate) DnDatePickerDialog(date, onDismiss = { pickDate = false }) { date = it; pickDate = false }
    if (pickTime) DnTimePickerDialog(time ?: 9 * 60, settings.use24h, onDismiss = { pickTime = false }) { time = it; pickTime = false }
}
