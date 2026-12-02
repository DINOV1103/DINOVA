package uz.dinova.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import uz.dinova.app.notify.Notifier
import uz.dinova.app.notify.ReminderScheduler
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Vazifalar: yaratish, tahrirlash, bajarish, o'chirish, kechiktirish, takrorlash va eslatma
 * signallari — haqiqiy Room (xotirada) va haqiqiy AlarmManager bilan.
 */
@RunWith(AndroidJUnit4::class)
class TaskRepositoryTest {
    private lateinit var db: DinovaDatabase
    private lateinit var repo: TaskRepository
    private lateinit var scheduler: ReminderScheduler
    private lateinit var settings: SettingsRepository
    private val created = mutableListOf<Long>()

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, DinovaDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsRepository(ctx)
        scheduler = ReminderScheduler(ctx)
        repo = TaskRepository(db.tasks(), settings, scheduler, Notifier(ctx, settings, db.notifications()))
    }

    @After fun tearDown() {
        created.forEach { scheduler.cancelTask(it) }
        db.close()
    }

    private suspend fun zone() = settings.current().zone

    private suspend fun newTask(
        title: String = "Test",
        daysFromToday: Long = 1,
        time: Int? = 10 * 60,
        reminder: Boolean = true,
        recurrence: Recurrence = Recurrence.NONE,
    ): Long {
        val day = LocalDate.now(zone()).plusDays(daysFromToday)
        val id = repo.save(
            TaskEntity(
                title = title, dateEpochDay = day.toEpochDay(), timeMinutes = time,
                reminderEnabled = reminder, priority = Priority.HIGH, recurrence = recurrence,
            )
        )
        created += id
        return id
    }

    @Test fun createStoresTaskAndSchedulesReminder() = runBlocking {
        val id = newTask()
        val t = repo.get(id)!!
        assertEquals("Test", t.title)
        assertEquals(Priority.HIGH, t.priority)
        assertNotNull(t.remindAt)
        assertTrue(t.remindAt!! > System.currentTimeMillis())
        assertTrue("signal rejalanishi kerak", scheduler.isTaskScheduled(id))
    }

    @Test fun editUpdatesFieldsAndReschedules() = runBlocking {
        val id = newTask()
        val before = repo.get(id)!!
        repo.save(before.copy(title = "Tahrirlangan", timeMinutes = 15 * 60))
        val after = repo.get(id)!!
        assertEquals("Tahrirlangan", after.title)
        assertEquals(15 * 60, after.timeMinutes)
        assertEquals(before.remindAt!! + 5 * 3_600_000L, after.remindAt)
        assertTrue(scheduler.isTaskScheduled(id))
        // Eslatmani o'chirish signalni ham bekor qiladi
        repo.save(after.copy(reminderEnabled = false))
        assertNull(repo.get(id)!!.remindAt)
        assertFalse(scheduler.isTaskScheduled(id))
    }

    @Test fun completeMarksDoneAndCancelsReminder() = runBlocking {
        val id = newTask()
        repo.setCompleted(id, true)
        val t = repo.get(id)!!
        assertTrue(t.completed)
        assertNotNull(t.completedAt)
        assertFalse(scheduler.isTaskScheduled(id))
        // Qaytarish: eslatma qayta tiklanadi
        repo.setCompleted(id, false)
        assertFalse(repo.get(id)!!.completed)
        assertTrue(scheduler.isTaskScheduled(id))
    }

    @Test fun deleteRemovesTaskAndReminder() = runBlocking {
        val id = newTask()
        repo.delete(id)
        assertNull(repo.get(id))
        assertFalse(scheduler.isTaskScheduled(id))
    }

    @Test fun postponeMovesTaskByOneHour() = runBlocking {
        val id = newTask(time = 10 * 60)
        repo.postpone(id, 60)
        val t = repo.get(id)!!
        assertEquals(11 * 60, t.timeMinutes)
        assertEquals(1, t.postponeCount)
        assertTrue(scheduler.isTaskScheduled(id))
    }

    @Test fun moveToAnotherDate() = runBlocking {
        val id = newTask()
        val target = LocalDate.now(zone()).plusDays(5)
        repo.moveTo(id, target, 8 * 60)
        val t = repo.get(id)!!
        assertEquals(target.toEpochDay(), t.dateEpochDay)
        assertEquals(8 * 60, t.timeMinutes)
    }

    @Test fun snoozeIsPersisted() = runBlocking {
        val id = newTask()
        val start = System.currentTimeMillis()
        repo.snoozeReminder(id, 10)
        val t = repo.get(id)!!
        assertTrue(t.remindAt!! in (start + 9 * 60_000L)..(System.currentTimeMillis() + 10 * 60_000L + 1_000L))
        assertTrue(scheduler.isTaskScheduled(id))
        // Qayta yuklashdan keyin ham tiklanadi
        scheduler.cancelTask(id)
        repo.rescheduleAll()
        assertTrue(scheduler.isTaskScheduled(id))
    }

    @Test fun completingRecurringTaskCreatesNextOccurrence() = runBlocking {
        val id = newTask(daysFromToday = 0, recurrence = Recurrence.DAILY)
        repo.setCompleted(id, true)
        val all = db.tasks().all()
        val next = all.single { !it.completed }
        created += next.id
        assertEquals(LocalDate.now(zone()).plusDays(1).toEpochDay(), next.dateEpochDay)
        assertEquals(id, next.seriesId)
        // Qaytarilsa, keyingi nusxa olib tashlanadi (dublikat bo'lmaydi)
        repo.setCompleted(id, false)
        assertEquals(1, db.tasks().all().size)
    }

    @Test fun reminderIsShownOnlyOnce() = runBlocking {
        val id = newTask()
        val at = repo.get(id)!!.remindAt!!
        assertTrue(repo.onReminderFired(id, now = at + 1_000))
        assertFalse("takroriy signal e'tiborsiz qoldirilishi kerak", repo.onReminderFired(id, now = at + 2_000))
        assertNotNull(repo.get(id)!!.notifiedAt)
    }

    @Test fun earlyOrCompletedSignalsAreIgnored() = runBlocking {
        val id = newTask(daysFromToday = 2)
        assertFalse(repo.onReminderFired(id, now = System.currentTimeMillis()))
        assertTrue("erta signal qayta rejalanadi", scheduler.isTaskScheduled(id))
        repo.setCompleted(id, true)
        val at = repo.get(id)!!.remindAt ?: Long.MAX_VALUE
        assertFalse(repo.onReminderFired(id, now = at))
    }

    @Test fun missedRemindersAreRestoredOnce() = runBlocking {
        val now = System.currentTimeMillis()
        val id = db.tasks().upsert(
            TaskEntity(
                title = "O'tkazib yuborilgan", dateEpochDay = LocalDate.now(zone()).toEpochDay(), timeMinutes = 0,
                reminderEnabled = true, remindAt = now - 3_600_000L,
            )
        )
        created += id
        assertEquals(1, repo.restoreMissed(now))
        assertEquals(0, repo.restoreMissed(now + 1_000))
    }

    @Test fun pastTimedReminderIsNotTreatedAsMissed() = runBlocking {
        // Foydalanuvchi o'tgan vaqtga eslatma qo'ysa, keyin "o'tkazib yuborilgan" deb chiqmaydi
        val past = LocalDateTime.now(zone()).minusHours(2)
        val id = repo.save(
            TaskEntity(
                title = "O'tmish", dateEpochDay = past.toLocalDate().toEpochDay(),
                timeMinutes = past.hour * 60 + past.minute, reminderEnabled = true,
            )
        )
        created += id
        assertFalse(scheduler.isTaskScheduled(id))
        assertEquals(0, repo.restoreMissed())
    }
}
