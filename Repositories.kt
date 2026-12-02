package uz.dinova.app.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import uz.dinova.app.core.Days
import uz.dinova.app.core.RecurrenceCalc
import uz.dinova.app.core.atMinutes
import uz.dinova.app.data.remote.CbuApi
import uz.dinova.app.data.remote.CbuRateDto
import uz.dinova.app.data.remote.ForecastDto
import uz.dinova.app.data.remote.GeoApi
import uz.dinova.app.data.remote.Network
import uz.dinova.app.data.remote.WeatherApi
import uz.dinova.app.notify.Notifier
import uz.dinova.app.notify.ReminderScheduler
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Collections

// =====================================================================
//  Vazifalar
// =====================================================================

class TaskRepository(
    private val dao: TaskDao,
    private val settings: SettingsRepository,
    private val scheduler: ReminderScheduler,
    private val notifier: Notifier,
) {
    fun observeDay(day: LocalDate): Flow<List<TaskEntity>> =
        dao.observeDay(day.toEpochDay()).map { sortTasks(it) }

    fun observeRange(from: LocalDate, to: LocalDate): Flow<List<TaskEntity>> =
        dao.observeRange(from.toEpochDay(), to.toEpochDay())

    fun observeAll(): Flow<List<TaskEntity>> = dao.observeAll()

    fun observeUpcoming(now: Long, limit: Int = 5): Flow<List<TaskEntity>> =
        dao.observeUpcomingReminders(now, limit)

    suspend fun get(id: Long): TaskEntity? = dao.get(id)

    suspend fun save(task: TaskEntity): Long {
        val zone = settings.current().zone
        val now = System.currentTimeMillis()
        val remindAt = computeRemindAt(task, zone)
        // O'tmishdagi vaqtga qo'yilgan eslatma "o'tkazib yuborilgan" deb qayta chiqmasligi uchun
        val notifiedAt = if (remindAt != null && remindAt <= now) now else task.notifiedAt
        val prepared = task.copy(remindAt = remindAt, notifiedAt = notifiedAt)
        val rowId = dao.upsert(prepared)
        val id = if (task.id != 0L) task.id else rowId
        applySchedule(prepared.copy(id = id))
        return id
    }

    private fun applySchedule(t: TaskEntity) {
        val at = t.remindAt
        if (at != null && !t.completed && at > System.currentTimeMillis()) {
            scheduler.scheduleTask(t.id, at)
        } else {
            scheduler.cancelTask(t.id)
        }
    }

    suspend fun setCompleted(id: Long, done: Boolean) {
        val t = dao.get(id) ?: return
        if (t.completed == done) return
        val zone = settings.current().zone
        val seriesId = if (t.seriesId == 0L) t.id else t.seriesId
        if (done) {
            dao.upsert(t.copy(completed = true, completedAt = System.currentTimeMillis()))
            scheduler.cancelTask(id)
            notifier.cancelTask(id)
            if (t.recurrence != Recurrence.NONE) {
                val today = LocalDate.now(zone)
                var next = RecurrenceCalc.next(LocalDate.ofEpochDay(t.dateEpochDay), t.recurrence, t.recurrenceDays)
                var guard = 0
                while (next.isBefore(today) && guard++ < 1000) {
                    next = RecurrenceCalc.next(next, t.recurrence, t.recurrenceDays)
                }
                save(
                    t.copy(
                        id = 0,
                        dateEpochDay = next.toEpochDay(),
                        completed = false,
                        completedAt = null,
                        createdAt = System.currentTimeMillis(),
                        postponeCount = 0,
                        seriesId = seriesId,
                    )
                )
            }
        } else {
            if (t.recurrence != Recurrence.NONE) {
                dao.futureInSeries(seriesId, t.dateEpochDay).forEach {
                    scheduler.cancelTask(it.id)
                    dao.deleteById(it.id)
                }
            }
            save(t.copy(completed = false, completedAt = null))
        }
    }

    suspend fun delete(id: Long) {
        scheduler.cancelTask(id)
        notifier.cancelTask(id)
        dao.deleteById(id)
    }

    /** Eslatmani kechiktirish: vazifa vaqti o'zgarmaydi, eslatma N daqiqadan keyin qayta keladi. */
    suspend fun snoozeReminder(id: Long, minutes: Int) {
        val t = dao.get(id) ?: return
        val at = System.currentTimeMillis() + minutes * 60_000L
        dao.upsert(t.copy(remindAt = at))
        notifier.cancelTask(id)
        scheduler.scheduleTask(id, at)
    }

    /** Vazifani N daqiqaga surish (sana/vaqt o'zgaradi). */
    suspend fun postpone(id: Long, minutes: Long) {
        val t = dao.get(id) ?: return
        val zone = settings.current().zone
        val now = LocalDateTime.now(zone)
        val tm = t.timeMinutes
        val base = if (tm != null) LocalDate.ofEpochDay(t.dateEpochDay).atTime(tm / 60, tm % 60) else now
        val start = if (base.isBefore(now)) now else base
        val n = start.plusMinutes(minutes)
        save(
            t.copy(
                dateEpochDay = n.toLocalDate().toEpochDay(),
                timeMinutes = n.hour * 60 + n.minute,
                postponeCount = t.postponeCount + 1,
            )
        )
    }

    /** Boshqa sana/vaqtga ko'chirish. */
    suspend fun moveTo(id: Long, date: LocalDate, timeMinutes: Int?) {
        val t = dao.get(id) ?: return
        notifier.cancelTask(id)
        save(
            t.copy(
                dateEpochDay = date.toEpochDay(),
                timeMinutes = timeMinutes,
                postponeCount = t.postponeCount + 1,
            )
        )
    }

    private val reminderLock = Mutex()

    /**
     * AlarmManager signali kelganda chaqiriladi. Eslatma faqat dolzarb bo'lsa va hali ko'rsatilmagan
     * bo'lsa chiqadi (takroriy bildirishnomalarning oldi olinadi). Erta/eskirgan signal qayta rejalanadi.
     */
    suspend fun onReminderFired(id: Long, now: Long = System.currentTimeMillis()): Boolean = reminderLock.withLock {
        val t = dao.get(id) ?: return@withLock false
        val at = t.remindAt ?: return@withLock false
        if (t.completed) return@withLock false
        if (at > now + EARLY_TOLERANCE_MS) {
            scheduler.scheduleTask(id, at)
            return@withLock false
        }
        val shownAt = t.notifiedAt
        if (shownAt != null && shownAt >= at) return@withLock false
        notifier.showTaskReminder(t)
        dao.markNotified(id, now)
        true
    }

    /** Qurilma o'chiq/ilova to'xtatilgan paytda o'tib ketgan eslatmalarni (oxirgi 12 soat) bir marta ko'rsatish. */
    suspend fun restoreMissed(now: Long = System.currentTimeMillis()): Int = reminderLock.withLock {
        val missed = dao.missedReminders(now - MISSED_WINDOW_MS, now)
        missed.forEach { t ->
            // 2 daqiqadan kam kechikkan bo'lsa (masalan, soat o'zgarganda) — oddiy eslatma sifatida
            val late = now - (t.remindAt ?: now) > LATE_LABEL_MS
            notifier.showTaskReminder(t, missed = late)
            dao.markNotified(t.id, now)
        }
        missed.size
    }

    /** Qurilma qayta yoqilganda / vaqt o'zgarganda barcha eslatmalarni tiklash. */
    suspend fun rescheduleAll() {
        val now = System.currentTimeMillis()
        dao.pendingReminders(now).forEach { t -> t.remindAt?.let { scheduler.scheduleTask(t.id, it) } }
    }

    /** Zaxiradan tiklashdan oldin: mavjud vazifalarning barcha signallarini bekor qilish. */
    suspend fun cancelAllScheduled() {
        dao.all().forEach { scheduler.cancelTask(it.id); notifier.cancelTask(it.id) }
    }

    /** Ilova vaqt zonasi o'zgarganda eslatma vaqtlarini qayta hisoblash. */
    suspend fun recomputeAll() {
        dao.all().filter { !it.completed && it.reminderEnabled }.forEach { save(it) }
    }

    companion object {
        const val EARLY_TOLERANCE_MS = 60_000L
        const val MISSED_WINDOW_MS = 12 * 60 * 60_000L
        const val LATE_LABEL_MS = 2 * 60_000L

        fun computeRemindAt(t: TaskEntity, zone: ZoneId): Long? {
            if (!t.reminderEnabled || t.completed) return null
            val minutes = t.timeMinutes ?: (9 * 60)
            return LocalDate.ofEpochDay(t.dateEpochDay).atMinutes(minutes, zone) - t.reminderOffsetMin * 60_000L
        }

        fun sortTasks(list: List<TaskEntity>): List<TaskEntity> = list.sortedWith(
            compareBy<TaskEntity> { it.completed }
                .thenBy { it.timeMinutes ?: Int.MAX_VALUE }
                .thenByDescending { it.priority.ordinal }
                .thenBy { it.createdAt }
        )
    }
}

