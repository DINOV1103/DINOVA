package uz.dinova.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import uz.dinova.app.AppContainer
import uz.dinova.app.core.Fmt
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.core.minuteTicker
import uz.dinova.app.core.toLocalDate
import uz.dinova.app.core.toLocalTime
import uz.dinova.app.data.ClockMode
import uz.dinova.app.data.CurrencyRateEntity
import uz.dinova.app.data.TaskEntity
import uz.dinova.app.data.WeatherData
import uz.dinova.app.data.changePercent
import uz.dinova.app.ui.ConfirmDialog
import uz.dinova.app.ui.DinovaClock
import uz.dinova.app.ui.DinovaWordmark
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.DnTextField
import uz.dinova.app.ui.EmptyState
import uz.dinova.app.ui.GlassCard
import uz.dinova.app.ui.HudCard
import uz.dinova.app.ui.HudLabel
import uz.dinova.app.ui.IconBadge
import uz.dinova.app.ui.LocalAppContainer
import uz.dinova.app.ui.LocalAppSettings
import uz.dinova.app.ui.ProgressRing
import uz.dinova.app.ui.RescheduleDialog
import uz.dinova.app.ui.SectionHeader
import uz.dinova.app.ui.TABULAR
import uz.dinova.app.ui.TaskAction
import uz.dinova.app.ui.TaskCard
import uz.dinova.app.ui.TaskEditorSheet
import uz.dinova.app.ui.TaskHostViewModel
import uz.dinova.app.ui.dinovaViewModel
import uz.dinova.app.ui.rememberClockTime
import uz.dinova.app.ui.stateIn
import uz.dinova.app.ui.weatherIcon
import uz.dinova.app.ui.weatherTint
import uz.dinova.app.ui.zoneLabel
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class HomeViewModel(c: AppContainer) : TaskHostViewModel(c) {
    val tasks: StateFlow<List<TaskEntity>> =
        today.flatMapLatest { c.taskRepository.observeDay(it) }.stateIn(this, emptyList())

    val upcoming: StateFlow<List<TaskEntity>> =
        minuteTicker().flatMapLatest { c.taskRepository.observeUpcoming(it, 4) }.stateIn(this, emptyList())

    val overdue: StateFlow<Int> = today.flatMapLatest { t ->
        c.taskRepository.observeAll().map { l -> l.count { !it.completed && it.dateEpochDay < t.toEpochDay() } }
    }.stateIn(this, 0)

    /** Eng yaqin, hali boshlanmagan vaqtli vazifa (bugun yoki keyin). */
    val nextTask: StateFlow<TaskEntity?> = combine(c.taskRepository.observeAll(), minuteTicker(), settings) { all, _, st ->
        val now = ZonedDateTime.now(st.zone)
        all.asSequence()
            .filter { !it.completed && it.timeMinutes != null }
            .map { it to taskMoment(it, st.zone) }
            .filter { (_, at) -> !at.isBefore(now.withSecond(0).withNano(0)) }
            .minByOrNull { (_, at) -> at }
            ?.first
    }.stateIn(this, null)

    val weather: StateFlow<WeatherData?> = c.weatherRepository.data
    val weatherLoading = kotlinx.coroutines.flow.MutableStateFlow(false)

    val unread: StateFlow<Int> = c.db.notifications().observeUnreadCount().stateIn(this, 0)

    val usd: StateFlow<CurrencyRateEntity?> =
        c.currencyRepository.observeLatest().map { l -> l.firstOrNull { it.code == "USD" } }.stateIn(this, null)

    /** Tarmoq beqaror bo'lsa 3 marta urinadi (3 s, 10 s oraliq bilan). */
    fun refreshWeather() = viewModelScope.launch {
        if (weatherLoading.value) return@launch
        weatherLoading.value = true
        val st = c.settings.current()
        for (attempt in 0 until 3) {
            if (c.weatherRepository.refresh(st.cityName, st.cityLat, st.cityLon).isSuccess) break
            kotlinx.coroutines.delay(if (attempt == 0) 3_000L else 10_000L)
        }
        weatherLoading.value = false
    }

    fun cycleClockMode() = viewModelScope.launch {
        c.settings.update {
            val all = ClockMode.values()
            it.copy(clockMode = all[(it.clockMode.ordinal + 1) % all.size])
        }
    }

    init {
        viewModelScope.launch {
            val st = c.settings.current()
            val w = c.weatherRepository.data.value
            val stale = w == null || System.currentTimeMillis() - w.fetchedAt > 30 * 60_000L ||
                w.city != st.cityName || w.lat != st.cityLat
            if (stale) refreshWeather()
        }
        viewModelScope.launch { c.currencyRepository.refresh() }
    }

    companion object {
        fun taskMoment(t: TaskEntity, zone: ZoneId): ZonedDateTime {
            val m = t.timeMinutes ?: 0
            return LocalDate.ofEpochDay(t.dateEpochDay).atTime(m / 60, m % 60).atZone(zone)
        }
    }
}

