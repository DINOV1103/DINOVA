package uz.dinova.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import uz.dinova.app.AppContainer
import uz.dinova.app.core.Days
import uz.dinova.app.core.Fmt
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.core.dateTicker
import uz.dinova.app.core.nextOccurrence
import uz.dinova.app.core.toLocalTime
import uz.dinova.app.data.AlarmEntity
import uz.dinova.app.data.AlarmRepository
import uz.dinova.app.data.AppSettings
import uz.dinova.app.data.DateKind
import uz.dinova.app.data.FocusSessionEntity
import uz.dinova.app.data.PomoPhase
import uz.dinova.app.data.PomodoroState
import uz.dinova.app.data.SpecialDateEntity
import uz.dinova.app.data.WaterLogEntity
import uz.dinova.app.notify.WorkScheduler
import uz.dinova.app.ui.BarChart
import uz.dinova.app.ui.ConfirmDialog
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.DnDatePickerDialog
import uz.dinova.app.ui.DnSwitch
import uz.dinova.app.ui.DnTextField
import uz.dinova.app.ui.DnTimePickerDialog
import uz.dinova.app.ui.DnTopBar
import uz.dinova.app.ui.EmptyState
import uz.dinova.app.ui.GlassCard
import uz.dinova.app.ui.GradientButton
import uz.dinova.app.ui.IconBadge
import uz.dinova.app.ui.InfoBanner
import uz.dinova.app.ui.LocalAppSettings
import uz.dinova.app.ui.PillChip
import uz.dinova.app.ui.ProgressRing
import uz.dinova.app.ui.SectionHeader
import uz.dinova.app.ui.SoftButton
import uz.dinova.app.ui.dinovaViewModel
import uz.dinova.app.ui.stateIn
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

private val TASHKENT: ZoneId = ZoneId.of("Asia/Tashkent")

// =====================================================================
//  Suv ichish
// =====================================================================

class WaterViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<AppSettings> = c.settings.settings.stateIn(this, AppSettings())
    val today: StateFlow<LocalDate> = c.settings.settings.map { it.zone }
        .flatMapLatest { dateTicker(it) }.stateIn(this, LocalDate.now(TASHKENT))
    val logs: StateFlow<List<WaterLogEntity>> = today.flatMapLatest { c.db.water().observeDay(it.toEpochDay()) }.stateIn(this, emptyList())
    val week: StateFlow<List<Int>> = today.flatMapLatest { t ->
        c.db.water().observeRange(t.minusDays(6).toEpochDay(), t.toEpochDay()).map { l ->
            (6 downTo 0).map { back -> l.filter { it.dateEpochDay == t.minusDays(back.toLong()).toEpochDay() }.sumOf { it.amountMl } }
        }
    }.stateIn(this, List(7) { 0 })

    fun add(ml: Int) = viewModelScope.launch {
        c.db.water().insert(WaterLogEntity(dateEpochDay = today.value.toEpochDay(), amountMl = ml))
    }
    fun delete(l: WaterLogEntity) = viewModelScope.launch { c.db.water().delete(l) }
    fun setGoal(ml: Int) = viewModelScope.launch { c.settings.update { it.copy(waterGoalMl = ml) } }
    fun setReminders(enabled: Boolean, interval: Int) = viewModelScope.launch {
        c.settings.update { it.copy(waterReminders = enabled, waterIntervalMin = interval) }
        WorkScheduler.updateWater(c.context, c.settings.current())
    }
}

