package uz.dinova.app.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import uz.dinova.app.MainActivity
import uz.dinova.app.R
import uz.dinova.app.core.Fmt
import uz.dinova.app.core.Strings
import uz.dinova.app.data.AlarmEntity
import uz.dinova.app.data.AppSettings
import uz.dinova.app.data.NotifType
import uz.dinova.app.data.NotificationDao
import uz.dinova.app.data.NotificationLogEntity
import uz.dinova.app.data.PomoPhase
import uz.dinova.app.data.SettingsRepository
import uz.dinova.app.data.SoundMode
import uz.dinova.app.data.SpecialDateEntity
import uz.dinova.app.data.TaskEntity
import java.time.LocalDate

/** Barcha bildirishnomalar: kanallar, eslatmalar, budilnik, suv, sanalar, fokus. */
class Notifier(
    private val context: Context,
    private val settings: SettingsRepository,
    private val logDao: NotificationDao,
) {
    companion object {
        const val CH_ALARM = "dinova_alarm_v1"
        const val CH_WATER = "dinova_water"
        const val CH_DATES = "dinova_dates"
        const val CH_FOCUS = "dinova_focus"
        const val CH_GENERAL = "dinova_general"
        const val CH_TASK_PREFIX = "dinova_tasks_"

        const val EXTRA_OPEN_TASK = "open_task_id"
        const val EXTRA_RESCHEDULE_TASK = "reschedule_task_id"
        const val EXTRA_OPEN_ROUTE = "open_route"

        const val WATER_ID = 2_000_001
        const val FOCUS_ID = 2_000_002
        const val SUMMARY_ID = 2_000_003
        const val TEST_ID = 2_000_004

        /** Brend ko'k rangi (bildirishnoma urg'usi va LED). */
        private const val BRAND_BLUE = 0xFF007BFF.toInt()

        fun taskNotifId(id: Long): Int = 100_000 + (id % 800_000).toInt()
        fun alarmNotifId(id: Long): Int = 1_000_000 + (id % 800_000).toInt()
        fun dateNotifId(id: Long): Int = 3_000_000 + (id % 800_000).toInt()
    }

    private val nm = NotificationManagerCompat.from(context)
    private val sysNm: NotificationManager = context.getSystemService(NotificationManager::class.java)

    fun canPost(): Boolean {
        val granted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return granted && nm.areNotificationsEnabled()
    }

    fun canUseFullScreen(): Boolean =
        Build.VERSION.SDK_INT < 34 || sysNm.canUseFullScreenIntent()

    /** Doimiy kanallarni yaratish/yangilash (nomlar joriy tilda). */
    fun ensureChannels(s: Strings) {
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val alarm = NotificationChannel(CH_ALARM, s.channelAlarms, NotificationManager.IMPORTANCE_HIGH).apply {
            description = s.channelAlarmsDesc
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarmAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 400, 600, 400, 600)
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val water = NotificationChannel(CH_WATER, s.channelWater, NotificationManager.IMPORTANCE_DEFAULT)
        val dates = NotificationChannel(CH_DATES, s.channelDates, NotificationManager.IMPORTANCE_HIGH)
        val focus = NotificationChannel(CH_FOCUS, s.channelFocus, NotificationManager.IMPORTANCE_HIGH)
        val general = NotificationChannel(CH_GENERAL, s.channelGeneral, NotificationManager.IMPORTANCE_DEFAULT)
        sysNm.createNotificationChannels(listOf(alarm, water, dates, focus, general))
    }

    /** Vazifa kanali sozlamalardagi ovoz rejimiga qarab tanlanadi (kanal ovozi yaratilgandan keyin o'zgarmaydi). */
    private fun taskChannelId(st: AppSettings, s: Strings): String {
        val id = when (st.soundMode) {
            SoundMode.SOUND -> if (st.toneUri.isNotBlank())
                CH_TASK_PREFIX + "tone_" + Integer.toHexString(st.toneUri.hashCode())
            else CH_TASK_PREFIX + "sound"
            SoundMode.VIBRATE -> CH_TASK_PREFIX + "vibrate"
            SoundMode.SILENT -> CH_TASK_PREFIX + "silent"
        }
        val existing = sysNm.getNotificationChannel(id)
        if (existing == null) {
            sysNm.notificationChannels
                .filter { it.id.startsWith(CH_TASK_PREFIX + "tone_") && it.id != id }
                .forEach { sysNm.deleteNotificationChannel(it.id) }
            val ch = NotificationChannel(id, s.channelTasks, NotificationManager.IMPORTANCE_HIGH).apply {
                description = s.channelTasksDesc
                enableLights(true)
                lightColor = BRAND_BLUE
                when (st.soundMode) {
                    SoundMode.SOUND -> {
                        val uri = if (st.toneUri.isNotBlank()) Uri.parse(st.toneUri)
                        else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        setSound(
                            uri,
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0, 250, 150, 250)
                    }
                    SoundMode.VIBRATE -> {
                        setSound(null, null)
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0, 300, 200, 300)
                    }
                    SoundMode.SILENT -> {
                        setSound(null, null)
                        enableVibration(false)
                    }
                }
            }
            sysNm.createNotificationChannel(ch)
        } else if (existing.name != s.channelTasks) {
            existing.name = s.channelTasks
            sysNm.createNotificationChannel(existing)
        }
        return id
    }

    @SuppressLint("MissingPermission")
    private fun post(id: Int, n: Notification): Boolean {
        if (!canPost()) return false
        return runCatching { nm.notify(id, n) }.isSuccess
    }

    private suspend fun log(type: String, title: String, text: String, refId: Long = 0) {
        runCatching {
            logDao.insert(NotificationLogEntity(type = type, title = title, text = text, refId = refId))
            logDao.deleteOlderThan(System.currentTimeMillis() - 30L * 24 * 3600 * 1000)
        }
    }

    private fun activityPI(code: Int, extras: Intent.() -> Unit): PendingIntent {
        val i = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            extras()
        }
        return PendingIntent.getActivity(
            context, code, i,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun actionPI(action: String, id: Long, minutes: Int = 0): PendingIntent {
        val i = Intent(context, ActionReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("dinova://action/$action/$id/$minutes"))
            .putExtra(EXTRA_ID, id)
            .putExtra(EXTRA_MINUTES, minutes)
        return PendingIntent.getBroadcast(
            context, 0, i,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun baseBuilder(channel: String): NotificationCompat.Builder =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(BRAND_BLUE)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)

    // ---------------- Vazifa eslatmasi (4 ta tezkor tugma) ----------------

    suspend fun showTaskReminder(task: TaskEntity, missed: Boolean = false) {
        val st = settings.current()
        val s = Strings.of(st.language)
        ensureChannels(s)
        val timeText = task.timeMinutes?.let { Fmt.time(it, st.use24h) }
        val body = (if (missed) s.missedReminder + " · " else "") + s.reminderText(timeText, task.description)
        log(NotifType.TASK, task.title, body, task.id)
        if (!st.notificationsEnabled) return

        val nid = taskNotifId(task.id)
        fun buildViews(layout: Int, withButtons: Boolean, compact: Boolean): RemoteViews =
            RemoteViews(context.packageName, layout).apply {
                setTextViewText(R.id.notif_title, task.title)
                setTextViewText(R.id.notif_text, body)
                if (withButtons) {
                    if (compact) {
                        setInt(R.id.notif_title, "setMaxLines", 1)
                        setInt(R.id.notif_text, "setMaxLines", 1)
                    }
                    setTextViewText(R.id.btn_done, s.notifDone)
                    setTextViewText(R.id.btn_snooze10, s.notifSnooze10)
                    setTextViewText(R.id.btn_snooze30, s.notifSnooze30)
                    setTextViewText(R.id.btn_pick, s.notifPickTime)
                    setOnClickPendingIntent(R.id.btn_done, actionPI(ActionReceiver.TASK_DONE, task.id))
                    setOnClickPendingIntent(R.id.btn_snooze10, actionPI(ActionReceiver.TASK_SNOOZE, task.id, 10))
                    setOnClickPendingIntent(R.id.btn_snooze30, actionPI(ActionReceiver.TASK_SNOOZE, task.id, 30))
                    setOnClickPendingIntent(
                        R.id.btn_pick,
                        activityPI(nid + 500_000) { putExtra(EXTRA_RESCHEDULE_TASK, task.id) }
                    )
                }
            }

        val n = baseBuilder(taskChannelId(st, s))
            .setContentTitle(task.title)
            .setContentText(body)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(buildViews(R.layout.notif_task_collapsed, withButtons = false, compact = true))
            .setCustomBigContentView(buildViews(R.layout.notif_task_expanded, withButtons = true, compact = false))
            .setCustomHeadsUpContentView(buildViews(R.layout.notif_task_expanded, withButtons = true, compact = true))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(activityPI(nid) { putExtra(EXTRA_OPEN_TASK, task.id) })
            .build()
        post(nid, n)
    }

    fun cancelTask(id: Long) = nm.cancel(taskNotifId(id))

    // ---------------- Budilnik ----------------

    suspend fun showAlarm(alarm: AlarmEntity) {
        val st = settings.current()
        val s = Strings.of(st.language)
        ensureChannels(s)
        val nid = alarmNotifId(alarm.id)
        val title = alarm.label.ifBlank { s.alarmTitle }
        val timeText = Fmt.time(alarm.hour * 60 + alarm.minute, st.use24h)
        log(NotifType.ALARM, title, timeText, alarm.id)

        val fullIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(AlarmActivity.EXTRA_ALARM_ID, alarm.id)
        }
        val fullPI = PendingIntent.getActivity(
            context, nid, fullIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = baseBuilder(CH_ALARM)
            .setContentTitle(title)
            .setContentText(timeText)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullPI, true)
            .setContentIntent(fullPI)
            .addAction(0, s.alarmDismiss, actionPI(ActionReceiver.ALARM_DISMISS, alarm.id))
            .addAction(0, s.alarmSnooze, actionPI(ActionReceiver.ALARM_SNOOZE, alarm.id, 5))
            .build()
        n.flags = n.flags or Notification.FLAG_INSISTENT
        post(nid, n)
    }

    fun cancelAlarm(id: Long) = nm.cancel(alarmNotifId(id))

    // ---------------- Suv, sanalar, fokus, kunlik xulosa ----------------

    suspend fun showWater(consumed: Int, goal: Int) {
        val st = settings.current()
        val s = Strings.of(st.language)
        ensureChannels(s)
        val text = s.waterText(consumed, goal)
        log(NotifType.WATER, s.waterTitle, text)
        if (!st.notificationsEnabled) return
        val n = baseBuilder(CH_WATER)
            .setContentTitle(s.waterTitle)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(activityPI(WATER_ID) { putExtra(EXTRA_OPEN_ROUTE, "water") })
            .build()
        post(WATER_ID, n)
    }

    suspend fun showSpecialDate(d: SpecialDateEntity, on: LocalDate, tomorrow: Boolean) {
        val st = settings.current()
        val s = Strings.of(st.language)
        ensureChannels(s)
        val age = d.year?.let { on.year - it }
        val (title, text) = s.specialDateNotification(d.title, d.kind, age, tomorrow)
        log(NotifType.DATE, title, text, d.id)
        if (!st.notificationsEnabled) return
        val n = baseBuilder(CH_DATES)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(if (d.note.isNotBlank()) "$text\n${d.note}" else text))
            .setAutoCancel(true)
            .setContentIntent(activityPI(dateNotifId(d.id)) { putExtra(EXTRA_OPEN_ROUTE, "dates") })
            .build()
        post(dateNotifId(d.id), n)
    }

    suspend fun showFocusDone(finished: PomoPhase) {
        val st = settings.current()
        val s = Strings.of(st.language)
        ensureChannels(s)
        val (title, text) = s.focusNotification(finished)
        log(NotifType.FOCUS, title, text)
        val n = baseBuilder(CH_FOCUS)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(activityPI(FOCUS_ID) { putExtra(EXTRA_OPEN_ROUTE, "pomodoro") })
            .build()
        post(FOCUS_ID, n)
    }

    suspend fun showSummary(count: Int) {
        val st = settings.current()
        val s = Strings.of(st.language)
        ensureChannels(s)
        val title = s.summaryTitle(st.userName)
        val text = s.summaryText(count)
        log(NotifType.SUMMARY, title, text)
        if (!st.notificationsEnabled) return
        val n = baseBuilder(CH_GENERAL)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(activityPI(SUMMARY_ID) { })
            .build()
        post(SUMMARY_ID, n)
    }

    /** Sozlamalardan sinov bildirishnomasi (ovoz rejimini tekshirish). */
    suspend fun showTest() {
        val st = settings.current()
        val s = Strings.of(st.language)
        ensureChannels(s)
        val n = baseBuilder(taskChannelId(st, s))
            .setContentTitle(s.testNotifTitle)
            .setContentText(s.testNotifText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        post(TEST_ID, n)
    }
}
