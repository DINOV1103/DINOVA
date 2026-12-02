package uz.dinova.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uz.dinova.app.AppContainer
import uz.dinova.app.BuildConfig
import uz.dinova.app.core.COMMON_ZONES
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.core.Strings
import uz.dinova.app.data.AppSettings
import uz.dinova.app.data.ClockMode
import uz.dinova.app.data.SoundMode
import uz.dinova.app.data.ThemeMode
import uz.dinova.app.notify.WorkScheduler
import uz.dinova.app.ui.ConfirmDialog
import uz.dinova.app.ui.DinovaLogo
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.DnSwitch
import uz.dinova.app.ui.DnTextField
import uz.dinova.app.ui.DnTopBar
import uz.dinova.app.ui.GlassCard
import uz.dinova.app.ui.IconBadge
import uz.dinova.app.ui.PillChip
import uz.dinova.app.ui.SectionHeader
import uz.dinova.app.ui.dinovaViewModel
import uz.dinova.app.ui.stateIn
import java.time.ZoneId

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings = c.settings.settings.stateIn(this, AppSettings())

    fun update(transform: (AppSettings) -> AppSettings) = viewModelScope.launch { c.settings.update(transform) }

    fun setLanguage(lang: String) = viewModelScope.launch {
        c.settings.update { it.copy(language = lang) }
        c.notifier.ensureChannels(Strings.of(lang))
    }

    fun setTimezone(zone: String) = viewModelScope.launch {
        c.settings.update { it.copy(timezone = zone) }
        c.taskRepository.recomputeAll()
        c.alarmRepository.rescheduleAll()
        WorkScheduler.ensure(c.context, c.settings.current())
    }

    fun setLocation(context: Context, enabled: Boolean, fallback: String) = viewModelScope.launch {
        if (!enabled) {
            c.settings.update { it.copy(useLocation = false) }
            return@launch
        }
        val loc = LocationHelper.current(context) ?: return@launch
        val name = LocationHelper.cityName(context, loc) ?: fallback
        c.settings.update { it.copy(useLocation = true, cityName = name, cityLat = loc.latitude, cityLon = loc.longitude) }
        c.weatherRepository.refresh(name, loc.latitude, loc.longitude)
    }

    fun testNotification() = viewModelScope.launch { c.notifier.showTest() }
    fun canExact() = c.scheduler.canExact()
    fun canFullScreen() = c.notifier.canUseFullScreen()
    fun canPost() = c.notifier.canPost()

    fun export(uri: Uri, onDone: (Result<Int>) -> Unit) = viewModelScope.launch { onDone(c.backupRepository.export(uri)) }
    fun import(uri: Uri, onDone: (Result<Int>) -> Unit) = viewModelScope.launch { onDone(c.backupRepository.import(uri)) }
}

