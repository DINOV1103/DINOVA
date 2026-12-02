package uz.dinova.app.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uz.dinova.app.core.nextOccurrence
import uz.dinova.app.data.AppSettings
import uz.dinova.app.data.FocusDao
import uz.dinova.app.data.FocusSessionEntity
import uz.dinova.app.data.PomoPhase
import uz.dinova.app.data.PomodoroState
import uz.dinova.app.data.SettingsRepository
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** Suv ichish eslatmasi (08:00–22:00 oralig'ida, maqsadga yetilmagan bo'lsa). */
class WaterReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext.container()
        val st = c.settings.current()
        if (!st.waterReminders) return Result.success()
        val now = LocalTime.now(st.zone)
        if (now.hour < 8 || now.hour >= 22) return Result.success()
        val consumed = c.db.water().sumForDay(LocalDate.now(st.zone).toEpochDay())
        if (consumed < st.waterGoalMl) c.notifier.showWater(consumed, st.waterGoalMl)
        return Result.success()
    }
}

/** Har kuni ertalab: tug'ilgan kunlar, muhim sanalar va bugungi vazifalar xulosasi. */
class DailyCheckWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext.container()
        val st = c.settings.current()
        val today = LocalDate.now(st.zone)
        val tomorrow = today.plusDays(1)
        c.db.specialDates().all().filter { it.remind }.forEach { d ->
            val next = nextOccurrence(d.month, d.day, today)
            when (next) {
                today -> c.notifier.showSpecialDate(d, today, tomorrow = false)
                tomorrow -> c.notifier.showSpecialDate(d, tomorrow, tomorrow = true)
                else -> Unit
            }
        }
        val pending = c.db.tasks().forDay(today.toEpochDay()).count { !it.completed }
        if (pending > 0) c.notifier.showSummary(pending)
        return Result.success()
    }
}

object WorkScheduler {
    private const val DAILY = "dinova_daily_check"
    private const val WATER = "dinova_water"

    fun ensure(context: Context, st: AppSettings) {
        val wm = WorkManager.getInstance(context)
        val now = ZonedDateTime.now(st.zone)
        var next = now.withHour(9).withMinute(0).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delayMin = Duration.between(now, next).toMinutes()
        wm.enqueueUniquePeriodicWork(
            DAILY,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<DailyCheckWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delayMin, TimeUnit.MINUTES)
                .build()
        )
        updateWater(context, st)
    }

    fun updateWater(context: Context, st: AppSettings) {
        val wm = WorkManager.getInstance(context)
        if (st.waterReminders) {
            val interval = st.waterIntervalMin.coerceAtLeast(15).toLong()
            wm.enqueueUniquePeriodicWork(
                WATER,
                ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<WaterReminderWorker>(interval, TimeUnit.MINUTES)
                    .setInitialDelay(interval, TimeUnit.MINUTES)
                    .build()
            )
        } else {
            wm.cancelUniqueWork(WATER)
        }
    }
}

/** Pomodoro taymeri: holat DataStore'da, tugash vaqti AlarmManager'da — ilova yopilsa ham ishlaydi. */
class PomodoroManager(
    private val settings: SettingsRepository,
    private val scheduler: ReminderScheduler,
    private val notifier: Notifier,
    private val focusDao: FocusDao,
) {
    private val mutex = Mutex()

    val state = settings.pomodoro

    fun durationMs(phase: PomoPhase, st: AppSettings): Long = when (phase) {
        PomoPhase.FOCUS -> st.focusMin
        PomoPhase.SHORT_BREAK -> st.shortBreakMin
        PomoPhase.LONG_BREAK -> st.longBreakMin
    } * 60_000L

    suspend fun start() = mutex.withLock {
        val st = settings.current()
        val p = settings.currentPomodoro()
        if (p.running) return@withLock
        val dur = if (p.remainingMs > 0) p.remainingMs else durationMs(p.phase, st)
        val end = System.currentTimeMillis() + dur
        settings.setPomodoro(p.copy(endAt = end, remainingMs = 0))
        scheduler.schedulePomodoro(end)
    }

    suspend fun pause() = mutex.withLock {
        val p = settings.currentPomodoro()
        if (!p.running) return@withLock
        scheduler.cancelPomodoro()
        settings.setPomodoro(p.copy(endAt = 0, remainingMs = (p.endAt - System.currentTimeMillis()).coerceAtLeast(1000)))
    }

    suspend fun reset() = mutex.withLock {
        scheduler.cancelPomodoro()
        val p = settings.currentPomodoro()
        settings.setPomodoro(PomodoroState(phase = p.phase, cycle = p.cycle))
    }

    suspend fun resetAll() = mutex.withLock {
        scheduler.cancelPomodoro()
        settings.setPomodoro(PomodoroState())
    }

    suspend fun skip() = mutex.withLock {
        scheduler.cancelPomodoro()
        advance(record = false, notify = false)
    }

    /** Taymer tugaganda (receiver yoki UI chaqiradi — takroriy chaqiruv xavfsiz). */
    suspend fun onPhaseFinished() = mutex.withLock {
        val p = settings.currentPomodoro()
        if (!p.running) return@withLock
        if (System.currentTimeMillis() < p.endAt - 3_000) {
            scheduler.schedulePomodoro(p.endAt)
            return@withLock
        }
        advance(record = true, notify = true)
    }

    /** Qayta yuklangandan keyin tugash signalini tiklash. */
    suspend fun restore() = mutex.withLock {
        val p = settings.currentPomodoro()
        if (p.running) {
            if (p.endAt <= System.currentTimeMillis()) advance(record = true, notify = true)
            else scheduler.schedulePomodoro(p.endAt)
        }
    }

    private suspend fun advance(record: Boolean, notify: Boolean) {
        val st = settings.current()
        val p = settings.currentPomodoro()
        val next = when (p.phase) {
            PomoPhase.FOCUS -> {
                if (record) {
                    focusDao.insert(
                        FocusSessionEntity(
                            dateEpochDay = LocalDate.now(st.zone).toEpochDay(),
                            minutes = st.focusMin,
                        )
                    )
                }
                val cycle = p.cycle + 1
                PomodoroState(
                    phase = if (cycle % 4 == 0) PomoPhase.LONG_BREAK else PomoPhase.SHORT_BREAK,
                    cycle = cycle,
                )
            }
            PomoPhase.SHORT_BREAK -> PomodoroState(phase = PomoPhase.FOCUS, cycle = p.cycle)
            PomoPhase.LONG_BREAK -> PomodoroState(phase = PomoPhase.FOCUS, cycle = 0)
        }
        settings.setPomodoro(next)
        if (notify) notifier.showFocusDone(p.phase)
    }
}