@Composable
fun WaterScreen(onBack: () -> Unit) {
    val vm = dinovaViewModel { WaterViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val st by vm.settings.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val week by vm.week.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val total = logs.sumOf { it.amountMl }
    val progress = total.toFloat() / st.waterGoalMl.coerceAtLeast(1)
    var custom by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        DnTopBar(s.toolWater, onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                GlassCard(glow = true, padding = 20.dp) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        ProgressRing(progress, size = 180.dp, stroke = 16.dp, brush = Brush.sweepGradient(listOf(c.primary, c.accent, c.primary))) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.LocalDrink, contentDescription = null, tint = c.accent, modifier = Modifier.size(28.dp))
                                Text(s.ml(total), style = MaterialTheme.typography.headlineMedium, color = c.text)
                                Text("/ ${s.ml(st.waterGoalMl)}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        if (total >= st.waterGoalMl) s.waterGoalReached else s.waterLeft(st.waterGoalMl - total),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (total >= st.waterGoalMl) c.success else c.textSecondary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(150, 250, 500).forEach { ml ->
                            SoftButton("+${s.ml(ml)}", { vm.add(ml) }, Modifier.weight(1f), color = c.accent)
                        }
                        SoftButton("…", { custom = true }, color = c.primary)
                    }
                }
            }
            item {
                GlassCard {
                    Text(s.last7Days, style = MaterialTheme.typography.titleSmall, color = c.text)
                    Spacer(Modifier.height(12.dp))
                    BarChart(
                        values = week.map { it.toFloat() },
                        labels = (6 downTo 0).map { s.weekdayShort(today.minusDays(it.toLong()).dayOfWeek) },
                        height = 110.dp,
                        description = s.last7Days
                    )
                }
            }
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.waterReminders, style = MaterialTheme.typography.titleSmall, color = c.text)
                            Text(s.waterRemindersHint, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        DnSwitch(st.waterReminders, { vm.setReminders(it, st.waterIntervalMin) })
                    }
                    if (st.waterReminders) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(60, 90, 120, 180).forEach { m ->
                                PillChip(s.everyMinutes(m), st.waterIntervalMin == m, { vm.setReminders(true, m) }, accent = c.accent)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(s.dailyGoal + ": " + s.ml(st.waterGoalMl), style = MaterialTheme.typography.bodyMedium, color = c.text)
                    var goal by remember(st.waterGoalMl) { mutableFloatStateOf(st.waterGoalMl.toFloat()) }
                    Slider(
                        value = goal,
                        onValueChange = { goal = it },
                        onValueChangeFinished = { vm.setGoal((goal / 250f).toInt() * 250) },
                        valueRange = 1000f..4000f,
                        steps = 11,
                        colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent)
                    )
                }
            }
            if (logs.isNotEmpty()) item { SectionHeader(s.todayLog) }
            items(logs, key = { it.id }) { l ->
                GlassCard(padding = 10.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.LocalDrink, c.accent, size = 34.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(s.ml(l.amountMl), style = MaterialTheme.typography.titleSmall, color = c.text, modifier = Modifier.weight(1f))
                        Text(Fmt.time(l.at.toLocalTime(st.zone), st.use24h), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        IconButton(onClick = { vm.delete(l) }) { Icon(Icons.Rounded.Close, s.delete, tint = c.textMuted) }
                    }
                }
            }
        }
    }
    if (custom) {
        var v by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { custom = false },
            containerColor = c.card,
            title = { Text(s.customAmount) },
            text = { DnTextField(v, { v = it.filter(Char::isDigit).take(4) }, s.amountMl, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) },
            confirmButton = {
                TextButton(onClick = { v.toIntOrNull()?.takeIf { it in 1..3000 }?.let { vm.add(it) }; custom = false }) {
                    Text(s.add, color = c.primary)
                }
            },
            dismissButton = { TextButton(onClick = { custom = false }) { Text(s.cancel, color = c.textSecondary) } },
        )
    }
}

// =====================================================================
//  Pomodoro fokus taymeri
// =====================================================================

class PomodoroViewModel(private val c: AppContainer) : ViewModel() {
    val state: StateFlow<PomodoroState> = c.pomodoro.state.stateIn(this, PomodoroState())
    val settings: StateFlow<AppSettings> = c.settings.settings.stateIn(this, AppSettings())
    val todaySessions: StateFlow<List<FocusSessionEntity>> = c.settings.settings.map { it.zone }
        .flatMapLatest { dateTicker(it) }
        .flatMapLatest { d -> c.db.focus().observeRange(d.toEpochDay(), d.toEpochDay()) }
        .stateIn(this, emptyList())

    fun start() = viewModelScope.launch { c.pomodoro.start() }
    fun pause() = viewModelScope.launch { c.pomodoro.pause() }
    fun reset() = viewModelScope.launch { c.pomodoro.reset() }
    fun skip() = viewModelScope.launch { c.pomodoro.skip() }
    fun finished() = viewModelScope.launch { c.pomodoro.onPhaseFinished() }
    fun setDurations(focus: Int, short: Int, long: Int) = viewModelScope.launch {
        c.settings.update { it.copy(focusMin = focus, shortBreakMin = short, longBreakMin = long) }
    }
    fun durationMs(phase: PomoPhase, st: AppSettings) = c.pomodoro.durationMs(phase, st)
}

