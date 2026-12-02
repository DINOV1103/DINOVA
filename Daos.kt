package uz.dinova.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE dateEpochDay = :day")
    fun observeDay(day: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dateEpochDay BETWEEN :from AND :to")
    fun observeRange(from: Long, to: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY dateEpochDay DESC, timeMinutes ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE remindAt IS NOT NULL AND remindAt > :now AND completed = 0 ORDER BY remindAt ASC LIMIT :limit")
    fun observeUpcomingReminders(now: Long, limit: Int): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE remindAt IS NOT NULL AND remindAt > :now AND completed = 0")
    suspend fun pendingReminders(now: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE dateEpochDay = :day")
    suspend fun forDay(day: Long): List<TaskEntity>

    /** Qurilma o'chiq turgan paytda o'tib ketgan va hali ko'rsatilmagan eslatmalar. */
    @Query(
        "SELECT * FROM tasks WHERE completed = 0 AND remindAt IS NOT NULL AND remindAt > :from AND remindAt <= :now " +
            "AND (notifiedAt IS NULL OR notifiedAt < remindAt)"
    )
    suspend fun missedReminders(from: Long, now: Long): List<TaskEntity>

    @Query("UPDATE tasks SET notifiedAt = :at WHERE id = :id")
    suspend fun markNotified(id: Long, at: Long)

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun get(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks")
    suspend fun all(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM tasks WHERE (seriesId = :seriesId OR id = :seriesId) AND completed = 0 AND dateEpochDay > :afterDay")
    suspend fun futureInSeries(seriesId: Long, afterDay: Long): List<TaskEntity>

    @Query("DELETE FROM tasks")
    suspend fun clear()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun get(id: Long): NoteEntity?

    @Query("SELECT * FROM notes")
    suspend fun all(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<NoteEntity>)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes")
    suspend fun clear()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE dateEpochDay = :day ORDER BY done ASC, createdAt ASC")
    fun observeDay(day: Long): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE dateEpochDay BETWEEN :from AND :to")
    fun observeRange(from: Long, to: Long): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals")
    suspend fun all(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<GoalEntity>)

    @Delete
    suspend fun delete(goal: GoalEntity)

    @Query("DELETE FROM goals")
    suspend fun clear()
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_logs WHERE dateEpochDay >= :fromDay")
    fun observeLogsFrom(fromDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateEpochDay = :day")
    suspend fun deleteLog(habitId: Long, day: Long)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    suspend fun deleteLogsFor(habitId: Long)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: Long)

    @Query("SELECT * FROM habits")
    suspend fun allHabits(): List<HabitEntity>

    @Query("SELECT * FROM habit_logs")
    suspend fun allLogs(): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(list: List<HabitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(list: List<HabitLogEntity>)

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    @Query("DELETE FROM habit_logs")
    suspend fun clearLogs()
}

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping ORDER BY checked ASC, createdAt DESC")
    fun observeAll(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping")
    suspend fun all(): List<ShoppingItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ShoppingItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<ShoppingItemEntity>)

    @Delete
    suspend fun delete(item: ShoppingItemEntity)

    @Query("DELETE FROM shopping WHERE checked = 1")
    suspend fun clearChecked()

    @Query("DELETE FROM shopping")
    suspend fun clear()
}

@Dao
interface SpecialDateDao {
    @Query("SELECT * FROM special_dates ORDER BY month ASC, day ASC")
    fun observeAll(): Flow<List<SpecialDateEntity>>

    @Query("SELECT * FROM special_dates")
    suspend fun all(): List<SpecialDateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SpecialDateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<SpecialDateEntity>)

    @Delete
    suspend fun delete(item: SpecialDateEntity)

    @Query("DELETE FROM special_dates")
    suspend fun clear()
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun get(id: Long): AlarmEntity?

    @Query("SELECT * FROM alarms")
    suspend fun all(): List<AlarmEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: AlarmEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<AlarmEntity>)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM alarms")
    suspend fun clear()
}

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_logs WHERE dateEpochDay = :day ORDER BY at DESC")
    fun observeDay(day: Long): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs WHERE dateEpochDay BETWEEN :from AND :to")
    fun observeRange(from: Long, to: Long): Flow<List<WaterLogEntity>>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_logs WHERE dateEpochDay = :day")
    suspend fun sumForDay(day: Long): Int

    @Query("SELECT * FROM water_logs")
    suspend fun all(): List<WaterLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: WaterLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<WaterLogEntity>)

    @Delete
    suspend fun delete(log: WaterLogEntity)

    @Query("DELETE FROM water_logs")
    suspend fun clear()
}

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_sessions WHERE dateEpochDay BETWEEN :from AND :to")
    fun observeRange(from: Long, to: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions")
    suspend fun all(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<FocusSessionEntity>)

    @Query("DELETE FROM focus_sessions")
    suspend fun clear()
}

@Dao
interface CurrencyDao {
    @Query("SELECT * FROM currency_rates WHERE dateEpochDay = (SELECT MAX(dateEpochDay) FROM currency_rates)")
    fun observeLatest(): Flow<List<CurrencyRateEntity>>

    @Query("SELECT * FROM currency_rates WHERE code = :code AND dateEpochDay >= :fromDay ORDER BY dateEpochDay ASC")
    fun observeHistory(code: String, fromDay: Long): Flow<List<CurrencyRateEntity>>

    @Query("SELECT dateEpochDay FROM currency_rates WHERE code = :code AND dateEpochDay >= :fromDay")
    suspend fun historyDays(code: String, fromDay: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<CurrencyRateEntity>)

    @Query("SELECT MAX(fetchedAt) FROM currency_rates")
    suspend fun latestFetchedAt(): Long?
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notification_log ORDER BY at DESC LIMIT 100")
    fun observeRecent(): Flow<List<NotificationLogEntity>>

    @Query("SELECT COUNT(*) FROM notification_log WHERE read = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert
    suspend fun insert(log: NotificationLogEntity): Long

    @Query("UPDATE notification_log SET read = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notification_log")
    suspend fun clear()

    @Query("DELETE FROM notification_log WHERE at < :before")
    suspend fun deleteOlderThan(before: Long)
}