@Composable
fun HomeScreen(
    onOpenNotifications: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenCurrency: () -> Unit,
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
    val nextTask by vm.nextTask.collectAsStateWithLifecycle()
    val weatherLoading by vm.weatherLoading.collectAsStateWithLifecycle()

    // Soniyalik vaqt: faqat soat va hisoblagich o'qiydi — butun ekran har soniyada qayta chizilmaydi
    val nowState = rememberClockTime(settings.zone)

    var editorFor by remember { mutableStateOf<TaskEntity?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var rescheduleFor by remember { mutableStateOf<TaskEntity?>(null) }
    var deleteFor by remember { mutableStateOf<TaskEntity?>(null) }
    var quick by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(openTaskId) {
        if (openTaskId != null) {
            val t = container.taskRepository.get(openTaskId)
            if (t != null) { editorFor = t; editorOpen = true }
            onOpenTaskConsumed()
        }
    }

    val done = tasks.count { it.completed }
    val total = tasks.size
    val progress = if (total == 0) 0f else done.toFloat() / total
    val timeline = remember(tasks) { tasks.sortedWith(compareBy<TaskEntity> { it.timeMinutes ?: Int.MAX_VALUE }.thenBy { it.createdAt }) }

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- Minimal sarlavha ----
            item {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DinovaWordmark(logoSize = 30.dp)
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.primary)
                            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)))
                            .clickable(onClickLabel = s.newTask) { editorFor = null; editorOpen = true }
                            .semantics { contentDescription = s.newTask },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = onOpenNotifications) {
                        BadgedBox(badge = {
                            if (unread > 0) Badge(containerColor = c.accent, contentColor = Color(0xFF00131A)) {
                                Text(if (unread > 9) "9+" else unread.toString())
                            }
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
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(c.elevated)
                            .border(1.dp, c.accent.copy(alpha = 0.5f), CircleShape)
                            .clickable(onClickLabel = s.settings, onClick = onOpenSettings)
                            .semantics { contentDescription = s.settings },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            (settings.userName.trim().firstOrNull()?.uppercaseChar() ?: 'D').toString(),
                            color = c.text,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ---- Salom + aqlli xulosa ----
            item {
                Greeting(nowState, settings.userName) {
                    val next = timeline.firstOrNull { !it.completed && it.timeMinutes != null }
                    s.assistantSummary(
                        total = total, done = done, nextTitle = next?.title,
                        nextTime = next?.timeMinutes?.let { Fmt.time(it, settings.use24h) }, overdue = overdue
                    )
                }
            }

            // ---- Imzo soat ----
            item {
                HudCard(padding = 18.dp) {
                    ClockBlock(nowState, settings.clockMode, settings.use24h, settings.zone) { vm.cycleClockMode() }
                }
            }

            // ---- Bento: progress + keyingi vazifa ----
            item {
                Row(Modifier.fillMaxWidth().height(184.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassCard(Modifier.weight(1f).fillMaxHeight(), padding = 14.dp) {
                        Text(s.productivity.uppercase(), style = HudLabel, color = c.textSecondary, maxLines = 1)
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            ProgressRing(progress, size = 92.dp, stroke = 8.dp) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "${(progress * 100).toInt()}%",
                                        style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR, color = c.text)
                                    )
                                    Text("$done/$total", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MiniStat(s.completed, done.toString(), c.success)
                            MiniStat(s.remaining, (total - done).toString(), c.warning)
                        }
                    }
                    NextTaskCard(
                        task = nextTask,
                        nowState = nowState,
                        today = today,
                        modifier = Modifier.weight(1.25f).fillMaxHeight(),
                        onClick = { t -> editorFor = t; editorOpen = true }
                    )
                }
            }

            // ---- Bento: ob-havo + valyuta ----
            item {
                Row(Modifier.fillMaxWidth().height(132.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WeatherTile(
                        weather, weatherLoading, Modifier.weight(1.25f).fillMaxHeight(),
                        onClick = { if (weather == null) vm.refreshWeather() else onOpenWeather() }
                    )
                    CurrencyTile(usd, Modifier.weight(1f).fillMaxHeight(), onOpenCurrency)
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
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.primary)
                            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)))
                            .clickable { vm.quickAdd(quick, today); quick = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = s.add, tint = Color.White)
                    }
                }
            }

            // ---- Bugungi reja (timeline) ----
            item { SectionHeader(s.todayTimeline, action = s.seeAll, onAction = onOpenTasks) }
            if (timeline.isEmpty()) {
                item { GlassCard { EmptyState(Icons.Rounded.DoneAll, s.noTasksToday, s.noTasksTodayHint) } }
            } else {
                items(timeline, key = { it.id }) { t ->
                    TimelineRow(
                        task = t,
                        isLast = t.id == timeline.last().id,
                        isNext = t.id == nextTask?.id,
                        today = today,
                        modifier = Modifier.animateItem()
                    ) {
                        TaskCard(
                            task = t,
                            today = today,
                            onToggle = { vm.toggle(t) },
                            onClick = { editorFor = t; editorOpen = true },
                            onAction = { handle(t, it) },
                        )
                    }
                }
            }

            // ---- Yaqin eslatmalar ----
            item { SectionHeader(s.upcomingReminders) }
            item {
                GlassCard(Modifier.animateContentSize(), padding = 12.dp) {
                    if (upcoming.isEmpty()) {
                        Text(s.noUpcoming, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.padding(4.dp))
                    } else {
                        upcoming.forEach { t ->
                            val at = t.remindAt ?: 0L
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(Icons.Rounded.NotificationsActive, c.accent, size = 34.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        s.relativeDay(at.toLocalDate(settings.zone), today),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                                Text(
                                    Fmt.time(at.toLocalTime(settings.zone), settings.use24h),
                                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR, color = c.accent)
                                )
                            }
                        }
                    }
                }
            }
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

