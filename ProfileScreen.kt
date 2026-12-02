package uz.dinova.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import uz.dinova.app.AppContainer
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.DnTextField
import uz.dinova.app.ui.DnTopBar
import uz.dinova.app.ui.GlassCard
import uz.dinova.app.ui.GlowCard
import uz.dinova.app.ui.GradientButton
import uz.dinova.app.ui.HudLabel
import uz.dinova.app.ui.IconBadge
import uz.dinova.app.ui.LocalAppSettings
import uz.dinova.app.ui.NumberStyle
import uz.dinova.app.ui.SectionHeader
import uz.dinova.app.ui.TaskHostViewModel
import uz.dinova.app.ui.dinovaViewModel
import uz.dinova.app.ui.stateIn

/** Profil statistikasi — barchasi bazadagi haqiqiy yozuvlardan hisoblanadi. */
data class ProfileStats(
    val totalCompleted: Int = 0,
    val streak: Int = 0,
    val focusMinutes: Int = 0,
    val rate30: Float = 0f,
)

class ProfileViewModel(c: AppContainer) : TaskHostViewModel(c) {
    val stats: StateFlow<ProfileStats> = combine(
        c.taskRepository.observeAll(),
        today,
        settings,
        today.flatMapLatest { t -> c.db.focus().observeRange(0L, t.toEpochDay()) },
    ) { tasks, t, st, focus ->
        val a = AnalyticsViewModel.compute(tasks, t, st.zone, st.weekStartsMonday)
        ProfileStats(
            totalCompleted = tasks.count { it.completed },
            streak = a.streak,
            focusMinutes = focus.sumOf { it.minutes },
            rate30 = a.rate30,
        )
    }.stateIn(this, ProfileStats())

    val saved = MutableStateFlow(false)

    fun saveName(name: String) = viewModelScope.launch {
        c.settings.update { it.copy(userName = name.trim().take(30)) }
        saved.value = true
    }
}

@Composable
fun ProfileScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val vm = dinovaViewModel { ProfileViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    val stats by vm.stats.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf(settings.userName) }
    LaunchedEffect(name) { vm.saved.value = false }

    Column(Modifier.fillMaxSize()) {
        DnTopBar(title = s.profile, onBack = onBack, subtitle = s.profileSubtitle)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlowCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(76.dp)
                                .background(if (c.isDark) c.elevated else c.elevated, CircleShape)
                                .border(2.dp, Brush.linearGradient(listOf(c.accent, c.primary)), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                (settings.userName.trim().firstOrNull()?.uppercaseChar() ?: 'D').toString(),
                                style = NumberStyle.copy(fontSize = 32.sp),
                                color = c.text
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                settings.userName.ifBlank { "DINOVA" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = c.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(s.languageName(settings.language) + " · " + settings.timezone, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                    }
                }
            }
            item { SectionHeader(s.profileResults) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(Icons.Rounded.TaskAlt, s.totalCompleted, stats.totalCompleted.toString(), Modifier.weight(1f))
                    StatTile(Icons.Rounded.LocalFireDepartment, s.streak, stats.streak.toString(), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(Icons.Rounded.Timer, s.focusTotal, s.minutesShort(stats.focusMinutes), Modifier.weight(1f))
                    StatTile(Icons.Rounded.Percent, s.completionRate, "${(stats.rate30 * 100).toInt()}%", Modifier.weight(1f))
                }
            }
            item { SectionHeader(s.yourName) }
            item {
                GlassCard {
                    DnTextField(
                        name, { name = it.take(30) }, s.yourName,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                    )
                    Spacer(Modifier.height(12.dp))
                    GradientButton(
                        if (saved) s.saved else s.save,
                        { vm.saveName(name) },
                        Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.Check,
                        enabled = name.trim() != settings.userName.trim()
                    )
                }
            }
            item { Spacer(Modifier.height(2.dp)) }
            item { LinkRow(Icons.Outlined.BarChart, s.toolStats, s.toolStatsDesc) { onOpen("analytics") } }
            item { LinkRow(Icons.Outlined.Settings, s.settings, s.settingsDesc) { onOpen("settings") } }
        }
    }
}

@Composable
private fun StatTile(icon: ImageVector, label: String, value: String, modifier: Modifier) {
    val c = Dn.c
    GlassCard(modifier, padding = 14.dp) {
        IconBadge(icon, c.accent, size = 34.dp)
        Spacer(Modifier.height(10.dp))
        Text(value, style = NumberStyle.copy(fontSize = 24.sp), color = c.text, maxLines = 1)
        Text(label.uppercase(), style = HudLabel.copy(fontSize = 10.sp, letterSpacing = 1.sp), color = c.textSecondary, maxLines = 2)
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = Dn.c
    GlassCard(onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, c.accent)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = c.text)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 2)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.textSecondary)
        }
    }
}