@Composable
fun PomodoroScreen(onBack: () -> Unit) {
    val vm = dinovaViewModel { PomodoroViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val state by vm.state.collectAsStateWithLifecycle()
    val st by vm.settings.collectAsStateWithLifecycle()
    val sessions by vm.todaySessions.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(state.running, state.endAt) {
        while (state.running) {
            now = System.currentTimeMillis()
            if (now >= state.endAt) { vm.finished(); break }
            delay(250)
        }
    }

    val total = vm.durationMs(state.phase, st)
    val remaining = when {
        state.running -> (state.endAt - now).coerceAtLeast(0)
        state.remainingMs > 0 -> state.remainingMs
        else -> total
    }
    val progress = if (total > 0) 1f - remaining.toFloat() / total else 0f
    val phaseColor = when (state.phase) {
        PomoPhase.FOCUS -> c.primary
        PomoPhase.SHORT_BREAK -> c.accent
        PomoPhase.LONG_BREAK -> c.borderBlue
    }
    val mm = remaining / 60_000
    val ss = (remaining / 1000) % 60

    Column(Modifier.fillMaxSize()) {
        DnTopBar(s.toolPomodoro, onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                GlassCard(glow = true, padding = 24.dp) {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PomoPhase.values().forEach { p ->
                            PillChip(s.phaseName(p), state.phase == p, {}, accent = phaseColor)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        ProgressRing(
                            progress, size = 240.dp, stroke = 14.dp,
                            brush = Brush.sweepGradient(listOf(phaseColor, c.accent, phaseColor))
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "%02d:%02d".format(mm, ss),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = c.text
                                )
                                Text(s.phaseName(state.phase), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        repeat(4) { i ->
                            Box(
                                Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (i < state.cycle % 4 || (state.cycle > 0 && state.cycle % 4 == 0 && state.phase == PomoPhase.LONG_BREAK)) phaseColor else c.textMuted.copy(alpha = 0.3f))
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        RoundIconButton(Icons.Rounded.RestartAlt, s.reset) { vm.reset() }
                        GradientButton(
                            if (state.running) s.pause else if (state.remainingMs > 0) s.resume else s.start,
                            { if (state.running) vm.pause() else vm.start() },
                            Modifier.weight(1f),
                            icon = if (state.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
                        )
                        RoundIconButton(Icons.Rounded.SkipNext, s.skip) { vm.skip() }
                    }
                }
            }
            item {
                GlassCard {
                    Text(s.todayFocus, style = MaterialTheme.typography.titleSmall, color = c.text)
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text(sessions.size.toString(), style = MaterialTheme.typography.headlineMedium, color = c.primary)
                            Text(s.sessions, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(s.minutesShort(sessions.sumOf { it.minutes }), style = MaterialTheme.typography.headlineMedium, color = c.accent)
                            Text(s.focusTime, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        }
                    }
                }
            }
            item {
                GlassCard {
                    Text(s.durations, style = MaterialTheme.typography.titleSmall, color = c.text)
                    DurationSlider(s.phaseName(PomoPhase.FOCUS), st.focusMin, 10f..60f, !state.running) { vm.setDurations(it, st.shortBreakMin, st.longBreakMin) }
                    DurationSlider(s.phaseName(PomoPhase.SHORT_BREAK), st.shortBreakMin, 3f..15f, !state.running) { vm.setDurations(st.focusMin, it, st.longBreakMin) }
                    DurationSlider(s.phaseName(PomoPhase.LONG_BREAK), st.longBreakMin, 10f..30f, !state.running) { vm.setDurations(st.focusMin, st.shortBreakMin, it) }
                }
            }
            item { Text(s.pomodoroHint, style = MaterialTheme.typography.bodySmall, color = c.textMuted) }
        }
    }
}

@Composable
private fun RoundIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    val c = Dn.c
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(c.elevated)
            .border(1.dp, c.border, CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = c.text)
    }
}

@Composable
private fun DurationSlider(label: String, value: Int, range: ClosedFloatingPointRange<Float>, enabled: Boolean, onDone: (Int) -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    var v by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Spacer(Modifier.height(8.dp))
    Row {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.weight(1f))
        Text(s.minutesShort(v.toInt()), style = MaterialTheme.typography.bodyMedium, color = c.text)
    }
    Slider(
        value = v,
        onValueChange = { v = it },
        onValueChangeFinished = { onDone(v.toInt()) },
        valueRange = range,
        enabled = enabled,
        colors = SliderDefaults.colors(thumbColor = c.primary, activeTrackColor = c.primary)
    )
}