// ---------------------------------------------------------------------
//  Bo'laklar
// ---------------------------------------------------------------------

@Composable
private fun Greeting(nowState: State<ZonedDateTime>, name: String, summary: () -> String) {
    val c = Dn.c
    val s = LocalStrings.current
    // Faqat soat o'zgarganda qayta kompozitsiya
    val hour by remember(nowState) { derivedStateOf { nowState.value.hour } }
    Column(Modifier.padding(top = 4.dp)) {
        Text(s.greeting(hour, name), style = MaterialTheme.typography.headlineSmall, color = c.text)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp).padding(top = 2.dp))
            Spacer(Modifier.width(6.dp))
            Text(summary(), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
        }
    }
}

@Composable
private fun ClockBlock(nowState: State<ZonedDateTime>, mode: ClockMode, is24: Boolean, zone: ZoneId, onCycle: () -> Unit) {
    val s = LocalStrings.current
    val now = nowState.value
    DinovaClock(
        now = now,
        mode = mode,
        is24 = is24,
        dateText = s.weekdayDate(now.toLocalDate()) + ", " + now.year,
        zoneText = zoneLabel(zone, now),
        description = s.clockStyle + " — " + s.clockModeName(mode),
        maxDial = 248.dp,
        onCycleMode = onCycle,
    )
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    val c = Dn.c
    Column {
        Text(value, style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR, color = color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.textSecondary, maxLines = 1)
    }
}

@Composable
private fun NextTaskCard(
    task: TaskEntity?,
    nowState: State<ZonedDateTime>,
    today: LocalDate,
    modifier: Modifier,
    onClick: (TaskEntity) -> Unit,
) {
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    HudCard(modifier, onClick = task?.let { { onClick(it) } }, padding = 14.dp) {
        Text(s.nextTask.uppercase(), style = HudLabel, color = c.accent, maxLines = 1)
        Spacer(Modifier.height(8.dp))
        if (task == null) {
            Spacer(Modifier.weight(1f))
            Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(6.dp))
            Text(s.noNextTask, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 2)
            Text(s.noNextTaskHint, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
        } else {
            Text(task.title, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val date = LocalDate.ofEpochDay(task.dateEpochDay)
            Text(
                s.relativeDay(date, today) + " · " + Fmt.time(task.timeMinutes ?: 0, settings.use24h),
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                maxLines = 1
            )
            Spacer(Modifier.weight(1f))
            Text(s.startsIn.uppercase(), style = HudLabel, color = c.textMuted, maxLines = 1)
            Countdown(task, nowState)
        }
    }
}

@Composable
private fun Countdown(task: TaskEntity, nowState: State<ZonedDateTime>) {
    val c = Dn.c
    val s = LocalStrings.current
    val now = nowState.value
    val target = HomeViewModel.taskMoment(task, now.zone)
    val secs = Duration.between(now, target).seconds.coerceAtLeast(0)
    val text = if (secs == 0L) s.now else {
        val h = secs / 3600
        val m = (secs % 3600) / 60
        val sec = secs % 60
        "%02d:%02d:%02d".format(h, m, sec)
    }
    Text(
        text,
        style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Light, letterSpacing = (-0.5).sp, fontFeatureSettings = TABULAR, color = c.text),
        maxLines = 1
    )
}

