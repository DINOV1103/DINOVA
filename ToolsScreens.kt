package uz.dinova.app.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import uz.dinova.app.AppContainer
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.core.dateTicker
import uz.dinova.app.data.GoalEntity
import uz.dinova.app.data.HabitEntity
import uz.dinova.app.data.HabitLogEntity
import uz.dinova.app.data.NoteEntity
import uz.dinova.app.data.ShoppingItemEntity
import uz.dinova.app.ui.CheckCircle
import uz.dinova.app.ui.ConfirmDialog
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.DnTextField
import uz.dinova.app.ui.DnTopBar
import uz.dinova.app.ui.EmptyState
import uz.dinova.app.ui.GlassCard
import uz.dinova.app.ui.GradientButton
import uz.dinova.app.ui.GradientProgressBar
import uz.dinova.app.ui.IconBadge
import uz.dinova.app.ui.dinovaViewModel
import uz.dinova.app.ui.stateIn
import java.time.LocalDate
import java.time.ZoneId

// =====================================================================
//  "Boshqalar" — vositalar markazi
// =====================================================================

data class ToolItem(val route: String, val icon: ImageVector, val title: String, val desc: String, val color: Color)

@Composable
fun MoreScreen(onOpen: (String) -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    val tools = listOf(
        ToolItem("profile", Icons.Rounded.Person, s.profile, s.profileSubtitle, c.accent),
        ToolItem("alarms", Icons.Rounded.Alarm, s.toolAlarm, s.toolAlarmDesc, c.accent),
        ToolItem("notes", Icons.Rounded.StickyNote2, s.toolNotes, s.toolNotesDesc, c.accent),
        ToolItem("goals", Icons.Rounded.Flag, s.toolGoals, s.toolGoalsDesc, c.accent),
        ToolItem("habits", Icons.Rounded.Autorenew, s.toolHabits, s.toolHabitsDesc, c.accent),
        ToolItem("water", Icons.Rounded.LocalDrink, s.toolWater, s.toolWaterDesc, c.accent),
        ToolItem("dates/0", Icons.Rounded.Cake, s.toolBirthdays, s.toolBirthdaysDesc, c.accent),
        ToolItem("dates/1", Icons.Rounded.Event, s.toolImportantDates, s.toolImportantDatesDesc, c.accent),
        ToolItem("pomodoro", Icons.Rounded.Timer, s.toolPomodoro, s.toolPomodoroDesc, c.accent),
        ToolItem("shopping", Icons.Rounded.ShoppingCart, s.toolShopping, s.toolShoppingDesc, c.accent),
        ToolItem("analytics", Icons.Rounded.BarChart, s.toolStats, s.toolStatsDesc, c.accent),
        ToolItem("tasks", Icons.Rounded.FormatListBulleted, s.allTasks, s.allTasksDesc, c.accent),
        ToolItem("settings", Icons.Rounded.Settings, s.settings, s.settingsDesc, c.accent),
    )
    Column(Modifier.fillMaxSize()) {
        DnTopBar(title = s.navMore, subtitle = s.moreSubtitle)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(tools, key = { it.route }) { t ->
                GlassCard(onClick = { onOpen(t.route) }, modifier = Modifier.height(128.dp)) {
                    IconBadge(t.icon, t.color, size = 42.dp)
                    Spacer(Modifier.weight(1f))
                    Text(t.title, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(t.desc, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            item(span = { GridItemSpan(2) }) { Spacer(Modifier.height(4.dp)) }
        }
    }
}

// =====================================================================
//  Qaydlar (Notes)
// =====================================================================

/**
 * Qayd va odat yorliqlari: faqat brend ko'k oilasidagi 6 ta ton. Indekslar 1.0/2.0 bilan bir xil
 * (bazadagi qiymatlar o'zgarmaydi), faqat ranglar yagona palitraga moslandi.
 */
val NOTE_COLORS = listOf(
    Color(0xFF00C8FF), Color(0xFF007BFF), Color(0xFF168DCA),
    Color(0xFF5AB8FF), Color(0xFF7C9CFF), Color(0xFF94B0C8),
)

class NotesViewModel(private val c: AppContainer) : ViewModel() {
    val query = MutableStateFlow("")
    val notes: StateFlow<List<NoteEntity>> = combine(c.db.notes().observeAll(), query) { list, q ->
        if (q.isBlank()) list else list.filter { it.title.contains(q, true) || it.content.contains(q, true) }
    }.stateIn(this, emptyList())

    fun togglePin(n: NoteEntity) = viewModelScope.launch { c.db.notes().upsert(n.copy(pinned = !n.pinned)) }
    fun delete(n: NoteEntity) = viewModelScope.launch { c.db.notes().delete(n) }
}

@Composable
fun NotesScreen(onBack: () -> Unit, onOpenNote: (Long) -> Unit) {
    val vm = dinovaViewModel { NotesViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val notes by vm.notes.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            DnTopBar(s.toolNotes, onBack = onBack, subtitle = s.itemsCount(notes.size))
            DnTextField(
                value = query,
                onValueChange = { vm.query.value = it },
                label = s.search,
                leadingIcon = Icons.Rounded.Search,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(12.dp))
            if (notes.isEmpty()) {
                EmptyState(Icons.Rounded.StickyNote2, s.noNotes, s.noNotesHint)
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalItemSpacing = 12.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(notes, key = { it.id }) { n ->
                        val accent = NOTE_COLORS[n.color.coerceIn(0, NOTE_COLORS.lastIndex)]
                        GlassCard(onClick = { onOpenNote(n.id) }, padding = 14.dp) {
                            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)).background(accent))
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    n.title.ifBlank { s.untitled },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.text,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (n.pinned) Icon(Icons.Rounded.PushPin, contentDescription = s.pinned, tint = accent, modifier = Modifier.size(16.dp))
                            }
                            if (n.content.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(n.content, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 8, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { onOpenNote(0L) },
            containerColor = c.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) { Icon(Icons.Rounded.Add, contentDescription = s.newNote) }
    }
}

class NoteEditViewModel(private val c: AppContainer, private val id: Long) : ViewModel() {
    val note = MutableStateFlow<NoteEntity?>(null)
    val loaded = MutableStateFlow(id == 0L)

    init {
        if (id != 0L) viewModelScope.launch {
            note.value = c.db.notes().get(id)
            loaded.value = true
        }
    }

    fun save(title: String, content: String, color: Int, pinned: Boolean, done: () -> Unit) {
        viewModelScope.launch {
            if (title.isBlank() && content.isBlank()) { done(); return@launch }
            val base = note.value ?: NoteEntity(title = "")
            c.db.notes().upsert(
                base.copy(title = title.trim(), content = content.trim(), color = color, pinned = pinned, updatedAt = System.currentTimeMillis())
            )
            done()
        }
    }

    fun delete(done: () -> Unit) {
        viewModelScope.launch {
            note.value?.let { c.db.notes().delete(it) }
            done()
        }
    }
}

@Composable
fun NoteEditScreen(noteId: Long, onBack: () -> Unit) {
    val vm = dinovaViewModel(key = "note_$noteId") { NoteEditViewModel(it, noteId) }
    val c = Dn.c
    val s = LocalStrings.current
    val note by vm.note.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableIntStateOf(0) }
    var pinned by rememberSaveable { mutableStateOf(false) }
    var initialized by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(loaded, note) {
        val n = note
        if (loaded && !initialized) {
            if (n != null) { title = n.title; content = n.content; color = n.color; pinned = n.pinned }
            initialized = true
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        DnTopBar(if (noteId == 0L) s.newNote else s.editNote, onBack = onBack) {
            IconButton(onClick = { pinned = !pinned }) {
                Icon(Icons.Rounded.PushPin, contentDescription = s.pin, tint = if (pinned) c.primary else c.textSecondary)
            }
            if (noteId != 0L) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = s.delete, tint = c.error)
                }
            }
            IconButton(onClick = { vm.save(title, content, color, pinned, onBack) }) {
                Icon(Icons.Rounded.Check, contentDescription = s.save, tint = c.accent)
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NOTE_COLORS.forEachIndexed { i, col ->
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(2.dp, if (color == i) c.text else Color.Transparent, CircleShape)
                            .clickable(role = Role.RadioButton) { color = i }
                    )
                }
            }
            DnTextField(
                title, { title = it }, s.noteTitle,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
            DnTextField(
                content, { content = it }, s.noteContent,
                singleLine = false, minLines = 12,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
            GradientButton(s.save, { vm.save(title, content, color, pinned, onBack) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check)
            Spacer(Modifier.height(24.dp))
        }
    }
    if (confirmDelete) {
        ConfirmDialog(s.deleteNoteTitle, s.deleteNoteText, s.delete, onConfirm = { vm.delete(onBack) }, onDismiss = { confirmDelete = false }, destructive = true)
    }
}

// =====================================================================
//  Kunlik maqsadlar
// =====================================================================

class GoalsViewModel(private val c: AppContainer) : ViewModel() {
    private val zone = ZoneId.of("Asia/Tashkent")
    val day = MutableStateFlow<LocalDate?>(null)
    val today: StateFlow<LocalDate> = c.settings.settings.map { it.zone }
        .flatMapLatest { dateTicker(it) }.stateIn(this, LocalDate.now(zone))
    val goals: StateFlow<List<GoalEntity>> = combine(day, today) { d, t -> d ?: t }
        .flatMapLatest { c.db.goals().observeDay(it.toEpochDay()) }.stateIn(this, emptyList())

    fun shift(days: Long) { day.value = (day.value ?: today.value).plusDays(days) }
    fun add(title: String) {
        if (title.isBlank()) return
        val d = day.value ?: today.value
        viewModelScope.launch { c.db.goals().upsert(GoalEntity(title = title.trim(), dateEpochDay = d.toEpochDay())) }
    }
    fun toggle(g: GoalEntity) = viewModelScope.launch { c.db.goals().upsert(g.copy(done = !g.done)) }
    fun delete(g: GoalEntity) = viewModelScope.launch { c.db.goals().delete(g) }
}

@Composable
fun GoalsScreen(onBack: () -> Unit) {
    val vm = dinovaViewModel { GoalsViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val goals by vm.goals.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val dayRaw by vm.day.collectAsStateWithLifecycle()
    val day = dayRaw ?: today
    var input by rememberSaveable { mutableStateOf("") }
    val done = goals.count { it.done }

    Column(Modifier.fillMaxSize()) {
        DnTopBar(s.toolGoals, onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().imePadding()
        ) {
            item {
                GlassCard(glow = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { vm.shift(-1) }) { Icon(Icons.Rounded.ChevronLeft, s.previousDay, tint = c.text) }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(s.relativeDay(day, today), style = MaterialTheme.typography.titleMedium, color = c.text)
                            Text(s.longDate(day), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        IconButton(onClick = { vm.shift(1) }) { Icon(Icons.Rounded.ChevronRight, s.nextDay, tint = c.text) }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(s.goalsProgress(done, goals.size), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    GradientProgressBar(if (goals.isEmpty()) 0f else done.toFloat() / goals.size, brush = c.gradient)
                }
            }
            item {
                AddRow(input, { input = it }, s.newGoalHint) { vm.add(input); input = "" }
            }
            if (goals.isEmpty()) {
                item { EmptyState(Icons.Rounded.Flag, s.noGoals, s.noGoalsHint) }
            }
            items(goals, key = { it.id }) { g ->
                GlassCard(padding = 4.dp, modifier = Modifier.animateItem()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CheckCircle(g.done, c.accent, { vm.toggle(g) }, s.markDone)
                        Text(
                            g.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (g.done) c.textMuted else c.text,
                            textDecoration = if (g.done) TextDecoration.LineThrough else null,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { vm.delete(g) }) { Icon(Icons.Rounded.Close, s.delete, tint = c.textMuted) }
                    }
                }
            }
        }
    }
}

@Composable
fun AddRow(value: String, onChange: (String) -> Unit, hint: String, onAdd: () -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        DnTextField(
            value, onChange, hint,
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onAdd() }),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(c.primary).clickable(onClick = onAdd),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Add, contentDescription = s.add, tint = Color.White) }
    }
}

