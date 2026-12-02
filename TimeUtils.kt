package uz.dinova.app.core

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import uz.dinova.app.data.Recurrence
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs

/** Hafta kunlari maskasi: Dushanba = bit 0 ... Yakshanba = bit 6 */
object Days {
    fun bit(dow: DayOfWeek): Int = 1 shl (dow.value - 1)
    fun has(mask: Int, dow: DayOfWeek): Boolean = mask and bit(dow) != 0
    fun toggle(mask: Int, dow: DayOfWeek): Int = mask xor bit(dow)
    const val WEEKDAYS = 0b0011111
    const val ALL = 0b1111111

    fun ordered(mondayFirst: Boolean): List<DayOfWeek> =
        if (mondayFirst) DayOfWeek.values().toList()
        else listOf(DayOfWeek.SUNDAY) + DayOfWeek.values().filter { it != DayOfWeek.SUNDAY }
}

object RecurrenceCalc {
    fun next(from: LocalDate, rec: Recurrence, mask: Int): LocalDate = when (rec) {
        Recurrence.NONE -> from
        Recurrence.DAILY -> from.plusDays(1)
        Recurrence.WEEKLY -> from.plusWeeks(1)
        Recurrence.MONTHLY -> from.plusMonths(1)
        Recurrence.CUSTOM -> {
            if (mask == 0) from.plusDays(1) else {
                var d = from.plusDays(1)
                var guard = 0
                while (!Days.has(mask, d.dayOfWeek) && guard++ < 8) d = d.plusDays(1)
                d
            }
        }
    }
}

/** Har yili takrorlanadigan sananing navbatdagi kuni (29-fevral kabisa bo'lmagan yilda 28-fevral). */
fun nextOccurrence(month: Int, day: Int, from: LocalDate): LocalDate {
    fun inYear(y: Int): LocalDate {
        val ym = YearMonth.of(y, month.coerceIn(1, 12))
        return ym.atDay(day.coerceIn(1, ym.lengthOfMonth()))
    }
    val thisYear = inYear(from.year)
    return if (thisYear.isBefore(from)) inYear(from.year + 1) else thisYear
}

fun LocalDate.atMinutes(minutes: Int, zone: ZoneId): Long =
    atTime(minutes / 60, minutes % 60).atZone(zone).toInstant().toEpochMilli()

fun Long.toLocalDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

fun Long.toLocalTime(zone: ZoneId): LocalTime = Instant.ofEpochMilli(this).atZone(zone).toLocalTime()

object Fmt {
    private val moneySymbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }

    fun time(minutes: Int, is24: Boolean): String = time(LocalTime.of(minutes / 60 % 24, minutes % 60), is24)

    fun time(t: LocalTime, is24: Boolean, seconds: Boolean = false): String {
        return if (is24) {
            if (seconds) "%02d:%02d:%02d".format(t.hour, t.minute, t.second)
            else "%02d:%02d".format(t.hour, t.minute)
        } else {
            val h = if (t.hour % 12 == 0) 12 else t.hour % 12
            val ap = if (t.hour < 12) "AM" else "PM"
            if (seconds) "%d:%02d:%02d %s".format(h, t.minute, t.second, ap)
            else "%d:%02d %s".format(h, t.minute, ap)
        }
    }

    fun money(value: Double, decimals: Int = 2): String {
        val pattern = if (decimals == 0) "#,##0" else "#,##0." + "0".repeat(decimals)
        return DecimalFormat(pattern, moneySymbols).format(value)
    }

    /** Konverter natijasi: kichik qiymatlarda ko'proq kasr */
    fun smart(value: Double): String = when {
        abs(value) >= 1000 -> money(value, 2)
        abs(value) >= 1 -> money(value, 2)
        value == 0.0 -> "0"
        else -> money(value, 4)
    }

    fun signed(value: Double, decimals: Int = 2): String =
        (if (value > 0) "+" else if (value < 0) "−" else "") + money(abs(value), decimals)

    fun int(value: Int): String = DecimalFormat("#,##0", moneySymbols).format(value)

    fun temp(c: Double): String = "${Math.round(c)}°"
}

/** Joriy sanani har daqiqada tekshirib, o'zgarganda chiqaradi (yarim tunda yangilanadi). */
fun dateTicker(zone: ZoneId): Flow<LocalDate> = flow {
    while (true) {
        emit(LocalDate.now(zone))
        delay(30_000)
    }
}.distinctUntilChanged()

/** Har daqiqa boshida joriy vaqtni chiqaradi. */
fun minuteTicker(): Flow<Long> = flow {
    while (true) {
        val now = System.currentTimeMillis()
        emit(now)
        delay(60_000 - now % 60_000)
    }
}

/** Mashhur vaqt zonalari (sozlamalar uchun) */
val COMMON_ZONES = listOf(
    "Asia/Tashkent", "Asia/Samarkand", "Asia/Almaty", "Asia/Bishkek", "Asia/Dushanbe",
    "Asia/Ashgabat", "Europe/Moscow", "Europe/Istanbul", "Asia/Dubai", "Asia/Seoul",
    "Asia/Shanghai", "Asia/Tokyo", "Europe/London", "Europe/Berlin", "America/New_York",
)