// =====================================================================
//  Budilnik
// =====================================================================

class AlarmRepository(
    private val dao: AlarmDao,
    private val settings: SettingsRepository,
    private val scheduler: ReminderScheduler,
) {
    fun observe(): Flow<List<AlarmEntity>> = dao.observeAll()

    suspend fun get(id: Long): AlarmEntity? = dao.get(id)

    suspend fun save(alarm: AlarmEntity): Long {
        val rowId = dao.upsert(alarm)
        val id = if (alarm.id != 0L) alarm.id else rowId
        apply(alarm.copy(id = id))
        return id
    }

    suspend fun delete(id: Long) {
        scheduler.cancelAlarm(id)
        dao.deleteById(id)
    }

    private suspend fun apply(a: AlarmEntity) {
        if (a.enabled) scheduler.scheduleAlarm(a.id, nextTrigger(a, settings.current().zone))
        else scheduler.cancelAlarm(a.id)
    }

    /** Budilnik chalingandan keyin: bir martalik bo'lsa o'chadi, takrorlanuvchi bo'lsa keyingisi qo'yiladi. */
    suspend fun onFired(id: Long) {
        val a = dao.get(id) ?: return
        if (a.daysMask == 0) dao.upsert(a.copy(enabled = false)) else apply(a)
    }

    fun snooze(id: Long, minutes: Int) {
        scheduler.scheduleAlarm(id, System.currentTimeMillis() + minutes * 60_000L)
    }

    suspend fun rescheduleAll() {
        dao.all().filter { it.enabled }.forEach { apply(it) }
    }

    companion object {
        fun nextTrigger(a: AlarmEntity, zone: ZoneId, now: ZonedDateTime = ZonedDateTime.now(zone)): Long {
            var c = now.withHour(a.hour).withMinute(a.minute).withSecond(0).withNano(0)
            if (!c.isAfter(now)) c = c.plusDays(1)
            if (a.daysMask != 0) {
                var guard = 0
                while (!Days.has(a.daysMask, c.dayOfWeek) && guard++ < 8) c = c.plusDays(1)
            }
            return c.toInstant().toEpochMilli()
        }
    }
}

