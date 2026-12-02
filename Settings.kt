package uz.dinova.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.ZoneId

const val DEFAULT_ZONE = "Asia/Tashkent"

enum class ThemeMode { DARK, LIGHT, SYSTEM }
enum class SoundMode { SOUND, VIBRATE, SILENT }
enum class PomoPhase { FOCUS, SHORT_BREAK, LONG_BREAK }

data class AppSettings(
    val userName: String = "",
    val language: String = "uz",
    val theme: ThemeMode = ThemeMode.DARK,
    val notificationsEnabled: Boolean = true,
    val soundMode: SoundMode = SoundMode.SOUND,
    val toneUri: String = "",
    val toneName: String = "",
    val use24h: Boolean = true,
    val timezone: String = DEFAULT_ZONE,
    val weekStartsMonday: Boolean = true,
    val useLocation: Boolean = false,
    val cityName: String = "Toshkent",
    val cityLat: Double = 41.2995,
    val cityLon: Double = 69.2401,
    val waterGoalMl: Int = 2000,
    val waterReminders: Boolean = false,
    val waterIntervalMin: Int = 120,
    val focusMin: Int = 25,
    val shortBreakMin: Int = 5,
    val longBreakMin: Int = 15,
    val onboarded: Boolean = false,
) {
    val zone: ZoneId get() = runCatching { ZoneId.of(timezone) }.getOrElse { ZoneId.of(DEFAULT_ZONE) }
}

data class PomodoroState(
    val phase: PomoPhase = PomoPhase.FOCUS,
    /** Ishlayotgan bo'lsa tugash vaqti (epoch ms), aks holda 0 */
    val endAt: Long = 0,
    /** To'xtatilgan bo'lsa qolgan vaqt (ms); 0 = to'liq davomiylik */
    val remainingMs: Long = 0,
    /** Joriy to'plamda tugatilgan fokus seanslari (4 tadan keyin uzoq tanaffus) */
    val cycle: Int = 0,
) {
    val running: Boolean get() = endAt > 0
}

private val Context.settingsStore by preferencesDataStore(name = "dinova_settings")

/**
 * Sozlamalar (DataStore). Test uchun DataStore va til callback'i tashqaridan beriladi.
 */
