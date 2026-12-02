package uz.dinova.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import uz.dinova.app.AppContainer
import uz.dinova.app.core.Fmt
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.core.minuteTicker
import uz.dinova.app.core.toLocalDate
import uz.dinova.app.core.toLocalTime
import uz.dinova.app.data.NotifType
import uz.dinova.app.data.NotificationLogEntity
import uz.dinova.app.data.Priority
import uz.dinova.app.data.TaskEntity
import uz.dinova.app.ui.ActivityHeatmap
import uz.dinova.app.ui.BarChart
import uz.dinova.app.ui.ConfirmDialog
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.DnTextField
import uz.dinova.app.ui.DnTopBar
import uz.dinova.app.ui.EmptyState
import uz.dinova.app.ui.GlassCard
import uz.dinova.app.ui.GradientProgressBar
import uz.dinova.app.ui.IconBadge
import uz.dinova.app.ui.LocalAppSettings
import uz.dinova.app.ui.PillChip
import uz.dinova.app.ui.ProgressRing
import uz.dinova.app.ui.RescheduleDialog
import uz.dinova.app.ui.SectionHeader
import uz.dinova.app.ui.TaskAction
import uz.dinova.app.ui.TaskCard
import uz.dinova.app.ui.TaskEditorSheet
import uz.dinova.app.ui.TaskHostViewModel
import uz.dinova.app.ui.dinovaViewModel
import uz.dinova.app.ui.priorityColor
import uz.dinova.app.ui.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

// =====================================================================
//  Statistika (Analytics)
// =====================================================================

data class Analytics(
    val todayDone: Int = 0,
    val todayTotal: Int = 0,
    val weekDone: Int = 0,
    val rate30: Float = 0f,
    val missed: Int = 0,
    val streak: Int = 0,
    val totalDone: Int = 0,
    val daily: List<Int> = List(7) { 0 },
    val dailyDays: List<LocalDate> = emptyList(),
    val weekly: List<Float> = List(8) { 0f },
    val weekStarts: List<LocalDate> = emptyList(),
    val monthly: List<Int> = List(6) { 0 },
    val months: List<YearMonth> = emptyList(),
    val heat: List<Int> = emptyList(),
    val focusWeek: Int = 0,
    val byPriority: Map<Priority, Int> = emptyMap(),
)

class AnalyticsViewModel(c: AppContainer) : TaskHostViewModel(c) {
    val data: StateFlow<Analytics> = combine(
        c.taskRepository.observeAll(),
        today,
        settings,
        today.flatMapLatest { t -> c.db.focus().observeRange(t.minusDays(6).toEpochDay(), t.toEpochDay()) },
    ) { tasks, t, st, focus ->
        compute(tasks, t, st.zone, st.weekStartsMonday).copy(focusWeek = focus.sumOf { it.minutes })
    }.stateIn(this, Analytics())