// =====================================================================
//  Budilnik
// =====================================================================

class AlarmsViewModel(private val c: AppContainer) : ViewModel() {
    val alarms: StateFlow<List<AlarmEntity>> = c.alarmRepository.observe().stateIn(this, emptyList())
    val settings: StateFlow<AppSettings> = c.settings.settings.stateIn(this, AppSettings())
    fun save(a: AlarmEntity) = viewModelScope.launch { c.alarmRepository.save(a) }
    fun toggle(a: AlarmEntity, on: Boolean) = viewModelScope.launch { c.alarmRepository.save(a.copy(enabled = on)) }
    fun delete(a: AlarmEntity) = viewModelScope.launch { c.alarmRepository.delete(a.id) }
    fun canExact() = c.scheduler.canExact()
    fun canFullScreen() = c.notifier.canUseFullScreen()
}

@Composable
fun AlarmsScreen(onBack: () -> Unit) {
    val vm = dinovaViewModel { AlarmsViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val context = LocalContext.current
    val alarms by vm.alarms.collectAsStateWithLifecycle()
    val st by vm.settings.collectAsStateWithLifecycle()
    var editor by remember { mutableStateOf<AlarmEntity?>(null) }
    var deleteFor by remember { mutableStateOf<AlarmEntity?>(null) }
    val next = alarms.filter { it.enabled }.minByOrNull { AlarmRepository.nextTrigger(it, st.zone) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            DnTopBar(s.toolAlarm, onBack = onBack)
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (!vm.canExact() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    item {
                        GlassCard(onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packageName))
                                )
                            }
                        }) {
                            InfoBanner(s.exactAlarmWarning, icon = Icons.Rounded.Warning)
                        }
                    }
                }
                if (!vm.canFullScreen()) {
                    item {
                        GlassCard(onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", Uri.parse("package:" + context.packageName))
                                )
                            }
                        }) {
                            InfoBanner(s.fullScreenWarning, icon = Icons.Rounded.Warning)
                        }
                    }
                }
                if (next != null) {
                    item {
                        val at = AlarmRepository.nextTrigger(next, st.zone)
                        val mins = ChronoUnit.MINUTES.between(ZonedDateTime.now(st.zone), java.time.Instant.ofEpochMilli(at).atZone(st.zone))
                        GlassCard(glow = true) {
                            Text(s.nextAlarm, style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
                            Text(
                                Fmt.time(next.hour * 60 + next.minute, st.use24h),
                                style = MaterialTheme.typography.displaySmall,
                                color = c.text
                            )
                            Text(s.inDuration(mins), style = MaterialTheme.typography.bodyMedium, color = c.text)
                        }
                    }
                }
                if (alarms.isEmpty()) item { EmptyState(Icons.Rounded.AlarmOff, s.noAlarms, s.noAlarmsHint) }
                items(alarms, key = { it.id }) { a ->
                    GlassCard(onClick = { editor = a }, padding = 16.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    Fmt.time(a.hour * 60 + a.minute, st.use24h),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = if (a.enabled) c.text else c.textMuted
                                )
                                Text(
                                    listOfNotNull(a.label.takeIf { it.isNotBlank() }, s.alarmDays(a.daysMask)).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { deleteFor = a }) { Icon(Icons.Rounded.Delete, s.delete, tint = c.textMuted) }
                            DnSwitch(a.enabled, { vm.toggle(a, it) })
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { editor = AlarmEntity(id = 0, hour = 7, minute = 0) },
            containerColor = c.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) { Icon(Icons.Rounded.Add, contentDescription = s.newAlarm) }
    }

    editor?.let { a ->
        AlarmEditor(a, st, onDismiss = { editor = null }) { vm.save(it); editor = null }
    }
    deleteFor?.let { a ->
        ConfirmDialog(s.deleteAlarmTitle, s.deleteAlarmText, s.delete, onConfirm = { vm.delete(a) }, onDismiss = { deleteFor = null }, destructive = true)
    }
}

