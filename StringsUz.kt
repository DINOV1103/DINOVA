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

/** Oʻzbek tili (lotin) — standart. */
object UzStrings : Strings {
    private val months = listOf("yanvar", "fevral", "mart", "aprel", "may", "iyun", "iyul", "avgust", "sentabr", "oktabr", "noyabr", "dekabr")
    private val monthsShortList = listOf("Yan", "Fev", "Mar", "Apr", "May", "Iyn", "Iyl", "Avg", "Sen", "Okt", "Noy", "Dek")
    private val weekdaysFull = listOf("Dushanba", "Seshanba", "Chorshanba", "Payshanba", "Juma", "Shanba", "Yakshanba")
    private val weekdaysShort = listOf("Du", "Se", "Cho", "Pa", "Ju", "Sha", "Ya")

    private fun cap(s: String) = s.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }

    // ---- Umumiy ----
    override val slogan = "Bitta ilova. Hammasi nazoratda."
    override val back = "Orqaga"
    override val ok = "OK"
    override val cancel = "Bekor qilish"
    override val save = "Saqlash"
    override val delete = "Oʻchirish"
    override val edit = "Tahrirlash"
    override val add = "Qoʻshish"
    override val close = "Yopish"
    override val search = "Qidirish"
    override val refresh = "Yangilash"
    override val retry = "Qayta urinish"
    override val loading = "Yuklanmoqda…"
    override val more = "Yana"
    override val today = "Bugun"
    override val tomorrow = "Ertaga"
    override val now = "Hozir"
    override val notSet = "Kiritilmagan"
    override val granted = "Ruxsat berilgan"
    override val tapToGrant = "Ruxsat berish uchun bosing"
    override val checkInternet = "Internet aloqasini tekshirib, qayta urinib koʻring."
    override val offlineShowingCached = "Tarmoq mavjud emas — oxirgi saqlangan maʼlumotlar koʻrsatilmoqda."
    override val min = "Min"
    override val max = "Maks"
    override val history = "Tarix"

    // ---- Navigatsiya ----
    override val navHome = "Bosh sahifa"
    override val navCalendar = "Kalendar"
    override val navCurrency = "Valyuta"
    override val navWeather = "Ob-havo"
    override val navMore = "Boshqalar"

    // ---- Bosh sahifa ----
    override fun greeting(hour: Int, name: String): String {
        val g = when (hour) {
            in 5..11 -> "Xayrli tong"
            in 12..17 -> "Xayrli kun"
            in 18..22 -> "Xayrli kech"
            else -> "Xayrli tun"
        }
        return if (name.isBlank()) "$g 👋" else "$g, $name 👋"
    }

    override fun assistantSummary(total: Int, done: Int, nextTitle: String?, nextTime: String?, overdue: Int): String {
        val base = when {
            total == 0 -> "Bugunga reja yoʻq. Yangi vazifa qoʻshib, kunni samarali boshlang."
            done == total -> "Ajoyib! Bugungi barcha $total ta vazifa bajarildi 🎉"
            nextTitle != null && nextTime != null -> "Bugun ${total - done} ta vazifa qoldi. Keyingisi: «$nextTitle» — $nextTime."
            else -> "Bugun ${total - done} ta vazifa qoldi. Siz uddalaysiz!"
        }
        return if (overdue > 0) "$base Muddati oʻtgan: $overdue ta." else base
    }

    override val productivity = "unumdorlik"
    override val todayProgress = "Kunlik progress"
    override val total = "Jami"
    override val completed = "Bajarildi"
    override val remaining = "Qoldi"
    override val quickTaskHint = "Tezkor vazifa qoʻshish…"
    override val todayTasks = "Bugungi vazifalar"
    override val seeAll = "Barchasi"
    override val noTasksToday = "Bugun vazifa yoʻq"
    override val noTasksTodayHint = "Yuqoridagi maydonga yozing yoki + tugmasini bosing."
    override val upcomingReminders = "Yaqin eslatmalar"
    override val noUpcoming = "Rejalashtirilgan eslatmalar yoʻq."
    override val notifications = "Bildirishnomalar"
    override val sum = "soʻm"
    override val nextTask = "Keyingi vazifa"
    override val noNextTask = "Rejada vaqtli vazifa yoʻq"
    override val noNextTaskHint = "Vaqt belgilab vazifa qoʻshing — DINOVA ortga sanaydi."
    override val startsIn = "Boshlanishiga"
    override val todayTimeline = "Bugungi reja"
    override val currentTime = "Joriy vaqt"
    override val profile = "Profil"
    override val profileSubtitle = "Ism, natijalar va havolalar"
    override val profileResults = "Natijalar"
    override val focusTotal = "Jami fokus"
    override val saved = "Saqlandi"
    override val postpone = "Kechiktirish"
    override val cached = "Kesh"
    override fun cachedAt(time: String) = "Kesh · $time"
    override val missedReminder = "Oʻtkazib yuborilgan eslatma"

    // ---- Vazifalar ----
    override val newTask = "Yangi vazifa"
    override val editTask = "Vazifani tahrirlash"
    override val taskTitle = "Vazifa nomi"
    override val titleRequired = "Vazifa nomini kiriting"
    override val description = "Tavsif (ixtiyoriy)"
    override val date = "Sana"
    override val time = "Vaqt"
    override val chooseDate = "Sana tanlash"
    override val chooseTime = "Vaqt tanlash"
    override val noTime = "Vaqtsiz"
    override val priority = "Muhimlik"
    override val reminder = "Eslatma"
    override val reminderHint = "Belgilangan vaqtda bildirishnoma"
    override val repeat = "Takrorlash"
    override val markDone = "Bajarildi deb belgilash"
    override val overdue = "Muddati oʻtgan"
    override val postponeHour = "1 soatga kechiktirish"
    override val moveTomorrow = "Ertaga koʻchirish"
    override val moveToDate = "Boshqa sanaga koʻchirish"
    override val chooseAnotherTime = "Boshqa vaqt tanlash"
    override val inOneHour = "1 soatdan keyin"
    override val thisEvening = "Bugun kechqurun"
    override val tomorrowMorning = "Ertaga ertalab"
    override val deleteTaskTitle = "Vazifani oʻchirish"
    override val deleteTaskText = "Bu vazifa butunlay oʻchiriladi. Davom etasizmi?"
    override val allTasks = "Barcha vazifalar"
    override val allTasksDesc = "Qidirish va filtrlash"
    override val nothingHere = "Bu yerda hozircha hech narsa yoʻq"
    override val nothingHereHint = "Boshqa filtrni tanlang yoki yangi vazifa qoʻshing."

    override fun priorityName(p: Priority) = when (p) {
        Priority.LOW -> "Past"
        Priority.MEDIUM -> "Oʻrta"
        Priority.HIGH -> "Yuqori"
    }

    override fun recurrenceName(r: Recurrence) = when (r) {
        Recurrence.NONE -> "Yoʻq"
        Recurrence.DAILY -> "Har kuni"
        Recurrence.WEEKLY -> "Har hafta"
        Recurrence.MONTHLY -> "Har oy"
        Recurrence.CUSTOM -> "Maxsus"
    }

    override fun reminderOffset(minutes: Int) = if (minutes == 0) "Vaqtida" else
        if (minutes >= 60) "${minutes / 60} soat oldin" else "$minutes daq oldin"

    override fun tasksCount(n: Int) = "$n ta vazifa"
    override fun quickTaskFor(date: String) = "Vazifa qoʻshish · $date"
    override fun taskFilterName(name: String) = when (name) {
        "TODAY" -> "Bugun"
        "UPCOMING" -> "Kelgusi"
        "OVERDUE" -> "Muddati oʻtgan"
        "COMPLETED" -> "Bajarilgan"
        else -> "Hammasi"
    }

    // ---- Sana/vaqt ----
    override fun weekdayShort(d: DayOfWeek) = weekdaysShort[d.value - 1]
    override fun weekdayDate(d: LocalDate) = "${weekdaysFull[d.dayOfWeek.value - 1]}, ${d.dayOfMonth}-${months[d.monthValue - 1]}"
    override fun shortDate(d: LocalDate): String {
        val base = "${d.dayOfMonth}-${months[d.monthValue - 1]}"
        return if (d.year == LocalDate.now().year) base else "$base ${d.year}"
    }
    override fun longDate(d: LocalDate) = "${d.dayOfMonth}-${months[d.monthValue - 1]}, ${d.year}"
    override fun dayMonth(day: Int, month: Int) = "$day-${months[(month - 1).coerceIn(0, 11)]}"
    override fun monthYear(month: Int, year: Int) = "${cap(months[month - 1])} $year"
    override fun monthShort(month: Int) = monthsShortList[month - 1]
    override fun relativeDay(d: LocalDate, today: LocalDate): String {
        val diff = ChronoUnit.DAYS.between(today, d)
        return when (diff) {
            0L -> "Bugun"
            1L -> "Ertaga"
            -1L -> "Kecha"
            in 2L..6L -> weekdaysFull[d.dayOfWeek.value - 1]
            else -> shortDate(d)
        }
    }
    override fun minutesShort(n: Int) = "$n daq"
    override fun inDuration(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            minutes < 1 -> "1 daqiqadan kam vaqt qoldi"
            h == 0L -> "$m daqiqadan keyin"
            m == 0L -> "$h soatdan keyin"
            else -> "$h soat $m daqiqadan keyin"
        }
    }

    // ---- Kalendar ----
    override val calendar = "Kalendar"
    override val calendarSubtitle = "Oylik reja va kunlik kun tartibi"
    override val previousMonth = "Oldingi oy"
    override val nextMonth = "Keyingi oy"
    override val previousDay = "Oldingi kun"
    override val nextDay = "Keyingi kun"
    override val dayIsFree = "Bu kun boʻsh"
    override val dayIsFreeHint = "Ushbu sanaga vazifa qoʻshing."

    // ---- Valyuta ----
    override val currency = "Valyuta kurslari"
    override val currencySubtitle = "Oʻzbekiston Markaziy banki rasmiy kursi"
    override val converter = "Konverter"
    override val amount = "Miqdor"
    override val swap = "Almashtirish"
    override val officialRates = "Rasmiy kurslar (1 birlik uchun soʻm)"
    override val increased = "Oshdi"
    override val decreased = "Tushdi"
    override val periodChange = "Davr davomida oʻzgarish"
    override val historyInsufficient = "Grafik uchun tarixiy maʼlumot hali yetarli emas. Kurslar har kuni yangilanib, tarix toʻplanib boradi."
    override val historyUnavailable = "Tarixiy maʼlumotni yuklab boʻlmadi. Internetni tekshiring."
    override val ratesUnavailable = "Kurslarni yuklab boʻlmadi"
    override val cbuSource = "Manba: Oʻzbekiston Respublikasi Markaziy banki (cbu.uz). Kurslar maʼlumot uchun."
    override val uzsName = "Oʻzbek soʻmi"
    override fun cbuRateDate(date: String) = "MB kursi: $date"
    override fun updatedAt(time: String) = "Yangilandi: $time"
    override fun daysRange(days: Int) = "$days kun"
    override fun pointsCount(n: Int) = "$n ta maʼlumot nuqtasi"

    // ---- Ob-havo ----
    override val weather = "Ob-havo"
    override val feelsLike = "Sezilishi"
    override val humidity = "Namlik"
    override val wind = "Shamol"
    override val pressure = "Bosim"
    override val sunrise = "Quyosh chiqishi"
    override val sunset = "Quyosh botishi"
    override val precipitation = "Yogʻin ehtimoli"
    override val hourlyForecast = "Soatlik prognoz"
    override val fiveDayForecast = "5 kunlik prognoz"
    override val changeCity = "Shaharni oʻzgartirish"
    override val cityName = "Shahar nomi"
    override val myLocation = "Mening joylashuvim"
    override val currentLocation = "Joriy joylashuv"
    override val locationFailed = "Joylashuvni aniqlab boʻlmadi. Ruxsat va GPS/tarmoq sozlamalarini tekshiring."
    override val weatherUnavailable = "Ob-havo maʼlumotini yuklab boʻlmadi"
    override fun weatherDesc(code: Int) = when (weatherKind(code)) {
        WeatherKind.CLEAR -> "Ochiq osmon"
        WeatherKind.MAINLY_CLEAR -> "Asosan ochiq"
        WeatherKind.PARTLY_CLOUDY -> "Qisman bulutli"
        WeatherKind.OVERCAST -> "Bulutli"
        WeatherKind.FOG -> "Tuman"
        WeatherKind.DRIZZLE -> "Mayda yomgʻir"
        WeatherKind.FREEZING_DRIZZLE -> "Muzlovchi mayda yomgʻir"
        WeatherKind.RAIN_LIGHT -> "Yengil yomgʻir"
        WeatherKind.RAIN -> "Yomgʻir"
        WeatherKind.RAIN_HEAVY -> "Kuchli yomgʻir"
        WeatherKind.FREEZING_RAIN -> "Muzlovchi yomgʻir"
        WeatherKind.SNOW_LIGHT -> "Yengil qor"
        WeatherKind.SNOW -> "Qor"
        WeatherKind.SNOW_HEAVY -> "Kuchli qor"
        WeatherKind.SNOW_GRAINS -> "Qor donalari"
        WeatherKind.SHOWERS -> "Jala"
        WeatherKind.SHOWERS_HEAVY -> "Kuchli jala"
        WeatherKind.SNOW_SHOWERS -> "Qor yogʻishi"
        WeatherKind.THUNDER -> "Momaqaldiroq"
        WeatherKind.THUNDER_HAIL -> "Doʻlli momaqaldiroq"
        WeatherKind.UNKNOWN -> "Nomaʼlum"
    }
    override fun windValue(ms: Double) = "%.1f m/s".format(Locale.US, ms)
    override fun pressureValue(hpa: Double) = "${Math.round(hpa * 0.750062)} mm"

    // ---- Boshqalar ----
    override val moreSubtitle = "Kundalik hayot uchun vositalar"
    override val toolAlarm = "Budilnik"
    override val toolAlarmDesc = "Ertalabki va takroriy budilniklar"
    override val toolNotes = "Qaydlar"
    override val toolNotesDesc = "Fikr va maʼlumotlarni saqlang"
    override val toolGoals = "Kunlik maqsadlar"
    override val toolGoalsDesc = "Bugun nimaga erishmoqchisiz?"
    override val toolHabits = "Odatlar"
    override val toolHabitsDesc = "Foydali odatlarni shakllantiring"
    override val toolWater = "Suv ichish"
    override val toolWaterDesc = "Kunlik suv meʼyori va eslatmalar"
    override val toolBirthdays = "Tugʻilgan kunlar"
    override val toolBirthdaysDesc = "Yaqinlaringizni unutmang"
    override val toolImportantDates = "Muhim sanalar"
    override val toolImportantDatesDesc = "Yubiley, toʻlov, voqealar"
    override val toolPomodoro = "Pomodoro"
    override val toolPomodoroDesc = "Fokus taymeri"
    override val toolShopping = "Xaridlar roʻyxati"
    override val toolShoppingDesc = "Bozorlik uchun roʻyxat"
    override val toolStats = "Statistika"
    override val toolStatsDesc = "Unumdorlik tahlili"
    override val settings = "Sozlamalar"
    override val settingsDesc = "Til, mavzu, bildirishnomalar"

    // ---- Qaydlar ----
    override val newNote = "Yangi qayd"
    override val editNote = "Qaydni tahrirlash"
    override val noteTitle = "Sarlavha"
    override val noteContent = "Matn"
    override val untitled = "Nomsiz"
    override val pin = "Qadash"
    override val pinned = "Qadalgan"
    override val noNotes = "Qaydlar yoʻq"
    override val noNotesHint = "Birinchi qaydingizni + tugmasi orqali yarating."
    override val deleteNoteTitle = "Qaydni oʻchirish"
    override val deleteNoteText = "Bu qayd butunlay oʻchiriladi."
    override fun itemsCount(n: Int) = "$n ta"

    // ---- Maqsadlar ----
    override val newGoalHint = "Yangi maqsad…"
    override val noGoals = "Bu kun uchun maqsad yoʻq"
    override val noGoalsHint = "3 ta asosiy maqsad belgilang — diqqat jamlanadi."
    override fun goalsProgress(done: Int, total: Int) = "$total tadan $done tasi bajarildi"

    // ---- Odatlar ----
    override val newHabit = "Yangi odat"
    override val habitName = "Odat nomi"
    override val noHabits = "Odatlar roʻyxati boʻsh"
    override val noHabitsHint = "Masalan: kitob oʻqish, sport, erta turish."
    override val deleteHabitTitle = "Odatni oʻchirish"
    override fun deleteHabitText(name: String) = "«$name» va uning butun tarixi oʻchiriladi."
    override fun habitsSubtitle(done: Int, total: Int) = "Bugun: $done / $total"
    override fun streakDays(n: Int) = " $n kun ketma-ket"

    // ---- Xaridlar ----
    override val productName = "Mahsulot nomi"
    override val quantity = "Miqdori (ixtiyoriy)"
    override val clearChecked = "Belgilanganlarni tozalash"
    override val noShopping = "Roʻyxat boʻsh"
    override val noShoppingHint = "Kerakli mahsulotlarni qoʻshing."
    override fun shoppingProgress(checked: Int, total: Int) = "$total tadan $checked tasi olindi"

    // ---- Suv ----
    override val waterGoalReached = "Kunlik maqsadga erishildi! 💧"
    override val last7Days = "Oxirgi 7 kun"
    override val waterReminders = "Suv eslatmalari"
    override val waterRemindersHint = "08:00–22:00 oraligʻida, maqsadga yetguncha"
    override val dailyGoal = "Kunlik maqsad"
    override val todayLog = "Bugungi qaydlar"
    override val customAmount = "Boshqa miqdor"
    override val amountMl = "Miqdor (ml)"
    override val waterTitle = "Suv ichish vaqti 💧"
    override fun ml(n: Int) = "${Fmt.int(n)} ml"
    override fun waterLeft(left: Int) = "Maqsadgacha ${ml(left)} qoldi"
    override fun everyMinutes(m: Int) = if (m % 60 == 0) "Har ${m / 60} soatda" else "Har $m daqiqada"
    override fun waterText(consumed: Int, goal: Int) = "Bugun ${ml(consumed)} / ${ml(goal)}. Bir stakan suv iching!"

    // ---- Pomodoro ----
    override val start = "Boshlash"
    override val pause = "Pauza"
    override val resume = "Davom etish"
    override val reset = "Qayta"
    override val skip = "Oʻtkazish"
    override val todayFocus = "Bugungi fokus"
    override val sessions = "seans"
    override val focusTime = "fokus vaqti"
    override val durations = "Davomiylik"
    override val pomodoroHint = "Taymer ilova yopilganda ham ishlaydi — tugaganda bildirishnoma keladi. Har 4 fokusdan keyin uzoq tanaffus."
    override fun phaseName(p: PomoPhase) = when (p) {
        PomoPhase.FOCUS -> "Fokus"
        PomoPhase.SHORT_BREAK -> "Qisqa tanaffus"
        PomoPhase.LONG_BREAK -> "Uzoq tanaffus"
    }
    override fun focusNotification(finished: PomoPhase) = when (finished) {
        PomoPhase.FOCUS -> "Fokus seansi tugadi 🎯" to "Ajoyib ish! Endi biroz dam oling."
        else -> "Tanaffus tugadi ⏰" to "Yangi fokus seansini boshlash vaqti."
    }

    // ---- Budilnik ----
    override val alarmTitle = "Budilnik"
    override val alarmDismiss = "Oʻchirish"
    override val alarmSnooze = "5 daqiqa kechiktirish"
    override val alarmLabel = "Nom (ixtiyoriy)"
    override val newAlarm = "Yangi budilnik"
    override val editAlarm = "Budilnikni tahrirlash"
    override val nextAlarm = "Keyingi budilnik"
    override val noAlarms = "Budilniklar yoʻq"
    override val noAlarmsHint = "+ tugmasi orqali budilnik qoʻshing."
    override val deleteAlarmTitle = "Budilnikni oʻchirish"
    override val deleteAlarmText = "Bu budilnik oʻchiriladi."
    override val once = "Bir martalik"
    override val weekdays = "Ish kunlari"
    override val everyDay = "Har kuni"
    override val vibration = "Tebranish"
    override val exactAlarmWarning = "Aniq vaqtli eslatmalarga ruxsat yoʻq — eslatmalar kechikishi mumkin. Sozlash uchun bosing."
    override val fullScreenWarning = "Toʻliq ekranli budilnikka ruxsat bering (qulflangan ekranda koʻrinishi uchun)."
    override fun alarmDays(mask: Int) = describeMask(mask, everyDay, weekdays, once) { weekdayShort(it) }

    // ---- Sanalar ----
    override val birthday = "Tugʻilgan kun"
    override val importantDate = "Muhim sana"
    override val addDate = "Sana qoʻshish"
    override val editDate = "Sanani tahrirlash"
    override val personName = "Ism"
    override val eventName = "Voqea nomi"
    override val yearKnown = "Yili maʼlum"
    override val remindMe = "Eslatib turish"
    override val note = "Izoh"
    override val noBirthdays = "Tugʻilgan kunlar qoʻshilmagan"
    override val noDates = "Muhim sanalar qoʻshilmagan"
    override val datesHint = "DINOVA bir kun oldin va oʻsha kuni ertalab eslatadi."
    override val deleteDateTitle = "Sanani oʻchirish"
    override fun deleteDateText(title: String) = "«$title» oʻchiriladi."
    override fun daysLeft(n: Long) = when (n) {
        0L -> "Bugun! 🎉"
        1L -> "Ertaga"
        else -> "$n kun qoldi"
    }
    override fun turnsAge(n: Int) = "$n yoshga toʻladi"
    override fun specialDateNotification(title: String, kind: DateKind, age: Int?, tomorrow: Boolean): Pair<String, String> {
        val agePart = if (kind == DateKind.BIRTHDAY && age != null && age > 0) " ($age yosh)" else ""
        return when {
            kind == DateKind.BIRTHDAY && !tomorrow -> "🎂 Bugun $title tugʻilgan kuni$agePart" to "Tabriklashni unutmang!"
            kind == DateKind.BIRTHDAY -> "🎁 Ertaga $title tugʻilgan kuni$agePart" to "Sovgʻa va tabrikni oldindan tayyorlang."
            !tomorrow -> "📌 Bugun: $title" to "Muhim sana — rejalaringizni tekshiring."
            else -> "📌 Ertaga: $title" to "Muhim sana yaqinlashmoqda."
        }
    }

    // ---- Statistika ----
    override val statsSubtitle = "Unumdorlik tahlili"
    override val completionRate = "Bajarish darajasi"
    override val completionRateHint = "Oxirgi 30 kundagi rejalashtirilgan vazifalar"
    override val days30 = "30 kun"
    override val thisWeek = "Shu hafta"
    override val missed = "Oʻtkazib yuborilgan"
    override val streak = "Ketma-ket kunlar"
    override val totalCompleted = "Jami bajarilgan"
    override val focusWeek = "Haftalik fokus"
    override val dailyCompleted = "Kunlik bajarilgan vazifalar"
    override val weeklyProgress = "Haftalik progress (%)"
    override val monthlyProgress = "Oylik bajarilgan vazifalar"
    override val activityHistory = "Faollik tarixi"
    override val activityHistoryHint = "Oxirgi 16 hafta — har bir katak bitta kun"
    override val byPriority = "Muhimlik boʻyicha (30 kun)"
    override fun todayOf(done: Int, total: Int) = "Bugun: $done / $total bajarildi"

    // ---- Bildirishnomalar ----
    override val noNotifications = "Bildirishnomalar yoʻq"
    override val noNotificationsHint = "Eslatmalar shu yerda saqlanadi."
    override val clearAll = "Hammasini tozalash"
    override val clearNotificationsText = "Bildirishnomalar tarixi oʻchiriladi."
    override val notifDone = "✓ Bajarildi"
    override val notifSnooze10 = "+10 daq"
    override val notifSnooze30 = "+30 daq"
    override val notifPickTime = "Boshqa vaqt"
    override val channelTasks = "Vazifa eslatmalari"
    override val channelTasksDesc = "Vazifalar vaqti kelganda"
    override val channelAlarms = "Budilnik"
    override val channelAlarmsDesc = "Budilnik signallari"
    override val channelWater = "Suv eslatmalari"
    override val channelDates = "Tugʻilgan kunlar va sanalar"
    override val channelFocus = "Pomodoro"
    override val channelGeneral = "Umumiy"
    override val testNotifTitle = "DINOVA sinov xabari"
    override val testNotifText = "Bildirishnomalar toʻgʻri ishlayapti ✅"
    override fun reminderText(time: String?, description: String): String {
        val t = if (time != null) "⏰ $time" else "⏰ Eslatma"
        return if (description.isBlank()) t else "$t · $description"
    }
    override fun summaryTitle(name: String) = if (name.isBlank()) "Xayrli tong! ☀️" else "Xayrli tong, $name! ☀️"
    override fun summaryText(count: Int) = "Bugun sizni $count ta vazifa kutmoqda."

    // ---- Sozlamalar ----
    override val sectionGeneral = "Umumiy"
    override val sectionNotifications = "Bildirishnomalar"
    override val sectionSound = "Ovoz"
    override val sectionDateTime = "Sana va vaqt"
    override val sectionLocation = "Joylashuv"
    override val sectionData = "Maʼlumotlar"
    override val sectionAbout = "Ilova haqida"
    override val yourName = "Ismingiz"
    override val language = "Til"
    override val theme = "Mavzu"
    override val notificationsHint = "Vazifa, suv va sana eslatmalari"
    override val permissionNotifications = "Bildirishnoma ruxsati"
    override val exactAlarms = "Aniq vaqtli eslatmalar"
    override val fullScreenAlarms = "Toʻliq ekranli budilnik"
    override val batteryOptimization = "Batareya optimallashtirish"
    override val batteryOptimizationHint = "Eslatmalar kechikmasligi uchun DINOVA uchun cheklovni oʻchiring"
    override val testNotification = "Sinov bildirishnomasi"
    override val testNotificationHint = "Ovoz va koʻrinishni tekshirish"
    override val notificationTone = "Eslatma ovozi"
    override val defaultTone = "Standart"
    override val format24h = "24 soatlik format"
    override val timezone = "Vaqt zonasi"
    override val deviceZone = "qurilma"
    override val weekStart = "Hafta boshlanishi"
    override val monday = "Dushanba"
    override val sunday = "Yakshanba"
    override val useLocation = "Joylashuvdan foydalanish"
    override val backup = "Zaxira nusxa yaratish"
    override val backupHint = "Barcha maʼlumotlarni JSON faylga saqlash"
    override val backupFailed = "Zaxira nusxa yaratib boʻlmadi"
    override val restore = "Tiklash"
    override val restoreHint = "Zaxira fayldan maʼlumotlarni qaytarish"
    override val restoreConfirm = "Joriy maʼlumotlar zaxira fayldagilar bilan almashtiriladi. Davom etasizmi?"
    override val restoreFailed = "Faylni oʻqib boʻlmadi yoki u DINOVA zaxirasi emas"
    override val aboutDinova = "DINOVA haqida"
    override val privacyPolicy = "Maxfiylik siyosati"
    override val privacyShort = "Maʼlumotlaringiz qurilmangizda qoladi"
    override fun languageName(code: String) = when (code) {
        "ru" -> "Русский"
        "en" -> "English"
        else -> "Oʻzbekcha"
    }
    override fun themeName(m: ThemeMode) = when (m) {
        ThemeMode.DARK -> "Tungi"
        ThemeMode.LIGHT -> "Kunduzgi"
        ThemeMode.SYSTEM -> "Tizim boʻyicha"
    }
    override fun soundModeName(m: SoundMode) = when (m) {
        SoundMode.SOUND -> "Ovoz"
        SoundMode.VIBRATE -> "Faqat tebranish"
        SoundMode.SILENT -> "Ovozsiz"
    }
    override fun backupDone(n: Int) = "Zaxira saqlandi: $n ta yozuv"
    override fun restoreDone(n: Int) = "Tiklandi: $n ta yozuv"

    // ---- Ilova haqida / onboarding ----
    override val aboutText = "DINOVA — vazifalar, aqlli eslatmalar, kalendar, valyuta kurslari, ob-havo va unumdorlik vositalarini bitta premium ilovada birlashtiruvchi shaxsiy yordamchi. Barcha shaxsiy maʼlumotlar faqat qurilmangizda saqlanadi."
    override val features = "Imkoniyatlar"
    override val featureList = listOf(
        "Vazifalar: muhimlik, takrorlash, eslatma, kechiktirish",
        "Aniq vaqtli bildirishnomalar va tezkor tugmalar",
        "Oylik kalendar va kunlik kun tartibi",
        "Markaziy bankning rasmiy kurslari, konverter, grafik",
        "Ob-havo: soatlik va 5 kunlik prognoz",
        "Budilnik, qaydlar, maqsadlar, odatlar, suv, Pomodoro",
        "Tugʻilgan kunlar, muhim sanalar, xaridlar roʻyxati",
        "Unumdorlik statistikasi va faollik xaritasi",
        "Zaxira nusxa va tiklash",
    )
    override val dataSources = "Maʼlumot manbalari"
    override val dataSourcesText = "Valyuta kurslari: Oʻzbekiston Respublikasi Markaziy banki (cbu.uz).\nOb-havo va shahar qidiruvi: Open-Meteo (open-meteo.com).\nIlova soxta yoki taxminiy moliyaviy maʼlumot koʻrsatmaydi."
    override val privacySections = listOf(
        "Qanday maʼlumot saqlanadi" to "Vazifalar, qaydlar, maqsadlar, odatlar, sanalar va sozlamalar faqat qurilmangizdagi ichki bazada saqlanadi. DINOVA hisob yaratishni talab qilmaydi va maʼlumotlaringizni serverga yubormaydi.",
        "Tarmoq soʻrovlari" to "Ilova faqat ikki manbaga murojaat qiladi: valyuta kurslari uchun cbu.uz va ob-havo uchun open-meteo.com. Ob-havo soʻrovida faqat shahar koordinatalari yuboriladi.",
        "Joylashuv" to "Joylashuv ruxsati ixtiyoriy va faqat ob-havo uchun ishlatiladi. Koordinatalar saqlanmaydi va uchinchi tomonlarga berilmaydi (Open-Meteo soʻrovidan tashqari).",
        "Bildirishnomalar" to "Barcha eslatmalar qurilmaning oʻzida rejalashtiriladi (AlarmManager, WorkManager). Push-serverlar ishlatilmaydi.",
        "Zaxira nusxa" to "Zaxira fayli siz tanlagan joyga saqlanadi va faqat sizning nazoratingizda boʻladi.",
        "Reklama va kuzatuv" to "DINOVA reklama, analitika yoki kuzatuv kutubxonalaridan foydalanmaydi.",
    )
    override val onboardingTitle = "Xush kelibsiz!"
    override val onboardingText = "Tilni tanlang va sizga qanday murojaat qilishimizni yozing."
    override val allowNotifications = "Bildirishnomalarga ruxsat bering"
    override val allowNotificationsHint = "Vazifa va budilnik eslatmalari oʻz vaqtida kelishi uchun"
    override val getStarted = "Boshlash"
}
