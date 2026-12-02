package uz.dinova.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.data.AppSettings
import uz.dinova.app.data.TaskEntity
import uz.dinova.app.ui.screens.AboutScreen
import uz.dinova.app.ui.screens.AlarmsScreen
import uz.dinova.app.ui.screens.AllTasksScreen
import uz.dinova.app.ui.screens.AnalyticsScreen
import uz.dinova.app.ui.screens.CalendarScreen
import uz.dinova.app.ui.screens.CurrencyScreen
import uz.dinova.app.ui.screens.GoalsScreen
import uz.dinova.app.ui.screens.HabitsScreen
import uz.dinova.app.ui.screens.HomeScreen
import uz.dinova.app.ui.screens.MoreScreen
import uz.dinova.app.ui.screens.NoteEditScreen
import uz.dinova.app.ui.screens.NotesScreen
import uz.dinova.app.ui.screens.NotificationsScreen
import uz.dinova.app.ui.screens.PomodoroScreen
import uz.dinova.app.ui.screens.PrivacyScreen
import uz.dinova.app.ui.screens.SettingsScreen
import uz.dinova.app.ui.screens.ShoppingScreen
import uz.dinova.app.ui.screens.SpecialDatesScreen
import uz.dinova.app.ui.screens.WaterScreen
import uz.dinova.app.ui.screens.WeatherScreen

object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val CURRENCY = "currency"
    const val WEATHER = "weather"
    const val MORE = "more"
    val BOTTOM = setOf(HOME, CALENDAR, CURRENCY, WEATHER, MORE)
}

/** Bildirishnoma yoki tashqi intent'dan kelgan amal. */
sealed interface PendingAction {
    data class OpenTask(val id: Long) : PendingAction
    data class Reschedule(val id: Long) : PendingAction
    data class OpenRoute(val route: String) : PendingAction
}

private data class NavItem(val route: String, val icon: ImageVector, val label: String)

@Composable
fun DinovaRoot(pending: PendingAction?, onPendingConsumed: () -> Unit) {
    val nav = rememberNavController()
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = route == null || route in Routes.BOTTOM

    var openTaskId by remember { mutableStateOf<Long?>(null) }
    var rescheduleTask by remember { mutableStateOf<TaskEntity?>(null) }

    LaunchedEffect(pending) {
        when (val p = pending) {
            is PendingAction.OpenTask -> {
                nav.switchTab(Routes.HOME)
                openTaskId = p.id
            }
            is PendingAction.Reschedule -> {
                container.notifier.cancelTask(p.id)
                rescheduleTask = container.taskRepository.get(p.id)
            }
            is PendingAction.OpenRoute -> {
                val r = if (p.route == "dates") "dates/0" else p.route
                if (r in Routes.BOTTOM) nav.switchTab(r) else runCatching { nav.navigate(r) }
            }
            null -> Unit
        }
        if (pending != null) onPendingConsumed()
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = showBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                DinovaBottomBar(route ?: Routes.HOME) { nav.switchTab(it) }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()),
            enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 10 } },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(160)) + slideOutHorizontally(tween(240)) { it / 10 } },
        ) {
            val back: () -> Unit = { nav.popBackStack() }
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenNotifications = { nav.navigate("notifications") },
                    onOpenTasks = { nav.navigate("tasks") },
                    onOpenWeather = { nav.switchTab(Routes.WEATHER) },
                    onOpenCurrency = { nav.switchTab(Routes.CURRENCY) },
                    onOpenSettings = { nav.navigate("settings") },
                    openTaskId = openTaskId,
                    onOpenTaskConsumed = { openTaskId = null },
                )
            }
            composable(Routes.CALENDAR) { CalendarScreen() }
            composable(Routes.CURRENCY) { CurrencyScreen() }
            composable(Routes.WEATHER) { WeatherScreen() }
            composable(Routes.MORE) { MoreScreen(onOpen = { nav.navigate(it) }) }

            composable("tasks") { Sub { AllTasksScreen(back) } }
            composable("notifications") { Sub { NotificationsScreen(back) } }
            composable("analytics") { Sub { AnalyticsScreen(back) } }
            composable("settings") {
                Sub {
                    SettingsScreen(back) { r ->
                        if (r in Routes.BOTTOM) nav.switchTab(r) else nav.navigate(r)
                    }
                }
            }
            composable("notes") { Sub { NotesScreen(back) { id -> nav.navigate("note/$id") } } }
            composable("note/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                Sub { NoteEditScreen(entry.arguments?.getLong("id") ?: 0L, back) }
            }
            composable("goals") { Sub { GoalsScreen(back) } }
            composable("habits") { Sub { HabitsScreen(back) } }
            composable("water") { Sub { WaterScreen(back) } }
            composable("dates/{tab}", arguments = listOf(navArgument("tab") { type = NavType.IntType })) { entry ->
                Sub { SpecialDatesScreen(entry.arguments?.getInt("tab") ?: 0, back) }
            }
            composable("pomodoro") { Sub { PomodoroScreen(back) } }
            composable("shopping") { Sub { ShoppingScreen(back) } }
            composable("alarms") { Sub { AlarmsScreen(back) } }
            composable("about") { Sub { AboutScreen(back) } }
            composable("privacy") { Sub { PrivacyScreen(back) } }
        }
    }

    rescheduleTask?.let { t ->
        RescheduleDialog(t, onDismiss = { rescheduleTask = null }) { d, tm ->
            scope.launch { container.taskRepository.moveTo(t.id, d, tm) }
        }
    }
}

