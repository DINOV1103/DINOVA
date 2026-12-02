package uz.dinova.app

import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import uz.dinova.app.core.Strings
import uz.dinova.app.data.AlarmRepository
import uz.dinova.app.data.BackupRepository
import uz.dinova.app.data.CurrencyRepository
import uz.dinova.app.data.DinovaDatabase
import uz.dinova.app.data.SettingsRepository
import uz.dinova.app.data.TaskRepository
import uz.dinova.app.data.WeatherRepository
import uz.dinova.app.data.remote.Network
import uz.dinova.app.notify.Notifier
import uz.dinova.app.notify.PomodoroManager
import uz.dinova.app.notify.ReminderScheduler
import uz.dinova.app.notify.WorkScheduler

/**
 * Qo'lda dependency injection: barcha bog'liqliklar bir joyda, konstruktor orqali uzatiladi.
 * ViewModel'lar shu konteynerdan oladi (ui/ViewModels.kt -> dinovaViewModel).
 */
class AppContainer(val context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val db: DinovaDatabase by lazy { DinovaDatabase.build(context) }
    val settings: SettingsRepository by lazy { SettingsRepository(context) }
    val scheduler: ReminderScheduler by lazy { ReminderScheduler(context) }
    val notifier: Notifier by lazy { Notifier(context, settings, db.notifications()) }

    val taskRepository: TaskRepository by lazy { TaskRepository(db.tasks(), settings, scheduler, notifier) }
    val alarmRepository: AlarmRepository by lazy { AlarmRepository(db.alarms(), settings, scheduler) }
    val currencyRepository: CurrencyRepository by lazy { CurrencyRepository(Network.cbu, db.currency(), settings) }
    val weatherRepository: WeatherRepository by lazy { WeatherRepository(context, Network.weather, Network.geo) }
    val backupRepository: BackupRepository by lazy {
        BackupRepository(context, db, settings, taskRepository, alarmRepository)
    }
    val pomodoro: PomodoroManager by lazy { PomodoroManager(settings, scheduler, notifier, db.focus()) }

    @Volatile private var lastAutoRefresh = 0L

    /**
     * Ilova old planga chiqqanda: valyuta (3 soatdan eski bo'lsa) va ob-havo (30 daqiqadan eski bo'lsa)
     * fonda yangilanadi. Ketma-ket chaqiruvlar 1 daqiqada bir martadan oshmaydi.
     */
    fun refreshStale() {
        val now = System.currentTimeMillis()
        if (now - lastAutoRefresh < 60_000L) return
        lastAutoRefresh = now
        appScope.launch {
            runCatching { currencyRepository.refreshIfStale() }
            runCatching {
                val st = settings.current()
                val w = weatherRepository.data.value
                if (w == null || now - w.fetchedAt > 30 * 60_000L || w.city != st.cityName) {
                    weatherRepository.refresh(st.cityName, st.cityLat, st.cityLon)
                }
            }
        }
    }
}

class DinovaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.appScope.launch {
            runCatching {
                val st = container.settings.current()
                container.notifier.ensureChannels(Strings.of(st.language))
                WorkScheduler.ensure(this@DinovaApp, st)
                // Ishonchlilik uchun: har ishga tushganda eslatmalar AlarmManager'da borligini kafolatlash
                container.taskRepository.rescheduleAll()
                container.taskRepository.restoreMissed()
                container.alarmRepository.rescheduleAll()
                container.pomodoro.restore()
            }
        }
    }
}