@Composable
fun SettingsScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val vm = dinovaViewModel { SettingsViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val context = LocalContext.current
    val st by vm.settings.collectAsStateWithLifecycle()

    var dialog by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    // Ruxsatlar holatini ekranga qaytganda yangilash
    var permTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { permTick++ }
    }
    val canPost = remember(permTick) { vm.canPost() }
    val canExact = remember(permTick) { vm.canExact() }
    val canFull = remember(permTick) { vm.canFullScreen() }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permTick++ }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.setLocation(context, true, s.currentLocation) else toast(s.locationFailed)
    }
    val ringtonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri: Uri? = r.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            if (uri != null) {
                val title = runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull() ?: ""
                vm.update { it.copy(toneUri = uri.toString(), toneName = title, soundMode = SoundMode.SOUND) }
            } else {
                vm.update { it.copy(toneUri = "", toneName = "") }
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.export(uri) { r -> toast(if (r.isSuccess) s.backupDone(r.getOrDefault(0)) else s.backupFailed) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImport = uri
    }

    fun openAppNotificationSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        }
    }

    Column(Modifier.fillMaxSize()) {
        DnTopBar(s.settings, onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // ---- Profil va ko'rinish ----
            item { SectionHeader(s.sectionGeneral) }
            item {
                GlassCard(padding = 6.dp) {
                    SettingRow(Icons.Rounded.Person, s.yourName, st.userName.ifBlank { s.notSet }, c.primary) { dialog = "name" }
                    SettingRow(Icons.Rounded.Language, s.language, s.languageName(st.language), c.accent) { dialog = "language" }
                    SettingRow(Icons.Rounded.DarkMode, s.theme, s.themeName(st.theme), c.primary) { dialog = "theme" }
                    SettingRow(Icons.Rounded.Schedule, s.clockStyle, s.clockModeName(st.clockMode), c.accent) { dialog = "clock" }
                }
            }

            // ---- Bildirishnomalar ----
            item { SectionHeader(s.sectionNotifications) }
            item {
                GlassCard(padding = 6.dp) {
                    SettingSwitch(Icons.Rounded.Notifications, s.notifications, s.notificationsHint, c.primary, st.notificationsEnabled) { on ->
                        vm.update { it.copy(notificationsEnabled = on) }
                    }
                    if (!canPost) {
                        SettingRow(Icons.Rounded.Warning, s.permissionNotifications, s.tapToGrant, c.error) {
                            if (Build.VERSION.SDK_INT >= 33 &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                            ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else openAppNotificationSettings()
                        }
                    } else {
                        SettingRow(Icons.Rounded.CheckCircle, s.permissionNotifications, s.granted, c.success) { openAppNotificationSettings() }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingRow(Icons.Rounded.Alarm, s.exactAlarms, if (canExact) s.granted else s.exactAlarmWarning, if (canExact) c.success else c.error) {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packageName)))
                            }
                        }
                    }
                    if (Build.VERSION.SDK_INT >= 34) {
                        SettingRow(Icons.Rounded.PhoneAndroid, s.fullScreenAlarms, if (canFull) s.granted else s.fullScreenWarning, if (canFull) c.success else c.warning) {
                            runCatching {
                                context.startActivity(Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", Uri.parse("package:" + context.packageName)))
                            }
                        }
                    }
                    SettingRow(Icons.Rounded.BatteryAlert, s.batteryOptimization, s.batteryOptimizationHint, c.warning) {
                        runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    }
                    SettingRow(Icons.Rounded.NotificationsActive, s.testNotification, s.testNotificationHint, c.accent) { vm.testNotification() }
                }
            }

            // ---- Ovoz ----
            item { SectionHeader(s.sectionSound) }
            item {
                GlassCard {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoundMode.values().forEach { m ->
                            PillChip(s.soundModeName(m), st.soundMode == m, { vm.update { it.copy(soundMode = m) } })
                        }
                    }
                    if (st.soundMode == SoundMode.SOUND) {
                        Spacer(Modifier.height(6.dp))
                        SettingRow(Icons.Rounded.LibraryMusic, s.notificationTone, st.toneName.ifBlank { s.defaultTone }, c.primary) {
                            val i = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, s.notificationTone)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                if (st.toneUri.isNotBlank()) putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(st.toneUri))
                            }
                            runCatching { ringtonePicker.launch(i) }
                        }
                    }
                }
            }

            // ---- Sana va vaqt ----
            item { SectionHeader(s.sectionDateTime) }
            item {
                GlassCard(padding = 6.dp) {
                    SettingSwitch(Icons.Rounded.Schedule, s.format24h, if (st.use24h) "14:30" else "2:30 PM", c.accent, st.use24h) { on ->
                        vm.update { it.copy(use24h = on) }
                    }
                    SettingRow(Icons.Rounded.Public, s.timezone, st.timezone, c.success) { dialog = "zone" }
                    SettingRow(Icons.Rounded.CalendarToday, s.weekStart, if (st.weekStartsMonday) s.monday else s.sunday, c.primary) {
                        vm.update { it.copy(weekStartsMonday = !it.weekStartsMonday) }
                    }
                }
            }

            // ---- Joylashuv ----
            item { SectionHeader(s.sectionLocation) }
            item {
                GlassCard(padding = 6.dp) {
                    SettingSwitch(Icons.Rounded.LocationOn, s.useLocation, st.cityName, c.accent, st.useLocation) { on ->
                        if (!on) vm.setLocation(context, false, s.currentLocation)
                        else if (LocationHelper.hasPermission(context)) vm.setLocation(context, true, s.currentLocation)
                        else locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                    SettingRow(Icons.Rounded.Public, s.changeCity, st.cityName, c.primary) { onOpen("weather") }
                }
            }

            // ---- Ma'lumotlar ----
            item { SectionHeader(s.sectionData) }
            item {
                GlassCard(padding = 6.dp) {
                    SettingRow(Icons.Rounded.CloudUpload, s.backup, s.backupHint, c.success) {
                        exportLauncher.launch("dinova-backup-${java.time.LocalDate.now()}.json")
                    }
                    SettingRow(Icons.Rounded.CloudDownload, s.restore, s.restoreHint, c.warning) {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                    }
                }
            }

            // ---- Ilova haqida ----
            item { SectionHeader(s.sectionAbout) }
            item {
                GlassCard(padding = 6.dp) {
                    SettingRow(Icons.Rounded.Info, s.aboutDinova, "v${BuildConfig.VERSION_NAME}", c.primary) { onOpen("about") }
                    SettingRow(Icons.Rounded.PrivacyTip, s.privacyPolicy, s.privacyShort, c.accent) { onOpen("privacy") }
                }
            }
        }
    }

    when (dialog) {
        "name" -> {
            var name by remember { mutableStateOf(st.userName) }
            AlertDialog(
                onDismissRequest = { dialog = null },
                containerColor = c.card,
                title = { Text(s.yourName) },
                text = { DnTextField(name, { name = it.take(30) }, s.yourName, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)) },
                confirmButton = { TextButton(onClick = { vm.update { it.copy(userName = name.trim()) }; dialog = null }) { Text(s.save, color = c.primary) } },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text(s.cancel, color = c.textSecondary) } },
            )
        }
        "language" -> ChoiceDialog(
            title = s.language,
            options = listOf("uz", "ru", "en"),
            selected = st.language,
            label = { s.languageName(it) },
            onDismiss = { dialog = null },
            onPick = { vm.setLanguage(it) }
        )
        "theme" -> ChoiceDialog(
            title = s.theme,
            options = ThemeMode.values().toList(),
            selected = st.theme,
            label = { s.themeName(it) },
            onDismiss = { dialog = null },
            onPick = { m -> vm.update { it.copy(theme = m) } }
        )
        "clock" -> ChoiceDialog(
            title = s.clockStyle,
            options = ClockMode.values().toList(),
            selected = st.clockMode,
            label = { s.clockModeName(it) },
            onDismiss = { dialog = null },
            onPick = { m -> vm.update { it.copy(clockMode = m) } }
        )
        "zone" -> {
            val device = ZoneId.systemDefault().id
            val zones = (listOf(device) + COMMON_ZONES).distinct()
            ChoiceDialog(
                title = s.timezone,
                options = zones,
                selected = st.timezone,
                label = { z -> if (z == device) "$z (${s.deviceZone})" else z },
                onDismiss = { dialog = null },
                onPick = { vm.setTimezone(it) }
            )
        }
    }

    pendingImport?.let { uri ->
        ConfirmDialog(
            title = s.restore,
            text = s.restoreConfirm,
            confirm = s.restore,
            destructive = true,
            onConfirm = { vm.import(uri) { r -> toast(if (r.isSuccess) s.restoreDone(r.getOrDefault(0)) else s.restoreFailed) } },
            onDismiss = { pendingImport = null }
        )
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onDismiss: () -> Unit,
    onPick: (T) -> Unit,
) {
    val c = Dn.c
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                options.forEach { o ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPick(o); onDismiss() }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = o == selected, onClick = { onPick(o); onDismiss() }, colors = RadioButtonDefaults.colors(selectedColor = c.primary))
                        Text(label(o), color = c.text, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(s.close, color = c.textSecondary) } },
    )
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, value: String, tint: Color, onClick: () -> Unit) {
    val c = Dn.c
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, tint, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.text)
            Text(value, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.textMuted)
    }
}