/** Pastki menyusiz ekranlar uchun tizim navigatsiya paneli bo'shlig'i. */
@Composable
private fun Sub(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().navigationBarsPadding()) { content() }
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun DinovaBottomBar(current: String, onSelect: (String) -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    val items = listOf(
        NavItem(Routes.HOME, Icons.Rounded.Home, s.navHome),
        NavItem(Routes.CALENDAR, Icons.Rounded.CalendarToday, s.navCalendar),
        NavItem(Routes.CURRENCY, Icons.Rounded.CurrencyExchange, s.navCurrency),
        NavItem(Routes.WEATHER, Icons.Rounded.WbSunny, s.navWeather),
        NavItem(Routes.MORE, Icons.Rounded.GridView, s.navMore),
    )
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(20.dp, shape, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = c.primary.copy(alpha = 0.25f))
                .clip(shape)
                .background(if (c.isDark) c.card.copy(alpha = 0.97f) else c.card)
                .border(1.dp, c.sheen, shape)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = current == item.route
                val weight by animateFloatAsState(if (selected) 1.9f else 1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow), label = "w")
                val iconScale by animateFloatAsState(if (selected) 1.08f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "s")
                val pill = RoundedCornerShape(18.dp)
                Box(
                    Modifier
                        .weight(weight)
                        .height(52.dp)
                        .clip(pill)
                        .then(
                            if (selected) Modifier
                                .background(c.elevated)
                                .border(1.dp, c.accent.copy(alpha = 0.35f), pill)
                                .drawWithContent {
                                    drawContent()
                                    val w = size.width * 0.34f
                                    drawLine(
                                        c.accent,
                                        androidx.compose.ui.geometry.Offset((size.width - w) / 2, 1.dp.toPx()),
                                        androidx.compose.ui.geometry.Offset((size.width + w) / 2, 1.dp.toPx()),
                                        2.dp.toPx(),
                                        androidx.compose.ui.graphics.StrokeCap.Round
                                    )
                                }
                            else Modifier
                        )
                        .clickable(role = Role.Tab) { onSelect(item.route) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            item.icon,
                            contentDescription = item.label,
                            tint = if (selected) c.accent else c.textSecondary,
                            modifier = Modifier.size(22.dp).scale(iconScale)
                        )
                        AnimatedVisibility(
                            visible = selected,
                            enter = fadeIn() + expandHorizontally(),
                            exit = fadeOut() + shrinkHorizontally()
                        ) {
                            Text(
                                item.label,
                                color = c.text,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================
//  Birinchi ishga tushirish (Onboarding)
// =====================================================================

@Composable
fun OnboardingScreen(settings: AppSettings, onFinish: (name: String, lang: String) -> Unit, onLanguage: (String) -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf(settings.userName) }
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifGranted = it }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        DinovaLogo(size = 140.dp)
        Text("DINOVA", style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 8.sp), fontWeight = FontWeight.Bold, color = c.text)
        Text(s.slogan, style = MaterialTheme.typography.titleMedium, color = c.textSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text(s.onboardingTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(4.dp))
            Text(s.onboardingText, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("uz", "ru", "en").forEach { l ->
                    PillChip(s.languageName(l), settings.language == l, { onLanguage(l) })
                }
            }
            Spacer(Modifier.height(14.dp))
            DnTextField(
                name, { name = it.take(30) }, s.yourName,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
        }
        if (!notifGranted && Build.VERSION.SDK_INT >= 33) {
            GlassCard(Modifier.fillMaxWidth(), onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.NotificationsActive, c.accent)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.allowNotifications, style = MaterialTheme.typography.titleSmall, color = c.text)
                        Text(s.allowNotificationsHint, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                }
            }
        }
        GradientButton(
            s.getStarted,
            { onFinish(name.trim(), settings.language) },
            Modifier.fillMaxWidth(),
            icon = Icons.AutoMirrored.Rounded.ArrowForward
        )
        Spacer(Modifier.height(12.dp))
    }
}
