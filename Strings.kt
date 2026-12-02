package uz.dinova.app.core

import androidx.compose.runtime.staticCompositionLocalOf
import uz.dinova.app.data.DateKind
import uz.dinova.app.data.PomoPhase
import uz.dinova.app.data.Priority
import uz.dinova.app.data.Recurrence
import uz.dinova.app.data.SoundMode
import uz.dinova.app.data.ThemeMode
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * DINOVA lokalizatsiyasi. Standart til — oʻzbek (lotin).
 * Har bir til barcha maydonlarni toʻldirishi shart: tarjima tushib qolsa, ilova kompilyatsiya boʻlmaydi.
 */
interface Strings {
    // ---- Umumiy ----
    val slogan: String
    val back: String
    val ok: String
    val cancel: String
    val save: String
    val delete: String
    val edit: String
    val add: String
    val close: String
    val search: String
    val refresh: String
    val retry: String
    val loading: String
    val more: String
    val today: String
    val tomorrow: String
    val now: String
    val notSet: String
    val granted: String
    val tapToGrant: String
    val checkInternet: String
    val offlineShowingCached: String
    val min: String
    val max: String
    val history: String

    // ---- Navigatsiya ----
    val navHome: String
    val navCalendar: String
    val navCurrency: String
    val navWeather: String
    val navMore: String

    // ---- Bosh sahifa ----
    fun greeting(hour: Int, name: String): String
    fun assistantSummary(total: Int, done: Int, nextTitle: String?, nextTime: String?, overdue: Int): String
    val productivity: String
    val todayProgress: String
    val total: String
    val completed: String
    val remaining: String
    val quickTaskHint: String
    val todayTasks: String
    val seeAll: String
    val noTasksToday: String
    val noTasksTodayHint: String
    val upcomingReminders: String
    val noUpcoming: String
    val notifications: String
    val sum: String
    val nextTask: String
    val noNextTask: String
    val noNextTaskHint: String
    val startsIn: String
    val todayTimeline: String
    /** Salomlashuvning o'zi (ismsiz, emojisiz): "Xayrli kun" */
    fun greetingWord(hour: Int): String = greeting(hour, "").removeSuffix("👋").trim()
    val currentTime: String

    // ---- 3.0: profil, ma'lumot holati, amallar ----
    val profile: String
    val profileSubtitle: String
    val profileResults: String
    val focusTotal: String
    val saved: String
    val postpone: String
    val cached: String
    fun cachedAt(time: String): String
    val missedReminder: String

    // ---- Vazifalar ----
    val newTask: String
    val editTask: String
    val taskTitle: String
    val titleRequired: String
    val description: String
    val date: String
    val time: String
    val chooseDate: String
    val chooseTime: String
    val noTime: String
    val priority: String
    val reminder: String
    val reminderHint: String
    val repeat: String
    val markDone: String
    val overdue: String
    val postponeHour: String
    val moveTomorrow: String
    val moveToDate: String
    val chooseAnotherTime: String
    val inOneHour: String
    val thisEvening: String
    val tomorrowMorning: String
    val deleteTaskTitle: String
    val deleteTaskText: String
    val allTasks: String
    val allTasksDesc: String
    val nothingHere: String
    val nothingHereHint: String
    fun priorityName(p: Priority): String
    fun recurrenceName(r: Recurrence): String
    fun reminderOffset(minutes: Int): String
    fun tasksCount(n: Int): String
    fun quickTaskFor(date: String): String
    fun taskFilterName(name: String): String

    // ---- Sana/vaqt ----
    fun weekdayShort(d: DayOfWeek): String
    fun weekdayDate(d: LocalDate): String
    fun shortDate(d: LocalDate): String
    fun longDate(d: LocalDate): String
    fun dayMonth(day: Int, month: Int): String
    fun monthYear(month: Int, year: Int): String
    fun monthShort(month: Int): String
    fun relativeDay(d: LocalDate, today: LocalDate): String
    fun minutesShort(n: Int): String
    fun inDuration(minutes: Long): String

    // ---- Kalendar ----
    val calendar: String
    val calendarSubtitle: String
    val previousMonth: String
    val nextMonth: String
    val previousDay: String
    val nextDay: String
    val dayIsFree: String
    val dayIsFreeHint: String

    // ---- Valyuta ----
    val currency: String
    val currencySubtitle: String
    val converter: String
    val amount: String
    val swap: String
    val officialRates: String
    val increased: String
    val decreased: String
    val periodChange: String
    val historyInsufficient: String
    val historyUnavailable: String
    val ratesUnavailable: String
    val cbuSource: String
    val uzsName: String
    fun cbuRateDate(date: String): String
    fun updatedAt(time: String): String
    fun daysRange(days: Int): String
    fun pointsCount(n: Int): String