class SettingsRepository(
    private val store: DataStore<Preferences>,
    private val onLanguageSaved: (String) -> Unit,
) {
    constructor(context: Context) : this(
        context.applicationContext.settingsStore,
        { lang -> LanguageStore.save(context.applicationContext, lang) }
    )

    private object K {
        val userName = stringPreferencesKey("user_name")
        val language = stringPreferencesKey("language")
        val theme = stringPreferencesKey("theme")
        val notifications = booleanPreferencesKey("notifications")
        val soundMode = stringPreferencesKey("sound_mode")
        val toneUri = stringPreferencesKey("tone_uri")
        val toneName = stringPreferencesKey("tone_name")
        val use24h = booleanPreferencesKey("use_24h")
        val timezone = stringPreferencesKey("timezone")
        val weekMonday = booleanPreferencesKey("week_monday")
        val useLocation = booleanPreferencesKey("use_location")
        val cityName = stringPreferencesKey("city_name")
        val cityLat = doublePreferencesKey("city_lat")
        val cityLon = doublePreferencesKey("city_lon")
        val waterGoal = intPreferencesKey("water_goal")
        val waterReminders = booleanPreferencesKey("water_reminders")
        val waterInterval = intPreferencesKey("water_interval")
        val focusMin = intPreferencesKey("focus_min")
        val shortMin = intPreferencesKey("short_min")
        val longMin = intPreferencesKey("long_min")
        val onboarded = booleanPreferencesKey("onboarded")

        /** 2.0 dagi soat ko'rinishi tanlovi. 3.0 da bitta doimiy soat bor — kalit o'qilmaydi va tozalanadi. */
        val legacyClockMode = stringPreferencesKey("clock_mode")

        val pomoPhase = stringPreferencesKey("pomo_phase")
        val pomoEndAt = longPreferencesKey("pomo_end_at")
        val pomoRemaining = longPreferencesKey("pomo_remaining")
        val pomoCycle = intPreferencesKey("pomo_cycle")
    }

    private val data: Flow<Preferences> = store.data.catch { emit(emptyPreferences()) }

    val settings: Flow<AppSettings> = data.map { p -> settingsFrom(p) }.distinctUntilChanged()

    val pomodoro: Flow<PomodoroState> = data.map { p ->
        PomodoroState(
            phase = p[K.pomoPhase]?.let { runCatching { PomoPhase.valueOf(it) }.getOrNull() } ?: PomoPhase.FOCUS,
            endAt = p[K.pomoEndAt] ?: 0L,
            remainingMs = p[K.pomoRemaining] ?: 0L,
            cycle = p[K.pomoCycle] ?: 0,
        )
    }.distinctUntilChanged()

    suspend fun current(): AppSettings = settings.first()

    suspend fun currentPomodoro(): PomodoroState = pomodoro.first()

    /** Sozlamalarni yangilash (bitta yozuvchi — ziddiyatsiz). */
    suspend fun update(transform: (AppSettings) -> AppSettings) {
        store.edit { p ->
            val old = settingsFrom(p)
            val s = transform(old)
            p[K.userName] = s.userName
            p[K.language] = s.language
            p[K.theme] = s.theme.name
            p[K.notifications] = s.notificationsEnabled
            p[K.soundMode] = s.soundMode.name
            p[K.toneUri] = s.toneUri
            p[K.toneName] = s.toneName
            p[K.use24h] = s.use24h
            p[K.timezone] = s.timezone
            p[K.weekMonday] = s.weekStartsMonday
            p[K.useLocation] = s.useLocation
            p[K.cityName] = s.cityName
            p[K.cityLat] = s.cityLat
            p[K.cityLon] = s.cityLon
            p[K.waterGoal] = s.waterGoalMl
            p[K.waterReminders] = s.waterReminders
            p[K.waterInterval] = s.waterIntervalMin
            p[K.focusMin] = s.focusMin
            p[K.shortMin] = s.shortBreakMin
            p[K.longMin] = s.longBreakMin
            p[K.onboarded] = s.onboarded
            p.remove(K.legacyClockMode)
        }
        // Til activity yaratilishidan oldin sinxron kerak bo'ladi
        onLanguageSaved(current().language)
    }

    suspend fun setPomodoro(state: PomodoroState) {
        store.edit { p ->
            p[K.pomoPhase] = state.phase.name
            p[K.pomoEndAt] = state.endAt
            p[K.pomoRemaining] = state.remainingMs
            p[K.pomoCycle] = state.cycle
        }
    }

    private fun settingsFrom(p: Preferences): AppSettings {
        val d = AppSettings()
        return AppSettings(
            userName = p[K.userName] ?: d.userName,
            language = p[K.language] ?: d.language,
            theme = p[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: d.theme,
            notificationsEnabled = p[K.notifications] ?: d.notificationsEnabled,
            soundMode = p[K.soundMode]?.let { runCatching { SoundMode.valueOf(it) }.getOrNull() } ?: d.soundMode,
            toneUri = p[K.toneUri] ?: d.toneUri,
            toneName = p[K.toneName] ?: d.toneName,
            use24h = p[K.use24h] ?: d.use24h,
            timezone = p[K.timezone] ?: d.timezone,
            weekStartsMonday = p[K.weekMonday] ?: d.weekStartsMonday,
            useLocation = p[K.useLocation] ?: d.useLocation,
            cityName = p[K.cityName] ?: d.cityName,
            cityLat = p[K.cityLat] ?: d.cityLat,
            cityLon = p[K.cityLon] ?: d.cityLon,
            waterGoalMl = p[K.waterGoal] ?: d.waterGoalMl,
            waterReminders = p[K.waterReminders] ?: d.waterReminders,
            waterIntervalMin = p[K.waterInterval] ?: d.waterIntervalMin,
            focusMin = p[K.focusMin] ?: d.focusMin,
            shortBreakMin = p[K.shortMin] ?: d.shortBreakMin,
            longBreakMin = p[K.longMin] ?: d.longBreakMin,
            onboarded = p[K.onboarded] ?: d.onboarded,
        )
    }
}

/** Activity.attachBaseContext uchun sinxron til saqlagich. */
object LanguageStore {
    private const val PREFS = "dinova_lang"
    private const val KEY = "lang"

    fun save(context: Context, lang: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, lang).apply()
    }

    fun get(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "uz") ?: "uz"
}