@Composable
private fun SettingSwitch(icon: ImageVector, title: String, value: String, tint: Color, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = Dn.c
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onChange(!checked) }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, tint, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.text)
            Text(value, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DnSwitch(checked, onChange)
    }
}

// =====================================================================
//  Ilova haqida va Maxfiylik siyosati
// =====================================================================

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    Column(Modifier.fillMaxSize()) {
        DnTopBar(s.aboutDinova, onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                GlassCard(glow = true, padding = 24.dp) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        DinovaLogo(size = 120.dp)
                        Spacer(Modifier.height(8.dp))
                        Text("DINOVA", style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 8.sp), fontWeight = FontWeight.Bold, color = c.text)
                        Text("Smart Life Assistant", style = MaterialTheme.typography.titleSmall, color = c.textSecondary)
                        Spacer(Modifier.height(8.dp))
                        Text(s.slogan, style = MaterialTheme.typography.bodyLarge, color = c.text, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelMedium, color = c.textMuted)
                    }
                }
            }
            item {
                GlassCard {
                    Text(s.aboutText, style = MaterialTheme.typography.bodyMedium, color = c.text)
                }
            }
            item { SectionHeader(s.features) }
            items(s.featureList) { f ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                    Box(Modifier.size(6.dp).clip(RoundedCornerShape(50)).background(c.accent))
                    Spacer(Modifier.width(10.dp))
                    Text(f, style = MaterialTheme.typography.bodyMedium, color = c.text)
                }
            }
            item { SectionHeader(s.dataSources) }
            item {
                GlassCard {
                    Text(s.dataSourcesText, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                }
            }
            item {
                Text("© 2026 DINOVA", style = MaterialTheme.typography.labelSmall, color = c.textMuted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    Column(Modifier.fillMaxSize()) {
        DnTopBar(s.privacyPolicy, onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(s.privacySections) { (title, body) ->
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(title, style = MaterialTheme.typography.titleSmall, color = c.text)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                }
            }
        }
    }
}
