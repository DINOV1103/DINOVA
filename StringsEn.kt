package uz.dinova.app.core

import uz.dinova.app.data.DateKind
import uz.dinova.app.data.PomoPhase
import uz.dinova.app.data.Priority
import uz.dinova.app.data.Recurrence
import uz.dinova.app.data.SoundMode
import uz.dinova.app.data.ThemeMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/** English. */
object EnStrings : Strings {
    private val months = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val monthsShortList = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val weekdaysFull = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val weekdaysShort = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")

    private fun s(n: Long, one: String, many: String) = if (n == 1L) one else many
    private fun s(n: Int, one: String, many: String) = s(n.toLong(), one, many)

    override val slogan = "One App. Everything in Control."
    override val back = "Back"
    override val ok = "OK"
    override val cancel = "Cancel"
    override val save = "Save"
    override val delete = "Delete"
    override val edit = "Edit"
    override val add = "Add"
    override val close = "Close"
    override val search = "Search"
    override val refresh = "Refresh"
    override val retry = "Try again"
    override val loading = "Loading…"
    override val more = "More"
    override val today = "Today"
    override val tomorrow = "Tomorrow"
    override val now = "Now"
    override val notSet = "Not set"
    override val granted = "Granted"
    override val tapToGrant = "Tap to grant"
    override val checkInternet = "Check your internet connection and try again."
    override val offlineShowingCached = "Offline — showing the last saved data."
    override val min = "Min"
    override val max = "Max"
    override val history = "History"

    override val navHome = "Home"
    override val navCalendar = "Calendar"
    override val navCurrency = "Currency"
    override val navWeather = "Weather"
    override val navMore = "More"

    override fun greeting(hour: Int, name: String): String {
        val g = when (hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            in 18..22 -> "Good evening"
            else -> "Good night"
        }
        return if (name.isBlank()) "$g 👋" else "$g, $name 👋"
    }

    override fun assistantSummary(total: Int, done: Int, nextTitle: String?, nextTime: String?, overdue: Int): String {
        val left = total - done
        val base = when {
            total == 0 -> "No plans for today. Add a task and start your day productively."
            done == total -> "Great job! All $total tasks for today are done 🎉"
            nextTitle != null && nextTime != null -> "${tasksCount(left)} left today. Next: “$nextTitle” at $nextTime."
            else -> "${tasksCount(left)} left today. You've got this!"
        }
        return if (overdue > 0) "$base Overdue: $overdue." else base
    }

    override val productivity = "productivity"
    override val todayProgress = "Daily progress"
    override val total = "Total"
    override val completed = "Done"
    override val remaining = "Left"
    override val quickTaskHint = "Add a quick task…"
    override val todayTasks = "Today's tasks"
    override val seeAll = "See all"
    override val noTasksToday = "No tasks today"
    override val noTasksTodayHint = "Type in the field above or tap +."
    override val upcomingReminders = "Upcoming reminders"
    override val noUpcoming = "No scheduled reminders."
    override val notifications = "Notifications"
    override val sum = "UZS"
    override val nextTask = "Next task"
    override val noNextTask = "No timed tasks scheduled"
    override val noNextTaskHint = "Add a task with a time — DINOVA will count down to it."
    override val startsIn = "Starts in"
    override val todayTimeline = "Today's timeline"
    override val currentTime = "Current time"
    override val profile = "Profile"
    override val profileSubtitle = "Name, results and shortcuts"
    override val profileResults = "Results"
    override val focusTotal = "Total focus"
    override val saved = "Saved"
    override val postpone = "Postpone"
    override val cached = "Cached"
    override fun cachedAt(time: String) = "Cached · $time"
    override val missedReminder = "Missed reminder"