@Composable
private fun AlarmEditor(initial: AlarmEntity, st: AppSettings, onDismiss: () -> Unit, onSave: (AlarmEntity) -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    var minutes by remember { mutableIntStateOf(initial.hour * 60 + initial.minute) }
    var label by remember { mutableStateOf(initial.label) }
    var days by remember { mutableIntStateOf(initial.daysMask) }
    var vibrate by remember { mutableStateOf(initial.vibrate) }
    var pickTime by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        shape = RoundedCornerShape(28.dp),
        title = { Text(if (initial.id == 0L) s.newAlarm else s.editAlarm) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.elevated)
                        .clickable { pickTime = true }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(Fmt.time(minutes, st.use24h), style = MaterialTheme.typography.displaySmall, color = c.accent)
                }
                DnTextField(label, { label = it }, s.alarmLabel, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Days.ordered(st.weekStartsMonday).forEach { d ->
                        val on = Days.has(days, d)
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .then(if (on) Modifier.background(c.primary) else Modifier.background(c.elevated))
                                .clickable(role = Role.Checkbox) { days = Days.toggle(days, d) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(s.weekdayShort(d), style = MaterialTheme.typography.labelSmall, color = if (on) Color.White else c.textSecondary)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip(s.once, days == 0, { days = 0 })
                    PillChip(s.weekdays, days == Days.WEEKDAYS, { days = Days.WEEKDAYS })
                    PillChip(s.everyDay, days == Days.ALL, { days = Days.ALL })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.vibration, modifier = Modifier.weight(1f), color = c.text)
                    DnSwitch(vibrate, { vibrate = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(initial.copy(hour = minutes / 60, minute = minutes % 60, label = label.trim(), daysMask = days, vibrate = vibrate, enabled = true))
            }) { Text(s.save, color = c.primary, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = c.textSecondary) } },
    )
    if (pickTime) DnTimePickerDialog(minutes, st.use24h, onDismiss = { pickTime = false }) { minutes = it; pickTime = false }
}

// =====================================================================
//  Tug'ilgan kunlar va muhim sanalar
// =====================================================================

class DatesViewModel(private val c: AppContainer) : ViewModel() {
    val today: StateFlow<LocalDate> = c.settings.settings.map { it.zone }
        .flatMapLatest { dateTicker(it) }.stateIn(this, LocalDate.now(TASHKENT))
    val items: StateFlow<List<SpecialDateEntity>> = combine(c.db.specialDates().observeAll(), today) { l, t ->
        l.sortedBy { nextOccurrence(it.month, it.day, t).toEpochDay() }
    }.stateIn(this, emptyList())

    fun save(d: SpecialDateEntity) = viewModelScope.launch { c.db.specialDates().upsert(d) }
    fun delete(d: SpecialDateEntity) = viewModelScope.launch { c.db.specialDates().delete(d) }
}

