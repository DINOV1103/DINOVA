package uz.dinova.app

import android.app.AlarmManager
import android.content.Context
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.rules.Timeout
import org.junit.runner.RunWith
import uz.dinova.app.core.UzStrings
import uz.dinova.app.data.AlarmEntity
import uz.dinova.app.data.AlarmRepository
import uz.dinova.app.data.DinovaDatabase
import uz.dinova.app.data.SettingsRepository
import uz.dinova.app.notify.ReminderScheduler
import java.util.concurrent.TimeUnit

/** Budilnikni rejalash (haqiqiy AlarmManager.setAlarmClock). */
@RunWith(AndroidJUnit4::class)
class AlarmSchedulingTest {
    @Test fun alarmIsScheduledAndCancelled() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, DinovaDatabase::class.java).build()
        val settings = SettingsRepository(ctx)
        val scheduler = ReminderScheduler(ctx)
        val repo = AlarmRepository(db.alarms(), settings, scheduler)
        val zone = settings.current().zone
        val now = java.time.ZonedDateTime.now(zone).plusHours(2)
        val id = repo.save(AlarmEntity(hour = now.hour, minute = now.minute, label = "Test"))
        assertTrue(scheduler.isAlarmScheduled(id))
        val next = ctx.getSystemService(AlarmManager::class.java).nextAlarmClock
        assertNotNull("setAlarmClock tizimga ko'rinishi kerak", next)
        val expected = AlarmRepository.nextTrigger(repo.get(id)!!, zone)
        assertEquals(expected, next!!.triggerTime)
        repo.save(repo.get(id)!!.copy(enabled = false))
        assertFalse(scheduler.isAlarmScheduled(id))
        db.close()
    }
}

/**
 * Asosiy navigatsiya: 5 ta pastki bo'lim, profil va orqaga qaytish (o'zbekcha interfeys).
 *
 * Bosh sahifada soniyalik soat va animatsiyalar doimiy ishlaydi, shuning uchun test soati qo'lda
 * suriladi (autoAdvance = false). Tashqi Timeout qoidasi osilib qolishni xatoga aylantiradi va
 * qotgan oqimning stek izini chiqaradi.
 */
@RunWith(AndroidJUnit4::class)
class NavigationTest {
    private val s = UzStrings

    private val prepare = object : ExternalResource() {
        override fun before() = runBlocking {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            (ctx as DinovaApp).container.settings.update {
                it.copy(onboarded = true, language = "uz", userName = "Test", theme = uz.dinova.app.data.ThemeMode.DARK)
            }
        }
    }

    private val compose = createAndroidComposeRule<MainActivity>()

    private val timeout: TestRule = Timeout.builder()
        .withTimeout(150, TimeUnit.SECONDS)
        .withLookingForStuckThread(true)
        .build()

    @get:Rule val rules: TestRule = RuleChain.outerRule(timeout).around(prepare).around(compose)

    @Before fun manualClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        val deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline) {
            compose.mainClock.advanceTimeBy(250)
            if (compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()) {
                compose.onAllNodes(matcher).onFirst().assertIsDisplayed()
                return
            }
            Thread.sleep(250)
        }
        throw AssertionError("Topilmadi: ${matcher.description}")
    }

    private fun click(matcher: SemanticsMatcher) {
        waitFor(matcher)
        compose.onAllNodes(matcher).onFirst().performClick()
        compose.mainClock.advanceTimeBy(800)
    }

    @Test fun bottomTabsProfileAndBack() {
        waitFor(hasContentDescription(s.newTask))
        click(hasContentDescription(s.navCalendar)); waitFor(hasText(s.calendarSubtitle))
        click(hasContentDescription(s.navCurrency)); waitFor(hasText(s.currencySubtitle))
        click(hasContentDescription(s.navWeather)); waitFor(hasContentDescription(s.changeCity))
        click(hasContentDescription(s.navMore)); waitFor(hasText(s.moreSubtitle))
        click(hasContentDescription(s.navHome)); waitFor(hasContentDescription(s.newTask))
        click(hasContentDescription(s.profile)); waitFor(hasText(s.profileSubtitle))
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.mainClock.advanceTimeBy(800)
        waitFor(hasContentDescription(s.newTask))
    }

    @Test fun newTaskEditorOpensFromHeader() {
        click(hasContentDescription(s.newTask))
        waitFor(hasText(s.taskTitle))
    }
}