    companion object {
        fun compute(tasks: List<TaskEntity>, today: LocalDate, zone: ZoneId, mondayFirst: Boolean): Analytics {
            val doneByDay: Map<Long, Int> = tasks.filter { it.completed && it.completedAt != null }
                .groupingBy { it.completedAt!!.toLocalDate(zone).toEpochDay() }.eachCount()
            val t = today.toEpochDay()
            val dailyDays = (6 downTo 0).map { today.minusDays(it.toLong()) }
            val daily = dailyDays.map { doneByDay[it.toEpochDay()] ?: 0 }

            val weekStartDow = if (mondayFirst) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
            val thisWeek = today.with(TemporalAdjusters.previousOrSame(weekStartDow))
            val weekStarts = (7 downTo 0).map { thisWeek.minusWeeks(it.toLong()) }
            val weekly = weekStarts.map { ws ->
                val from = ws.toEpochDay()
                val to = minOf(ws.plusDays(6).toEpochDay(), t)
                val inWeek = tasks.filter { it.dateEpochDay in from..to }
                if (inWeek.isEmpty()) 0f else inWeek.count { it.completed }.toFloat() / inWeek.size
            }

            val months = (5 downTo 0).map { YearMonth.from(today).minusMonths(it.toLong()) }
            val monthly = months.map { ym ->
                val from = ym.atDay(1).toEpochDay()
                val to = ym.atEndOfMonth().toEpochDay()
                doneByDay.filterKeys { it in from..to }.values.sum()
            }

            val last30 = tasks.filter { it.dateEpochDay in (t - 29)..t }
            val rate30 = if (last30.isEmpty()) 0f else last30.count { it.completed }.toFloat() / last30.size
            val missed = tasks.count { !it.completed && it.dateEpochDay < t }

            var d = t
            if ((doneByDay[d] ?: 0) == 0) d -= 1
            var streak = 0
            while ((doneByDay[d] ?: 0) > 0) { streak++; d-- }

            val heatStart = thisWeek.minusWeeks(15).toEpochDay()
            val heat = (0 until 16 * 7).map { i ->
                val day = heatStart + i
                if (day > t) 0 else doneByDay[day] ?: 0
            }

            val todayTasks = tasks.filter { it.dateEpochDay == t }
            val byPriority = tasks.filter { it.completed && (it.completedAt?.toLocalDate(zone)?.toEpochDay() ?: 0) >= t - 29 }
                .groupingBy { it.priority }.eachCount()

            return Analytics(
                todayDone = todayTasks.count { it.completed },
                todayTotal = todayTasks.size,
                weekDone = (thisWeek.toEpochDay()..t).sumOf { doneByDay[it] ?: 0 },
                rate30 = rate30,
                missed = missed,
                streak = streak,
                totalDone = tasks.count { it.completed },
                daily = daily,
                dailyDays = dailyDays,
                weekly = weekly,
                weekStarts = weekStarts,
                monthly = monthly,
                months = months,
                heat = heat,
                byPriority = byPriority,
            )
        }
    }
}