@Composable
fun SpecialDatesScreen(initialTab: Int, onBack: () -> Unit) {
    val vm = dinovaViewModel { DatesViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val all by vm.items.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var editor by remember { mutableStateOf<SpecialDateEntity?>(null) }
    var deleteFor by remember { mutableStateOf<SpecialDateEntity?>(null) }
    val kind = if (tab == 0) DateKind.BIRTHDAY else DateKind.IMPORTANT
    val list = all.filter { it.kind == kind }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            DnTopBar(if (tab == 0) s.toolBirthdays else s.toolImportantDates, onBack = onBack)
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(s.toolBirthdays, tab == 0, { tab = 0 }, icon = Icons.Rounded.Cake, accent = c.accent)
                PillChip(s.toolImportantDates, tab == 1, { tab = 1 }, icon = Icons.Rounded.Event)
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (list.isEmpty()) {
                    item {
                        EmptyState(
                            if (tab == 0) Icons.Rounded.Cake else Icons.Rounded.Event,
                            if (tab == 0) s.noBirthdays else s.noDates,
                            s.datesHint
                        )
                    }
                }
                items(list, key = { it.id }) { d ->
                    val next = nextOccurrence(d.month, d.day, today)
                    val daysLeft = ChronoUnit.DAYS.between(today, next)
                    val age = d.year?.let { next.year - it }
                    val accent = if (d.kind == DateKind.BIRTHDAY) c.accent else c.primary
                    GlassCard(onClick = { editor = d }, padding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(if (d.kind == DateKind.BIRTHDAY) Icons.Rounded.Cake else Icons.Rounded.Event, accent, size = 44.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(d.title, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    s.dayMonth(d.day, d.month) + (age?.takeIf { d.kind == DateKind.BIRTHDAY && it > 0 }?.let { " · " + s.turnsAge(it) } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (daysLeft == 0L) accent else accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    s.daysLeft(daysLeft),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (daysLeft == 0L) Color.White else accent
                                )
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = {
                editor = SpecialDateEntity(title = "", kind = kind, month = today.monthValue, day = today.dayOfMonth)
            },
            containerColor = c.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) { Icon(Icons.Rounded.Add, contentDescription = s.add) }
    }

    editor?.let { d ->
        DateEditor(
            d,
            onDismiss = { editor = null },
            onSave = { vm.save(it); editor = null },
            onDelete = if (d.id != 0L) ({ deleteFor = d; editor = null }) else null
        )
    }
    deleteFor?.let { d ->
        ConfirmDialog(s.deleteDateTitle, s.deleteDateText(d.title), s.delete, onConfirm = { vm.delete(d) }, onDismiss = { deleteFor = null }, destructive = true)
    }
}

@Composable
private fun DateEditor(initial: SpecialDateEntity, onDismiss: () -> Unit, onSave: (SpecialDateEntity) -> Unit, onDelete: (() -> Unit)?) {
    val c = Dn.c
    val s = LocalStrings.current
    var title by remember { mutableStateOf(initial.title) }
    var note by remember { mutableStateOf(initial.note) }
    var date by remember {
        val y = initial.year ?: 2000
        val ym = java.time.YearMonth.of(y, initial.month.coerceIn(1, 12))
        mutableStateOf(LocalDate.of(y, ym.monthValue, initial.day.coerceIn(1, ym.lengthOfMonth())))
    }
    var yearKnown by remember { mutableStateOf(initial.year != null) }
    var remind by remember { mutableStateOf(initial.remind) }
    var kind by remember { mutableStateOf(initial.kind) }
    var pick by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        shape = RoundedCornerShape(28.dp),
        title = { Text(if (initial.id == 0L) s.addDate else s.editDate) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip(s.birthday, kind == DateKind.BIRTHDAY, { kind = DateKind.BIRTHDAY }, accent = c.accent)
                    PillChip(s.importantDate, kind == DateKind.IMPORTANT, { kind = DateKind.IMPORTANT })
                }
                DnTextField(title, { title = it }, if (kind == DateKind.BIRTHDAY) s.personName else s.eventName,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.elevated).clickable { pick = true }.padding(14.dp)
                ) {
                    Text(
                        if (yearKnown) s.longDate(date) else s.dayMonth(date.dayOfMonth, date.monthValue),
                        style = MaterialTheme.typography.titleMedium,
                        color = c.text
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.yearKnown, modifier = Modifier.weight(1f), color = c.text)
                    DnSwitch(yearKnown, { yearKnown = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.remindMe, modifier = Modifier.weight(1f), color = c.text)
                    DnSwitch(remind, { remind = it })
                }
                DnTextField(note, { note = it }, s.note, singleLine = false)
                if (onDelete != null) {
                    SoftButton(s.delete, onDelete, Modifier.fillMaxWidth(), icon = Icons.Rounded.Delete, color = c.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.trim(), kind = kind, month = date.monthValue, day = date.dayOfMonth,
                            year = if (yearKnown) date.year else null, remind = remind, note = note.trim()
                        )
                    )
                }
            ) { Text(s.save, color = c.primary, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = c.textSecondary) } },
    )
    if (pick) DnDatePickerDialog(date, onDismiss = { pick = false }) { date = it; pick = false }
}
