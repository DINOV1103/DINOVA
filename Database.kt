package uz.dinova.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 2,
    exportSchema = true,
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
        const val NAME = "dinova.db"

        /**
         * v1 (DINOVA 1.0 / 2.0) → v2 (3.0): eslatma holati ustuni va seriya indeksi qo'shiladi.
         * Hech qanday jadval o'chirilmaydi — foydalanuvchi ma'lumotlari to'liq saqlanadi.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `notifiedAt` INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_seriesId` ON `tasks` (`seriesId`)")
            }
        }

        val MIGRATIONS = arrayOf(MIGRATION_1_2)

        /**
         * Destruktiv migratsiya yo'q: noma'lum sxema o'zgarishi ma'lumotni o'chirish o'rniga xato beradi
         * (va testlarda ushlanadi).
         */
        fun build(context: Context): DinovaDatabase =
            Room.databaseBuilder(context, DinovaDatabase::class.java, NAME)
                .addMigrations(*MIGRATIONS)
                .build()
    }
}
