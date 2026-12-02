package uz.dinova.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Toys
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import uz.dinova.app.AppContainer
import uz.dinova.app.core.Fmt
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.core.toLocalDate
import uz.dinova.app.core.toLocalTime
import uz.dinova.app.data.AppSettings
import uz.dinova.app.data.GeoPlace
import uz.dinova.app.data.WeatherData
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.DnTextField
import uz.dinova.app.ui.DnTopBar
import uz.dinova.app.ui.EmptyState
import uz.dinova.app.ui.FreshnessBadge
import uz.dinova.app.ui.GlassCard
import uz.dinova.app.ui.IconBadge
import uz.dinova.app.ui.InfoBanner
import uz.dinova.app.ui.LocalAppSettings
import uz.dinova.app.ui.NumberStyle
import uz.dinova.app.ui.SectionHeader
import uz.dinova.app.ui.SkeletonBox
import uz.dinova.app.ui.SoftButton
import uz.dinova.app.ui.WeatherGlyph
import uz.dinova.app.ui.dinovaViewModel
import uz.dinova.app.ui.stateIn
import uz.dinova.app.ui.weatherIcon
import uz.dinova.app.ui.weatherTint
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale
import kotlin.coroutines.resume

/** Joylashuv: Google Play xizmatlarisiz, tizim LocationManager orqali. */
object LocationHelper {
    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun current(context: Context): Location? = withContext(Dispatchers.Main) {
        if (!hasPermission(context)) return@withContext null
        val lm = context.getSystemService(LocationManager::class.java) ?: return@withContext null
        val provider = when {
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return@withContext null
        }
        val last = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        if (last != null && System.currentTimeMillis() - last.time < 30 * 60_000L) return@withContext last
        val fresh = withTimeoutOrNull(15_000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                LocationManagerCompat.getCurrentLocation(
                    lm, provider, signal, ContextCompat.getMainExecutor(context)
                ) { loc -> if (cont.isActive) cont.resume(loc) }
            }
        }
        fresh ?: last
    }

    @Suppress("DEPRECATION")
    suspend fun cityName(context: Context, loc: Location): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        runCatching {
            Geocoder(context, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)
                ?.firstOrNull()?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
        }.getOrNull()
    }
}

class WeatherViewModel(private val c: AppContainer) : ViewModel() {
    val data: StateFlow<WeatherData?> = c.weatherRepository.data
    val settings: StateFlow<AppSettings> = c.settings.settings.stateIn(this, AppSettings())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow(false)
    val results = MutableStateFlow<List<GeoPlace>>(emptyList())
    val searching = MutableStateFlow(false)
    val searchError = MutableStateFlow(false)
    val locating = MutableStateFlow(false)
    val locationFailed = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            val st = c.settings.current()
            val w = data.value
            val stale = w == null || System.currentTimeMillis() - w.fetchedAt > 20 * 60_000L ||
                w.city != st.cityName || w.lat != st.cityLat
            if (stale) refreshNow()
        }
    }

    private suspend fun refreshNow() {
        loading.value = true
        val st = c.settings.current()
        error.value = c.weatherRepository.refresh(st.cityName, st.cityLat, st.cityLon).isFailure
        loading.value = false
    }

    fun refresh() { viewModelScope.launch { refreshNow() } }

    fun search(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            searching.value = true
            val r = c.weatherRepository.search(query, c.settings.current().language)
            searchError.value = r.isFailure
            results.value = r.getOrDefault(emptyList())
            searching.value = false
        }
    }

    fun choose(place: GeoPlace) {
        viewModelScope.launch {
            c.settings.update { it.copy(cityName = place.name, cityLat = place.lat, cityLon = place.lon, useLocation = false) }
            results.value = emptyList()
            refreshNow()
        }
    }

    fun useLocation(context: Context, fallbackName: String) {
        viewModelScope.launch {
            locating.value = true
            locationFailed.value = false
            val loc = LocationHelper.current(context)
            if (loc == null) {
                locationFailed.value = true
            } else {
                val name = LocationHelper.cityName(context, loc) ?: fallbackName
                c.settings.update { it.copy(cityName = name, cityLat = loc.latitude, cityLon = loc.longitude, useLocation = true) }
                refreshNow()
            }
            locating.value = false
        }
    }
}

