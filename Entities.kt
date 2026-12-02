package uz.dinova.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import kotlinx.serialization.Serializable

@Serializable
enum class Priority { LOW, MEDIUM, HIGH }

@Serializable
enum class Recurrence { NONE, DAILY, WEEKLY, MONTHLY, CUSTOM }

@Serializable
enum class DateKind { BIRTHDAY, IMPORTANT }

/** Vazifa. Sana — epochDay, vaqt — kun boshidan daqiqalar (ilova vaqt zonasida). */
@Serializable
@Entity(tableName = "tasks", indices = [Index("dateEpochDay"), Index("remindAt"), Index("seriesId")])
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val dateEpochDay: Long,
    val timeMinutes: Int? = null,
    val priority: Priority = Priority.MEDIUM,
    val reminderEnabled: Boolean = false,
    val reminderOffsetMin: Int = 0,
    val remindAt: Long? = null,
    val recurrence: Recurrence = Recurrence.NONE,
    /** CUSTOM takrorlash uchun hafta kunlari: Dushanba = bit 0 ... Yakshanba = bit 6 */
    val recurrenceDays: Int = 0,
    val seriesId: Long = 0,
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val postponeCount: Int = 0,
    /** Oxirgi marta eslatma ko'rsatilgan vaqt (DB v2). Takroriy bildirishnomalarning oldini oladi. */
    val notifiedAt: Long? = null,
)

@Serializable
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String = "",
    val color: Int = 0,
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "goals", indices = [Index("dateEpochDay")])
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val dateEpochDay: Long,
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "✨",
    val color: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "habit_logs", primaryKeys = ["habitId", "dateEpochDay"])
data class HabitLogEntity(
    val habitId: Long,
    val dateEpochDay: Long,
)

@Serializable
@Entity(tableName = "shopping")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: String = "",
    val checked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Tug'ilgan kun yoki muhim sana — har yili takrorlanadi. */
@Serializable
@Entity(tableName = "special_dates")
data class SpecialDateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val kind: DateKind = DateKind.BIRTHDAY,
    val month: Int,
    val day: Int,
    val year: Int? = null,
    val remind: Boolean = true,
    val note: String = "",
)

@Serializable
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    /** 0 = bir martalik; aks holda hafta kunlari maskasi (Du = bit 0) */
    val daysMask: Int = 0,
    val enabled: Boolean = true,
    val vibrate: Boolean = true,
)

@Serializable
@Entity(tableName = "water_logs", indices = [Index("dateEpochDay")])
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val amountMl: Int,
    val at: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "focus_sessions", indices = [Index("dateEpochDay")])
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val minutes: Int,
    val endedAt: Long = System.currentTimeMillis(),
)

/** Markaziy bank rasmiy kursi (so'mda, nominal uchun). Sana — CBU javobidagi sana. */
@Entity(tableName = "currency_rates", primaryKeys = ["code", "dateEpochDay"])
data class CurrencyRateEntity(
    val code: String,
    val dateEpochDay: Long,
    val rate: Double,
    val diff: Double,
    val nominal: Int,
    val nameUz: String,
    val nameRu: String,
    val nameEn: String,
    val fetchedAt: Long = System.currentTimeMillis(),
)

/** 1 birlik uchun so'm */
fun CurrencyRateEntity.perUnit(): Double = if (nominal > 0) rate / nominal else rate

/** Kechagi kursga nisbatan o'zgarish foizi (CBU "Diff" maydonidan) */
fun CurrencyRateEntity.changePercent(): Double {
    val prev = rate - diff
    return if (prev != 0.0) diff / prev * 100.0 else 0.0
}

@Entity(tableName = "notification_log", indices = [Index("at")])
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val title: String,
    val text: String,
    val at: Long = System.currentTimeMillis(),
    val read: Boolean = false,
    val refId: Long = 0,
)

object NotifType {
    const val TASK = "task"
    const val ALARM = "alarm"
    const val WATER = "water"
    const val DATE = "date"
    const val FOCUS = "focus"
    const val SUMMARY = "summary"
}

class Converters {
    @TypeConverter fun priorityToString(v: Priority): String = v.name
    @TypeConverter fun stringToPriority(v: String): Priority =
        runCatching { Priority.valueOf(v) }.getOrDefault(Priority.MEDIUM)

    @TypeConverter fun recurrenceToString(v: Recurrence): String = v.name
    @TypeConverter fun stringToRecurrence(v: String): Recurrence =
        runCatching { Recurrence.valueOf(v) }.getOrDefault(Recurrence.NONE)

    @TypeConverter fun kindToString(v: DateKind): String = v.name
    @TypeConverter fun stringToKind(v: String): DateKind =
        runCatching { DateKind.valueOf(v) }.getOrDefault(DateKind.IMPORTANT)
}
