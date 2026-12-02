package uz.dinova.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        TaskEntity::class,
        NoteEntity::class,
        GoalEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        ShoppingItemEntity::class,
        SpecialDateEntity::class,
        AlarmEntity::class,
        WaterLogEntity::class,
        FocusSessionEntity::class,
        CurrencyRateEntity::class,
        NotificationLogEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class DinovaDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao
    abstract fun notes(): NoteDao
    abstract fun goals(): GoalDao
    abstract fun habits(): HabitDao
    abstract fun shopping(): ShoppingDao
    abstract fun specialDates(): SpecialDateDao
    abstract fun alarms(): AlarmDao
    abstract fun water(): WaterDao
    abstract fun focus(): FocusDao
    abstract fun currency(): CurrencyDao
    abstract fun notifications(): NotificationDao

    companion object {
        fun build(context: Context): DinovaDatabase =
            Room.databaseBuilder(context, DinovaDatabase::class.java, "dinova.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