@Composable
fun AnalyticsScreen(onBack: () -> Unit) {
    val vm = dinovaViewModel { AnalyticsViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val a by vm.data.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        DnTopBar(s.toolStats, onBack = onBack, subtitle = s.statsSubtitle)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                GlassCard(glow = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(a.rate30, size = 104.dp, stroke = 11.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${(a.rate30 * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, color = c.text)
                                Text(s.days30, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.completionRate, style = MaterialTheme.typography.titleSmall, color = c.text)
                            Spacer(Modifier.height(4.dp))
                            Text(s.completionRateHint, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                s.todayOf(a.todayDone, a.todayTotal),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.text
                            )
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniStat(Icons.Rounded.DoneAll, s.thisWeek, a.weekDone.toString(), c.success, Modifier.weight(1f))
                    MiniStat(Icons.Rounded.ErrorOutline, s.missed, a.missed.toString(), c.error, Modifier.weight(1f))
                    MiniStat(Icons.Rounded.LocalFireDepartment, s.streak, a.streak.toString(), c.warning, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniStat(Icons.Rounded.CheckCircle, s.totalCompleted, a.totalDone.toString(), c.primary, Modifier.weight(1f))
                    MiniStat(Icons.Rounded.Timer, s.focusWeek, s.minutesShort(a.focusWeek), c.accent, Modifier.weight(1f))
                }
            }
            item {
                GlassCard {
                    Text(s.dailyCompleted, style = MaterialTheme.typography.titleSmall, color = c.text)
                    Spacer(Modifier.height(12.dp))
                    BarChart(
                        values = a.daily.map { it.toFloat() },
                        labels = a.dailyDays.map { s.weekdayShort(it.dayOfWeek) },
                        valueLabels = a.daily.map { it.toString() },
                        description = s.dailyCompleted
                    )
                }
            }
            item {
                GlassCard {
                    Text(s.weeklyProgress, style = MaterialTheme.typography.titleSmall, color = c.text)
                    Spacer(Modifier.height(12.dp))
                    BarChart(
                        values = a.weekly.map { it * 100f },
                        labels = a.weekStarts.map { "%02d.%02d".format(it.dayOfMonth, it.monthValue) },
                        valueLabels = a.weekly.map { "${(it * 100).toInt()}%" },
                        description = s.weeklyProgress
                    )
                }
            }
            item {
                GlassCard {
                    Text(s.monthlyProgress, style = MaterialTheme.typography.titleSmall, color = c.text)
                    Spacer(Modifier.height(12.dp))
                    BarChart(
                        values = a.monthly.map { it.toFloat() },
                        labels = a.months.map { s.monthShort(it.monthValue) },
                        valueLabels = a.monthly.map { it.toString() },
                        description = s.monthlyProgress
                    )
                }
            }
            item {
                GlassCard {
                    Text(s.activityHistory, style = MaterialTheme.typography.titleSmall, color = c.text)
                    Text(s.activityHistoryHint, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    Spacer(Modifier.height(12.dp))
                    ActivityHeatmap(a.heat, description = s.activityHistory)
                }
            }
            item {
                GlassCard {
                    Text(s.byPriority, style = MaterialTheme.typography.titleSmall, color = c.text)
                    Spacer(Modifier.height(10.dp))
                    val total = a.byPriority.values.sum().coerceAtLeast(1)
                    Priority.values().reversed().forEach { p ->
                        val n = a.byPriority[p] ?: 0
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 5.dp)) {
                            Text(s.priorityName(p), style = MaterialTheme.typography.bodyMedium, color = c.text, modifier = Modifier.width(90.dp))
                            Box(Modifier.weight(1f)) {
                                GradientProgressBar(n.toFloat() / total, brush = androidx.compose.ui.graphics.SolidColor(priorityColor(p)))
                            }
                            Text(n.toString(), style = MaterialTheme.typography.labelLarge, color = c.textSecondary, modifier = Modifier.padding(start = 10.dp).width(28.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(icon: ImageVector, label: String, value: String, color: Color, modifier: Modifier) {
    val c = Dn.c
    GlassCard(modifier, padding = 12.dp) {
        IconBadge(icon, color, size = 32.dp)
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = c.text, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// =====================================================================
//  Barcha vazifalar
// =====================================================================

enum class TaskFilter { TODAY, UPCOMING, OVERDUE, COMPLETED, ALL }

class TasksViewModel(c: AppContainer) : TaskHostViewModel(c) {
    val filter = MutableStateFlow(TaskFilter.TODAY)
    val query = MutableStateFlow("")
    val list: StateFlow<List<TaskEntity>> = combine(c.taskRepository.observeAll(), filter, query, today) { all, f, q, t ->
        val td = t.toEpochDay()
        val filtered = when (f) {
            TaskFilter.TODAY -> all.filter { it.dateEpochDay == td }
            TaskFilter.UPCOMING -> all.filter { it.dateEpochDay > td && !it.completed }
            TaskFilter.OVERDUE -> all.filter { it.dateEpochDay < td && !it.completed }
            TaskFilter.COMPLETED -> all.filter { it.completed }
            TaskFilter.ALL -> all
        }.filter { q.isBlank() || it.title.contains(q, true) || it.description.contains(q, true) }
        when (f) {
            TaskFilter.COMPLETED -> filtered.sortedByDescending { it.completedAt ?: 0 }
            TaskFilter.TODAY -> uz.dinova.app.data.TaskRepository.sortTasks(filtered)
            else -> filtered.sortedWith(compareBy<TaskEntity> { it.dateEpochDay }.thenBy { it.timeMinutes ?: Int.MAX_VALUE })
        }
    }.stateIn(this, emptyList())
}

@Composable
fun AllTasksScreen(onBack: () -> Unit) {
    val vm = dinovaViewModel { TasksViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val list by vm.list.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    var editorOpen by remember { mutableStateOf(false) }
    var editorFor by remember { mutableStateOf<TaskEntity?>(null) }
    var rescheduleFor by remember { mutableStateOf<TaskEntity?>(null) }
    var deleteFor by remember { mutableStateOf<TaskEntity?>(null) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            DnTopBar(s.allTasks, onBack = onBack, subtitle = s.tasksCount(list.size))
            DnTextField(query, { vm.query.value = it }, s.search, leadingIcon = Icons.Rounded.Search, modifier = Modifier.padding(horizontal = 16.dp))
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskFilter.values().forEach { f ->
                    PillChip(s.taskFilterName(f.name), filter == f, { vm.filter.value = f })
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (list.isEmpty()) item { EmptyState(Icons.Rounded.DoneAll, s.nothingHere, s.nothingHereHint) }
                items(list, key = { it.id }) { t ->
                    TaskCard(
                        task = t,
                        today = today,
                        showDate = filter != TaskFilter.TODAY,
                        onToggle = { vm.toggle(t) },
                        onClick = { editorFor = t; editorOpen = true },
                        onAction = { act ->
                            when (act) {
                                TaskAction.EDIT -> { editorFor = t; editorOpen = true }
                                TaskAction.POSTPONE_HOUR -> vm.postponeHour(t)
                                TaskAction.TOMORROW -> vm.moveTomorrow(t)
                                TaskAction.MOVE -> rescheduleFor = t
                                TaskAction.DELETE -> deleteFor = t
                            }
                        },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
        FloatingActionButton(
            onClick = { editorFor = null; editorOpen = true },
            containerColor = c.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) { Icon(Icons.Rounded.Add, contentDescription = s.newTask) }
    }

    if (editorOpen) {
        TaskEditorSheet(editorFor, today, onDismiss = { editorOpen = false }, onSave = { vm.save(it) }, onDelete = { vm.delete(it) })
    }
    rescheduleFor?.let { t -> RescheduleDialog(t, onDismiss = { rescheduleFor = null }) { d, tm -> vm.moveTo(t, d, tm) } }
    deleteFor?.let { t ->
        ConfirmDialog(s.deleteTaskTitle, s.deleteTaskText, s.delete, onConfirm = { vm.delete(t) }, onDismiss = { deleteFor = null }, destructive = true)
    }
}

// =====================================================================
//  Bildirishnomalar markazi
// =====================================================================

class NotificationsViewModel(private val c: AppContainer) : ViewModel() {
    val logs: StateFlow<List<NotificationLogEntity>> = c.db.notifications().observeRecent().stateIn(this, emptyList())
    val upcoming: StateFlow<List<TaskEntity>> =
        minuteTicker().flatMapLatest { c.taskRepository.observeUpcoming(it, 10) }.stateIn(this, emptyList())

    fun markAllRead() = viewModelScope.launch { c.db.notifications().markAllRead() }
    fun clear() = viewModelScope.launch { c.db.notifications().clear() }
}

@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    val vm = dinovaViewModel { NotificationsViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    val logs by vm.logs.collectAsStateWithLifecycle()
    val upcoming by vm.upcoming.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    val today = LocalDate.now(settings.zone)

    LaunchedEffect(Unit) {
        delay(1200)
        vm.markAllRead()
    }

    Column(Modifier.fillMaxSize()) {
        DnTopBar(s.notifications, onBack = onBack) {
            if (logs.isNotEmpty()) {
                IconButton(onClick = { confirmClear = true }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = s.clearAll, tint = c.textSecondary)
                }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item { SectionHeader(s.upcomingReminders) }
            if (upcoming.isEmpty()) {
                item { Text(s.noUpcoming, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary) }
            }
            items(upcoming, key = { "u" + it.id }) { t ->
                val at = t.remindAt ?: 0L
                GlassCard(padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.NotificationsActive, c.accent, size = 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.title, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                s.relativeDay(at.toLocalDate(settings.zone), today) + " · " + Fmt.time(at.toLocalTime(settings.zone), settings.use24h),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                    }
                }
            }
            item { SectionHeader(s.history) }
            if (logs.isEmpty()) {
                item { EmptyState(Icons.Rounded.NotificationsNone, s.noNotifications, s.noNotificationsHint) }
            }
            items(logs, key = { "l" + it.id }) { l ->
                val (icon, color) = when (l.type) {
                    NotifType.TASK -> Icons.Rounded.Notifications to c.primary
                    NotifType.ALARM -> Icons.Rounded.Alarm to c.warning
                    NotifType.WATER -> Icons.Rounded.LocalDrink to c.accent
                    NotifType.DATE -> Icons.Rounded.Cake to c.error
                    NotifType.FOCUS -> Icons.Rounded.Timer to c.success
                    else -> Icons.Rounded.WbSunny to c.textSecondary
                }
                GlassCard(padding = 12.dp) {
                    Row(verticalAlignment = Alignment.Top) {
                        IconBadge(icon, color, size = 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    l.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.text,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (l.read) FontWeight.Medium else FontWeight.Bold
                                )
                                Text(
                                    s.relativeDay(l.at.toLocalDate(settings.zone), today) + " " + Fmt.time(l.at.toLocalTime(settings.zone), settings.use24h),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textMuted
                                )
                            }
                            if (l.text.isNotBlank()) Text(l.text, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
    if (confirmClear) {
        ConfirmDialog(s.clearAll, s.clearNotificationsText, s.clearAll, onConfirm = { vm.clear() }, onDismiss = { confirmClear = false }, destructive = true)
    }
}