@Composable
private fun WeatherTile(w: WeatherData?, loading: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    GlassCard(modifier, onClick = onClick, padding = 14.dp) {
        Text(s.weather.uppercase(), style = HudLabel, color = c.textSecondary, maxLines = 1)
        Spacer(Modifier.weight(1f))
        if (w == null) {
            Text("—", style = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Light, color = c.textMuted))
            Text(if (loading) s.loading else s.retry, style = MaterialTheme.typography.bodySmall, color = if (loading) c.textSecondary else c.accent)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    weatherIcon(w.current.code, w.current.isDay),
                    contentDescription = s.weatherDesc(w.current.code),
                    tint = weatherTint(w.current.code, w.current.isDay),
                    modifier = Modifier.size(34.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    Fmt.temp(w.current.temp),
                    style = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Light, fontFeatureSettings = TABULAR, color = c.text)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                s.weatherDesc(w.current.code) + " · " + w.city,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CurrencyTile(r: CurrencyRateEntity?, modifier: Modifier, onClick: () -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    GlassCard(modifier, onClick = onClick, padding = 14.dp) {
        Text("USD / UZS", style = HudLabel, color = c.textSecondary, maxLines = 1)
        Spacer(Modifier.weight(1f))
        if (r == null) {
            Text("—", style = MaterialTheme.typography.titleLarge, color = c.text)
        } else {
            Text(
                Fmt.money(r.rate, 0),
                style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = TABULAR, color = c.text),
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            val up = r.diff >= 0
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (up) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                    contentDescription = if (up) s.increased else s.decreased,
                    tint = if (up) c.success else c.error,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    "${Fmt.signed(r.diff)} · ${Fmt.signed(r.changePercent())}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (up) c.success else c.error,
                    maxLines = 1
                )
            }
        }
    }
}

/** Vaqt chizig'i qatori: chapda vaqt, o'rtada nur va nuqta, o'ngda vazifa kartasi. */
@Composable
private fun TimelineRow(
    task: TaskEntity,
    isLast: Boolean,
    isNext: Boolean,
    today: LocalDate,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val c = Dn.c
    val settings = LocalAppSettings.current
    val overdue = !task.completed && task.dateEpochDay < today.toEpochDay()
    val dotColor = when {
        task.completed -> c.success
        overdue -> c.error
        isNext -> c.accent
        else -> c.textMuted
    }
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(46.dp).padding(top = 22.dp)) {
            Text(
                task.timeMinutes?.let { Fmt.time(it, settings.use24h) } ?: "—",
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                    fontFeatureSettings = TABULAR,
                    color = if (isNext) c.accent else c.textSecondary
                ),
                maxLines = 1
            )
        }
        Canvas(Modifier.width(20.dp).fillMaxHeight()) {
            val x = size.width / 2
            val dotY = 30.dp.toPx()
            drawLine(c.border, Offset(x, 0f), Offset(x, if (isLast) dotY else size.height + 12.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
            if (isNext) {
                drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.45f), Color.Transparent), Offset(x, dotY), 11.dp.toPx()), 11.dp.toPx(), Offset(x, dotY))
            }
            if (task.completed || isNext || overdue) {
                drawCircle(dotColor, 4.5.dp.toPx(), Offset(x, dotY))
            } else {
                drawCircle(c.bg2, 4.5.dp.toPx(), Offset(x, dotY))
                drawCircle(dotColor, 4.5.dp.toPx(), Offset(x, dotY), style = Stroke(1.5.dp.toPx()))
            }
        }
        Spacer(Modifier.width(6.dp))
        Box(Modifier.weight(1f)) { content() }
    }
}