    // ---- Ob-havo ----
    val weather: String
    val feelsLike: String
    val humidity: String
    val wind: String
    val pressure: String
    val sunrise: String
    val sunset: String
    val precipitation: String
    val hourlyForecast: String
    val fiveDayForecast: String
    val changeCity: String
    val cityName: String
    val myLocation: String
    val currentLocation: String
    val locationFailed: String
    val weatherUnavailable: String
    fun weatherDesc(code: Int): String
    fun windValue(ms: Double): String
    fun pressureValue(hpa: Double): String

    // ---- Boshqalar / vositalar ----
    val moreSubtitle: String
    val toolAlarm: String
    val toolAlarmDesc: String
    val toolNotes: String
    val toolNotesDesc: String
    val toolGoals: String
    val toolGoalsDesc: String
    val toolHabits: String
    val toolHabitsDesc: String
    val toolWater: String
    val toolWaterDesc: String
    val toolBirthdays: String
    val toolBirthdaysDesc: String
    val toolImportantDates: String
    val toolImportantDatesDesc: String
    val toolPomodoro: String
    val toolPomodoroDesc: String
    val toolShopping: String
    val toolShoppingDesc: String
    val toolStats: String
    val toolStatsDesc: String
    val settings: String
    val settingsDesc: String

    // ---- Qaydlar ----
    val newNote: String
    val editNote: String
    val noteTitle: String
    val noteContent: String
    val untitled: String
    val pin: String
    val pinned: String
    val noNotes: String
    val noNotesHint: String
    val deleteNoteTitle: String
    val deleteNoteText: String
    fun itemsCount(n: Int): String

    // ---- Maqsadlar ----
    val newGoalHint: String
    val noGoals: String
    val noGoalsHint: String
    fun goalsProgress(done: Int, total: Int): String

    // ---- Odatlar ----
    val newHabit: String
    val habitName: String
    val noHabits: String
    val noHabitsHint: String
    val deleteHabitTitle: String
    fun deleteHabitText(name: String): String
    fun habitsSubtitle(done: Int, total: Int): String
    fun streakDays(n: Int): String

    // ---- Xaridlar ----
    val productName: String
    val quantity: String
    val clearChecked: String
    val noShopping: String
    val noShoppingHint: String
    fun shoppingProgress(checked: Int, total: Int): String

    // ---- Suv ----
    val waterGoalReached: String
    val last7Days: String
    val waterReminders: String
    val waterRemindersHint: String
    val dailyGoal: String
    val todayLog: String
    val customAmount: String
    val amountMl: String
    val waterTitle: String
    fun ml(n: Int): String
    fun waterLeft(left: Int): String
    fun everyMinutes(m: Int): String
    fun waterText(consumed: Int, goal: Int): String

    // ---- Pomodoro ----
    val start: String
    val pause: String
    val resume: String
    val reset: String
    val skip: String
    val todayFocus: String
    val sessions: String
    val focusTime: String
    val durations: String
    val pomodoroHint: String
    fun phaseName(p: PomoPhase): String
    fun focusNotification(finished: PomoPhase): Pair<String, String>

    // ---- Budilnik ----
    val alarmTitle: String
    val alarmDismiss: String
    val alarmSnooze: String
    val alarmLabel: String
    val newAlarm: String
    val editAlarm: String
    val nextAlarm: String
    val noAlarms: String
    val noAlarmsHint: String
    val deleteAlarmTitle: String
    val deleteAlarmText: String
    val once: String
    val weekdays: String
    val everyDay: String
    val vibration: String
    val exactAlarmWarning: String
    val fullScreenWarning: String
    fun alarmDays(mask: Int): String

    // ---- Sanalar ----
    val birthday: String
    val importantDate: String
    val addDate: String
    val editDate: String
    val personName: String
    val eventName: String
    val yearKnown: String
    val remindMe: String
    val note: String
    val noBirthdays: String
    val noDates: String
    val datesHint: String
    val deleteDateTitle: String
    fun deleteDateText(title: String): String
    fun daysLeft(n: Long): String
    fun turnsAge(n: Int): String
    fun specialDateNotification(title: String, kind: DateKind, age: Int?, tomorrow: Boolean): Pair<String, String>

    // ---- Statistika ----
    val statsSubtitle: String
    val completionRate: String
    val completionRateHint: String
    val days30: String
    val thisWeek: String
    val missed: String
    val streak: String
    val totalCompleted: String
    val focusWeek: String
    val dailyCompleted: String
    val weeklyProgress: String
    val monthlyProgress: String
    val activityHistory: String
    val activityHistoryHint: String
    val byPriority: String
    fun todayOf(done: Int, total: Int): String

