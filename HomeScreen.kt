package uz.dinova.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import uz.dinova.app.AppContainer
import uz.dinova.app.core.Fmt
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.core.minuteTicker
import uz.dinova.app.core.toLocalDate
import uz.dinova.app.core.toLocalTime
import uz.dinova.app.data.CurrencyRateEntity
import uz.dinova.app.data.TaskEntity
import uz.dinova.app.data.WeatherData
import uz.dinova.app.ui.DnTextField
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.DinovaWordmark
import uz.dinova.app.ui.EmptyState
import uz.dinova.app.ui.GlassCard
import uz.dinova.app.ui.GradientProgressBar
import uz.dinova.app.ui.IconBadge
import uz.dinova.app.ui.LocalAppSettings
import uz.dinova.app.ui.LocalAppContainer
import uz.dinova.app.ui.ProgressRing
import uz.dinova.app.ui.RescheduleDialog
import uz.dinova.app.ui.SectionHeader
import uz.dinova.app.ui.TaskAction
import uz.dinova.app.ui.TaskCard
import uz.dinova.app.ui.TaskEditorSheet
import uz.dinova.app.ui.TaskHostViewModel
import uz.dinova.app.ui.ConfirmDialog
import uz.dinova.app.ui.dinovaViewModel
import uz.dinova.app.ui.stateIn
import uz.dinova.app.ui.weatherIcon
import java.time.ZonedDateTime

class HomeViewModel(c: AppContainer) : TaskHostViewModel(c) {
    val tasks: StateFlow<List<TaskEntity>> =
        today.flatMapLatest { c.taskRepository.observeDay(it) }.stateIn(this, emptyList())

    val upcoming: StateFlow<List<TaskEntity>> =
        minuteTicker().flatMapLatest { c.taskRepository.observeUpcoming(it, 4) }.stateIn(this, emptyList())

    val overdue: StateFlow<Int> = today.flatMapLatest { t ->
        c.taskRepository.observeAll().map { l -> l.count { !it.completed && it.dateEpochDay < t.toEpochDay() } }
    }.stateIn(this, 0)

    val weather: StateFlow<WeatherData?> = c.weatherRepository.data

    val unread: StateFlow<Int> = c.db.notifications().observeUnreadCount().stateIn(this, 0)

    val usd: StateFlow<CurrencyRateEntity?> =
        c.currencyRepository.observeLatest().map { l -> l.firstOrNull { it.code == "USD" } }.stateIn(this, null)

    init {
        viewModelScope.launch {
            val st = c.settings.current()
            val w = c.weatherRepository.data.value
            val stale = w == null || System.currentTimeMillis() - w.fetchedAt > 30 * 60_000L ||
                w.city != st.cityName || w.lat != st.cityLat
            if (stale) c.weatherRepository.refresh(st.cityName, st.cityLat, st.cityLon)
        }
        viewModelScope.launch { c.currencyRepository.refresh() }
    }
}

