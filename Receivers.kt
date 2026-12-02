package uz.dinova.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import uz.dinova.app.AppContainer
import uz.dinova.app.DinovaApp

fun Context.container(): AppContainer = (applicationContext as DinovaApp).container

/** BroadcastReceiver ichida xavfsiz korutina (goAsync bilan). */
fun BroadcastReceiver.launchAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
        try {
            block()
        } catch (t: Throwable) {
            Log.e("DINOVA", "receiver error", t)
        } finally {
            pending.finish()
        }
    }
}

/** AlarmManager signallarini qabul qiladi. */
class ReminderReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_TASK = "uz.dinova.app.action.REMIND_TASK"
        const val ACTION_ALARM = "uz.dinova.app.action.ALARM"
        const val ACTION_POMODORO = "uz.dinova.app.action.POMODORO"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val c = context.container()
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        launchAsync {
            when (intent.action) {
                ACTION_TASK -> c.taskRepository.onReminderFired(id)
                ACTION_ALARM -> {
                    val alarm = c.alarmRepository.get(id)
                    if (alarm != null) {
                        c.notifier.showAlarm(alarm)
                        c.alarmRepository.onFired(id)
                    }
                }
                ACTION_POMODORO -> c.pomodoro.onPhaseFinished()
            }
        }
    }
}

/** Bildirishnoma tugmalari: Bajarildi / Kechiktirish / Budilnikni o'chirish. */
class ActionReceiver : BroadcastReceiver() {
    companion object {
        const val TASK_DONE = "uz.dinova.app.action.TASK_DONE"
        const val TASK_SNOOZE = "uz.dinova.app.action.TASK_SNOOZE"
        const val ALARM_DISMISS = "uz.dinova.app.action.ALARM_DISMISS"
        const val ALARM_SNOOZE = "uz.dinova.app.action.ALARM_SNOOZE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val c = context.container()
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        val minutes = intent.getIntExtra(EXTRA_MINUTES, 10)
        launchAsync {
            when (intent.action) {
                TASK_DONE -> {
                    c.notifier.cancelTask(id)
                    c.taskRepository.setCompleted(id, true)
                }
                TASK_SNOOZE -> c.taskRepository.snoozeReminder(id, minutes)
                ALARM_DISMISS -> c.notifier.cancelAlarm(id)
                ALARM_SNOOZE -> {
                    c.notifier.cancelAlarm(id)
                    c.alarmRepository.snooze(id, if (minutes > 0) minutes else 5)
                }
            }
        }
    }
}

/** Qayta yuklash, yangilanish, vaqt/zonani o'zgartirish — barcha eslatmalarni tiklaydi. */
class BootReceiver : BroadcastReceiver() {
    companion object {
        /** Faqat tizim yuboradigan, manifestda ro'yxatdan o'tgan amallar qabul qilinadi. */
        val ACCEPTED = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACCEPTED) return
        val c = context.container()
        launchAsync {
            c.taskRepository.rescheduleAll()
            c.taskRepository.restoreMissed()
            c.alarmRepository.rescheduleAll()
            c.pomodoro.restore()
            WorkScheduler.ensure(context, c.settings.current())
        }
    }
}