    // ---- Bildirishnomalar ----
    val noNotifications: String
    val noNotificationsHint: String
    val clearAll: String
    val clearNotificationsText: String
    val notifDone: String
    val notifSnooze10: String
    val notifSnooze30: String
    val notifPickTime: String
    val channelTasks: String
    val channelTasksDesc: String
    val channelAlarms: String
    val channelAlarmsDesc: String
    val channelWater: String
    val channelDates: String
    val channelFocus: String
    val channelGeneral: String
    val testNotifTitle: String
    val testNotifText: String
    fun reminderText(time: String?, description: String): String
    fun summaryTitle(name: String): String
    fun summaryText(count: Int): String

    // ---- Sozlamalar ----
    val sectionGeneral: String
    val sectionNotifications: String
    val sectionSound: String
    val sectionDateTime: String
    val sectionLocation: String
    val sectionData: String
    val sectionAbout: String
    val yourName: String
    val language: String
    val theme: String
    val notificationsHint: String
    val permissionNotifications: String
    val exactAlarms: String
    val fullScreenAlarms: String
    val batteryOptimization: String
    val batteryOptimizationHint: String
    val testNotification: String
    val testNotificationHint: String
    val notificationTone: String
    val defaultTone: String
    val format24h: String
    val timezone: String
    val deviceZone: String
    val weekStart: String
    val monday: String
    val sunday: String
    val useLocation: String
    val backup: String
    val backupHint: String
    val backupFailed: String
    val restore: String
    val restoreHint: String
    val restoreConfirm: String
    val restoreFailed: String
    val aboutDinova: String
    val privacyPolicy: String
    val privacyShort: String
    fun languageName(code: String): String
    fun themeName(m: ThemeMode): String
    fun soundModeName(m: SoundMode): String
    fun backupDone(n: Int): String
    fun restoreDone(n: Int): String

    // ---- Ilova haqida / onboarding ----
    val aboutText: String
    val features: String
    val featureList: List<String>
    val dataSources: String
    val dataSourcesText: String
    val privacySections: List<Pair<String, String>>
    val onboardingTitle: String
    val onboardingText: String
    val allowNotifications: String
    val allowNotificationsHint: String
    val getStarted: String

    companion object {
        fun of(lang: String): Strings = when (lang) {
            "ru" -> RuStrings
            "en" -> EnStrings
            else -> UzStrings
        }
    }
}

val LocalStrings = staticCompositionLocalOf<Strings> { UzStrings }

/** WMO ob-havo kodini guruhga ajratish (tarjimalar uchun umumiy). */
enum class WeatherKind { CLEAR, MAINLY_CLEAR, PARTLY_CLOUDY, OVERCAST, FOG, DRIZZLE, FREEZING_DRIZZLE, RAIN_LIGHT, RAIN, RAIN_HEAVY, FREEZING_RAIN, SNOW_LIGHT, SNOW, SNOW_HEAVY, SNOW_GRAINS, SHOWERS, SHOWERS_HEAVY, SNOW_SHOWERS, THUNDER, THUNDER_HAIL, UNKNOWN }

fun weatherKind(code: Int): WeatherKind = when (code) {
    0 -> WeatherKind.CLEAR
    1 -> WeatherKind.MAINLY_CLEAR
    2 -> WeatherKind.PARTLY_CLOUDY
    3 -> WeatherKind.OVERCAST
    45, 48 -> WeatherKind.FOG
    51, 53, 55 -> WeatherKind.DRIZZLE
    56, 57 -> WeatherKind.FREEZING_DRIZZLE
    61 -> WeatherKind.RAIN_LIGHT
    63 -> WeatherKind.RAIN
    65 -> WeatherKind.RAIN_HEAVY
    66, 67 -> WeatherKind.FREEZING_RAIN
    71 -> WeatherKind.SNOW_LIGHT
    73 -> WeatherKind.SNOW
    75 -> WeatherKind.SNOW_HEAVY
    77 -> WeatherKind.SNOW_GRAINS
    80, 81 -> WeatherKind.SHOWERS
    82 -> WeatherKind.SHOWERS_HEAVY
    85, 86 -> WeatherKind.SNOW_SHOWERS
    95 -> WeatherKind.THUNDER
    96, 99 -> WeatherKind.THUNDER_HAIL
    else -> WeatherKind.UNKNOWN
}

/** Ish kunlari / har kuni maskasini aniqlash (budilnik uchun). */
fun describeMask(mask: Int, everyDay: String, weekdays: String, once: String, short: (DayOfWeek) -> String): String = when (mask) {
    0 -> once
    Days.ALL -> everyDay
    Days.WEEKDAYS -> weekdays
    else -> DayOfWeek.values().filter { Days.has(mask, it) }.joinToString(", ") { short(it) }
}
