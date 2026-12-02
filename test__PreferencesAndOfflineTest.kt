package uz.dinova.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import uz.dinova.app.data.remote.CbuApi
import uz.dinova.app.data.remote.CbuRateDto
import uz.dinova.app.data.remote.CurrentDto
import uz.dinova.app.data.remote.ForecastDto
import uz.dinova.app.data.remote.GeoApi
import uz.dinova.app.data.remote.GeoResponseDto
import uz.dinova.app.data.remote.Network
import uz.dinova.app.data.remote.WeatherApi
import java.io.File
import java.io.IOException
import java.nio.file.Files

/** Sozlamalar (DataStore) va tarmoqsiz holat: kesh saqlanadi, xato aniq bildiriladi. */
class PreferencesAndOfflineTest {
    private lateinit var dir: File
    private lateinit var scope: CoroutineScope
    private lateinit var store: DataStore<Preferences>
    private val savedLanguages = mutableListOf<String>()
    private lateinit var settings: SettingsRepository

    @Before fun setUp() {
        dir = Files.createTempDirectory("dinova-test").toFile()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        store = PreferenceDataStoreFactory.create(scope = scope) { File(dir, "settings.preferences_pb") }
        settings = SettingsRepository(store) { savedLanguages += it }
    }

    @After fun tearDown() {
        scope.cancel()
        dir.deleteRecursively()
    }

    // ---------------- Sozlamalar ----------------

    @Test fun defaultsAreUzbekTashkentDark() = runBlocking {
        val s = settings.current()
        assertEquals("uz", s.language)
        assertEquals(ThemeMode.DARK, s.theme)
        assertEquals("Asia/Tashkent", s.zone.id)
        assertFalse(s.onboarded)
        assertTrue(s.use24h)
    }

    @Test fun updateRoundTripAndLanguageMirror() = runBlocking {
        settings.update { it.copy(userName = "DINOV", language = "ru", theme = ThemeMode.LIGHT, use24h = false, onboarded = true) }
        val s = settings.current()
        assertEquals("DINOV", s.userName)
        assertEquals("ru", s.language)
        assertEquals(ThemeMode.LIGHT, s.theme)
        assertFalse(s.use24h)
        assertTrue(s.onboarded)
        assertEquals(listOf("ru"), savedLanguages)
    }

    @Test fun corruptedEnumValuesFallBackSafely() = runBlocking {
        store.edit {
            it[stringPreferencesKey("theme")] = "PURPLE"
            it[stringPreferencesKey("sound_mode")] = "LOUD"
            it[stringPreferencesKey("timezone")] = "Mars/Base"
        }
        val s = settings.current()
        assertEquals(ThemeMode.DARK, s.theme)
        assertEquals(SoundMode.SOUND, s.soundMode)
        assertEquals("Asia/Tashkent", s.zone.id)
    }

    @Test fun legacyClockModeIsIgnoredAndCleanedUp() = runBlocking {
        val legacy = stringPreferencesKey("clock_mode")
        store.edit { it[legacy] = "FLIP"; it[stringPreferencesKey("user_name")] = "Ali" }
        // Eski qiymat bor — sozlamalar baribir o'qiladi, ism yo'qolmaydi
        assertEquals("Ali", settings.current().userName)
        settings.update { it.copy(use24h = false) }
        assertNull(store.data.first()[legacy])
        assertEquals("Ali", settings.current().userName)
    }

    @Test fun pomodoroStatePersists() = runBlocking {
        settings.setPomodoro(PomodoroState(phase = PomoPhase.SHORT_BREAK, endAt = 123L, cycle = 2))
        val p = settings.currentPomodoro()
        assertEquals(PomoPhase.SHORT_BREAK, p.phase)
        assertEquals(123L, p.endAt)
        assertTrue(p.running)
    }

    // ---------------- Valyuta: tarmoqsiz ----------------

    private class FakeCurrencyDao(initial: List<CurrencyRateEntity>) : CurrencyDao {
        val rows = MutableStateFlow(initial)
        override fun observeLatest(): Flow<List<CurrencyRateEntity>> = rows.map { l ->
            val max = l.maxOfOrNull { it.dateEpochDay }
            l.filter { it.dateEpochDay == max }
        }
        override fun observeHistory(code: String, fromDay: Long): Flow<List<CurrencyRateEntity>> =
            rows.map { l -> l.filter { it.code == code && it.dateEpochDay >= fromDay }.sortedBy { it.dateEpochDay } }
        override suspend fun historyDays(code: String, fromDay: Long): List<Long> =
            rows.value.filter { it.code == code && it.dateEpochDay >= fromDay }.map { it.dateEpochDay }
        override suspend fun upsertAll(list: List<CurrencyRateEntity>) {
            val keys = list.map { it.code to it.dateEpochDay }.toSet()
            rows.value = rows.value.filterNot { (it.code to it.dateEpochDay) in keys } + list
        }
        override suspend fun latestFetchedAt(): Long? = rows.value.maxOfOrNull { it.fetchedAt }
    }

