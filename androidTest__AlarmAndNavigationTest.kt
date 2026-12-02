package uz.dinova.app

import android.app.AlarmManager
import android.content.Context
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
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import uz.dinova.app.core.UzStrings
import uz.dinova.app.data.AlarmEntity
import uz.dinova.app.data.AlarmRepository
import uz.dinova.app.data.DinovaDatabase
import uz.dinova.app.data.SettingsRepository
import uz.dinova.app.notify.ReminderScheduler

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

/** Asosiy navigatsiya: 5 ta pastki bo'lim, profil va orqaga qaytish (o'zbekcha interfeys). */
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

    @get:Rule val rules: TestRule = RuleChain.outerRule(prepare).around(compose)

    private fun tab(label: String) {
        compose.onAllNodes(hasContentDescription(label)).onFirst().performClick()
        compose.waitForIdle()
    }

    private fun waitFor(matcher: androidx.compose.ui.test.SemanticsMatcher) {
        compose.waitUntil(10_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(matcher).onFirst().assertIsDisplayed()
    }

    @Test fun bottomTabsProfileAndBack() {
        waitFor(hasContentDescription(s.newTask))
        tab(s.navCalendar); waitFor(hasText(s.calendarSubtitle))
        tab(s.navCurrency); waitFor(hasText(s.currencySubtitle))
        tab(s.navWeather); waitFor(hasContentDescription(s.changeCity))
        tab(s.navMore); waitFor(hasText(s.moreSubtitle))
        tab(s.navHome); waitFor(hasContentDescription(s.newTask))
        compose.onAllNodes(hasContentDescription(s.profile)).onFirst().performClick()
        waitFor(hasText(s.profileSubtitle))
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitFor(hasContentDescription(s.newTask))
    }

    @Test fun newTaskEditorOpensFromHeader() {
        waitFor(hasContentDescription(s.newTask))
        compose.onAllNodes(hasContentDescription(s.newTask)).onFirst().performClick()
        waitFor(hasText(s.taskTitle))
    }
}
