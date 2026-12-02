package uz.dinova.app.core

import org.junit.Assert.assertEquals
import org.junit.Test
import uz.dinova.app.data.Recurrence
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Takrorlanuvchi vazifalar va sana yordamchilari (JVM, sof mantiq). */
class RecurrenceAndTimeTest {
    private val wed = LocalDate.of(2026, 12, 2) // chorshanba

    @Test fun dailyAddsOneDay() =
        assertEquals(LocalDate.of(2026, 12, 3), RecurrenceCalc.next(wed, Recurrence.DAILY, 0))

    @Test fun weeklyAddsSevenDays() =
        assertEquals(LocalDate.of(2026, 12, 9), RecurrenceCalc.next(wed, Recurrence.WEEKLY, 0))

    @Test fun monthlyClampsToEndOfShorterMonth() =
        assertEquals(LocalDate.of(2027, 2, 28), RecurrenceCalc.next(LocalDate.of(2027, 1, 31), Recurrence.MONTHLY, 0))

    @Test fun monthlyKeepsLeapDay() =
        assertEquals(LocalDate.of(2028, 2, 29), RecurrenceCalc.next(LocalDate.of(2028, 1, 29), Recurrence.MONTHLY, 0))

    @Test fun customJumpsToNextSelectedWeekday() {
        val mask = Days.bit(DayOfWeek.MONDAY) or Days.bit(DayOfWeek.THURSDAY)
        assertEquals(LocalDate.of(2026, 12, 3), RecurrenceCalc.next(wed, Recurrence.CUSTOM, mask))
        assertEquals(LocalDate.of(2026, 12, 7), RecurrenceCalc.next(LocalDate.of(2026, 12, 3), Recurrence.CUSTOM, mask))
    }

    @Test fun customWithEmptyMaskFallsBackToDaily() =
        assertEquals(LocalDate.of(2026, 12, 3), RecurrenceCalc.next(wed, Recurrence.CUSTOM, 0))

    @Test fun noneKeepsDate() = assertEquals(wed, RecurrenceCalc.next(wed, Recurrence.NONE, 0))

    @Test fun weekdayMaskHelpers() {
        assertEquals(true, Days.has(Days.WEEKDAYS, DayOfWeek.FRIDAY))
        assertEquals(false, Days.has(Days.WEEKDAYS, DayOfWeek.SUNDAY))
        assertEquals(0, Days.toggle(Days.bit(DayOfWeek.MONDAY), DayOfWeek.MONDAY))
    }

    @Test fun annualDateOnFeb29InNonLeapYear() {
        assertEquals(LocalDate.of(2027, 2, 28), nextOccurrence(2, 29, LocalDate.of(2027, 1, 10)))
        assertEquals(LocalDate.of(2028, 2, 29), nextOccurrence(2, 29, LocalDate.of(2028, 1, 1)))
    }

    @Test fun annualDateAlreadyPassedMovesToNextYear() =
        assertEquals(LocalDate.of(2027, 3, 1), nextOccurrence(3, 1, LocalDate.of(2026, 12, 2)))

    @Test fun atMinutesUsesAppZone() {
        val tashkent = ZoneId.of("Asia/Tashkent")
        val ms = wed.atMinutes(9 * 60 + 30, tashkent)
        assertEquals(LocalTime.of(9, 30), ms.toLocalTime(tashkent))
        assertEquals(wed, ms.toLocalDate(tashkent))
    }

    @Test fun timeFormatting() {
        assertEquals("09:05", Fmt.time(9 * 60 + 5, true))
        assertEquals("9:05 AM", Fmt.time(9 * 60 + 5, false))
        assertEquals("12:00 PM", Fmt.time(12 * 60, false))
        assertEquals("12:00 AM", Fmt.time(0, false))
        assertEquals("12 022", Fmt.money(12022.47, 0))
        assertEquals("−15,33", Fmt.signed(-15.33))
    }
}