// =====================================================================
//  Odatlar (Habit tracker)
// =====================================================================

val HABIT_ICONS = listOf("✨", "💧", "📚", "🏃", "🧘", "💪", "🥗", "😴", "✍️", "🎯", "🚭", "🙏")

data class HabitRow(val habit: HabitEntity, val days: Set<Long>, val streak: Int, val doneToday: Boolean)

class HabitsViewModel(private val c: AppContainer) : ViewModel() {
    val today: StateFlow<LocalDate> = c.settings.settings.map { it.zone }
        .flatMapLatest { dateTicker(it) }.stateIn(this, LocalDate.now(ZoneId.of("Asia/Tashkent")))

    val rows: StateFlow<List<HabitRow>> = combine(c.db.habits().observeHabits(), c.db.habits().observeAllLogs(), today) { habits, logs, t ->
        val byHabit = logs.groupBy { it.habitId }.mapValues { e -> e.value.map(HabitLogEntity::dateEpochDay).toSet() }
        habits.map { h ->
            val set = byHabit[h.id].orEmpty()
            var d = t.toEpochDay()
            if (d !in set) d -= 1
            var streak = 0
            while (d in set) { streak++; d-- }
            HabitRow(h, set, streak, t.toEpochDay() in set)
        }
    }.stateIn(this, emptyList())

