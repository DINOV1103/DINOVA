package uz.dinova.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Toll
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import uz.dinova.app.AppContainer
import uz.dinova.app.core.Fmt
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.core.Productivity
import uz.dinova.app.core.minuteTicker
import uz.dinova.app.core.toLocalDate
import uz.dinova.app.core.toLocalTime
import uz.dinova.app.data.CurrencyRateEntity
import uz.dinova.app.data.TaskEntity
import uz.dinova.app.data.WeatherData
import uz.dinova.app.data.changePercent
import uz.dinova.app.data.perUnit
import uz.dinova.app.ui.AccentIconButton
import uz.dinova.app.ui.CardLabel
import uz.dinova.app.ui.ConfirmDialog
import uz.dinova.app.ui.DinovaSignatureClock
import uz.dinova.app.ui.DinovaWordmark
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.DnTextField
import uz.dinova.app.ui.EmptyIllustration
import uz.dinova.app.ui.EmptyState
import uz.dinova.app.ui.FreshnessBadge
import uz.dinova.app.ui.GlassCard
import uz.dinova.app.ui.GlowCard
import uz.dinova.app.ui.HudLabel
import uz.dinova.app.ui.IconBadge
import uz.dinova.app.ui.LocalAppContainer
import uz.dinova.app.ui.LocalAppSettings
import uz.dinova.app.ui.NumberStyle
import uz.dinova.app.ui.ProgressRing
import uz.dinova.app.ui.RescheduleDialog
import uz.dinova.app.ui.SectionHeader
import uz.dinova.app.ui.SkeletonBox
import uz.dinova.app.ui.Sparkline
import uz.dinova.app.ui.TABULAR
import uz.dinova.app.ui.TaskAction
import uz.dinova.app.ui.TaskCard
import uz.dinova.app.ui.TaskEditorSheet
import uz.dinova.app.ui.TaskHostViewModel
import uz.dinova.app.ui.WeatherGlyph
import uz.dinova.app.ui.dinovaViewModel
import uz.dinova.app.ui.dnClickable
import uz.dinova.app.ui.rememberClockTime
import uz.dinova.app.ui.stateIn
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
    val weatherFailed: StateFlow<Boolean> = c.weatherRepository.lastRefreshFailed
    val weatherLoading = MutableStateFlow(false)

    val unread: StateFlow<Int> = c.db.notifications().observeUnreadCount().stateIn(this, 0)

    val usd: StateFlow<CurrencyRateEntity?> =
        c.currencyRepository.observeLatest().map { l -> l.firstOrNull { it.code == "USD" } }.stateIn(this, null)
    val currencyFailed: StateFlow<Boolean> = c.currencyRepository.lastRefreshFailed

    /** USD kursining oxirgi 14 kunlik haqiqiy nuqtalari (CBU sanalari bo'yicha). */
    val usdHistory: StateFlow<List<Double>> = today.flatMapLatest { t ->
        c.currencyRepository.observeHistory("USD", t.minusDays(14).toEpochDay())
    }.map { l -> l.map { it.perUnit() } }.stateIn(this, emptyList())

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

    init {
        viewModelScope.launch {
            val st = c.settings.current()
            val w = c.weatherRepository.data.value
            val stale = w == null || System.currentTimeMillis() - w.fetchedAt > 30 * 60_000L ||
                w.city != st.cityName || w.lat != st.cityLat
            if (stale) refreshWeather()
        }
        viewModelScope.launch {
            c.currencyRepository.refreshIfStale()
            c.currencyRepository.loadHistory("USD", 14)
        }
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
    onOpenProfile: () -> Unit,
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
    val weatherFailed by vm.weatherFailed.collectAsStateWithLifecycle()
    val unread by vm.unread.collectAsStateWithLifecycle()
    val overdue by vm.overdue.collectAsStateWithLifecycle()
    val usd by vm.usd.collectAsStateWithLifecycle()
    val usdHistory by vm.usdHistory.collectAsStateWithLifecycle()
    val currencyFailed by vm.currencyFailed.collectAsStateWithLifecycle()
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

    val progress = remember(tasks) { Productivity.of(tasks) }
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

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---- Sarlavha: logotip, tezkor qo'shish, bildirishnomalar, profil ----
        item(key = "header") {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DinovaWordmark(logoSize = 32.dp)
                Spacer(Modifier.weight(1f))
                AccentIconButton(Icons.Rounded.Add, s.newTask, onClick = { editorFor = null; editorOpen = true }, size = 46.dp)
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(48.dp)
                        .dnClickable(label = s.notifications, shape = CircleShape, onClick = onOpenNotifications),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (unread > 0) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsNone,
                        contentDescription = s.notifications + if (unread > 0) " ($unread)" else "",
                        tint = c.text,
                        modifier = Modifier.size(27.dp)
                    )
                    if (unread > 0) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 9.dp, end = 9.dp)
                                .size(9.dp)
                                .background(c.accent, CircleShape)
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    Modifier
                        .size(48.dp)
                        .dnClickable(label = s.profile, shape = CircleShape, onClick = onOpenProfile)
                        .semantics { contentDescription = s.profile }
                        .background(if (c.isDark) c.card else c.card, CircleShape)
                        .border(1.6.dp, Brush.linearGradient(listOf(c.accent, c.primary)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        (settings.userName.trim().firstOrNull()?.uppercaseChar() ?: 'D').toString(),
                        color = c.text,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // ---- Salom + aqlli xulosa ----
        item(key = "greeting") {
            Greeting(nowState, settings.userName) {
                val next = timeline.firstOrNull { !it.completed && it.timeMinutes != null }
                s.assistantSummary(
                    total = progress.total, done = progress.done, nextTitle = next?.title,
                    nextTime = next?.timeMinutes?.let { Fmt.time(it, settings.use24h) }, overdue = overdue
                )
            }
        }

        // ---- Imzo soat ----
        item(key = "clock") {
            DinovaSignatureClock(
                nowState = nowState,
                is24 = settings.use24h,
                dateText = { d -> s.weekdayDate(d) + ", " + d.year },
                description = s.currentTime,
            )
        }

        // ---- Unumdorlik + keyingi vazifa (bitta karta) ----
        item(key = "productivity") {
            GlowCard(padding = 16.dp) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        CardLabel(s.productivity, Modifier.fillMaxWidth(), icon = Icons.Outlined.TrackChanges)
                        Spacer(Modifier.height(14.dp))
                        ProgressRing(progress.fraction, size = 108.dp, stroke = 9.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${progress.percent}%", style = NumberStyle.copy(fontSize = 26.sp), color = c.text)
                                Text("${progress.done}/${progress.total}", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR), color = c.textSecondary)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            MiniStat(Icons.Rounded.CheckCircle, c.success, progress.done.toString(), s.completed, Modifier.weight(1f))
                            Box(Modifier.width(1.dp).height(32.dp).background(c.border))
                            MiniStat(Icons.Rounded.HourglassBottom, c.warning, progress.remaining.toString(), s.remaining, Modifier.weight(1f))
                        }
                    }
                    Box(
                        Modifier
                            .padding(horizontal = 12.dp)
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, c.borderBlue.copy(alpha = 0.5f), Color.Transparent)))
                    )
                    NextTaskPanel(nextTask, nowState, today, Modifier.weight(1f).fillMaxHeight()) { t -> editorFor = t; editorOpen = true }
                }
            }
        }

        // ---- Ob-havo + valyuta ----
        item(key = "widgets") {
            Row(Modifier.fillMaxWidth().height(136.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WeatherTile(
                    weather, weatherLoading, weatherFailed, Modifier.weight(1f).fillMaxHeight(),
                    onClick = { if (weather == null) vm.refreshWeather() else onOpenWeather() }
                )
                CurrencyTile(usd, usdHistory, currencyFailed, Modifier.weight(1f).fillMaxHeight(), onOpenCurrency)
            }
        }

        // ---- Bugungi reja (timeline) ----
        item(key = "timelineHeader") {
            SectionHeader(s.todayTimeline, action = s.seeAll, onAction = onOpenTasks)
        }
        item(key = "quick") {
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
                AccentIconButton(Icons.AutoMirrored.Rounded.Send, s.add, onClick = { vm.quickAdd(quick, today); quick = "" }, size = 54.dp)
            }
        }
        if (timeline.isEmpty()) {
            item(key = "timelineEmpty") { GlassCard { EmptyState(Icons.Rounded.DoneAll, s.noTasksToday, s.noTasksTodayHint) } }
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
                        showTime = t.timeMinutes == null,
                    )
                }
            }
        }

        // ---- Yaqin eslatmalar ----
        item(key = "upcomingHeader") { SectionHeader(s.upcomingReminders) }
        item(key = "upcoming") {
            GlassCard(Modifier.animateContentSize(), padding = 12.dp) {
                if (upcoming.isEmpty()) {
                    Text(s.noUpcoming, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.padding(4.dp))
                } else {
                    upcoming.forEach { t ->
                        val at = t.remindAt ?: 0L
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.NotificationsActive, c.accent, size = 36.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(t.title, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(s.relativeDay(at.toLocalDate(settings.zone), today), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                            Text(
                                Fmt.time(at.toLocalTime(settings.zone), settings.use24h),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = TABULAR),
                                color = c.accent
                            )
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
    val title = buildAnnotatedString {
        append(s.greetingWord(hour))
        if (name.isNotBlank()) {
            append(", ")
            withStyle(SpanStyle(color = c.accent)) { append(name.trim()) }
        }
        append(" 👋")
    }
    Column(Modifier.padding(top = 2.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = c.text)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.accent, modifier = Modifier.padding(top = 1.dp).size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(summary(), style = MaterialTheme.typography.bodyLarge, color = c.textSecondary)
        }
    }
}

@Composable
private fun MiniStat(icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, value: String, label: String, modifier: Modifier) {
    val c = Dn.c
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(value, style = NumberStyle.copy(fontSize = 18.sp), color = c.text)
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun NextTaskPanel(
    task: TaskEntity?,
    nowState: State<ZonedDateTime>,
    today: LocalDate,
    modifier: Modifier,
    onClick: (TaskEntity) -> Unit,
) {
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    Column(
        modifier.then(if (task != null) Modifier.dnClickable(label = s.edit, shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) { onClick(task) } else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (task == null) {
            EmptyIllustration(Icons.Outlined.AssignmentTurnedIn, size = 56.dp)
            Text(s.nextTask.uppercase(), style = HudLabel, color = c.accent, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(s.noNextTask, style = MaterialTheme.typography.titleSmall, color = c.text, textAlign = TextAlign.Center, maxLines = 2)
            Spacer(Modifier.height(4.dp))
            Text(s.noNextTaskHint, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
        } else {
            Text(s.nextTask.uppercase(), style = HudLabel, color = c.accent, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(task.title, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(
                s.relativeDay(LocalDate.ofEpochDay(task.dateEpochDay), today) + " · " + Fmt.time(task.timeMinutes ?: 0, settings.use24h),
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                maxLines = 1
            )
            Spacer(Modifier.height(14.dp))
            Text(s.startsIn.uppercase(), style = HudLabel, color = c.textMuted, maxLines = 1)
            Spacer(Modifier.height(2.dp))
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
    Text(text, style = NumberStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 1)
}

@Composable
private fun WeatherTile(w: WeatherData?, loading: Boolean, failed: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    GlassCard(modifier, onClick = onClick, padding = 14.dp) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                CardLabel(s.weather, icon = Icons.Outlined.Cloud)
                Spacer(Modifier.weight(1f))
                if (w == null) {
                    if (loading) {
                        SkeletonBox(Modifier.width(64.dp).height(30.dp))
                        Spacer(Modifier.height(8.dp))
                        SkeletonBox(Modifier.width(96.dp).height(12.dp))
                    } else {
                        Text("—", style = NumberStyle.copy(fontSize = 34.sp, fontWeight = FontWeight.Medium), color = c.textMuted)
                        Text(s.retry, style = MaterialTheme.typography.bodySmall, color = c.accent)
                    }
                } else {
                    Text(Fmt.temp(w.current.temp), style = NumberStyle.copy(fontSize = 38.sp, fontWeight = FontWeight.Medium), color = c.text)
                    Text(
                        s.weatherDesc(w.current.code) + " · " + w.city,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(0.78f)
                    )
                }
            }
            if (w != null) {
                WeatherGlyph(
                    w.current.code, w.current.isDay,
                    Modifier.align(Alignment.BottomEnd).padding(bottom = 14.dp).size(58.dp),
                    bg = c.card
                )
                val stale = failed || System.currentTimeMillis() - w.fetchedAt > 60 * 60_000L
                if (stale) {
                    FreshnessBadge(
                        s.cachedAt(Fmt.time(w.fetchedAt.toLocalTime(settings.zone), settings.use24h)),
                        cached = true,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            }
        }
    }
}

@Composable
private fun CurrencyTile(r: CurrencyRateEntity?, history: List<Double>, failed: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    GlassCard(modifier, onClick = onClick, padding = 14.dp) {
        CardLabel("USD / UZS", icon = Icons.Outlined.Toll)
        Spacer(Modifier.weight(1f))
        if (r == null) {
            SkeletonBox(Modifier.width(96.dp).height(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(if (failed) s.ratesUnavailable else s.loading, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1)
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(Fmt.money(r.perUnit(), 0), style = NumberStyle.copy(fontSize = 28.sp), color = c.text, maxLines = 1)
            }
            Spacer(Modifier.height(2.dp))
            val up = r.diff >= 0
            val trend = if (up) c.success else c.error
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (up) Icons.Rounded.NorthEast else Icons.Rounded.SouthEast,
                    contentDescription = if (up) s.increased else s.decreased,
                    tint = trend,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    "${Fmt.signed(r.changePercent())}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR),
                    color = trend,
                    maxLines = 1
                )
                Spacer(Modifier.weight(1f))
                if (history.size >= 2) {
                    Sparkline(history, trend, Modifier.width(58.dp).height(26.dp))
                }
            }
            if (failed) {
                Spacer(Modifier.height(4.dp))
                FreshnessBadge(s.cached, cached = true)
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
        Box(Modifier.width(44.dp).padding(top = 20.dp)) {
            Text(
                task.timeMinutes?.let { Fmt.time(it, settings.use24h) } ?: "—",
                style = TextStyle(
                    fontFamily = uz.dinova.app.ui.Montserrat,
                    fontSize = 12.sp,
                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                    fontFeatureSettings = TABULAR,
                    color = if (isNext) c.accent else c.textSecondary
                ),
                maxLines = 1
            )
        }
        Canvas(Modifier.width(18.dp).fillMaxHeight()) {
            val x = size.width / 2
            val dotY = 28.dp.toPx()
            drawLine(c.borderBlue.copy(alpha = 0.35f), Offset(x, 0f), Offset(x, if (isLast) dotY else size.height + 14.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
            if (isNext) {
                drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.5f), Color.Transparent), Offset(x, dotY), 11.dp.toPx()), 11.dp.toPx(), Offset(x, dotY))
            }
            if (task.completed || isNext || overdue) {
                drawCircle(dotColor, 4.5.dp.toPx(), Offset(x, dotY))
            } else {
                drawCircle(c.bg2, 4.5.dp.toPx(), Offset(x, dotY))
                drawCircle(dotColor, 4.5.dp.toPx(), Offset(x, dotY), style = Stroke(1.5.dp.toPx()))
            }
        }
        Spacer(Modifier.width(4.dp))
        Box(Modifier.weight(1f)) { content() }
    }
}