// =====================================================================
//  Valyuta kurslari (O'zbekiston Markaziy banki)
// =====================================================================

class CurrencyRepository(
    private val api: CbuApi,
    private val dao: CurrencyDao,
    private val settings: SettingsRepository,
) {
    companion object {
        val CODES = listOf("USD", "EUR", "RUB", "GBP", "KZT", "CNY")
        private val CBU_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

        fun CbuRateDto.toEntity(): CurrencyRateEntity? {
            val d = runCatching { LocalDate.parse(date.trim(), CBU_DATE) }.getOrNull() ?: return null
            val r = rate.trim().replace(',', '.').toDoubleOrNull() ?: return null
            if (r <= 0.0) return null
            return CurrencyRateEntity(
                code = ccy.trim().uppercase(),
                dateEpochDay = d.toEpochDay(),
                rate = r,
                diff = diff.trim().replace(',', '.').toDoubleOrNull() ?: 0.0,
                nominal = nominal.trim().toIntOrNull() ?: 1,
                nameUz = nameUz,
                nameRu = nameRu,
                nameEn = nameEn,
            )
        }
    }

    private val requested: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    private val _lastRefreshFailed = MutableStateFlow(false)
    /** Oxirgi yangilash urinishi muvaffaqiyatsiz bo'ldimi (UI keshdan ko'rsatayotganini bildiradi). */
    val lastRefreshFailed: StateFlow<Boolean> = _lastRefreshFailed.asStateFlow()

    fun observeLatest(): Flow<List<CurrencyRateEntity>> = dao.observeLatest().map { list ->
        CODES.mapNotNull { c -> list.firstOrNull { it.code == c } }
    }

    fun observeHistory(code: String, fromDay: Long): Flow<List<CurrencyRateEntity>> =
        dao.observeHistory(code, fromDay)

    /** Joriy rasmiy kurslarni yuklab, bazaga yozadi. Xatoda eski ma'lumot o'chirilmaydi. */
    suspend fun refresh(): Result<Int> = runCatching {
        withContext(Dispatchers.IO) {
            val list = api.latest().filter { it.ccy.trim().uppercase() in CODES }.mapNotNull { it.toEntity() }
            check(list.isNotEmpty()) { "empty" }
            dao.upsertAll(list)
            list.size
        }
    }.also { _lastRefreshFailed.value = it.isFailure }

    /** Faqat ma'lumot eskirgan bo'lsa yangilaydi (CBU kursi kuniga bir marta o'zgaradi). */
    suspend fun refreshIfStale(maxAgeMs: Long = 3 * 60 * 60_000L, now: Long = System.currentTimeMillis()): Result<Int>? {
        val last = dao.latestFetchedAt()
        if (last != null && now - last < maxAgeMs) return null
        return refresh()
    }

    /**
     * Tarixiy grafik uchun kurslar. Har bir nuqta CBU javobidagi haqiqiy sana bilan saqlanadi —
     * ma'lumot to'qib chiqarilmaydi.
     */
    suspend fun loadHistory(code: String, days: Int): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val today = LocalDate.now(settings.current().zone)
            val step = when {
                days > 60 -> 3
                days > 31 -> 2
                else -> 1
            }
            val from = today.minusDays(days.toLong())
            val have = dao.historyDays(code, from.toEpochDay()).toSet()
            val targets = (0..days step step)
                .map { today.minusDays(it.toLong()) }
                .filter { it.toEpochDay() !in have && "$code:$it" !in requested }
            if (targets.isEmpty()) return@withContext
            val sem = Semaphore(6)
            val results = coroutineScope {
                targets.map { d ->
                    async {
                        sem.withPermit {
                            runCatching { api.onDate(code, d.toString()) }.getOrNull()
                                ?.also { requested += "$code:$d" }
                        }
                    }
                }.awaitAll()
            }
            val entities = results.filterNotNull().flatten()
                .filter { it.ccy.trim().uppercase() == code }
                .mapNotNull { it.toEntity() }
                .distinctBy { it.dateEpochDay }
            if (entities.isNotEmpty()) dao.upsertAll(entities)
            check(results.any { it != null }) { "network" }
        }
    }
}