    fun toggle(habitId: Long, day: Long, done: Boolean) = viewModelScope.launch {
        if (done) c.db.habits().deleteLog(habitId, day) else c.db.habits().insertLog(HabitLogEntity(habitId, day))
    }
    fun add(name: String, icon: String, color: Int) {
        if (name.isBlank()) return
        viewModelScope.launch { c.db.habits().upsert(HabitEntity(name = name.trim(), icon = icon, color = color)) }
    }
    fun delete(h: HabitEntity) = viewModelScope.launch {
        c.db.habits().deleteLogsFor(h.id)
        c.db.habits().deleteHabit(h.id)
    }
}

@Composable
fun HabitsScreen(onBack: () -> Unit) {
    val vm = dinovaViewModel { HabitsViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val rows by vm.rows.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    var addOpen by remember { mutableStateOf(false) }
    var deleteFor by remember { mutableStateOf<HabitEntity?>(null) }
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            DnTopBar(s.toolHabits, onBack = onBack, subtitle = s.habitsSubtitle(rows.count { it.doneToday }, rows.size))
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (rows.isEmpty()) item { EmptyState(Icons.Rounded.Autorenew, s.noHabits, s.noHabitsHint) }
                items(rows, key = { it.habit.id }) { r ->
                    val accent = NOTE_COLORS[r.habit.color.coerceIn(0, NOTE_COLORS.lastIndex)]
                    GlassCard(padding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) { Text(r.habit.icon, fontSize = 22.sp) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.habit.name, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = if (r.streak > 0) c.accent else c.textMuted, modifier = Modifier.size(14.dp))
                                    Text(s.streakDays(r.streak), style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                                }
                            }
                            IconButton(onClick = { deleteFor = r.habit }) { Icon(Icons.Rounded.Delete, s.delete, tint = c.textMuted) }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            week.forEach { d ->
                                val done = d.toEpochDay() in r.days
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(s.weekdayShort(d.dayOfWeek), style = MaterialTheme.typography.labelSmall, color = if (d == today) c.text else c.textMuted)
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .then(if (done) Modifier.background(accent) else Modifier.background(c.elevated))
                                            .border(1.dp, if (d == today) accent else Color.Transparent, CircleShape)
                                            .clickable(role = Role.Checkbox) { vm.toggle(r.habit.id, d.toEpochDay(), done) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        else Text(d.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { addOpen = true },
            containerColor = c.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) { Icon(Icons.Rounded.Add, contentDescription = s.newHabit) }
    }

    if (addOpen) {
        var name by remember { mutableStateOf("") }
        var icon by remember { mutableStateOf(HABIT_ICONS.first()) }
        var color by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { addOpen = false },
            containerColor = c.card,
            shape = RoundedCornerShape(28.dp),
            title = { Text(s.newHabit) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DnTextField(name, { name = it }, s.habitName, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HABIT_ICONS.forEach { e ->
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (icon == e) c.primary.copy(alpha = 0.3f) else c.elevated)
                                    .clickable { icon = e },
                                contentAlignment = Alignment.Center
                            ) { Text(e, fontSize = 20.sp) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NOTE_COLORS.forEachIndexed { i, col ->
                            Box(
                                Modifier.size(28.dp).clip(CircleShape).background(col)
                                    .border(2.dp, if (color == i) c.text else Color.Transparent, CircleShape)
                                    .clickable { color = i }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.add(name, icon, color); addOpen = false }, enabled = name.isNotBlank()) {
                    Text(s.add, color = c.primary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { addOpen = false }) { Text(s.cancel, color = c.textSecondary) } },
        )
    }
    deleteFor?.let { h ->
        ConfirmDialog(s.deleteHabitTitle, s.deleteHabitText(h.name), s.delete, onConfirm = { vm.delete(h) }, onDismiss = { deleteFor = null }, destructive = true)
    }
}

// =====================================================================
//  Xaridlar ro'yxati
// =====================================================================

class ShoppingViewModel(private val c: AppContainer) : ViewModel() {
    val items: StateFlow<List<ShoppingItemEntity>> = c.db.shopping().observeAll().stateIn(this, emptyList())
    fun add(name: String, qty: String) {
        if (name.isBlank()) return
        viewModelScope.launch { c.db.shopping().upsert(ShoppingItemEntity(name = name.trim(), quantity = qty.trim())) }
    }
    fun toggle(i: ShoppingItemEntity) = viewModelScope.launch { c.db.shopping().upsert(i.copy(checked = !i.checked)) }
    fun delete(i: ShoppingItemEntity) = viewModelScope.launch { c.db.shopping().delete(i) }
    fun clearChecked() = viewModelScope.launch { c.db.shopping().clearChecked() }
}

@Composable
fun ShoppingScreen(onBack: () -> Unit) {
    val vm = dinovaViewModel { ShoppingViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val items by vm.items.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    var qty by rememberSaveable { mutableStateOf("") }
    val checked = items.count { it.checked }

    Column(Modifier.fillMaxSize().imePadding()) {
        DnTopBar(s.toolShopping, onBack = onBack, subtitle = s.shoppingProgress(checked, items.size)) {
            if (checked > 0) {
                IconButton(onClick = { vm.clearChecked() }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = s.clearChecked, tint = c.error)
                }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                GlassCard {
                    DnTextField(name, { name = it }, s.productName, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next))
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DnTextField(
                            qty, { qty = it }, s.quantity,
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { vm.add(name, qty); name = ""; qty = "" })
                        )
                        Spacer(Modifier.width(10.dp))
                        GradientButton(s.add, { vm.add(name, qty); name = ""; qty = "" }, icon = Icons.Rounded.Add, enabled = name.isNotBlank())
                    }
                }
            }
            if (items.isNotEmpty()) {
                item { GradientProgressBar(if (items.isEmpty()) 0f else checked.toFloat() / items.size, brush = c.gradient) }
            } else {
                item { EmptyState(Icons.Rounded.ShoppingCart, s.noShopping, s.noShoppingHint) }
            }
            items(items, key = { it.id }) { i ->
                GlassCard(padding = 4.dp, modifier = Modifier.animateItem()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CheckCircle(i.checked, c.accent, { vm.toggle(i) }, s.markDone)
                        Column(Modifier.weight(1f)) {
                            Text(
                                i.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (i.checked) c.textMuted else c.text,
                                textDecoration = if (i.checked) TextDecoration.LineThrough else null
                            )
                            if (i.quantity.isNotBlank()) Text(i.quantity, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        IconButton(onClick = { vm.delete(i) }) { Icon(Icons.Rounded.Close, s.delete, tint = c.textMuted) }
                    }
                }
            }
        }
    }
}
