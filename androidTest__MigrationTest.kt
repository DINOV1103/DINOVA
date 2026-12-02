package uz.dinova.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * DB v1 (DINOVA 1.0/2.0) → v2 (3.0) migratsiyasi. v1 sxemasi v2 dan aynan migratsiya qo'shgan
 * ikki o'zgarishni olib tashlash orqali tiklanadi, so'ng Room migratsiyani bajaradi va sxemani
 * o'zi tekshiradi (mos kelmasa IllegalStateException). Haqiqiy 1.0/2.0 APK'laridan yangilash
 * alohida emulator skriptida (smoke.sh) tekshiriladi.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val name = "migration-test.db"
    private lateinit var ctx: Context

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        ctx.deleteDatabase(name)
    }

    @After fun tearDown() {
        ctx.deleteDatabase(name)
    }

    /** v2 bazani yaratib ma'lumot yozadi, keyin uni v1 ko'rinishiga qaytaradi. */
    private fun createV1Database() = runBlocking {
        val v2 = Room.databaseBuilder(ctx, DinovaDatabase::class.java, name).addMigrations(*DinovaDatabase.MIGRATIONS).build()
        v2.tasks().insertAll(
            listOf(
                TaskEntity(id = 1, title = "Hisobot", dateEpochDay = 20424, timeMinutes = 600, priority = Priority.HIGH, reminderEnabled = true, remindAt = 1L),
                TaskEntity(id = 2, title = "Sport", dateEpochDay = 20424, completed = true, completedAt = 5L),
                TaskEntity(id = 3, title = "Kitob", dateEpochDay = 20425, recurrence = Recurrence.DAILY, seriesId = 3),
            )
        )
        v2.notes().upsert(NoteEntity(id = 1, title = "Qayd", content = "Matn"))
        v2.habits().upsert(HabitEntity(id = 1, name = "Suv"))
        v2.close()
        val raw = SQLiteDatabase.openDatabase(ctx.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE)
        raw.execSQL("DROP INDEX IF EXISTS `index_tasks_seriesId`")
        raw.execSQL("ALTER TABLE `tasks` DROP COLUMN `notifiedAt`")
        raw.version = 1
        raw.close()
    }

    private fun columns(db: SQLiteDatabase, table: String): List<String> =
        db.rawQuery("PRAGMA table_info(`$table`)", null).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(c.getColumnIndexOrThrow("name"))) }
        }

    private fun indexes(db: SQLiteDatabase, table: String): List<String> =
        db.rawQuery("PRAGMA index_list(`$table`)", null).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(c.getColumnIndexOrThrow("name"))) }
        }

    @Test fun v1ToV2KeepsAllUserData() = runBlocking {
        // DROP COLUMN SQLite 3.35+ talab qiladi (Android 14 emulatorida bor)
        assumeTrue(Build.VERSION.SDK_INT >= 34)
        createV1Database()
        SQLiteDatabase.openDatabase(ctx.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READONLY).use { raw ->
            assertEquals(1, raw.version)
            assertTrue("notifiedAt" !in columns(raw, "tasks"))
        }

        val db = Room.databaseBuilder(ctx, DinovaDatabase::class.java, name).addMigrations(*DinovaDatabase.MIGRATIONS).build()
        val tasks = db.tasks().all().sortedBy { it.id }
        assertEquals(listOf("Hisobot", "Sport", "Kitob"), tasks.map { it.title })
        assertEquals(Priority.HIGH, tasks[0].priority)
        assertTrue(tasks[1].completed)
        assertEquals(Recurrence.DAILY, tasks[2].recurrence)
        assertEquals(null, tasks[0].notifiedAt)
        assertEquals(1, db.notes().all().size)
        assertEquals(1, db.habits().allHabits().size)
        db.close()

        SQLiteDatabase.openDatabase(ctx.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READONLY).use { raw ->
            assertEquals(2, raw.version)
            assertTrue("notifiedAt" in columns(raw, "tasks"))
            assertTrue("index_tasks_seriesId" in indexes(raw, "tasks"))
        }
    }

    @Test fun missingMigrationFailsLoudlyInsteadOfWipingData() = runBlocking {
        assumeTrue(Build.VERSION.SDK_INT >= 34)
        createV1Database()
        // Migratsiyasiz ochish — destruktiv fallback yo'q, shuning uchun xato bo'lishi kerak
        val noMigrations = Room.databaseBuilder(ctx, DinovaDatabase::class.java, name).build()
        val r = runCatching { noMigrations.tasks().all() }
        noMigrations.close()
        assertTrue("migratsiyasiz ochish xato berishi kerak", r.isFailure)
        // Ma'lumot joyida
        SQLiteDatabase.openDatabase(ctx.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READONLY).use { raw ->
            raw.rawQuery("SELECT COUNT(*) FROM tasks", null).use { c -> c.moveToFirst(); assertEquals(3, c.getInt(0)) }
        }
    }
}