// =====================================================================
//  Ob-havo (Open-Meteo)
// =====================================================================

@Serializable
data class CurrentWeather(
    val temp: Double,
    val feelsLike: Double,
    /** Ma'lumot kelmasa null — 0 bilan almashtirilmaydi. */
    val humidity: Int? = null,
    val wind: Double? = null,
    val pressureHpa: Double? = null,
    val code: Int,
    val isDay: Boolean,
    val time: String,
)

@Serializable
data class HourWeather(val time: String, val temp: Double, val code: Int, val precip: Int?, val isDay: Boolean)

@Serializable
data class DayWeather(
    val date: String,
    val code: Int,
    val min: Double,
    val max: Double,
    val sunrise: String,
    val sunset: String,
    val precip: Int?,
)

@Serializable
data class WeatherData(
    val city: String,
    val lat: Double,
    val lon: Double,
    val fetchedAt: Long,
    val timezone: String,
    val current: CurrentWeather,
    val hourly: List<HourWeather>,
    val daily: List<DayWeather>,
)

@Serializable
data class GeoPlace(val name: String, val region: String, val country: String, val lat: Double, val lon: Double)

class WeatherRepository(
    private val cacheFile: File,
    private val api: WeatherApi,
    private val geo: GeoApi,
) {
    constructor(context: Context, api: WeatherApi, geo: GeoApi) :
        this(File(context.filesDir, "weather_cache.json"), api, geo)

    private val _data = MutableStateFlow(load())
    /** Oxirgi muvaffaqiyatli ma'lumot (keshdan ham bo'lishi mumkin — fetchedAt bilan). */
    val data: StateFlow<WeatherData?> = _data.asStateFlow()

    private val _lastRefreshFailed = MutableStateFlow(false)
    val lastRefreshFailed: StateFlow<Boolean> = _lastRefreshFailed.asStateFlow()

    /** Tarmoqdan yangilash. Xatoda kesh saqlanib qoladi, nol qiymatlar qo'yilmaydi. */
    suspend fun refresh(city: String, lat: Double, lon: Double): Result<WeatherData> = runCatching {
        withContext(Dispatchers.IO) {
            val w = WeatherMapper.map(api.forecast(lat, lon), city, lat, lon, System.currentTimeMillis())
            runCatching { cacheFile.writeText(Network.json.encodeToString(WeatherData.serializer(), w)) }
            _data.value = w
            w
        }
    }.also { _lastRefreshFailed.value = it.isFailure }

    suspend fun search(query: String, language: String): Result<List<GeoPlace>> = runCatching {
        withContext(Dispatchers.IO) {
            geo.search(query.trim(), language = language).results.map {
                GeoPlace(it.name, it.region, it.country, it.latitude, it.longitude)
            }
        }
    }

    private fun load(): WeatherData? = runCatching {
        if (cacheFile.exists()) Network.json.decodeFromString(WeatherData.serializer(), cacheFile.readText()) else null
    }.getOrNull()
}

