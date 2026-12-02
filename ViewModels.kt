package uz.dinova.app.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.dinova.app.AppContainer
import uz.dinova.app.core.dateTicker
import uz.dinova.app.data.AppSettings
import uz.dinova.app.data.TaskEntity
import java.time.LocalDate
import java.time.ZoneId

/** ViewModel'ni AppContainer'dan yaratish (qo'lda DI). */
@Composable
inline fun <reified VM : ViewModel> dinovaViewModel(
    key: String? = null,
    crossinline create: (AppContainer) -> VM,
): VM {
    val container = LocalAppContainer.current
    return viewModel(key = key, factory = viewModelFactory { initializer { create(container) } })
}

fun <T> Flow<T>.stateIn(vm: ViewModel, initial: T): StateFlow<T> =
    stateIn(vm.viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

/** Vazifa amallari umumiy bo'lgan ViewModel'lar uchun asos. */
open class TaskHostViewModel(protected val c: AppContainer) : ViewModel() {

    val settings: StateFlow<AppSettings> = c.settings.settings.stateIn(this, AppSettings())

    protected val zone: Flow<ZoneId> = c.settings.settings.map { it.zone }.distinctUntilChanged()

    val today: StateFlow<LocalDate> = zone.flatMapLatest { dateTicker(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, LocalDate.now(ZoneId.of("Asia/Tashkent")))

    fun save(task: TaskEntity) = viewModelScope.launch { c.taskRepository.save(task) }

    fun toggle(task: TaskEntity) = viewModelScope.launch { c.taskRepository.setCompleted(task.id, !task.completed) }

    fun delete(task: TaskEntity) = viewModelScope.launch { c.taskRepository.delete(task.id) }

    fun postponeHour(task: TaskEntity) = viewModelScope.launch { c.taskRepository.postpone(task.id, 60) }

    fun moveTomorrow(task: TaskEntity) = viewModelScope.launch {
        val base = maxOf(LocalDate.ofEpochDay(task.dateEpochDay), today.value)
        c.taskRepository.moveTo(task.id, base.plusDays(1), task.timeMinutes)
    }

    fun moveTo(task: TaskEntity, date: LocalDate, time: Int?) = viewModelScope.launch {
        c.taskRepository.moveTo(task.id, date, time)
    }

    fun quickAdd(title: String, date: LocalDate) {
        if (title.isBlank()) return
        save(TaskEntity(title = title.trim(), dateEpochDay = date.toEpochDay()))
    }
}
