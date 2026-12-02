package uz.dinova.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import uz.dinova.app.AppContainer
import uz.dinova.app.core.Days
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.data.TaskEntity
import uz.dinova.app.ui.ConfirmDialog
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.DnTextField
import uz.dinova.app.ui.DnTopBar
import uz.dinova.app.ui.Dot
import uz.dinova.app.ui.EmptyState
import uz.dinova.app.ui.GlassCard
import uz.dinova.app.ui.LocalAppSettings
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
import java.time.temporal.TemporalAdjusters

class CalendarViewModel(c: AppContainer) : TaskHostViewModel(c) {
    val month = MutableStateFlow(YearMonth.now(java.time.ZoneId.of("Asia/Tashkent")))
    val selected = MutableStateFlow<LocalDate?>(null)

    /** Oy to'ri: 6 hafta (42 kun) */
    val grid: StateFlow<List<LocalDate>> = combine(month, settings) { m, st ->
        val first = m.atDay(1)
        val startDow = if (st.weekStartsMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val start = first.with(TemporalAdjusters.previousOrSame(startDow))
        (0 until 42).map { start.plusDays(it.toLong()) }
    }.stateIn(this, emptyList())

    val monthTasks: StateFlow<Map<Long, List<TaskEntity>>> = grid.flatMapLatest { days ->
        if (days.isEmpty()) kotlinx.coroutines.flow.flowOf(emptyMap())
        else c.taskRepository.observeRange(days.first(), days.last()).map { l -> l.groupBy { it.dateEpochDay } }
    }.stateIn(this, emptyMap())

    val dayTasks: StateFlow<List<TaskEntity>> = combine(selected, today) { sel, t -> sel ?: t }
        .flatMapLatest { c.taskRepository.observeDay(it) }
        .stateIn(this, emptyList())

    fun prev() { month.value = month.value.minusMonths(1) }
    fun next() { month.value = month.value.plusMonths(1) }
    fun goToday() {
        val t = today.value
        month.value = YearMonth.from(t)
        selected.value = t
    }
    fun select(d: LocalDate) {
        selected.value = d
        if (YearMonth.from(d) != month.value) month.value = YearMonth.from(d)
    }
}

@Composable
fun CalendarScreen() {
    val vm = dinovaViewModel { CalendarViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    val month by vm.month.collectAsStateWithLifecycle()
    val grid by vm.grid.collectAsStateWithLifecycle()
    val monthTasks by vm.monthTasks.collectAsStateWithLifecycle()
    val dayTasks by vm.dayTasks.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val selectedRaw by vm.selected.collectAsStateWithLifecycle()
    val selected = selectedRaw ?: today

    var editorOpen by remember { mutableStateOf(false) }
    var editorFor by remember { mutableStateOf<TaskEntity?>(null) }
    var rescheduleFor by remember { mutableStateOf<TaskEntity?>(null) }
    var deleteFor by remember { mutableStateOf<TaskEntity?>(null) }
    var quick by rememberSaveable { mutableStateOf("") }
    var forward by remember { mutableStateOf(true) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                DnTopBar(title = s.calendar, subtitle = s.calendarSubtitle) {
                    IconButton(onClick = { vm.goToday() }) {
                        Icon(Icons.Rounded.Today, contentDescription = s.today, tint = c.primary)
                    }
                }
            }
            item {
                GlassCard(padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { forward = false; vm.prev() }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = s.previousMonth, tint = c.text)
                        }
                        Text(
                            s.monthYear(month.monthValue, month.year),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.text,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        IconButton(onClick = { forward = true; vm.next() }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = s.nextMonth, tint = c.text)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Days.ordered(settings.weekStartsMonday).forEach { d ->
                            Text(
                                s.weekdayShort(d),
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY) c.primary else c.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    var drag by remember { mutableFloatStateOf(0f) }
                    AnimatedContent(
                        targetState = grid,
                        transitionSpec = {
                            val dir = if (forward) 1 else -1
                            (slideInHorizontally { it * dir / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir / 3 } + fadeOut())
                        },
                        label = "month",
                        modifier = Modifier.pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (drag > 120f) { forward = false; vm.prev() } else if (drag < -120f) { forward = true; vm.next() }
                                    drag = 0f
                                },
                                onDragCancel = { drag = 0f },
                                onHorizontalDrag = { _, amount -> drag += amount }
                            )
                        }
                    ) { days ->
                        val shownMonth = days.getOrNull(15)?.monthValue ?: month.monthValue
                        Column {
                            days.chunked(7).forEach { week ->
                                Row(Modifier.fillMaxWidth()) {
                                    week.forEach { d ->
                                        DayCell(
                                            date = d,
                                            inMonth = d.monthValue == shownMonth,
                                            isToday = d == today,
                                            isSelected = d == selected,
                                            tasks = monthTasks[d.toEpochDay()].orEmpty(),
                                            modifier = Modifier.weight(1f),
                                            onClick = { vm.select(d) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    s.weekdayDate(selected) + " · " + s.tasksCount(dayTasks.size)
                )
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DnTextField(
                        value = quick,
                        onValueChange = { quick = it },
                        label = s.quickTaskFor(s.shortDate(selected)),
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { vm.quickAdd(quick, selected); quick = "" }),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.primary)
                            .clickable { vm.quickAdd(quick, selected); quick = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = s.add, tint = Color.White)
                    }
                }
            }
            if (dayTasks.isEmpty()) {
                item { GlassCard { EmptyState(Icons.Rounded.EventAvailable, s.dayIsFree, s.dayIsFreeHint) } }
            } else {
                items(dayTasks, key = { it.id }) { t ->
                    TaskCard(
                        task = t,
                        today = today,
                        onToggle = { vm.toggle(t) },
                        onClick = { editorFor = t; editorOpen = true },
                        onAction = { a ->
                            when (a) {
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
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 24.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = s.newTask)
        }
    }

    if (editorOpen) {
        TaskEditorSheet(
            initial = editorFor,
            presetDate = selected,
            onDismiss = { editorOpen = false },
            onSave = { vm.save(it) },
            onDelete = { vm.delete(it) }
        )
    }
    rescheduleFor?.let { t ->
        RescheduleDialog(t, onDismiss = { rescheduleFor = null }) { d, tm -> vm.moveTo(t, d, tm) }
    }
    deleteFor?.let { t ->
        ConfirmDialog(s.deleteTaskTitle, s.deleteTaskText, s.delete, onConfirm = { vm.delete(t) }, onDismiss = { deleteFor = null }, destructive = true)
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    tasks: List<TaskEntity>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val c = Dn.c
    val s = LocalStrings.current
    val shape = RoundedCornerShape(14.dp)
    val pending = tasks.filter { !it.completed }
    Column(
        modifier
            .aspectRatio(0.86f)
            .padding(2.dp)
            .clip(shape)
            .then(
                when {
                    isSelected -> Modifier.background(c.primary).border(1.dp, c.accent.copy(alpha = 0.6f), shape)
                    isToday -> Modifier.border(1.5.dp, c.primary, shape)
                    else -> Modifier
                }
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = s.longDate(date) + ", " + s.tasksCount(tasks.size) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isSelected -> Color.White
                !inMonth -> c.textMuted.copy(alpha = 0.5f)
                isToday -> c.primary
                else -> c.text
            }
        )
        Spacer(Modifier.height(3.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(6.dp)) {
            val dots = pending.sortedByDescending { it.priority.ordinal }.take(3)
            dots.forEach { t ->
                Dot(if (isSelected) Color.White else priorityColor(t.priority), 5.dp)
            }
            if (dots.isEmpty() && tasks.isNotEmpty()) {
                Dot(if (isSelected) Color.White.copy(alpha = 0.7f) else c.success.copy(alpha = 0.7f), 5.dp)
            }
        }
    }
}
