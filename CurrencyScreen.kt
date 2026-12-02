package uz.dinova.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import kotlinx.coroutines.launch
import uz.dinova.app.AppContainer
import uz.dinova.app.core.CurrencyMath
import uz.dinova.app.core.Fmt
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.core.toLocalDate
import uz.dinova.app.core.toLocalTime
import uz.dinova.app.data.CurrencyRateEntity
import uz.dinova.app.data.CurrencyRepository
import uz.dinova.app.data.changePercent
import uz.dinova.app.data.perUnit
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.DnTextField
import uz.dinova.app.ui.DnTopBar
import uz.dinova.app.ui.EmptyState
import uz.dinova.app.ui.GlassCard
import uz.dinova.app.ui.InfoBanner
import uz.dinova.app.ui.LineChart
import uz.dinova.app.ui.LocalAppSettings
import uz.dinova.app.ui.PillChip
import uz.dinova.app.ui.SectionHeader
import uz.dinova.app.ui.SoftButton
import uz.dinova.app.ui.dinovaViewModel
import uz.dinova.app.ui.stateIn
import java.time.LocalDate

val CURRENCY_FLAGS = mapOf(
    "UZS" to "🇺🇿", "USD" to "🇺🇸", "EUR" to "🇪🇺", "RUB" to "🇷🇺",
    "GBP" to "🇬🇧", "KZT" to "🇰🇿", "CNY" to "🇨🇳",
)

class CurrencyViewModel(private val c: AppContainer) : ViewModel() {
    val rates: StateFlow<List<CurrencyRateEntity>> = c.currencyRepository.observeLatest().stateIn(this, emptyList())
    val refreshing = MutableStateFlow(false)
    val error = MutableStateFlow(false)
    val selected = MutableStateFlow("USD")
    val range = MutableStateFlow(30)
    val historyLoading = MutableStateFlow(false)
    val historyError = MutableStateFlow(false)

    val history: StateFlow<List<CurrencyRateEntity>> = combine(selected, range) { code, days -> code to days }
        .flatMapLatest { (code, days) ->
            val from = LocalDate.now(c.settings.current().zone).minusDays(days.toLong()).toEpochDay()
            c.currencyRepository.observeHistory(code, from)
        }.stateIn(this, emptyList())

    val amount = MutableStateFlow("100")
    val from = MutableStateFlow("USD")
    val to = MutableStateFlow("UZS")

    init {
        refresh()
        viewModelScope.launch {
            combine(selected, range) { code, days -> code to days }.collect { (code, days) -> loadHistory(code, days) }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            refreshing.value = true
            error.value = c.currencyRepository.refresh().isFailure
            refreshing.value = false
        }
    }

    private suspend fun loadHistory(code: String, days: Int) {
        historyLoading.value = true
        historyError.value = c.currencyRepository.loadHistory(code, days).isFailure
        historyLoading.value = false
    }

    fun select(code: String) { selected.value = code }
    fun setRange(days: Int) { range.value = days }
    fun swap() { val f = from.value; from.value = to.value; to.value = f }

    companion object {
        fun rateOf(code: String, rates: List<CurrencyRateEntity>): Double? =
            if (code == "UZS") 1.0 else rates.firstOrNull { it.code == code }?.perUnit()

        fun convert(amount: Double, from: String, to: String, rates: List<CurrencyRateEntity>): Double? {
            val rf = rateOf(from, rates) ?: return null
            val rt = rateOf(to, rates) ?: return null
            return CurrencyMath.convert(amount, rf, rt)
        }
    }
}