/** Open-Meteo javobini ilova modeliga o'tkazish (sof funksiya — testlanadi). */
object WeatherMapper {
    fun map(dto: ForecastDto, city: String, lat: Double, lon: Double, now: Long): WeatherData {
        val c = dto.current ?: error("no current")
        val temp = c.temperature ?: error("no temp")
        val code = c.code ?: error("no weather code")
        val current = CurrentWeather(
            temp = temp,
            feelsLike = c.feelsLike ?: temp,
            humidity = c.humidity?.toInt(),
            wind = c.wind,
            pressureHpa = c.pressure,
            code = code,
            isDay = (c.isDay ?: 1) == 1,
            time = c.time,
        )
        val h = dto.hourly
        val hourly = if (h == null) emptyList() else {
            val currentHour = c.time.take(13) // yyyy-MM-ddTHH
            var start = h.time.indexOfFirst { it.take(13) >= currentHour }
            if (start < 0) start = 0
            (start until minOf(start + 24, h.time.size)).mapNotNull { i ->
                val t = h.temperature.getOrNull(i) ?: return@mapNotNull null
                val hc = h.code.getOrNull(i) ?: return@mapNotNull null
                HourWeather(
                    time = h.time[i],
                    temp = t,
                    code = hc,
                    precip = h.precip.getOrNull(i),
                    isDay = (h.isDay.getOrNull(i) ?: 1) == 1,
                )
            }
        }
        val d = dto.daily
        val daily = if (d == null) emptyList() else d.time.indices.mapNotNull { i ->
            DayWeather(
                date = d.time[i],
                code = d.code.getOrNull(i) ?: return@mapNotNull null,
                min = d.min.getOrNull(i) ?: return@mapNotNull null,
                max = d.max.getOrNull(i) ?: return@mapNotNull null,
                sunrise = d.sunrise.getOrNull(i) ?: "",
                sunset = d.sunset.getOrNull(i) ?: "",
                precip = d.precipMax.getOrNull(i),
            )
        }
        return WeatherData(city, lat, lon, now, dto.timezone, current, hourly, daily)
    }
}

// =====================================================================
//  Zaxira nusxa va tiklash (JSON)
// =====================================================================