    override val newTask = "New task"
    override val editTask = "Edit task"
    override val taskTitle = "Task title"
    override val titleRequired = "Please enter a task title"
    override val description = "Description (optional)"
    override val date = "Date"
    override val time = "Time"
    override val chooseDate = "Pick date"
    override val chooseTime = "Pick time"
    override val noTime = "No time"
    override val priority = "Priority"
    override val reminder = "Reminder"
    override val reminderHint = "Notify me at the set time"
    override val repeat = "Repeat"
    override val markDone = "Mark as done"
    override val overdue = "Overdue"
    override val postponeHour = "Postpone 1 hour"
    override val moveTomorrow = "Move to tomorrow"
    override val moveToDate = "Move to another date"
    override val chooseAnotherTime = "Choose another time"
    override val inOneHour = "In 1 hour"
    override val thisEvening = "This evening"
    override val tomorrowMorning = "Tomorrow morning"
    override val deleteTaskTitle = "Delete task"
    override val deleteTaskText = "This task will be permanently deleted. Continue?"
    override val allTasks = "All tasks"
    override val allTasksDesc = "Search and filter"
    override val nothingHere = "Nothing here yet"
    override val nothingHereHint = "Pick another filter or add a task."

    override fun priorityName(p: Priority) = when (p) {
        Priority.LOW -> "Low"
        Priority.MEDIUM -> "Medium"
        Priority.HIGH -> "High"
    }
    override fun recurrenceName(r: Recurrence) = when (r) {
        Recurrence.NONE -> "None"
        Recurrence.DAILY -> "Daily"
        Recurrence.WEEKLY -> "Weekly"
        Recurrence.MONTHLY -> "Monthly"
        Recurrence.CUSTOM -> "Custom"
    }
    override fun reminderOffset(minutes: Int) = if (minutes == 0) "On time" else
        if (minutes >= 60) "${minutes / 60} h before" else "$minutes min before"
    override fun tasksCount(n: Int) = "$n " + s(n, "task", "tasks")
    override fun quickTaskFor(date: String) = "Add task · $date"
    override fun taskFilterName(name: String) = when (name) {
        "TODAY" -> "Today"
        "UPCOMING" -> "Upcoming"
        "OVERDUE" -> "Overdue"
        "COMPLETED" -> "Completed"
        else -> "All"
    }

