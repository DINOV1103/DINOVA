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

/** Русский язык. */
object RuStrings : Strings {
    private val monthsGen = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")
    private val monthsNom = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")
    private val monthsShortList = listOf("Янв", "Фев", "Мар", "Апр", "Май", "Июн", "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек")
    private val weekdaysFull = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
    private val weekdaysShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    private fun plural(n: Long, one: String, few: String, many: String): String {
        val a = kotlin.math.abs(n) % 100
        val b = a % 10
        return when {
            a in 11L..14L -> many
            b == 1L -> one
            b in 2L..4L -> few
            else -> many
        }
    }
    private fun plural(n: Int, one: String, few: String, many: String) = plural(n.toLong(), one, few, many)

    override val slogan = "Одно приложение. Всё под контролем."
    override val back = "Назад"
    override val ok = "OK"
    override val cancel = "Отмена"
    override val save = "Сохранить"
    override val delete = "Удалить"
    override val edit = "Изменить"
    override val add = "Добавить"
    override val close = "Закрыть"
    override val search = "Поиск"
    override val refresh = "Обновить"
    override val retry = "Повторить"
    override val loading = "Загрузка…"
    override val more = "Ещё"
    override val today = "Сегодня"
    override val tomorrow = "Завтра"
    override val now = "Сейчас"
    override val notSet = "Не указано"
    override val granted = "Разрешено"
    override val tapToGrant = "Нажмите, чтобы разрешить"
    override val checkInternet = "Проверьте подключение к интернету и попробуйте снова."
    override val offlineShowingCached = "Нет сети — показаны последние сохранённые данные."
    override val min = "Мин"
    override val max = "Макс"
    override val history = "История"

    override val navHome = "Главная"
    override val navCalendar = "Календарь"
    override val navCurrency = "Валюта"
    override val navWeather = "Погода"
    override val navMore = "Ещё"

    override fun greeting(hour: Int, name: String): String {
        val g = when (hour) {
            in 5..11 -> "Доброе утро"
            in 12..17 -> "Добрый день"
            in 18..22 -> "Добрый вечер"
            else -> "Доброй ночи"
        }
        return if (name.isBlank()) "$g 👋" else "$g, $name 👋"
    }

    override fun assistantSummary(total: Int, done: Int, nextTitle: String?, nextTime: String?, overdue: Int): String {
        val left = total - done
        val base = when {
            total == 0 -> "На сегодня планов нет. Добавьте задачу и начните день продуктивно."
            done == total -> "Отлично! Все задачи на сегодня выполнены 🎉"
            nextTitle != null && nextTime != null -> "Осталось ${tasksCount(left)}. Следующая: «$nextTitle» — $nextTime."
            else -> "Осталось ${tasksCount(left)}. У вас всё получится!"
        }
        return if (overdue > 0) "$base Просрочено: $overdue." else base
    }

    override val productivity = "продуктивность"
    override val todayProgress = "Прогресс дня"
    override val total = "Всего"
    override val completed = "Выполнено"
    override val remaining = "Осталось"
    override val quickTaskHint = "Быстрая задача…"
    override val todayTasks = "Задачи на сегодня"
    override val seeAll = "Все"
    override val noTasksToday = "Сегодня задач нет"
    override val noTasksTodayHint = "Напишите в поле выше или нажмите +."
    override val upcomingReminders = "Ближайшие напоминания"
    override val noUpcoming = "Запланированных напоминаний нет."
    override val notifications = "Уведомления"
    override val sum = "сум"
    override val nextTask = "Следующая задача"
    override val noNextTask = "Нет задач со временем"
    override val noNextTaskHint = "Добавьте задачу со временем — DINOVA начнёт обратный отсчёт."
    override val startsIn = "До начала"
    override val todayTimeline = "План на сегодня"
    override val currentTime = "Текущее время"
    override val profile = "Профиль"
    override val profileSubtitle = "Имя, результаты и ссылки"
    override val profileResults = "Результаты"
    override val focusTotal = "Всего фокуса"
    override val saved = "Сохранено"
    override val postpone = "Отложить"
    override val cached = "Кэш"
    override fun cachedAt(time: String) = "Кэш · $time"
    override val missedReminder = "Пропущенное напоминание"