@Serializable
data class BackupSettings(
    val userName: String = "",
    val language: String = "uz",
    val theme: String = "DARK",
    val use24h: Boolean = true,
    val timezone: String = DEFAULT_ZONE,
    val weekStartsMonday: Boolean = true,
    val cityName: String = "Toshkent",
    val cityLat: Double = 41.2995,
    val cityLon: Double = 69.2401,
    val waterGoalMl: Int = 2000,
    val focusMin: Int = 25,
    val shortBreakMin: Int = 5,
    val longBreakMin: Int = 15,
)

@Serializable
data class BackupData(
    val app: String = "DINOVA",
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val tasks: List<TaskEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val shopping: List<ShoppingItemEntity> = emptyList(),
    val dates: List<SpecialDateEntity> = emptyList(),
    val alarms: List<AlarmEntity> = emptyList(),
    val water: List<WaterLogEntity> = emptyList(),
    val focus: List<FocusSessionEntity> = emptyList(),
    val settings: BackupSettings? = null,
) {
    val total: Int
        get() = tasks.size + notes.size + goals.size + habits.size + shopping.size +
            dates.size + alarms.size + water.size + focus.size
}

class BackupRepository(
    private val context: Context,
    private val db: DinovaDatabase,
    private val settings: SettingsRepository,
    private val tasks: TaskRepository,
    private val alarms: AlarmRepository,
) {
    suspend fun export(uri: Uri): Result<Int> = runCatching {
        withContext(Dispatchers.IO) {
            val s = settings.current()
            val data = BackupData(
                tasks = db.tasks().all(),
                notes = db.notes().all(),
                goals = db.goals().all(),
                habits = db.habits().allHabits(),
                habitLogs = db.habits().allLogs(),
                shopping = db.shopping().all(),
                dates = db.specialDates().all(),
                alarms = db.alarms().all(),
                water = db.water().all(),
                focus = db.focus().all(),
                settings = BackupSettings(
                    userName = s.userName, language = s.language, theme = s.theme.name,
                    use24h = s.use24h, timezone = s.timezone, weekStartsMonday = s.weekStartsMonday,
                    cityName = s.cityName, cityLat = s.cityLat, cityLon = s.cityLon,
                    waterGoalMl = s.waterGoalMl, focusMin = s.focusMin,
                    shortBreakMin = s.shortBreakMin, longBreakMin = s.longBreakMin,
                ),
            )
            val text = Network.json.encodeToString(BackupData.serializer(), data)
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("stream")
            out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            data.total
        }
    }

    suspend fun import(uri: Uri): Result<Int> = runCatching {
        withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(uri) ?: error("stream")
            val text = input.use { it.readBytes().toString(Charsets.UTF_8) }
            val data = Network.json.decodeFromString(BackupData.serializer(), text)
            check(data.app == "DINOVA") { "format" }
            tasks.cancelAllScheduled()
            db.withTransaction {
                db.tasks().clear(); db.tasks().insertAll(data.tasks)
                db.notes().clear(); db.notes().insertAll(data.notes)
                db.goals().clear(); db.goals().insertAll(data.goals)
                db.habits().clearHabits(); db.habits().insertHabits(data.habits)
                db.habits().clearLogs(); db.habits().insertLogs(data.habitLogs)
                db.shopping().clear(); db.shopping().insertAll(data.shopping)
                db.specialDates().clear(); db.specialDates().insertAll(data.dates)
                db.alarms().clear(); db.alarms().insertAll(data.alarms)
                db.water().clear(); db.water().insertAll(data.water)
                db.focus().clear(); db.focus().insertAll(data.focus)
            }
            data.settings?.let { b ->
                settings.update {
                    it.copy(
                        userName = b.userName, language = b.language,
                        theme = runCatching { ThemeMode.valueOf(b.theme) }.getOrDefault(it.theme),
                        use24h = b.use24h, timezone = b.timezone, weekStartsMonday = b.weekStartsMonday,
                        cityName = b.cityName, cityLat = b.cityLat, cityLon = b.cityLon,
                        waterGoalMl = b.waterGoalMl, focusMin = b.focusMin,
                        shortBreakMin = b.shortBreakMin, longBreakMin = b.longBreakMin,
                    )
                }
            }
            tasks.recomputeAll()
            alarms.rescheduleAll()
            data.total
        }
    }
}