@Composable
fun WeatherScreen() {
    val vm = dinovaViewModel { WeatherViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    val context = LocalContext.current
    val data by vm.data.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val locating by vm.locating.collectAsStateWithLifecycle()
    val locationFailed by vm.locationFailed.collectAsStateWithLifecycle()
    var cityDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.useLocation(context, s.currentLocation) else vm.locationFailed.value = true
    }
    fun requestLocation() {
        if (LocationHelper.hasPermission(context)) vm.useLocation(context, s.currentLocation)
        else permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    Column(Modifier.fillMaxSize()) {
        DnTopBar(title = s.weather, subtitle = settings.cityName) {
            IconButton(onClick = { cityDialog = true }) {
                Icon(Icons.Rounded.Search, contentDescription = s.changeCity, tint = c.text)
            }
            IconButton(onClick = { requestLocation() }, enabled = !locating) {
                if (locating) CircularProgressIndicator(Modifier.size(20.dp), color = c.accent, strokeWidth = 2.dp)
                else Icon(Icons.Rounded.MyLocation, contentDescription = s.myLocation, tint = c.accent)
            }
        }
        PullToRefreshBox(isRefreshing = loading, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (locationFailed) item { InfoBanner(s.locationFailed, icon = Icons.Rounded.LocationOn) }
                val w = data
                if (error && w != null) item { InfoBanner(s.offlineShowingCached) }
                if (w == null) {
                    item {
                        GlassCard {
                            if (loading) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        SkeletonBox(Modifier.width(110.dp).height(14.dp))
                                        Spacer(Modifier.height(12.dp))
                                        SkeletonBox(Modifier.width(120.dp).height(52.dp))
                                        Spacer(Modifier.height(12.dp))
                                        SkeletonBox(Modifier.width(150.dp).height(14.dp))
                                    }
                                    SkeletonBox(Modifier.size(96.dp), corner = 48.dp)
                                }
                            } else {
                                EmptyState(Icons.Rounded.WbSunny, s.weatherUnavailable, s.checkInternet)
                                SoftButton(s.retry, { vm.refresh() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Refresh)
                            }
                        }
                    }
                } else {
                    item { CurrentWeatherCard(w) }
                    item { DetailsGrid(w) }
                    item { SectionHeader(s.hourlyForecast) }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(w.hourly) { h ->
                                val t = runCatching { LocalDateTime.parse(h.time) }.getOrNull()
                                GlassCard(padding = 12.dp, modifier = Modifier.width(76.dp)) {
                                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            if (h == w.hourly.first()) s.now else t?.let { Fmt.time(it.toLocalTime(), settings.use24h) } ?: "",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.textSecondary,
                                            maxLines = 1
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Icon(weatherIcon(h.code, h.isDay), contentDescription = s.weatherDesc(h.code), tint = weatherTint(h.code, h.isDay), modifier = Modifier.size(26.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text(Fmt.temp(h.temp), style = MaterialTheme.typography.titleMedium, color = c.text)
                                        val p = h.precip
                                        if (p != null && p > 0) {
                                            Text("$p%", style = MaterialTheme.typography.labelSmall, color = c.accent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { SectionHeader(s.fiveDayForecast) }
                    item {
                        GlassCard {
                            val days = w.daily.take(5)
                            val gMin = days.minOfOrNull { it.min } ?: 0.0
                            val gMax = days.maxOfOrNull { it.max } ?: 1.0
                            val today = LocalDate.now(settings.zone)
                            days.forEachIndexed { i, d ->
                                val date = runCatching { LocalDate.parse(d.date) }.getOrNull()
                                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        date?.let { s.relativeDay(it, today) } ?: d.date,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = c.text,
                                        modifier = Modifier.width(92.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(weatherIcon(d.code, true), contentDescription = s.weatherDesc(d.code), tint = weatherTint(d.code, true), modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        d.precip?.takeIf { it > 0 }?.let { "$it%" } ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.accent,
                                        modifier = Modifier.width(34.dp)
                                    )
                                    Text(Fmt.temp(d.min), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.width(36.dp))
                                    TempBar(d.min, d.max, gMin, gMax, Modifier.weight(1f))
                                    Text(Fmt.temp(d.max), style = MaterialTheme.typography.bodyMedium, color = c.text, modifier = Modifier.padding(start = 8.dp).width(36.dp))
                                }
                                if (i < days.lastIndex) Spacer(Modifier.height(1.dp))
                            }
                        }
                    }
                    item {
                        val stamp = s.shortDate(w.fetchedAt.toLocalDate(settings.zone)) + " " +
                            Fmt.time(w.fetchedAt.toLocalTime(settings.zone), settings.use24h)
                        val cached = error || System.currentTimeMillis() - w.fetchedAt > 60 * 60_000L
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FreshnessBadge(if (cached) s.cachedAt(stamp) else s.updatedAt(stamp), cached = cached)
                            Spacer(Modifier.width(8.dp))
                            Text("Open-Meteo", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                        }
                    }
                }
            }
        }
    }

    if (cityDialog) {
        CityDialog(vm, onDismiss = { cityDialog = false })
    }
}

@Composable
private fun CurrentWeatherCard(w: WeatherData) {
    val c = Dn.c
    val s = LocalStrings.current
    val today = w.daily.firstOrNull()
    GlassCard(glow = true, padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(w.city, style = MaterialTheme.typography.titleSmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    Fmt.temp(w.current.temp),
                    style = NumberStyle.copy(fontSize = 62.sp, fontWeight = FontWeight.SemiBold),
                    color = c.text
                )
                Text(s.weatherDesc(w.current.code), style = MaterialTheme.typography.titleMedium, color = c.text)
                Text("${s.feelsLike} ${Fmt.temp(w.current.feelsLike)}", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                if (today != null) {
                    Text("${s.max} ${Fmt.temp(today.max)} · ${s.min} ${Fmt.temp(today.min)}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
            }
            WeatherGlyph(w.current.code, w.current.isDay, Modifier.size(112.dp), bg = c.card)
        }
    }
}

@Composable
private fun DetailsGrid(w: WeatherData) {
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    val today = w.daily.firstOrNull()
    fun clock(iso: String?): String =
        iso?.let { runCatching { Fmt.time(LocalDateTime.parse(it).toLocalTime(), settings.use24h) }.getOrNull() } ?: "—"
    val tiles = listOf(
        Triple(Icons.Rounded.Opacity, s.humidity, w.current.humidity?.let { "$it%" } ?: "—"),
        Triple(Icons.Rounded.Toys, s.wind, w.current.wind?.let { s.windValue(it) } ?: "—"),
        Triple(Icons.Rounded.Speed, s.pressure, w.current.pressureHpa?.let { s.pressureValue(it) } ?: "—"),
        Triple(Icons.Rounded.WbTwilight, s.sunrise, clock(today?.sunrise)),
        Triple(Icons.Rounded.NightsStay, s.sunset, clock(today?.sunset)),
        Triple(Icons.Rounded.BeachAccess, s.precipitation, today?.precip?.let { "$it%" } ?: "—"),
    )
    val colors = listOf(c.accent, c.accent, c.accent, c.accent, c.primary, c.accent)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(3).forEachIndexed { row, chunk ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                chunk.forEachIndexed { i, (icon, label, value) ->
                    DetailTile(icon, label, value, colors[row * 3 + i], Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DetailTile(icon: ImageVector, label: String, value: String, tint: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    val c = Dn.c
    GlassCard(modifier, padding = 12.dp) {
        IconBadge(icon, tint, size = 32.dp)
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TempBar(min: Double, max: Double, gMin: Double, gMax: Double, modifier: Modifier) {
    val c = Dn.c
    val range = (gMax - gMin).takeIf { it > 0 } ?: 1.0
    val start = ((min - gMin) / range).toFloat().coerceIn(0f, 1f)
    val end = ((max - gMin) / range).toFloat().coerceIn(start, 1f)
    Box(
        modifier
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(c.textMuted.copy(alpha = 0.18f))
    ) {
        Row(Modifier.fillMaxWidth()) {
            if (start > 0f) Spacer(Modifier.weight(start))
            Box(
                Modifier
                    .weight((end - start).coerceAtLeast(0.04f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(c.primary, c.accent)))
            )
            if (end < 1f) Spacer(Modifier.weight(1f - end))
        }
    }
}

@Composable
private fun CityDialog(vm: WeatherViewModel, onDismiss: () -> Unit) {
    val c = Dn.c
    val s = LocalStrings.current
    var query by remember { mutableStateOf("") }
    val results by vm.results.collectAsStateWithLifecycle()
    val searching by vm.searching.collectAsStateWithLifecycle()
    val searchError by vm.searchError.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        shape = RoundedCornerShape(28.dp),
        title = { Text(s.changeCity) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DnTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = s.cityName,
                    leadingIcon = Icons.Rounded.Search,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.search(query) }),
                )
                SoftButton(s.search, { vm.search(query) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Search, enabled = !searching)
                if (searching) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.primary) }
                }
                if (searchError) Text(s.checkInternet, color = c.error, style = MaterialTheme.typography.bodySmall)
                LazyColumn(Modifier.heightIn(max = 260.dp)) {
                    items(results) { p ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { vm.choose(p); onDismiss() }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, color = c.text)
                                Text(
                                    listOf(p.region, p.country).filter { it.isNotBlank() }.joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close, color = c.textSecondary) } },
    )
}