    override val newTask = "Новая задача"
    override val editTask = "Редактировать задачу"
    override val taskTitle = "Название задачи"
    override val titleRequired = "Введите название задачи"
    override val description = "Описание (необязательно)"
    override val date = "Дата"
    override val time = "Время"
    override val chooseDate = "Выбрать дату"
    override val chooseTime = "Выбрать время"
    override val noTime = "Без времени"
    override val priority = "Приоритет"
    override val reminder = "Напоминание"
    override val reminderHint = "Уведомление в назначенное время"
    override val repeat = "Повтор"
    override val markDone = "Отметить выполненной"
    override val overdue = "Просрочено"
    override val postponeHour = "Отложить на 1 час"
    override val moveTomorrow = "Перенести на завтра"
    override val moveToDate = "Перенести на другую дату"
    override val chooseAnotherTime = "Выбрать другое время"
    override val inOneHour = "Через час"
    override val thisEvening = "Сегодня вечером"
    override val tomorrowMorning = "Завтра утром"
    override val deleteTaskTitle = "Удалить задачу"
    override val deleteTaskText = "Задача будет удалена навсегда. Продолжить?"
    override val allTasks = "Все задачи"
    override val allTasksDesc = "Поиск и фильтры"
    override val nothingHere = "Здесь пока пусто"
    override val nothingHereHint = "Выберите другой фильтр или добавьте задачу."

    override fun priorityName(p: Priority) = when (p) {
        Priority.LOW -> "Низкий"
        Priority.MEDIUM -> "Средний"
        Priority.HIGH -> "Высокий"
    }
    override fun recurrenceName(r: Recurrence) = when (r) {
        Recurrence.NONE -> "Нет"
        Recurrence.DAILY -> "Ежедневно"
        Recurrence.WEEKLY -> "Еженедельно"
        Recurrence.MONTHLY -> "Ежемесячно"
        Recurrence.CUSTOM -> "Свой"
    }
    override fun reminderOffset(minutes: Int) = if (minutes == 0) "Вовремя" else
        if (minutes >= 60) "За ${minutes / 60} ч" else "За $minutes мин"
    override fun tasksCount(n: Int) = "$n " + plural(n, "задача", "задачи", "задач")
    override fun quickTaskFor(date: String) = "Добавить задачу · $date"
    override fun taskFilterName(name: String) = when (name) {
        "TODAY" -> "Сегодня"
        "UPCOMING" -> "Предстоящие"
        "OVERDUE" -> "Просроченные"
        "COMPLETED" -> "Выполненные"
        else -> "Все"
    }