    override fun weekdayShort(d: DayOfWeek) = weekdaysShort[d.value - 1]
    override fun weekdayDate(d: LocalDate) = "${weekdaysFull[d.dayOfWeek.value - 1]}, ${months[d.monthValue - 1]} ${d.dayOfMonth}"
    override fun shortDate(d: LocalDate): String {
        val base = "${monthsShortList[d.monthValue - 1]} ${d.dayOfMonth}"
        return if (d.year == LocalDate.now().year) base else "$base, ${d.year}"
    }
    override fun longDate(d: LocalDate) = "${months[d.monthValue - 1]} ${d.dayOfMonth}, ${d.year}"
    override fun dayMonth(day: Int, month: Int) = "${months[(month - 1).coerceIn(0, 11)]} $day"
    override fun monthYear(month: Int, year: Int) = "${months[month - 1]} $year"
    override fun monthShort(month: Int) = monthsShortList[month - 1]
    override fun relativeDay(d: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, d)) {
        0L -> "Today"
        1L -> "Tomorrow"
        -1L -> "Yesterday"
        in 2L..6L -> weekdaysFull[d.dayOfWeek.value - 1]
        else -> shortDate(d)
    }
    override fun minutesShort(n: Int) = "$n min"
    override fun inDuration(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            minutes < 1 -> "In less than a minute"
            h == 0L -> "In $m min"
            m == 0L -> "In $h " + s(h, "hour", "hours")
            else -> "In $h h $m min"
        }
    }

    override val calendar = "Calendar"
    override val calendarSubtitle = "Monthly plan and daily agenda"
    override val previousMonth = "Previous month"
    override val nextMonth = "Next month"
    override val previousDay = "Previous day"
    override val nextDay = "Next day"
    override val dayIsFree = "This day is free"
    override val dayIsFreeHint = "Add a task for this date."

    override val currency = "Exchange rates"
    override val currencySubtitle = "Official rates of the Central Bank of Uzbekistan"
    override val converter = "Converter"
    override val amount = "Amount"
    override val swap = "Swap"
    override val officialRates = "Official rates (UZS per unit)"
    override val increased = "Up"
    override val decreased = "Down"
    override val periodChange = "Change over period"
    override val historyInsufficient = "Not enough history for a chart yet. Rates update daily and history will build up over time."
    override val historyUnavailable = "Couldn't load history. Check your internet."
    override val ratesUnavailable = "Couldn't load rates"
    override val cbuSource = "Source: Central Bank of the Republic of Uzbekistan (cbu.uz). Rates are for reference."
    override val uzsName = "Uzbek sum"
    override fun cbuRateDate(date: String) = "CBU rate: $date"
    override fun updatedAt(time: String) = "Updated: $time"
    override fun daysRange(days: Int) = "$days " + s(days, "day", "days")
    override fun pointsCount(n: Int) = "$n data " + s(n, "point", "points")

    override val weather = "Weather"
    override val feelsLike = "Feels like"
    override val humidity = "Humidity"
    override val wind = "Wind"
    override val pressure = "Pressure"
    override val sunrise = "Sunrise"
    override val sunset = "Sunset"
    override val precipitation = "Precipitation"
    override val hourlyForecast = "Hourly forecast"
    override val fiveDayForecast = "5-day forecast"
    override val changeCity = "Change city"
    override val cityName = "City name"
    override val myLocation = "My location"
    override val currentLocation = "Current location"
    override val locationFailed = "Couldn't determine your location. Check the permission and GPS/network settings."
    override val weatherUnavailable = "Couldn't load the weather"
    override fun weatherDesc(code: Int) = when (weatherKind(code)) {
        WeatherKind.CLEAR -> "Clear sky"
        WeatherKind.MAINLY_CLEAR -> "Mainly clear"
        WeatherKind.PARTLY_CLOUDY -> "Partly cloudy"
        WeatherKind.OVERCAST -> "Overcast"
        WeatherKind.FOG -> "Fog"
        WeatherKind.DRIZZLE -> "Drizzle"
        WeatherKind.FREEZING_DRIZZLE -> "Freezing drizzle"
        WeatherKind.RAIN_LIGHT -> "Light rain"
        WeatherKind.RAIN -> "Rain"
        WeatherKind.RAIN_HEAVY -> "Heavy rain"
        WeatherKind.FREEZING_RAIN -> "Freezing rain"
        WeatherKind.SNOW_LIGHT -> "Light snow"
        WeatherKind.SNOW -> "Snow"
        WeatherKind.SNOW_HEAVY -> "Heavy snow"
        WeatherKind.SNOW_GRAINS -> "Snow grains"
        WeatherKind.SHOWERS -> "Rain showers"
        WeatherKind.SHOWERS_HEAVY -> "Heavy showers"
        WeatherKind.SNOW_SHOWERS -> "Snow showers"
        WeatherKind.THUNDER -> "Thunderstorm"
        WeatherKind.THUNDER_HAIL -> "Thunderstorm with hail"
        WeatherKind.UNKNOWN -> "Unknown"
    }
    override fun windValue(ms: Double) = "%.1f m/s".format(Locale.US, ms)
    override fun pressureValue(hpa: Double) = "${Math.round(hpa)} hPa"

    override val moreSubtitle = "Everyday tools"
    override val toolAlarm = "Alarm clock"
    override val toolAlarmDesc = "Morning and repeating alarms"
    override val toolNotes = "Notes"
    override val toolNotesDesc = "Keep ideas and info"
    override val toolGoals = "Daily goals"
    override val toolGoalsDesc = "What do you want to achieve today?"
    override val toolHabits = "Habits"
    override val toolHabitsDesc = "Build healthy habits"
    override val toolWater = "Water"
    override val toolWaterDesc = "Daily intake and reminders"
    override val toolBirthdays = "Birthdays"
    override val toolBirthdaysDesc = "Never forget loved ones"
    override val toolImportantDates = "Important dates"
    override val toolImportantDatesDesc = "Anniversaries, payments, events"
    override val toolPomodoro = "Pomodoro"
    override val toolPomodoroDesc = "Focus timer"
    override val toolShopping = "Shopping list"
    override val toolShoppingDesc = "What to buy"
    override val toolStats = "Statistics"
    override val toolStatsDesc = "Productivity insights"
    override val settings = "Settings"
    override val settingsDesc = "Language, theme, notifications"

    override val newNote = "New note"
    override val editNote = "Edit note"
    override val noteTitle = "Title"
    override val noteContent = "Text"
    override val untitled = "Untitled"
    override val pin = "Pin"
    override val pinned = "Pinned"
    override val noNotes = "No notes"
    override val noNotesHint = "Create your first note with the + button."
    override val deleteNoteTitle = "Delete note"
    override val deleteNoteText = "This note will be permanently deleted."
    override fun itemsCount(n: Int) = "$n " + s(n, "item", "items")

    override val newGoalHint = "New goal…"
    override val noGoals = "No goals for this day"
    override val noGoalsHint = "Set 3 key goals — it helps you focus."
    override fun goalsProgress(done: Int, total: Int) = "$done of $total done"

    override val newHabit = "New habit"
    override val habitName = "Habit name"
    override val noHabits = "No habits yet"
    override val noHabitsHint = "For example: reading, exercise, waking up early."
    override val deleteHabitTitle = "Delete habit"
    override fun deleteHabitText(name: String) = "“$name” and its entire history will be deleted."
    override fun habitsSubtitle(done: Int, total: Int) = "Today: $done / $total"
    override fun streakDays(n: Int) = " $n-day streak"

    override val productName = "Item name"
    override val quantity = "Quantity (optional)"
    override val clearChecked = "Clear checked"
    override val noShopping = "The list is empty"
    override val noShoppingHint = "Add the items you need."
    override fun shoppingProgress(checked: Int, total: Int) = "$checked of $total bought"

    override val waterGoalReached = "Daily goal reached! 💧"
    override val last7Days = "Last 7 days"
    override val waterReminders = "Water reminders"
    override val waterRemindersHint = "08:00–22:00, until the goal is reached"
    override val dailyGoal = "Daily goal"
    override val todayLog = "Today's log"
    override val customAmount = "Custom amount"
    override val amountMl = "Amount (ml)"
    override val waterTitle = "Time to drink water 💧"
    override fun ml(n: Int) = "${Fmt.int(n)} ml"
    override fun waterLeft(left: Int) = "${ml(left)} left to your goal"
    override fun everyMinutes(m: Int) = if (m % 60 == 0) "Every ${m / 60} h" else "Every $m min"
    override fun waterText(consumed: Int, goal: Int) = "Today ${ml(consumed)} / ${ml(goal)}. Have a glass of water!"

    override val start = "Start"
    override val pause = "Pause"
    override val resume = "Resume"
    override val reset = "Reset"
    override val skip = "Skip"
    override val todayFocus = "Today's focus"
    override val sessions = "sessions"
    override val focusTime = "focus time"
    override val durations = "Durations"
    override val pomodoroHint = "The timer keeps running even when the app is closed — you'll get a notification when it ends. A long break follows every 4 sessions."
    override fun phaseName(p: PomoPhase) = when (p) {
        PomoPhase.FOCUS -> "Focus"
        PomoPhase.SHORT_BREAK -> "Short break"
        PomoPhase.LONG_BREAK -> "Long break"
    }
    override fun focusNotification(finished: PomoPhase) = when (finished) {
        PomoPhase.FOCUS -> "Focus session complete 🎯" to "Great work! Take a short break."
        else -> "Break is over ⏰" to "Time to start a new focus session."
    }

    override val alarmTitle = "Alarm"
    override val alarmDismiss = "Dismiss"
    override val alarmSnooze = "Snooze 5 minutes"
    override val alarmLabel = "Label (optional)"
    override val newAlarm = "New alarm"
    override val editAlarm = "Edit alarm"
    override val nextAlarm = "Next alarm"
    override val noAlarms = "No alarms"
    override val noAlarmsHint = "Add an alarm with the + button."
    override val deleteAlarmTitle = "Delete alarm"
    override val deleteAlarmText = "This alarm will be deleted."
    override val once = "Once"
    override val weekdays = "Weekdays"
    override val everyDay = "Every day"
    override val vibration = "Vibration"
    override val exactAlarmWarning = "Exact reminders are not allowed — reminders may be delayed. Tap to fix."
    override val fullScreenWarning = "Allow full-screen alarms (to show on the lock screen)."
    override fun alarmDays(mask: Int) = describeMask(mask, everyDay, weekdays, once) { weekdayShort(it) }

    override val birthday = "Birthday"
    override val importantDate = "Important date"
    override val addDate = "Add date"
    override val editDate = "Edit date"
    override val personName = "Name"
    override val eventName = "Event name"
    override val yearKnown = "Year known"
    override val remindMe = "Remind me"
    override val note = "Note"
    override val noBirthdays = "No birthdays added"
    override val noDates = "No important dates added"
    override val datesHint = "DINOVA reminds you the day before and on the morning of the day."
    override val deleteDateTitle = "Delete date"
    override fun deleteDateText(title: String) = "“$title” will be deleted."
    override fun daysLeft(n: Long) = when (n) {
        0L -> "Today! 🎉"
        1L -> "Tomorrow"
        else -> "In $n days"
    }
    override fun turnsAge(n: Int) = "turns $n"
    override fun specialDateNotification(title: String, kind: DateKind, age: Int?, tomorrow: Boolean): Pair<String, String> {
        val agePart = if (kind == DateKind.BIRTHDAY && age != null && age > 0) " (turns $age)" else ""
        return when {
            kind == DateKind.BIRTHDAY && !tomorrow -> "🎂 Today is $title's birthday$agePart" to "Don't forget to congratulate them!"
            kind == DateKind.BIRTHDAY -> "🎁 Tomorrow is $title's birthday$agePart" to "Prepare a gift and wishes in advance."
            !tomorrow -> "📌 Today: $title" to "Important date — check your plans."
            else -> "📌 Tomorrow: $title" to "An important date is coming up."
        }
    }

    override val statsSubtitle = "Productivity insights"
    override val completionRate = "Completion rate"
    override val completionRateHint = "Planned tasks over the last 30 days"
    override val days30 = "30 days"
    override val thisWeek = "This week"
    override val missed = "Missed"
    override val streak = "Day streak"
    override val totalCompleted = "Total done"
    override val focusWeek = "Focus this week"
    override val dailyCompleted = "Completed per day"
    override val weeklyProgress = "Weekly progress (%)"
    override val monthlyProgress = "Completed per month"
    override val activityHistory = "Activity history"
    override val activityHistoryHint = "Last 16 weeks — each cell is one day"
    override val byPriority = "By priority (30 days)"
    override fun todayOf(done: Int, total: Int) = "Today: $done / $total done"

    override val noNotifications = "No notifications"
    override val noNotificationsHint = "Your reminders will be kept here."
    override val clearAll = "Clear all"
    override val clearNotificationsText = "The notification history will be deleted."
    override val notifDone = "✓ Done"
    override val notifSnooze10 = "+10 min"
    override val notifSnooze30 = "+30 min"
    override val notifPickTime = "Other time"
    override val channelTasks = "Task reminders"
    override val channelTasksDesc = "When a task is due"
    override val channelAlarms = "Alarm clock"
    override val channelAlarmsDesc = "Alarm signals"
    override val channelWater = "Water reminders"
    override val channelDates = "Birthdays and dates"
    override val channelFocus = "Pomodoro"
    override val channelGeneral = "General"
    override val testNotifTitle = "DINOVA test"
    override val testNotifText = "Notifications are working correctly ✅"
    override fun reminderText(time: String?, description: String): String {
        val t = if (time != null) "⏰ $time" else "⏰ Reminder"
        return if (description.isBlank()) t else "$t · $description"
    }
    override fun summaryTitle(name: String) = if (name.isBlank()) "Good morning! ☀️" else "Good morning, $name! ☀️"
    override fun summaryText(count: Int) = "${tasksCount(count)} waiting for you today."

    override val sectionGeneral = "General"
    override val sectionNotifications = "Notifications"
    override val sectionSound = "Sound"
    override val sectionDateTime = "Date & time"
    override val sectionLocation = "Location"
    override val sectionData = "Data"
    override val sectionAbout = "About"
    override val yourName = "Your name"
    override val language = "Language"
    override val theme = "Theme"
    override val notificationsHint = "Task, water and date reminders"
    override val permissionNotifications = "Notification permission"
    override val exactAlarms = "Exact reminders"
    override val fullScreenAlarms = "Full-screen alarm"
    override val batteryOptimization = "Battery optimization"
    override val batteryOptimizationHint = "Disable restrictions for DINOVA so reminders are not delayed"
    override val testNotification = "Test notification"
    override val testNotificationHint = "Check sound and look"
    override val notificationTone = "Reminder sound"
    override val defaultTone = "Default"
    override val format24h = "24-hour format"
    override val timezone = "Time zone"
    override val deviceZone = "device"
    override val weekStart = "Week starts on"
    override val monday = "Monday"
    override val sunday = "Sunday"
    override val useLocation = "Use location"
    override val backup = "Create backup"
    override val backupHint = "Save all data to a JSON file"
    override val backupFailed = "Couldn't create the backup"
    override val restore = "Restore"
    override val restoreHint = "Bring back data from a backup file"
    override val restoreConfirm = "Current data will be replaced with the data from the file. Continue?"
    override val restoreFailed = "Couldn't read the file, or it isn't a DINOVA backup"
    override val aboutDinova = "About DINOVA"
    override val privacyPolicy = "Privacy policy"
    override val privacyShort = "Your data stays on your device"
    override fun languageName(code: String) = when (code) {
        "ru" -> "Русский"
        "en" -> "English"
        else -> "Oʻzbekcha"
    }
    override fun themeName(m: ThemeMode) = when (m) {
        ThemeMode.DARK -> "Dark"
        ThemeMode.LIGHT -> "Light"
        ThemeMode.SYSTEM -> "System default"
    }
    override fun soundModeName(m: SoundMode) = when (m) {
        SoundMode.SOUND -> "Sound"
        SoundMode.VIBRATE -> "Vibrate only"
        SoundMode.SILENT -> "Silent"
    }
    override fun backupDone(n: Int) = "Backup saved: $n " + s(n, "record", "records")
    override fun restoreDone(n: Int) = "Restored: $n " + s(n, "record", "records")

    override val aboutText = "DINOVA is a personal assistant that brings tasks, smart reminders, a calendar, exchange rates, weather and productivity tools together in one premium app. All personal data is stored only on your device."
    override val features = "Features"
    override val featureList = listOf(
        "Tasks: priority, repeat, reminders, postpone",
        "Exact notifications with quick actions",
        "Monthly calendar and daily agenda",
        "Official CBU rates, converter, charts",
        "Weather: hourly and 5-day forecast",
        "Alarm clock, notes, goals, habits, water, Pomodoro",
        "Birthdays, important dates, shopping list",
        "Productivity statistics and activity map",
        "Backup and restore",
    )
    override val dataSources = "Data sources"
    override val dataSourcesText = "Exchange rates: Central Bank of the Republic of Uzbekistan (cbu.uz).\nWeather and city search: Open-Meteo (open-meteo.com).\nThe app never shows made-up or estimated financial data."
    override val privacySections = listOf(
        "What is stored" to "Tasks, notes, goals, habits, dates and settings are stored only in the internal database on your device. DINOVA needs no account and does not send your data to any server.",
        "Network requests" to "The app talks to only two sources: cbu.uz for exchange rates and open-meteo.com for weather. Weather requests include only the city coordinates.",
        "Location" to "Location permission is optional and used only for weather. Coordinates are not stored or shared with third parties (other than the Open-Meteo request).",
        "Notifications" to "All reminders are scheduled on the device itself (AlarmManager, WorkManager). No push servers are used.",
        "Backups" to "Backup files are saved where you choose and stay under your control.",
        "Ads and tracking" to "DINOVA uses no ads, analytics or tracking libraries.",
    )
    override val onboardingTitle = "Welcome!"
    override val onboardingText = "Choose a language and tell us what to call you."
    override val allowNotifications = "Allow notifications"
    override val allowNotificationsHint = "So reminders and alarms arrive on time"
    override val getStarted = "Get started"
}