@Composable
fun HomeScreen(
    onOpenNotifications: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenSettings: () -> Unit,
    openTaskId: Long?,
    onOpenTaskConsumed: () -> Unit,
) {
    val vm = dinovaViewModel { HomeViewModel(it) }
    val container = LocalAppContainer.current
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val upcoming by vm.upcoming.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val weather by vm.weather.collectAsStateWithLifecycle()
    val unread by vm.unread.collectAsStateWithLifecycle()
    val overdue by vm.overdue.collectAsStateWithLifecycle()
    val usd by vm.usd.collectAsStateWithLifecycle()

    var editorFor by remember { mutableStateOf<TaskEntity?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var rescheduleFor by remember { mutableStateOf<TaskEntity?>(null) }
    var deleteFor by remember { mutableStateOf<TaskEntity?>(null) }
    var quick by rememberSaveable { mutableStateOf("") }

    // Bildirishnomadan vazifani ochish
    LaunchedEffect(openTaskId) {
        if (openTaskId != null) {
            val t = container.taskRepository.get(openTaskId)
            if (t != null) { editorFor = t; editorOpen = true }
            onOpenTaskConsumed()
        }
    }

    val now by produceState(ZonedDateTime.now(settings.zone), settings.zone) {
        while (true) {
            value = ZonedDateTime.now(settings.zone)
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }

    val done = tasks.count { it.completed }
    val total = tasks.size
    val remaining = total - done
    val progress = if (total == 0) 0f else done.toFloat() / total

    fun handle(task: TaskEntity, action: TaskAction) {
        when (action) {
            TaskAction.EDIT -> { editorFor = task; editorOpen = true }
            TaskAction.POSTPONE_HOUR -> vm.postponeHour(task)
            TaskAction.TOMORROW -> vm.moveTomorrow(task)
            TaskAction.MOVE -> rescheduleFor = task
            TaskAction.DELETE -> deleteFor = task
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- Sarlavha ----
            item {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DinovaWordmark()
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onOpenNotifications) {
                        BadgedBox(badge = {
                            if (unread > 0) Badge(containerColor = c.red) { Text(if (unread > 9) "9+" else unread.toString()) }
                        }) {
                            Icon(
                                if (unread > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                                contentDescription = s.notifications,
                                tint = c.text
                            )
                        }
                    }
                    Box(
                        Modifier
                            .padding(start = 4.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(c.gradient)
                            .clickable(onClickLabel = s.settings, onClick = onOpenSettings)
                            .semantics { contentDescription = s.settings },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            (settings.userName.trim().firstOrNull()?.uppercaseChar() ?: 'D').toString(),
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            // ---- Salomlashish + jonli soat ----
            item {
                GlassCard(glow = true, padding = 20.dp) {
                    Text(
                        s.greeting(now.hour, settings.userName),
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textSecondary
                    )
                    Text(
                        s.weekdayDate(now.toLocalDate()),
                        style = MaterialTheme.typography.headlineSmall,
                        color = c.text
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        Fmt.time(now.toLocalTime(), settings.use24h, seconds = true),
                        style = MaterialTheme.typography.displayMedium.copy(brush = Brush.linearGradient(listOf(c.purple, c.blue, c.green))),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.green, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        val next = tasks.firstOrNull { !it.completed && it.timeMinutes != null }
                        Text(
                            s.assistantSummary(
                                total = total,
                                done = done,
                                nextTitle = next?.title,
                                nextTime = next?.timeMinutes?.let { Fmt.time(it, settings.use24h) },
                                overdue = overdue
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text
                        )
                    }
                }
            }

            // ---- Progress ----
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(progress, size = 92.dp, stroke = 10.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, color = c.text)
                                Text(s.productivity, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.todayProgress, style = MaterialTheme.typography.titleSmall, color = c.text)
                            Spacer(Modifier.height(10.dp))
                            Row {
                                Stat(s.total, total.toString(), c.blue, Modifier.weight(1f))
                                Stat(s.completed, done.toString(), c.green, Modifier.weight(1f))
                                Stat(s.remaining, remaining.toString(), c.amber, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            GradientProgressBar(progress)
                        }
                    }
                }
            }

            // ---- Ob-havo + valyuta ----
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassCard(Modifier.weight(1.35f), onClick = onOpenWeather) {
                        val w = weather
                        if (w == null) {
                            Text(s.weather, style = MaterialTheme.typography.titleSmall, color = c.text)
                            Text(s.loading, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(weatherIcon(w.current.code, w.current.isDay), c.amber, size = 40.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(Fmt.temp(w.current.temp), style = MaterialTheme.typography.headlineMedium, color = c.text)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(s.weatherDesc(w.current.code), style = MaterialTheme.typography.bodyMedium, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${w.city} · ${s.feelsLike} ${Fmt.temp(w.current.feelsLike)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    GlassCard(Modifier.weight(1f)) {
                        Text("USD", style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
                        val r = usd
                        if (r == null) {
                            Text("—", style = MaterialTheme.typography.titleLarge, color = c.text)
                        } else {
                            Text(Fmt.money(r.rate, 0), style = MaterialTheme.typography.titleLarge, color = c.text, maxLines = 1)
                            Text(s.sum, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            Text(
                                Fmt.signed(r.diff),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (r.diff >= 0) c.green else c.red
                            )
                        }
                    }
                }
            }

            // ---- Tezkor vazifa ----
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DnTextField(
                        value = quick,
                        onValueChange = { quick = it },
                        label = s.quickTaskHint,
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { vm.quickAdd(quick, today); quick = "" }),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.gradient)
                            .clickable { vm.quickAdd(quick, today); quick = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = s.add, tint = Color.White)
                    }
                }
            }

            // ---- Bugungi vazifalar ----
            item { SectionHeader(s.todayTasks, action = s.seeAll, onAction = onOpenTasks) }
            if (tasks.isEmpty()) {
                item {
                    GlassCard { EmptyState(Icons.Rounded.DoneAll, s.noTasksToday, s.noTasksTodayHint) }
                }
            } else {
                items(tasks, key = { it.id }) { t ->
                    TaskCard(
                        task = t,
                        today = today,
                        onToggle = { vm.toggle(t) },
                        onClick = { editorFor = t; editorOpen = true },
                        onAction = { handle(t, it) },
                        modifier = Modifier.animateItem()
                    )
                }
            }

            // ---- Yaqin eslatmalar ----
            item { SectionHeader(s.upcomingReminders) }
            item {
                GlassCard(Modifier.animateContentSize()) {
                    if (upcoming.isEmpty()) {
                        Text(s.noUpcoming, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    } else {
                        upcoming.forEachIndexed { i, t ->
                            val at = t.remindAt ?: 0L
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(Icons.Rounded.NotificationsActive, c.blue, size = 34.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        s.relativeDay(at.toLocalDate(settings.zone), today) + " · " +
                                            Fmt.time(at.toLocalTime(settings.zone), settings.use24h),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                            }
                            if (i < upcoming.lastIndex) Spacer(Modifier.height(2.dp))
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editorFor = null; editorOpen = true },
            containerColor = c.purple,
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
            presetDate = today,
            onDismiss = { editorOpen = false },
            onSave = { vm.save(it) },
            onDelete = { vm.delete(it) }
        )
    }
    rescheduleFor?.let { t ->
        RescheduleDialog(t, onDismiss = { rescheduleFor = null }) { d, tm -> vm.moveTo(t, d, tm) }
    }
    deleteFor?.let { t ->
        ConfirmDialog(
            title = s.deleteTaskTitle,
            text = s.deleteTaskText,
            confirm = s.delete,
            destructive = true,
            onConfirm = { vm.delete(t) },
            onDismiss = { deleteFor = null }
        )
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Dn.c.textSecondary, maxLines = 1)
    }
}