@Composable
fun CurrencyScreen() {
    val vm = dinovaViewModel { CurrencyViewModel(it) }
    val c = Dn.c
    val s = LocalStrings.current
    val settings = LocalAppSettings.current
    val rates by vm.rates.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val range by vm.range.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val historyLoading by vm.historyLoading.collectAsStateWithLifecycle()
    val historyError by vm.historyError.collectAsStateWithLifecycle()
    val amount by vm.amount.collectAsStateWithLifecycle()
    val from by vm.from.collectAsStateWithLifecycle()
    val to by vm.to.collectAsStateWithLifecycle()

    fun name(code: String): String {
        if (code == "UZS") return s.uzsName
        val r = rates.firstOrNull { it.code == code } ?: return code
        return when (settings.language) {
            "ru" -> r.nameRu
            "en" -> r.nameEn
            else -> r.nameUz
        }.ifBlank { code }
    }

    Column(Modifier.fillMaxSize()) {
        DnTopBar(title = s.currency, subtitle = s.currencySubtitle) {
            IconButton(onClick = { vm.refresh() }, enabled = !refreshing) {
                Icon(Icons.Rounded.Refresh, contentDescription = s.refresh, tint = c.primary)
            }
        }
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val latest = rates.firstOrNull()
                if (latest != null) {
                    item {
                        val fetched = latest.fetchedAt
                        Text(
                            s.cbuRateDate(s.shortDate(LocalDate.ofEpochDay(latest.dateEpochDay))) + " · " +
                                s.updatedAt(
                                    s.shortDate(fetched.toLocalDate(settings.zone)) + " " +
                                        Fmt.time(fetched.toLocalTime(settings.zone), settings.use24h)
                                ),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                }
                if (error && rates.isNotEmpty()) item { InfoBanner(s.offlineShowingCached) }

                if (rates.isEmpty()) {
                    item {
                        GlassCard {
                            if (refreshing) {
                                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = c.primary)
                                }
                            } else {
                                EmptyState(Icons.Rounded.CurrencyExchange, s.ratesUnavailable, s.checkInternet)
                                SoftButton(s.retry, { vm.refresh() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Refresh)
                            }
                        }
                    }
                } else {
                    // ---- Konverter ----
                    item {
                        GlassCard(glow = true) {
                            Text(s.converter, style = MaterialTheme.typography.titleMedium, color = c.text)
                            Spacer(Modifier.height(12.dp))
                            DnTextField(
                                value = amount,
                                onValueChange = { v -> vm.amount.value = v.filter { it.isDigit() || it == '.' || it == ',' || it == ' ' }.take(18) },
                                label = s.amount,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CurrencyPicker(from, rates, Modifier.weight(1f)) { vm.from.value = it }
                                IconButton(onClick = { vm.swap() }) {
                                    Icon(Icons.Rounded.SwapVert, contentDescription = s.swap, tint = c.primary)
                                }
                                CurrencyPicker(to, rates, Modifier.weight(1f)) { vm.to.value = it }
                            }
                            Spacer(Modifier.height(14.dp))
                            val amt = CurrencyMath.parseAmount(amount)
                            val result = amt?.let { CurrencyViewModel.convert(it, from, to, rates) }
                            Text(
                                if (result != null) "${Fmt.smart(result)} $to" else "—",
                                style = MaterialTheme.typography.headlineMedium,
                                color = c.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val unit = CurrencyViewModel.convert(1.0, from, to, rates)
                            if (unit != null) {
                                Text("1 $from = ${Fmt.smart(unit)} $to", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                        }
                    }

                    // ---- Kurslar ro'yxati ----
                    item { SectionHeader(s.officialRates) }
                    items(rates, key = { it.code }) { r ->
                        val pct = r.changePercent()
                        val up = r.diff >= 0
                        val isSel = r.code == selected
                        GlassCard(
                            onClick = { vm.select(r.code) },
                            padding = 14.dp,
                            modifier = if (isSel) Modifier.border(1.dp, c.primary.copy(alpha = 0.6f), RoundedCornerShape(24.dp)) else Modifier
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(44.dp).clip(CircleShape).background(c.elevated),
                                    contentAlignment = Alignment.Center
                                ) { Text(CURRENCY_FLAGS[r.code] ?: "💱", fontSize = 22.sp) }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (r.nominal > 1) "${r.nominal} ${r.code}" else r.code,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.text
                                    )
                                    Text(name(r.code), style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(Fmt.money(r.rate), style = MaterialTheme.typography.titleMedium, color = c.text, fontWeight = FontWeight.Bold)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (up) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                            contentDescription = if (up) s.increased else s.decreased,
                                            tint = if (up) c.success else c.error,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            "${Fmt.signed(r.diff)} (${Fmt.signed(pct)}%)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (up) c.success else c.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ---- Tarixiy grafik ----
                    item {
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${CURRENCY_FLAGS[selected] ?: ""} $selected · ${s.history}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.text,
                                    modifier = Modifier.weight(1f)
                                )
                                if (historyLoading) CircularProgressIndicator(Modifier.size(18.dp), color = c.primary, strokeWidth = 2.dp)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(7, 30, 90).forEach { d ->
                                    PillChip(s.daysRange(d), range == d, { vm.setRange(d) })
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            val values = history.map { it.perUnit() }
                            if (values.size >= 2) {
                                val first = values.first()
                                val last = values.last()
                                val change = if (first != 0.0) (last - first) / first * 100 else 0.0
                                Row {
                                    Column(Modifier.weight(1f)) {
                                        Text(s.periodChange, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                        Text(
                                            "${Fmt.signed(change)}%",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (change >= 0) c.success else c.error
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${s.min} ${Fmt.money(values.min())}", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                        Text("${s.max} ${Fmt.money(values.max())}", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                LineChart(values, description = s.history + " " + selected)
                                Row(Modifier.fillMaxWidth()) {
                                    Text(s.shortDate(LocalDate.ofEpochDay(history.first().dateEpochDay)), style = MaterialTheme.typography.labelSmall, color = c.textMuted, modifier = Modifier.weight(1f))
                                    Text(s.shortDate(LocalDate.ofEpochDay(history.last().dateEpochDay)), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                }
                                Text(s.pointsCount(values.size), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            } else {
                                Text(
                                    if (historyLoading) s.loading else if (historyError) s.historyUnavailable else s.historyInsufficient,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textSecondary,
                                    modifier = Modifier.padding(vertical = 20.dp)
                                )
                            }
                        }
                    }
                    item {
                        Text(s.cbuSource, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencyPicker(value: String, rates: List<CurrencyRateEntity>, modifier: Modifier, onPick: (String) -> Unit) {
    val c = Dn.c
    var open by remember { mutableStateOf(false) }
    val codes = listOf("UZS") + CurrencyRepository.CODES.filter { code -> rates.any { it.code == code } }
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.elevated)
                .clickable { open = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(CURRENCY_FLAGS[value] ?: "", fontSize = 20.sp)
            Spacer(Modifier.width(8.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = c.textSecondary)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = c.elevated) {
            codes.forEach { code ->
                DropdownMenuItem(
                    text = { Text("${CURRENCY_FLAGS[code] ?: ""}  $code") },
                    onClick = { onPick(code); open = false }
                )
            }
        }
    }
}