    override fun weekdayShort(d: DayOfWeek) = weekdaysShort[d.value - 1]
    override fun weekdayDate(d: LocalDate) = "${weekdaysFull[d.dayOfWeek.value - 1]}, ${d.dayOfMonth} ${monthsGen[d.monthValue - 1]}"
    override fun shortDate(d: LocalDate): String {
        val base = "${d.dayOfMonth} ${monthsGen[d.monthValue - 1]}"
        return if (d.year == LocalDate.now().year) base else "$base ${d.year}"
    }
    override fun longDate(d: LocalDate) = "${d.dayOfMonth} ${monthsGen[d.monthValue - 1]} ${d.year}"
    override fun dayMonth(day: Int, month: Int) = "$day ${monthsGen[(month - 1).coerceIn(0, 11)]}"
    override fun monthYear(month: Int, year: Int) = "${monthsNom[month - 1]} $year"
    override fun monthShort(month: Int) = monthsShortList[month - 1]
    override fun relativeDay(d: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, d)) {
        0L -> "Сегодня"
        1L -> "Завтра"
        -1L -> "Вчера"
        in 2L..6L -> weekdaysFull[d.dayOfWeek.value - 1]
        else -> shortDate(d)
    }
    override fun minutesShort(n: Int) = "$n мин"
    override fun inDuration(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            minutes < 1 -> "Меньше минуты"
            h == 0L -> "Через $m мин"
            m == 0L -> "Через $h " + plural(h, "час", "часа", "часов")
            else -> "Через $h ч $m мин"
        }
    }

    override val calendar = "Календарь"
    override val calendarSubtitle = "План на месяц и распорядок дня"
    override val previousMonth = "Предыдущий месяц"
    override val nextMonth = "Следующий месяц"
    override val previousDay = "Предыдущий день"
    override val nextDay = "Следующий день"
    override val dayIsFree = "День свободен"
    override val dayIsFreeHint = "Добавьте задачу на эту дату."

    override val currency = "Курсы валют"
    override val currencySubtitle = "Официальный курс ЦБ Узбекистана"
    override val converter = "Конвертер"
    override val amount = "Сумма"
    override val swap = "Поменять"
    override val officialRates = "Официальные курсы (сум за единицу)"
    override val increased = "Вырос"
    override val decreased = "Снизился"
    override val periodChange = "Изменение за период"
    override val historyInsufficient = "Пока недостаточно истории для графика. Курсы обновляются ежедневно, история будет накапливаться."
    override val historyUnavailable = "Не удалось загрузить историю. Проверьте интернет."
    override val ratesUnavailable = "Не удалось загрузить курсы"
    override val cbuSource = "Источник: Центральный банк Республики Узбекистан (cbu.uz). Курсы носят справочный характер."
    override val uzsName = "Узбекский сум"
    override fun cbuRateDate(date: String) = "Курс ЦБ: $date"
    override fun updatedAt(time: String) = "Обновлено: $time"
    override fun daysRange(days: Int) = "$days " + plural(days, "день", "дня", "дней")
    override fun pointsCount(n: Int) = "$n " + plural(n, "точка", "точки", "точек") + " данных"

    override val weather = "Погода"
    override val feelsLike = "Ощущается как"
    override val humidity = "Влажность"
    override val wind = "Ветер"
    override val pressure = "Давление"
    override val sunrise = "Восход"
    override val sunset = "Закат"
    override val precipitation = "Вероятность осадков"
    override val hourlyForecast = "Почасовой прогноз"
    override val fiveDayForecast = "Прогноз на 5 дней"
    override val changeCity = "Сменить город"
    override val cityName = "Название города"
    override val myLocation = "Моё местоположение"
    override val currentLocation = "Текущее местоположение"
    override val locationFailed = "Не удалось определить местоположение. Проверьте разрешение и настройки GPS/сети."
    override val weatherUnavailable = "Не удалось загрузить погоду"
    override fun weatherDesc(code: Int) = when (weatherKind(code)) {
        WeatherKind.CLEAR -> "Ясно"
        WeatherKind.MAINLY_CLEAR -> "Преимущественно ясно"
        WeatherKind.PARTLY_CLOUDY -> "Переменная облачность"
        WeatherKind.OVERCAST -> "Пасмурно"
        WeatherKind.FOG -> "Туман"
        WeatherKind.DRIZZLE -> "Морось"
        WeatherKind.FREEZING_DRIZZLE -> "Ледяная морось"
        WeatherKind.RAIN_LIGHT -> "Небольшой дождь"
        WeatherKind.RAIN -> "Дождь"
        WeatherKind.RAIN_HEAVY -> "Сильный дождь"
        WeatherKind.FREEZING_RAIN -> "Ледяной дождь"
        WeatherKind.SNOW_LIGHT -> "Небольшой снег"
        WeatherKind.SNOW -> "Снег"
        WeatherKind.SNOW_HEAVY -> "Сильный снег"
        WeatherKind.SNOW_GRAINS -> "Снежная крупа"
        WeatherKind.SHOWERS -> "Ливень"
        WeatherKind.SHOWERS_HEAVY -> "Сильный ливень"
        WeatherKind.SNOW_SHOWERS -> "Снегопад"
        WeatherKind.THUNDER -> "Гроза"
        WeatherKind.THUNDER_HAIL -> "Гроза с градом"
        WeatherKind.UNKNOWN -> "Неизвестно"
    }
    override fun windValue(ms: Double) = "%.1f м/с".format(Locale.US, ms)
    override fun pressureValue(hpa: Double) = "${Math.round(hpa * 0.750062)} мм"

    override val moreSubtitle = "Инструменты на каждый день"
    override val toolAlarm = "Будильник"
    override val toolAlarmDesc = "Утренние и повторяющиеся будильники"
    override val toolNotes = "Заметки"
    override val toolNotesDesc = "Сохраняйте идеи и информацию"
    override val toolGoals = "Цели на день"
    override val toolGoalsDesc = "Чего хотите достичь сегодня?"
    override val toolHabits = "Привычки"
    override val toolHabitsDesc = "Формируйте полезные привычки"
    override val toolWater = "Вода"
    override val toolWaterDesc = "Норма воды и напоминания"
    override val toolBirthdays = "Дни рождения"
    override val toolBirthdaysDesc = "Не забывайте близких"
    override val toolImportantDates = "Важные даты"
    override val toolImportantDatesDesc = "Юбилеи, платежи, события"
    override val toolPomodoro = "Помодоро"
    override val toolPomodoroDesc = "Таймер фокуса"
    override val toolShopping = "Список покупок"
    override val toolShoppingDesc = "Что купить"
    override val toolStats = "Статистика"
    override val toolStatsDesc = "Анализ продуктивности"
    override val settings = "Настройки"
    override val settingsDesc = "Язык, тема, уведомления"

    override val newNote = "Новая заметка"
    override val editNote = "Редактировать заметку"
    override val noteTitle = "Заголовок"
    override val noteContent = "Текст"
    override val untitled = "Без названия"
    override val pin = "Закрепить"
    override val pinned = "Закреплено"
    override val noNotes = "Заметок нет"
    override val noNotesHint = "Создайте первую заметку кнопкой +."
    override val deleteNoteTitle = "Удалить заметку"
    override val deleteNoteText = "Заметка будет удалена навсегда."
    override fun itemsCount(n: Int) = "$n " + plural(n, "запись", "записи", "записей")

    override val newGoalHint = "Новая цель…"
    override val noGoals = "Целей на этот день нет"
    override val noGoalsHint = "Поставьте 3 главные цели — так проще сосредоточиться."
    override fun goalsProgress(done: Int, total: Int) = "Выполнено $done из $total"

    override val newHabit = "Новая привычка"
    override val habitName = "Название привычки"
    override val noHabits = "Список привычек пуст"
    override val noHabitsHint = "Например: чтение, спорт, ранний подъём."
    override val deleteHabitTitle = "Удалить привычку"
    override fun deleteHabitText(name: String) = "«$name» и вся её история будут удалены."
    override fun habitsSubtitle(done: Int, total: Int) = "Сегодня: $done / $total"
    override fun streakDays(n: Int) = " $n " + plural(n, "день", "дня", "дней") + " подряд"

    override val productName = "Название товара"
    override val quantity = "Количество (необязательно)"
    override val clearChecked = "Удалить отмеченные"
    override val noShopping = "Список пуст"
    override val noShoppingHint = "Добавьте нужные товары."
    override fun shoppingProgress(checked: Int, total: Int) = "Куплено $checked из $total"

    override val waterGoalReached = "Дневная цель достигнута! 💧"
    override val last7Days = "Последние 7 дней"
    override val waterReminders = "Напоминания о воде"
    override val waterRemindersHint = "С 08:00 до 22:00, пока цель не достигнута"
    override val dailyGoal = "Дневная цель"
    override val todayLog = "Записи за сегодня"
    override val customAmount = "Другой объём"
    override val amountMl = "Объём (мл)"
    override val waterTitle = "Время выпить воды 💧"
    override fun ml(n: Int) = "${Fmt.int(n)} мл"
    override fun waterLeft(left: Int) = "До цели осталось ${ml(left)}"
    override fun everyMinutes(m: Int) = if (m % 60 == 0) "Каждые ${m / 60} ч" else "Каждые $m мин"
    override fun waterText(consumed: Int, goal: Int) = "Сегодня ${ml(consumed)} / ${ml(goal)}. Выпейте стакан воды!"

    override val start = "Старт"
    override val pause = "Пауза"
    override val resume = "Продолжить"
    override val reset = "Сброс"
    override val skip = "Пропустить"
    override val todayFocus = "Фокус сегодня"
    override val sessions = "сессий"
    override val focusTime = "время фокуса"
    override val durations = "Длительность"
    override val pomodoroHint = "Таймер работает даже при закрытом приложении — по окончании придёт уведомление. После 4 сессий — длинный перерыв."
    override fun phaseName(p: PomoPhase) = when (p) {
        PomoPhase.FOCUS -> "Фокус"
        PomoPhase.SHORT_BREAK -> "Короткий перерыв"
        PomoPhase.LONG_BREAK -> "Длинный перерыв"
    }
    override fun focusNotification(finished: PomoPhase) = when (finished) {
        PomoPhase.FOCUS -> "Сессия фокуса завершена 🎯" to "Отличная работа! Теперь немного отдохните."
        else -> "Перерыв окончен ⏰" to "Пора начать новую сессию фокуса."
    }

    override val alarmTitle = "Будильник"
    override val alarmDismiss = "Выключить"
    override val alarmSnooze = "Отложить на 5 минут"
    override val alarmLabel = "Название (необязательно)"
    override val newAlarm = "Новый будильник"
    override val editAlarm = "Изменить будильник"
    override val nextAlarm = "Следующий будильник"
    override val noAlarms = "Будильников нет"
    override val noAlarmsHint = "Добавьте будильник кнопкой +."
    override val deleteAlarmTitle = "Удалить будильник"
    override val deleteAlarmText = "Будильник будет удалён."
    override val once = "Однократно"
    override val weekdays = "По будням"
    override val everyDay = "Каждый день"
    override val vibration = "Вибрация"
    override val exactAlarmWarning = "Нет разрешения на точные напоминания — возможны задержки. Нажмите для настройки."
    override val fullScreenWarning = "Разрешите полноэкранный будильник (для показа на экране блокировки)."
    override fun alarmDays(mask: Int) = describeMask(mask, everyDay, weekdays, once) { weekdayShort(it) }

    override val birthday = "День рождения"
    override val importantDate = "Важная дата"
    override val addDate = "Добавить дату"
    override val editDate = "Изменить дату"
    override val personName = "Имя"
    override val eventName = "Название события"
    override val yearKnown = "Год известен"
    override val remindMe = "Напоминать"
    override val note = "Комментарий"
    override val noBirthdays = "Дни рождения не добавлены"
    override val noDates = "Важные даты не добавлены"
    override val datesHint = "DINOVA напомнит за день и утром в сам день."
    override val deleteDateTitle = "Удалить дату"
    override fun deleteDateText(title: String) = "«$title» будет удалено."
    override fun daysLeft(n: Long) = when (n) {
        0L -> "Сегодня! 🎉"
        1L -> "Завтра"
        else -> "Через $n " + plural(n, "день", "дня", "дней")
    }
    override fun turnsAge(n: Int) = "исполнится $n"
    override fun specialDateNotification(title: String, kind: DateKind, age: Int?, tomorrow: Boolean): Pair<String, String> {
        val agePart = if (kind == DateKind.BIRTHDAY && age != null && age > 0) " ($age)" else ""
        return when {
            kind == DateKind.BIRTHDAY && !tomorrow -> "🎂 Сегодня день рождения: $title$agePart" to "Не забудьте поздравить!"
            kind == DateKind.BIRTHDAY -> "🎁 Завтра день рождения: $title$agePart" to "Подготовьте подарок и поздравление заранее."
            !tomorrow -> "📌 Сегодня: $title" to "Важная дата — проверьте свои планы."
            else -> "📌 Завтра: $title" to "Приближается важная дата."
        }
    }

    override val statsSubtitle = "Анализ продуктивности"
    override val completionRate = "Уровень выполнения"
    override val completionRateHint = "Запланированные задачи за последние 30 дней"
    override val days30 = "30 дней"
    override val thisWeek = "Эта неделя"
    override val missed = "Пропущено"
    override val streak = "Дней подряд"
    override val totalCompleted = "Всего выполнено"
    override val focusWeek = "Фокус за неделю"
    override val dailyCompleted = "Выполнено по дням"
    override val weeklyProgress = "Прогресс по неделям (%)"
    override val monthlyProgress = "Выполнено по месяцам"
    override val activityHistory = "История активности"
    override val activityHistoryHint = "Последние 16 недель — каждая клетка один день"
    override val byPriority = "По приоритету (30 дней)"
    override fun todayOf(done: Int, total: Int) = "Сегодня: выполнено $done / $total"

    override val noNotifications = "Уведомлений нет"
    override val noNotificationsHint = "Здесь будут сохраняться напоминания."
    override val clearAll = "Очистить всё"
    override val clearNotificationsText = "История уведомлений будет удалена."
    override val notifDone = "✓ Готово"
    override val notifSnooze10 = "+10 мин"
    override val notifSnooze30 = "+30 мин"
    override val notifPickTime = "Другое время"
    override val channelTasks = "Напоминания о задачах"
    override val channelTasksDesc = "Когда наступает время задачи"
    override val channelAlarms = "Будильник"
    override val channelAlarmsDesc = "Сигналы будильника"
    override val channelWater = "Напоминания о воде"
    override val channelDates = "Дни рождения и даты"
    override val channelFocus = "Помодоро"
    override val channelGeneral = "Общие"
    override val testNotifTitle = "Тест DINOVA"
    override val testNotifText = "Уведомления работают правильно ✅"
    override fun reminderText(time: String?, description: String): String {
        val t = if (time != null) "⏰ $time" else "⏰ Напоминание"
        return if (description.isBlank()) t else "$t · $description"
    }
    override fun summaryTitle(name: String) = if (name.isBlank()) "Доброе утро! ☀️" else "Доброе утро, $name! ☀️"
    override fun summaryText(count: Int) = "Сегодня вас ждёт ${tasksCount(count)}."

    override val sectionGeneral = "Общие"
    override val sectionNotifications = "Уведомления"
    override val sectionSound = "Звук"
    override val sectionDateTime = "Дата и время"
    override val sectionLocation = "Местоположение"
    override val sectionData = "Данные"
    override val sectionAbout = "О приложении"
    override val yourName = "Ваше имя"
    override val language = "Язык"
    override val theme = "Тема"
    override val notificationsHint = "Напоминания о задачах, воде и датах"
    override val permissionNotifications = "Разрешение на уведомления"
    override val exactAlarms = "Точные напоминания"
    override val fullScreenAlarms = "Полноэкранный будильник"
    override val batteryOptimization = "Оптимизация батареи"
    override val batteryOptimizationHint = "Отключите ограничения для DINOVA, чтобы напоминания не задерживались"
    override val testNotification = "Тестовое уведомление"
    override val testNotificationHint = "Проверить звук и вид"
    override val notificationTone = "Звук напоминания"
    override val defaultTone = "По умолчанию"
    override val format24h = "24-часовой формат"
    override val timezone = "Часовой пояс"
    override val deviceZone = "устройство"
    override val weekStart = "Начало недели"
    override val monday = "Понедельник"
    override val sunday = "Воскресенье"
    override val useLocation = "Использовать местоположение"
    override val backup = "Создать резервную копию"
    override val backupHint = "Сохранить все данные в JSON-файл"
    override val backupFailed = "Не удалось создать резервную копию"
    override val restore = "Восстановить"
    override val restoreHint = "Вернуть данные из резервной копии"
    override val restoreConfirm = "Текущие данные будут заменены данными из файла. Продолжить?"
    override val restoreFailed = "Не удалось прочитать файл или это не резервная копия DINOVA"
    override val aboutDinova = "О DINOVA"
    override val privacyPolicy = "Политика конфиденциальности"
    override val privacyShort = "Ваши данные остаются на устройстве"
    override fun languageName(code: String) = when (code) {
        "ru" -> "Русский"
        "en" -> "English"
        else -> "Oʻzbekcha"
    }
    override fun themeName(m: ThemeMode) = when (m) {
        ThemeMode.DARK -> "Тёмная"
        ThemeMode.LIGHT -> "Светлая"
        ThemeMode.SYSTEM -> "Как в системе"
    }
    override fun soundModeName(m: SoundMode) = when (m) {
        SoundMode.SOUND -> "Звук"
        SoundMode.VIBRATE -> "Только вибрация"
        SoundMode.SILENT -> "Без звука"
    }
    override fun backupDone(n: Int) = "Копия сохранена: $n " + plural(n, "запись", "записи", "записей")
    override fun restoreDone(n: Int) = "Восстановлено: $n " + plural(n, "запись", "записи", "записей")

    override val aboutText = "DINOVA — личный помощник, объединяющий задачи, умные напоминания, календарь, курсы валют, погоду и инструменты продуктивности в одном премиальном приложении. Все личные данные хранятся только на вашем устройстве."
    override val features = "Возможности"
    override val featureList = listOf(
        "Задачи: приоритет, повтор, напоминание, перенос",
        "Точные уведомления с быстрыми кнопками",
        "Календарь на месяц и распорядок дня",
        "Официальные курсы ЦБ, конвертер, графики",
        "Погода: почасовой прогноз и на 5 дней",
        "Будильник, заметки, цели, привычки, вода, Помодоро",
        "Дни рождения, важные даты, список покупок",
        "Статистика продуктивности и карта активности",
        "Резервное копирование и восстановление",
    )
    override val dataSources = "Источники данных"
    override val dataSourcesText = "Курсы валют: Центральный банк Республики Узбекистан (cbu.uz).\nПогода и поиск городов: Open-Meteo (open-meteo.com).\nПриложение не показывает выдуманные или примерные финансовые данные."
    override val privacySections = listOf(
        "Какие данные хранятся" to "Задачи, заметки, цели, привычки, даты и настройки хранятся только во внутренней базе на вашем устройстве. DINOVA не требует аккаунта и не отправляет ваши данные на серверы.",
        "Сетевые запросы" to "Приложение обращается только к двум источникам: cbu.uz для курсов валют и open-meteo.com для погоды. В запросе погоды передаются только координаты города.",
        "Местоположение" to "Разрешение на местоположение необязательно и используется только для погоды. Координаты не сохраняются и не передаются третьим лицам (кроме запроса к Open-Meteo).",
        "Уведомления" to "Все напоминания планируются на самом устройстве (AlarmManager, WorkManager). Push-серверы не используются.",
        "Резервная копия" to "Файл копии сохраняется в выбранное вами место и находится только под вашим контролем.",
        "Реклама и отслеживание" to "DINOVA не использует рекламу, аналитику и трекеры.",
    )
    override val onboardingTitle = "Добро пожаловать!"
    override val onboardingText = "Выберите язык и напишите, как к вам обращаться."
    override val allowNotifications = "Разрешите уведомления"
    override val allowNotificationsHint = "Чтобы напоминания и будильник приходили вовремя"
    override val getStarted = "Начать"
}
