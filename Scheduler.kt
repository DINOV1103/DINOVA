package uz.dinova.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import uz.dinova.app.MainActivity

const val EXTRA_ID = "dinova_id"
const val EXTRA_MINUTES = "dinova_minutes"

/**
 * AlarmManager orqali aniq vaqtli eslatmalar.
 * Android 12+ da aniq budilnik ruxsati bo'lmasa — Doze'da ham ishlaydigan taxminiy rejimga o'tadi.
 */
class ReminderScheduler(private val context: Context) {

    private val am: AlarmManager = context.getSystemService(AlarmManager::class.java)

    fun canExact(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()

    private fun receiverPI(action: String, id: Long, noCreate: Boolean = false): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("dinova://remind/$action/$id"))
            .putExtra(EXTRA_ID, id)
        val flags = PendingIntent.FLAG_IMMUTABLE or
            if (noCreate) PendingIntent.FLAG_NO_CREATE else PendingIntent.FLAG_UPDATE_CURRENT
        return PendingIntent.getBroadcast(context, 0, intent, flags)
    }

    private fun setExact(at: Long, op: PendingIntent) {
        try {
            if (canExact()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, op)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, op)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, op)
        }
    }

    private fun cancel(action: String, id: Long) {
        receiverPI(action, id, noCreate = true)?.let {
            am.cancel(it)
            it.cancel()
        }
    }

    // ---- Vazifalar ----
    fun scheduleTask(id: Long, at: Long) {
        receiverPI(ReminderReceiver.ACTION_TASK, id)?.let { setExact(at, it) }
    }

    fun cancelTask(id: Long) = cancel(ReminderReceiver.ACTION_TASK, id)

    /** Diagnostika va testlar uchun: vazifa uchun signal rejalanganmi. */
    fun isTaskScheduled(id: Long): Boolean = receiverPI(ReminderReceiver.ACTION_TASK, id, noCreate = true) != null

    // ---- Budilnik: setAlarmClock (status panelida soat belgisi, Doze'dan ozod) ----
    fun scheduleAlarm(id: Long, at: Long) {
        val op = receiverPI(ReminderReceiver.ACTION_ALARM, id) ?: return
        val show = PendingIntent.getActivity(
            context, 7001,
            Intent(context, MainActivity::class.java).putExtra(Notifier.EXTRA_OPEN_ROUTE, "alarms"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        try {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), op)
        } catch (e: SecurityException) {
            setExact(at, op)
        }
    }

    fun cancelAlarm(id: Long) = cancel(ReminderReceiver.ACTION_ALARM, id)

    fun isAlarmScheduled(id: Long): Boolean = receiverPI(ReminderReceiver.ACTION_ALARM, id, noCreate = true) != null

    // ---- Pomodoro ----
    fun schedulePomodoro(at: Long) {
        receiverPI(ReminderReceiver.ACTION_POMODORO, 1)?.let { setExact(at, it) }
    }

    fun cancelPomodoro() = cancel(ReminderReceiver.ACTION_POMODORO, 1)
}