    private class FakeCbu(var fail: Boolean) : CbuApi {
        var calls = 0
        override suspend fun latest(): List<CbuRateDto> {
            calls++
            if (fail) throw IOException("offline")
            return listOf(CbuRateDto(ccy = "USD", rate = "12100.00", diff = "77.53", date = "03.12.2026"))
        }
        override suspend fun onDate(ccy: String, date: String): List<CbuRateDto> {
            calls++
            throw IOException("offline")
        }
    }

    private val cachedUsd = CurrencyRateEntity("USD", 20424, 12022.47, -15.33, 1, "AQSH dollari", "", "", fetchedAt = 1_000L)

    @Test fun currencyOfflineKeepsCachedRatesAndFlagsFailure() = runBlocking {
        val dao = FakeCurrencyDao(listOf(cachedUsd))
        val api = FakeCbu(fail = true)
        val repo = CurrencyRepository(api, dao, settings)
        val r = repo.refresh()
        assertTrue(r.isFailure)
        assertTrue(repo.lastRefreshFailed.value)
        val latest = repo.observeLatest().first()
        assertEquals(1, latest.size)
        assertEquals(12022.47, latest[0].rate, 1e-9)
    }

    @Test fun currencyRecoversWhenOnline() = runBlocking {
        val dao = FakeCurrencyDao(listOf(cachedUsd))
        val api = FakeCbu(fail = true)
        val repo = CurrencyRepository(api, dao, settings)
        repo.refresh()
        api.fail = false
        assertTrue(repo.refresh().isSuccess)
        assertFalse(repo.lastRefreshFailed.value)
        assertEquals(12100.0, repo.observeLatest().first().single().rate, 1e-9)
    }

    @Test fun freshCurrencyIsNotRefetched() = runBlocking {
        val now = 10_000_000L
        val dao = FakeCurrencyDao(listOf(cachedUsd.copy(fetchedAt = now - 60_000)))
        val api = FakeCbu(fail = false)
        val repo = CurrencyRepository(api, dao, settings)
        assertNull(repo.refreshIfStale(now = now))
        assertEquals(0, api.calls)
        assertNotNull(repo.refreshIfStale(now = now + 4 * 60 * 60_000L))
        assertEquals(1, api.calls)
    }

    @Test fun historyFailureDoesNotInventPoints() = runBlocking {
        val dao = FakeCurrencyDao(listOf(cachedUsd))
        val repo = CurrencyRepository(FakeCbu(fail = true), dao, settings)
        assertTrue(repo.loadHistory("USD", 5).isFailure)
        assertEquals(1, dao.rows.value.size)
    }

    // ---------------- Ob-havo: tarmoqsiz ----------------

    private class FakeWeather(var fail: Boolean) : WeatherApi {
        override suspend fun forecast(
            lat: Double, lon: Double, current: String, hourly: String, daily: String,
            timezone: String, days: Int, windUnit: String,
        ): ForecastDto {
            if (fail) throw IOException("offline")
            return ForecastDto(timezone = "Asia/Tashkent", current = CurrentDto(time = "2026-12-02T12:00", temperature = 9.0, code = 1))
        }
    }

    private object NoGeo : GeoApi {
        override suspend fun search(name: String, count: Int, language: String, format: String) = GeoResponseDto()
    }

    @Test fun weatherOfflineServesCacheAndFlagsIt() = runBlocking {
        val cache = File(dir, "weather.json")
        val cached = WeatherData(
            "Toshkent", 41.3, 69.2, fetchedAt = 42L, timezone = "Asia/Tashkent",
            current = CurrentWeather(7.0, 5.0, 70, 3.0, 960.0, 2, true, "t"), hourly = emptyList(), daily = emptyList()
        )
        cache.writeText(Network.json.encodeToString(WeatherData.serializer(), cached))
        val repo = WeatherRepository(cache, FakeWeather(fail = true), NoGeo)
        assertEquals(42L, repo.data.value?.fetchedAt)
        assertTrue(repo.refresh("Toshkent", 41.3, 69.2).isFailure)
        assertTrue(repo.lastRefreshFailed.value)
        assertEquals(7.0, repo.data.value!!.current.temp, 1e-9)
    }

    @Test fun weatherOnlineUpdatesCacheFile() = runBlocking {
        val cache = File(dir, "weather.json")
        val repo = WeatherRepository(cache, FakeWeather(fail = false), NoGeo)
        assertNull(repo.data.value)
        assertTrue(repo.refresh("Toshkent", 41.3, 69.2).isSuccess)
        assertFalse(repo.lastRefreshFailed.value)
        assertTrue(cache.exists())
        val reread = WeatherRepository(cache, FakeWeather(fail = true), NoGeo)
        assertEquals(9.0, reread.data.value!!.current.temp, 1e-9)
    }
}
