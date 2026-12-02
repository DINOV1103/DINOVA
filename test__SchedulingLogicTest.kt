package uz.dinova.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uz.dinova.app.core.Days
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Budilnik va eslatma vaqtlarini hisoblash (sof funksiyalar). */
class SchedulingLogicTest {
    private val zone = ZoneId.of("Asia/Tashkent")
    private val noonWed = ZonedDateTime.of(2026, 12, 2, 12, 0, 0, 0, zone)

    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int) = ZonedDateTime.of(y, mo, d, h, mi, 0, 0, zone).toInstant().toEpochMilli()

    @Test fun oneShotAlarmEarlierTodayGoesToTomorrow() =
        assertEquals(at(2026, 12, 3, 7, 0), AlarmRepository.nextTrigger(AlarmEntity(hour = 7, minute = 0), zone, noonWed))

    @Test fun oneShotAlarmLaterTodayStaysToday() =
        assertEquals(at(2026, 12, 2, 13, 0), AlarmRepository.nextTrigger(AlarmEntity(hour = 13, minute = 0), zone, noonWed))

    @Test fun alarmAtExactlyNowMovesToTomorrow() =
        assertEquals(at(2026, 12, 3, 12, 0), AlarmRepository.nextTrigger(AlarmEntity(hour = 12, minute = 0), zone, noonWed))

    @Test fun weekdayAlarmSkipsWeekend() {
        val friMorning = ZonedDateTime.of(2026, 12, 4, 8, 0, 0, 0, zone)
        val a = AlarmEntity(hour = 7, minute = 0, daysMask = Days.WEEKDAYS)
        assertEquals(at(2026, 12, 7, 7, 0), AlarmRepository.nextTrigger(a, zone, friMorning))
    }

    private fun task(time: Int?, offset: Int = 0, enabled: Boolean = true, done: Boolean = false) = TaskEntity(
        title = "t", dateEpochDay = LocalDate.of(2026, 12, 2).toEpochDay(), timeMinutes = time,
        reminderEnabled = enabled, reminderOffsetMin = offset, completed = done,
    )

    @Test fun reminderUsesTaskTimeMinusOffset() =
        assertEquals(at(2026, 12, 2, 9, 45), TaskRepository.computeRemindAt(task(10 * 60, offset = 15), zone))

    @Test fun reminderWithoutTimeDefaultsToNine() =
        assertEquals(at(2026, 12, 2, 9, 0), TaskRepository.computeRemindAt(task(null), zone))

    @Test fun disabledOrCompletedHasNoReminder() {
        assertNull(TaskRepository.computeRemindAt(task(600, enabled = false), zone))
        assertNull(TaskRepository.computeRemindAt(task(600, done = true), zone))
    }

    @Test fun sortingPutsOpenTimedHighPriorityFirst() {
        val a = task(600).copy(id = 1, priority = Priority.LOW)
        val b = task(600).copy(id = 2, priority = Priority.HIGH)
        val c = task(null).copy(id = 3)
        val d = task(500, done = true).copy(id = 4)
        assertEquals(listOf(2L, 1L, 3L, 4L), TaskRepository.sortTasks(listOf(d, c, a, b)).map { it.id })
    }
}
